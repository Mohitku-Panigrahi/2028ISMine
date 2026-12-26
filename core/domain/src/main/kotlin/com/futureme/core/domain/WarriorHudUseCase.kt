package com.futureme.core.domain

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.DayConsistencyState
import com.futureme.core.model.DisciplineProgressSummary
import com.futureme.core.model.FutureSelfWarning
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.MissionHudCardState
import com.futureme.core.model.MissionRank
import com.futureme.core.model.PillarBalanceMetrics
import com.futureme.core.model.ReadinessAssessment
import com.futureme.core.model.ReadinessLevel
import com.futureme.core.model.ReverseTargetAnalysis
import com.futureme.core.model.WarningTone
import com.futureme.core.model.WarriorHudSummary
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure-Kotlin mission-driven HUD telemetry calculator.
 * Keeps progression transparent without arbitrary cross-category XP multipliers,
 * honors Rest/Recovery as progress, and avoids shame/guilt language.
 */
class WarriorHudUseCase {

    private data class PromptEntry(val quote: String, val attribution: String)

    private val battlePrompts = listOf(
        PromptEntry(
            "Every focused session today writes the standard your future self stands on.",
            "2028ISMINE"
        ),
        PromptEntry(
            "How long will you wait before demanding the best for yourself? Today's rep begins the shift.",
            "Epictetus · Enchiridion 51"
        ),
        PromptEntry(
            "Ambition is only noise until repeated daily. Let today's logged work speak for itself.",
            "2028ISMINE · Discipline"
        ),
        PromptEntry(
            "Protect your hours with the same discipline you protect your goals. Consistency compounds quietly.",
            "Seneca · Adapted"
        ),
        PromptEntry(
            "Your mind takes the shape of what you repeat daily. Choose deliberate execution.",
            "Marcus Aurelius · Meditations 5.16"
        ),
        PromptEntry(
            "Real transformation is built in ordinary hours when nobody is watching.",
            "2028ISMINE · Focus"
        )
    )

    fun buildSummary(
        challenges: List<Challenge>,
        analysesById: Map<String, ReverseTargetAnalysis>,
        activities: List<ActivityRecord>,
        healthStepsToday: Long?,
        readiness: ReadinessAssessment?,
        isRestModeToday: Boolean,
        asOfDate: LocalDate
    ): WarriorHudSummary {
        val validLogs = activities.filter { !it.isSuperseded }

        val disciplineSummary = computeDisciplineSummary(challenges, validLogs, asOfDate)
        val pillars = computePillars(validLogs, asOfDate)
        val missionCards = challenges
            .filter { it.status == ChallengeStatus.ACTIVE || it.status == ChallengeStatus.PAUSED }
            .mapNotNull { ch ->
                val analysis = analysesById[ch.id] ?: return@mapNotNull null
                buildMissionCard(ch, analysis, validLogs, asOfDate)
            }

        val overallConsistency = if (missionCards.isNotEmpty()) {
            missionCards.map { it.consistencyPercent14 }.average().roundToInt()
        } else {
            val activeDays14 = (0..13).count { offset ->
                val d = asOfDate.minusDays(offset.toLong())
                validLogs.any { TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId) == d }
            }
            ((activeDays14 / 14.0) * 100.0).roundToInt()
        }

        val density28 = (27 downTo 0).map { offset ->
            val d = asOfDate.minusDays(offset.toLong())
            validLogs.count { TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId) == d }
        }

        val manualWalkStepsToday = validLogs
            .filter {
                it.category == ActivityCategory.WALKING_CARDIO &&
                    it.measurementType == MeasurementType.STEPS &&
                    TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId) == asOfDate
            }
            .sumOf { it.quantity.toLong() }

        val todayStepsTotal = max(healthStepsToday ?: 0L, manualWalkStepsToday)

        val warning = selectPrompt(
            validLogs = validLogs,
            missionCards = missionCards,
            readiness = readiness,
            isRestModeToday = isRestModeToday,
            asOfDate = asOfDate
        )

        return WarriorHudSummary(
            disciplineSummary = disciplineSummary,
            pillars = pillars,
            warning = warning,
            activeMissionCards = missionCards,
            overallConsistencyPercent14 = overallConsistency,
            activityDensityMatrix28 = density28,
            todayStepsTotal = todayStepsTotal
        )
    }

    private fun buildMissionCard(
        challenge: Challenge,
        analysis: ReverseTargetAnalysis,
        validLogs: List<ActivityRecord>,
        asOfDate: LocalDate
    ): MissionHudCardState {
        val pct = ((challenge.completedQuantity / max(1.0, challenge.targetQuantity)) * 100.0)
            .roundToInt()
            .coerceIn(0, 100)

        val rank = when {
            pct >= 95 -> MissionRank.TITAN
            pct >= 75 -> MissionRank.SOVEREIGN
            pct >= 50 -> MissionRank.SPARTAN
            pct >= 25 -> MissionRank.VANGUARD
            else -> MissionRank.INITIATE
        }

        val dailyQuota = if (analysis.remainingQuantity <= 0.0) {
            0.0
        } else {
            val baseDaily = ceil(analysis.requiredDailyAverage).coerceAtLeast(1.0)
            challenge.maxSafeDailyCap?.let { minOf(baseDaily, it) } ?: baseDaily
        }

        val chLogs = validLogs.filter { it.challengeId == challenge.id }
        val byDate = chLogs
            .groupBy { TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId) }
            .mapValues { (_, list) -> list.sumOf { it.quantity } }

        val todayLogged = byDate[asOfDate] ?: 0.0
        val todayConquered = dailyQuota > 0.0 && todayLogged >= dailyQuota

        val grid14 = (13 downTo 0).map { offset ->
            val d = asOfDate.minusDays(offset.toLong())
            val qty = byDate[d] ?: 0.0
            when {
                dailyQuota > 0.0 && qty >= dailyQuota -> DayConsistencyState.CONQUERED
                qty > 0.0 && dailyQuota <= 0.0 -> DayConsistencyState.CONQUERED
                qty > 0.0 -> DayConsistencyState.PARTIAL
                else -> DayConsistencyState.UNLOGGED
            }
        }
        val active14 = grid14.count { it != DayConsistencyState.UNLOGGED }
        val consistencyPct14 = ((active14 / 14.0) * 100.0).roundToInt()
        val series7 = (6 downTo 0).map { offset -> byDate[asOfDate.minusDays(offset.toLong())] ?: 0.0 }

        val quickSteps = when {
            challenge.measurementType == MeasurementType.STEPS -> listOf(1000.0, 2500.0, 5000.0)
            challenge.category == ActivityCategory.DSA_CODING -> listOf(1.0, 3.0, 5.0)
            challenge.measurementType == MeasurementType.TIME_MINUTES -> listOf(10.0, 25.0, 45.0)
            challenge.measurementType == MeasurementType.SESSIONS -> listOf(1.0, 2.0, 3.0)
            challenge.targetQuantity >= 500.0 -> listOf(10.0, 25.0, 50.0)
            else -> listOf(5.0, 10.0, 20.0)
        }

        return MissionHudCardState(
            challenge = challenge,
            analysis = analysis,
            rank = rank,
            completionPercent = pct,
            todayLogged = todayLogged,
            dailyQuota = dailyQuota,
            todayConquered = todayConquered,
            consistencyDays14 = active14,
            consistencyPercent14 = consistencyPct14,
            last14DaysGrid = grid14,
            last7DaysSeries = series7,
            quickStepOptions = quickSteps
        )
    }

    private fun computeDisciplineSummary(
        challenges: List<Challenge>,
        validLogs: List<ActivityRecord>,
        asOfDate: LocalDate
    ): DisciplineProgressSummary {
        val activeDays = validLogs
            .map { TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId) }
            .distinct()
            .size
        val completedCount = challenges.count { it.status == ChallengeStatus.COMPLETED }
        val activeCount = challenges.count { it.status == ChallengeStatus.ACTIVE }

        val tierTitle = when {
            activeDays >= 60 || completedCount >= 3 -> "Sovereign"
            activeDays >= 30 || completedCount >= 1 -> "Obsidian Spartan"
            activeDays >= 14 -> "Iron Vanguard"
            activeDays >= 3 -> "Rising Challenger"
            else -> "Initiate"
        }

        val nextMilestone = when {
            activeDays < 14 -> 14f
            activeDays < 30 -> 30f
            activeDays < 60 -> 60f
            else -> 90f
        }
        val prevMilestone = when {
            activeDays < 14 -> 0f
            activeDays < 30 -> 14f
            activeDays < 60 -> 30f
            else -> 60f
        }
        val progress = ((activeDays.toFloat() - prevMilestone) / max(1f, nextMilestone - prevMilestone))
            .coerceIn(0f, 1f)

        return DisciplineProgressSummary(
            distinctActiveDays = activeDays,
            completedMissions = completedCount,
            activeMissions = activeCount,
            totalRecords = validLogs.size,
            tierTitle = tierTitle,
            progressToNextMilestone = progress
        )
    }

    private fun computePillars(validLogs: List<ActivityRecord>, asOfDate: LocalDate): PillarBalanceMetrics {
        val cutoff = asOfDate.minusDays(13)
        val recent = validLogs.filter {
            !TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId).isBefore(cutoff)
        }
        fun distinctDaysFor(predicate: (ActivityRecord) -> Boolean): Float {
            val days = recent.filter(predicate)
                .map { TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId) }
                .distinct()
                .size
            return (days / 14f).coerceIn(0f, 1f)
        }

        val totalDays = recent
            .map { TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId) }
            .distinct()
            .size

        return PillarBalanceMetrics(
            strengthDaysRatio = distinctDaysFor { it.category == ActivityCategory.STRENGTH },
            focusDaysRatio = distinctDaysFor {
                it.category == ActivityCategory.DSA_CODING || it.category == ActivityCategory.COGNITIVE_CHESS
            },
            movementDaysRatio = distinctDaysFor {
                it.category == ActivityCategory.WALKING_CARDIO || it.category == ActivityCategory.MOBILITY_FLEXIBILITY
            },
            overallConsistencyRatio = (totalDays / 14f).coerceIn(0f, 1f)
        )
    }

    private fun selectPrompt(
        validLogs: List<ActivityRecord>,
        missionCards: List<MissionHudCardState>,
        readiness: ReadinessAssessment?,
        isRestModeToday: Boolean,
        asOfDate: LocalDate
    ): FutureSelfWarning {
        if (isRestModeToday || readiness?.level == ReadinessLevel.REST_AND_REASSESS) {
            return FutureSelfWarning(
                headline = "STRATEGIC RECOVERY",
                quote = "Deliberate recovery is part of training, not a setback. Restore capacity and return ready.",
                attribution = "2028ISMINE · Recovery",
                tone = WarningTone.RECOVERY
            )
        }

        val lastDate = validLogs.maxByOrNull { it.occurredAtUtc }?.let {
            TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId)
        }
        if (lastDate != null && ChronoUnit.DAYS.between(lastDate, asOfDate) >= 4L) {
            return FutureSelfWarning(
                headline = "CALM RESTART READY",
                quote = "A break never erases built capacity. One small controlled session puts you back on trajectory.",
                attribution = "2028ISMINE · Comeback",
                tone = WarningTone.COMEBACK
            )
        }

        val conqueredCount = missionCards.count { it.todayConquered }
        if (missionCards.isNotEmpty() && conqueredCount == missionCards.size) {
            return FutureSelfWarning(
                headline = "DAILY QUOTAS COMPLETE",
                quote = "All chosen targets for today are logged. Rest well or bank bonus work cleanly.",
                attribution = "2028ISMINE · Momentum",
                tone = WarningTone.SURGE
            )
        }

        val idx = (asOfDate.dayOfYear % battlePrompts.size).coerceIn(0, battlePrompts.lastIndex)
        val picked = battlePrompts[idx]
        return FutureSelfWarning(
            headline = "TODAY'S FOCUS BRIEF",
            quote = picked.quote,
            attribution = picked.attribution,
            tone = WarningTone.CHALLENGE
        )
    }
}
