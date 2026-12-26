package com.futureme.core.intelligence

import com.futureme.core.domain.TimezoneDateRange
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeForecastBand
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.ForecastConfidence
import com.futureme.core.model.TrendDirection
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Pure-Kotlin L2 statistical forecast engine.
 * Strictly suppresses forecasts below 14 distinct usable active days.
 */
class GoalForecastEngine {

    companion object {
        const val MIN_USABLE_HISTORY_DAYS = 14
        private const val MAX_PROJECTION_HORIZON_DAYS = 3650L
    }

    fun forecastChallenge(
        challenge: Challenge,
        activities: List<ActivityRecord>,
        usableHistoryDays: Int,
        asOfDate: LocalDate,
        minHistoryDays: Int = MIN_USABLE_HISTORY_DAYS
    ): ChallengeForecastBand {
        val requiredDays = minHistoryDays.coerceIn(7, 60)
        val relevant = activities
            .filter { !it.isSuperseded && it.challengeId == challenge.id }
            .sortedBy { it.occurredAtUtc }

        val dailyTotals14 = buildDailySeries(relevant, asOfDate, days = 14)
        val mean14 = dailyTotals14.average()
        val stdDev14 = sampleStdDev(dailyTotals14, mean14)
        val mean7 = dailyTotals14.takeLast(7).average()
        val slope = ordinaryLeastSquaresSlope(dailyTotals14)

        val trendDirection = when {
            usableHistoryDays < requiredDays -> TrendDirection.INSUFFICIENT_DATA
            mean14 <= 0.0 -> TrendDirection.DECLINING
            slope > max(0.05, mean14 * 0.03) -> TrendDirection.IMPROVING
            slope < -max(0.05, mean14 * 0.03) -> TrendDirection.DECLINING
            else -> TrendDirection.STEADY
        }

        val provenance = if (relevant.isEmpty()) {
            "No logged activity yet for ${challenge.title}."
        } else {
            val startWin = asOfDate.minusDays(13)
            "${relevant.size} logged entries across $usableHistoryDays active days ($startWin to $asOfDate)."
        }

        if (usableHistoryDays < requiredDays) {
            return ChallengeForecastBand(
                challengeId = challenge.id,
                challengeTitle = challenge.title,
                unitLabel = challenge.unitLabel,
                isSufficient = false,
                activeHistoryDays = usableHistoryDays,
                trailing7DayMean = mean7,
                trailing14DayMean = mean14,
                trailing14DayStdDev = stdDev14,
                trendDirection = TrendDirection.INSUFFICIENT_DATA,
                trendSlopePerDay = slope,
                optimisticDateIso = null,
                likelyDateIso = null,
                conservativeDateIso = null,
                willMeetDeadlineLikely = false,
                confidence = ForecastConfidence.SUPPRESSED,
                suppressionReason = "Building baseline ($usableHistoryDays/$requiredDays active days). Forecasts unlock at $requiredDays days.",
                provenanceSummary = provenance
            )
        }

        val remaining = max(0.0, challenge.targetQuantity - challenge.completedQuantity)
        val deadlineDate = LocalDate.parse(challenge.deadlineDateIso)

        if (remaining <= 0.0 || challenge.status == ChallengeStatus.COMPLETED) {
            val doneIso = asOfDate.toString()
            return ChallengeForecastBand(
                challengeId = challenge.id,
                challengeTitle = challenge.title,
                unitLabel = challenge.unitLabel,
                isSufficient = true,
                activeHistoryDays = usableHistoryDays,
                trailing7DayMean = mean7,
                trailing14DayMean = mean14,
                trailing14DayStdDev = stdDev14,
                trendDirection = trendDirection,
                trendSlopePerDay = slope,
                optimisticDateIso = doneIso,
                likelyDateIso = doneIso,
                conservativeDateIso = doneIso,
                willMeetDeadlineLikely = true,
                confidence = ForecastConfidence.HIGH,
                suppressionReason = null,
                provenanceSummary = provenance
            )
        }

        // Blend trailing 14d mean with modest recency/slope signal clamped to realistic bounds.
        val likelyPace = max(0.0, mean14 + (slope * 2.0)).let { blended ->
            if (mean14 <= 0.0) 0.0 else blended.coerceIn(mean14 * 0.5, mean14 * 1.5)
        }
        val optimisticPace = if (likelyPace <= 0.0) 0.0 else likelyPace + (0.5 * stdDev14)
        val conservativePace = max(0.0, likelyPace - (0.5 * stdDev14))

        val optimisticDate = projectDate(asOfDate, remaining, optimisticPace)
        val likelyDate = projectDate(asOfDate, remaining, likelyPace)
        val conservativeDate = projectDate(asOfDate, remaining, conservativePace)

        val willMeetDeadline = likelyDate != null && !LocalDate.parse(likelyDate).isAfter(deadlineDate)
        val confidence = classifyConfidence(mean14, stdDev14, dailyTotals14.count { it > 0.0 })

        return ChallengeForecastBand(
            challengeId = challenge.id,
            challengeTitle = challenge.title,
            unitLabel = challenge.unitLabel,
            isSufficient = true,
            activeHistoryDays = usableHistoryDays,
            trailing7DayMean = mean7,
            trailing14DayMean = mean14,
            trailing14DayStdDev = stdDev14,
            trendDirection = trendDirection,
            trendSlopePerDay = slope,
            optimisticDateIso = optimisticDate,
            likelyDateIso = likelyDate,
            conservativeDateIso = conservativeDate,
            willMeetDeadlineLikely = willMeetDeadline,
            confidence = confidence,
            suppressionReason = null,
            provenanceSummary = provenance
        )
    }

    internal fun buildDailySeries(
        records: List<ActivityRecord>,
        asOfDate: LocalDate,
        days: Int
    ): List<Double> {
        val grouped = records
            .filter { !it.isSuperseded }
            .groupBy { TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId) }
            .mapValues { (_, list) -> list.sumOf { it.quantity } }

        return (days - 1 downTo 0).map { offset ->
            grouped[asOfDate.minusDays(offset.toLong())] ?: 0.0
        }
    }

    private fun projectDate(asOfDate: LocalDate, remaining: Double, pacePerDay: Double): String? {
        if (pacePerDay <= 1e-6) return null
        val daysNeeded = ceil(remaining / pacePerDay).toLong().coerceIn(1L, MAX_PROJECTION_HORIZON_DAYS)
        return asOfDate.plusDays(daysNeeded).toString()
    }

    private fun sampleStdDev(values: List<Double>, mean: Double): Double {
        if (values.size <= 1) return 0.0
        val variance = values.sumOf { (it - mean) * (it - mean) } / (values.size - 1).toDouble()
        return sqrt(variance)
    }

    private fun ordinaryLeastSquaresSlope(values: List<Double>): Double {
        val n = values.size
        if (n <= 1) return 0.0
        val xMean = (n - 1) / 2.0
        val yMean = values.average()
        var num = 0.0
        var den = 0.0
        for (i in 0 until n) {
            val dx = i - xMean
            num += dx * (values[i] - yMean)
            den += dx * dx
        }
        return if (den <= 1e-9) 0.0 else num / den
    }

    private fun classifyConfidence(mean: Double, stdDev: Double, activeDaysInWindow: Int): ForecastConfidence {
        if (mean <= 0.0 || activeDaysInWindow < 3) return ForecastConfidence.LOW
        val cv = stdDev / mean
        return when {
            activeDaysInWindow >= 9 && cv <= 0.6 -> ForecastConfidence.HIGH
            activeDaysInWindow >= 5 && cv <= 1.2 -> ForecastConfidence.MODERATE
            else -> ForecastConfidence.LOW
        }
    }
}
