package com.futureme.app

import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import com.futureme.app.ui.TodayOverviewScreen
import com.futureme.core.domain.ReverseTargetCalculator
import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeDifficulty
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.ReminderRule
import com.futureme.core.model.ReminderTargetType
import com.futureme.core.ui.theme.FutureMeTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class Phase5UiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `today screen displays direct DSA challenge progress and snoozable reminder nudge`() {
        val dsaChallenge = Challenge(
            id = "dsa-1",
            title = "DSA Problems Solved",
            description = "Direct count tracking",
            category = ActivityCategory.DSA_CODING,
            measurementType = MeasurementType.REPETITIONS,
            unitLabel = "problems",
            targetQuantity = 300.0,
            completedQuantity = 45.0,
            startDateIso = LocalDate.now().minusDays(10).toString(),
            deadlineDateIso = LocalDate.now().plusDays(49).toString(),
            status = ChallengeStatus.ACTIVE,
            difficulty = ChallengeDifficulty.CHALLENGING,
            createdAtUtc = 0L
        )
        val analysis = ReverseTargetCalculator().analyze(dsaChallenge, asOfDate = LocalDate.now())
        val nudge = ReminderRule(
            id = "rem-dsa",
            targetType = ReminderTargetType.DSA_PRACTICE,
            title = "DSA & Problem-Solving Practice",
            message = "Log solved problems directly in Future Me when you finish a session.",
            enabled = true,
            triggerHour = 20,
            triggerMinute = 0
        )

        composeRule.setContent {
            FutureMeTheme(darkTheme = true, reducedMotionOverride = true) {
                TodayOverviewScreen(
                    modifier = Modifier,
                    state = FutureMeUiModel(
                        challenges = listOf(ChallengeWithAnalysis(dsaChallenge, analysis)),
                        eligibleReminderNudge = nudge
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

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("DSA Problems Solved · Trajectory"))
        composeRule.onNodeWithText("DSA Problems Solved · Trajectory").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("DSA & Problem-Solving Practice"))
        composeRule.onNodeWithText("DSA & Problem-Solving Practice").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Snooze 24h"))
        composeRule.onNodeWithText("Snooze 24h").assertIsDisplayed()
    }
}
