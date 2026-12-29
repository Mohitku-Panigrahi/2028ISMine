package com.futureme.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.futureme.app.ui.AotCommandHudScreen
import com.futureme.app.ui.EditChallengeDialog
import com.futureme.app.ui.EvolutionSubTab
import com.futureme.app.ui.ProgressScreen
import com.futureme.app.ui.resolveAotWorldState
import com.futureme.core.data.prefs.UserPreferences
import com.futureme.core.domain.ReverseTargetCalculator
import com.futureme.core.domain.WarriorHudUseCase
import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeDifficulty
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.DayDuelSummary
import com.futureme.core.model.DayResult
import com.futureme.core.model.EvolutionOverview
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.MissionDayStatus
import com.futureme.core.model.MissionDuelDayState
import com.futureme.core.model.MomentumDayBadge
import com.futureme.core.model.MomentumDayBadgeStatus
import com.futureme.core.model.MomentumSummary
import com.futureme.core.model.ReconciledTimerState
import com.futureme.core.model.TimerSession
import com.futureme.core.model.TimerState
import com.futureme.core.model.WarriorHudSummary
import com.futureme.core.ui.components.AotWorldState
import com.futureme.core.ui.components.FutureMeStateScaffold
import com.futureme.core.ui.components.RitualBannerEvent
import com.futureme.core.ui.components.UiState
import com.futureme.core.ui.theme.FutureMeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h915dp")
class AotCommandHudUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleState(
        wonToday: Boolean = false,
        runningTimer: Boolean = false
    ): FutureMeUiModel {
        val today = LocalDate.now()
        val zone = ZoneId.systemDefault()
        val push = Challenge(
            id = "ch-push",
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
            createdAtUtc = 1L,
            startingTarget = 20.0
        )
        val dsa = Challenge(
            id = "ch-dsa",
            title = "DSA Problems Solved",
            description = "Coding",
            category = ActivityCategory.DSA_CODING,
            measurementType = MeasurementType.REPETITIONS,
            unitLabel = "problems",
            targetQuantity = 300.0,
            completedQuantity = 15.0,
            startDateIso = today.toString(),
            deadlineDateIso = today.plusDays(59).toString(),
            status = ChallengeStatus.ACTIVE,
            difficulty = ChallengeDifficulty.MODERATE,
            createdAtUtc = 2L,
            startingTarget = 5.0
        )
        val calc = ReverseTargetCalculator()
        val pushDuel = MissionDuelDayState(
            challenge = push,
            dateIso = today.toString(),
            savedRivalTarget = 20.0,
            actualQuantity = if (wonToday) 20.0 else 0.0,
            lastLoggedQuantity = null,
            status = if (wonToday) MissionDayStatus.WON else MissionDayStatus.OPEN,
            hasBackfilledLog = false,
            hasLateAutoSync = false
        )
        val dsaDuel = MissionDuelDayState(
            challenge = dsa,
            dateIso = today.toString(),
            savedRivalTarget = 5.0,
            actualQuantity = if (wonToday) 5.0 else 2.0,
            lastLoggedQuantity = null,
            status = if (wonToday) MissionDayStatus.WON else MissionDayStatus.OPEN,
            hasBackfilledLog = false,
            hasLateAutoSync = false
        )
        val timer = if (runningTimer) {
            ReconciledTimerState(
                session = TimerSession(
                    id = "t-1",
                    challengeId = dsa.id,
                    title = dsa.title,
                    category = ActivityCategory.DSA_CODING,
                    measurementType = MeasurementType.TIME_MINUTES,
                    unitLabel = "min",
                    startedAtUtc = 0L,
                    state = TimerState.RUNNING,
                    isIntenseSession = true
                ),
                elapsedSeconds = 125L,
                requiresAnomalyConfirmation = false
            )
        } else {
            null
        }
        return FutureMeUiModel(
            challenges = listOf(
                ChallengeWithAnalysis(push, calc.analyze(push, today)),
                ChallengeWithAnalysis(dsa, calc.analyze(dsa, today))
            ),
            activeTimer = timer,
            preferences = UserPreferences(
                aotSurveyHudEnabled = true,
                lastHealthStepsToday = 6400L
            ),
            momentumSummary = MomentumSummary(
                currentMomentumDays = 5,
                shieldsAvailable = 1,
                maxShields = 2,
                daysUntilNextShield = 2,
                recentDayBadges = (27 downTo 0).map {
                    MomentumDayBadge(
                        dateIso = today.minusDays(it.toLong()).toString(),
                        status = if (it == 0) MomentumDayBadgeStatus.OPEN else MomentumDayBadgeStatus.CONQUERED
                    )
                }
            ),
            todayDuelSummary = DayDuelSummary(
                dateIso = today.toString(),
                result = if (wonToday) DayResult.WIN else DayResult.IN_PROGRESS,
                missionStates = listOf(pushDuel, dsaDuel),
                wholeDayRest = null,
                hasAnyBackfilledEntry = false,
                hasBackdatedIllness = false
            ),
            evolutionOverview = EvolutionOverview(
                activitySummary = "3 total logs",
                consistencySummary = "2 active days in last 28d",
                activeDays28d = 2,
                wonDuels28d = 0,
                restDays28d = 0,
                improvementComparisons = emptyList(),
                hasComparableImprovementData = false,
                separationDisclaimer = "Separated metrics."
            )
        )
    }

    @Test
    fun `aot hero stage, dashboard telemetry, art-banner mission cards, and ritual trigger work smoothly`() {
        val state = sampleState()
        var loggedDelta = 0.0
        var timerStarted = false
        var integrityLogged = 0
        var lastRitual: RitualBannerEvent? = null

        composeRule.setContent {
            FutureMeTheme(darkTheme = true, reducedMotionOverride = true) {
                AotCommandHudScreen(
                    modifier = Modifier,
                    state = state,
                    worldState = resolveAotWorldState(state, isBarracksDestination = false),
                    onFlareTriggered = {},
                    onRitualTriggered = { lastRitual = it },
                    onQuickStepChallenge = { _, d -> loggedDelta = d },
                    onOpenMissionQuickLog = {},
                    onQuickCreatePresetMission = { _, _, _, _, _, _ -> },
                    onOpenCreateChallenge = {},
                    onStartTimer = { _, _, _, _ -> timerStarted = true },
                    onPauseResumeTimer = {},
                    onCompleteTimer = {},
                    onDiscardTimer = {},
                    onToggleRestMode = {},
                    onLogIntegrity = { integrityLogged = it },
                    onActivateCountToday = {},
                    onOpenBodyMap = {}
                )
            }
        }

        // Exposed Hero + Restored Dashboard Strip
        composeRule.onNodeWithText("SHINZOU WO SASAGEYO").assertIsDisplayed()
        composeRule.onNodeWithText("6400 / 10k").assertIsDisplayed()
        composeRule.onNodeWithText("Ready · Normal").assertIsDisplayed()
        composeRule.onNodeWithText("GREEN FLARE · READY FOR SORTIE").assertIsDisplayed()

        // Launch Sortie from Hero
        composeRule.onNodeWithText("Launch Sortie").assertIsDisplayed().performClick()
        assertTrue(timerStarted)

        // Integrity selector
        composeRule.onNodeWithText("2").performClick()
        assertEquals(2, integrityLogged)

        // Scroll to Art-Banner Mission Cards and trigger tactile logging
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("1,000 Push-Ups"))
        composeRule.onNodeWithText("+10").assertIsDisplayed().performClick()
        assertEquals(10.0, loggedDelta, 0.001)
        assertNotNull(lastRitual)

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("DSA Problems Solved"))
        composeRule.onNodeWithText("+1").assertIsDisplayed().performClick()
        assertEquals(1.0, loggedDelta, 0.001)
    }

    @Test
    fun `survey corps sidebar replaces bottom dock and navigates cleanly`() {
        val state = sampleState()
        var currentDest = DrawerDestination.ARENA

        composeRule.setContent {
            var dest by remember { mutableStateOf(DrawerDestination.ARENA) }
            var evoSub by remember { mutableStateOf(EvolutionSubTab.OVERVIEW) }

            FutureMeTheme(darkTheme = true, reducedMotionOverride = true) {
                FutureMeMainLayout(
                    state = state,
                    selectedDestination = dest,
                    showIdentitySettings = false,
                    evolutionSubTab = evoSub,
                    onSelectDestination = {
                        dest = it
                        currentDest = it
                    },
                    onOpenIdentitySettings = {},
                    onCloseIdentitySettings = {},
                    onSelectEvolutionSubTab = { evoSub = it },
                    identitySettingsContent = { m -> Column(modifier = m) {} }
                )
            }
        }

        // Footer dock removed
        composeRule.onNodeWithTag("dock_Today").assertDoesNotExist()
        composeRule.onNodeWithTag("dock_Missions").assertDoesNotExist()

        // Sidebar opens via top-left navigation menu trigger
        composeRule.onNodeWithContentDescription("Open navigation menu").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Missions").onFirst().assertIsDisplayed()
        composeRule.onAllNodesWithText("Chronicle").onFirst().assertIsDisplayed()
        composeRule.onAllNodesWithText("Settings").onFirst().assertIsDisplayed()

        composeRule.onNodeWithText("Missions").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        assertEquals(DrawerDestination.MISSIONS, currentDest)

        composeRule.onNodeWithContentDescription("Open navigation menu").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Chronicle").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        assertEquals(DrawerDestination.EVOLUTION, currentDest)
    }

    @Test
    fun `loading skeleton, finish sweep, and step-down controls work cleanly`() {
        val state = sampleState()
        var steppedDelta = 0.0
        var decrementedDelta = 0.0

        composeRule.setContent {
            FutureMeTheme(darkTheme = true, reducedMotionOverride = true) {
                Column {
                    Box(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                        FutureMeStateScaffold<String>(state = UiState.Loading) {}
                    }
                    AotCommandHudScreen(
                        modifier = Modifier,
                        state = state,
                        worldState = AotWorldState.COMMAND,
                        onFlareTriggered = {},
                        onQuickStepChallenge = { _, d -> steppedDelta = d },
                        onStepDownChallenge = { _, d -> decrementedDelta = d },
                        onOpenMissionQuickLog = {},
                        onQuickCreatePresetMission = { _, _, _, _, _, _ -> },
                        onOpenCreateChallenge = {},
                        onStartTimer = { _, _, _, _ -> },
                        onPauseResumeTimer = {},
                        onCompleteTimer = {},
                        onDiscardTimer = {},
                        onToggleRestMode = {},
                        onLogIntegrity = {},
                        onActivateCountToday = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("aot_loading_skeleton").assertExists()
        composeRule.onNodeWithText("5d").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("DSA Problems Solved"))
        composeRule.onNodeWithText("Finish +3").assertIsDisplayed().performClick()
        assertEquals(3.0, steppedDelta, 0.001)
        composeRule.onNodeWithText("-1").assertIsDisplayed().performClick()
        assertEquals(1.0, decrementedDelta, 0.001)
    }

    @Test
    fun `edit challenge dialog supports increasing, decreasing, and deleting mission`() {
        val state = sampleState()
        var updatedTarget: Double? = null
        var updatedDaily: Double? = null
        var deleted = false

        composeRule.setContent {
            FutureMeTheme(darkTheme = true, reducedMotionOverride = true) {
                EditChallengeDialog(
                    challenge = state.challenges.first().challenge,
                    onDismiss = {},
                    onSave = { target, _, _, daily ->
                        updatedTarget = target
                        updatedDaily = daily
                    },
                    onDelete = { deleted = true }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("+10").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithText("-5").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithText("Update").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        assertEquals(1010.0, updatedTarget ?: 0.0, 0.001)
        assertEquals(15.0, updatedDaily ?: 0.0, 0.001)

        composeRule.onNodeWithText("Delete Mission").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Confirm Delete").performSemanticsAction(SemanticsActions.OnClick)
        assertTrue(deleted)
    }

    @Test
    fun `chronicle 28-day sector tile opens day inspector and backfill trigger`() {
        val base = sampleState()
        val today = LocalDate.now()
        val hudSummary = WarriorHudUseCase().buildSummary(
            challenges = base.challenges.map { it.challenge },
            analysesById = base.challenges.associate { it.challenge.id to it.analysis },
            activities = emptyList(),
            healthStepsToday = null,
            readiness = null,
            isRestModeToday = false,
            asOfDate = today
        )
        val state = base.copy(hudSummary = hudSummary)
        var backfilledDaysAgo: Long? = null

        composeRule.setContent {
            FutureMeTheme(darkTheme = true, reducedMotionOverride = true) {
                ProgressScreen(
                    modifier = Modifier,
                    state = state,
                    selectedSubTab = EvolutionSubTab.OVERVIEW,
                    onOpenQuickLogForDaysAgo = { backfilledDaysAgo = it }
                )
            }
        }

        composeRule.onNodeWithTag("sector_tile_0").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("+ Log Today").assertIsDisplayed().performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        assertEquals(0L, backfilledDaysAgo)
    }

    @Test
    fun `aot sortie timer overlay and victory state resolve cleanly`() {
        val runningState = sampleState(runningTimer = true)
        assertEquals(AotWorldState.SORTIE, resolveAotWorldState(runningState, false))
        assertEquals(AotWorldState.VICTORY, resolveAotWorldState(sampleState(wonToday = true), false))

        var completed = false
        var ritual: RitualBannerEvent? = null
        composeRule.setContent {
            FutureMeTheme(darkTheme = true, reducedMotionOverride = true) {
                AotCommandHudScreen(
                    modifier = Modifier,
                    state = runningState,
                    worldState = AotWorldState.SORTIE,
                    onFlareTriggered = {},
                    onRitualTriggered = { ritual = it },
                    onQuickStepChallenge = { _, _ -> },
                    onOpenMissionQuickLog = {},
                    onQuickCreatePresetMission = { _, _, _, _, _, _ -> },
                    onOpenCreateChallenge = {},
                    onStartTimer = { _, _, _, _ -> },
                    onPauseResumeTimer = {},
                    onCompleteTimer = { completed = true },
                    onDiscardTimer = {},
                    onToggleRestMode = {},
                    onLogIntegrity = {},
                    onActivateCountToday = {}
                )
            }
        }

        composeRule.onNodeWithText("EXPEDITION SORTIE IN PROGRESS").assertIsDisplayed()
        composeRule.onNodeWithText("02:05").assertIsDisplayed()
        composeRule.onNodeWithText("Complete & Log").performClick()
        assertTrue(completed)
        assertEquals("SORTIE COMPLETE", ritual?.title)
    }

    @Test
    fun `evolution record benchmark button maintains readable width without vertical crushing`() {
        val state = sampleState()
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1.0f, fontScale = 1.5f)) {
                FutureMeTheme(darkTheme = true, reducedMotionOverride = true) {
                    ProgressScreen(
                        modifier = Modifier,
                        state = state,
                        selectedSubTab = EvolutionSubTab.OVERVIEW
                    )
                }
            }
        }

        val bounds = composeRule.onNodeWithText("Record Benchmark")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue("Expected single-line height <= 64dp, got ${bounds.height}", bounds.height <= 64.dp)
        assertTrue("Expected width >= 60dp, got ${bounds.width}", bounds.width >= 60.dp)
    }
}
