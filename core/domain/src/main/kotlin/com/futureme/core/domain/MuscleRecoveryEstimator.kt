package com.futureme.core.domain

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.BodyZone
import com.futureme.core.model.BodyZoneLoadRecord
import com.futureme.core.model.MuscleReadinessState
import com.futureme.core.model.MuscleZoneRecoveryEstimate
import com.futureme.core.model.RecoveryCheckIn
import java.time.LocalDate
import kotlin.math.max

/**
 * Transparent per-muscle-group recovery estimator (Phase 11).
 * Never claims biological muscle healing or fixed 24h/48h automatic clearance.
 * Evaluates each BodyZone independently using training load, elapsed time, intensity,
 * user check-ins, performance trajectory, and contextual Health Connect sleep/HR.
 */
class MuscleRecoveryEstimator {

    fun estimateForZone(
        zone: BodyZone,
        recent14dEntries: List<Pair<ActivityRecord, BodyZoneLoadRecord>>,
        load7d: Double,
        nowUtc: Long,
        asOfDate: LocalDate,
        latestCheckIn: RecoveryCheckIn?,
        healthSleepHours: Double?,
        healthAvgHeartRateBpm: Long?
    ): MuscleZoneRecoveryEstimate {
        if (recent14dEntries.isEmpty()) {
            return MuscleZoneRecoveryEstimate(
                zone = zone,
                readinessState = MuscleReadinessState.INSUFFICIENT_DATA,
                confidenceLabel = "Low (no zone records)",
                reasoning = listOf("No recorded strength or targeted activity involving ${zone.displayName} in the last 14 days."),
                missingSignals = listOf("${zone.displayName} session logs"),
                suggestion = "Log exercises targeting ${zone.displayName} to calibrate estimates for this zone."
            )
        }

        val reasoning = mutableListOf<String>()
        val missing = mutableListOf<String>()

        val latestEntry = recent14dEntries.maxByOrNull { it.first.occurredAtUtc }!!
        val latestRecord = latestEntry.first
        val hoursSinceLast = max(0.0, (nowUtc - latestRecord.occurredAtUtc) / 3_600_000.0)
        val lastDate = TimezoneDateRange.toLocalDate(latestRecord.occurredAtUtc, latestRecord.zoneId)

        val recencyText = when {
            lastDate == asOfDate -> "Trained today (${latestRecord.title})"
            hoursSinceLast < 36.0 -> "Last trained ~${hoursSinceLast.toInt()}h ago (${latestRecord.title})"
            else -> "Last trained ${(hoursSinceLast / 24.0).toInt()} day(s) ago (${latestRecord.title})"
        }
        reasoning += recencyText

        val highIntensityHit = recent14dEntries.any { (rec, load) ->
            load.contributionRole == "Primary" && ((rec.rpe ?: 0) >= 8 || rec.quantity >= 40.0)
        }

        val effectiveSleep = latestCheckIn?.sleepHours ?: healthSleepHours
        if (effectiveSleep != null) {
            reasoning += "Sleep context: ${String.format("%.1f", effectiveSleep)}h"
        } else {
            missing += "Sleep duration"
        }

        if (latestCheckIn != null) {
            reasoning += "Check-in: soreness ${latestCheckIn.soreness}/5, fatigue ${latestCheckIn.fatigue}/5, energy ${latestCheckIn.energy}/5"
        } else {
            missing += "Manual soreness/fatigue check-in"
        }

        if (healthAvgHeartRateBpm != null && recent14dEntries.size >= 2) {
            reasoning += "Heart rate context: $healthAvgHeartRateBpm bpm avg"
        } else if (healthAvgHeartRateBpm == null) {
            missing += "Heart rate trend"
        }

        val severeSystemicFatigue = (effectiveSleep != null && effectiveSleep < 5.5) ||
            (latestCheckIn != null && (latestCheckIn.soreness >= 4 || latestCheckIn.fatigue >= 4 || latestCheckIn.energy <= 2))
        val elevatedRhr = healthAvgHeartRateBpm != null && healthAvgHeartRateBpm >= 85L && load7d >= 12.0

        val state: MuscleReadinessState
        val suggestion: String

        when {
            // Same-day / very fresh session + heavy primary exposure
            (hoursSinceLast < 20.0 && load7d >= 12.0) || (load7d >= 22.0 && hoursSinceLast < 40.0) -> {
                state = MuscleReadinessState.RECOVERY_IN_PROGRESS
                suggestion = "Allow time before another heavy ${zone.displayName.lowercase()} session, or train a less-loaded zone."
            }
            severeSystemicFatigue || elevatedRhr -> {
                state = MuscleReadinessState.LIGHTER_ACTIVITY_SUGGESTED
                suggestion = "Check-in or sleep signals suggest lighter volume, mobility, or resting ${zone.displayName.lowercase()} today."
            }
            hoursSinceLast < 24.0 && highIntensityHit -> {
                state = MuscleReadinessState.LIGHTER_ACTIVITY_SUGGESTED
                suggestion = "High-effort stimulus logged recently; keep intensity controlled or switch to a fresher zone."
            }
            // Light stimulus with no negative sleep/fatigue signals stays favourable to align with global readiness
            (load7d < 6.0 && !severeSystemicFatigue && !highIntensityHit) ||
                (hoursSinceLast >= 40.0 && !severeSystemicFatigue) ||
                (load7d < 8.0 && hoursSinceLast >= 20.0) -> {
                state = MuscleReadinessState.READINESS_FAVOURABLE
                suggestion = "Estimated readiness looks favourable for normal progressive training if your warm-up feels good."
            }
            else -> {
                state = MuscleReadinessState.LIGHTER_ACTIVITY_SUGGESTED
                suggestion = "Moderate recent load logged; pace effort by how your warm-up feels."
            }
        }

        val confidence = when {
            latestCheckIn != null && effectiveSleep != null && recent14dEntries.size >= 3 ->
                "Moderate (logs + sleep + check-in)"
            latestCheckIn != null || recent14dEntries.size >= 3 ->
                "Preliminary (partial signals)"
            else ->
                "Low (minimal zone history)"
        }

        // Preserve non-diagnostic uncertainty transparency
        val mobilityOnly = recent14dEntries.all { it.first.category == ActivityCategory.MOBILITY_FLEXIBILITY }
        if (mobilityOnly) {
            reasoning += "Mobility drills carry lower mechanical strain than heavy resistance sets."
        }

        return MuscleZoneRecoveryEstimate(
            zone = zone,
            readinessState = state,
            confidenceLabel = confidence,
            reasoning = reasoning,
            missingSignals = missing,
            suggestion = suggestion
        )
    }
}
