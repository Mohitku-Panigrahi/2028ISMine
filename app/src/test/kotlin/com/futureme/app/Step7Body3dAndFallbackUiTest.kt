package com.futureme.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import com.futureme.app.ui.BodyForgeScreen
import com.futureme.core.data.repository.CuratedTechniqueRepository
import com.futureme.core.domain.BodyAnatomyAnalyzer
import com.futureme.core.ui.theme.FutureMeTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h915dp")
class Step7Body3dAndFallbackUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `body screen renders pure-compose 2d map cleanly at large font scale and shows apache-2-0 license`() {
        val today = LocalDate.now()
        val techniques = runBlocking { CuratedTechniqueRepository().observeTechniques().first() }
        val summaries = BodyAnatomyAnalyzer().analyzeAllZones(
            activities = emptyList(),
            latestCheckIn = null,
            techniques = techniques,
            asOfDate = today,
            nowUtc = System.currentTimeMillis()
        )

        composeRule.setContent {
            val baseDensity = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density = baseDensity, fontScale = 1.5f)) {
                FutureMeTheme(darkTheme = true, reducedMotionOverride = false) {
                    BodyForgeScreen(
                        modifier = Modifier,
                        state = FutureMeUiModel(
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
        }

        composeRule.onNodeWithText("2D Interactive Muscle Map").assertIsDisplayed()
        composeRule.onNodeWithText("2D Body Map · Front · 1.0x").assertIsDisplayed()

        composeRule.onNodeWithTag("anatomy_attribution_button").performClick()
        composeRule.onNodeWithText("Anatomy Assets & Licensing").assertIsDisplayed()
        composeRule.onNodeWithText("vulovix/body-muscles", substring = true).assertIsDisplayed()
    }
}
