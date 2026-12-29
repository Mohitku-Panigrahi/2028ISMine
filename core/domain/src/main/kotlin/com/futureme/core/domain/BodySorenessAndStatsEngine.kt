package com.futureme.core.domain

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.BodyMeasurementRecord
import com.futureme.core.model.BodyStatsSummary
import com.futureme.core.model.BodyZone
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.IndianBmiCategory
import com.futureme.core.model.MuscleGroup
import com.futureme.core.model.MuscleSorenessRecord
import com.futureme.core.model.SorenessRestGuidance
import com.futureme.core.model.WorkedAndSoreSummary
import com.futureme.core.model.ZoneSorenessGuidance
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * Pure-Kotlin Step 5 engine:
 * - Keeps worked muscle load and reported morning soreness (0-3) strictly separate.
 * - Soreness 2 or 3 only suggests 1-tap mission rest (Option A) and never silently marks rest.
 * - Urgent red-flag check for dark urine (with urgent medical care guidance), sharp/joint pain, or swelling.
 * - Optional Weight/Height local Indian BMI calculation (overweight from 23.0).
 */
class BodySorenessAndStatsEngine {

    fun analyzeWorkedAndSore(
        activities: List<ActivityRecord>,
        challenges: List<Challenge>,
        latestSoreness: MuscleSorenessRecord?,
        today: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): WorkedAndSoreSummary {
        val yesterday = today.minusDays(1L)
        val todayIso = today.toString()

        // Identify recently worked muscles strictly from non-superseded strength/mobility logs
        val recentMuscleLogs = activities.filter { act ->
            if (act.isSuperseded) return@filter false
            if (act.category == ActivityCategory.WALKING_CARDIO && act.primaryMuscle == MuscleGroup.NONE) {
                return@filter false
            }
            val actDate = TimezoneDateRange.toLocalDate(act.occurredAtUtc, act.zoneId)
            actDate == today || actDate == yesterday
        }

        val workedZones = recentMuscleLogs
            .flatMap { act ->
                val zones = mutableListOf<BodyZone>()
                zones += mapLegacyMuscle(act.primaryMuscle)
                act.secondaryMuscles.forEach { zones += mapLegacyMuscle(it) }
                zones
            }
            .distinct()

        val todaySoreness = latestSoreness?.takeIf { it.dateIso == todayIso }
        if (todaySoreness == null) {
            return WorkedAndSoreSummary(workedZonesRecently = workedZones)
        }

        val urgent = todaySoreness.requiresUrgentMedicalAttention
        val urgentMsg = when {
            todaySoreness.hasDarkUrine ->
                "Dark urine—especially with muscle pain or weakness—needs urgent medical care. Stop training and see a doctor immediately."
            todaySoreness.hasSharpOrJointPain || todaySoreness.hasSwelling ->
                "Sharp or joint pain / swelling reported. Stop training that area and consult a doctor before continuing."
            else -> null
        }

        val activeStrengthMissions = challenges.filter {
            it.status == ChallengeStatus.ACTIVE &&
                (it.category == ActivityCategory.STRENGTH || it.category == ActivityCategory.MOBILITY_FLEXIBILITY)
        }

        val guidances = todaySoreness.zoneScores.entries
            .sortedByDescending { it.value }
            .map { (zone, rawScore) ->
                val score = rawScore.coerceIn(0, 3)
                val guidance = when {
                    urgent -> SorenessRestGuidance.URGENT_MEDICAL_CARE
                    score >= 2 -> SorenessRestGuidance.SUGGEST_REST
                    score == 1 -> SorenessRestGuidance.LIGHTER_FINE
                    else -> SorenessRestGuidance.TRAIN_NORMAL
                }
                val matchedMissionIds = if (score >= 2 || urgent) {
                    matchMissionsForZone(zone, activeStrengthMissions)
                } else {
                    emptyList()
                }
                ZoneSorenessGuidance(
                    zone = zone,
                    score = score,
                    guidance = guidance,
                    suggestedMissionIds = matchedMissionIds
                )
            }

        val suggestedMissionIds = guidances.flatMap { it.suggestedMissionIds }.distinct()

        return WorkedAndSoreSummary(
            workedZonesRecently = workedZones,
            sorenessLogToday = todaySoreness,
            zoneGuidance = guidances,
            suggestedRestMissionIds = suggestedMissionIds,
            requiresUrgentMedicalCare = urgent,
            urgentMedicalMessage = urgentMsg
        )
    }

    fun computeBodyStats(measurements: List<BodyMeasurementRecord>): BodyStatsSummary {
        if (measurements.isEmpty()) return BodyStatsSummary()
        val orderedDesc = measurements.sortedByDescending { it.recordedAtUtc }
        val weightRecords = orderedDesc.filter { (it.weightKg ?: 0.0) > 0.0 }
        val latestWeight = weightRecords.firstOrNull()?.weightKg
        val previousWeight = weightRecords.getOrNull(1)?.weightKg
        val weightDelta = if (latestWeight != null && previousWeight != null) {
            ((latestWeight - previousWeight) * 10.0).roundToInt() / 10.0
        } else {
            null
        }
        val latestHeightCm = orderedDesc.firstOrNull { (it.heightCm ?: 0.0) > 0.0 }?.heightCm

        val bmiRaw = if (latestWeight != null && latestHeightCm != null && latestHeightCm >= 50.0) {
            val hMeters = latestHeightCm / 100.0
            ((latestWeight / (hMeters * hMeters)) * 10.0).roundToInt() / 10.0
        } else {
            null
        }

        val category = bmiRaw?.let { bmi ->
            when {
                bmi < 18.5 -> IndianBmiCategory.UNDERWEIGHT
                bmi < 23.0 -> IndianBmiCategory.NORMAL
                bmi < 25.0 -> IndianBmiCategory.OVERWEIGHT
                else -> IndianBmiCategory.OBESE
            }
        }

        return BodyStatsSummary(
            latestWeightKg = latestWeight,
            latestHeightCm = latestHeightCm,
            weightDeltaKg = weightDelta,
            recentWeights = weightRecords.take(10),
            bmi = bmiRaw,
            bmiCategory = category
        )
    }

    private fun matchMissionsForZone(zone: BodyZone, missions: List<Challenge>): List<String> {
        if (missions.isEmpty()) return emptyList()
        val keywords = when (zone) {
            BodyZone.CHEST -> listOf("push", "chest", "dip", "press", "bench")
            BodyZone.SHOULDERS -> listOf("push", "shoulder", "overhead", "pike", "press")
            BodyZone.TRICEPS -> listOf("push", "dip", "tricep")
            BodyZone.BICEPS, BodyZone.UPPER_BACK, BodyZone.LOWER_BACK -> listOf("pull", "row", "chin", "back", "deadlift")
            BodyZone.QUADRICEPS, BodyZone.HAMSTRINGS, BodyZone.GLUTES, BodyZone.CALVES -> listOf("squat", "lunge", "leg", "calf", "run")
            BodyZone.ABS -> listOf("plank", "core", "abs", "hollow", "crunch")
            BodyZone.FOREARMS -> listOf("pull", "hang", "grip", "farmer")
        }
        val titleMatches = missions.filter { ch ->
            val t = ch.title.lowercase()
            keywords.any { kw -> t.contains(kw) }
        }.map { it.id }

        // If no keyword match exists, fall back to active STRENGTH missions so the user still gets an optional 1-tap choice
        return titleMatches.ifEmpty {
            missions.filter { it.category == ActivityCategory.STRENGTH }.map { it.id }
        }
    }

    private fun mapLegacyMuscle(group: MuscleGroup): List<BodyZone> = when (group) {
        MuscleGroup.CHEST -> listOf(BodyZone.CHEST, BodyZone.TRICEPS)
        MuscleGroup.BACK -> listOf(BodyZone.UPPER_BACK, BodyZone.LOWER_BACK)
        MuscleGroup.SHOULDERS -> listOf(BodyZone.SHOULDERS)
        MuscleGroup.ARMS -> listOf(BodyZone.BICEPS, BodyZone.TRICEPS, BodyZone.FOREARMS)
        MuscleGroup.CORE -> listOf(BodyZone.ABS)
        MuscleGroup.LEGS -> listOf(BodyZone.QUADRICEPS, BodyZone.HAMSTRINGS, BodyZone.GLUTES, BodyZone.CALVES)
        MuscleGroup.FULL_BODY -> listOf(BodyZone.CHEST, BodyZone.UPPER_BACK, BodyZone.QUADRICEPS, BodyZone.ABS)
        MuscleGroup.FACIAL, MuscleGroup.UNCLASSIFIED, MuscleGroup.NONE -> emptyList()
    }
}
