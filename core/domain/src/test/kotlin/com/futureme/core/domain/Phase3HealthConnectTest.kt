package com.futureme.core.domain

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeDifficulty
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.DailyStepsSample
import com.futureme.core.model.EventPayload
import com.futureme.core.model.EventSource
import com.futureme.core.model.EventType
import com.futureme.core.model.ExternalWorkoutSample
import com.futureme.core.model.HealthSyncDelta
import com.futureme.core.model.MeasurementType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase3HealthConnectTest {

    private val deduplicator = HealthSyncDeduplicator()
    private val projector = EventProjectionEngine()

    @Test
    fun `incremental daily step refresh updates existing total without double counting`() {
        val stepChallenge = Challenge(
            id = "step-ch",
            title = "300k Steps",
            description = "",
            category = ActivityCategory.WALKING_CARDIO,
            measurementType = MeasurementType.STEPS,
            unitLabel = "steps",
            targetQuantity = 300_000.0,
            completedQuantity = 0.0,
            startDateIso = "2026-12-01",
            deadlineDateIso = "2026-12-30",
            status = ChallengeStatus.ACTIVE,
            difficulty = ChallengeDifficulty.MODERATE,
            createdAtUtc = 0L
        )

        val firstSyncEvents = deduplicator.buildEventsFromDelta(
            delta = HealthSyncDelta(
                dailySteps = listOf(DailyStepsSample("2026-12-26", "Asia/Kolkata", 1850L)),
                upsertedWorkouts = emptyList(),
                deletedExternalIds = emptyList(),
                latestSleepHours = null,
                averageHeartRateBpm = null
            ),
            existingActivities = emptyList(),
            activeChallenges = listOf(stepChallenge),
            nowUtc = 1000L
        )

        assertEquals(1, firstSyncEvents.size)
        assertEquals(EventType.ACTIVITY_LOGGED, firstSyncEvents.first().eventType)

        val afterFirst = projector.project(firstSyncEvents)
        assertEquals(1850.0, afterFirst.activities.first().quantity, 0.001)

        val secondSyncEvents = deduplicator.buildEventsFromDelta(
            delta = HealthSyncDelta(
                dailySteps = listOf(DailyStepsSample("2026-12-26", "Asia/Kolkata", 4250L)),
                upsertedWorkouts = emptyList(),
                deletedExternalIds = emptyList(),
                latestSleepHours = null,
                averageHeartRateBpm = null
            ),
            existingActivities = afterFirst.activities,
            activeChallenges = listOf(stepChallenge),
            nowUtc = 2000L
        )

        assertEquals(1, secondSyncEvents.size)
        assertEquals(EventType.ACTIVITY_CORRECTED, secondSyncEvents.first().eventType)

        val afterSecond = projector.project(firstSyncEvents + secondSyncEvents)
        assertEquals(1, afterSecond.activities.size)
        assertEquals(4250.0, afterSecond.activities.first().quantity, 0.001)
    }

    @Test
    fun `overlapping Health Connect workout does not duplicate manual or timed workout`() {
        val baseStart = 1_700_000_000_000L
        val manualRun = ActivityRecord(
            id = "m1",
            sourceEventId = "ev-m1",
            title = "Morning Run",
            category = ActivityCategory.WALKING_CARDIO,
            measurementType = MeasurementType.TIME_MINUTES,
            quantity = 30.0,
            unitLabel = "min",
            occurredAtUtc = baseStart,
            zoneId = "UTC",
            durationSeconds = 1800L,
            source = EventSource.TIMER
        )

        val overlappingWatchRun = ExternalWorkoutSample(
            externalRecordId = "hc-run-1",
            sourcePackage = "com.watch.app",
            title = "Run",
            category = ActivityCategory.WALKING_CARDIO,
            startTimeUtc = baseStart + 60_000L,
            endTimeUtc = baseStart + 1860_000L,
            zoneId = "UTC"
        )
        val separateEveningWalk = ExternalWorkoutSample(
            externalRecordId = "hc-walk-2",
            sourcePackage = "com.watch.app",
            title = "Evening Walk",
            category = ActivityCategory.WALKING_CARDIO,
            startTimeUtc = baseStart + 8 * 3600_000L,
            endTimeUtc = baseStart + 8 * 3600_000L + 1200_000L,
            zoneId = "UTC"
        )

        val events = deduplicator.buildEventsFromDelta(
            delta = HealthSyncDelta(
                dailySteps = emptyList(),
                upsertedWorkouts = listOf(overlappingWatchRun, separateEveningWalk),
                deletedExternalIds = emptyList(),
                latestSleepHours = null,
                averageHeartRateBpm = null
            ),
            existingActivities = listOf(manualRun),
            activeChallenges = emptyList(),
            nowUtc = baseStart + 9 * 3600_000L
        )

        assertEquals(1, events.size)
        val payload = events.first().payload as EventPayload.ActivityLogged
        assertEquals("hc-walk-2", payload.externalRecordId)
        assertEquals(20.0, payload.quantity, 0.001)
    }

    @Test
    fun `deleted Health Connect record supersedes activity cleanly`() {
        val synced = ActivityRecord(
            id = "hc-w1",
            sourceEventId = "ev-1",
            title = "Walk",
            category = ActivityCategory.WALKING_CARDIO,
            measurementType = MeasurementType.TIME_MINUTES,
            quantity = 20.0,
            unitLabel = "min",
            occurredAtUtc = 1000L,
            zoneId = "UTC",
            durationSeconds = 1200L,
            source = EventSource.HEALTH_CONNECT,
            externalRecordId = "w1"
        )

        val deleteEvents = deduplicator.buildEventsFromDelta(
            delta = HealthSyncDelta(
                dailySteps = emptyList(),
                upsertedWorkouts = emptyList(),
                deletedExternalIds = listOf("w1"),
                latestSleepHours = null,
                averageHeartRateBpm = null
            ),
            existingActivities = listOf(synced),
            activeChallenges = emptyList(),
            nowUtc = 2000L
        )

        assertEquals(1, deleteEvents.size)
        val correction = deleteEvents.first().payload as EventPayload.ActivityCorrected
        assertEquals(0.0, correction.correctedQuantity, 0.001)
        assertTrue(correction.reason!!.contains("Deleted"))
    }
}
