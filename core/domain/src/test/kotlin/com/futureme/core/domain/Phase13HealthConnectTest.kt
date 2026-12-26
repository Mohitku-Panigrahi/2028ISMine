package com.futureme.core.domain

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.DailyStepsSample
import com.futureme.core.model.EventSource
import com.futureme.core.model.ExternalWorkoutSample
import com.futureme.core.model.HealthSyncDelta
import com.futureme.core.model.HealthSyncSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class Phase13HealthConnectTest {

    private val deduplicator = HealthSyncDeduplicator()

    @Test
    fun `health snapshot handles missing optional distance and calories safely`() {
        val snap = HealthSyncSnapshot(
            syncedAtUtc = 1000L,
            todaySteps = 4200L,
            latestSleepHours = null,
            averageHeartRateBpm = null,
            importedWorkoutsCount = 1,
            permissionGranted = true,
            todayDistanceMeters = null,
            todayActiveCaloriesKcal = null
        )

        assertEquals(4200L, snap.todaySteps)
        assertNull(snap.todayDistanceMeters)
        assertNull(snap.todayActiveCaloriesKcal)
    }

    @Test
    fun `health delta with distance and active calories preserves unified Battle Log dedup`() {
        val today = LocalDate.of(2026, 6, 1)
        val zone = ZoneId.of("UTC")
        val start = today.atTime(7, 0).atZone(zone).toInstant().toEpochMilli()
        val end = today.atTime(7, 30).atZone(zone).toInstant().toEpochMilli()

        val delta = HealthSyncDelta(
            dailySteps = listOf(DailyStepsSample(today.toString(), zone.id, 6500L)),
            upsertedWorkouts = listOf(
                ExternalWorkoutSample(
                    externalRecordId = "hc-run-99",
                    sourcePackage = "com.google.android.apps.fitness",
                    title = "Morning Run",
                    category = ActivityCategory.WALKING_CARDIO,
                    startTimeUtc = start,
                    endTimeUtc = end,
                    zoneId = zone.id,
                    distanceMeters = 4200.0
                )
            ),
            deletedExternalIds = emptyList(),
            latestSleepHours = 7.4,
            averageHeartRateBpm = 62L,
            todayDistanceMeters = 4200.0,
            todayActiveCaloriesKcal = 310.0
        )

        val events = deduplicator.buildEventsFromDelta(
            delta = delta,
            existingActivities = emptyList(),
            activeChallenges = emptyList(),
            nowUtc = end + 10_000L
        )

        assertEquals(2, events.size)
        val projected = EventProjectionEngine().project(events).activities
        assertEquals(2, projected.size)
        assertTrue(projected.all { it.source == EventSource.HEALTH_CONNECT })
        val workout = projected.first { it.externalRecordId == "hc-run-99" }
        assertEquals(4200.0, workout.distanceMeters ?: 0.0, 0.1)
    }
}
