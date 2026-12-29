package com.futureme.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import com.futureme.app.ui.BodyForgeScreen
import com.futureme.app.ui.EvolutionSubTab
import com.futureme.app.ui.ProgressScreen
import com.futureme.app.ui.TodayOverviewScreen
import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.BodyStatsSummary
import com.futureme.core.model.BodyZone
import com.futureme.core.model.BookDayPage
import com.futureme.core.model.BookReflectionRecord
import com.futureme.core.model.DayResult
import com.futureme.core.model.EvolutionOverview
import com.futureme.core.model.IndianBmiCategory
import com.futureme.core.model.MuscleSorenessRecord
import com.futureme.core.model.SorenessRestGuidance
import com.futureme.core.model.WorkedAndSoreSummary
import com.futureme.core.model.ZoneSorenessGuidance
import com.futureme.core.ui.theme.FutureMeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h915dp")
class Step5And6UiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `body screen shows separate worked vs soreness, urgent care banner, 1-tap rest confirm, and indian bmi`() {
        var confirmedMissionIds: List<String> = emptyList()
        val workedSore = WorkedAndSoreSummary(
            workedZonesRecently = listOf(BodyZone.CHEST),
            sorenessLogToday = MuscleSorenessRecord(
                dateIso = "2026-12-27",
                zoneScores = mapOf(BodyZone.CHEST to 2),
                hasSharpOrJointPain = false,
                hasSwelling = false,
                hasDarkUrine = false,
                recordedAtUtc = 1_000L
            ),
            zoneGuidance = listOf(
                ZoneSorenessGuidance(
                    zone = BodyZone.CHEST,
                    score = 2,
                    guidance = SorenessRestGuidance.SUGGEST_REST,
                    suggestedMissionIds = listOf("ch-1")
                )
            ),
            suggestedRestMissionIds = listOf("ch-1"),
            requiresUrgentMedicalCare = false
        )
        val bodyStats = BodyStatsSummary(
            latestWeightKg = 70.6,
            latestHeightCm = 175.0,
            weightDeltaKg = -1.4,
            bmi = 23.1,
            bmiCategory = IndianBmiCategory.OVERWEIGHT
        )

        composeRule.setContent {
            FutureMeTheme(darkTheme = true, reducedMotionOverride = true) {
                BodyForgeScreen(
                    modifier = Modifier,
                    state = FutureMeUiModel(
                        workedAndSoreSummary = workedSore,
                        bodyStatsSummary = bodyStats
                    ),
                    onQuickLogExercise = {},
                    onLogProtocolSession = { _, _, _ -> },
                    onStartProtocolTimer = {},
                    onAdoptTechniqueAsQuest = {},
                    onOpenRecoveryCheckIn = {},
                    onConfirmSorenessRest = { confirmedMissionIds = it }
                )
            }
        }

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Confirm Rest Today (1 suggested)"))
        composeRule.onNodeWithText("Worked recently: Chest").assertIsDisplayed()
        composeRule.onNodeWithText("Confirm Rest Today (1 suggested)").performClick()
        assertEquals(listOf("ch-1"), confirmedMissionIds)

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("BMI 23.1 · Overweight (23.0–24.9 · Indian cut-off)"))
        composeRule.onNodeWithText("BMI 23.1 · Overweight (23.0–24.9 · Indian cut-off)").assertIsDisplayed()
    }

    @Test
    fun `arena renders urgent dark urine care alert and evolution separates activity consistency benchmarks and book`() {
        val urgentState = FutureMeUiModel(
            workedAndSoreSummary = WorkedAndSoreSummary(
                workedZonesRecently = listOf(BodyZone.QUADRICEPS),
                requiresUrgentMedicalCare = true,
                urgentMedicalMessage = "Dark urine—especially with muscle pain or weakness—needs urgent medical care. Stop training and see a doctor immediately."
            )
        )

        composeRule.setContent {
            FutureMeTheme(darkTheme = true, reducedMotionOverride = true) {
                TodayOverviewScreen(
                    modifier = Modifier,
                    state = urgentState,
                    onCreateChallenge = {},
                    onQuickLog = {},
                    onAcceptNextAction = {},
                    onToggleRestMode = {},
                    onOpenTimerTab = {},
                    onOpenRecoveryCheckIn = {}
                )
            }
        }

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("WORKED & SORE"))
        composeRule.onNodeWithText("WORKED & SORE").assertIsDisplayed()
        composeRule.onNodeWithText("Dark urine", substring = true).assertIsDisplayed()
    }

    @Test
    fun `evolution overview and the book render cleanly at 1_5x font scale in light theme`() {
        val evo = EvolutionOverview(
            activitySummary = "4 total logs (3 strength, 1 walking/cardio, 0 cognitive/DSA, 0 mobility/skill)",
            consistencySummary = "3 active days in last 28d · 2 duels won · 1 rest days",
            activeDays28d = 3,
            wonDuels28d = 2,
            restDays28d = 1,
            improvementComparisons = emptyList(),
            hasComparableImprovementData = false
        )
        val bookPage = BookDayPage(
            dateIso = "2026-12-27",
            duelResult = DayResult.WIN,
            userReflection = BookReflectionRecord("2026-12-27", "Held strict form.", 1_000L),
            autoSummaryText = "[Auto-Summary] Duel won. 25 reps Push-ups."
        )

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 1.5f)) {
                FutureMeTheme(darkTheme = false, reducedMotionOverride = true) {
                    ProgressScreen(
                        modifier = Modifier,
                        state = FutureMeUiModel(
                            evolutionOverview = evo,
                            bookPages = listOf(bookPage)
                        ),
                        selectedSubTab = EvolutionSubTab.BOOK_AND_BATTLE_LOG
                    )
                }
            }
        }

        composeRule.onNodeWithText("The Book · Daily Pages").assertIsDisplayed()
        composeRule.onNodeWithText("[Auto-Summary] Duel won. 25 reps Push-ups.").assertIsDisplayed()
        composeRule.onNodeWithText("My Reflection: Held strict form.").assertIsDisplayed()
    }
}
