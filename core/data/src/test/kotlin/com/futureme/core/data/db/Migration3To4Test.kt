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
class Migration3To4Test {

    private val testDbName = "migration-3-to-4-db"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        FutureMeDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun `migrate 3 to 4 drops companion_snapshots and preserves reminder_rules`() {
        helper.createDatabase(testDbName, 3).apply {
            execSQL(
                """
                INSERT INTO reminder_rules (id, targetType, title, message, enabled, triggerHour, triggerMinute, quietStartMinute, quietEndMinute, minIntervalHours, lastTriggeredUtc, snoozedUntilUtc)
                VALUES ('rem-dsa', 'DSA_PRACTICE', 'DSA Practice', 'Log problems directly', 1, 20, 0, 1320, 420, 24, NULL, NULL)
                """.trimIndent()
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(
            testDbName,
            4,
            true,
            FutureMeDatabase.MIGRATION_3_4
        )

        migrated.query("SELECT id FROM reminder_rules").use { c ->
            assertEquals(1, c.count)
        }
        migrated.close()
    }
}
