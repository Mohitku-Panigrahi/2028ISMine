package com.futureme.core.domain

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.MovementPattern
import com.futureme.core.model.MuscleBalanceSummary
import com.futureme.core.model.MuscleExposure
import com.futureme.core.model.MuscleGroup
import com.futureme.core.model.PersonalRecord
import java.time.LocalDate
import kotlin.math.max

/**
 * Extracts Personal Records (PRs) from real recorded activities.
 * PRs are never decremented during inactivity or rest.
 */
class PersonalRecordCalculator {
    fun computeRecords(activities: List<ActivityRecord>): List<PersonalRecord> {
        val active = activities.filter { !it.isSuperseded }
        if (active.isEmpty()) return emptyList()

        return active.groupBy { it.title.trim().lowercase() to it.unitLabel.trim().lowercase() }
            .values
            .mapNotNull { group ->
                val bestByQty = group.maxByOrNull { it.quantity } ?: return@mapNotNull null
                val maxWeight = group.mapNotNull { it.weightKg }.maxOrNull()
                val maxDuration = group.mapNotNull { it.durationSeconds }.maxOrNull()
                PersonalRecord(
                    exerciseTitle = bestByQty.title,
                    category = bestByQty.category,
                    maxSingleQuantity = bestByQty.quantity,
                    unitLabel = bestByQty.unitLabel,
                    maxWeightKg = maxWeight,
                    maxDurationSeconds = maxDuration,
                    achievedAtUtc = bestByQty.occurredAtUtc,
                    zoneId = bestByQty.zoneId
                )
            }
            .sortedByDescending { it.achievedAtUtc }
    }
}

/**
 * Analyzes trailing muscle-group exposure & push/pull balance from logged workouts.
 */
class MuscleBalanceAnalyzer {
    fun analyze(
        activities: List<ActivityRecord>,
        asOfDate: LocalDate,
        windowDays: Int = 14
    ): MuscleBalanceSummary {
        val cutoffDate = asOfDate.minusDays(max(1, windowDays).toLong() - 1L)
        val windowed = activities.filter { record ->
            !record.isSuperseded &&
                record.category == ActivityCategory.STRENGTH &&
                !TimezoneDateRange.toLocalDate(record.occurredAtUtc, record.zoneId).isBefore(cutoffDate)
        }

        val scores = linkedMapOf<MuscleGroup, Double>()
        var pushScore = 0.0
        var pullScore = 0.0
        var lowerScore = 0.0

        for (record in windowed) {
            val weight = (record.sets?.toDouble() ?: 1.0).coerceAtLeast(1.0)
            if (record.primaryMuscle != MuscleGroup.NONE && record.primaryMuscle != MuscleGroup.UNCLASSIFIED) {
                scores[record.primaryMuscle] = (scores[record.primaryMuscle] ?: 0.0) + weight
            }
            for (sec in record.secondaryMuscles) {
                if (sec != MuscleGroup.NONE && sec != MuscleGroup.UNCLASSIFIED) {
                    scores[sec] = (scores[sec] ?: 0.0) + (weight * 0.5)
                }
            }

            when (record.movementPattern) {
                MovementPattern.PUSH -> pushScore += weight
                MovementPattern.PULL -> pullScore += weight
                MovementPattern.SQUAT, MovementPattern.HINGE -> lowerScore += weight
                else -> Unit
            }
        }

        val notice = when {
            pushScore >= 4.0 && pullScore == 0.0 ->
                "Recent strength logs focus on pushing ($pushScore weighted sets) with 0 pulling sets. Consider adding rows or pull-ups for joint balance."
            pushScore >= 4.0 && pullScore > 0.0 && pushScore > pullScore * 2.0 ->
                "Push volume (${pushScore.toInt()}) is >2x pull volume (${pullScore.toInt()}) over the last $windowDays days. Consider balancing with pulling movements."
            else -> null
        }

        val exposures = scores.entries
            .sortedByDescending { it.value }
            .map { MuscleExposure(muscleGroup = it.key, weightedSets = it.value) }

        return MuscleBalanceSummary(
            windowDays = windowDays,
            exposures = exposures,
            pushScore = pushScore,
            pullScore = pullScore,
            lowerBodyScore = lowerScore,
            imbalanceNotice = notice
        )
    }
}
