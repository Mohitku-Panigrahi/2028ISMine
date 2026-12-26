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
            close()
        }

        val migrated = helper.runMigrationsAndValidate(
            testDbName,
            6,
            true,
            FutureMeDatabase.MIGRATION_5_6
        )

        migrated.query("SELECT id, title, completedQuantity, countTodayEnabled FROM challenges").use { cursor ->
            assertEquals(1, cursor.count)
            cursor.moveToFirst()
            assertEquals("ch-dsa", cursor.getString(0))
            assertEquals("300 DSA Problems", cursor.getString(1))
            assertEquals(45.0, cursor.getDouble(2), 0.001)
            assertEquals(0, cursor.getInt(3))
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
        migrated.close()
    }
}
