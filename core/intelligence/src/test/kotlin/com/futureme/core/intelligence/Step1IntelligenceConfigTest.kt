package com.futureme.core.intelligence

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeDifficulty
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.MeasurementType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Step1IntelligenceConfigTest {

    @Test
    fun `configurable forecast threshold unlocks at custom day count`() {
        val today = LocalDate.of(2026, 12, 26)
        val challenge = Challenge(
            id = "ch-cfg",
            title = "Push-ups",
            description = "Test",
            category = ActivityCategory.STRENGTH,
            measurementType = MeasurementType.REPETITIONS,
            unitLabel = "reps",
            targetQuantity = 500.0,
            completedQuantity = 100.0,
            startDateIso = today.minusDays(9).toString(),
            deadlineDateIso = today.plusDays(30).toString(),
            status = ChallengeStatus.ACTIVE,
            difficulty = ChallengeDifficulty.MODERATE,
            createdAtUtc = 0L
        )

        val orchestrator = IntelligenceOrchestrator()
        val lockedAt14 = orchestrator.buildSnapshot(
            challenges = listOf(challenge),
            activities = emptyList(),
            techniques = emptyList(),
            muscleBalance = null,
            readiness = null,
            usableHistoryDays = 10,
            asOfDate = today,
            minHistoryDays = 14
        )
        assertFalse(lockedAt14.isForecastUnlocked)

        val unlockedAt7 = orchestrator.buildSnapshot(
            challenges = listOf(challenge),
            activities = emptyList(),
            techniques = emptyList(),
            muscleBalance = null,
            readiness = null,
            usableHistoryDays = 10,
            asOfDate = today,
            minHistoryDays = 7
        )
        assertTrue(unlockedAt7.isForecastUnlocked)
    }
}
