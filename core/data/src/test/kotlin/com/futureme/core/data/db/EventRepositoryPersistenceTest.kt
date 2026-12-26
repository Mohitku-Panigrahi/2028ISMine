package com.futureme.core.data.db

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.futureme.core.data.repository.EventRepositoryImpl
import com.futureme.core.domain.EventProjectionEngine
import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ChallengeDifficulty
import com.futureme.core.model.EventEnvelope
import com.futureme.core.model.EventPayload
import com.futureme.core.model.EventSource
import com.futureme.core.model.EventType
import com.futureme.core.model.MeasurementType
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
}
