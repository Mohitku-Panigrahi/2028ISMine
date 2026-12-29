package com.futureme.core.domain

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.BenchmarkComparison
import com.futureme.core.model.BookDayPage
import com.futureme.core.model.BookReflectionRecord
import com.futureme.core.model.Challenge
import com.futureme.core.model.ComparableBenchmarkRecord
import com.futureme.core.model.DayResult
import com.futureme.core.model.EventEnvelope
import com.futureme.core.model.EventSource
import com.futureme.core.model.EvolutionOverview
import com.futureme.core.model.MuscleSorenessRecord
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Pure-Kotlin Step 6 engine:
 * - Separates Activity, Consistency, and Comparable Benchmark Improvement (no arbitrary life score).
 * - Requires >= 2 comparable benchmark records (ideal cadence: 14-28 days apart) to claim improvement.
 * - Builds daily Book pages strictly from recorded events, duel evaluations, soreness logs, and user reflections.
 */
class BookAndBenchmarksEngine(
    private val duelEngine: DuelEngine = DuelEngine()
) {

    fun buildEvolutionOverview(
        activities: List<ActivityRecord>,
        challenges: List<Challenge>,
        benchmarks: List<ComparableBenchmarkRecord>,
        events: List<EventEnvelope>,
        today: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): EvolutionOverview {
        val validLogs = activities.filter { !it.isSuperseded }
        val strengthCount = validLogs.count { it.category == ActivityCategory.STRENGTH }
        val cardioCount = validLogs.count { it.category == ActivityCategory.WALKING_CARDIO }
        val mindCount = validLogs.count {
            it.category == ActivityCategory.DSA_CODING || it.category == ActivityCategory.COGNITIVE_CHESS
        }
        val otherCount = validLogs.size - strengthCount - cardioCount - mindCount
        val activitySummary = "${validLogs.size} total logs ($strengthCount strength, $cardioCount walking/cardio, $mindCount cognitive/DSA, $otherCount mobility/skill)"

        val windowStart = today.minusDays(27L)
        val activeDays28d = validLogs
            .map { TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId) }
            .filter { !it.isBefore(windowStart) && !it.isAfter(today) }
            .distinct()
            .size

        var wonCount = 0
        var restCount = 0
        if (challenges.isNotEmpty()) {
            var d = windowStart
            while (!d.isAfter(today)) {
                val eval = duelEngine.evaluateDay(events, targetDate = d, today = today, zoneId = zoneId)
                when (eval.result) {
                    DayResult.WIN -> wonCount++
                    DayResult.REST -> restCount++
                    else -> Unit
                }
                d = d.plusDays(1L)
            }
        }
        val consistencySummary = "$activeDays28d active days in last 28d · $wonCount duels won · $restCount rest days"

        val challengesById = challenges.associateBy { it.id }
        val grouped = benchmarks.groupBy { rec ->
            "${rec.title.trim().lowercase()}|${rec.category.name}|${rec.unitLabel.trim().lowercase()}"
        }
        val comparisons = grouped.entries.map { (key, list) ->
            val asc = list.sortedBy { it.occurredAtUtc }
            val latest = asc.last()
            val linkedChallenge = latest.challengeId?.let { challengesById[it] }
            if (asc.size < 2) {
                BenchmarkComparison(
                    key = key,
                    title = latest.title,
                    category = latest.category,
                    unitLabel = latest.unitLabel,
                    baseline = null,
                    latest = latest,
                    absoluteDelta = null,
                    daysBetween = null,
                    legendTarget = linkedChallenge?.legendTarget,
                    legendLabel = linkedChallenge?.legendLabel,
                    isComparable = false,
                    sufficiencyNote = "Baseline recorded (${formatNum(latest.scoreValue)} ${latest.unitLabel}). Repeat under matching conditions in 14–28 days to verify improvement."
                )
            } else {
                val base = asc.first()
                val baseDate = TimezoneDateRange.toLocalDate(base.occurredAtUtc, base.zoneId)
                val latestDate = TimezoneDateRange.toLocalDate(latest.occurredAtUtc, latest.zoneId)
                val days = ChronoUnit.DAYS.between(baseDate, latestDate).coerceAtLeast(0L)
                val delta = latest.scoreValue - base.scoreValue
                val note = when {
                    days < 14L -> "Logged ${days}d apart (${asc.size} checks). Re-test at 14–28 days for stronger signal."
                    delta > 0.0 -> "+${formatNum(delta)} ${latest.unitLabel} over ${days}d across ${asc.size} comparable checks."
                    delta < 0.0 -> "${formatNum(delta)} ${latest.unitLabel} over ${days}d across ${asc.size} comparable checks."
                    else -> "Matched baseline (${formatNum(latest.scoreValue)} ${latest.unitLabel}) across ${days}d."
                }
                BenchmarkComparison(
                    key = key,
                    title = latest.title,
                    category = latest.category,
                    unitLabel = latest.unitLabel,
                    baseline = base,
                    latest = latest,
                    absoluteDelta = delta,
                    daysBetween = days,
                    legendTarget = linkedChallenge?.legendTarget,
                    legendLabel = linkedChallenge?.legendLabel,
                    isComparable = true,
                    sufficiencyNote = note
                )
            }
        }.sortedByDescending { it.latest.occurredAtUtc }

        return EvolutionOverview(
            activitySummary = activitySummary,
            consistencySummary = consistencySummary,
            activeDays28d = activeDays28d,
            wonDuels28d = wonCount,
            restDays28d = restCount,
            improvementComparisons = comparisons,
            hasComparableImprovementData = comparisons.any { it.isComparable }
        )
    }

    fun buildBookPages(
        events: List<EventEnvelope>,
        activities: List<ActivityRecord>,
        reflections: List<BookReflectionRecord>,
        sorenessLogs: List<MuscleSorenessRecord>,
        today: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
        maxDays: Int = 30
    ): List<BookDayPage> {
        val validLogs = activities.filter { !it.isSuperseded }
        val logsByDate = validLogs.groupBy { TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId).toString() }
        val reflectionsByDate = reflections.associateBy { it.dateIso }
        val sorenessByDate = sorenessLogs.associateBy { it.dateIso }

        val candidateDates = (logsByDate.keys + reflectionsByDate.keys + sorenessByDate.keys + today.toString())
            .mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
            .filter { !it.isAfter(today) }
            .distinct()
            .sortedDescending()
            .take(maxDays)

        return candidateDates.map { date ->
            val dateIso = date.toString()
            val dayLogs = logsByDate[dateIso].orEmpty()
            val reflection = reflectionsByDate[dateIso]
            val soreness = sorenessByDate[dateIso]
            val duel = duelEngine.evaluateDay(events, targetDate = date, today = today, zoneId = zoneId)

            val autoSummary = buildString {
                append("[Auto-Summary] ")
                when (duel.result) {
                    DayResult.WIN -> append("Duel won. ")
                    DayResult.REST -> append(if (duel.hasBackdatedIllness) "Illness rest (Backdated). " else "Rest day preserved. ")
                    DayResult.LOSS -> append("Duel closed below target. ")
                    DayResult.IN_PROGRESS -> append("Duel open until midnight. ")
                    DayResult.NO_RESULT -> append("No duel result. ")
                }
                if (dayLogs.isEmpty()) {
                    append("No activities recorded.")
                } else {
                    val itemsSummary = dayLogs.take(3).joinToString(", ") { act ->
                        val sourceLabel = when (act.source) {
                            EventSource.HEALTH_CONNECT -> " (Auto-synced)"
                            EventSource.BACKFILL -> " (Backfilled)"
                            else -> ""
                        }
                        "${formatNum(act.quantity)} ${act.unitLabel} ${act.title}$sourceLabel"
                    }
                    append(itemsSummary)
                    if (dayLogs.size > 3) append(" (+${dayLogs.size - 3} more)")
                    append(".")
                }
                if (soreness != null && soreness.zoneScores.isNotEmpty()) {
                    val peak = soreness.zoneScores.maxByOrNull { it.value }
                    if (peak != null) {
                        append(" Morning soreness peak: ${peak.key.displayName} (${peak.value}/3).")
                    }
                }
            }

            BookDayPage(
                dateIso = dateIso,
                duelResult = duel.result,
                activities = dayLogs,
                sorenessRecord = soreness,
                userReflection = reflection,
                autoSummaryText = autoSummary,
                hasBackfilledOrBackdatedNote = duel.hasAnyBackfilledEntry || duel.hasBackdatedIllness
            )
        }
    }

    private fun formatNum(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString() else String.format("%.1f", value)
}
