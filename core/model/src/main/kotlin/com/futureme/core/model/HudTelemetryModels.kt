package com.futureme.core.model

enum class MissionRank(val label: String) {
    INITIATE("Initiate"),
    VANGUARD("Vanguard"),
    SPARTAN("Spartan"),
    SOVEREIGN("Sovereign"),
    TITAN("Titan")
}

enum class DayConsistencyState {
    CONQUERED,
    PARTIAL,
    UNLOGGED
}

enum class WarningTone {
    CHALLENGE,
    SURGE,
    COMEBACK,
    RECOVERY
}

data class MissionHudCardState(
    val challenge: Challenge,
    val analysis: ReverseTargetAnalysis,
    val rank: MissionRank,
    val completionPercent: Int,
    val todayLogged: Double,
    val dailyQuota: Double,
    val todayConquered: Boolean,
    val consistencyDays14: Int,
    val consistencyPercent14: Int,
    val last14DaysGrid: List<DayConsistencyState>,
    val last7DaysSeries: List<Double>,
    val quickStepOptions: List<Double>
)

/**
 * Transparent progression summary derived strictly from real active days & completed missions
 * (zero arbitrary cross-category XP multipliers).
 */
data class DisciplineProgressSummary(
    val distinctActiveDays: Int,
    val completedMissions: Int,
    val activeMissions: Int,
    val totalRecords: Int,
    val tierTitle: String,
    val progressToNextMilestone: Float
)

/**
 * Category-independent 14-day engagement ratios (distinct active days out of 14 per pillar),
 * ensuring fair comparison across strength, focus, endurance, and consistency.
 */
data class PillarBalanceMetrics(
    val strengthDaysRatio: Float,
    val focusDaysRatio: Float,
    val movementDaysRatio: Float,
    val overallConsistencyRatio: Float
)

data class FutureSelfWarning(
    val headline: String,
    val quote: String,
    val attribution: String,
    val tone: WarningTone
)

data class WarriorHudSummary(
    val disciplineSummary: DisciplineProgressSummary,
    val pillars: PillarBalanceMetrics,
    val warning: FutureSelfWarning,
    val activeMissionCards: List<MissionHudCardState>,
    val overallConsistencyPercent14: Int,
    val activityDensityMatrix28: List<Int>,
    val todayStepsTotal: Long
)
