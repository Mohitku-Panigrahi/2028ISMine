package com.futureme.core.domain

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ChallengeDifficulty
import com.futureme.core.model.ChallengeStatus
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

    @Test
    fun `post-day superseding event does not alter historical target rebuilt before day began`() {
        val start = LocalDate.of(2026, 11, 1)
        val day8 = LocalDate.of(2026, 11, 8)
        val day9 = LocalDate.of(2026, 11, 9)
        val day10 = LocalDate.of(2026, 11, 10)

        val events = mutableListOf(createChallengeEvent(createdDate = start, startingTarget = 10.0, countToday = true))
        // Days Nov 1..7: 20 reps/day recorded on time -> peak at start of Nov 8 is 20.0
        for (i in 0..6L) {
            events += activityEvent(seq = 10 + i, occurredDate = start.plusDays(i), quantity = 20.0)
        }
        // On Nov 9 (after Nov 8 began), supersede Nov 4's event (ev-act-13) with a corrected replacement
        val nov4 = start.plusDays(3L)
        events += EventEnvelope(
            id = "ev-supersede-nov4",
            sequenceOrder = 50L,
            eventType = EventType.ACTIVITY_LOGGED,
            occurredAtUtc = epochAt(nov4, 18),
            recordedAtUtc = epochAt(day9, 10),
            zoneId = zone.id,
            source = EventSource.BACKFILL,
            supersedesEventId = "ev-act-13",
            payload = EventPayload.ActivityLogged(
                activityId = "act-13-v2",
                challengeId = "ch-1",
                title = "Push-ups",
                category = ActivityCategory.STRENGTH,
                measurementType = MeasurementType.REPETITIONS,
                quantity = 20.0,
                unitLabel = "reps"
            )
        )

        val summary = engine.evaluateDay(events, targetDate = day8, today = day10, zoneId = zone)
        assertEquals(20.0, summary.missionStates.single().savedRivalTarget, 0.001)
    }

    @Test
    fun `starting target 20 with rolling avg 12 keeps floor 20, while rolling avg 27 raises target to 27`() {
        val start = LocalDate.of(2026, 11, 1)
        val day10 = LocalDate.of(2026, 11, 11)

        val lowEvents = mutableListOf(createChallengeEvent(createdDate = start, startingTarget = 20.0, countToday = true))
        for (i in 0..8L) {
            lowEvents += activityEvent(seq = 10 + i, occurredDate = start.plusDays(i), quantity = 12.0)
        }
        val lowSummary = engine.evaluateDay(lowEvents, targetDate = day10, today = day10, zoneId = zone)
        assertEquals(20.0, lowSummary.missionStates.single().savedRivalTarget, 0.001)

        val highEvents = mutableListOf(createChallengeEvent(createdDate = start, startingTarget = 20.0, countToday = true))
        for (i in 0..8L) {
            highEvents += activityEvent(seq = 10 + i, occurredDate = start.plusDays(i), quantity = 27.0)
        }
        val highSummary = engine.evaluateDay(highEvents, targetDate = day10, today = day10, zoneId = zone)
        assertEquals(27.0, highSummary.missionStates.single().savedRivalTarget, 0.001)

        // Fractional ceil verification: (6 * 26 + 27) / 7 = 26.1428 -> 27.0
        val ceilEvents = mutableListOf(createChallengeEvent(createdDate = start, startingTarget = 20.0, countToday = true))
        for (i in 0..6L) {
            ceilEvents += activityEvent(
                seq = 30 + i,
                occurredDate = start.plusDays(i),
                quantity = if (i == 6L) 27.0 else 26.0
            )
        }
        val ceilSummary = engine.evaluateDay(ceilEvents, targetDate = LocalDate.of(2026, 11, 8), today = LocalDate.of(2026, 11, 8), zoneId = zone)
        assertEquals(27.0, ceilSummary.missionStates.single().savedRivalTarget, 0.001)
    }

    @Test
    fun `rolling window threshold ignores 3 non-rest days and accepts exactly 4 non-rest days`() {
        val start = LocalDate.of(2026, 11, 1)
        val evalDate = LocalDate.of(2026, 11, 15) // Nov 1..14 = 14 days elapsed

        fun buildWithTailNonRestDays(activeTailDays: Int): List<EventEnvelope> {
            val list = mutableListOf(createChallengeEvent(createdDate = start, startingTarget = 12.0, countToday = true))
            // Days 0..6 (Nov 1..7): 7 non-rest days at 12.0 (qualifies >= 7 total non-rest days)
            for (i in 0..6L) {
                list += activityEvent(seq = 10 + i, occurredDate = start.plusDays(i), quantity = 12.0)
            }
            // Days 7..13 (Nov 8..14): mark rest on first (7 - activeTailDays) days, 40.0 on remaining activeTailDays
            val restCount = 7 - activeTailDays
            for (i in 7 until (7 + restCount)) {
                val d = start.plusDays(i.toLong())
                list += EventEnvelope(
                    id = "rest-$activeTailDays-$i",
                    sequenceOrder = 50L + i,
                    eventType = EventType.REST_DAY_MARKED,
                    occurredAtUtc = epochAt(d, 9),
                    recordedAtUtc = epochAt(d, 9),
                    zoneId = zone.id,
                    source = EventSource.MANUAL,
                    payload = EventPayload.RestDayMarked(dateIso = d.toString(), reason = RestReason.PLANNED_REST)
                )
            }
            for (i in (7 + restCount)..13) {
                list += activityEvent(seq = 80L + i, occurredDate = start.plusDays(i.toLong()), quantity = 40.0)
            }
            return list
        }

        // Window [Nov 8..14] with 3 non-rest days -> invalid -> peak stays 12.0 (even overlapping [Nov 5..11] has 4 days max avg 19? Wait: Nov 5..7=12 and Nov 11=rest -> put rest at END or START!)
        // Wait: if rest is at Nov 8..11 (4 rest) and active is Nov 12..14 (3 active at 40):
        //   Nov 6..12 = 12,12,R,R,R,R,40 -> avg 19 (Wait!). Let's verify using startingTarget = 25.0 instead so 12.0 windows never beat 25.0!
        val list3 = mutableListOf(createChallengeEvent(createdDate = start, startingTarget = 25.0, countToday = true))
        for (i in 0..6L) list3 += activityEvent(seq = 10 + i, occurredDate = start.plusDays(i), quantity = 12.0)
        for (i in 7..10L) {
            val d = start.plusDays(i)
            list3 += EventEnvelope(
                id = "r3-$i",
                sequenceOrder = 50L + i,
                eventType = EventType.REST_DAY_MARKED,
                occurredAtUtc = epochAt(d, 9),
                recordedAtUtc = epochAt(d, 9),
                zoneId = zone.id,
                source = EventSource.MANUAL,
                payload = EventPayload.RestDayMarked(dateIso = d.toString(), reason = RestReason.PLANNED_REST)
            )
        }
        for (i in 11..13L) list3 += activityEvent(seq = 70L + i, occurredDate = start.plusDays(i), quantity = 40.0)
        // [Nov 8..14] has only 3 non-rest days (<4) -> excluded; all earlier valid windows contain <=2 40s + >=2 12s -> avg <= 26!
        // Put 7th rest day on Nov 7? No, put Nov 8..11 rest (4 rest) + Nov 12..14 active (3 at 40) -> earlier windows ending Nov 12/13 have at most 2 40s + 2 12s = 26, while [Nov 8..14] has 3 non-rest -> invalid!
        // Better: make Nov 1..7 = 10 reps, Nov 8..11 = REST (4 rest days), Nov 12..14 = 40 reps (3 active days) with startingTarget = 25:
        // Windows ending Nov 1..11 <= 10. Window ending Nov 12 (Nov 6..12): 10,10,R,R,R,R,40 -> 3 non-rest! Window ending Nov 13 (Nov 7..13): 10,R,R,R,R,40,40 -> 3 non-rest! Window ending Nov 14 (Nov 8..14): R,R,R,R,40,40,40 -> 3 non-rest!
        // So EVERY window touching any 40 has <= 3 non-rest days -> target MUST stay 25.0!
        val threeNonRestEvents = mutableListOf(createChallengeEvent(createdDate = start, startingTarget = 25.0, countToday = true))
        for (i in 0..6L) threeNonRestEvents += activityEvent(seq = 10 + i, occurredDate = start.plusDays(i), quantity = 10.0)
        for (i in 7..10L) {
            val d = start.plusDays(i)
            threeNonRestEvents += EventEnvelope(
                id = "r3b-$i",
                sequenceOrder = 50L + i,
                eventType = EventType.REST_DAY_MARKED,
                occurredAtUtc = epochAt(d, 9),
                recordedAtUtc = epochAt(d, 9),
                zoneId = zone.id,
                source = EventSource.MANUAL,
                payload = EventPayload.RestDayMarked(dateIso = d.toString(), reason = RestReason.PLANNED_REST)
            )
        }
        for (i in 11..13L) threeNonRestEvents += activityEvent(seq = 70L + i, occurredDate = start.plusDays(i), quantity = 40.0)
        assertEquals(25.0, engine.evaluateDay(threeNonRestEvents, evalDate, evalDate, zone).missionStates.single().savedRivalTarget, 0.001)

        // Now flip Nov 11 from REST to 40 reps -> [Nov 8..14] = R,R,R,40,40,40,40 = EXACTLY 4 non-rest days -> qualifies -> avg = 40.0!
        val fourNonRestEvents = mutableListOf(createChallengeEvent(createdDate = start, startingTarget = 25.0, countToday = true))
        for (i in 0..6L) fourNonRestEvents += activityEvent(seq = 10 + i, occurredDate = start.plusDays(i), quantity = 10.0)
        for (i in 7..9L) {
            val d = start.plusDays(i)
            fourNonRestEvents += EventEnvelope(
                id = "r4-$i",
                sequenceOrder = 50L + i,
                eventType = EventType.REST_DAY_MARKED,
                occurredAtUtc = epochAt(d, 9),
                recordedAtUtc = epochAt(d, 9),
                zoneId = zone.id,
                source = EventSource.MANUAL,
                payload = EventPayload.RestDayMarked(dateIso = d.toString(), reason = RestReason.PLANNED_REST)
            )
        }
        for (i in 10..13L) fourNonRestEvents += activityEvent(seq = 70L + i, occurredDate = start.plusDays(i), quantity = 40.0)
        assertEquals(40.0, engine.evaluateDay(fourNonRestEvents, evalDate, evalDate, zone).missionStates.single().savedRivalTarget, 0.001)
    }

    @Test
    fun `midnight recordedAtUtc cutoff, 28-day lookback cutoff, soreness late rest, and Count Today lastOrNull lock`() {
        val start = LocalDate.of(2026, 11, 1)
        val day35 = LocalDate.of(2026, 12, 6) // D - 28 = 2026-11-08; Nov 1..7 are D-35..D-29 (outside 28d lookback)

        val lookbackEvents = mutableListOf(createChallengeEvent(createdDate = start, startingTarget = 10.0, countToday = true))
        for (i in 0..6L) {
            // 50 reps outside [D-28, D-1] -> must NOT raise D's target
            lookbackEvents += activityEvent(seq = 10 + i, occurredDate = start.plusDays(i), quantity = 50.0)
        }
        for (i in 7..34L) {
            // 18 reps inside [D-28, D-1] -> peak inside 28d window = 18.0
            lookbackEvents += activityEvent(seq = 30 + i, occurredDate = start.plusDays(i), quantity = 18.0)
        }
        // Activity logged EXACTLY at 00:00:00 of day35 for day34 must be excluded from day35 start-of-day snapshot
        val day35MidnightUtc = day35.atStartOfDay(zone).toInstant().toEpochMilli()
        lookbackEvents += EventEnvelope(
            id = "ev-exact-midnight",
            sequenceOrder = 100L,
            eventType = EventType.ACTIVITY_LOGGED,
            occurredAtUtc = epochAt(day35.minusDays(1), 23),
            recordedAtUtc = day35MidnightUtc,
            zoneId = zone.id,
            source = EventSource.MANUAL,
            payload = EventPayload.ActivityLogged(
                activityId = "act-exact-midnight",
                challengeId = "ch-1",
                title = "Push-ups",
                category = ActivityCategory.STRENGTH,
                measurementType = MeasurementType.REPETITIONS,
                quantity = 99.0,
                unitLabel = "reps"
            )
        )
        assertEquals(18.0, engine.evaluateDay(lookbackEvents, day35, day35, zone).missionStates.single().savedRivalTarget, 0.001)

        // Late SORENESS rest recorded after local day ends is rejected just like PLANNED_REST
        val sorePastDay = LocalDate.of(2026, 12, 4)
        val lateSorenessEvents = lookbackEvents + EventEnvelope(
            id = "ev-late-soreness",
            sequenceOrder = 110L,
            eventType = EventType.REST_DAY_MARKED,
            occurredAtUtc = epochAt(sorePastDay, 12),
            recordedAtUtc = epochAt(day35, 9),
            zoneId = zone.id,
            source = EventSource.MANUAL,
            payload = EventPayload.RestDayMarked(
                dateIso = sorePastDay.toString(),
                challengeId = "ch-1",
                reason = RestReason.SORENESS
            )
        )
        val soreDaySummary = engine.evaluateDay(lateSorenessEvents, sorePastDay, day35, zone)
        // Dec 4 window [Nov 6..12] still touches Nov 6..7 (50 reps -> target 28.0), so 18 < 28 -> LOST, and late SORENESS rest is rejected (null restRecord)
        assertEquals(MissionDayStatus.LOST, soreDaySummary.missionStates.single().status)
        assertEquals(null, soreDaySummary.missionStates.single().restRecord)

        // Item 3: Count Today tap locks target using lastOrNull() settings version active at the moment of the tap
        val today = LocalDate.of(2026, 12, 26)
        val creationDayEvents = mutableListOf(
            createChallengeEvent(id = "ch-today", createdDate = today, startingTarget = 20.0, countToday = false),
            EventEnvelope(
                id = "ev-edit-before-count",
                sequenceOrder = 2L,
                eventType = EventType.CHALLENGE_UPDATED,
                occurredAtUtc = epochAt(today, 12),
                recordedAtUtc = epochAt(today, 12),
                zoneId = zone.id,
                source = EventSource.MANUAL,
                payload = EventPayload.ChallengeUpdated(challengeId = "ch-today", startingTarget = 14.0)
            ),
            EventEnvelope(
                id = "ev-tap-count-today",
                sequenceOrder = 3L,
                eventType = EventType.CHALLENGE_UPDATED,
                occurredAtUtc = epochAt(today, 18),
                recordedAtUtc = epochAt(today, 18),
                zoneId = zone.id,
                source = EventSource.MANUAL,
                payload = EventPayload.ChallengeUpdated(challengeId = "ch-today", countTodayEnabled = true)
            )
        )
        val locks = engine.buildMissingLockEvents(
            events = creationDayEvents,
            targetDate = today,
            nowUtc = epochAt(today, 18),
            zoneId = zone
        )
        assertEquals(1, locks.size)
        val lockPayload = locks.single().payload as EventPayload.DailyTargetLocked
        assertEquals(14.0, lockPayload.rivalTarget, 0.001)
        assertEquals(3, lockPayload.settingsVersion)

        // Subsequent edit later that evening does not alter locked 14.0 target
        creationDayEvents += locks
        creationDayEvents += EventEnvelope(
            id = "ev-edit-after-lock",
            sequenceOrder = 5L,
            eventType = EventType.CHALLENGE_UPDATED,
            occurredAtUtc = epochAt(today, 20),
            recordedAtUtc = epochAt(today, 20),
            zoneId = zone.id,
            source = EventSource.MANUAL,
            payload = EventPayload.ChallengeUpdated(challengeId = "ch-today", startingTarget = 5.0)
        )
        val lockedSummary = engine.evaluateDay(creationDayEvents, targetDate = today, today = today, zoneId = zone)
        assertEquals(14.0, lockedSummary.missionStates.single().savedRivalTarget, 0.001)
    }

    @Test
    fun `deleted challenge is excluded from duel evaluation and momentum earns and consumes shields cleanly`() {
        val start = LocalDate.of(2026, 12, 1)
        val today = start.plusDays(9L)
        val events = mutableListOf(
            createChallengeEvent(id = "ch-1", createdDate = start, startingTarget = 10.0, countToday = true),
            createChallengeEvent(id = "ch-del", createdDate = start, startingTarget = 10.0, countToday = true),
            EventEnvelope(
                id = "ev-del",
                sequenceOrder = 100L,
                eventType = EventType.CHALLENGE_STATUS_CHANGED,
                occurredAtUtc = epochAt(start, 9),
                recordedAtUtc = epochAt(start, 9),
                zoneId = zone.id,
                source = EventSource.MANUAL,
                payload = EventPayload.ChallengeStatusChanged("ch-del", ChallengeStatus.DELETED)
            )
        )
        // Win days 0..6 (7 consecutive wins -> earns 1 shield)
        for (i in 0L..6L) {
            events += activityEvent(seq = 200L + i, challengeId = "ch-1", occurredDate = start.plusDays(i), quantity = 12.0)
        }
        // Day 7 missed (should consume 1 shield and preserve momentum = 7!)
        // Day 8 won -> momentum becomes 8!
        events += activityEvent(seq = 300L, challengeId = "ch-1", occurredDate = start.plusDays(8L), quantity = 12.0)

        val todayEval = engine.evaluateDay(events, targetDate = today, today = today, zoneId = zone)
        assertEquals(listOf("ch-1"), todayEval.missionStates.map { it.challenge.id })

        val momentum = engine.evaluateMomentum(events, today = today, zoneId = zone)
        assertEquals(8, momentum.currentMomentumDays)
        assertEquals(0, momentum.shieldsAvailable)
    }
}
