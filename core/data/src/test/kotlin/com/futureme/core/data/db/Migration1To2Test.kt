package com.futureme.core.data.db

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class Migration1To2Test {

    private val testDbName = "migration-test-db"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        FutureMeDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun `migrate 1 to 2 preserves existing events and creates active_timer_session`() {
        helper.createDatabase(testDbName, 1).apply {
            execSQL(
                """
                INSERT INTO events (id, sequenceOrder, eventType, occurredAtUtc, recordedAtUtc, zoneId, source, supersedesEventId, payloadVersion, payloadJson, note)
                VALUES ('ev-1', 1, 'CHALLENGE_CREATED', 1000, 1000, 'UTC', 'MANUAL', NULL, 1, '{}', NULL)
                """.trimIndent()
            )
            close()
        }

        val migratedDb = helper.runMigrationsAndValidate(
            testDbName,
            2,
            true,
            FutureMeDatabase.MIGRATION_1_2
        )

        migratedDb.query("SELECT id FROM events").use { cursor ->
            assertEquals(1, cursor.count)
            cursor.moveToFirst()
            assertEquals("ev-1", cursor.getString(0))
        }

        migratedDb.execSQL(
            """
            INSERT INTO active_timer_session (id, challengeId, title, category, measurementType, unitLabel, startedAtUtc, accumulatedPausedMs, lastPausedAtUtc, state, targetDurationSeconds, isIntenseSession)
            VALUES ('t-1', NULL, 'Walk', 'WALKING_CARDIO', 'TIME_MINUTES', 'min', 5000, 0, NULL, 'RUNNING', NULL, 0)
            """.trimIndent()
        )
        migratedDb.query("SELECT title FROM active_timer_session WHERE id = 't-1'").use { cursor ->
            assertEquals(1, cursor.count)
            cursor.moveToFirst()
            assertEquals("Walk", cursor.getString(0))
        }
        migratedDb.close()
    }
}
