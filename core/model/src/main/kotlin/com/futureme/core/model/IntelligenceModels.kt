package com.futureme.core.model

enum class ForecastConfidence {
    SUPPRESSED,
    LOW,
    MODERATE,
    HIGH
}

enum class TrendDirection {
    IMPROVING,
    STEADY,
    DECLINING,
    INSUFFICIENT_DATA
}

enum class InsightSeverity {
    POSITIVE,
    NEUTRAL,
    ATTENTION
}

enum class InsightCategory {
    MOMENTUM_SHIFT,
    CONSISTENCY_PATTERN,
    TRAINING_BALANCE,
    COMEBACK_SUPPORT,
    RECOVERY_LOAD
}

/**
 * Derived statistical forecast band (never an authoritative guarantee).
 * Always suppressed (isSufficient = false) below 14 distinct active days.
 */
data class ChallengeForecastBand(
    val challengeId: String,
    val challengeTitle: String,
    val unitLabel: String,
    val isSufficient: Boolean,
    val activeHistoryDays: Int,
    val trailing7DayMean: Double,
    val trailing14DayMean: Double,
    val trailing14DayStdDev: Double,
    val trendDirection: TrendDirection,
    val trendSlopePerDay: Double,
    val optimisticDateIso: String?,
    val likelyDateIso: String?,
    val conservativeDateIso: String?,
    val willMeetDeadlineLikely: Boolean,
    val confidence: ForecastConfidence,
    val suppressionReason: String?,
    val provenanceSummary: String,
    val disclaimer: String = "Estimated range from your logged history — not a guaranteed outcome."
)

/**
 * Explainable L2/L3 insight backed strictly by actual persisted user records.
 */
data class IntelligenceInsight(
    val id: String,
    val category: InsightCategory,
    val severity: InsightSeverity,
    val title: String,
    val summary: String,
    val explanation: String,
    val evidenceWindow: String,
    val traceableRecordIds: List<String>,
    val recommendedPersona: PersonaMode = PersonaMode.IDEAL_FUTURE_SELF
)

/**
 * Personalized L3 technique ranking result (user still chooses whether to adopt).
 */
data class RankedTechnique(
    val technique: TechniqueItem,
    val matchScore: Double,
    val matchReasons: List<String>
)

/**
 * Chronological walk-forward evaluation comparing statistical engine vs naive baseline.
 * Gates optional L4 on-device ML strictly behind >= 30 days and measurable MAE improvement.
 */
data class BaselineEvaluationReport(
    val evaluatedSamples: Int,
    val distinctHistoryDays: Int,
    val statisticalMae: Double,
    val naiveBaselineMae: Double,
    val beatsNaiveBaseline: Boolean,
    val mlEligible: Boolean,
    val summary: String
)

data class IntelligenceSnapshot(
    val usableHistoryDays: Int,
    val isForecastUnlocked: Boolean,
    val forecastsByChallengeId: Map<String, ChallengeForecastBand>,
    val insights: List<IntelligenceInsight>,
    val rankedTechniques: List<RankedTechnique>,
    val evaluationReport: BaselineEvaluationReport?
)
