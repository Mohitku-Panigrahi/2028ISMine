package com.futureme.core.domain

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.BodyZone
import com.futureme.core.model.EventSource
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.MovementPattern
import com.futureme.core.model.MuscleGroup
import com.futureme.core.model.MuscleReadinessState
import com.futureme.core.model.ReadinessLevel
import com.futureme.core.model.TrainingLoadState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class Step1DomainFixesTest {

    @Test
    fun `unclassified strength exercises never default to CHEST load or muscle balance`() {
        val today = LocalDate.of(2026, 12, 26)
        val zone = ZoneId.of("Asia/Kolkata")
        val nowUtc = today.atTime(18, 0).atZone(zone).toInstant().toEpochMilli()

        val customLog = ActivityRecord(
            id = "act-custom-1",
            sourceEventId = "ev-custom-1",
            title = "Kettlebell Snatch",
            category = ActivityCategory.STRENGTH,
            measurementType = MeasurementType.REPETITIONS,
            quantity = 30.0,
            unitLabel = "reps",
            occurredAtUtc = nowUtc - 3_600_000L,
            zoneId = zone.id,
            primaryMuscle = MuscleGroup.UNCLASSIFIED,
            movementPattern = MovementPattern.PUSH,
            source = EventSource.MANUAL
        )

        val anatomy = BodyAnatomyAnalyzer().analyzeAllZones(
            activities = listOf(customLog),
            latestCheckIn = null,
            techniques = emptyList(),
            asOfDate = today,
            nowUtc = nowUtc
        )

        assertEquals(TrainingLoadState.NO_DATA, anatomy.getValue(BodyZone.CHEST).loadState)
        assertTrue(anatomy.values.all { it.loadState == TrainingLoadState.NO_DATA })

        val balance = MuscleBalanceAnalyzer().analyze(listOf(customLog), asOfDate = today)
        assertTrue(balance.exposures.isEmpty())
    }

    @Test
    fun `light pushup session readiness matches systemic readiness without false lighter-session warning`() {
        val today = LocalDate.of(2026, 12, 26)
        val zone = ZoneId.of("Asia/Kolkata")
        val nowUtc = today.atTime(18, 0).atZone(zone).toInstant().toEpochMilli()

        val lightPushups = ActivityRecord(
            id = "act-push-20",
            sourceEventId = "ev-push-20",
            title = "Push-ups",
            category = ActivityCategory.STRENGTH,
            measurementType = MeasurementType.REPETITIONS,
            quantity = 20.0,
            unitLabel = "reps",
            occurredAtUtc = nowUtc - 600_000L,
            zoneId = zone.id,
            primaryMuscle = MuscleGroup.CHEST,
            movementPattern = MovementPattern.PUSH,
            source = EventSource.MANUAL
        )

        val global = RecoveryReadinessCalculator().assess(
            activities = listOf(lightPushups),
            latestCheckIn = null,
            asOfDate = today
        )
        assertEquals(ReadinessLevel.READY_NORMAL, global.level)

        val anatomy = BodyAnatomyAnalyzer().analyzeAllZones(
            activities = listOf(lightPushups),
            latestCheckIn = null,
            techniques = emptyList(),
            asOfDate = today,
            nowUtc = nowUtc
        )

        assertEquals(TrainingLoadState.LOW, anatomy.getValue(BodyZone.SHOULDERS).loadState)
        assertEquals(
            MuscleReadinessState.READINESS_FAVOURABLE,
            anatomy.getValue(BodyZone.SHOULDERS).readinessEstimate.readinessState
        )
    }

    @Test
    fun `warrior hud prompts use 2028ISMINE branding instead of legacy project strings`() {
        val summary = WarriorHudUseCase().buildSummary(
            challenges = emptyList(),
            analysesById = emptyMap(),
            activities = emptyList(),
            healthStepsToday = null,
            readiness = null,
            isRestModeToday = false,
            asOfDate = LocalDate.of(2026, 12, 26)
        )

        assertTrue(!summary.warning.attribution.contains("Future Me", ignoreCase = true))
        assertTrue(!summary.warning.headline.contains("2027", ignoreCase = true))
    }
}
