package com.futureme.core.domain

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.BriefingVariant
import com.futureme.core.model.ChallengeDifficulty
import com.futureme.core.model.EventEnvelope
import com.futureme.core.model.EventPayload
import com.futureme.core.model.EventSource
import com.futureme.core.model.EventType
import com.futureme.core.model.LaunchGateState
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.PersonaMode
import com.futureme.core.model.RestReason
import com.futureme.core.model.TimeOfDayBucket
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class DailyBriefingEngineTest {

    private val engine = DailyBriefingEngine()
    private val zone = ZoneId.of("Asia/Kolkata")

    private fun epochAt(date: LocalDate, hour: Int): Long =
        date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    private fun missionEvent(
        id: String = "ch-1",
        createdDate: LocalDate,
        startingTarget: Double = 20.0,
        countToday: Boolean = true
    ): EventEnvelope {
        val ts = epochAt(createdDate, 8)
        return EventEnvelope(
            id = "ev-create-$id",
            sequenceOrder = 1L,
            eventType = EventType.CHALLENGE_CREATED,
            occurredAtUtc = ts,
            recordedAtUtc = ts,
            zoneId = zone.id,
            source = EventSource.MANUAL,
            payload = EventPayload.ChallengeCreated(
                challengeId = id,
                title = "1,000 Push-Ups",
                description = "Daily standard",
                category = ActivityCategory.STRENGTH,
                measurementType = MeasurementType.REPETITIONS,
                unitLabel = "reps",
                targetQuantity = 1000.0,
                startDateIso = createdDate.toString(),
                deadlineDateIso = createdDate.plusDays(59).toString(),
                difficulty = ChallengeDifficulty.MODERATE,
                startingTarget = startingTarget,
                countTodayEnabled = countToday
            )
        )
    }

    @Test
    fun `launch gate routes new user, upgrading user, first daily open, and repeat open accurately`() {
        val today = LocalDate.of(2026, 12, 26)
        val yesterday = LocalDate.of(2026, 12, 25)

        // Brand-new user -> FIRST_LAUNCH
        assertEquals(
            LaunchGateState.FIRST_LAUNCH,
            engine.resolveLaunchGateState(
                hasExistingData = false,
                onboardingCompleted = false,
                upgradeSetupCompleted = false,
                lastBriefingDateIso = null,
                today = today
            )
        )

        // Existing v0.1 user upgrading -> UPGRADE_SETUP (skips FIRST_LAUNCH)
        assertEquals(
            LaunchGateState.UPGRADE_SETUP,
            engine.resolveLaunchGateState(
                hasExistingData = true,
                onboardingCompleted = false,
                upgradeSetupCompleted = false,
                lastBriefingDateIso = null,
                today = today
            )
        )

        // Setup completed today sets lastBriefingDateIso = today -> goes straight to READY (briefing starts tomorrow)
        assertEquals(
            LaunchGateState.READY,
            engine.resolveLaunchGateState(
                hasExistingData = true,
                onboardingCompleted = true,
                upgradeSetupCompleted = true,
                lastBriefingDateIso = today.toString(),
                today = today
            )
        )

        // Next local day first open -> DAILY_BRIEFING
        assertEquals(
            LaunchGateState.DAILY_BRIEFING,
            engine.resolveLaunchGateState(
                hasExistingData = true,
                onboardingCompleted = true,
                upgradeSetupCompleted = true,
                lastBriefingDateIso = yesterday.toString(),
                today = today
            )
        )
    }

    @Test
    fun `time of day greetings resolve morning afternoon and evening`() {
        val today = LocalDate.of(2026, 12, 26)
        val events = listOf(missionEvent(createdDate = today.minusDays(2)))

        val morning = engine.buildBriefing(events, today, LocalTime.of(7, 30), zone)
        val afternoon = engine.buildBriefing(events, today, LocalTime.of(13, 15), zone)
        val evening = engine.buildBriefing(events, today, LocalTime.of(20, 45), zone)

        assertEquals(TimeOfDayBucket.MORNING, morning.timeBucket)
        assertEquals("Good morning", morning.greeting)
        assertEquals(TimeOfDayBucket.AFTERNOON, afternoon.timeBucket)
        assertEquals("Good afternoon", afternoon.greeting)
        assertEquals(TimeOfDayBucket.EVENING, evening.timeBucket)
        assertEquals("Good evening", evening.greeting)
    }

    @Test
    fun `empty missions and rest day produce honest templates with zero invented facts`() {
        val today = LocalDate.of(2026, 12, 26)

        val emptyBrief = engine.buildBriefing(
            events = emptyList(),
            today = today,
            nowTime = LocalTime.of(9, 0),
            zoneId = zone,
            personaMode = PersonaMode.IDEAL_FUTURE_SELF
        )
        assertEquals(BriefingVariant.EMPTY_NO_MISSIONS, emptyBrief.variant)
        assertNull(emptyBrief.primaryMissionId)
        assertTrue(emptyBrief.factsSummary.contains("0 active missions"))

        val restEvents = listOf(
            missionEvent(createdDate = today.minusDays(3)),
            EventEnvelope(
                id = "ev-rest-today",
                sequenceOrder = 2L,
                eventType = EventType.REST_DAY_MARKED,
                occurredAtUtc = epochAt(today, 8),
                recordedAtUtc = epochAt(today, 8),
                zoneId = zone.id,
                source = EventSource.MANUAL,
                payload = EventPayload.RestDayMarked(dateIso = today.toString(), reason = RestReason.PLANNED_REST)
            )
        )
        val restBrief = engine.buildBriefing(
            events = restEvents,
            today = today,
            nowTime = LocalTime.of(9, 0),
            zoneId = zone,
            personaMode = PersonaMode.DARK_ALTER_EGO
        )
        assertEquals(BriefingVariant.REST_DAY, restBrief.variant)
        assertTrue(restBrief.factsSummary.contains("Rest mode active"))
    }

    @Test
    fun `yesterday win produces milestone template and yesterday loss produces setback template using to-win wording`() {
        val created = LocalDate.of(2026, 12, 20)
        val yesterday = LocalDate.of(2026, 12, 25)
        val today = LocalDate.of(2026, 12, 26)

        val lossEvents = listOf(missionEvent(createdDate = created, startingTarget = 22.0, countToday = true))
        val setbackBrief = engine.buildBriefing(
            events = lossEvents,
            today = today,
            nowTime = LocalTime.of(8, 0),
            zoneId = zone,
            personaMode = PersonaMode.DARK_ALTER_EGO
        )
        assertEquals(BriefingVariant.SETBACK_RECOVERY, setbackBrief.variant)
        assertTrue(setbackBrief.rivalTargetText?.contains("to win today") == true)
        assertFalse(setbackBrief.challengePrompt.contains("to beat", ignoreCase = true))

        val winEvents = lossEvents + EventEnvelope(
            id = "ev-win-yest",
            sequenceOrder = 2L,
            eventType = EventType.ACTIVITY_LOGGED,
            occurredAtUtc = epochAt(yesterday, 18),
            recordedAtUtc = epochAt(yesterday, 18),
            zoneId = zone.id,
            source = EventSource.MANUAL,
            payload = EventPayload.ActivityLogged(
                activityId = "act-yest",
                challengeId = "ch-1",
                title = "1,000 Push-Ups",
                category = ActivityCategory.STRENGTH,
                measurementType = MeasurementType.REPETITIONS,
                quantity = 25.0,
                unitLabel = "reps"
            )
        )
        val milestoneBrief = engine.buildBriefing(
            events = winEvents,
            today = today,
            nowTime = LocalTime.of(8, 0),
            zoneId = zone,
            personaMode = PersonaMode.IDEAL_FUTURE_SELF
        )
        assertEquals(BriefingVariant.MILESTONE, milestoneBrief.variant)
        assertTrue(milestoneBrief.rivalTargetText?.contains("to win today") == true)
        assertTrue(milestoneBrief.factsSummary.contains("win"))
    }
}
