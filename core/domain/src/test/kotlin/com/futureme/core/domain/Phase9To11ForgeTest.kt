package com.futureme.core.domain

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.BodyAnatomyConstants
import com.futureme.core.model.BodyZone
import com.futureme.core.model.ChallengeDifficulty
import com.futureme.core.model.EventEnvelope
import com.futureme.core.model.EventPayload
import com.futureme.core.model.EventSource
import com.futureme.core.model.EventType
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.MovementPattern
import com.futureme.core.model.MuscleGroup
import com.futureme.core.model.MuscleReadinessState
import com.futureme.core.model.ProtocolExercise
import com.futureme.core.model.QuestClassification
import com.futureme.core.model.RecoveryCheckIn
import com.futureme.core.model.TrainingLoadState
import com.futureme.core.model.TrainingProtocolSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class Phase9To11ForgeTest {

    private val analyzer = BodyAnatomyAnalyzer()
    private val ladderCalculator = LadderWorkoutCalculator()

    @Test
    fun `empty logs produce NO_DATA load and INSUFFICIENT_DATA readiness for all 12 zones`() {
        val today = LocalDate.of(2026, 6, 1)
        val nowUtc = today.atTime(12, 0).atZone(ZoneId.of("UTC")).toInstant().toEpochMilli()

        val result = analyzer.analyzeAllZones(
            activities = emptyList(),
            latestCheckIn = null,
            techniques = emptyList(),
            asOfDate = today,
            nowUtc = nowUtc
        )

        assertEquals(12, result.size)
        BodyZone.entries.forEach { zone ->
            val summary = result.getValue(zone)
            assertEquals(TrainingLoadState.NO_DATA, summary.loadState)
            assertEquals(MuscleReadinessState.INSUFFICIENT_DATA, summary.readinessEstimate.readinessState)
            assertTrue(summary.contributingRecords.isEmpty())
            assertEquals(BodyAnatomyConstants.HEURISTIC_VERSION, summary.estimationMethodVersion)
        }
    }

    @Test
    fun `passive walking steps and non-body quests do not inflate muscular training load`() {
        val today = LocalDate.of(2026, 6, 1)
        val zone = ZoneId.of("UTC")
        val nowUtc = today.atTime(18, 0).atZone(zone).toInstant().toEpochMilli()

        val nonStrengthLogs = listOf(
            ActivityRecord(
                id = "walk-1",
                sourceEventId = "ev-1",
                title = "Daily Walking (Health Connect)",
                category = ActivityCategory.WALKING_CARDIO,
                measurementType = MeasurementType.STEPS,
                quantity = 12000.0,
                unitLabel = "steps",
                occurredAtUtc = nowUtc - 3_600_000L,
                zoneId = zone.id,
                source = EventSource.HEALTH_CONNECT
            ),
            ActivityRecord(
                id = "coord-1",
                sourceEventId = "ev-2",
                title = "Brush with left hand",
                category = ActivityCategory.COORDINATION,
                measurementType = MeasurementType.SESSIONS,
                quantity = 1.0,
                unitLabel = "sessions",
                occurredAtUtc = nowUtc - 1_800_000L,
                zoneId = zone.id,
                source = EventSource.MANUAL
            ),
            ActivityRecord(
                id = "disc-1",
                sourceEventId = "ev-3",
                title = "Cold Focus Oath",
                category = ActivityCategory.DISCIPLINE,
                measurementType = MeasurementType.SESSIONS,
                quantity = 1.0,
                unitLabel = "sessions",
                occurredAtUtc = nowUtc - 900_000L,
                zoneId = zone.id,
                source = EventSource.MANUAL
            )
        )

        val result = analyzer.analyzeAllZones(
            activities = nonStrengthLogs,
            latestCheckIn = null,
            techniques = emptyList(),
            asOfDate = today,
            nowUtc = nowUtc
        )

        BodyZone.entries.forEach { bz ->
            assertEquals("Expected NO_DATA for ${bz.name}", TrainingLoadState.NO_DATA, result.getValue(bz).loadState)
        }
    }

    @Test
    fun `pushups credit chest as primary 1_0x and triceps shoulders abs as secondary 0_5x`() {
        val today = LocalDate.of(2026, 6, 1)
        val zone = ZoneId.of("UTC")
        val nowUtc = today.atTime(18, 0).atZone(zone).toInstant().toEpochMilli()

        val pushupLog = ActivityRecord(
            id = "push-1",
            sourceEventId = "ev-p1",
            title = "Push-ups",
            category = ActivityCategory.STRENGTH,
            measurementType = MeasurementType.REPETITIONS,
            quantity = 40.0,
            unitLabel = "reps",
            occurredAtUtc = nowUtc - 2 * 3_600_000L,
            zoneId = zone.id,
            sets = 4,
            reps = 10,
            primaryMuscle = MuscleGroup.CHEST,
            movementPattern = MovementPattern.PUSH,
            source = EventSource.MANUAL
        )

        val result = analyzer.analyzeAllZones(
            activities = listOf(pushupLog),
            latestCheckIn = null,
            techniques = emptyList(),
            asOfDate = today,
            nowUtc = nowUtc
        )

        val chest = result.getValue(BodyZone.CHEST)
        val triceps = result.getValue(BodyZone.TRICEPS)
        val upperBack = result.getValue(BodyZone.UPPER_BACK)

        assertTrue(chest.recentLoadScore7d > triceps.recentLoadScore7d)
        assertEquals("Primary", chest.contributingRecords.first().contributionRole)
        assertEquals(BodyAnatomyConstants.PRIMARY_WEIGHT, chest.contributingRecords.first().contributionWeight, 0.001)
        assertEquals("Secondary", triceps.contributingRecords.first().contributionRole)
        assertEquals(BodyAnatomyConstants.SECONDARY_WEIGHT, triceps.contributingRecords.first().contributionWeight, 0.001)
        assertEquals(TrainingLoadState.NO_DATA, upperBack.loadState)
    }

    @Test
    fun `muscle readiness keeps recovery separate from 48h clock when soreness is high`() {
        val today = LocalDate.of(2026, 6, 3)
        val zone = ZoneId.of("UTC")
        val twoDaysAgoUtc = today.minusDays(2).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        val nowUtc = today.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

        val log = ActivityRecord(
            id = "sq-1",
            sourceEventId = "ev-s1",
            title = "Bodyweight Squats",
            category = ActivityCategory.STRENGTH,
            measurementType = MeasurementType.REPETITIONS,
            quantity = 60.0,
            unitLabel = "reps",
            occurredAtUtc = twoDaysAgoUtc,
            zoneId = zone.id,
            sets = 4,
            reps = 15,
            rpe = 9,
            primaryMuscle = MuscleGroup.LEGS,
            movementPattern = MovementPattern.SQUAT,
            source = EventSource.MANUAL
        )

        val soreCheckIn = RecoveryCheckIn(
            dateIso = today.toString(),
            soreness = 5,
            fatigue = 5,
            energy = 2,
            sleepHours = 5.0,
            recordedAtUtc = nowUtc - 3_600_000L
        )

        val result = analyzer.analyzeAllZones(
            activities = listOf(log),
            latestCheckIn = soreCheckIn,
            techniques = emptyList(),
            asOfDate = today,
            nowUtc = nowUtc
        )

        val quads = result.getValue(BodyZone.QUADRICEPS)
        assertNotEquals(MuscleReadinessState.READINESS_FAVOURABLE, quads.readinessEstimate.readinessState)
        assertTrue(quads.readinessEstimate.disclaimer.contains("does not directly measure biological tissue healing"))
    }

    @Test
    fun `10-round descending squat ascending pushup ladder equals 55 plus 55 reps and supports customization`() {
        val spec = TrainingProtocolSpec(
            id = "proto-ladder",
            rounds = 10,
            isLadder = true,
            exercises = listOf(
                ProtocolExercise(name = "Squats", startReps = 10, endReps = 1),
                ProtocolExercise(name = "Push-ups", startReps = 1, endReps = 10)
            ),
            restSecondsBetweenRounds = 60,
            restGuidance = "Rest 45–90s"
        )

        val summary10 = ladderCalculator.calculate(spec)
        assertEquals(10, summary10.rounds.size)
        assertEquals(55, summary10.totalRepsByExercise["Squats"])
        assertEquals(55, summary10.totalRepsByExercise["Push-ups"])
        assertEquals(110, summary10.grandTotalReps)
        assertEquals(10, summary10.rounds.first().countsByExercise["Squats"])
        assertEquals(1, summary10.rounds.first().countsByExercise["Push-ups"])
        assertEquals(1, summary10.rounds.last().countsByExercise["Squats"])
        assertEquals(10, summary10.rounds.last().countsByExercise["Push-ups"])

        val summary5 = ladderCalculator.calculate(spec, customRounds = 5, customRestSeconds = 45)
        assertEquals(5, summary5.rounds.size)
        assertTrue(summary5.grandTotalReps < 110)
    }

    @Test
    fun `event projection engine preserves questClassification for coordination side quests`() {
        val engine = EventProjectionEngine()
        val envelope = EventEnvelope(
            id = "ev-q1",
            sequenceOrder = 1L,
            eventType = EventType.CHALLENGE_CREATED,
            occurredAtUtc = 1000L,
            recordedAtUtc = 1000L,
            zoneId = "UTC",
            source = EventSource.MANUAL,
            payload = EventPayload.ChallengeCreated(
                challengeId = "ch-left-hand",
                title = "Brush with left hand",
                description = "Coordination quest",
                category = ActivityCategory.COORDINATION,
                measurementType = MeasurementType.SESSIONS,
                unitLabel = "days",
                targetQuantity = 30.0,
                startDateIso = "2026-06-01",
                deadlineDateIso = "2026-06-30",
                difficulty = ChallengeDifficulty.GENTLE,
                questClassification = QuestClassification.SIDE_QUEST
            )
        )

        val projected = engine.project(listOf(envelope))
        assertEquals(1, projected.challenges.size)
        assertEquals(QuestClassification.SIDE_QUEST, projected.challenges.first().questClassification)
        assertEquals(ActivityCategory.COORDINATION, projected.challenges.first().category)
    }
}
