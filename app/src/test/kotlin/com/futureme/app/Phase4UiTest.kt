package com.futureme.app

import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.futureme.app.ui.ChallengesScreen
import com.futureme.core.data.repository.CuratedTechniqueRepository
import com.futureme.core.ui.theme.FutureMeTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class Phase4UiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `discover tab displays evidence tiers limitations and explicit adopt flow`() {
        val techniques = runBlocking { CuratedTechniqueRepository().observeTechniques().first() }
        var adoptedTitle: String? = null

        composeRule.setContent {
            FutureMeTheme(darkTheme = true, reducedMotionOverride = true) {
                ChallengesScreen(
                    modifier = Modifier,
                    challenges = emptyList(),
                    techniques = techniques,
                    onCreateChallenge = {},
                    onAdoptTechnique = { adoptedTitle = it.title },
                    onExtendDeadline7d = {},
                    onTogglePause = {},
                    onArchive = {},
                    onEditChallenge = {}
                )
            }
        }

        composeRule.onNodeWithText("Skill Discovery (${techniques.size})").performClick()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Double-Progression Calisthenics & Resistance"))
        composeRule.onNodeWithText("Double-Progression Calisthenics & Resistance").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Limitations:", substring = true))
        composeRule.onAllNodesWithText("Limitations:", substring = true)[0].assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Strong Evidence") and hasClickAction())
        composeRule.onNode(hasText("Strong Evidence") and hasClickAction()).performClick()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Adopt as Mission"))
        composeRule.onAllNodesWithText("Adopt as Mission")[0].assertIsDisplayed().performClick()
        assertNotNull(adoptedTitle)
    }
}
