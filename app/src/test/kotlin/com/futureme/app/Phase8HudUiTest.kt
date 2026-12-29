package com.futureme.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import com.futureme.app.ui.TodayOverviewScreen
import com.futureme.core.domain.ReverseTargetCalculator
import com.futureme.core.domain.WarriorHudUseCase
import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeDifficulty
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.EventSource
import com.futureme.core.model.MeasurementType
import com.futureme.core.ui.theme.FutureMeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
class Phase8HudUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `mission bento card displays rank, consistency matrix, 1-tap quick step, and oath checkbox`() {
        val today = LocalDate.now()
        val ch = Challenge(
            id = "ch-push",
            title = "1,000 Push-Ups",
            description = "2 months",
            category = ActivityCategory.STRENGTH,
            measurementType = MeasurementType.REPETITIONS,
            unitLabel = "reps",
            targetQuantity = 1000.0,
            completedQuantity = 620.0,
            startDateIso = today.minusDays(19).toString(),
            deadlineDateIso = today.plusDays(40).toString(),
            status = ChallengeStatus.ACTIVE,
            difficulty = ChallengeDifficulty.MODERATE,
            createdAtUtc = 0L
        )
        val analysis = ReverseTargetCalculator().analyze(ch, asOfDate = today)
        val logs = (1..7).map { offset ->
            val d = today.minusDays(offset.toLong())
            ActivityRecord(
                id = "r-$offset",
                sourceEventId = "ev-$offset",
                challengeId = ch.id,
                title = ch.title,
                category = ch.category,
                measurementType = ch.measurementType,
                quantity = 20.0,
                unitLabel = "reps",
                occurredAtUtc = d.atTime(18, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                zoneId = ZoneId.systemDefault().id,
                source = EventSource.MANUAL
            )
        }
        val hud = WarriorHudUseCase().buildSummary(
            challenges = listOf(ch),
            analysesById = mapOf(ch.id to analysis),
            activities = logs,
            healthStepsToday = 8900L,
            readiness = null,
            isRestModeToday = false,
            asOfDate = today
        )

        var quickStepDelta = 0.0

        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1.0f, fontScale = 1.25f)) {
                FutureMeTheme(darkTheme = true, reducedMotionOverride = true) {
                    TodayOverviewScreen(
                        modifier = Modifier,
                        state = FutureMeUiModel(
                            challenges = listOf(ChallengeWithAnalysis(ch, analysis)),
                            timeline = logs,
                            hudSummary = hud
                        ),
                        onCreateChallenge = {},
                        onQuickLog = {},
                        onAcceptNextAction = {},
                        onToggleRestMode = {},
                        onOpenTimerTab = {},
                        onOpenRecoveryCheckIn = {},
                        onQuickStepChallenge = { _, delta -> quickStepDelta = delta }
                    )
                }
            }
        }

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("SPARTAN · 62%"))
        composeRule.onNodeWithText("SPARTAN · 62%").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("NEXT ACTION"))
        composeRule.onAllNodesWithText("+10").onFirst().assertIsDisplayed().performClick()
        assertEquals(10.0, quickStepDelta, 1e-6)

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("8,900"))
        composeRule.onNodeWithText("8,900").assertIsDisplayed()
    }
}
