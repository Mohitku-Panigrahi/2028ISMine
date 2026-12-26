package com.futureme.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class ReadinessLevel {
    READY_NORMAL,
    LIGHTER_SESSION,
    INSUFFICIENT_RECOVERY,
    REST_AND_REASSESS
}

@Serializable
data class RecoveryCheckIn(
    val dateIso: String,
    val soreness: Int,
    val fatigue: Int,
    val energy: Int,
    val sleepHours: Double? = null,
    val recordedAtUtc: Long
)

data class ReadinessAssessment(
    val level: ReadinessLevel,
    val headline: String,
    val guidance: String,
    val confidenceLabel: String,
    val signalsUsed: List<String>,
    val missingSignals: List<String>,
    val disclaimer: String
)

@Serializable
enum class PersonaMode {
    IDEAL_FUTURE_SELF,
    DARK_ALTER_EGO
}

@Serializable
enum class PersonaVisualStyle {
    ANIME,
    PHOTOREALISTIC
}

@Serializable
enum class PersonaPreference {
    AUTO,
    ALWAYS_IDEAL,
    ALWAYS_DARK
}

@Serializable
enum class EvidenceTier {
    STRONG_EVIDENCE,
    MODERATE_EVIDENCE,
    PROMISING_LIMITED,
    EXPERIMENTAL_PERSONAL
}

@Serializable
enum class TechniqueCategory(val label: String) {
    STRENGTH("Strength"),
    MOBILITY("Mobility"),
    ENDURANCE("Endurance"),
    BEGINNER("Beginner"),
    COGNITIVE_COORDINATION("Mind & Skill")
}

@Serializable
data class EvidenceReference(
    val paperTitle: String,
    val authors: String,
    val publicationDate: String,
    val doiOrPmid: String,
    val sourceUrl: String,
    val evidenceType: String,
    val claimSupported: String,
    val limitations: String
)

@Serializable
data class ProtocolExercise(
    val name: String,
    val startReps: Int,
    val endReps: Int,
    val unitLabel: String = "reps"
)

@Serializable
data class TrainingProtocolSpec(
    val id: String,
    val rounds: Int,
    val isLadder: Boolean,
    val exercises: List<ProtocolExercise>,
    val restSecondsBetweenRounds: Int,
    val restGuidance: String,
    val safetyNote: String = "Scale repetitions and rest periods to your ability. Stop if you experience pain or technique deteriorates."
)

@Serializable
enum class ExperienceLevel {
    BEGINNER,
    INTERMEDIATE,
    ALL_LEVELS
}

@Serializable
data class TechniqueItem(
    val id: String,
    val title: String,
    val category: ActivityCategory,
    val evidenceTier: EvidenceTier,
    val experienceLevel: ExperienceLevel,
    val summary: String,
    val expectedBenefit: String,
    val safeInstructions: String,
    val suggestedFrequency: String,
    val limitations: String,
    val citation: String,
    val publicationYear: Int? = null,
    val defaultTargetQuantity: Double,
    val defaultDurationDays: Long,
    val defaultUnitLabel: String,
    val defaultMeasurementType: MeasurementType,
    val techniqueCategory: TechniqueCategory = TechniqueCategory.STRENGTH,
    val targetBodyZones: List<BodyZone> = emptyList(),
    val evidenceReferences: List<EvidenceReference> = emptyList(),
    val protocolSpec: TrainingProtocolSpec? = null
)

enum class CharacterEvolutionStage(val levelNumber: Int, val label: String) {
    STAGE_1_INITIATE(1, "Initiate"),
    STAGE_2_MOMENTUM(2, "14-Day Rhythm"),
    STAGE_3_FINISHER(3, "Challenge Finisher"),
    STAGE_4_ARCHITECT(4, "30-Day Discipline")
}

enum class CharacterSceneContext {
    DAILY_PLANNING,
    STUDY_DEEP_WORK,
    WORKOUT_TRAINING,
    RECOVERY_REST,
    COMEBACK_SUNRISE
}

data class CharacterMilestoneStatus(
    val stage: CharacterEvolutionStage,
    val title: String,
    val requirement: String,
    val unlocked: Boolean
)

data class CharacterProfileState(
    val activeStage: CharacterEvolutionStage,
    val activePersona: PersonaMode,
    val visualStyle: PersonaVisualStyle,
    val sceneContext: CharacterSceneContext,
    val sceneAssetKey: String,
    val milestones: List<CharacterMilestoneStatus>
)
