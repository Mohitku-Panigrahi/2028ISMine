package com.futureme.core.domain

import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.DailyMissionTargetRecord
import com.futureme.core.model.DayDuelSummary
import com.futureme.core.model.DayResult
import com.futureme.core.model.EventEnvelope
import com.futureme.core.model.EventPayload
import com.futureme.core.model.EventSource
import com.futureme.core.model.EventType
import com.futureme.core.model.MissionDuelDayState
import com.futureme.core.model.MissionDayStatus
import com.futureme.core.model.MomentumDayBadge
import com.futureme.core.model.MomentumDayBadgeStatus
import com.futureme.core.model.MomentumSummary
import com.futureme.core.model.RestDayRecord
import com.futureme.core.model.RestReason
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.max

/**
 * Pure-Kotlin Duel & My Best engine:
 * - Rival target = highest 7-day rolling daily average within [D-28, D-1], strictly from events
 *   recorded before D began, rounded up, never below the mission's starting target.
 * - Rolling 7-day windows require >= 4 non-rest days; rest days excluded, missed non-rest days = 0.
 * - Days strictly before a mission existed are excluded (not zeros).
 * - Missions created today default to starting tomorrow unless Count Today is enabled (using creation settings).
 * - Normal rest must be recorded before day D ends; Illness rest can be backdated and visibly marked.
 * - Late Health Connect records keep original occurredAt date and are marked auto-synced, never backfilled.
 */
class DuelEngine(
    private val projectionEngine: EventProjectionEngine = EventProjectionEngine()
) {
    companion object {
        const val LOOKBACK_DAYS = 28L
        const val ROLLING_WINDOW_DAYS = 7L
        const val MIN_NON_REST_DAYS_IN_WINDOW = 4
        const val MIN_HISTORY_NON_REST_DAYS = 7
    }

    fun evaluateDay(
        events: List<EventEnvelope>,
        targetDate: LocalDate,
        today: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): DayDuelSummary {
        val currentState = projectionEngine.project(events)
        val supersededIds = events.mapNotNull { it.supersedesEventId }.toSet()
        // Keep full ordered stream here so computeRivalTargetAtStartOfDay filters recordedAtUtc < dayStartUtc
        // BEFORE resolving supersedesEventId.
        val orderedEvents = events
            .sortedWith(compareBy<EventEnvelope> { it.sequenceOrder }.thenBy { it.recordedAtUtc })

        val targetDateIso = targetDate.toString()
        val lockedByChallenge = currentState.dailyTargets
            .filter { it.dateIso == targetDateIso }
            .associateBy { it.challengeId }

        val validRestOnDay = currentState.restDays
            .filter { it.dateIso == targetDateIso && it.isValidOnDay }

        val wholeDayRest = validRestOnDay.firstOrNull { it.challengeId == null }
        val missionRestById = validRestOnDay
            .filter { it.challengeId != null }
            .associateBy { it.challengeId!! }

        val missionStates = mutableListOf<MissionDuelDayState>()

        for (challenge in currentState.challenges) {
            if (challenge.status == ChallengeStatus.DELETED) continue
            if (!wasMissionPresentOnOrBefore(challenge, targetDate, zoneId)) continue
            if (challenge.status != ChallengeStatus.ACTIVE && challenge.status != ChallengeStatus.COMPLETED) {
                // Only evaluate active missions (or missions completed via today's/targetDate's logs)
                val completedLocal = challenge.completedQuantity >= challenge.targetQuantity
                if (!completedLocal) continue
            }

            val createdDate = TimezoneDateRange.toLocalDate(challenge.createdAtUtc, zoneId.id)
            val createdOnTargetDay = createdDate == targetDate
            val eligibleForDuelOnDay = if (createdOnTargetDay) challenge.countTodayEnabled else true

            val dayLogs = currentState.activities.filter { act ->
                !act.isSuperseded &&
                    act.challengeId == challenge.id &&
                    TimezoneDateRange.toLocalDate(act.occurredAtUtc, act.zoneId) == targetDate
            }
            val actualQty = dayLogs.sumOf { it.quantity }
            val lastLoggedQty = dayLogs.maxByOrNull { it.occurredAtUtc }?.quantity

            val recordedAtByActivity = orderedEvents
                .asSequence()
                .filter { it.id !in supersededIds }
                .mapNotNull { env ->
                    val payload = env.payload as? EventPayload.ActivityLogged ?: return@mapNotNull null
                    payload.activityId to env.recordedAtUtc
                }
                .toMap()

            var hasBackfilled = false
            var hasLateAutoSync = false
            for (log in dayLogs) {
                val recAt = recordedAtByActivity[log.id] ?: log.occurredAtUtc
                val recordedLocal = TimezoneDateRange.toLocalDate(recAt, log.zoneId)
                val occurredLocal = TimezoneDateRange.toLocalDate(log.occurredAtUtc, log.zoneId)
                when {
                    log.source == EventSource.HEALTH_CONNECT -> {
                        if (recordedLocal.isAfter(occurredLocal)) hasLateAutoSync = true
                    }
                    log.source == EventSource.BACKFILL || recordedLocal.isAfter(occurredLocal) -> {
                        hasBackfilled = true
                    }
                }
            }

            val missionRest = wholeDayRest ?: missionRestById[challenge.id]
            val locked = lockedByChallenge[challenge.id]
            val rivalTarget = locked?.rivalTarget
                ?: computeRivalTargetAtStartOfDay(
                    orderedAllEvents = orderedEvents,
                    challengeId = challenge.id,
                    targetDate = targetDate,
                    zoneId = zoneId
                )?.first
                ?: EventProjectionEngine.deriveEffectiveStartingTarget(challenge)

            val status = when {
                !eligibleForDuelOnDay -> MissionDayStatus.EXCLUDED_STARTS_TOMORROW
                missionRest != null -> MissionDayStatus.REST
                actualQty >= rivalTarget -> MissionDayStatus.WON
                targetDate.isBefore(today) -> MissionDayStatus.LOST
                else -> MissionDayStatus.OPEN
            }

            missionStates += MissionDuelDayState(
                challenge = challenge,
                dateIso = targetDateIso,
                savedRivalTarget = rivalTarget,
                actualQuantity = actualQty,
                lastLoggedQuantity = lastLoggedQty,
                status = status,
                hasBackfilledLog = hasBackfilled,
                hasLateAutoSync = hasLateAutoSync,
                restRecord = missionRest
            )
        }

        val duelMissions = missionStates.filter { it.status != MissionDayStatus.EXCLUDED_STARTS_TOMORROW }
        val result = when {
            duelMissions.isEmpty() -> if (wholeDayRest != null) DayResult.REST else DayResult.NO_RESULT
            wholeDayRest != null || duelMissions.all { it.status == MissionDayStatus.REST } -> DayResult.REST
            duelMissions.filter { it.status != MissionDayStatus.REST }.all { it.status == MissionDayStatus.WON } -> DayResult.WIN
            targetDate.isBefore(today) -> DayResult.LOSS
            else -> DayResult.IN_PROGRESS
        }

        val anyBackfill = missionStates.any { it.hasBackfilledLog }
        val anyIllnessBackdated = wholeDayRest?.isBackdatedIllness == true ||
            missionStates.any { it.restRecord?.isBackdatedIllness == true }

        return DayDuelSummary(
            dateIso = targetDateIso,
            result = result,
            missionStates = missionStates,
            wholeDayRest = wholeDayRest,
            hasAnyBackfilledEntry = anyBackfill,
            hasBackdatedIllness = anyIllnessBackdated
        )
    }

    /**
     * Generates DailyTargetLocked events for any eligible active mission on [targetDate]
     * that does not yet have a saved target for [targetDate].
     * Strictly uses events recorded before [targetDate] began (or creation-time settings when
     * created on [targetDate] with countTodayEnabled = true).
     */
    fun buildMissingLockEvents(
        events: List<EventEnvelope>,
        targetDate: LocalDate,
        nowUtc: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<EventEnvelope> {
        val state = projectionEngine.project(events)
        val orderedAllEvents = events
            .sortedWith(compareBy<EventEnvelope> { it.sequenceOrder }.thenBy { it.recordedAtUtc })

        val targetDateIso = targetDate.toString()
        val alreadyLocked = state.dailyTargets
            .filter { it.dateIso == targetDateIso }
            .map { it.challengeId }
            .toSet()

        val locks = mutableListOf<EventEnvelope>()
        for (challenge in state.challenges) {
            if (challenge.id in alreadyLocked) continue
            if (challenge.status != ChallengeStatus.ACTIVE) continue
            if (!wasMissionPresentOnOrBefore(challenge, targetDate, zoneId)) continue

            val createdDate = TimezoneDateRange.toLocalDate(challenge.createdAtUtc, zoneId.id)
            if (createdDate == targetDate && !challenge.countTodayEnabled) continue

            val (computedTarget, settingsVersion) = computeRivalTargetAtStartOfDay(
                orderedAllEvents = orderedAllEvents,
                challengeId = challenge.id,
                targetDate = targetDate,
                zoneId = zoneId
            ) ?: continue

            locks += EventEnvelope(
                id = UUID.randomUUID().toString(),
                eventType = EventType.DAILY_TARGET_LOCKED,
                occurredAtUtc = targetDate.atStartOfDay(zoneId).toInstant().toEpochMilli(),
                recordedAtUtc = nowUtc,
                zoneId = zoneId.id,
                source = com.futureme.core.model.EventSource.SYSTEM,
                payload = EventPayload.DailyTargetLocked(
                    dateIso = targetDateIso,
                    challengeId = challenge.id,
                    rivalTarget = computedTarget,
                    settingsVersion = settingsVersion
                )
            )
        }
        return locks
    }

    /**
     * Rebuilds the exact rival target as of the start of [targetDate].
     * Returns Pair(rivalTarget, settingsVersionNumber), or null if mission did not exist / not active.
     */
    internal fun computeRivalTargetAtStartOfDay(
        orderedAllEvents: List<EventEnvelope>,
        challengeId: String,
        targetDate: LocalDate,
        zoneId: ZoneId
    ): Pair<Double, Int>? {
        val dayStartUtc = targetDate.atStartOfDay(zoneId).toInstant().toEpochMilli()

        // Step 1: Isolate events recorded strictly before dayStartUtc BEFORE resolving supersedes
        val priorEvents = orderedAllEvents.filter { it.recordedAtUtc < dayStartUtc }
        val priorState = projectionEngine.project(priorEvents)
        var snapshotChallenge = priorState.challenges.firstOrNull { it.id == challengeId }

        var snapshotVersions = priorState.missionSettingsVersions
            .filter { it.challengeId == challengeId }

        // Creation-day exception (Fix #4): If created ON targetDate with countTodayEnabled = true,
        // there are no prior settings before midnight — use settings active when Count Today locks.
        val isCreationDayOptIn: Boolean
        if (snapshotChallenge == null) {
            val currentState = projectionEngine.project(orderedAllEvents)
            val createdToday = currentState.challenges.firstOrNull { ch ->
                ch.id == challengeId &&
                    TimezoneDateRange.toLocalDate(ch.createdAtUtc, zoneId.id) == targetDate &&
                    ch.countTodayEnabled
            } ?: return null
            snapshotChallenge = createdToday
            snapshotVersions = currentState.missionSettingsVersions.filter { it.challengeId == challengeId }
            isCreationDayOptIn = true
        } else {
            isCreationDayOptIn = false
        }

        if (snapshotChallenge.status != ChallengeStatus.ACTIVE) return null

        val activeSettings = snapshotVersions.lastOrNull()
        val versionNum = activeSettings?.versionNumber ?: 1
        val startingTarget = max(
            1.0,
            activeSettings?.startingTarget
                ?: EventProjectionEngine.deriveEffectiveStartingTarget(snapshotChallenge)
        )

        if (isCreationDayOptIn) {
            return ceil(startingTarget) to versionNum
        }

        // Step 2: Determine effective start date of mission (cannot count days before mission existed)
        val createdLocalDate = TimezoneDateRange.toLocalDate(snapshotChallenge.createdAtUtc, zoneId.id)
        val configuredStart = runCatching { LocalDate.parse(snapshotChallenge.startDateIso) }
            .getOrElse { createdLocalDate }
        val firstEligibleFromCreation = if (snapshotChallenge.countTodayEnabled) {
            createdLocalDate
        } else {
            createdLocalDate.plusDays(1L)
        }
        val effectiveStartDate = maxOfDate(configuredStart, firstEligibleFromCreation)

        val yesterday = targetDate.minusDays(1L)
        if (yesterday.isBefore(effectiveStartDate)) {
            return ceil(startingTarget) to versionNum
        }

        val lookbackStart = maxOfDate(effectiveStartDate, targetDate.minusDays(LOOKBACK_DAYS))

        // Daily activity sums from snapshot BEFORE dayStartUtc
        val dailySums = priorState.activities
            .filter { !it.isSuperseded && it.challengeId == challengeId }
            .groupBy { TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId) }
            .mapValues { (_, logs) -> logs.sumOf { it.quantity } }

        // Valid rest dates before targetDate (remember normal rest must have been marked before day ended)
        val validRestDates = priorState.restDays
            .filter { it.isValidOnDay && (it.challengeId == null || it.challengeId == challengeId) }
            .mapNotNull { runCatching { LocalDate.parse(it.dateIso) }.getOrNull() }
            .toSet()

        // Count total non-rest eligible days strictly before targetDate
        var totalNonRestDays = 0
        var c = effectiveStartDate
        while (!c.isAfter(yesterday)) {
            if (c !in validRestDates) totalNonRestDays++
            c = c.plusDays(1L)
        }

        if (totalNonRestDays < MIN_HISTORY_NON_REST_DAYS) {
            return ceil(startingTarget) to versionNum
        }

        // Scan 7-day rolling windows inside [lookbackStart, yesterday]
        var highestRollingAvg = 0.0
        var windowEnd = lookbackStart
        while (!windowEnd.isAfter(yesterday)) {
            val windowStart = maxOfDate(lookbackStart, windowEnd.minusDays(ROLLING_WINDOW_DAYS - 1L))
            val nonRestValues = mutableListOf<Double>()
            var d = windowStart
            while (!d.isAfter(windowEnd)) {
                if (d !in validRestDates) {
                    nonRestValues += (dailySums[d] ?: 0.0)
                }
                d = d.plusDays(1L)
            }
            // Fix #2: Tiny windows (< 4 non-rest days) cannot set a spike target
            if (nonRestValues.size >= MIN_NON_REST_DAYS_IN_WINDOW) {
                val avg = nonRestValues.average()
                if (avg > highestRollingAvg) highestRollingAvg = avg
            }
            windowEnd = windowEnd.plusDays(1L)
        }

        // Fix #1: Rival target never drops below mission's starting target
        val peakCeil = if (highestRollingAvg > 0.0) ceil(highestRollingAvg) else 0.0
        val rivalTarget = max(ceil(startingTarget), peakCeil)
        return rivalTarget to versionNum
    }

    private fun evaluateDayFromState(
        currentState: ProjectedState,
        orderedEvents: List<EventEnvelope>,
        supersededIds: Set<String>,
        targetDate: LocalDate,
        today: LocalDate,
        zoneId: ZoneId
    ): DayDuelSummary {
        val targetDateIso = targetDate.toString()
        val lockedByChallenge = currentState.dailyTargets
            .filter { it.dateIso == targetDateIso }
            .associateBy { it.challengeId }
        val validRestOnDay = currentState.restDays
            .filter { it.dateIso == targetDateIso && it.isValidOnDay }
        val wholeDayRest = validRestOnDay.firstOrNull { it.challengeId == null }
        val missionRestById = validRestOnDay
            .filter { it.challengeId != null }
            .associateBy { it.challengeId!! }

        val missionStates = mutableListOf<MissionDuelDayState>()
        for (challenge in currentState.challenges) {
            if (challenge.status == ChallengeStatus.DELETED) continue
            if (!wasMissionPresentOnOrBefore(challenge, targetDate, zoneId)) continue
            if (challenge.status != ChallengeStatus.ACTIVE && challenge.status != ChallengeStatus.COMPLETED) {
                val completedLocal = challenge.completedQuantity >= challenge.targetQuantity
                if (!completedLocal) continue
            }
            val createdDate = TimezoneDateRange.toLocalDate(challenge.createdAtUtc, zoneId.id)
            val eligibleForDuelOnDay = if (createdDate == targetDate) challenge.countTodayEnabled else true
            val actualQty = currentState.activities
                .filter { act ->
                    !act.isSuperseded &&
                        act.challengeId == challenge.id &&
                        TimezoneDateRange.toLocalDate(act.occurredAtUtc, act.zoneId) == targetDate
                }
                .sumOf { it.quantity }
            val missionRest = wholeDayRest ?: missionRestById[challenge.id]
            val locked = lockedByChallenge[challenge.id]
            val rivalTarget = locked?.rivalTarget
                ?: EventProjectionEngine.deriveEffectiveStartingTarget(challenge)
            val status = when {
                !eligibleForDuelOnDay -> MissionDayStatus.EXCLUDED_STARTS_TOMORROW
                missionRest != null -> MissionDayStatus.REST
                actualQty >= rivalTarget -> MissionDayStatus.WON
                targetDate.isBefore(today) -> MissionDayStatus.LOST
                else -> MissionDayStatus.OPEN
            }
            missionStates += MissionDuelDayState(
                challenge = challenge,
                dateIso = targetDateIso,
                savedRivalTarget = rivalTarget,
                actualQuantity = actualQty,
                lastLoggedQuantity = null,
                status = status,
                hasBackfilledLog = false,
                hasLateAutoSync = false,
                restRecord = missionRest
            )
        }
        val duelMissions = missionStates.filter { it.status != MissionDayStatus.EXCLUDED_STARTS_TOMORROW }
        val result = when {
            duelMissions.isEmpty() -> if (wholeDayRest != null) DayResult.REST else DayResult.NO_RESULT
            wholeDayRest != null || duelMissions.all { it.status == MissionDayStatus.REST } -> DayResult.REST
            duelMissions.filter { it.status != MissionDayStatus.REST }.all { it.status == MissionDayStatus.WON } -> DayResult.WIN
            targetDate.isBefore(today) -> DayResult.LOSS
            else -> DayResult.IN_PROGRESS
        }
        return DayDuelSummary(
            dateIso = targetDateIso,
            result = result,
            missionStates = missionStates,
            wholeDayRest = wholeDayRest,
            hasAnyBackfilledEntry = false,
            hasBackdatedIllness = false
        )
    }

    /**
     * Evaluates zero-guilt Momentum & Garrison Shields across user history up to [today].
     * - WIN / logged active day -> +1 momentum (earns 1 Rest Shield per 7 conquered days, max 2).
     * - REST -> preserves momentum without consuming a shield.
     * - Past LOSS -> auto-absorbs 1 shield if available before resetting momentum to 0.
     */
    fun evaluateMomentum(
        events: List<EventEnvelope>,
        today: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): MomentumSummary {
        val state = projectionEngine.project(events)
        val supersededIds = events.mapNotNull { it.supersedesEventId }.toSet()
        val orderedEvents = events
            .sortedWith(compareBy<EventEnvelope> { it.sequenceOrder }.thenBy { it.recordedAtUtc })

        val validLogs = state.activities.filter { !it.isSuperseded && it.quantity > 0.0 }
        val activeDaysByDate = validLogs
            .map { TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId) }
            .toSet()

        val earliestChallengeDate = state.challenges
            .filter { it.status != ChallengeStatus.DELETED }
            .minOfOrNull { TimezoneDateRange.toLocalDate(it.createdAtUtc, zoneId.id) }
        val earliestLogDate = activeDaysByDate.minOrNull()
        val startDate = listOfNotNull(earliestChallengeDate, earliestLogDate).minOrNull()
            ?: return MomentumSummary()

        var momentum = 0
        var shields = 0
        var winBucket = 0
        val badgesByDate = mutableMapOf<LocalDate, MomentumDayBadgeStatus>()

        var d = startDate
        while (!d.isAfter(today)) {
            val daySummary = evaluateDayFromState(state, orderedEvents, supersededIds, d, today, zoneId)
            val hasLog = d in activeDaysByDate
            val status = when (daySummary.result) {
                DayResult.WIN -> {
                    momentum += 1
                    winBucket += 1
                    if (winBucket % 7 == 0 && shields < 2) shields += 1
                    MomentumDayBadgeStatus.CONQUERED
                }
                DayResult.REST -> MomentumDayBadgeStatus.REST
                DayResult.LOSS -> {
                    if (shields > 0) {
                        shields -= 1
                        MomentumDayBadgeStatus.SHIELD_SAVED
                    } else {
                        momentum = 0
                        winBucket = 0
                        MomentumDayBadgeStatus.MISSED
                    }
                }
                DayResult.IN_PROGRESS -> MomentumDayBadgeStatus.OPEN
                DayResult.NO_RESULT -> if (hasLog) {
                    momentum += 1
                    winBucket += 1
                    if (winBucket % 7 == 0 && shields < 2) shields += 1
                    MomentumDayBadgeStatus.CONQUERED
                } else {
                    MomentumDayBadgeStatus.NO_DATA
                }
            }
            badgesByDate[d] = status
            d = d.plusDays(1L)
        }

        val recent = (27L downTo 0L).map { offset ->
            val date = today.minusDays(offset)
            MomentumDayBadge(
                dateIso = date.toString(),
                status = badgesByDate[date] ?: MomentumDayBadgeStatus.NO_DATA
            )
        }
        val untilNext = if (shields >= 2) 0 else (7 - (winBucket % 7))
        return MomentumSummary(
            currentMomentumDays = momentum,
            shieldsAvailable = shields,
            maxShields = 2,
            daysUntilNextShield = untilNext,
            recentDayBadges = recent
        )
    }

    private fun wasMissionPresentOnOrBefore(
        challenge: Challenge,
        date: LocalDate,
        zoneId: ZoneId
    ): Boolean {
        val createdDate = TimezoneDateRange.toLocalDate(challenge.createdAtUtc, zoneId.id)
        return !createdDate.isAfter(date)
    }

    private fun maxOfDate(a: LocalDate, b: LocalDate): LocalDate = if (a.isAfter(b)) a else b
}
