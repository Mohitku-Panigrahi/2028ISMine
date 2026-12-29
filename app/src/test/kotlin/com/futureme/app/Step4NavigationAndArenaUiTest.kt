package com.futureme.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Density
import com.futureme.app.ui.EvolutionSubTab
import com.futureme.core.domain.ReverseTargetCalculator
import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeDifficulty
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.DayDuelSummary
import com.futureme.core.model.DayResult
import com.futureme.core.model.EventSource
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.MissionDayStatus
import com.futureme.core.model.MissionDuelDayState
import com.futureme.core.ui.theme.FutureMeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h915dp")
class Step4NavigationAndArenaUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleState(startsTomorrow: Boolean = false): FutureMeUiModel {
        val today = LocalDate.now()
        val zone = ZoneId.systemDefault()
        val ch = Challenge(
            id = "ch-1",
            title = "1,000 Push-Ups",
            description = "Strength",
            category = ActivityCategory.STRENGTH,
            measurementType = MeasurementType.REPETITIONS,
            unitLabel = "reps",
            targetQuantity = 1000.0,
            completedQuantity = 120.0,
            startDateIso = today.toString(),
            deadlineDateIso = today.plusDays(59).toString(),
            status = ChallengeStatus.ACTIVE,
            difficulty = ChallengeDifficulty.MODERATE,
            createdAtUtc = today.atTime(8, 0).atZone(zone).toInstant().toEpochMilli(),
            startingTarget = 22.0,
            countTodayEnabled = !startsTomorrow
        )
        val analysis = ReverseTargetCalculator().analyze(ch, asOfDate = today)
        val duelState = MissionDuelDayState(
            challenge = ch,
            dateIso = today.toString(),
            savedRivalTarget = 22.0,
            actualQuantity = 10.0,
            lastLoggedQuantity = 15.0,
            status = if (startsTomorrow) MissionDayStatus.EXCLUDED_STARTS_TOMORROW else MissionDayStatus.OPEN,
            hasBackfilledLog = false,
            hasLateAutoSync = true
        )
        val activity = ActivityRecord(
            id = "act-1",
            sourceEventId = "ev-1",
            challengeId = ch.id,
            title = "Morning Push-ups",
            category = ActivityCategory.STRENGTH,
            measurementType = MeasurementType.REPETITIONS,
            quantity = 15.0,
            unitLabel = "reps",
            occurredAtUtc = today.atTime(7, 30).atZone(zone).toInstant().toEpochMilli(),
            zoneId = zone.id,
            source = EventSource.MANUAL
        )
        return FutureMeUiModel(
            challenges = listOf(ChallengeWithAnalysis(ch, analysis)),
            timeline = listOf(activity),
            todayDuelSummary = DayDuelSummary(
                dateIso = today.toString(),
                result = if (startsTomorrow) DayResult.NO_RESULT else DayResult.IN_PROGRESS,
                missionStates = listOf(duelState),
                wholeDayRest = null,
                hasAnyBackfilledEntry = false,
                hasBackdatedIllness = false
            )
        )
    }

    @Test
    fun `modal navigation drawer shows 4 destinations, avatar opens settings, and battle log lives inside evolution`() {
        val state = sampleState(startsTomorrow = false)
        var settingsOpened = false
        var selectedDestForDebug = DrawerDestination.ARENA

        composeRule.setContent {
            var dest by remember { mutableStateOf(DrawerDestination.ARENA) }
            var showSettings by remember { mutableStateOf(false) }
            var evoSubTab by remember { mutableStateOf(EvolutionSubTab.OVERVIEW) }

            FutureMeTheme(darkTheme = true, reducedMotionOverride = true) {
                FutureMeMainLayout(
                    state = state,
                    selectedDestination = dest,
                    showIdentitySettings = showSettings,
                    evolutionSubTab = evoSubTab,
                    onSelectDestination = {
                        selectedDestForDebug = it
                        dest = it
                        showSettings = false
                    },
                    onOpenIdentitySettings = {
                        settingsOpened = true
                        showSettings = true
                    },
                    onCloseIdentitySettings = { showSettings = false },
                    onSelectEvolutionSubTab = { evoSubTab = it },
                    identitySettingsContent = { m ->
                        Column(modifier = m) {
                            Text("Identity Settings Screen")
                        }
                    }
                )
            }
        }

        // Open Material 3 ModalNavigationDrawer
        composeRule.onNodeWithContentDescription("Open navigation menu").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Missions").assertIsDisplayed()
        composeRule.onNodeWithText("Evolution").assertIsDisplayed()
        composeRule.onNodeWithText("Body & Training").assertIsDisplayed()
        composeRule.onNodeWithText("Settings").assertDoesNotExist()
        composeRule.onNodeWithText("Battle Log").assertDoesNotExist()

        // Navigate to Evolution -> switch to Battle Log inside Evolution
        composeRule.onNodeWithText("Evolution").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("The Book · Battle Log").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Morning Push-ups").performScrollTo().assertIsDisplayed()

        // Open Identity & Settings ONLY via Avatar, then go Back cleanly
        composeRule.onNodeWithContentDescription("Open Identity and Settings").performClick()
        assertEquals(true, settingsOpened)
        composeRule.onNodeWithText("Identity Settings Screen").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.onNodeWithText("Morning Push-ups").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `arena uses to-win wording, quick step +10 +25 Last Custom buttons, Count today opt-in, and 104dp scroll clearance`() {
        var lastDelta = 0.0
        var countTodayActivated = false
        val state = sampleState(startsTomorrow = true)

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 1.5f)) {
                FutureMeTheme(darkTheme = false, reducedMotionOverride = true) {
                    FutureMeMainLayout(
                        state = state,
                        selectedDestination = DrawerDestination.ARENA,
                        showIdentitySettings = false,
                        evolutionSubTab = EvolutionSubTab.OVERVIEW,
                        onSelectDestination = {},
                        onOpenIdentitySettings = {},
                        onCloseIdentitySettings = {},
                        onSelectEvolutionSubTab = {},
                        onQuickStepChallenge = { _, d -> lastDelta = d },
                        onActivateCountToday = { countTodayActivated = true },
                        identitySettingsContent = { m -> Text("Settings", modifier = m) }
                    )
                }
            }
        }

        composeRule.onNodeWithText("NEXT ACTION").assertIsDisplayed()
        composeRule.onNodeWithText("Count today (22 reps to win)").assertIsDisplayed().performClick()
        assertEquals(true, countTodayActivated)

        // Never shows "to beat" or one-tap full target shortcut
        composeRule.onNodeWithText("to beat", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Log +22 Now").assertDoesNotExist()

        composeRule.onNodeWithText("+10").assertIsDisplayed().performClick()
        assertEquals(10.0, lastDelta, 0.001)
        composeRule.onNodeWithText("+25").assertIsDisplayed().performClick()
        assertEquals(25.0, lastDelta, 0.001)
        composeRule.onNodeWithText("Last +15").assertIsDisplayed().performClick()
        assertEquals(15.0, lastDelta, 0.001)
        composeRule.onNodeWithText("Custom").assertIsDisplayed()

        // Last element remains reachable with + FAB scroll clearance
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Plan Rest Day"))
        composeRule.onNodeWithText("Plan Rest Day").assertIsDisplayed()
    }
}
