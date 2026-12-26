package com.futureme.core.intelligence

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.EvidenceTier
import com.futureme.core.model.MuscleBalanceSummary
import com.futureme.core.model.RankedTechnique
import com.futureme.core.model.ReadinessAssessment
import com.futureme.core.model.ReadinessLevel
import com.futureme.core.model.TechniqueItem

/**
 * L3 personalized recommendation ranker.
 * Ranks curated evidence-graded techniques for the user's real goals, balance, and readiness.
 * Never auto-assigns challenges; user retains full control.
 */
class PersonalizedTechniqueRanker {

    fun rank(
        techniques: List<TechniqueItem>,
        challenges: List<Challenge>,
        muscleBalance: MuscleBalanceSummary?,
        readiness: ReadinessAssessment?
    ): List<RankedTechnique> {
        val activeCategories = challenges
            .filter { it.status == ChallengeStatus.ACTIVE }
            .map { it.category }
            .toSet()

        val needsPullBalance = muscleBalance != null &&
            muscleBalance.pushScore >= 4.0 &&
            muscleBalance.pullScore < muscleBalance.pushScore * 0.5

        val lowReadiness = readiness?.level == ReadinessLevel.LIGHTER_SESSION ||
            readiness?.level == ReadinessLevel.INSUFFICIENT_RECOVERY ||
            readiness?.level == ReadinessLevel.REST_AND_REASSESS

        return techniques.map { item ->
            var score = when (item.evidenceTier) {
                EvidenceTier.STRONG_EVIDENCE -> 3.0
                EvidenceTier.MODERATE_EVIDENCE -> 2.4
                EvidenceTier.PROMISING_LIMITED -> 1.8
                EvidenceTier.EXPERIMENTAL_PERSONAL -> 0.8
            }
            val reasons = mutableListOf<String>()

            if (item.evidenceTier == EvidenceTier.STRONG_EVIDENCE) {
                reasons += "Strong peer-reviewed evidence base"
            }

            if (item.category in activeCategories) {
                score += 2.2
                reasons += "Matches your active ${labelForCategory(item.category)} challenge"
            }

            if (needsPullBalance && (item.id.contains("pull", ignoreCase = true) || item.title.contains("Pull", ignoreCase = true) || item.title.contains("Row", ignoreCase = true))) {
                score += 3.5
                reasons += "Helps balance recent push-dominant strength volume"
            }

            if (lowReadiness && item.category == ActivityCategory.MOBILITY_FLEXIBILITY) {
                score += 3.0
                reasons += "Low-strain option suited to your current recovery signal"
            } else if (lowReadiness && item.category == ActivityCategory.STRENGTH) {
                score -= 1.0
            }

            if (reasons.isEmpty()) {
                reasons += "Available optional technique matching ${item.evidenceTier.name.lowercase().replace('_', ' ')}"
            }

            RankedTechnique(
                technique = item,
                matchScore = score,
                matchReasons = reasons
            )
        }.sortedByDescending { it.matchScore }
    }

    private fun labelForCategory(category: ActivityCategory): String = when (category) {
        ActivityCategory.STRENGTH -> "Strength"
        ActivityCategory.WALKING_CARDIO -> "Walking / Cardio"
        ActivityCategory.MOBILITY_FLEXIBILITY -> "Mobility"
        ActivityCategory.FACIAL_EXERCISE -> "Facial Exercise"
        ActivityCategory.DSA_CODING -> "DSA / Coding"
        ActivityCategory.COGNITIVE_CHESS -> "Cognitive"
        ActivityCategory.COORDINATION -> "Coordination"
        ActivityCategory.DISCIPLINE -> "Discipline"
        ActivityCategory.HABIT -> "Habit"
        ActivityCategory.OTHER -> "General"
    }
}
