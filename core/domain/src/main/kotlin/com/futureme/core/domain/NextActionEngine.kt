package com.futureme.core.domain

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.NextActionRecommendation
import com.futureme.core.model.PersonaMode
import com.futureme.core.model.PersonaPreference
import com.futureme.core.model.TargetFeasibility
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.max

/**
 * Deterministic L1 recommendation engine: selects ONE useful, explainable next action
 * from active challenges without inventing fake data or prescribing unsafe spikes.
 */
class NextActionEngine(
    private val reverseTargetCalculator: ReverseTargetCalculator = ReverseTargetCalculator(),
    private val characterPolicyEngine: CharacterPolicyEngine = CharacterPolicyEngine()
) {
    fun suggestNextAction(
        challenges: List<Challenge>,
        recentActivities: List<ActivityRecord>,
        asOfDate: LocalDate,
        isRestMode: Boolean,
        personaPreference: PersonaPreference
    ): NextActionRecommendation? {
        val active = challenges.filter { it.status == ChallengeStatus.ACTIVE }
        if (active.isEmpty()) return null

        if (isRestMode) {
            return NextActionRecommendation(
                challengeId = null,
                title = "Rest & Light Mobility",
                suggestedQuantity = 10.0,
                unitLabel = "minutes",
                rationale = "Suggested because Rest Mode is active today. Gentle movement preserves momentum without recovery debt.",
                personaMode = PersonaMode.IDEAL_FUTURE_SELF
            )
        }

        val todayLoggedChallengeIds = recentActivities
            .filter { !it.isSuperseded && TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId) == asOfDate }
            .mapNotNull { it.challengeId }
            .toSet()

        val scored = active.map { ch ->
            val analysis = reverseTargetCalculator.analyze(ch, asOfDate = asOfDate)
            val needsTodayBoost = if (ch.id !in todayLoggedChallengeIds) 2.0 else 0.5
            val urgency = 1.0 / max(1L, analysis.remainingDays).toDouble()
            val score = (urgency * 10.0) + needsTodayBoost + if (analysis.feasibility == TargetFeasibility.STRETCHED) 1.5 else 0.0
            Triple(ch, analysis, score)
        }.maxByOrNull { it.third } ?: return null

        val (challenge, analysis, _) = scored
        val rawDaily = ceil(analysis.requiredDailyAverage).coerceAtLeast(1.0)
        val safeQty = challenge.maxSafeDailyCap?.let { minOf(rawDaily, it) } ?: rawDaily
        val minQty = challenge.minimumViableQuantity ?: 1.0
        val suggested = max(minQty, safeQty)

        val persona = characterPolicyEngine.selectPersona(
            category = challenge.category,
            isIntenseSession = challenge.category == ActivityCategory.STRENGTH && suggested >= 15.0,
            preference = personaPreference
        )

        val rationale = "Suggested because \"${challenge.title}\" has ${analysis.remainingQuantity.toInt()} ${challenge.unitLabel} left across ${analysis.remainingDays} days (${String.format("%.1f", analysis.requiredDailyAverage)}/day)."

        return NextActionRecommendation(
            challengeId = challenge.id,
            title = challenge.title,
            suggestedQuantity = suggested,
            unitLabel = challenge.unitLabel,
            rationale = rationale,
            personaMode = persona
        )
    }
}
