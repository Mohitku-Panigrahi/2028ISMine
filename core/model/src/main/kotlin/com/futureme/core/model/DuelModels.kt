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

enum class TimeOfDayBucket {
    MORNING,
    AFTERNOON,
    EVENING
}

enum class BriefingVariant {
    EMPTY_NO_MISSIONS,
    REST_DAY,
    MILESTONE,
    SETBACK_RECOVERY,
    PROGRESS_DUEL
}

enum class LaunchGateState {
    READY,
    FIRST_LAUNCH,
    UPGRADE_SETUP,
    DAILY_BRIEFING
}

data class DailyBriefing(
    val dateIso: String,
    val timeBucket: TimeOfDayBucket,
    val greeting: String,
    val personaMode: PersonaMode,
    val variant: BriefingVariant,
    val headline: String,
    val challengePrompt: String,
    val primaryMissionId: String? = null,
    val primaryMissionTitle: String? = null,
    val rivalTargetText: String? = null,
    val factsSummary: String
)

enum class IndianBmiCategory(val label: String) {
    UNDERWEIGHT("Underweight (< 18.5)"),
    NORMAL("Normal (18.5–22.9)"),
    OVERWEIGHT("Overweight (23.0–24.9 · Indian cut-off)"),
    OBESE("Obese (>= 25.0 · Indian cut-off)")
}

data class BodyStatsSummary(
    val latestWeightKg: Double? = null,
    val latestHeightCm: Double? = null,
    val weightDeltaKg: Double? = null,
    val recentWeights: List<BodyMeasurementRecord> = emptyList(),
    val bmi: Double? = null,
    val bmiCategory: IndianBmiCategory? = null,
    val disclaimer: String = "BMI is a rough screening number that cannot separate muscle from fat or diagnose health conditions."
)

enum class SorenessRestGuidance(val label: String) {
    TRAIN_NORMAL("0 · Train normally"),
    LIGHTER_FINE("1 · Lighter activity is fine"),
    SUGGEST_REST("2–3 · Consider resting this muscle"),
    URGENT_MEDICAL_CARE("Urgent · Stop and seek medical care")
}

data class ZoneSorenessGuidance(
    val zone: BodyZone,
    val score: Int,
    val guidance: SorenessRestGuidance,
    val suggestedMissionIds: List<String> = emptyList()
)

data class WorkedAndSoreSummary(
    val workedZonesRecently: List<BodyZone> = emptyList(),
    val sorenessLogToday: MuscleSorenessRecord? = null,
    val zoneGuidance: List<ZoneSorenessGuidance> = emptyList(),
    val suggestedRestMissionIds: List<String> = emptyList(),
    val requiresUrgentMedicalCare: Boolean = false,
    val urgentMedicalMessage: String? = null
)

data class BenchmarkComparison(
    val key: String,
    val title: String,
    val category: ActivityCategory,
    val unitLabel: String,
    val baseline: ComparableBenchmarkRecord? = null,
    val latest: ComparableBenchmarkRecord,
    val absoluteDelta: Double? = null,
    val daysBetween: Long? = null,
    val legendTarget: Double? = null,
    val legendLabel: String? = null,
    val isComparable: Boolean,
    val sufficiencyNote: String
)

data class EvolutionOverview(
    val activitySummary: String,
    val consistencySummary: String,
    val activeDays28d: Int,
    val wonDuels28d: Int,
    val restDays28d: Int,
    val improvementComparisons: List<BenchmarkComparison>,
    val hasComparableImprovementData: Boolean,
    val separationDisclaimer: String = "Activity (what you did), Consistency (how often), and Improvement (comparable benchmarks) are tracked separately. No overall life score."
)

data class BookDayPage(
    val dateIso: String,
    val duelResult: DayResult? = null,
    val activities: List<ActivityRecord> = emptyList(),
    val sorenessRecord: MuscleSorenessRecord? = null,
    val userReflection: BookReflectionRecord? = null,
    val autoSummaryText: String,
    val hasBackfilledOrBackdatedNote: Boolean = false
)

enum class MomentumDayBadgeStatus {
    CONQUERED,
    REST,
    SHIELD_SAVED,
    MISSED,
    OPEN,
    NO_DATA
}

data class MomentumDayBadge(
    val dateIso: String,
    val status: MomentumDayBadgeStatus
)

data class MomentumSummary(
    val currentMomentumDays: Int = 0,
    val shieldsAvailable: Int = 0,
    val maxShields: Int = 2,
    val daysUntilNextShield: Int = 7,
    val recentDayBadges: List<MomentumDayBadge> = emptyList()
)
