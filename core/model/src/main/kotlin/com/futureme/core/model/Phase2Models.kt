package com.futureme.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class TimerState {
    IDLE,
    RUNNING,
    PAUSED
}

@Serializable
data class TimerSession(
    val id: String,
    val challengeId: String? = null,
    val title: String,
    val category: ActivityCategory,
    val measurementType: MeasurementType,
    val unitLabel: String,
    val startedAtUtc: Long,
    val accumulatedPausedMs: Long = 0L,
    val lastPausedAtUtc: Long? = null,
    val state: TimerState,
    val targetDurationSeconds: Long? = null,
    val isIntenseSession: Boolean = false
)

data class ReconciledTimerState(
    val session: TimerSession,
    val elapsedSeconds: Long,
    val requiresAnomalyConfirmation: Boolean,
    val anomalyReason: String? = null
)

data class PersonalRecord(
    val exerciseTitle: String,
    val category: ActivityCategory,
    val maxSingleQuantity: Double,
    val unitLabel: String,
    val maxWeightKg: Double? = null,
    val maxDurationSeconds: Long? = null,
    val achievedAtUtc: Long,
    val zoneId: String
)

data class MuscleExposure(
    val muscleGroup: MuscleGroup,
    val weightedSets: Double
)

data class MuscleBalanceSummary(
    val windowDays: Int,
    val exposures: List<MuscleExposure>,
    val pushScore: Double,
    val pullScore: Double,
    val lowerBodyScore: Double,
    val imbalanceNotice: String?
)

data class NextActionRecommendation(
    val challengeId: String?,
    val title: String,
    val suggestedQuantity: Double,
    val unitLabel: String,
    val rationale: String,
    val personaMode: PersonaMode
)
