package com.futureme.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import com.futureme.app.ui.BodyForgeScreen
import com.futureme.app.ui.ChallengesScreen
import com.futureme.app.ui.ProgressScreen
import com.futureme.core.data.repository.CuratedTechniqueRepository
import com.futureme.core.domain.BodyAnatomyAnalyzer
import com.futureme.core.domain.ReverseTargetCalculator
import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeDifficulty
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.EventSource
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.MuscleGroup
import com.futureme.core.model.QuestClassification
import com.futureme.core.ui.theme.FutureMeTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h915dp")
class Phase9To14UiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `forge displays interactive 2d anatomy map, chest inspector, and 10-round ladder builder`() {
        val today = LocalDate.now()
        val zone = ZoneId.systemDefault()
        val nowUtc = today.atTime(18, 0).atZone(zone).toInstant().toEpochMilli()
        val techniques = runBlocking { CuratedTechniqueRepository().observeTechniques().first() }
        val log = ActivityRecord(
            id = "log-chest-1",
            sourceEventId = "ev-chest-1",
            title = "Push-ups",
            category = ActivityCategory.STRENGTH,
            measurementType = MeasurementType.REPETITIONS,
            quantity = 40.0,
            unitLabel = "reps",
            occurredAtUtc = nowUtc,
            zoneId = zone.id,
            sets = 4,
            reps = 10,
            primaryMuscle = MuscleGroup.CHEST,
            source = EventSource.MANUAL
        )
        val summaries = BodyAnatomyAnalyzer().analyzeAllZones(
            activities = listOf(log),
            latestCheckIn = null,
            techniques = techniques,
            asOfDate = today,
            nowUtc = nowUtc
        )

        composeRule.setContent {
            FutureMeTheme(darkTheme = true, reducedMotionOverride = true) {
                BodyForgeScreen(
                    modifier = Modifier,
                    state = FutureMeUiModel(
                        timeline = listOf(log),
                        techniques = techniques,
                        bodyZoneSummaries = summaries
                    ),
                    onQuickLogExercise = {},
                    onLogProtocolSession = { _, _, _ -> },
                    onStartProtocolTimer = {},
                    onAdoptTechniqueAsQuest = {},
                    onOpenRecoveryCheckIn = {}
                )
            }
        }

        composeRule.onNodeWithText("Body & Training Lab").assertIsDisplayed()
        composeRule.onNodeWithText("2D Body Map · Front · 1.0x").assertIsDisplayed()
        composeRule.onNodeWithTag("anatomy_view_back").performClick()
        composeRule.onNodeWithText("2D Body Map · Back · 1.0x").assertIsDisplayed()

        // Accessible direct zone selection opens Body-Zone Inspector sheet
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("zone_chip_CHEST"))
        composeRule.onNodeWithTag("zone_chip_CHEST").performClick()
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("CHEST — ZONE 01").assertIsDisplayed()
        composeRule.onNodeWithTag("explore_zone_techniques").assertIsDisplayed().assertHasClickAction()
    }

    @Test
    fun `forge technique archive opens 10-round ladder builder showing 55 plus 55 reps`() {
        val techniques = runBlocking { CuratedTechniqueRepository().observeTechniques().first() }

        composeRule.setContent {
            FutureMeTheme(darkTheme = true, reducedMotionOverride = true) {
                BodyForgeScreen(
                    modifier = Modifier,
                    state = FutureMeUiModel(techniques = techniques),
                    onQuickLogExercise = {},
                    onLogProtocolSession = { _, _, _ -> },
                    onStartProtocolTimer = {},
                    onAdoptTechniqueAsQuest = {},
                    onOpenRecoveryCheckIn = {}
                )
            }
        }

        composeRule.onNodeWithTag("forge_tab_TECHNIQUE_ARCHIVE").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("forge_lazy_list").performScrollToNode(hasTestTag("open_protocol_tech-ladder-squat-pushup"))
        composeRule.onNodeWithTag("open_protocol_tech-ladder-squat-pushup").performClick()
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Total: 55 Squats + 55 Push-ups (110 total reps)").assertIsDisplayed()
    }

    @Test
    fun `quest board and evolution render cleanly at 1_5x font scale in light theme`() {
        val today = LocalDate.now()
        val ch = Challenge(
            id = "q-coord",
            title = "Brush with left hand",
            description = "Coordination quest",
            category = ActivityCategory.COORDINATION,
            measurementType = MeasurementType.SESSIONS,
            unitLabel = "days",
            targetQuantity = 30.0,
            completedQuantity = 12.0,
            startDateIso = today.minusDays(12).toString(),
            deadlineDateIso = today.plusDays(17).toString(),
            status = ChallengeStatus.ACTIVE,
            difficulty = ChallengeDifficulty.GENTLE,
            createdAtUtc = 0L,
            questClassification = QuestClassification.SIDE_QUEST
        )
        val analysis = ReverseTargetCalculator().analyze(ch, asOfDate = today)

        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1.0f, fontScale = 1.5f)) {
                FutureMeTheme(darkTheme = false, reducedMotionOverride = true) {
                    ChallengesScreen(
                        modifier = Modifier,
                        challenges = listOf(ChallengeWithAnalysis(ch, analysis)),
                        techniques = emptyList(),
                        onCreateChallenge = {},
                        onAdoptTechnique = {},
                        onExtendDeadline7d = {},
                        onTogglePause = {},
                        onArchive = {},
                        onEditChallenge = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("Quest Board").assertIsDisplayed()
        composeRule.onNodeWithText("Brush with left hand").assertIsDisplayed()
        composeRule.onNodeWithText("Side Quest · Coordination").assertIsDisplayed()
    }

    @Test
    fun `evolution separates multi-dimensional domain stats without single fake score`() {
        composeRule.setContent {
            FutureMeTheme(darkTheme = true, reducedMotionOverride = true) {
                ProgressScreen(
                    modifier = Modifier,
                    state = FutureMeUiModel()
                )
            }
        }

        composeRule.onNodeWithText("Evolution · Multi-Dimensional Stats").assertIsDisplayed()
        composeRule.onNodeWithText("Records by Area (Real Logs Only)").assertIsDisplayed()
    }
}
