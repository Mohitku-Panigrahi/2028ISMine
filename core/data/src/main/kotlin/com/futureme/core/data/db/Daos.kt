package com.futureme.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {
    @Query("SELECT * FROM events ORDER BY sequenceOrder ASC, recordedAtUtc ASC")
    fun observeAll(): Flow<List<EventEntity>>

    @Query("SELECT * FROM events ORDER BY sequenceOrder ASC, recordedAtUtc ASC")
    suspend fun getAll(): List<EventEntity>

    @Query("SELECT COALESCE(MAX(sequenceOrder), 0) FROM events")
    suspend fun maxSequenceOrder(): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: EventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<EventEntity>)

    @Query("DELETE FROM events")
    suspend fun deleteAll()
}

@Dao
interface ChallengeDao {
    @Query("SELECT * FROM challenges ORDER BY createdAtUtc DESC")
    fun observeAll(): Flow<List<ChallengeEntity>>

    @Query("SELECT * FROM challenges WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ChallengeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replaceAll(items: List<ChallengeEntity>)

    @Query("DELETE FROM challenges")
    suspend fun deleteAll()
}

@Dao
interface ActivityRecordDao {
    @Query("SELECT * FROM activity_records WHERE isSuperseded = 0 ORDER BY occurredAtUtc DESC")
    fun observeUnifiedTimeline(): Flow<List<ActivityRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replaceAll(items: List<ActivityRecordEntity>)

    @Query("DELETE FROM activity_records")
    suspend fun deleteAll()
}

@Dao
interface RecoveryCheckInDao {
    @Query("SELECT * FROM recovery_checkins ORDER BY dateIso DESC LIMIT 1")
    fun observeLatest(): Flow<RecoveryCheckInEntity?>

    @Query("SELECT * FROM recovery_checkins ORDER BY dateIso DESC LIMIT :limit")
    suspend fun getRecent(limit: Int): List<RecoveryCheckInEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replaceAll(items: List<RecoveryCheckInEntity>)

    @Query("DELETE FROM recovery_checkins")
    suspend fun deleteAll()
}

@Dao
interface ActiveTimerDao {
    @Query("SELECT * FROM active_timer_session LIMIT 1")
    fun observeActive(): Flow<ActiveTimerEntity?>

    @Query("SELECT * FROM active_timer_session LIMIT 1")
    suspend fun getActive(): ActiveTimerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ActiveTimerEntity)

    @Query("DELETE FROM active_timer_session")
    suspend fun clear()
}

@Dao
interface ReminderRuleDao {
    @Query("SELECT * FROM reminder_rules ORDER BY triggerHour ASC, triggerMinute ASC")
    fun observeAll(): Flow<List<ReminderRuleEntity>>

    @Query("SELECT * FROM reminder_rules ORDER BY triggerHour ASC, triggerMinute ASC")
    suspend fun getAll(): List<ReminderRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: ReminderRuleEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(rules: List<ReminderRuleEntity>)
}

@Dao
interface DailyMissionTargetDao {
    @Query("SELECT * FROM daily_mission_targets ORDER BY dateIso DESC")
    fun observeAll(): Flow<List<DailyMissionTargetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replaceAll(items: List<DailyMissionTargetEntity>)

    @Query("DELETE FROM daily_mission_targets")
    suspend fun deleteAll()
}

@Dao
interface MissionSettingsVersionDao {
    @Query("SELECT * FROM mission_settings_versions ORDER BY effectiveFromUtc ASC")
    fun observeAll(): Flow<List<MissionSettingsVersionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replaceAll(items: List<MissionSettingsVersionEntity>)

    @Query("DELETE FROM mission_settings_versions")
    suspend fun deleteAll()
}

@Dao
interface RestDayRecordDao {
    @Query("SELECT * FROM rest_day_records ORDER BY dateIso DESC")
    fun observeAll(): Flow<List<RestDayRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replaceAll(items: List<RestDayRecordEntity>)

    @Query("DELETE FROM rest_day_records")
    suspend fun deleteAll()
}

@Dao
interface MuscleSorenessLogDao {
    @Query("SELECT * FROM muscle_soreness_logs ORDER BY dateIso DESC")
    fun observeAll(): Flow<List<MuscleSorenessLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replaceAll(items: List<MuscleSorenessLogEntity>)

    @Query("DELETE FROM muscle_soreness_logs")
    suspend fun deleteAll()
}

@Dao
interface BookReflectionDao {
    @Query("SELECT * FROM book_reflections ORDER BY dateIso DESC")
    fun observeAll(): Flow<List<BookReflectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replaceAll(items: List<BookReflectionEntity>)

    @Query("DELETE FROM book_reflections")
    suspend fun deleteAll()
}

@Dao
interface BodyMeasurementDao {
    @Query("SELECT * FROM body_measurements ORDER BY recordedAtUtc DESC")
    fun observeAll(): Flow<List<BodyMeasurementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replaceAll(items: List<BodyMeasurementEntity>)

    @Query("DELETE FROM body_measurements")
    suspend fun deleteAll()
}

@Dao
interface ComparableBenchmarkDao {
    @Query("SELECT * FROM comparable_benchmarks ORDER BY occurredAtUtc DESC")
    fun observeAll(): Flow<List<ComparableBenchmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replaceAll(items: List<ComparableBenchmarkEntity>)

    @Query("DELETE FROM comparable_benchmarks")
    suspend fun deleteAll()
}
