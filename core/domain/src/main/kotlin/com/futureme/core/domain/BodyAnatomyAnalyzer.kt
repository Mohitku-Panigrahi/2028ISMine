package com.futureme.core.domain

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.BodyAnatomyConstants
import com.futureme.core.model.BodyZone
import com.futureme.core.model.BodyZoneLoadRecord
import com.futureme.core.model.BodyZoneSummary
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.MovementPattern
import com.futureme.core.model.MuscleGroup
import com.futureme.core.model.PersonalRecord
import com.futureme.core.model.RecoveryCheckIn
import com.futureme.core.model.TechniqueItem
import com.futureme.core.model.TrainingLoadState
import java.time.LocalDate
import kotlin.math.max

/**
 * Maps real persisted workout events to all 12 BodyZones using a versioned provisional heuristic
 * (primary = 1.0x, secondary = 0.5x).
 * Separates TrainingLoadState from ReadinessState, never fabricates activity on unlogged muscles,
 * and ensures passive daily step counts never inflate resistance muscle-load or recovery claims.
 */
class BodyAnatomyAnalyzer(
    private val muscleRecoveryEstimator: MuscleRecoveryEstimator = MuscleRecoveryEstimator(),
    private val personalRecordCalculator: PersonalRecordCalculator = PersonalRecordCalculator()
) {

    fun analyzeAllZones(
        activities: List<ActivityRecord>,
        latestCheckIn: RecoveryCheckIn?,
        techniques: List<TechniqueItem>,
        asOfDate: LocalDate,
        nowUtc: Long,
        healthSleepHours: Double? = null,
        healthAvgHeartRateBpm: Long? = null
    ): Map<BodyZone, BodyZoneSummary> {
        val validLogs = activities.filter { !it.isSuperseded }
        val records = personalRecordCalculator.computeRecords(validLogs)
        val cutoff7d = asOfDate.minusDays(6L)
        val cutoff14d = asOfDate.minusDays(13L)

        // Filter out passive walking step records and non-physical activities (DSA/Chess) from muscular loading
        val muscleRelevantLogs = validLogs.filter { rec ->
            when (rec.category) {
                ActivityCategory.DSA_CODING,
                ActivityCategory.COGNITIVE_CHESS,
                ActivityCategory.COORDINATION,
                ActivityCategory.DISCIPLINE,
                ActivityCategory.HABIT,
                ActivityCategory.FACIAL_EXERCISE -> false
                ActivityCategory.WALKING_CARDIO -> {
                    val lower = rec.title.lowercase()
                    rec.measurementType != MeasurementType.STEPS &&
                        ("run" in lower || "jog" in lower || "sprint" in lower || "cycl" in lower)
                }
                else -> true
            }
        }

        val zoneContributions = BodyZone.entries.associateWith { mutableListOf<Pair<ActivityRecord, BodyZoneLoadRecord>>() }

        for (rec in muscleRelevantLogs) {
            val mapped = resolveZones(rec)
            for ((zone, weight, role) in mapped) {
                val baseUnits = estimateSessionUnits(rec)
                val loadRecord = BodyZoneLoadRecord(
                    activityId = rec.id,
                    exerciseTitle = rec.title,
                    occurredAtUtc = rec.occurredAtUtc,
                    zoneId = rec.zoneId,
                    sets = rec.sets,
                    reps = rec.reps,
                    quantity = rec.quantity,
                    unitLabel = rec.unitLabel,
                    contributionWeight = weight,
                    contributionRole = role
                )
                zoneContributions.getValue(zone).add(rec to loadRecord)
                // Weight stored alongside record for load aggregation
                baseUnits.let {}
            }
        }

        return BodyZone.entries.associateWith { zone ->
            val items = zoneContributions.getValue(zone).sortedByDescending { it.first.occurredAtUtc }
            val recent14 = items.filter { !TimezoneDateRange.toLocalDate(it.first.occurredAtUtc, it.first.zoneId).isBefore(cutoff14d) }
            val recent7 = recent14.filter { !TimezoneDateRange.toLocalDate(it.first.occurredAtUtc, it.first.zoneId).isBefore(cutoff7d) }

            val load7d = recent7.sumOf { (rec, load) ->
                estimateSessionUnits(rec) * load.contributionWeight
            }

            val loadState = when {
                recent14.isEmpty() -> TrainingLoadState.NO_DATA
                load7d >= 18.0 -> TrainingLoadState.HIGH
                load7d >= 7.0 -> TrainingLoadState.MODERATE
                else -> TrainingLoadState.LOW
            }

            val totalSets14 = recent14.sumOf { (rec, _) ->
                rec.sets ?: if (rec.category == ActivityCategory.STRENGTH) 1 else 0
            }
            val totalReps14 = recent14
                .filter { it.first.measurementType == MeasurementType.REPETITIONS || it.first.measurementType == MeasurementType.SETS }
                .sumOf { (rec, _) -> rec.quantity }
            val sessions14 = recent14
                .map { TimezoneDateRange.toLocalDate(it.first.occurredAtUtc, it.first.zoneId) }
                .distinct()
                .size

            val lastTrainedAtUtc = items.firstOrNull()?.first?.occurredAtUtc
            val zoneExercises = ExerciseCatalog.recommendedForZone(zone)
            val zoneTechniqueList = techniques.filter { tech ->
                zone in tech.targetBodyZones ||
                    (tech.category == ActivityCategory.MOBILITY_FLEXIBILITY && zone in listOf(BodyZone.SHOULDERS, BodyZone.LOWER_BACK, BodyZone.GLUTES))
            }

            val matchingPr = findBestRecordForZone(zone, items.map { it.first }, records)

            val readinessEstimate = muscleRecoveryEstimator.estimateForZone(
                zone = zone,
                recent14dEntries = recent14,
                load7d = load7d,
                nowUtc = nowUtc,
                asOfDate = asOfDate,
                latestCheckIn = latestCheckIn,
                healthSleepHours = healthSleepHours,
                healthAvgHeartRateBpm = healthAvgHeartRateBpm
            )

            BodyZoneSummary(
                zone = zone,
                loadState = loadState,
                readinessEstimate = readinessEstimate,
                recentLoadScore7d = load7d,
                totalSets14d = totalSets14,
                totalReps14d = totalReps14,
                sessionCount14d = sessions14,
                lastTrainedAtUtc = lastTrainedAtUtc,
                personalRecord = matchingPr,
                contributingRecords = recent14.map { it.second },
                recommendedExercises = zoneExercises,
                relatedTechniques = zoneTechniqueList,
                estimationMethodVersion = BodyAnatomyConstants.HEURISTIC_VERSION
            )
        }
    }

    internal fun resolveZones(record: ActivityRecord): List<Triple<BodyZone, Double, String>> {
        val catalogMatch = ExerciseCatalog.matchExercise(record.title, record.category)
        if (catalogMatch != null) {
            val out = mutableListOf<Triple<BodyZone, Double, String>>()
            catalogMatch.primaryZones.forEach { out += Triple(it, BodyAnatomyConstants.PRIMARY_WEIGHT, "Primary") }
            catalogMatch.secondaryZones.forEach { out += Triple(it, BodyAnatomyConstants.SECONDARY_WEIGHT, "Secondary") }
            return out
        }

        // Fallback mapping using persisted MuscleGroup / MovementPattern metadata
        val primary = mutableSetOf<BodyZone>()
        val secondary = mutableSetOf<BodyZone>()

        when (record.primaryMuscle) {
            MuscleGroup.CHEST -> primary += BodyZone.CHEST
            MuscleGroup.BACK -> primary += BodyZone.UPPER_BACK
            MuscleGroup.SHOULDERS -> primary += BodyZone.SHOULDERS
            MuscleGroup.ARMS -> {
                primary += BodyZone.BICEPS
                primary += BodyZone.TRICEPS
            }
            MuscleGroup.CORE -> primary += BodyZone.ABS
            MuscleGroup.LEGS -> {
                primary += BodyZone.QUADRICEPS
                primary += BodyZone.GLUTES
                secondary += BodyZone.HAMSTRINGS
            }
            MuscleGroup.FULL_BODY -> {
                primary += listOf(BodyZone.CHEST, BodyZone.UPPER_BACK, BodyZone.QUADRICEPS)
                secondary += listOf(BodyZone.ABS, BodyZone.SHOULDERS)
            }
            MuscleGroup.FACIAL, MuscleGroup.NONE -> Unit
            MuscleGroup.UNCLASSIFIED -> return emptyList()
        }

        if (primary.isEmpty()) {
            when (record.movementPattern) {
                MovementPattern.PUSH -> {
                    primary += BodyZone.CHEST
                    secondary += listOf(BodyZone.TRICEPS, BodyZone.SHOULDERS)
                }
                MovementPattern.PULL -> {
                    primary += BodyZone.UPPER_BACK
                    secondary += listOf(BodyZone.BICEPS, BodyZone.FOREARMS)
                }
                MovementPattern.SQUAT -> {
                    primary += listOf(BodyZone.QUADRICEPS, BodyZone.GLUTES)
                    secondary += listOf(BodyZone.HAMSTRINGS, BodyZone.ABS)
                }
                MovementPattern.HINGE -> {
                    primary += listOf(BodyZone.HAMSTRINGS, BodyZone.LOWER_BACK)
                    secondary += BodyZone.GLUTES
                }
                else -> Unit
            }
        }

        val result = mutableListOf<Triple<BodyZone, Double, String>>()
        primary.forEach { result += Triple(it, BodyAnatomyConstants.PRIMARY_WEIGHT, "Primary") }
        secondary.filter { it !in primary }.forEach {
            result += Triple(it, BodyAnatomyConstants.SECONDARY_WEIGHT, "Secondary")
        }
        return result
    }

    private fun estimateSessionUnits(record: ActivityRecord): Double {
        val rpeFactor = 1.0 + (((record.rpe ?: 6) - 5).coerceIn(0, 5) * 0.12)
        val raw = when {
            record.sets != null && record.reps != null -> max(1.0, record.sets!! * (record.reps!! / 10.0))
            record.measurementType == MeasurementType.REPETITIONS -> max(1.0, record.quantity / 12.0)
            record.measurementType == MeasurementType.SETS -> max(1.0, record.quantity)
            record.durationSeconds != null -> max(1.0, record.durationSeconds!! / 600.0)
            else -> max(1.0, record.quantity / 15.0)
        }
        return raw * rpeFactor
    }

    private fun findBestRecordForZone(
        zone: BodyZone,
        zoneLogs: List<ActivityRecord>,
        allRecords: List<PersonalRecord>
    ): PersonalRecord? {
        if (zoneLogs.isEmpty()) return null
        val titles = zoneLogs.map { it.title }.toSet()
        return allRecords
            .filter { it.exerciseTitle in titles }
            .maxByOrNull { it.maxSingleQuantity }
            ?: run {
                val best = zoneLogs.maxByOrNull { it.quantity } ?: return null
                PersonalRecord(
                    exerciseTitle = best.title,
                    category = best.category,
                    maxSingleQuantity = best.quantity,
                    unitLabel = best.unitLabel,
                    maxWeightKg = best.weightKg,
                    maxDurationSeconds = best.durationSeconds,
                    achievedAtUtc = best.occurredAtUtc,
                    zoneId = best.zoneId
                )
            }
    }
}
