package com.futureme.core.domain

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeDifficulty
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.EventSource
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.ReminderRule
import com.futureme.core.model.ReminderTargetType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class Phase5ReminderPolicyTest {

    private val evaluator = ReminderPolicyEvaluator()

    @Test
    fun `overnight quiet hours suppress reminders`() {
        val rule = ReminderRule(
            id = "r1",
            targetType = ReminderTargetType.DSA_PRACTICE,
            title = "DSA Practice",
            message = "Solve problems",
            enabled = true,
            triggerHour = 20,
            triggerMinute = 0,
            quietStartMinute = 22 * 60,
            quietEndMinute = 7 * 60
        )

        val lateNight = LocalDateTime.of(2026, 12, 26, 23, 15).toInstant(ZoneOffset.UTC).toEpochMilli()
        assertNull(
            evaluator.selectNextEligibleReminder(
                rules = listOf(rule),
                nowUtc = lateNight,
                zoneId = "UTC",
                activeChallenges = emptyList(),
                activities = emptyList(),
                isRestModeToday = false
            )
        )

        val evening = LocalDateTime.of(2026, 12, 26, 20, 30).toInstant(ZoneOffset.UTC).toEpochMilli()
        assertNotNull(
            evaluator.selectNextEligibleReminder(
                rules = listOf(rule),
                nowUtc = evening,
                zoneId = "UTC",
                activeChallenges = emptyList(),
                activities = emptyList(),
                isRestModeToday = false
            )
        )
    }

    @Test
    fun `snooze and already logged today suppress active challenge reminder`() {
        val evening = LocalDateTime.of(2026, 12, 26, 20, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        val challengeRule = ReminderRule(
            id = "rc",
            targetType = ReminderTargetType.ACTIVE_CHALLENGE,
            title = "Challenge",
            message = "Step forward",
            enabled = true,
            triggerHour = 19,
            triggerMinute = 0,
            snoozedUntilUtc = evening + 3_600_000L
        )
        val ch = Challenge(
            id = "c1", title = "Push-ups", description = "",
            category = ActivityCategory.STRENGTH, measurementType = MeasurementType.REPETITIONS,
            unitLabel = "reps", targetQuantity = 100.0, completedQuantity = 10.0,
            startDateIso = "2026-12-20", deadlineDateIso = "2027-01-20",
            status = ChallengeStatus.ACTIVE, difficulty = ChallengeDifficulty.MODERATE, createdAtUtc = 0L
        )

        // Snoozed -> null
        assertNull(
            evaluator.selectNextEligibleReminder(
                rules = listOf(challengeRule),
                nowUtc = evening,
                zoneId = "UTC",
                activeChallenges = listOf(ch),
                activities = emptyList(),
                isRestModeToday = false
            )
        )

        // Unsnoozed, but logged today -> null
        val unsnoozed = challengeRule.copy(snoozedUntilUtc = null)
        val loggedToday = ActivityRecord(
            id = "a1", sourceEventId = "e1", challengeId = "c1", title = "Push-ups",
            category = ActivityCategory.STRENGTH, measurementType = MeasurementType.REPETITIONS,
            quantity = 10.0, unitLabel = "reps", occurredAtUtc = evening - 3_600_000L, zoneId = "UTC",
            source = EventSource.MANUAL
        )
        assertNull(
            evaluator.selectNextEligibleReminder(
                rules = listOf(unsnoozed),
                nowUtc = evening,
                zoneId = "UTC",
                activeChallenges = listOf(ch),
                activities = listOf(loggedToday),
                isRestModeToday = false
            )
        )

        // Unsnoozed, not logged today -> eligible
        val selected = evaluator.selectNextEligibleReminder(
            rules = listOf(unsnoozed),
            nowUtc = evening,
            zoneId = "UTC",
            activeChallenges = listOf(ch),
            activities = emptyList(),
            isRestModeToday = false
        )
        assertEquals("rc", selected?.id)
    }
}
