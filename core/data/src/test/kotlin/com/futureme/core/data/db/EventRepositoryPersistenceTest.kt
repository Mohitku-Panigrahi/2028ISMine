package com.futureme.core.data.db

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.futureme.core.data.repository.EventRepositoryImpl
import com.futureme.core.domain.EventProjectionEngine
import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.BodyZone
import com.futureme.core.model.ChallengeDifficulty
import com.futureme.core.model.EventEnvelope
import com.futureme.core.model.EventPayload
import com.futureme.core.model.EventSource
import com.futureme.core.model.EventType
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.RestReason
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EventRepositoryPersistenceTest {

    private lateinit var db: FutureMeDatabase
    private lateinit var repo: EventRepositoryImpl

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, FutureMeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = EventRepositoryImpl(db, EventProjectionEngine())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `persisted events survive export clear and import round trip`() = runTest {
        repo.appendEvent(
            EventEnvelope(
                id = "ev-1",
                eventType = EventType.CHALLENGE_CREATED,
                occurredAtUtc = 1_700_000_000_000L,
                recordedAtUtc = 1_700_000_000_000L,
                zoneId = "Asia/Kolkata",
                source = EventSource.MANUAL,
                payload = EventPayload.ChallengeCreated(
                    challengeId = "ch-1",
                    title = "1000 Push-ups",
                    description = "60-day challenge",
                    category = ActivityCategory.STRENGTH,
                    measurementType = MeasurementType.REPETITIONS,
                    unitLabel = "reps",
                    targetQuantity = 1000.0,
                    startDateIso = "2026-12-26",
                    deadlineDateIso = "2027-02-23",
                    difficulty = ChallengeDifficulty.CHALLENGING
                )
            )
        )
        repo.appendEvent(
            EventEnvelope(
                id = "ev-2",
                eventType = EventType.ACTIVITY_LOGGED,
                occurredAtUtc = 1_700_000_100_000L,
                recordedAtUtc = 1_700_000_100_000L,
                zoneId = "Asia/Kolkata",
                source = EventSource.MANUAL,
                payload = EventPayload.ActivityLogged(
                    activityId = "act-1",
                    challengeId = "ch-1",
                    title = "Morning Push-ups",
                    category = ActivityCategory.STRENGTH,
                    measurementType = MeasurementType.REPETITIONS,
                    quantity = 25.0,
                    unitLabel = "reps",
                    sets = 2,
                    reps = 25
                )
            )
        )

        val json = repo.exportAllAsJson()
        repo.clearAllLocalData()
        assertEquals(0, repo.observeChallenges().first().size)

        val result = repo.importFromJson(json)
        assertTrue(result.isSuccess)
        assertEquals(2, result.getOrNull())

        val restoredChallenges = repo.observeChallenges().first()
        assertEquals(1, restoredChallenges.size)
        assertEquals(25.0, restoredChallenges.first().completedQuantity, 0.001)
    }

    @Test
    fun `legacy v0_1_0 JSON backup without questClassification loads cleanly into database`() = runTest {
        val legacyJson = """
            {
              "schemaVersion": 1,
              "exportedAtUtc": 1766700000000,
              "events": [
                {
                  "id": "legacy-ev-1",
                  "sequenceOrder": 1,
                  "eventType": "CHALLENGE_CREATED",
                  "occurredAtUtc": 1766600000000,
                  "recordedAtUtc": 1766600000000,
                  "zoneId": "Asia/Kolkata",
                  "source": "MANUAL",
                  "payloadVersion": 1,
                  "payload": {
                    "type": "challenge_created",
                    "challengeId": "legacy-ch-1",
                    "title": "1,000 Push-Ups",
                    "description": "Legacy mission",
                    "category": "STRENGTH",
                    "measurementType": "REPETITIONS",
                    "unitLabel": "reps",
                    "targetQuantity": 1000.0,
                    "startDateIso": "2026-12-20",
                    "deadlineDateIso": "2027-02-18",
                    "difficulty": "MODERATE"
                  }
                },
                {
                  "id": "legacy-ev-2",
                  "sequenceOrder": 2,
                  "eventType": "ACTIVITY_LOGGED",
                  "occurredAtUtc": 1766603600000,
                  "recordedAtUtc": 1766603600000,
                  "zoneId": "Asia/Kolkata",
                  "source": "MANUAL",
                  "payloadVersion": 1,
                  "payload": {
                    "type": "activity_logged",
                    "activityId": "legacy-act-1",
                    "challengeId": "legacy-ch-1",
                    "title": "Push-ups",
                    "category": "STRENGTH",
                    "measurementType": "REPETITIONS",
                    "quantity": 20.0,
                    "unitLabel": "reps",
                    "primaryMuscle": "CHEST",
                    "movementPattern": "PUSH"
                  }
                }
              ]
            }
        """.trimIndent()

        val result = repo.importFromJson(legacyJson)
        assertTrue(result.isSuccess)
        assertEquals(2, result.getOrNull())

        val challenges = repo.observeChallenges().first()
        val activities = repo.observeUnifiedTimeline().first()
        assertEquals(1, challenges.size)
        assertEquals(1, activities.size)
        assertEquals(20.0, challenges.first().completedQuantity, 0.001)
    }

    @Test
    fun `all v0_2 event payloads survive JSON export clear and import round trip across all projections`() = runTest {
        val zone = java.time.ZoneId.of("Asia/Kolkata")
        fun ts(month: Int, day: Int, hour: Int): Long =
            java.time.LocalDate.of(2026, month, day).atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

        val events = listOf(
            EventEnvelope(
                id = "ev-v2-create",
                eventType = EventType.CHALLENGE_CREATED,
                occurredAtUtc = ts(12, 20, 8),
                recordedAtUtc = ts(12, 20, 8),
                zoneId = "Asia/Kolkata",
                source = EventSource.MANUAL,
                payload = EventPayload.ChallengeCreated(
                    challengeId = "ch-v2",
                    title = "Strict Push-ups",
                    description = "Build capacity",
                    category = ActivityCategory.STRENGTH,
                    measurementType = MeasurementType.REPETITIONS,
                    unitLabel = "reps",
                    targetQuantity = 1000.0,
                    startDateIso = "2026-12-20",
                    deadlineDateIso = "2027-02-20",
                    difficulty = ChallengeDifficulty.CHALLENGING,
                    startingTarget = 15.0,
                    legendTarget = 50.0,
                    legendLabel = "Strict single set",
                    countTodayEnabled = true
                )
            ),
            EventEnvelope(
                id = "ev-v2-update",
                eventType = EventType.CHALLENGE_UPDATED,
                occurredAtUtc = ts(12, 21, 9),
                recordedAtUtc = ts(12, 21, 9),
                zoneId = "Asia/Kolkata",
                source = EventSource.MANUAL,
                payload = EventPayload.ChallengeUpdated(
                    challengeId = "ch-v2",
                    startingTarget = 18.0,
                    legendTarget = 60.0,
                    legendLabel = "Strict unbroken set"
                )
            ),
            EventEnvelope(
                id = "ev-v2-lock",
                eventType = EventType.DAILY_TARGET_LOCKED,
                occurredAtUtc = ts(12, 25, 0),
                recordedAtUtc = ts(12, 25, 0),
                zoneId = "Asia/Kolkata",
                source = EventSource.SYSTEM,
                payload = EventPayload.DailyTargetLocked(
                    dateIso = "2026-12-25",
                    challengeId = "ch-v2",
                    rivalTarget = 18.0,
                    settingsVersion = 2
                )
            ),
            EventEnvelope(
                id = "ev-v2-rest",
                eventType = EventType.REST_DAY_MARKED,
                occurredAtUtc = ts(12, 24, 10),
                recordedAtUtc = ts(12, 26, 9),
                zoneId = "Asia/Kolkata",
                source = EventSource.BACKFILL,
                payload = EventPayload.RestDayMarked(
                    dateIso = "2026-12-24",
                    challengeId = "ch-v2",
                    reason = RestReason.ILLNESS
                )
            ),
            EventEnvelope(
                id = "ev-v2-soreness",
                eventType = EventType.MUSCLE_SORENESS_LOGGED,
                occurredAtUtc = ts(12, 26, 10),
                recordedAtUtc = ts(12, 26, 10),
                zoneId = "Asia/Kolkata",
                source = EventSource.MANUAL,
                payload = EventPayload.MuscleSorenessLogged(
                    dateIso = "2026-12-26",
                    zoneScores = mapOf(BodyZone.CHEST to 2, BodyZone.TRICEPS to 1),
                    hasSharpOrJointPain = true,
                    hasSwelling = false,
                    hasDarkUrine = false
                )
            ),
            EventEnvelope(
                id = "ev-v2-book",
                eventType = EventType.BOOK_REFLECTION_SAVED,
                occurredAtUtc = ts(12, 26, 11),
                recordedAtUtc = ts(12, 26, 11),
                zoneId = "Asia/Kolkata",
                source = EventSource.MANUAL,
                payload = EventPayload.BookReflectionSaved(
                    dateIso = "2026-12-26",
                    reflectionText = "Rested when sore, kept discipline intact."
                )
            ),
            EventEnvelope(
                id = "ev-v2-body",
                eventType = EventType.BODY_MEASUREMENT_LOGGED,
                occurredAtUtc = ts(12, 26, 12),
                recordedAtUtc = ts(12, 26, 12),
                zoneId = "Asia/Kolkata",
                source = EventSource.MANUAL,
                payload = EventPayload.BodyMeasurementLogged(
                    measurementId = "bm-1",
                    dateIso = "2026-12-26",
                    weightKg = 71.4,
                    heightCm = 175.0
                )
            ),
            EventEnvelope(
                id = "ev-v2-benchmark",
                eventType = EventType.COMPARABLE_BENCHMARK_LOGGED,
                occurredAtUtc = ts(12, 26, 13),
                recordedAtUtc = ts(12, 26, 13),
                zoneId = "Asia/Kolkata",
                source = EventSource.MANUAL,
                payload = EventPayload.ComparableBenchmarkLogged(
                    benchmarkId = "bench-1",
                    challengeId = "ch-v2",
                    title = "Max Push-Ups Test",
                    category = ActivityCategory.STRENGTH,
                    scoreValue = 28.0,
                    unitLabel = "reps",
                    conditionNote = "Rested 48h, strict chest-to-fist"
                )
            )
        )
        repo.appendEvents(events)

        val backupJson = repo.exportAllAsJson()
        repo.clearAllLocalData()

        val imported = repo.importFromJson(backupJson)
        assertTrue(imported.isSuccess)
        assertEquals(events.size, imported.getOrNull())

        val ch = repo.observeChallenges().first().single()
        assertEquals(18.0, ch.startingTarget ?: 0.0, 0.001)
        assertEquals(60.0, ch.legendTarget ?: 0.0, 0.001)
        assertEquals("Strict unbroken set", ch.legendLabel)
        assertTrue(ch.countTodayEnabled)

        assertEquals(2, repo.observeMissionSettingsVersions().first().size)
        val locked = repo.observeDailyTargets().first().single()
        assertEquals(18.0, locked.rivalTarget, 0.001)
        assertEquals(2, locked.settingsVersion)

        val rest = repo.observeRestDays().first().single()
        assertEquals(RestReason.ILLNESS, rest.reason)
        assertTrue(rest.isBackdatedIllness)

        val soreness = repo.observeSorenessLogs().first().single()
        assertEquals(2, soreness.zoneScores[BodyZone.CHEST])
        assertEquals(1, soreness.zoneScores[BodyZone.TRICEPS])
        assertTrue(soreness.requiresUrgentMedicalAttention)

        assertEquals("Rested when sore, kept discipline intact.", repo.observeBookReflections().first().single().reflectionText)
        assertEquals(71.4, repo.observeBodyMeasurements().first().single().weightKg ?: 0.0, 0.001)
        assertEquals(28.0, repo.observeBenchmarks().first().single().scoreValue, 0.001)
    }

    @Test
    fun `rebuilding projections twice from the same event stream produces identical results`() = runTest {
        val sampleEvents = listOf(
            EventEnvelope(
                id = "ev-r1",
                eventType = EventType.CHALLENGE_CREATED,
                occurredAtUtc = 1_766_600_000_000L,
                recordedAtUtc = 1_766_600_000_000L,
                zoneId = "Asia/Kolkata",
                source = EventSource.MANUAL,
                payload = EventPayload.ChallengeCreated(
                    challengeId = "ch-r1",
                    title = "Squats",
                    description = "Legs",
                    category = ActivityCategory.STRENGTH,
                    measurementType = MeasurementType.REPETITIONS,
                    unitLabel = "reps",
                    targetQuantity = 1000.0,
                    startDateIso = "2026-12-20",
                    deadlineDateIso = "2027-02-20",
                    difficulty = ChallengeDifficulty.MODERATE,
                    startingTarget = 20.0
                )
            ),
            EventEnvelope(
                id = "ev-r2",
                eventType = EventType.ACTIVITY_LOGGED,
                occurredAtUtc = 1_766_610_000_000L,
                recordedAtUtc = 1_766_610_000_000L,
                zoneId = "Asia/Kolkata",
                source = EventSource.MANUAL,
                payload = EventPayload.ActivityLogged(
                    activityId = "act-r1",
                    challengeId = "ch-r1",
                    title = "Squats",
                    category = ActivityCategory.STRENGTH,
                    measurementType = MeasurementType.REPETITIONS,
                    quantity = 25.0,
                    unitLabel = "reps"
                )
            ),
            EventEnvelope(
                id = "ev-r3",
                eventType = EventType.DAILY_TARGET_LOCKED,
                occurredAtUtc = 1_766_620_000_000L,
                recordedAtUtc = 1_766_620_000_000L,
                zoneId = "Asia/Kolkata",
                source = EventSource.SYSTEM,
                payload = EventPayload.DailyTargetLocked("2026-12-21", "ch-r1", 20.0, 1)
            ),
            EventEnvelope(
                id = "ev-r4",
                eventType = EventType.BOOK_REFLECTION_SAVED,
                occurredAtUtc = 1_766_630_000_000L,
                recordedAtUtc = 1_766_630_000_000L,
                zoneId = "Asia/Kolkata",
                source = EventSource.MANUAL,
                payload = EventPayload.BookReflectionSaved("2026-12-21", "Steady set.")
            )
        )
        repo.appendEvents(sampleEvents)

        val projectionEngine = EventProjectionEngine()
        assertEquals(projectionEngine.project(repo.getAllEvents()), projectionEngine.project(repo.getAllEvents()))

        suspend fun snapshot() = listOf(
            repo.observeChallenges().first(),
            repo.observeUnifiedTimeline().first(),
            repo.observeLatestCheckIn().first(),
            repo.observeDailyTargets().first(),
            repo.observeMissionSettingsVersions().first(),
            repo.observeRestDays().first(),
            repo.observeSorenessLogs().first(),
            repo.observeBookReflections().first(),
            repo.observeBodyMeasurements().first(),
            repo.observeBenchmarks().first()
        )

        val firstPass = snapshot()
        repo.rebuildProjectionsFromEvents()
        val secondPass = snapshot()
        repo.rebuildProjectionsFromEvents()
        val thirdPass = snapshot()

        assertEquals(firstPass, secondPass)
        assertEquals(secondPass, thirdPass)
    }
}
