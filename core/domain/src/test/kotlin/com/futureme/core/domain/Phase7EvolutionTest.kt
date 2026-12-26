package com.futureme.core.domain

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeDifficulty
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.CharacterEvolutionStage
import com.futureme.core.model.CharacterSceneContext
import com.futureme.core.model.EventSource
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.PersonaMode
import com.futureme.core.model.PersonaPreference
import com.futureme.core.model.PersonaVisualStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class Phase7EvolutionTest {

    private val engine = CharacterEvolutionEngine()

    private fun logOn(id: String, date: LocalDate, category: ActivityCategory = ActivityCategory.DSA_CODING): ActivityRecord {
        val instant = date.atTime(20, 0).atZone(ZoneId.of("Asia/Kolkata")).toInstant().toEpochMilli()
        return ActivityRecord(
            id = id,
            sourceEventId = "ev-$id",
            title = "Practice",
            category = category,
            measurementType = MeasurementType.REPETITIONS,
            quantity = 3.0,
            unitLabel = "problems",
            occurredAtUtc = instant,
            zoneId = "Asia/Kolkata",
            source = EventSource.MANUAL
        )
    }

    private fun completedChallenge(today: LocalDate): Challenge = Challenge(
        id = "c-done",
        title = "30-Day Squat",
        description = "",
        category = ActivityCategory.STRENGTH,
        measurementType = MeasurementType.REPETITIONS,
        unitLabel = "reps",
        targetQuantity = 300.0,
        completedQuantity = 300.0,
        startDateIso = today.minusDays(29).toString(),
        deadlineDateIso = today.toString(),
        status = ChallengeStatus.COMPLETED,
        difficulty = ChallengeDifficulty.MODERATE,
        createdAtUtc = 0L
    )

    @Test
    fun `milestones unlock strictly from real progress and intense DSA maps to Dark Alter Ego`() {
        val today = LocalDate.of(2026, 7, 1)
        val logs15 = (0..14).map { offset -> logOn("l-$offset", today.minusDays(offset.toLong())) }

        val state = engine.evaluate(
            challenges = emptyList(),
            activities = logs15,
            usableHistoryDays = 15,
            activeCategory = ActivityCategory.DSA_CODING,
            isIntenseSession = true,
            isRestModeToday = false,
            personaPreference = PersonaPreference.AUTO,
            visualStyle = PersonaVisualStyle.ANIME,
            asOfDate = today
        )

        assertEquals(CharacterEvolutionStage.STAGE_2_MOMENTUM, state.activeStage)
        assertEquals(PersonaMode.DARK_ALTER_EGO, state.activePersona)
        assertEquals(CharacterSceneContext.STUDY_DEEP_WORK, state.sceneContext)
        assertEquals("anime_dark_study", state.sceneAssetKey)
        assertTrue(state.milestones[1].unlocked)
        assertFalse(state.milestones[2].unlocked)
    }

    @Test
    fun `comeback after 4 day gap selects supportive Ideal Future Self sunrise scene`() {
        val today = LocalDate.of(2026, 7, 1)
        val staleLog = logOn("stale", today.minusDays(5))

        val state = engine.evaluate(
            challenges = listOf(completedChallenge(today)),
            activities = listOf(staleLog),
            usableHistoryDays = 30,
            activeCategory = ActivityCategory.STRENGTH,
            isIntenseSession = true,
            isRestModeToday = false,
            personaPreference = PersonaPreference.AUTO,
            visualStyle = PersonaVisualStyle.PHOTOREALISTIC,
            asOfDate = today
        )

        assertEquals(CharacterEvolutionStage.STAGE_3_FINISHER, state.activeStage)
        assertEquals(PersonaMode.IDEAL_FUTURE_SELF, state.activePersona)
        assertEquals(CharacterSceneContext.COMEBACK_SUNRISE, state.sceneContext)
        assertEquals("photo_ideal_comeback", state.sceneAssetKey)
    }

    @Test
    fun `rest mode overrides intense workout with Ideal Future Self recovery scene`() {
        val today = LocalDate.of(2026, 7, 1)
        val todayLogs = (0..49).map { i -> logOn("d-$i", today.minusDays((i % 31).toLong())) }

        val state = engine.evaluate(
            challenges = listOf(completedChallenge(today)),
            activities = todayLogs,
            usableHistoryDays = 31,
            activeCategory = ActivityCategory.STRENGTH,
            isIntenseSession = true,
            isRestModeToday = true,
            personaPreference = PersonaPreference.AUTO,
            visualStyle = PersonaVisualStyle.ANIME,
            asOfDate = today
        )

        assertEquals(CharacterEvolutionStage.STAGE_4_ARCHITECT, state.activeStage)
        assertEquals(PersonaMode.IDEAL_FUTURE_SELF, state.activePersona)
        assertEquals(CharacterSceneContext.RECOVERY_REST, state.sceneContext)
        assertEquals("anime_ideal_recovery", state.sceneAssetKey)
    }
}
