package com.futureme.core.domain

import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.ReminderRule
import com.futureme.core.model.ReminderTargetType
import java.time.Instant
import java.time.ZoneId

/**
 * Evaluates user-controlled reminders without guilt, spam, or compulsory timetables.
 * Enforces quiet hours (including overnight wrap), snooze windows, and minimum interval caps.
 */
class ReminderPolicyEvaluator {

    fun isInQuietHours(minuteOfDay: Int, quietStartMinute: Int, quietEndMinute: Int): Boolean {
        if (quietStartMinute == quietEndMinute) return false
        return if (quietStartMinute < quietEndMinute) {
            minuteOfDay in quietStartMinute until quietEndMinute
        } else {
            // Overnight window e.g. 22:00 (1320) -> 07:00 (420)
            minuteOfDay >= quietStartMinute || minuteOfDay < quietEndMinute
        }
    }

    fun selectNextEligibleReminder(
        rules: List<ReminderRule>,
        nowUtc: Long,
        zoneId: String,
        activeChallenges: List<Challenge>,
        activities: List<ActivityRecord>,
        isRestModeToday: Boolean
    ): ReminderRule? {
        val zone = TimezoneDateRange.safeZoneId(zoneId)
        val localDateTime = Instant.ofEpochMilli(nowUtc).atZone(zone)
        val today = localDateTime.toLocalDate()
        val minuteOfDay = localDateTime.hour * 60 + localDateTime.minute

        val loggedToday = activities.any {
            !it.isSuperseded && TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId) == today
        }
        val hasActiveChallenge = activeChallenges.any { it.status == ChallengeStatus.ACTIVE }

        return rules
            .asSequence()
            .filter { it.enabled }
            .filter { !isInQuietHours(minuteOfDay, it.quietStartMinute, it.quietEndMinute) }
            .filter { minuteOfDay >= (it.triggerHour * 60 + it.triggerMinute) }
            .filter { rule ->
                val snoozedUntil = rule.snoozedUntilUtc
                snoozedUntil == null || nowUtc >= snoozedUntil
            }
            .filter { rule ->
                val lastTriggered = rule.lastTriggeredUtc
                lastTriggered == null ||
                    (nowUtc - lastTriggered) >= rule.minIntervalHours.coerceAtLeast(1) * 3_600_000L
            }
            .filter { rule ->
                when (rule.targetType) {
                    ReminderTargetType.ACTIVE_CHALLENGE -> hasActiveChallenge && !loggedToday && !isRestModeToday
                    ReminderTargetType.RECOVERY_CHECKIN -> !isRestModeToday
                    ReminderTargetType.DSA_PRACTICE,
                    ReminderTargetType.REFLECTION_HABIT -> true
                }
            }
            .firstOrNull()
    }
}
