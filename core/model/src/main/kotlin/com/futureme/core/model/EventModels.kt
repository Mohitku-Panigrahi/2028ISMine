package com.futureme.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class EventSource {
    MANUAL,
    BACKFILL,
    TIMER,
    HEALTH_CONNECT,
    SYSTEM
}

@Serializable
enum class EventType {
    CHALLENGE_CREATED,
    CHALLENGE_UPDATED,
    CHALLENGE_STATUS_CHANGED,
    ACTIVITY_LOGGED,
    ACTIVITY_CORRECTED,
    RECOVERY_CHECKIN_LOGGED,
    CHARACTER_UNLOCKED,
    DAILY_TARGET_LOCKED,
    REST_DAY_MARKED,
    MUSCLE_SORENESS_LOGGED,
    BOOK_REFLECTION_SAVED,
    BODY_MEASUREMENT_LOGGED,
    COMPARABLE_BENCHMARK_LOGGED
}

@Serializable
sealed interface EventPayload {
    @Serializable
    @SerialName("challenge_created")
    data class ChallengeCreated(
        val challengeId: String,
        val title: String,
        val description: String,
        val category: ActivityCategory,
        val measurementType: MeasurementType,
        val unitLabel: String,
        val targetQuantity: Double,
        val startDateIso: String,
        val deadlineDateIso: String,
        val difficulty: ChallengeDifficulty,
        val maxSafeDailyCap: Double? = null,
        val minimumViableQuantity: Double? = null,
        val questClassification: QuestClassification = QuestClassification.MAIN_QUEST,
        val startingTarget: Double? = null,
        val legendTarget: Double? = null,
        val legendLabel: String? = null,
        val countTodayEnabled: Boolean = false
    ) : EventPayload

    @Serializable
    @SerialName("challenge_updated")
    data class ChallengeUpdated(
        val challengeId: String,
        val title: String? = null,
        val description: String? = null,
        val targetQuantity: Double? = null,
        val deadlineDateIso: String? = null,
        val maxSafeDailyCap: Double? = null,
        val minimumViableQuantity: Double? = null,
        val questClassification: QuestClassification? = null,
        val startingTarget: Double? = null,
        val legendTarget: Double? = null,
        val legendLabel: String? = null,
        val countTodayEnabled: Boolean? = null
    ) : EventPayload

    @Serializable
    @SerialName("challenge_status_changed")
    data class ChallengeStatusChanged(
        val challengeId: String,
        val newStatus: ChallengeStatus
    ) : EventPayload

    @Serializable
    @SerialName("activity_logged")
    data class ActivityLogged(
        val activityId: String,
        val challengeId: String? = null,
        val title: String,
        val category: ActivityCategory,
        val measurementType: MeasurementType,
        val quantity: Double,
        val unitLabel: String,
        val durationSeconds: Long? = null,
        val sets: Int? = null,
        val reps: Int? = null,
        val weightKg: Double? = null,
        val distanceMeters: Double? = null,
        val primaryMuscle: MuscleGroup = MuscleGroup.NONE,
        val secondaryMuscles: List<MuscleGroup> = emptyList(),
        val movementPattern: MovementPattern = MovementPattern.NONE,
        val rpe: Int? = null,
        val externalRecordId: String? = null,
        val externalSourcePackage: String? = null
    ) : EventPayload

    @Serializable
    @SerialName("activity_corrected")
    data class ActivityCorrected(
        val activityId: String,
        val correctedQuantity: Double,
        val correctedDurationSeconds: Long? = null,
        val reason: String? = null
    ) : EventPayload

    @Serializable
    @SerialName("recovery_checkin_logged")
    data class RecoveryCheckInLogged(
        val dateIso: String,
        val soreness: Int,
        val fatigue: Int,
        val energy: Int,
        val sleepHours: Double? = null
    ) : EventPayload

    @Serializable
    @SerialName("character_unlocked")
    data class CharacterUnlocked(
        val persona: PersonaMode,
        val tier: Int,
        val reasonMilestone: String
    ) : EventPayload

    @Serializable
    @SerialName("daily_target_locked")
    data class DailyTargetLocked(
        val dateIso: String,
        val challengeId: String,
        val rivalTarget: Double,
        val settingsVersion: Int = 1
    ) : EventPayload

    @Serializable
    @SerialName("rest_day_marked")
    data class RestDayMarked(
        val dateIso: String,
        val challengeId: String? = null,
        val reason: RestReason = RestReason.PLANNED_REST
    ) : EventPayload

    @Serializable
    @SerialName("muscle_soreness_logged")
    data class MuscleSorenessLogged(
        val dateIso: String,
        val zoneScores: Map<BodyZone, Int>,
        val hasSharpOrJointPain: Boolean = false,
        val hasSwelling: Boolean = false,
        val hasDarkUrine: Boolean = false
    ) : EventPayload

    @Serializable
    @SerialName("book_reflection_saved")
    data class BookReflectionSaved(
        val dateIso: String,
        val reflectionText: String
    ) : EventPayload

    @Serializable
    @SerialName("body_measurement_logged")
    data class BodyMeasurementLogged(
        val measurementId: String,
        val dateIso: String,
        val weightKg: Double? = null,
        val heightCm: Double? = null
    ) : EventPayload

    @Serializable
    @SerialName("comparable_benchmark_logged")
    data class ComparableBenchmarkLogged(
        val benchmarkId: String,
        val challengeId: String? = null,
        val title: String,
        val category: ActivityCategory,
        val scoreValue: Double,
        val unitLabel: String,
        val conditionNote: String? = null
    ) : EventPayload
}

@Serializable
data class EventEnvelope(
    val id: String,
    val sequenceOrder: Long = 0L,
    val eventType: EventType,
    val occurredAtUtc: Long,
    val recordedAtUtc: Long,
    val zoneId: String,
    val source: EventSource,
    val supersedesEventId: String? = null,
    val payloadVersion: Int = 1,
    val payload: EventPayload,
    val note: String? = null
)
