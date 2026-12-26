package com.futureme.core.domain

import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.ReverseTargetAnalysis
import com.futureme.core.model.TargetFeasibility
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.max

/**
 * Computes reverse daily/weekly targets and safety guardrails for a Challenge.
 * Never prescribes unsafe catch-up spikes after missed days.
 */
class ReverseTargetCalculator {

    fun analyze(
        challenge: Challenge,
        asOfDate: LocalDate,
        trailing14DayAverage: Double? = null
    ): ReverseTargetAnalysis {
        val startDate = LocalDate.parse(challenge.startDateIso)
        val deadlineDate = LocalDate.parse(challenge.deadlineDateIso)

        val totalDays = max(1L, TimezoneDateRange.inclusiveDaysBetween(startDate, deadlineDate))
        val elapsedDays = when {
            asOfDate.isBefore(startDate) -> 0L
            asOfDate.isAfter(deadlineDate) -> totalDays
            else -> TimezoneDateRange.inclusiveDaysBetween(startDate, asOfDate)
        }
        val remainingDays = if (asOfDate.isAfter(deadlineDate)) {
            0L
        } else {
            val effectiveStart = if (asOfDate.isBefore(startDate)) startDate else asOfDate
            TimezoneDateRange.inclusiveDaysBetween(effectiveStart, deadlineDate)
        }

        val remainingQuantity = max(0.0, challenge.targetQuantity - challenge.completedQuantity)
        val expectedByNow = (challenge.targetQuantity * (elapsedDays.toDouble() / totalDays.toDouble()))
            .coerceIn(0.0, challenge.targetQuantity)
        val paceDelta = challenge.completedQuantity - expectedByNow

        val requiredDailyAvg = if (remainingQuantity <= 0.0) {
            0.0
        } else {
            remainingQuantity / max(1L, remainingDays).toDouble()
        }
        val requiredWeeklyAvg = requiredDailyAvg * 7.0

        val effectiveBaseline = trailing14DayAverage?.takeIf { it > 0.0 }
        val projectedDate = if (remainingQuantity <= 0.0) {
            asOfDate.toString()
        } else if (effectiveBaseline != null) {
            val daysNeeded = ceil(remainingQuantity / effectiveBaseline).toLong()
            asOfDate.plusDays(daysNeeded).toString()
        } else {
            null
        }

        val safeCap = challenge.maxSafeDailyCap
        val exceedsSafeCap = safeCap != null &&
            safeCap > 0.0 &&
            requiredDailyAvg > safeCap

        val exceedsBaselineSpike = effectiveBaseline != null &&
            requiredDailyAvg > effectiveBaseline * 1.75

        val plannedDailyBaseline = challenge.targetQuantity / totalDays.toDouble()
        val significantlyAbovePlan = requiredDailyAvg > plannedDailyBaseline * 1.5

        val (feasibility, safetyMessage) = when {
            remainingQuantity <= 0.0 || challenge.status == ChallengeStatus.COMPLETED -> {
                TargetFeasibility.COMPLETED to null
            }
            remainingDays == 0L -> {
                TargetFeasibility.DEADLINE_PASSED to
                    "Deadline reached with ${formatQty(remainingQuantity)} ${challenge.unitLabel} remaining. Extend deadline or adjust target safely."
            }
            exceedsSafeCap -> {
                TargetFeasibility.OVERLOADED to
                    "Required ${formatQty(requiredDailyAvg)}/day exceeds your safe daily cap (${formatQty(safeCap!!)}). Consider extending your deadline."
            }
            exceedsBaselineSpike -> {
                TargetFeasibility.OVERLOADED to
                    "Required ${formatQty(requiredDailyAvg)}/day is >1.75x your 14-day pace. Avoid sudden spikes—adjust target or deadline."
            }
            significantlyAbovePlan -> {
                TargetFeasibility.STRETCHED to
                    "Pace increased to ${formatQty(requiredDailyAvg)}/day. Keep sessions sustainable or adjust deadline."
            }
            else -> TargetFeasibility.ON_PACE to null
        }

        return ReverseTargetAnalysis(
            challengeId = challenge.id,
            targetQuantity = challenge.targetQuantity,
            completedQuantity = challenge.completedQuantity,
            remainingQuantity = remainingQuantity,
            totalDays = totalDays,
            elapsedDays = elapsedDays,
            remainingDays = remainingDays,
            requiredDailyAverage = requiredDailyAvg,
            requiredWeeklyAverage = requiredWeeklyAvg,
            expectedCompletedByNow = expectedByNow,
            paceDelta = paceDelta,
            trailingDailyAverage14d = trailing14DayAverage,
            projectedCompletionDateIso = projectedDate,
            feasibility = feasibility,
            safetyMessage = safetyMessage
        )
    }

    private fun formatQty(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString() else String.format("%.1f", value)
}
