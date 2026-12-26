package com.futureme.core.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "events",
    indices = [
        Index(value = ["sequenceOrder"]),
        Index(value = ["occurredAtUtc"]),
        Index(value = ["supersedesEventId"])
    ]
)
data class EventEntity(
    @PrimaryKey val id: String,
    val sequenceOrder: Long,
    val eventType: String,
    val occurredAtUtc: Long,
    val recordedAtUtc: Long,
    val zoneId: String,
    val source: String,
    val supersedesEventId: String?,
    val payloadVersion: Int,
    val payloadJson: String,
    val note: String?
)

@Entity(tableName = "challenges")
data class ChallengeEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val category: String,
    val measurementType: String,
    val unitLabel: String,
    val targetQuantity: Double,
    val completedQuantity: Double,
    val startDateIso: String,
    val deadlineDateIso: String,
    val status: String,
    val difficulty: String,
    val maxSafeDailyCap: Double?,
    val minimumViableQuantity: Double?,
    val createdAtUtc: Long,
    @ColumnInfo(defaultValue = "MAIN_QUEST")
    val questClassification: String = "MAIN_QUEST",
    val startingTarget: Double? = null,
    val legendTarget: Double? = null,
    val legendLabel: String? = null,
    @ColumnInfo(defaultValue = "0")
    val countTodayEnabled: Boolean = false
)

@Entity(
    tableName = "activity_records",
    indices = [
        Index(value = ["occurredAtUtc"]),
        Index(value = ["challengeId"]),
        Index(value = ["externalRecordId"])
    ]
)
data class ActivityRecordEntity(
    @PrimaryKey val id: String,
    val sourceEventId: String,
    val challengeId: String?,
    val title: String,
    val category: String,
    val measurementType: String,
    val quantity: Double,
    val unitLabel: String,
    val occurredAtUtc: Long,
    val zoneId: String,
    val durationSeconds: Long?,
    val sets: Int?,
    val reps: Int?,
    val weightKg: Double?,
    val distanceMeters: Double?,
    val primaryMuscle: String,
    val secondaryMusclesJson: String,
    val movementPattern: String,
    val rpe: Int?,
    val source: String,
    val isSuperseded: Boolean,
    val externalRecordId: String?,
    val externalSourcePackage: String?,
    val note: String?
)

@Entity(tableName = "recovery_checkins")
data class RecoveryCheckInEntity(
    @PrimaryKey val dateIso: String,
    val soreness: Int,
    val fatigue: Int,
    val energy: Int,
    val sleepHours: Double?,
    val recordedAtUtc: Long
)

@Entity(tableName = "active_timer_session")
data class ActiveTimerEntity(
    @PrimaryKey val id: String,
    val challengeId: String?,
    val title: String,
    val category: String,
    val measurementType: String,
    val unitLabel: String,
    val startedAtUtc: Long,
    val accumulatedPausedMs: Long,
    val lastPausedAtUtc: Long?,
    val state: String,
    val targetDurationSeconds: Long?,
    val isIntenseSession: Boolean
)

@Entity(tableName = "reminder_rules")
data class ReminderRuleEntity(
    @PrimaryKey val id: String,
    val targetType: String,
    val title: String,
    val message: String,
    val enabled: Boolean,
    val triggerHour: Int,
    val triggerMinute: Int,
    val quietStartMinute: Int,
    val quietEndMinute: Int,
    val minIntervalHours: Int,
    val lastTriggeredUtc: Long?,
    val snoozedUntilUtc: Long?
)

@Entity(
    tableName = "daily_mission_targets",
    primaryKeys = ["dateIso", "challengeId"]
)
data class DailyMissionTargetEntity(
    val dateIso: String,
    val challengeId: String,
    val rivalTarget: Double,
    val settingsVersion: Int,
    val lockedAtUtc: Long
)

@Entity(
    tableName = "mission_settings_versions",
    indices = [Index(value = ["challengeId"])]
)
data class MissionSettingsVersionEntity(
    @PrimaryKey val id: String,
    val challengeId: String,
    val effectiveFromUtc: Long,
    val versionNumber: Int,
    val startingTarget: Double,
    val targetQuantity: Double,
    val deadlineDateIso: String,
    val legendTarget: Double?,
    val legendLabel: String?,
    val countTodayEnabled: Boolean
)

@Entity(
    tableName = "rest_day_records",
    indices = [Index(value = ["dateIso"])]
)
data class RestDayRecordEntity(
    @PrimaryKey val id: String,
    val dateIso: String,
    val challengeId: String?,
    val reason: String,
    val recordedAtUtc: Long,
    val zoneId: String,
    val isValidOnDay: Boolean,
    val isBackdatedIllness: Boolean
)

@Entity(tableName = "muscle_soreness_logs")
data class MuscleSorenessLogEntity(
    @PrimaryKey val dateIso: String,
    val zoneScoresJson: String,
    val hasSharpOrJointPain: Boolean,
    val hasSwelling: Boolean,
    val hasDarkUrine: Boolean,
    val recordedAtUtc: Long
)

@Entity(tableName = "book_reflections")
data class BookReflectionEntity(
    @PrimaryKey val dateIso: String,
    val reflectionText: String,
    val updatedAtUtc: Long
)

@Entity(
    tableName = "body_measurements",
    indices = [Index(value = ["recordedAtUtc"])]
)
data class BodyMeasurementEntity(
    @PrimaryKey val id: String,
    val dateIso: String,
    val weightKg: Double?,
    val heightCm: Double?,
    val recordedAtUtc: Long
)

@Entity(
    tableName = "comparable_benchmarks",
    indices = [Index(value = ["occurredAtUtc"])]
)
data class ComparableBenchmarkEntity(
    @PrimaryKey val id: String,
    val challengeId: String?,
    val title: String,
    val category: String,
    val scoreValue: Double,
    val unitLabel: String,
    val occurredAtUtc: Long,
    val zoneId: String,
    val conditionNote: String?
)
