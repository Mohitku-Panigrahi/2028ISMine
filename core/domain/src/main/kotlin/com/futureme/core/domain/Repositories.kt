package com.futureme.core.domain

import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.BodyMeasurementRecord
import com.futureme.core.model.BookReflectionRecord
import com.futureme.core.model.Challenge
import com.futureme.core.model.ComparableBenchmarkRecord
import com.futureme.core.model.DailyMissionTargetRecord
import com.futureme.core.model.EventEnvelope
import com.futureme.core.model.MissionSettingsVersion
import com.futureme.core.model.MuscleSorenessRecord
import com.futureme.core.model.RecoveryCheckIn
import com.futureme.core.model.ReminderRule
import com.futureme.core.model.RestDayRecord
import com.futureme.core.model.TechniqueItem
import com.futureme.core.model.TimerSession
import kotlinx.coroutines.flow.Flow

interface DuelProjectionRepository {
    fun observeDailyTargets(): Flow<List<DailyMissionTargetRecord>>
    fun observeMissionSettingsVersions(): Flow<List<MissionSettingsVersion>>
    fun observeRestDays(): Flow<List<RestDayRecord>>
    fun observeSorenessLogs(): Flow<List<MuscleSorenessRecord>>
    fun observeBookReflections(): Flow<List<BookReflectionRecord>>
    fun observeBodyMeasurements(): Flow<List<BodyMeasurementRecord>>
    fun observeBenchmarks(): Flow<List<ComparableBenchmarkRecord>>
}

interface EventRepository {
    fun observeEvents(): Flow<List<EventEnvelope>>
    suspend fun getAllEvents(): List<EventEnvelope>
    suspend fun appendEvent(envelope: EventEnvelope)
    suspend fun appendEvents(envelopes: List<EventEnvelope>)
    suspend fun rebuildProjectionsFromEvents()
    suspend fun clearAllLocalData()
}

interface ChallengeRepository {
    fun observeChallenges(): Flow<List<Challenge>>
    suspend fun getChallengeById(id: String): Challenge?
}

interface ActivityRepository {
    fun observeUnifiedTimeline(): Flow<List<ActivityRecord>>
}

interface RecoveryRepository {
    fun observeLatestCheckIn(): Flow<RecoveryCheckIn?>
    suspend fun getRecentCheckIns(limit: Int): List<RecoveryCheckIn>
}

interface TimerRepository {
    fun observeActiveTimer(): Flow<TimerSession?>
    suspend fun getActiveTimer(): TimerSession?
    suspend fun upsertTimer(session: TimerSession)
    suspend fun clearActiveTimer()
}

interface BackupRepository {
    suspend fun exportAllAsJson(): String
    suspend fun importFromJson(rawJson: String): Result<Int>
}

interface TechniqueRepository {
    fun observeTechniques(): Flow<List<TechniqueItem>>
}

interface ReminderRepository {
    fun observeReminderRules(): Flow<List<ReminderRule>>
    suspend fun getReminderRules(): List<ReminderRule>
    suspend fun upsertRule(rule: ReminderRule)
    suspend fun ensureDefaultRulesExist()
}
