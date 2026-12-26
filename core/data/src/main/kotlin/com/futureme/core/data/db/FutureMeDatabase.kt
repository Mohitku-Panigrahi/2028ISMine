package com.futureme.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        EventEntity::class,
        ChallengeEntity::class,
        ActivityRecordEntity::class,
        RecoveryCheckInEntity::class,
        ActiveTimerEntity::class,
        ReminderRuleEntity::class,
        DailyMissionTargetEntity::class,
        MissionSettingsVersionEntity::class,
        RestDayRecordEntity::class,
        MuscleSorenessLogEntity::class,
        BookReflectionEntity::class,
        BodyMeasurementEntity::class,
        ComparableBenchmarkEntity::class
    ],
    version = 6,
    exportSchema = true
)
abstract class FutureMeDatabase : RoomDatabase() {
    abstract fun eventDao(): EventDao
    abstract fun challengeDao(): ChallengeDao
    abstract fun activityRecordDao(): ActivityRecordDao
    abstract fun recoveryCheckInDao(): RecoveryCheckInDao
    abstract fun activeTimerDao(): ActiveTimerDao
    abstract fun reminderRuleDao(): ReminderRuleDao
    abstract fun dailyMissionTargetDao(): DailyMissionTargetDao
    abstract fun missionSettingsVersionDao(): MissionSettingsVersionDao
    abstract fun restDayRecordDao(): RestDayRecordDao
    abstract fun muscleSorenessLogDao(): MuscleSorenessLogDao
    abstract fun bookReflectionDao(): BookReflectionDao
    abstract fun bodyMeasurementDao(): BodyMeasurementDao
    abstract fun comparableBenchmarkDao(): ComparableBenchmarkDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `active_timer_session` (
                        `id` TEXT NOT NULL,
                        `challengeId` TEXT,
                        `title` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `measurementType` TEXT NOT NULL,
                        `unitLabel` TEXT NOT NULL,
                        `startedAtUtc` INTEGER NOT NULL,
                        `accumulatedPausedMs` INTEGER NOT NULL,
                        `lastPausedAtUtc` INTEGER,
                        `state` TEXT NOT NULL,
                        `targetDurationSeconds` INTEGER,
                        `isIntenseSession` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `companion_snapshots` (
                        `appType` TEXT NOT NULL,
                        `snapshotDateIso` TEXT NOT NULL,
                        `importedAtUtc` INTEGER NOT NULL,
                        `contentHash` TEXT NOT NULL,
                        `currentDay` INTEGER,
                        `totalDays` INTEGER,
                        `completedTasksCount` INTEGER,
                        `dsaProblemsSolved` INTEGER,
                        `currentStreak` INTEGER,
                        `checkInsCount` INTEGER,
                        `privacyNotice` TEXT NOT NULL,
                        PRIMARY KEY(`appType`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `reminder_rules` (
                        `id` TEXT NOT NULL,
                        `targetType` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `message` TEXT NOT NULL,
                        `enabled` INTEGER NOT NULL,
                        `triggerHour` INTEGER NOT NULL,
                        `triggerMinute` INTEGER NOT NULL,
                        `quietStartMinute` INTEGER NOT NULL,
                        `quietEndMinute` INTEGER NOT NULL,
                        `minIntervalHours` INTEGER NOT NULL,
                        `lastTriggeredUtc` INTEGER,
                        `snoozedUntilUtc` INTEGER,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `companion_snapshots`")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `challenges` ADD COLUMN `questClassification` TEXT NOT NULL DEFAULT 'MAIN_QUEST'"
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `challenges` ADD COLUMN `startingTarget` REAL")
                db.execSQL("ALTER TABLE `challenges` ADD COLUMN `legendTarget` REAL")
                db.execSQL("ALTER TABLE `challenges` ADD COLUMN `legendLabel` TEXT")
                db.execSQL("ALTER TABLE `challenges` ADD COLUMN `countTodayEnabled` INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_mission_targets` (
                        `dateIso` TEXT NOT NULL,
                        `challengeId` TEXT NOT NULL,
                        `rivalTarget` REAL NOT NULL,
                        `settingsVersion` INTEGER NOT NULL,
                        `lockedAtUtc` INTEGER NOT NULL,
                        PRIMARY KEY(`dateIso`, `challengeId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `mission_settings_versions` (
                        `id` TEXT NOT NULL,
                        `challengeId` TEXT NOT NULL,
                        `effectiveFromUtc` INTEGER NOT NULL,
                        `versionNumber` INTEGER NOT NULL,
                        `startingTarget` REAL NOT NULL,
                        `targetQuantity` REAL NOT NULL,
                        `deadlineDateIso` TEXT NOT NULL,
                        `legendTarget` REAL,
                        `legendLabel` TEXT,
                        `countTodayEnabled` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_mission_settings_versions_challengeId` ON `mission_settings_versions` (`challengeId`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `rest_day_records` (
                        `id` TEXT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `challengeId` TEXT,
                        `reason` TEXT NOT NULL,
                        `recordedAtUtc` INTEGER NOT NULL,
                        `zoneId` TEXT NOT NULL,
                        `isValidOnDay` INTEGER NOT NULL,
                        `isBackdatedIllness` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_rest_day_records_dateIso` ON `rest_day_records` (`dateIso`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `muscle_soreness_logs` (
                        `dateIso` TEXT NOT NULL,
                        `zoneScoresJson` TEXT NOT NULL,
                        `hasSharpOrJointPain` INTEGER NOT NULL,
                        `hasSwelling` INTEGER NOT NULL,
                        `hasDarkUrine` INTEGER NOT NULL,
                        `recordedAtUtc` INTEGER NOT NULL,
                        PRIMARY KEY(`dateIso`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `book_reflections` (
                        `dateIso` TEXT NOT NULL,
                        `reflectionText` TEXT NOT NULL,
                        `updatedAtUtc` INTEGER NOT NULL,
                        PRIMARY KEY(`dateIso`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `body_measurements` (
                        `id` TEXT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `weightKg` REAL,
                        `heightCm` REAL,
                        `recordedAtUtc` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_body_measurements_recordedAtUtc` ON `body_measurements` (`recordedAtUtc`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `comparable_benchmarks` (
                        `id` TEXT NOT NULL,
                        `challengeId` TEXT,
                        `title` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `scoreValue` REAL NOT NULL,
                        `unitLabel` TEXT NOT NULL,
                        `occurredAtUtc` INTEGER NOT NULL,
                        `zoneId` TEXT NOT NULL,
                        `conditionNote` TEXT,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_comparable_benchmarks_occurredAtUtc` ON `comparable_benchmarks` (`occurredAtUtc`)")
            }
        }
    }
}
