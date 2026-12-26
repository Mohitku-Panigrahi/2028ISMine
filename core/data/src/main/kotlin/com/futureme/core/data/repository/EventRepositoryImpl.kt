package com.futureme.core.data.repository

import androidx.room.withTransaction
import com.futureme.core.data.db.FutureMeDatabase
import com.futureme.core.data.db.dataJson
import com.futureme.core.data.db.toDomain
import com.futureme.core.data.db.toEntity
import com.futureme.core.domain.ActivityRepository
import com.futureme.core.domain.BackupRepository
import com.futureme.core.domain.ChallengeRepository
import com.futureme.core.domain.DuelProjectionRepository
import com.futureme.core.domain.EventProjectionEngine
import com.futureme.core.domain.EventRepository
import com.futureme.core.domain.RecoveryRepository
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
import com.futureme.core.model.RestDayRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class FutureMeBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtUtc: Long,
    val events: List<EventEnvelope>
)

@Singleton
class EventRepositoryImpl @Inject constructor(
    private val database: FutureMeDatabase,
    private val projectionEngine: EventProjectionEngine
) : EventRepository, ChallengeRepository, ActivityRepository, RecoveryRepository, BackupRepository, DuelProjectionRepository {

    override fun observeEvents(): Flow<List<EventEnvelope>> =
        database.eventDao().observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getAllEvents(): List<EventEnvelope> =
        database.eventDao().getAll().map { it.toDomain() }

    override suspend fun appendEvent(envelope: EventEnvelope) {
        appendEvents(listOf(envelope))
    }

    override suspend fun appendEvents(envelopes: List<EventEnvelope>) {
        if (envelopes.isEmpty()) return
        database.withTransaction {
            var nextSeq = database.eventDao().maxSequenceOrder()
            val entities = envelopes.map { env ->
                nextSeq += 1L
                env.toEntity(sequenceOverride = nextSeq)
            }
            database.eventDao().insertAll(entities)
            rebuildProjectionsLocked()
        }
    }

    override suspend fun rebuildProjectionsFromEvents() {
        database.withTransaction {
            rebuildProjectionsLocked()
        }
    }

    private suspend fun rebuildProjectionsLocked() {
        val allEvents = database.eventDao().getAll().map { it.toDomain() }
        val projected = projectionEngine.project(allEvents)

        database.challengeDao().deleteAll()
        database.challengeDao().replaceAll(projected.challenges.map { it.toEntity() })

        database.activityRecordDao().deleteAll()
        database.activityRecordDao().replaceAll(projected.activities.map { it.toEntity() })

        database.recoveryCheckInDao().deleteAll()
        database.recoveryCheckInDao().replaceAll(projected.recoveryCheckIns.map { it.toEntity() })

        database.dailyMissionTargetDao().deleteAll()
        database.dailyMissionTargetDao().replaceAll(projected.dailyTargets.map { it.toEntity() })

        database.missionSettingsVersionDao().deleteAll()
        database.missionSettingsVersionDao().replaceAll(projected.missionSettingsVersions.map { it.toEntity() })

        database.restDayRecordDao().deleteAll()
        database.restDayRecordDao().replaceAll(projected.restDays.map { it.toEntity() })

        database.muscleSorenessLogDao().deleteAll()
        database.muscleSorenessLogDao().replaceAll(projected.sorenessLogs.map { it.toEntity() })

        database.bookReflectionDao().deleteAll()
        database.bookReflectionDao().replaceAll(projected.bookReflections.map { it.toEntity() })

        database.bodyMeasurementDao().deleteAll()
        database.bodyMeasurementDao().replaceAll(projected.bodyMeasurements.map { it.toEntity() })

        database.comparableBenchmarkDao().deleteAll()
        database.comparableBenchmarkDao().replaceAll(projected.benchmarks.map { it.toEntity() })
    }

    override suspend fun clearAllLocalData() {
        database.withTransaction {
            database.comparableBenchmarkDao().deleteAll()
            database.bodyMeasurementDao().deleteAll()
            database.bookReflectionDao().deleteAll()
            database.muscleSorenessLogDao().deleteAll()
            database.restDayRecordDao().deleteAll()
            database.missionSettingsVersionDao().deleteAll()
            database.dailyMissionTargetDao().deleteAll()
            database.recoveryCheckInDao().deleteAll()
            database.activityRecordDao().deleteAll()
            database.challengeDao().deleteAll()
            database.eventDao().deleteAll()
        }
    }

    override fun observeChallenges(): Flow<List<Challenge>> =
        database.challengeDao().observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getChallengeById(id: String): Challenge? =
        database.challengeDao().getById(id)?.toDomain()

    override fun observeUnifiedTimeline(): Flow<List<ActivityRecord>> =
        database.activityRecordDao().observeUnifiedTimeline().map { list -> list.map { it.toDomain() } }

    override fun observeLatestCheckIn(): Flow<RecoveryCheckIn?> =
        database.recoveryCheckInDao().observeLatest().map { it?.toDomain() }

    override suspend fun getRecentCheckIns(limit: Int): List<RecoveryCheckIn> =
        database.recoveryCheckInDao().getRecent(limit).map { it.toDomain() }

    override fun observeDailyTargets(): Flow<List<DailyMissionTargetRecord>> =
        database.dailyMissionTargetDao().observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeMissionSettingsVersions(): Flow<List<MissionSettingsVersion>> =
        database.missionSettingsVersionDao().observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeRestDays(): Flow<List<RestDayRecord>> =
        database.restDayRecordDao().observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeSorenessLogs(): Flow<List<MuscleSorenessRecord>> =
        database.muscleSorenessLogDao().observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeBookReflections(): Flow<List<BookReflectionRecord>> =
        database.bookReflectionDao().observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeBodyMeasurements(): Flow<List<BodyMeasurementRecord>> =
        database.bodyMeasurementDao().observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeBenchmarks(): Flow<List<ComparableBenchmarkRecord>> =
        database.comparableBenchmarkDao().observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun exportAllAsJson(): String {
        val events = getAllEvents()
        val backup = FutureMeBackupPayload(
            schemaVersion = 1,
            exportedAtUtc = System.currentTimeMillis(),
            events = events
        )
        return dataJson.encodeToString(backup)
    }

    override suspend fun importFromJson(rawJson: String): Result<Int> = runCatching {
        require(rawJson.length <= 10_000_000) { "Backup file exceeds 10MB safety limit." }
        val parsed = dataJson.decodeFromString<FutureMeBackupPayload>(rawJson)
        require(parsed.schemaVersion == 1) { "Unsupported backup schemaVersion=${parsed.schemaVersion}" }

        database.withTransaction {
            database.eventDao().deleteAll()
            val normalized = parsed.events.mapIndexed { idx, ev ->
                val seq = if (ev.sequenceOrder > 0L) ev.sequenceOrder else (idx + 1L)
                ev.toEntity(sequenceOverride = seq)
            }
            database.eventDao().insertAll(normalized)
            rebuildProjectionsLocked()
            normalized.size
        }
    }
}
