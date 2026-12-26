package com.futureme.core.domain

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.CharacterEvolutionStage
import com.futureme.core.model.CharacterMilestoneStatus
import com.futureme.core.model.CharacterProfileState
import com.futureme.core.model.CharacterSceneContext
import com.futureme.core.model.PersonaMode
import com.futureme.core.model.PersonaPreference
import com.futureme.core.model.PersonaVisualStyle
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Evaluates character evolution milestones purely from meaningful progress
 * (active history days, completed challenges, logged activities) — never login counts.
 * Also maps activity/recovery context deterministically to character artwork slots.
 */
class CharacterEvolutionEngine(
    private val characterPolicyEngine: CharacterPolicyEngine = CharacterPolicyEngine()
) {

    fun evaluate(
        challenges: List<Challenge>,
        activities: List<ActivityRecord>,
        usableHistoryDays: Int,
        activeCategory: ActivityCategory,
        isIntenseSession: Boolean,
        isRestModeToday: Boolean,
        personaPreference: PersonaPreference,
        visualStyle: PersonaVisualStyle,
        asOfDate: LocalDate
    ): CharacterProfileState {
        val validActivities = activities.filter { !it.isSuperseded }
        val completedCount = challenges.count { it.status == ChallengeStatus.COMPLETED }

        val m1 = CharacterMilestoneStatus(
            stage = CharacterEvolutionStage.STAGE_1_INITIATE,
            title = "Baseline Foundation",
            requirement = "Start your personal operating system.",
            unlocked = true
        )
        val m2 = CharacterMilestoneStatus(
            stage = CharacterEvolutionStage.STAGE_2_MOMENTUM,
            title = "14-Day Rhythm",
            requirement = "Reach 14 distinct active days ($usableHistoryDays/14).",
            unlocked = usableHistoryDays >= 14
        )
        val m3 = CharacterMilestoneStatus(
            stage = CharacterEvolutionStage.STAGE_3_FINISHER,
            title = "Challenge Finisher",
            requirement = "Complete at least 1 personal challenge ($completedCount/1).",
            unlocked = completedCount >= 1
        )
        val m4 = CharacterMilestoneStatus(
            stage = CharacterEvolutionStage.STAGE_4_ARCHITECT,
            title = "30-Day Discipline",
            requirement = "Reach 30 distinct active days and 50 logged records ($usableHistoryDays/30 days · ${validActivities.size}/50 logs).",
            unlocked = usableHistoryDays >= 30 && validActivities.size >= 50
        )

        val milestones = listOf(m1, m2, m3, m4)
        val highestStage = milestones.lastOrNull { it.unlocked }?.stage ?: CharacterEvolutionStage.STAGE_1_INITIATE

        val latestDate = validActivities.maxByOrNull { it.occurredAtUtc }?.let {
            TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId)
        }
        val isComeback = latestDate != null && ChronoUnit.DAYS.between(latestDate, asOfDate) >= 4L && !isRestModeToday

        val sceneContext = when {
            isRestModeToday -> CharacterSceneContext.RECOVERY_REST
            isComeback -> CharacterSceneContext.COMEBACK_SUNRISE
            activeCategory == ActivityCategory.STRENGTH -> CharacterSceneContext.WORKOUT_TRAINING
            activeCategory == ActivityCategory.DSA_CODING ||
                activeCategory == ActivityCategory.COGNITIVE_CHESS -> CharacterSceneContext.STUDY_DEEP_WORK
            activeCategory == ActivityCategory.MOBILITY_FLEXIBILITY -> CharacterSceneContext.RECOVERY_REST
            else -> CharacterSceneContext.DAILY_PLANNING
        }

        val effectiveCategory = if (isRestModeToday) ActivityCategory.MOBILITY_FLEXIBILITY else activeCategory
        val personaMode = if (isComeback && personaPreference == PersonaPreference.AUTO) {
            PersonaMode.IDEAL_FUTURE_SELF
        } else {
            characterPolicyEngine.selectPersona(
                category = effectiveCategory,
                isIntenseSession = isIntenseSession && !isRestModeToday,
                preference = personaPreference
            )
        }

        val assetKey = resolveSceneAssetKey(visualStyle, personaMode, sceneContext)

        return CharacterProfileState(
            activeStage = highestStage,
            activePersona = personaMode,
            visualStyle = visualStyle,
            sceneContext = sceneContext,
            sceneAssetKey = assetKey,
            milestones = milestones
        )
    }

    fun resolveSceneAssetKey(
        style: PersonaVisualStyle,
        persona: PersonaMode,
        context: CharacterSceneContext
    ): String {
        val stylePrefix = if (style == PersonaVisualStyle.ANIME) "anime" else "photo"
        val personaSlug = if (persona == PersonaMode.DARK_ALTER_EGO) "dark" else "ideal"
        val sceneSlug = when (context) {
            CharacterSceneContext.DAILY_PLANNING -> "planning"
            CharacterSceneContext.STUDY_DEEP_WORK -> "study"
            CharacterSceneContext.WORKOUT_TRAINING -> "workout"
            CharacterSceneContext.RECOVERY_REST -> "recovery"
            CharacterSceneContext.COMEBACK_SUNRISE -> "comeback"
        }
        return "${stylePrefix}_${personaSlug}_${sceneSlug}"
    }
}
