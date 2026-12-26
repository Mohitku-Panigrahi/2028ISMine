package com.futureme.core.domain

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ChallengeDifficulty
import com.futureme.core.model.DayResult
import com.futureme.core.model.EventEnvelope
import com.futureme.core.model.EventPayload
import com.futureme.core.model.EventSource
import com.futureme.core.model.EventType
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.MissionDayStatus
import com.futureme.core.model.RestReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class DuelEngineTest {

    private val engine = DuelEngine()
    private val zone = ZoneId.of("Asia/Kolkata")

    private fun epochAt(date: LocalDate, hour: Int = 10): Long =
        date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    private fun createChallengeEvent(
        id: String = "ch-1",
        createdDate: LocalDate,
        startDate: LocalDate = createdDate,
        startingTarget: Double = 20.0,
        countToday: Boolean = false
    ): EventEnvelope {
        val createdUtc = epochAt(createdDate, 8)
        return EventEnvelope(
            id = "ev-create-$id",
            sequenceOrder = 1L,
            eventType = EventType.CHALLENGE_CREATED,
            occurredAtUtc = createdUtc,
            recordedAtUtc = createdUtc,
            zoneId = zone.id,
            source = EventSource.MANUAL,
            payload = EventPayload.ChallengeCreated(
                challengeId = id,
                title = "Push-ups",
                description = "Daily duel",
                category = ActivityCategory.STRENGTH,
                measurementType = MeasurementType.REPETITIONS,
                unitLabel = "reps",
                targetQuantity = 1000.0,
                startDateIso = startDate.toString(),
                deadlineDateIso = startDate.plusDays(60).toString(),
                difficulty = ChallengeDifficulty.MODERATE,
                startingTarget = startingTarget,
                countTodayEnabled = countToday
            )
        )
    }

    private fun activityEvent(
        seq: Long,
        challengeId: String = "ch-1",
        occurredDate: LocalDate,
        recordedDate: LocalDate = occurredDate,
        quantity: Double,
        source: EventSource = EventSource.MANUAL
    ): EventEnvelope = EventEnvelope(
        id = "ev-act-$seq",
        sequenceOrder = seq,
        eventType = EventType.ACTIVITY_LOGGED,
        occurredAtUtc = epochAt(occurredDate, 18),
        recordedAtUtc = epochAt(recordedDate, 19),
        zoneId = zone.id,
        source = source,
        payload = EventPayload.ActivityLogged(
            activityId = "act-$seq",
            challengeId = challengeId,
            title = "Push-ups",
            category = ActivityCategory.STRENGTH,
            measurementType = MeasurementType.REPETITIONS,
            quantity = quantity,
            unitLabel = "reps"
        )
    )

    @Test
    fun `fix1 zero target floor prevents 28 inactive days from dropping rival below startingTarget`() {
        val created = LocalDate.of(2026, 11, 1)
        val today = LocalDate.of(2026, 12, 10)
        val events = listOf(createChallengeEvent(createdDate = created, startingTarget = 15.0, countToday = true))

        val summary = engine.evaluateDay(events, targetDate = today, today = today, zoneId = zone)
        assertEquals(15.0, summary.missionStates.single().savedRivalTarget, 0.001)
        assertEquals(DayResult.IN_PROGRESS, summary.result)
    }

    @Test
    fun `fix2 tiny window requires at least 4 non-rest days so 6 rest plus 40 reps stays startingTarget`() {
        val start = LocalDate.of(2026, 11, 1)
        val today = LocalDate.of(2026, 11, 15) // 14 elapsed days
        val events = mutableListOf(createChallengeEvent(createdDate = start, startingTarget = 12.0, countToday = true))

        // Days 1..7: 7 active days at 12 reps (qualifies >= 7 non-rest total days)
        for (i in 0..6L) {
            events += activityEvent(seq = 10 + i, occurredDate = start.plusDays(i), quantity = 12.0)
        }
        // Days 8..13: 5 rest days + 1 high 40-rep day (6-day span + partial overlaps < 4 non-rest days when surrounded by rest!)
        for (i in 7..12L) {
            val d = start.plusDays(i)
            events += EventEnvelope(
                id = "rest-$i",
                sequenceOrder = 50 + i,
                eventType = EventType.REST_DAY_MARKED,
                occurredAtUtc = epochAt(d, 9),
                recordedAtUtc = epochAt(d, 9),
                zoneId = zone.id,
                source = EventSource.MANUAL,
                payload = EventPayload.RestDayMarked(dateIso = d.toString(), reason = RestReason.PLANNED_REST)
            )
        }
        // One huge 40-rep day surrounded by rest
        val spikeDay = start.plusDays(13L)
        events += activityEvent(seq = 90L, occurredDate = spikeDay, quantity = 40.0)
        // Plus check day after 6 consecutive rest days before another spike:
        // Verify a window containing only [6 rest days + 1 40-rep day] has 1 non-rest day (< 4), so ignored!
        val dayAfterSpike = spikeDay.plusDays(1L) // 2026-11-15
        // Make days 7..12 rest AND day 6 rest? Already 6 rest days [Nov 8..13] + spike Nov 14 -> window [Nov 8..14] has ONLY 1 non-rest day (<4)!
        // Earlier windows ending Nov 8..13 include Nov 2..7 (>=4 non-rest days, all 12.0).
        // Therefore peak across valid windows MUST stay 12.0 (NOT 40.0)!
        val summary = engine.evaluateDay(events, targetDate = dayAfterSpike, today = dayAfterSpike, zoneId = zone)
        assertEquals(12.0, summary.missionStates.single().savedRivalTarget, 0.001)
    }

    @Test
    fun `fix3 days strictly before mission existed are not treated as zeros`() {
        val created = LocalDate.of(2026, 12, 18) // only 8 days ago
        val today = LocalDate.of(2026, 12, 26)
        val events = mutableListOf(createChallengeEvent(createdDate = created, startingTarget = 10.0, countToday = true))
        for (i in 0..7L) {
            events += activityEvent(seq = 10 + i, occurredDate = created.plusDays(i), quantity = 20.0)
        }

        // Peak average over [Dec 18..24] is 20.0; days before Dec 18 are NOT counted as 0s
        val summary = engine.evaluateDay(events, targetDate = today, today = today, zoneId = zone)
        assertEquals(20.0, summary.missionStates.single().savedRivalTarget, 0.001)
    }

    @Test
    fun `fix4 creation day countToday false excludes from duel while counting total, opt-in uses creation settings`() {
        val today = LocalDate.of(2026, 12, 26)
        val events = mutableListOf(
            createChallengeEvent(createdDate = today, startingTarget = 15.0, countToday = false),
            activityEvent(seq = 2L, occurredDate = today, quantity = 20.0)
        )

        val excluded = engine.evaluateDay(events, targetDate = today, today = today, zoneId = zone)
        assertEquals(DayResult.NO_RESULT, excluded.result)
        assertEquals(MissionDayStatus.EXCLUDED_STARTS_TOMORROW, excluded.missionStates.single().status)
        assertEquals(20.0, excluded.missionStates.single().challenge.completedQuantity, 0.001)

        // User explicitly opts in with Count Today
        events += EventEnvelope(
            id = "ev-opt-in",
            sequenceOrder = 3L,
            eventType = EventType.CHALLENGE_UPDATED,
            occurredAtUtc = epochAt(today, 20),
            recordedAtUtc = epochAt(today, 20),
            zoneId = zone.id,
            source = EventSource.MANUAL,
            payload = EventPayload.ChallengeUpdated(challengeId = "ch-1", countTodayEnabled = true)
        )
        val optedIn = engine.evaluateDay(events, targetDate = today, today = today, zoneId = zone)
        assertEquals(DayResult.WIN, optedIn.result)
        assertEquals(15.0, optedIn.missionStates.single().savedRivalTarget, 0.001)
    }

    @Test
    fun `fix5 normal rest after day ended is ignored while backdated illness is valid and visibly marked`() {
        val start = LocalDate.of(2026, 12, 1)
        val failedDay = LocalDate.of(2026, 12, 5)
        val sickDay = LocalDate.of(2026, 12, 6)
        val today = LocalDate.of(2026, 12, 8)

        val events = listOf(
            createChallengeEvent(createdDate = start, startingTarget = 20.0, countToday = true),
            // Late planned rest recorded on Dec 7 for Dec 5 -> must NOT excuse failure
            EventEnvelope(
                id = "ev-late-rest",
                sequenceOrder = 2L,
                eventType = EventType.REST_DAY_MARKED,
                occurredAtUtc = epochAt(failedDay, 10),
                recordedAtUtc = epochAt(today, 9),
                zoneId = zone.id,
                source = EventSource.MANUAL,
                payload = EventPayload.RestDayMarked(dateIso = failedDay.toString(), reason = RestReason.PLANNED_REST)
            ),
            // Backdated illness recorded on Dec 8 for Dec 6 -> valid & visibly marked
            EventEnvelope(
                id = "ev-sick-rest",
                sequenceOrder = 3L,
                eventType = EventType.REST_DAY_MARKED,
                occurredAtUtc = epochAt(sickDay, 10),
                recordedAtUtc = epochAt(today, 9),
                zoneId = zone.id,
                source = EventSource.MANUAL,
                payload = EventPayload.RestDayMarked(dateIso = sickDay.toString(), reason = RestReason.ILLNESS)
            )
        )

        val failedSummary = engine.evaluateDay(events, targetDate = failedDay, today = today, zoneId = zone)
        assertEquals(DayResult.LOSS, failedSummary.result)
        assertFalse(failedSummary.hasBackdatedIllness)

        val sickSummary = engine.evaluateDay(events, targetDate = sickDay, today = today, zoneId = zone)
        assertEquals(DayResult.REST, sickSummary.result)
        assertTrue(sickSummary.hasBackdatedIllness)
    }

    @Test
    fun `fix6 late health connect sync after midnight is not backfilled while manual backfill is marked`() {
        val start = LocalDate.of(2026, 12, 1)
        val yesterday = LocalDate.of(2026, 12, 10)
        val today = LocalDate.of(2026, 12, 11)

        val hcEvents = listOf(
            createChallengeEvent(createdDate = start, startingTarget = 10.0, countToday = true),
            activityEvent(
                seq = 2L,
                occurredDate = yesterday,
                recordedDate = today, // synced after midnight
                quantity = 12.0,
                source = EventSource.HEALTH_CONNECT
            )
        )
        val hcSummary = engine.evaluateDay(hcEvents, targetDate = yesterday, today = today, zoneId = zone)
        assertEquals(DayResult.WIN, hcSummary.result)
        assertFalse(hcSummary.missionStates.single().hasBackfilledLog)
        assertTrue(hcSummary.missionStates.single().hasLateAutoSync)

        val manualBackfillEvents = listOf(
            createChallengeEvent(createdDate = start, startingTarget = 10.0, countToday = true),
            activityEvent(
                seq = 2L,
                occurredDate = yesterday,
                recordedDate = today,
                quantity = 12.0,
                source = EventSource.BACKFILL
            )
        )
        val manualSummary = engine.evaluateDay(manualBackfillEvents, targetDate = yesterday, today = today, zoneId = zone)
        assertTrue(manualSummary.missionStates.single().hasBackfilledLog)
        assertFalse(manualSummary.missionStates.single().hasLateAutoSync)
    }

    @Test
    fun `locked daily target stays immutable when startingTarget changes or past logs are backfilled`() {
        val start = LocalDate.of(2026, 12, 1)
        val day5 = LocalDate.of(2026, 12, 5)
        val day6 = LocalDate.of(2026, 12, 6)

        val events = mutableListOf(createChallengeEvent(createdDate = start, startingTarget = 15.0, countToday = true))
        val locks = engine.buildMissingLockEvents(events, targetDate = day5, nowUtc = epochAt(day5, 9), zoneId = zone)
        assertEquals(1, locks.size)
        events += locks

        // Later edit lowers startingTarget and adds backfill for day5 on day6
        events += EventEnvelope(
            id = "ev-edit",
            sequenceOrder = 10L,
            eventType = EventType.CHALLENGE_UPDATED,
            occurredAtUtc = epochAt(day6, 9),
            recordedAtUtc = epochAt(day6, 9),
            zoneId = zone.id,
            source = EventSource.MANUAL,
            payload = EventPayload.ChallengeUpdated(challengeId = "ch-1", startingTarget = 5.0)
        )
        events += activityEvent(seq = 11L, occurredDate = day5, recordedDate = day6, quantity = 15.0, source = EventSource.BACKFILL)

        val rebuiltDay5 = engine.evaluateDay(events, targetDate = day5, today = day6, zoneId = zone)
        assertEquals(15.0, rebuiltDay5.missionStates.single().savedRivalTarget, 0.001)
        assertEquals(DayResult.WIN, rebuiltDay5.result)
    }
}
