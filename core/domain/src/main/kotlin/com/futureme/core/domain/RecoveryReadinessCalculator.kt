package com.futureme.core.domain

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.ReadinessAssessment
import com.futureme.core.model.ReadinessLevel
import com.futureme.core.model.RecoveryCheckIn
import java.time.LocalDate
import kotlin.math.max

/**
 * Transparent, non-diagnostic body readiness estimator.
 * Never claims to measure muscle tissue recovery directly and surfaces missing signals explicitly.
 */
class RecoveryReadinessCalculator {

    fun assess(
        activities: List<ActivityRecord>,
        latestCheckIn: RecoveryCheckIn?,
        asOfDate: LocalDate,
        healthSleepHours: Double? = null,
        healthAvgHeartRateBpm: Long? = null
    ): ReadinessAssessment {
        val signalsUsed = mutableListOf<String>()
        val missingSignals = mutableListOf<String>()

        val active = activities.filter {
            !it.isSuperseded &&
                it.category != ActivityCategory.COGNITIVE_CHESS &&
                it.category != ActivityCategory.DSA_CODING
        }
        val cutoff7d = asOfDate.minusDays(6L)
        val cutoff28d = asOfDate.minusDays(27L)

        val recent7d = active.filter { !TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId).isBefore(cutoff7d) }
        val recent28d = active.filter { !TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId).isBefore(cutoff28d) }

        val load7d = recent7d.sumOf { estimateSessionLoad(it) }
        val weeklyChronicAvg = (recent28d.sumOf { estimateSessionLoad(it) } / 4.0).coerceAtLeast(1.0)
        val acuteChronicRatio = if (recent28d.isEmpty()) 1.0 else load7d / weeklyChronicAvg

        val highIntensityDaysRecent = recent7d
            .filter { (it.rpe ?: 0) >= 8 || it.category == ActivityCategory.STRENGTH }
            .map { TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId) }
            .distinct()
            .size

        if (recent7d.isNotEmpty()) {
            signalsUsed += "${recent7d.size} activity log(s) in last 7 days"
        } else {
            missingSignals += "Recent workout load logs"
        }

        val effectiveSleep = latestCheckIn?.sleepHours ?: healthSleepHours
        if (effectiveSleep != null) {
            signalsUsed += "Sleep (${String.format("%.1f", effectiveSleep)}h)"
        } else {
            missingSignals += "Sleep duration"
        }

        if (latestCheckIn != null) {
            signalsUsed += "Check-in (energy ${latestCheckIn.energy}/5, fatigue ${latestCheckIn.fatigue}/5, soreness ${latestCheckIn.soreness}/5)"
        } else {
            missingSignals += "Manual soreness/fatigue/energy check-in"
        }

        if (healthAvgHeartRateBpm != null) {
            signalsUsed += "24h avg HR ($healthAvgHeartRateBpm bpm)"
        } else {
            missingSignals += "Heart rate trend"
        }

        // Compute transparent readiness score (0..100, neutral baseline 75 when no stressors)
        var score = 78
        if (acuteChronicRatio > 1.5 && recent28d.size >= 4) score -= 18
        else if (acuteChronicRatio > 1.25 && recent28d.size >= 4) score -= 8

        if (highIntensityDaysRecent >= 5) score -= 15
        else if (highIntensityDaysRecent >= 4) score -= 8

        if (effectiveSleep != null) {
            when {
                effectiveSleep < 5.5 -> score -= 25
                effectiveSleep < 6.5 -> score -= 12
                effectiveSleep >= 7.5 -> score += 6
            }
        }

        if (latestCheckIn != null) {
            if (latestCheckIn.fatigue >= 4) score -= 15
            if (latestCheckIn.soreness >= 4) score -= 12
            if (latestCheckIn.energy <= 2) score -= 15
            if (latestCheckIn.energy >= 4 && latestCheckIn.fatigue <= 2) score += 8
        }

        val bounded = score.coerceIn(10, 100)
        val (level, headline, guidance) = when {
            bounded < 45 || (effectiveSleep != null && effectiveSleep < 5.0) -> Triple(
                ReadinessLevel.REST_AND_REASSESS,
                "Consider resting and reassessing",
                "Fatigue/sleep signals suggest prioritizing rest or gentle mobility today instead of heavy loading."
            )
            bounded < 62 -> Triple(
                ReadinessLevel.INSUFFICIENT_RECOVERY,
                "Recovery may be insufficient",
                "Recent load or fatigue looks elevated. Consider scaling intensity down or taking a rest day."
            )
            bounded < 75 -> Triple(
                ReadinessLevel.LIGHTER_SESSION,
                "Consider a lighter session",
                "Moderate readiness. Technical practice, walking, or lower volume fits well today."
            )
            else -> Triple(
                ReadinessLevel.READY_NORMAL,
                "Ready for normal training",
                "No overload or acute recovery deficit detected in available signals."
            )
        }

        val confidence = when {
            signalsUsed.size >= 3 -> "Moderate confidence (${signalsUsed.size} signals)"
            signalsUsed.isNotEmpty() -> "Low-to-moderate confidence (missing ${missingSignals.take(2).joinToString(", ")})"
            else -> "Low confidence — log activity or a 10s check-in to personalize readiness"
        }

        return ReadinessAssessment(
            level = level,
            headline = headline,
            guidance = guidance,
            confidenceLabel = confidence,
            signalsUsed = signalsUsed,
            missingSignals = missingSignals,
            disclaimer = "Readiness estimate for training pacing only — does not directly measure muscle recovery or diagnose medical conditions."
        )
    }

    private fun estimateSessionLoad(record: ActivityRecord): Double {
        val durationMin = (record.durationSeconds?.toDouble()?.div(60.0))
            ?: when (record.category) {
                ActivityCategory.STRENGTH -> max(10.0, (record.sets?.toDouble() ?: 3.0) * 4.0)
                ActivityCategory.WALKING_CARDIO -> if (record.quantity > 100) record.quantity / 100.0 else record.quantity
                else -> 15.0
            }
        val rpeFactor = (record.rpe?.toDouble() ?: 5.0) / 5.0
        return durationMin * rpeFactor
    }
}
