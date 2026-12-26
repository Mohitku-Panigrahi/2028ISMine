package com.futureme.core.data.repository

import com.futureme.core.data.db.FutureMeDatabase
import com.futureme.core.data.db.toDomain
import com.futureme.core.data.db.toEntity
import com.futureme.core.domain.ReminderRepository
import com.futureme.core.model.ReminderRule
import com.futureme.core.model.ReminderTargetType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderRepositoryImpl @Inject constructor(
    private val database: FutureMeDatabase
) : ReminderRepository {

    override fun observeReminderRules(): Flow<List<ReminderRule>> =
        database.reminderRuleDao().observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getReminderRules(): List<ReminderRule> =
        database.reminderRuleDao().getAll().map { it.toDomain() }

    override suspend fun upsertRule(rule: ReminderRule) {
        database.reminderRuleDao().upsert(rule.toEntity())
    }

    override suspend fun ensureDefaultRulesExist() {
        val defaults = listOf(
            ReminderRule(
                id = "rem-challenge",
                targetType = ReminderTargetType.ACTIVE_CHALLENGE,
                title = "Active Challenge Check-In",
                message = "Take one realistic step toward your active challenge when ready.",
                enabled = false,
                triggerHour = 19,
                triggerMinute = 0
            ),
            ReminderRule(
                id = "rem-recovery",
                targetType = ReminderTargetType.RECOVERY_CHECKIN,
                title = "10-Second Recovery Check",
                message = "Quickly check soreness, fatigue, and sleep to guide today's pace.",
                enabled = false,
                triggerHour = 8,
                triggerMinute = 30
            ),
            ReminderRule(
                id = "rem-dsa",
                targetType = ReminderTargetType.DSA_PRACTICE,
                title = "DSA & Problem-Solving Practice",
                message = "Log solved problems directly in 2028ISMINE when you finish a session.",
                enabled = false,
                triggerHour = 20,
                triggerMinute = 0
            ),
            ReminderRule(
                id = "rem-reflection",
                targetType = ReminderTargetType.REFLECTION_HABIT,
                title = "Personal Reflection Check-In",
                message = "Take a quiet moment for personal reflection or mental review.",
                enabled = false,
                triggerHour = 21,
                triggerMinute = 0
            )
        )
        database.reminderRuleDao().insertIfAbsent(defaults.map { it.toEntity() })
    }
}
