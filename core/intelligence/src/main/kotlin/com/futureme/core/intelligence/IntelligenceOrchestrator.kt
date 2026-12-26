package com.futureme.core.intelligence

import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.IntelligenceSnapshot
import com.futureme.core.model.MuscleBalanceSummary
import com.futureme.core.model.ReadinessAssessment
import com.futureme.core.model.TechniqueItem
import java.time.LocalDate

/**
 * Pure-Kotlin coordinator combining L2 forecasts, L2/L3 insights, L3 technique ranking,
 * and chronological walk-forward baseline verification.
 */
class IntelligenceOrchestrator(
    private val goalForecastEngine: GoalForecastEngine = GoalForecastEngine(),
    private val patternInsightEngine: PatternInsightEngine = PatternInsightEngine(),
    private val techniqueRanker: PersonalizedTechniqueRanker = PersonalizedTechniqueRanker(),
    private val forecastEvaluator: ForecastEvaluator = ForecastEvaluator()
) {
    fun buildSnapshot(
        challenges: List<Challenge>,
        activities: List<ActivityRecord>,
        techniques: List<TechniqueItem>,
        muscleBalance: MuscleBalanceSummary?,
        readiness: ReadinessAssessment?,
        usableHistoryDays: Int,
        asOfDate: LocalDate,
        minHistoryDays: Int = GoalForecastEngine.MIN_USABLE_HISTORY_DAYS
    ): IntelligenceSnapshot {
        val threshold = minHistoryDays.coerceIn(7, 60)
        val forecasts = challenges
            .filter { it.status == ChallengeStatus.ACTIVE || it.status == ChallengeStatus.PAUSED }
            .associate { ch ->
                ch.id to goalForecastEngine.forecastChallenge(
                    challenge = ch,
                    activities = activities,
                    usableHistoryDays = usableHistoryDays,
                    asOfDate = asOfDate,
                    minHistoryDays = threshold
                )
            }

        val insights = patternInsightEngine.analyze(
            challenges = challenges,
            activities = activities,
            muscleBalance = muscleBalance,
            readiness = readiness,
            usableHistoryDays = usableHistoryDays,
            asOfDate = asOfDate,
            minHistoryDays = threshold
        )

        val rankedTechniques = techniqueRanker.rank(
            techniques = techniques,
            challenges = challenges,
            muscleBalance = muscleBalance,
            readiness = readiness
        )

        val evaluation = forecastEvaluator.evaluate(activities, minHistoryDays = threshold)

        return IntelligenceSnapshot(
            usableHistoryDays = usableHistoryDays,
            isForecastUnlocked = usableHistoryDays >= threshold,
            forecastsByChallengeId = forecasts,
            insights = insights,
            rankedTechniques = rankedTechniques,
            evaluationReport = evaluation
        )
    }
}
