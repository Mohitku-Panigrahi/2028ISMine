package com.futureme.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import com.futureme.app.ui.TodayOverviewScreen
import com.futureme.core.domain.ReverseTargetCalculator
import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeDifficulty
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.MeasurementType
import com.futureme.core.ui.theme.FutureMeTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class Phase2UiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `today screen shows calm empty state when no challenges exist`() {
        composeRule.setContent {
            FutureMeTheme(darkTheme = true, reducedMotionOverride = true) {
                TodayOverviewScreen(
                    modifier = Modifier,
                    state = FutureMeUiModel(),
                    onCreateChallenge = {},
                    onQuickLog = {},
                    onAcceptNextAction = {},
                    onToggleRestMode = {},
                    onOpenTimerTab = {},
                    onOpenRecoveryCheckIn = {}
                )
            }
        }

        composeRule.onNodeWithText("START YOUR FIRST MISSION").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Plan Rest Day"))
        composeRule.onNodeWithText("Plan Rest Day").assertIsDisplayed()
    }

    @Test
    fun `today screen renders two-timeline semantics and 1_5x font scale cleanly`() {
        val challenge = Challenge(
            id = "c1",
            title = "1000 Push-ups",
            description = "Strength",
            category = ActivityCategory.STRENGTH,
            measurementType = MeasurementType.REPETITIONS,
            unitLabel = "reps",
            targetQuantity = 1000.0,
            completedQuantity = 240.0,
            startDateIso = LocalDate.now().minusDays(20).toString(),
            deadlineDateIso = LocalDate.now().plusDays(39).toString(),
            status = ChallengeStatus.ACTIVE,
            difficulty = ChallengeDifficulty.CHALLENGING,
            createdAtUtc = 0L
        )
        val analysis = ReverseTargetCalculator().analyze(challenge, asOfDate = LocalDate.now())

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 1.5f)) {
                FutureMeTheme(darkTheme = false, reducedMotionOverride = true) {
                    TodayOverviewScreen(
                        modifier = Modifier,
                        state = FutureMeUiModel(
                            challenges = listOf(ChallengeWithAnalysis(challenge, analysis)),
                            usableHistoryDays = 3
                        ),
                        onCreateChallenge = {},
                        onQuickLog = {},
                        onAcceptNextAction = {},
                        onToggleRestMode = {},
                        onOpenTimerTab = {},
                        onOpenRecoveryCheckIn = {}
                    )
                }
            }
        }

        composeRule.onNode(hasScrollAction()).performScrollToNode(
            hasContentDescription("Two-timeline trajectory for 1000 Push-ups", substring = true)
        )
        composeRule.onNodeWithContentDescription("Two-timeline trajectory for 1000 Push-ups", substring = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText("Building your baseline (3/14 active days)", substring = true)
            .assertIsDisplayed()
    }
}
