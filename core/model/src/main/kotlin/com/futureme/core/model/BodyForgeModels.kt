package com.futureme.core.model

import kotlinx.serialization.Serializable

/**
 * 12 primary selectable anatomical muscle zones for The Forge (interactive 2D anatomy map).
 * Kept modular so a future 3D GLB mesh mapper can bind directly to these zone IDs.
 */
@Serializable
enum class BodyZone(val code: String, val displayName: String) {
    CHEST("ZONE 01", "Chest"),
    SHOULDERS("ZONE 02", "Shoulders"),
    BICEPS("ZONE 03", "Biceps"),
    TRICEPS("ZONE 04", "Triceps"),
    FOREARMS("ZONE 05", "Forearms"),
    ABS("ZONE 06", "Abs & Core"),
    UPPER_BACK("ZONE 07", "Upper Back"),
    LOWER_BACK("ZONE 08", "Lower Back"),
    GLUTES("ZONE 09", "Glutes"),
    QUADRICEPS("ZONE 10", "Quadriceps"),
    HAMSTRINGS("ZONE 11", "Hamstrings"),
    CALVES("ZONE 12", "Calves")
}

@Serializable
enum class AnatomyViewSide {
    FRONT,
    BACK
}

@Serializable
enum class BodyLaterality {
    LEFT,
    RIGHT,
    CENTER
}

/**
 * Independent training load dimension derived strictly from logged resistance/workout sessions.
 * Never blended with recovery status.
 */
@Serializable
enum class TrainingLoadState(val label: String) {
    NO_DATA("No recorded activity"),
    LOW("Low recent load"),
    MODERATE("Moderate recent load"),
    HIGH("Recent / high training load")
}

/**
 * Independent recovery & readiness estimate dimension.
 * Never claims direct biological tissue healing or fixed-hour recovery certainty.
 */
@Serializable
enum class MuscleReadinessState(val label: String) {
    INSUFFICIENT_DATA("Insufficient information"),
    RECOVERY_IN_PROGRESS("Recovery in progress"),
    LIGHTER_ACTIVITY_SUGGESTED("Consider lighter activity"),
    READINESS_FAVOURABLE("Estimated readiness favourable")
}

@Serializable
enum class WorkoutMetricType {
    REPS_SETS,
    TIME_SECONDS,
    DISTANCE_METERS
}

data class ExerciseDefinition(
    val id: String,
    val name: String,
    val category: ActivityCategory,
    val difficulty: ChallengeDifficulty,
    val equipment: String,
    val primaryZones: List<BodyZone>,
    val secondaryZones: List<BodyZone>,
    val supportedMetrics: List<WorkoutMetricType>,
    val cueSummary: String
)

data class BodyZoneLoadRecord(
    val activityId: String,
    val exerciseTitle: String,
    val occurredAtUtc: Long,
    val zoneId: String,
    val sets: Int?,
    val reps: Int?,
    val quantity: Double,
    val unitLabel: String,
    val contributionWeight: Double,
    val contributionRole: String
)

data class MuscleZoneRecoveryEstimate(
    val zone: BodyZone,
    val readinessState: MuscleReadinessState,
    val confidenceLabel: String,
    val reasoning: List<String>,
    val missingSignals: List<String>,
    val suggestion: String,
    val disclaimer: String = "Estimated readiness from logged training load, elapsed time, and check-ins—does not directly measure biological tissue healing."
)

data class BodyZoneSummary(
    val zone: BodyZone,
    val loadState: TrainingLoadState,
    val readinessEstimate: MuscleZoneRecoveryEstimate,
    val recentLoadScore7d: Double,
    val totalSets14d: Int,
    val totalReps14d: Double,
    val sessionCount14d: Int,
    val lastTrainedAtUtc: Long?,
    val personalRecord: PersonalRecord?,
    val contributingRecords: List<BodyZoneLoadRecord>,
    val recommendedExercises: List<ExerciseDefinition>,
    val relatedTechniques: List<TechniqueItem>,
    val estimationMethodVersion: String = BodyAnatomyConstants.HEURISTIC_VERSION
)

object BodyAnatomyConstants {
    const val HEURISTIC_VERSION = "v1-provisional-1.0x-0.5x"
    const val PRIMARY_WEIGHT = 1.0
    const val SECONDARY_WEIGHT = 0.5
}
