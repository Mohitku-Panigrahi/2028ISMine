package com.futureme.core.data.db

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class Migration5To6Test {

    private val testDbName = "migration-5-to-6-db"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        FutureMeDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun `migrate 5 to 6 adds v0_2 projection tables and preserves v5 challenges`() {
        helper.createDatabase(testDbName, 5).apply {
            execSQL(
                """
                INSERT INTO events (
                    id, sequenceOrder, eventType, occurredAtUtc, recordedAtUtc,
                    zoneId, source, supersedesEventId, payloadVersion, payloadJson, note
                ) VALUES (
                    'ev-v5-1', 1, 'CHALLENGE_CREATED', 1764547200000, 1764547200000,
                    'Asia/Kolkata', 'MANUAL', NULL, 1, '{"type":"challenge_created"}', NULL
                )
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO challenges (
                    id, title, description, category, measurementType, unitLabel,
                    targetQuantity, completedQuantity, startDateIso, deadlineDateIso,
                    status, difficulty, maxSafeDailyCap, minimumViableQuantity, createdAtUtc,
                    questClassification
                ) VALUES (
                    'ch-dsa', '300 DSA Problems', 'Consistency quest', 'DSA_CODING',
                    'REPETITIONS', 'problems', 300.0, 45.0, '2026-12-01', '2027-02-01',
                    'ACTIVE', 'CHALLENGING', 10.0, 1.0, 1764547200000, 'MAIN_QUEST'
                )
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO activity_records (
                    id, sourceEventId, challengeId, title, category, measurementType,
                    quantity, unitLabel, occurredAtUtc, zoneId, durationSeconds,
                    sets, reps, weightKg, distanceMeters, primaryMuscle,
                    secondaryMusclesJson, movementPattern, rpe, source,
                    isSuperseded, externalRecordId, externalSourcePackage, note
                ) VALUES (
                    'act-v5-1', 'ev-v5-2', 'ch-dsa', 'Solved DP Set', 'DSA_CODING', 'REPETITIONS',
                    5.0, 'problems', 1764550800000, 'Asia/Kolkata', 1800,
                    NULL, NULL, NULL, NULL, 'NONE',
                    '[]', 'NONE', NULL, 'MANUAL',
                    0, NULL, NULL, 'clean'
                )
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO recovery_checkins (dateIso, soreness, fatigue, energy, sleepHours, recordedAtUtc)
                VALUES ('2026-12-01', 1, 2, 4, 7.5, 1764547200000)
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO active_timer_session (
                    id, challengeId, title, category, measurementType, unitLabel,
                    startedAtUtc, accumulatedPausedMs, lastPausedAtUtc, state, targetDurationSeconds, isIntenseSession
                ) VALUES (
                    'tm-v5', 'ch-dsa', 'DSA Sprint', 'DSA_CODING', 'TIME_MINUTES', 'min',
                    1764550800000, 0, NULL, 'PAUSED', 1500, 0
                )
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO reminder_rules (
                    id, targetType, title, message, enabled, triggerHour, triggerMinute,
                    quietStartMinute, quietEndMinute, minIntervalHours, lastTriggeredUtc, snoozedUntilUtc
                ) VALUES (
                    'rem-v5', 'DSA_PRACTICE', 'DSA Reminder', 'Practice daily', 1, 20, 0,
                    1320, 420, 24, NULL, NULL
                )
                """.trimIndent()
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(
            testDbName,
            6,
            true,
            FutureMeDatabase.MIGRATION_5_6
        )

        migrated.query("PRAGMA user_version").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(6, c.getInt(0))
        }

        migrated.query("SELECT id, sequenceOrder, payloadJson FROM events").use { c ->
            assertEquals(1, c.count)
            assertTrue(c.moveToFirst())
            assertEquals("ev-v5-1", c.getString(0))
            assertEquals(1L, c.getLong(1))
            assertEquals("""{"type":"challenge_created"}""", c.getString(2))
        }

        migrated.query("SELECT id, title, completedQuantity, countTodayEnabled FROM challenges").use { cursor ->
            assertEquals(1, cursor.count)
            cursor.moveToFirst()
            assertEquals("ch-dsa", cursor.getString(0))
            assertEquals("300 DSA Problems", cursor.getString(1))
            assertEquals(45.0, cursor.getDouble(2), 0.001)
            assertEquals(0, cursor.getInt(3))
        }

        migrated.query("SELECT id, challengeId, quantity, note FROM activity_records").use { c ->
            assertEquals(1, c.count)
            assertTrue(c.moveToFirst())
            assertEquals("act-v5-1", c.getString(0))
            assertEquals("ch-dsa", c.getString(1))
            assertEquals(5.0, c.getDouble(2), 0.001)
            assertEquals("clean", c.getString(3))
        }

        migrated.query("SELECT dateIso, sleepHours FROM recovery_checkins").use { c ->
            assertEquals(1, c.count)
            assertTrue(c.moveToFirst())
            assertEquals("2026-12-01", c.getString(0))
            assertEquals(7.5, c.getDouble(1), 0.001)
        }
        migrated.query("SELECT id, state FROM active_timer_session").use { c ->
            assertEquals(1, c.count)
            assertTrue(c.moveToFirst())
            assertEquals("tm-v5", c.getString(0))
            assertEquals("PAUSED", c.getString(1))
        }
        migrated.query("SELECT id, enabled FROM reminder_rules").use { c ->
            assertEquals(1, c.count)
            assertTrue(c.moveToFirst())
            assertEquals("rem-v5", c.getString(0))
            assertEquals(1, c.getInt(1))
        }

        listOf(
            "daily_mission_targets",
            "mission_settings_versions",
            "rest_day_records",
            "muscle_soreness_logs",
            "book_reflections",
            "body_measurements",
            "comparable_benchmarks"
        ).forEach { table ->
            migrated.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'").use { c ->
                assertTrue("Expected table $table to exist", c.count == 1)
            }
        }

        listOf(
            "index_mission_settings_versions_challengeId",
            "index_rest_day_records_dateIso",
            "index_body_measurements_recordedAtUtc",
            "index_comparable_benchmarks_occurredAtUtc"
        ).forEach { idx ->
            migrated.query("SELECT name FROM sqlite_master WHERE type='index' AND name='$idx'").use { c ->
                assertTrue("Expected index $idx to exist", c.count == 1)
            }
        }
        migrated.close()
    }
}
