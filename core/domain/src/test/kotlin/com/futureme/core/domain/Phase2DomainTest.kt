package com.futureme.core.domain

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeDifficulty
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.EventSource
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.MovementPattern
import com.futureme.core.model.MuscleGroup
import com.futureme.core.model.PersonaMode
import com.futureme.core.model.PersonaPreference
import com.futureme.core.model.TimerSession
import com.futureme.core.model.TimerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class Phase2DomainTest {

    @Test
    fun `timer reconciler derives exact 45m elapsed across process death and pause`() {
        val reconciler = TimerReconciler()
        val start = 1_700_000_000_000L
        val session = TimerSession(
            id = "t1",
            title = "Strength",
            category = ActivityCategory.STRENGTH,
            measurementType = MeasurementType.TIME_MINUTES,
            unitLabel = "min",
            startedAtUtc = start,
            state = TimerState.RUNNING
        )

        val paused = reconciler.pause(session, start + 20 * 60_000L)
        val resumed = reconciler.resume(paused, start + 25 * 60_000L)
        val reconciled = reconciler.reconcile(resumed, start + 50 * 60_000L)

        // 50m total wall-clock minus 5m pause = 45m (2700s)
        assertEquals(2700L, reconciled.elapsedSeconds)
        assertFalse(reconciled.requiresAnomalyConfirmation)
    }

    @Test
    fun `timer reconciler flags sessions exceeding 4h for user confirmation`() {
        val reconciler = TimerReconciler()
        val start = 1_700_000_000_000L
        val session = TimerSession(
            id = "t2",
            title = "Walk",
            category = ActivityCategory.WALKING_CARDIO,
            measurementType = MeasurementType.TIME_MINUTES,
            unitLabel = "min",
            startedAtUtc = start,
            state = TimerState.RUNNING
        )
        val reconciled = reconciler.reconcile(session, start + 6 * 3600_000L)
        assertTrue(reconciled.requiresAnomalyConfirmation)
        assertNotNull(reconciled.anomalyReason)
    }

    @Test
    fun `personal record calculator preserves best single record across lower logs`() {
        val calc = PersonalRecordCalculator()
        val records = listOf(
            ActivityRecord(
                id = "a1", sourceEventId = "e1", title = "Push-ups",
                category = ActivityCategory.STRENGTH, measurementType = MeasurementType.REPETITIONS,
                quantity = 42.0, unitLabel = "reps", occurredAtUtc = 1000L, zoneId = "UTC",
                source = EventSource.MANUAL
            ),
            ActivityRecord(
                id = "a2", sourceEventId = "e2", title = "Push-ups",
                category = ActivityCategory.STRENGTH, measurementType = MeasurementType.REPETITIONS,
                quantity = 15.0, unitLabel = "reps", occurredAtUtc = 2000L, zoneId = "UTC",
                source = EventSource.MANUAL
            )
        )

        val prs = calc.computeRecords(records)
        assertEquals(1, prs.size)
        assertEquals(42.0, prs.first().maxSingleQuantity, 0.001)
    }

    @Test
    fun `muscle balance analyzer detects push-heavy imbalance and stays quiet when balanced`() {
        val analyzer = MuscleBalanceAnalyzer()
        val today = LocalDate.of(2026, 12, 26)
        val nowMs = today.atTime(10, 0).toInstant(ZoneOffset.UTC).toEpochMilli()

        val pushOnly = listOf(
            ActivityRecord(
                id = "p1", sourceEventId = "e1", title = "Push-ups",
                category = ActivityCategory.STRENGTH, measurementType = MeasurementType.REPETITIONS,
                quantity = 60.0, unitLabel = "reps", occurredAtUtc = nowMs, zoneId = "UTC",
                sets = 6, primaryMuscle = MuscleGroup.CHEST,
                secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.ARMS),
                movementPattern = MovementPattern.PUSH, source = EventSource.MANUAL
            )
        )
        val imbalance = analyzer.analyze(pushOnly, asOfDate = today)
        assertNotNull(imbalance.imbalanceNotice)

        val balanced = pushOnly + ActivityRecord(
            id = "p2", sourceEventId = "e2", title = "Pull-ups",
            category = ActivityCategory.STRENGTH, measurementType = MeasurementType.REPETITIONS,
            quantity = 30.0, unitLabel = "reps", occurredAtUtc = nowMs, zoneId = "UTC",
            sets = 5, primaryMuscle = MuscleGroup.BACK,
            secondaryMuscles = listOf(MuscleGroup.ARMS),
            movementPattern = MovementPattern.PULL, source = EventSource.MANUAL
        )
        val ok = analyzer.analyze(balanced, asOfDate = today)
        assertNull(ok.imbalanceNotice)
    }

    @Test
    fun `next action engine respects rest mode without guilt`() {
        val engine = NextActionEngine()
        val challenge = Challenge(
            id = "c1", title = "1000 Push-ups", description = "",
            category = ActivityCategory.STRENGTH, measurementType = MeasurementType.REPETITIONS,
            unitLabel = "reps", targetQuantity = 1000.0, completedQuantity = 100.0,
            startDateIso = "2026-12-01", deadlineDateIso = "2027-01-30",
            status = ChallengeStatus.ACTIVE, difficulty = ChallengeDifficulty.MODERATE,
            createdAtUtc = 0L
        )

        val restRec = engine.suggestNextAction(
            challenges = listOf(challenge),
            recentActivities = emptyList(),
            asOfDate = LocalDate.of(2026, 12, 26),
            isRestMode = true,
            personaPreference = PersonaPreference.AUTO
        )
        assertNotNull(restRec)
        assertEquals(PersonaMode.IDEAL_FUTURE_SELF, restRec!!.personaMode)
        assertTrue(restRec.rationale.contains("Rest Mode"))
    }
}
