package com.futureme.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import com.futureme.app.ui.CharacterArtworkMapper
import com.futureme.app.ui.TodayOverviewScreen
import com.futureme.core.model.CharacterEvolutionStage
import com.futureme.core.model.CharacterMilestoneStatus
import com.futureme.core.model.CharacterProfileState
import com.futureme.core.model.CharacterSceneContext
import com.futureme.core.model.PersonaMode
import com.futureme.core.model.PersonaVisualStyle
import com.futureme.core.ui.components.PersonaContextBanner
import com.futureme.core.ui.theme.FutureMeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class Phase7UiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `persona scene banner exposes evolution stage, artwork, and talkback semantics in light theme and 1_5x scale`() {
        val profile = CharacterProfileState(
            activeStage = CharacterEvolutionStage.STAGE_2_MOMENTUM,
            activePersona = PersonaMode.DARK_ALTER_EGO,
            visualStyle = PersonaVisualStyle.ANIME,
            sceneContext = CharacterSceneContext.STUDY_DEEP_WORK,
            sceneAssetKey = "anime_dark_study",
            milestones = listOf(
                CharacterMilestoneStatus(CharacterEvolutionStage.STAGE_1_INITIATE, "Baseline Foundation", "Start", true),
                CharacterMilestoneStatus(CharacterEvolutionStage.STAGE_2_MOMENTUM, "14-Day Rhythm", "14 days", true)
            )
        )
        val drawableRes = CharacterArtworkMapper.resolve(profile)
        assertEquals(R.drawable.aot_bg_sortie_titan, drawableRes)

        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1.0f, fontScale = 1.5f)) {
                FutureMeTheme(darkTheme = false, reducedMotionOverride = true) {
                    PersonaContextBanner(
                        personaMode = PersonaMode.DARK_ALTER_EGO,
                        subtitle = "Focused DSA execution",
                        characterProfile = profile,
                        artworkResId = drawableRes
                    )
                }
            }
        }

        composeRule.onNodeWithText("Lv 2 · 14-Day Rhythm · Deep Work").assertIsDisplayed()
        composeRule.onNodeWithText("Path to 2028").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Stage 2: 14-Day Rhythm", substring = true).assertExists()
    }

    @Test
    fun `today overview keeps quick actions accessible alongside shadow warrior hero`() {
        val profile = CharacterProfileState(
            activeStage = CharacterEvolutionStage.STAGE_3_FINISHER,
            activePersona = PersonaMode.IDEAL_FUTURE_SELF,
            visualStyle = PersonaVisualStyle.PHOTOREALISTIC,
            sceneContext = CharacterSceneContext.COMEBACK_SUNRISE,
            sceneAssetKey = "photo_ideal_comeback",
            milestones = emptyList()
        )

        composeRule.setContent {
            FutureMeTheme(darkTheme = true, reducedMotionOverride = true) {
                TodayOverviewScreen(
                    modifier = Modifier,
                    state = FutureMeUiModel(
                        activePersona = PersonaMode.IDEAL_FUTURE_SELF,
                        characterProfile = profile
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

        composeRule.onNodeWithText("TODAY'S FOCUS").assertIsDisplayed()
        composeRule.onNodeWithText("1,000 Push-Ups").assertIsDisplayed()
    }
}
