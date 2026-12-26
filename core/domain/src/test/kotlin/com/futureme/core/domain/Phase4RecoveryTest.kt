package com.futureme.core.domain

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.EventSource
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.ReadinessLevel
import com.futureme.core.model.RecoveryCheckIn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class Phase4RecoveryTest {

    private val calculator = RecoveryReadinessCalculator()

    @Test
    fun `missing check-in and sleep surfaces explicit missing signals and uncertainty`() {
        val today = LocalDate.of(2026, 12, 26)
        val assessment = calculator.assess(
            activities = emptyList(),
            latestCheckIn = null,
            asOfDate = today
        )

        assertTrue(assessment.missingSignals.contains("Sleep duration"))
        assertTrue(assessment.missingSignals.contains("Manual soreness/fatigue/energy check-in"))
        assertTrue(assessment.disclaimer.contains("does not directly measure muscle recovery"))
    }

    @Test
    fun `high fatigue and short sleep recommends rest and reassess`() {
        val today = LocalDate.of(2026, 12, 26)
        val nowMs = today.atTime(9, 0).toInstant(ZoneOffset.UTC).toEpochMilli()

        val assessment = calculator.assess(
            activities = listOf(
                ActivityRecord(
                    id = "s1", sourceEventId = "e1", title = "Heavy Squats",
                    category = ActivityCategory.STRENGTH, measurementType = MeasurementType.REPETITIONS,
                    quantity = 50.0, unitLabel = "reps", occurredAtUtc = nowMs, zoneId = "UTC",
                    rpe = 9, source = EventSource.MANUAL
                )
            ),
            latestCheckIn = RecoveryCheckIn(
                dateIso = today.toString(),
                soreness = 5,
                fatigue = 5,
                energy = 1,
                sleepHours = 4.5,
                recordedAtUtc = nowMs
            ),
            asOfDate = today
        )

        assertEquals(ReadinessLevel.REST_AND_REASSESS, assessment.level)
        assertTrue(assessment.signalsUsed.any { it.contains("Sleep") })
    }
}
