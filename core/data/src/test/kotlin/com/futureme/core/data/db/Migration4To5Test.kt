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
class Migration4To5Test {

    private val testDbName = "migration-4-to-5-db"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        FutureMeDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun `migrate 4 to 5 adds questClassification with MAIN_QUEST default and preserves existing challenges`() {
        helper.createDatabase(testDbName, 4).apply {
            execSQL(
                """
                INSERT INTO challenges (
                    id, title, description, category, measurementType, unitLabel,
                    targetQuantity, completedQuantity, startDateIso, deadlineDateIso,
                    status, difficulty, maxSafeDailyCap, minimumViableQuantity, createdAtUtc
                ) VALUES (
                    'ch-pushups', '1,000 Push-Ups', 'Upper body consistency', 'STRENGTH',
                    'REPETITIONS', 'reps', 1000.0, 240.0, '2026-01-01', '2026-03-01',
                    'ACTIVE', 'MODERATE', 80.0, 10.0, 1767225600000
                )
                """.trimIndent()
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(
            testDbName,
            5,
            true,
            FutureMeDatabase.MIGRATION_4_5
        )

        migrated.query("SELECT id, title, completedQuantity, questClassification FROM challenges").use { cursor ->
            assertEquals(1, cursor.count)
            cursor.moveToFirst()
            assertEquals("ch-pushups", cursor.getString(0))
            assertEquals("1,000 Push-Ups", cursor.getString(1))
            assertEquals(240.0, cursor.getDouble(2), 0.001)
            assertEquals("MAIN_QUEST", cursor.getString(3))
        }
        migrated.close()
    }
}
