package com.futureme.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class ReminderTargetType {
    ACTIVE_CHALLENGE,
    RECOVERY_CHECKIN,
    DSA_PRACTICE,
    REFLECTION_HABIT
}

@Serializable
data class ReminderRule(
    val id: String,
    val targetType: ReminderTargetType,
    val title: String,
    val message: String,
    val enabled: Boolean,
    val triggerHour: Int,
    val triggerMinute: Int,
    val quietStartMinute: Int = 22 * 60, // 22:00
    val quietEndMinute: Int = 7 * 60,    // 07:00
    val minIntervalHours: Int = 24,
    val lastTriggeredUtc: Long? = null,
    val snoozedUntilUtc: Long? = null
)
