package com.futureme.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import com.futureme.app.ui.ProgressScreen
import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.BaselineEvaluationReport
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeDifficulty
import com.futureme.core.model.ChallengeForecastBand
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.ForecastConfidence
import com.futureme.core.model.InsightCategory
import com.futureme.core.model.InsightSeverity
import com.futureme.core.model.IntelligenceInsight
import com.futureme.core.model.IntelligenceSnapshot
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.TrendDirection
import com.futureme.core.ui.components.TwoTimelineChart
import com.futureme.core.ui.theme.FutureMeTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class Phase6UiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `two timeline chart shows forecast band when sufficient history exists`() {
        val today = LocalDate.now()
        val challenge = Challenge(
            id = "ch-1",
            title = "1000 Push-ups",
            description = "",
            category = ActivityCategory.STRENGTH,
            measurementType = MeasurementType.REPETITIONS,
            unitLabel = "reps",
            targetQuantity = 1000.0,
            completedQuantity = 400.0,
            startDateIso = today.minusDays(20).toString(),
            deadlineDateIso = today.plusDays(39).toString(),
            status = ChallengeStatus.ACTIVE,
            difficulty = ChallengeDifficulty.MODERATE,
            createdAtUtc = 0L
        )
        val band = ChallengeForecastBand(
            challengeId = "ch-1",
            challengeTitle = "1000 Push-ups",
            unitLabel = "reps",
            isSufficient = true,
            activeHistoryDays = 16,
            trailing7DayMean = 24.0,
            trailing14DayMean = 21.0,
            trailing14DayStdDev = 4.0,
            trendDirection = TrendDirection.IMPROVING,
            trendSlopePerDay = 0.6,
            optimisticDateIso = today.plusDays(24).toString(),
            likelyDateIso = today.plusDays(29).toString(),
            conservativeDateIso = today.plusDays(35).toString(),
            willMeetDeadlineLikely = true,
            confidence = ForecastConfidence.MODERATE,
            suppressionReason = null,
            provenanceSummary = "16 active days"
        )
        val analysis = com.futureme.core.domain.ReverseTargetCalculator().analyze(challenge, asOfDate = today, trailing14DayAverage = 21.0)

        composeRule.setContent {
            FutureMeTheme(darkTheme = true, reducedMotionOverride = true) {
                TwoTimelineChart(
                    challenge = challenge,
                    analysis = analysis,
                    usableHistoryDays = 16,
                    forecastBand = band
                )
            }
        }

        composeRule.onNodeWithText("Estimated range (improving · moderate)", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Not a guarantee.", substring = true).assertIsDisplayed()
    }

    @Test
    fun `progress screen renders traceable insights and forecast bands at 1_5x font scale`() {
        val today = LocalDate.now()
        val band = ChallengeForecastBand(
            challengeId = "ch-dsa",
            challengeTitle = "DSA Problems Solved",
            unitLabel = "problems",
            isSufficient = true,
            activeHistoryDays = 18,
            trailing7DayMean = 3.5,
            trailing14DayMean = 3.0,
            trailing14DayStdDev = 0.8,
            trendDirection = TrendDirection.STEADY,
            trendSlopePerDay = 0.1,
            optimisticDateIso = today.plusDays(12).toString(),
            likelyDateIso = today.plusDays(16).toString(),
            conservativeDateIso = today.plusDays(22).toString(),
            willMeetDeadlineLikely = true,
            confidence = ForecastConfidence.HIGH,
            suppressionReason = null,
            provenanceSummary = "18 active days."
        )
        val insight = IntelligenceInsight(
            id = "ins-1",
            category = InsightCategory.CONSISTENCY_PATTERN,
            severity = InsightSeverity.POSITIVE,
            title = "Sustainable rhythm (11/14 days active)",
            summary = "Recorded 11 sessions across 11 distinct days.",
            explanation = "Consistent adherence builds long-term trajectory.",
            evidenceWindow = "${today.minusDays(13)} to $today",
            traceableRecordIds = listOf("r1", "r2", "r3")
        )
        val eval = BaselineEvaluationReport(
            evaluatedSamples = 4,
            distinctHistoryDays = 18,
            statisticalMae = 1.2,
            naiveBaselineMae = 1.6,
            beatsNaiveBaseline = true,
            mlEligible = false,
            summary = "Chronological holdout (4 days): rolling-14d MAE = 1.20 vs naive MAE = 1.60."
        )
        val state = FutureMeUiModel(
            usableHistoryDays = 18,
            eventCount = 24,
            intelligenceSnapshot = IntelligenceSnapshot(
                usableHistoryDays = 18,
                isForecastUnlocked = true,
                forecastsByChallengeId = mapOf("ch-dsa" to band),
                insights = listOf(insight),
                rankedTechniques = emptyList(),
                evaluationReport = eval
            )
        )

        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1.0f, fontScale = 1.5f)) {
                FutureMeTheme(darkTheme = true, reducedMotionOverride = true) {
                    ProgressScreen(modifier = Modifier, state = state)
                }
            }
        }

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Chronological holdout (4 days)", substring = true))
        composeRule.onNodeWithText("Chronological holdout (4 days)", substring = true).assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Goal Forecast Bands"))
        composeRule.onNodeWithText("Goal Forecast Bands").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Sustainable rhythm (11/14 days active)"))
        composeRule.onNodeWithText("Sustainable rhythm (11/14 days active)").assertIsDisplayed()
        composeRule.onNodeWithText("3 records", substring = true).assertIsDisplayed()
    }
}
