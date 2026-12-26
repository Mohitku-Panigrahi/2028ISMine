package com.futureme.core.intelligence

import com.futureme.core.domain.TimezoneDateRange
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.BaselineEvaluationReport
import kotlin.math.abs

/**
 * Chronological walk-forward holdout evaluator (past -> future, zero leakage).
 * Compares 14-day rolling statistical pace prediction against a naive cumulative-mean baseline,
 * and enforces the gate for optional L4 on-device ML (>= 30 days + measurable MAE gain).
 */
class ForecastEvaluator {

    companion object {
        const val MIN_ML_ELIGIBLE_DAYS = 30
    }

    fun evaluate(
        activities: List<ActivityRecord>,
        minHistoryDays: Int = GoalForecastEngine.MIN_USABLE_HISTORY_DAYS
    ): BaselineEvaluationReport? {
        val requiredDays = minHistoryDays.coerceIn(7, 60)
        val valid = activities.filter { !it.isSuperseded }
        if (valid.isEmpty()) return null

        val dailyTotals = valid
            .groupBy { TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId) }
            .mapValues { (_, list) -> list.sumOf { it.quantity } }
            .toSortedMap()

        val distinctActiveDays = dailyTotals.size
        if (distinctActiveDays < requiredDays) return null

        val firstDate = dailyTotals.firstKey()
        val lastDate = dailyTotals.lastKey()
        val calendarSeries = mutableListOf<Double>()
        var cursor = firstDate
        while (!cursor.isAfter(lastDate)) {
            calendarSeries += (dailyTotals[cursor] ?: 0.0)
            cursor = cursor.plusDays(1)
        }

        val warmupDays = requiredDays
        if (calendarSeries.size <= warmupDays) {
            return BaselineEvaluationReport(
                evaluatedSamples = 0,
                distinctHistoryDays = distinctActiveDays,
                statisticalMae = 0.0,
                naiveBaselineMae = 0.0,
                beatsNaiveBaseline = false,
                mlEligible = false,
                summary = "Chronological holdout needs > $warmupDays calendar days to score step-ahead accuracy."
            )
        }

        var statAbsErrSum = 0.0
        var naiveAbsErrSum = 0.0
        var samples = 0

        // Walk forward strictly chronologically: predict day t using only days [0 .. t-1]
        for (t in warmupDays until calendarSeries.size) {
            val actual = calendarSeries[t]
            val trailing14 = calendarSeries.subList(t - warmupDays, t).average()
            val cumulativeNaive = calendarSeries.subList(0, t).average()

            statAbsErrSum += abs(actual - trailing14)
            naiveAbsErrSum += abs(actual - cumulativeNaive)
            samples++
        }

        val statMae = statAbsErrSum / samples.toDouble()
        val naiveMae = naiveAbsErrSum / samples.toDouble()
        val beatsNaive = statMae < naiveMae
        val mlEligible = distinctActiveDays >= MIN_ML_ELIGIBLE_DAYS && beatsNaive

        val summary = buildString {
            append("Holdout accuracy check ($samples days): rolling pace error ${String.format("%.2f", statMae)} vs simple average ${String.format("%.2f", naiveMae)}. ")
            append(
                if (mlEligible) {
                    "Enough consistent data exists for advanced personal trends."
                } else {
                    "Using transparent rolling statistics while baseline accuracy matures."
                }
            )
        }

        return BaselineEvaluationReport(
            evaluatedSamples = samples,
            distinctHistoryDays = distinctActiveDays,
            statisticalMae = statMae,
            naiveBaselineMae = naiveMae,
            beatsNaiveBaseline = beatsNaive,
            mlEligible = mlEligible,
            summary = summary
        )
    }
}
