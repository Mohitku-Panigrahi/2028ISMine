package com.futureme.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class MeasurementType {
    REPETITIONS,
    SETS,
    SESSIONS,
    TIME_MINUTES,
    DISTANCE_METERS,
    STEPS,
    WEIGHT_KG,
    FREQUENCY,
    CUSTOM
}

@Serializable
enum class ChallengeStatus {
    ACTIVE,
    PAUSED,
    COMPLETED,
    ABANDONED,
    DELETED
}

@Serializable
enum class ChallengeDifficulty {
    GENTLE,
    MODERATE,
    CHALLENGING,
    INTENSE
}

@Serializable
enum class TargetFeasibility {
    COMPLETED,
    ON_PACE,
    STRETCHED,
    OVERLOADED,
    DEADLINE_PASSED
}

@Serializable
enum class QuestClassification(val displayLabel: String) {
    MAIN_QUEST("Main Quest"),
    SIDE_QUEST("Side Quest"),
    DAILY_MISSION("Daily Mission"),
    BOSS_CHALLENGE("Boss Challenge"),
    SECRET_QUEST("Secret Quest"),
    ENDURANCE_QUEST("Endurance Quest")
}

@Serializable
data class Challenge(
    val id: String,
    val title: String,
    val description: String,
    val category: ActivityCategory,
    val measurementType: MeasurementType,
    val unitLabel: String,
    val targetQuantity: Double,
    val completedQuantity: Double,
    val startDateIso: String,
    val deadlineDateIso: String,
    val status: ChallengeStatus,
    val difficulty: ChallengeDifficulty,
    val maxSafeDailyCap: Double? = null,
    val minimumViableQuantity: Double? = null,
    val createdAtUtc: Long,
    val questClassification: QuestClassification = QuestClassification.MAIN_QUEST,
    val startingTarget: Double? = null,
    val legendTarget: Double? = null,
    val legendLabel: String? = null,
    val countTodayEnabled: Boolean = false
)

data class ReverseTargetAnalysis(
    val challengeId: String,
    val targetQuantity: Double,
    val completedQuantity: Double,
    val remainingQuantity: Double,
    val totalDays: Long,
    val elapsedDays: Long,
    val remainingDays: Long,
    val requiredDailyAverage: Double,
    val requiredWeeklyAverage: Double,
    val expectedCompletedByNow: Double,
    val paceDelta: Double,
    val trailingDailyAverage14d: Double?,
    val projectedCompletionDateIso: String?,
    val feasibility: TargetFeasibility,
    val safetyMessage: String?
)
