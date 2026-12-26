package com.futureme.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class RestReason {
    PLANNED_REST,
    SORENESS,
    ILLNESS
}

enum class MissionDayStatus {
    WON,
    OPEN,
    LOST,
    REST,
    EXCLUDED_STARTS_TOMORROW
}

enum class DayResult {
    WIN,
    LOSS,
    REST,
    IN_PROGRESS,
    NO_RESULT
}

data class DailyMissionTargetRecord(
    val dateIso: String,
    val challengeId: String,
    val rivalTarget: Double,
    val settingsVersion: Int,
    val lockedAtUtc: Long
)

data class MissionSettingsVersion(
    val id: String,
    val challengeId: String,
    val effectiveFromUtc: Long,
    val versionNumber: Int,
    val startingTarget: Double,
    val targetQuantity: Double,
    val deadlineDateIso: String,
    val legendTarget: Double? = null,
    val legendLabel: String? = null,
    val countTodayEnabled: Boolean = false
)

data class RestDayRecord(
    val id: String,
    val dateIso: String,
    val challengeId: String? = null,
    val reason: RestReason,
    val recordedAtUtc: Long,
    val zoneId: String,
    val isValidOnDay: Boolean,
    val isBackdatedIllness: Boolean
)

data class MuscleSorenessRecord(
    val dateIso: String,
    val zoneScores: Map<BodyZone, Int>,
    val hasSharpOrJointPain: Boolean,
    val hasSwelling: Boolean,
    val hasDarkUrine: Boolean,
    val recordedAtUtc: Long
) {
    val requiresUrgentMedicalAttention: Boolean
        get() = hasDarkUrine || hasSharpOrJointPain || hasSwelling
}

data class BookReflectionRecord(
    val dateIso: String,
    val reflectionText: String,
    val updatedAtUtc: Long
)

data class BodyMeasurementRecord(
    val id: String,
    val dateIso: String,
    val weightKg: Double?,
    val heightCm: Double?,
    val recordedAtUtc: Long
)

data class ComparableBenchmarkRecord(
    val id: String,
    val challengeId: String?,
    val title: String,
    val category: ActivityCategory,
    val scoreValue: Double,
    val unitLabel: String,
    val occurredAtUtc: Long,
    val zoneId: String,
    val conditionNote: String? = null
)

data class MissionDuelDayState(
    val challenge: Challenge,
    val dateIso: String,
    val savedRivalTarget: Double,
    val actualQuantity: Double,
    val lastLoggedQuantity: Double?,
    val status: MissionDayStatus,
    val hasBackfilledLog: Boolean,
    val hasLateAutoSync: Boolean,
    val restRecord: RestDayRecord? = null
)

data class DayDuelSummary(
    val dateIso: String,
    val result: DayResult,
    val missionStates: List<MissionDuelDayState>,
    val wholeDayRest: RestDayRecord?,
    val hasAnyBackfilledEntry: Boolean,
    val hasBackdatedIllness: Boolean
)
