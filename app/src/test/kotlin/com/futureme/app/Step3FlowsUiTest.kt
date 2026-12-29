package com.futureme.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import com.futureme.app.ui.DailyBriefingOverlay
import com.futureme.app.ui.FirstLaunchFlowScreen
import com.futureme.app.ui.UpgradeSetupSheetScreen
import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.BriefingVariant
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeDifficulty
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.DailyBriefing
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.PersonaMode
import com.futureme.core.model.PersonaPreference
import com.futureme.core.model.ReverseTargetAnalysis
import com.futureme.core.model.TargetFeasibility
import com.futureme.core.model.TimeOfDayBucket
import com.futureme.core.ui.theme.FutureMeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class Step3FlowsUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `first launch flow renders under-2m setup, selects persona, and submits starter mission`() {
        var submittedPersona: PersonaPreference? = null
        var submittedCount = 0

        composeRule.setContent {
            FutureMeTheme(darkTheme = true, reducedMotionOverride = true) {
                FirstLaunchFlowScreen(
                    initialPersona = PersonaPreference.AUTO,
                    onCompleteFirstLaunch = { persona, drafts ->
                        submittedPersona = persona
                        submittedCount = drafts.size
                    }
                )
            }
        }

        composeRule.onNodeWithText("2028ISMINE").assertIsDisplayed()
        composeRule.onNodeWithText("Dark Alter Ego").performClick()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Enter Arena (1 mission)"))
        composeRule.onNodeWithText("Enter Arena (1 mission)").assertIsEnabled().performClick()

        assertEquals(PersonaPreference.ALWAYS_DARK, submittedPersona)
        assertEquals(1, submittedCount)
    }

    @Test
    fun `upgrade setup preserves existing mission and submits starting target without full onboarding`() {
        val challenge = Challenge(
            id = "ch-existing",
            title = "1,000 Push-Ups",
            description = "2027 Mission",
            category = ActivityCategory.STRENGTH,
            measurementType = MeasurementType.REPETITIONS,
            unitLabel = "reps",
            targetQuantity = 1000.0,
            completedQuantity = 20.0,
            startDateIso = "2026-12-26",
            deadlineDateIso = "2027-02-23",
            status = ChallengeStatus.ACTIVE,
            difficulty = ChallengeDifficulty.MODERATE,
            createdAtUtc = 1_798_239_841_160L
        )
        val analysis = ReverseTargetAnalysis(
            challengeId = "ch-existing",
            targetQuantity = 1000.0,
            completedQuantity = 20.0,
            remainingQuantity = 980.0,
            totalDays = 60L,
            elapsedDays = 1L,
            remainingDays = 59L,
            requiredDailyAverage = 17.0,
            requiredWeeklyAverage = 119.0,
            expectedCompletedByNow = 17.0,
            paceDelta = 3.0,
            trailingDailyAverage14d = null,
            projectedCompletionDateIso = null,
            feasibility = TargetFeasibility.ON_PACE,
            safetyMessage = null
        )

        var savedUpdates = 0
        composeRule.setContent {
            FutureMeTheme(darkTheme = false, reducedMotionOverride = true) {
                UpgradeSetupSheetScreen(
                    initialPersona = PersonaPreference.ALWAYS_IDEAL,
                    existingChallenges = listOf(ChallengeWithAnalysis(challenge, analysis)),
                    onCompleteUpgrade = { _, updates ->
                        savedUpdates = updates.size
                    }
                )
            }
        }

        composeRule.onNodeWithText("2028ISMINE v0.2 Setup").assertIsDisplayed()
        composeRule.onNodeWithText("1,000 Push-Ups").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Save & Enter Arena"))
        composeRule.onNodeWithText("Save & Enter Arena").performClick()

        assertEquals(1, savedUpdates)
    }

    @Test
    fun `daily briefing displays greeting, primary to-win target, and skip action at fontScale 1_5f`() {
        var skipped = false
        val briefing = DailyBriefing(
            dateIso = "2026-12-27",
            timeBucket = TimeOfDayBucket.MORNING,
            greeting = "Good morning",
            personaMode = PersonaMode.IDEAL_FUTURE_SELF,
            variant = BriefingVariant.PROGRESS_DUEL,
            headline = "Today's Primary Focus",
            challengePrompt = "Focus first on 1,000 Push-Ups: log 17 reps to win today's duel.",
            primaryMissionId = "ch-1",
            primaryMissionTitle = "1,000 Push-Ups",
            rivalTargetText = "17 reps to win today",
            factsSummary = "1 active mission"
        )

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 1.5f)) {
                FutureMeTheme(darkTheme = true, reducedMotionOverride = true) {
                    DailyBriefingOverlay(
                        briefing = briefing,
                        onContinueToArena = {},
                        onCreateMissionFromEmpty = {},
                        onSkip = { skipped = true }
                    )
                }
            }
        }

        composeRule.onNodeWithText("Good morning.").assertIsDisplayed()
        composeRule.onNodeWithText("17 reps to win today").assertIsDisplayed()
        composeRule.onNodeWithText("Skip").performClick()
        assertTrue(skipped)
    }
}
