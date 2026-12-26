package com.futureme.core.domain

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeDifficulty
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.DayConsistencyState
import com.futureme.core.model.EventSource
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.MissionRank
import com.futureme.core.model.WarningTone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class Phase8WarriorHudTest {

    private val reverseCalc = ReverseTargetCalculator()
    private val useCase = WarriorHudUseCase()

    private fun pushChallenge(today: LocalDate, completed: Double): Challenge = Challenge(
        id = "ch-push",
        title = "1,000 Push-Ups",
        description = "2 months mission",
        category = ActivityCategory.STRENGTH,
        measurementType = MeasurementType.REPETITIONS,
        unitLabel = "reps",
        targetQuantity = 1000.0,
        completedQuantity = completed,
        startDateIso = today.minusDays(19).toString(),
        deadlineDateIso = today.plusDays(40).toString(),
        status = ChallengeStatus.ACTIVE,
        difficulty = ChallengeDifficulty.MODERATE,
        createdAtUtc = 0L
    )

    private fun logOn(id: String, date: LocalDate, qty: Double): ActivityRecord = ActivityRecord(
        id = id,
        sourceEventId = "ev-$id",
        challengeId = "ch-push",
        title = "1,000 Push-Ups",
        category = ActivityCategory.STRENGTH,
        measurementType = MeasurementType.REPETITIONS,
        quantity = qty,
        unitLabel = "reps",
        occurredAtUtc = date.atTime(19, 0).atZone(ZoneId.of("Asia/Kolkata")).toInstant().toEpochMilli(),
        zoneId = "Asia/Kolkata",
        source = EventSource.MANUAL
    )

    @Test
    fun `mission card computes spartan rank, 14-day dot matrix, and today quota completion`() {
        val today = LocalDate.of(2026, 8, 15)
        val ch = pushChallenge(today, completed = 620.0)
        val analysis = reverseCalc.analyze(ch, asOfDate = today)

        val logs = (0..9).map { offset ->
            val qty = if (offset == 0) 20.0 else if (offset % 2 == 0) 15.0 else 5.0
            logOn("r-$offset", today.minusDays(offset.toLong()), qty)
        }

        val summary = useCase.buildSummary(
            challenges = listOf(ch),
            analysesById = mapOf(ch.id to analysis),
            activities = logs,
            healthStepsToday = 6400L,
            readiness = null,
            isRestModeToday = false,
            asOfDate = today
        )

        val card = summary.activeMissionCards.single()
        assertEquals(MissionRank.SPARTAN, card.rank)
        assertEquals(62, card.completionPercent)
        assertTrue(card.todayConquered)
        assertEquals(14, card.last14DaysGrid.size)
        assertEquals(DayConsistencyState.CONQUERED, card.last14DaysGrid.last())
        assertEquals(28, summary.activityDensityMatrix28.size)
        assertEquals(6400L, summary.todayStepsTotal)
        assertEquals(WarningTone.SURGE, summary.warning.tone)
    }

    @Test
    fun `rest mode honors recovery without guilt and fair pillar ratios stay bounded`() {
        val today = LocalDate.of(2026, 8, 15)
        val ch = pushChallenge(today, completed = 100.0)
        val analysis = reverseCalc.analyze(ch, asOfDate = today)
        val logs = listOf(logOn("r-0", today.minusDays(1), 20.0))

        val summary = useCase.buildSummary(
            challenges = listOf(ch),
            analysesById = mapOf(ch.id to analysis),
            activities = logs,
            healthStepsToday = null,
            readiness = null,
            isRestModeToday = true,
            asOfDate = today
        )

        assertEquals(WarningTone.RECOVERY, summary.warning.tone)
        assertFalse(summary.activeMissionCards.single().todayConquered)
        assertTrue(summary.pillars.strengthDaysRatio in 0f..1f)
        assertEquals("Initiate", summary.disciplineSummary.tierTitle)
    }
}
