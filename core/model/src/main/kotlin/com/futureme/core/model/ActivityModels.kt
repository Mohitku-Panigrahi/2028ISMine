package com.futureme.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class ActivityCategory {
    STRENGTH,
    WALKING_CARDIO,
    MOBILITY_FLEXIBILITY,
    FACIAL_EXERCISE,
    DSA_CODING,
    COGNITIVE_CHESS,
    COORDINATION,
    DISCIPLINE,
    HABIT,
    OTHER
}

@Serializable
enum class MuscleGroup {
    CHEST,
    BACK,
    SHOULDERS,
    ARMS,
    CORE,
    LEGS,
    FULL_BODY,
    FACIAL,
    UNCLASSIFIED,
    NONE
}

@Serializable
enum class MovementPattern {
    PUSH,
    PULL,
    SQUAT,
    HINGE,
    CARRY,
    LOCOMOTION,
    MOBILITY,
    COGNITIVE,
    NONE
}

@Serializable
data class ActivityRecord(
    val id: String,
    val sourceEventId: String,
    val challengeId: String? = null,
    val title: String,
    val category: ActivityCategory,
    val measurementType: MeasurementType,
    val quantity: Double,
    val unitLabel: String,
    val occurredAtUtc: Long,
    val zoneId: String,
    val durationSeconds: Long? = null,
    val sets: Int? = null,
    val reps: Int? = null,
    val weightKg: Double? = null,
    val distanceMeters: Double? = null,
    val primaryMuscle: MuscleGroup = MuscleGroup.NONE,
    val secondaryMuscles: List<MuscleGroup> = emptyList(),
    val movementPattern: MovementPattern = MovementPattern.NONE,
    val rpe: Int? = null,
    val source: EventSource,
    val isSuperseded: Boolean = false,
    val externalRecordId: String? = null,
    val externalSourcePackage: String? = null,
    val note: String? = null
)
