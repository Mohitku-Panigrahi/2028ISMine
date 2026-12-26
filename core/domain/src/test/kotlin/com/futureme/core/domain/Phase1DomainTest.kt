package com.futureme.core.domain

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeDifficulty
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.EventEnvelope
import com.futureme.core.model.EventPayload
import com.futureme.core.model.EventSource
import com.futureme.core.model.EventType
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.TargetFeasibility
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class Phase1DomainTest {

    private val calculator = ReverseTargetCalculator()
    private val projector = EventProjectionEngine()

    @Test
    fun `reverse target matches 1000 pushups after 20 days with 240 done`() {
        val challenge = Challenge(
            id = "c1",
            title = "1000 Push-ups",
            description = "Strength consistency",
            category = ActivityCategory.STRENGTH,
            measurementType = MeasurementType.REPETITIONS,
            unitLabel = "reps",
            targetQuantity = 1000.0,
            completedQuantity = 240.0,
            startDateIso = "2026-01-01",
            deadlineDateIso = "2026-03-01", // 60 days inclusive: Jan(31) + Feb(28) + Mar1(1)
            status = ChallengeStatus.ACTIVE,
            difficulty = ChallengeDifficulty.CHALLENGING,
            createdAtUtc = 0L
        )

        val analysis = calculator.analyze(challenge, asOfDate = LocalDate.of(2026, 1, 21))
        assertEquals(60L, analysis.totalDays)
        assertEquals(760.0, analysis.remainingQuantity, 0.001)
        assertEquals(40L, analysis.remainingDays)
        assertEquals(19.0, analysis.requiredDailyAverage, 0.001)
        assertEquals(133.0, analysis.requiredWeeklyAverage, 0.001)
        assertNull(analysis.projectedCompletionDateIso) // no baseline provided -> never invented
    }

    @Test
    fun `reverse target flags unsafe catchup spike when cap exceeded`() {
        val challenge = Challenge(
            id = "c2",
            title = "1000 Squats",
            description = "Leg endurance",
            category = ActivityCategory.STRENGTH,
            measurementType = MeasurementType.REPETITIONS,
            unitLabel = "reps",
            targetQuantity = 1000.0,
            completedQuantity = 100.0,
            startDateIso = "2026-01-01",
            deadlineDateIso = "2026-01-30",
            status = ChallengeStatus.ACTIVE,
            difficulty = ChallengeDifficulty.MODERATE,
            maxSafeDailyCap = 60.0,
            createdAtUtc = 0L
        )

        val analysis = calculator.analyze(challenge, asOfDate = LocalDate.of(2026, 1, 21))
        assertEquals(TargetFeasibility.OVERLOADED, analysis.feasibility)
        assertNotNull(analysis.safetyMessage)
    }

    @Test
    fun `timezone date boundary respects event zoneId across DST`() {
        val nyZone = ZoneId.of("America/New_York")
        // 2026-03-08 is US spring-forward DST day. 2026-03-08T23:30-04:00 = 2026-03-09T03:30Z
        val instant = ZonedDateTime.of(2026, 3, 8, 23, 30, 0, 0, nyZone).toInstant()
        val localDate = TimezoneDateRange.toLocalDate(instant.toEpochMilli(), "America/New_York")
        assertEquals(LocalDate.of(2026, 3, 8), localDate)
    }

    @Test
    fun `append only projection applies superseding correction without mutating original`() {
        val events = listOf(
            EventEnvelope(
                id = "e1",
                sequenceOrder = 1L,
                eventType = EventType.CHALLENGE_CREATED,
                occurredAtUtc = 1000L,
                recordedAtUtc = 1000L,
                zoneId = "Asia/Kolkata",
                source = EventSource.MANUAL,
                payload = EventPayload.ChallengeCreated(
                    challengeId = "c1",
                    title = "Push-ups",
                    description = "Build upper body",
                    category = ActivityCategory.STRENGTH,
                    measurementType = MeasurementType.REPETITIONS,
                    unitLabel = "reps",
                    targetQuantity = 100.0,
                    startDateIso = "2026-01-01",
                    deadlineDateIso = "2026-01-31",
                    difficulty = ChallengeDifficulty.MODERATE
                )
            ),
            EventEnvelope(
                id = "e2",
                sequenceOrder = 2L,
                eventType = EventType.ACTIVITY_LOGGED,
                occurredAtUtc = 2000L,
                recordedAtUtc = 2000L,
                zoneId = "Asia/Kolkata",
                source = EventSource.MANUAL,
                payload = EventPayload.ActivityLogged(
                    activityId = "a1",
                    challengeId = "c1",
                    title = "Morning Push-ups",
                    category = ActivityCategory.STRENGTH,
                    measurementType = MeasurementType.REPETITIONS,
                    quantity = 50.0,
                    unitLabel = "reps"
                )
            ),
            EventEnvelope(
                id = "e3",
                sequenceOrder = 3L,
                eventType = EventType.ACTIVITY_CORRECTED,
                occurredAtUtc = 3000L,
                recordedAtUtc = 3000L,
                zoneId = "Asia/Kolkata",
                source = EventSource.MANUAL,
                payload = EventPayload.ActivityCorrected(
                    activityId = "a1",
                    correctedQuantity = 35.0,
                    reason = "Typo correction"
                )
            )
        )

        val projected = projector.project(events)
        assertEquals(1, projected.challenges.size)
        assertEquals(35.0, projected.challenges.first().completedQuantity, 0.001)
        assertEquals(ChallengeStatus.ACTIVE, projected.challenges.first().status)
        assertTrue(projected.activities.first().quantity == 35.0)
    }
}
