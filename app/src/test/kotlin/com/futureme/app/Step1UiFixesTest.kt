package com.futureme.app

import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import com.futureme.app.ui.TodayOverviewScreen
import com.futureme.core.data.prefs.UserPreferences
import com.futureme.core.model.DisciplineProgressSummary
import com.futureme.core.model.FutureSelfWarning
import com.futureme.core.model.PillarBalanceMetrics
import com.futureme.core.model.WarningTone
import com.futureme.core.model.WarriorHudSummary
import com.futureme.core.ui.theme.FutureMeTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class Step1UiFixesTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `today screen formats singular 1 active day and honors custom step goal`() {
        val hud = WarriorHudSummary(
            disciplineSummary = DisciplineProgressSummary(
                distinctActiveDays = 1,
                completedMissions = 0,
                activeMissions = 0,
                totalRecords = 1,
                tierTitle = "Initiate",
                progressToNextMilestone = 0.08f
            ),
            pillars = PillarBalanceMetrics(0f, 0f, 0f, 0f),
            warning = FutureSelfWarning(
                headline = "TODAY'S FOCUS BRIEF",
                quote = "One step logged.",
                attribution = "2028ISMINE",
                tone = WarningTone.CHALLENGE
            ),
            activeMissionCards = emptyList(),
            overallConsistencyPercent14 = 7,
            activityDensityMatrix28 = List(28) { 0 },
            todayStepsTotal = 4200L
        )

        composeRule.setContent {
            FutureMeTheme(darkTheme = true, reducedMotionOverride = true) {
                TodayOverviewScreen(
                    modifier = Modifier,
                    state = FutureMeUiModel(
                        hudSummary = hud,
                        preferences = UserPreferences(dailyStepGoal = 8_000L, forecastMinDays = 7)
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

        composeRule.onNodeWithText("1 active day").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Goal 8k"))
        composeRule.onNodeWithText("Goal 8k").assertIsDisplayed()
    }
}
