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
class Migration2To3Test {

    private val testDbName = "migration-2-to-3-db"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        FutureMeDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun `migrate 2 to 3 preserves timer session and creates companion and reminder tables`() {
        helper.createDatabase(testDbName, 2).apply {
            execSQL(
                """
                INSERT INTO active_timer_session (id, challengeId, title, category, measurementType, unitLabel, startedAtUtc, accumulatedPausedMs, lastPausedAtUtc, state, targetDurationSeconds, isIntenseSession)
                VALUES ('t1', NULL, 'Deep Focus', 'COGNITIVE_CHESS', 'TIME_MINUTES', 'min', 1000, 0, NULL, 'RUNNING', NULL, 1)
                """.trimIndent()
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(
            testDbName,
            3,
            true,
            FutureMeDatabase.MIGRATION_2_3
        )

        migrated.query("SELECT id FROM active_timer_session").use { c ->
            assertEquals(1, c.count)
        }

        migrated.execSQL(
            """
            INSERT INTO reminder_rules (id, targetType, title, message, enabled, triggerHour, triggerMinute, quietStartMinute, quietEndMinute, minIntervalHours, lastTriggeredUtc, snoozedUntilUtc)
            VALUES ('rem-1', 'WHOAMI_APP', 'WHOAMI', 'Open WHOAMI', 1, 21, 0, 1320, 420, 24, NULL, NULL)
            """.trimIndent()
        )
        migrated.query("SELECT title FROM reminder_rules").use { c ->
            assertEquals(1, c.count)
            c.moveToFirst()
            assertEquals("WHOAMI", c.getString(0))
        }
        migrated.close()
    }
}
