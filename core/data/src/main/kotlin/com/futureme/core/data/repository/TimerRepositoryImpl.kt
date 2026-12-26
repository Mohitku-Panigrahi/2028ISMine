package com.futureme.core.data.repository

import androidx.room.withTransaction
import com.futureme.core.data.db.FutureMeDatabase
import com.futureme.core.data.db.toDomain
import com.futureme.core.data.db.toEntity
import com.futureme.core.domain.TimerRepository
import com.futureme.core.model.TimerSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TimerRepositoryImpl @Inject constructor(
    private val database: FutureMeDatabase
) : TimerRepository {

    override fun observeActiveTimer(): Flow<TimerSession?> =
        database.activeTimerDao().observeActive().map { it?.toDomain() }

    override suspend fun getActiveTimer(): TimerSession? =
        database.activeTimerDao().getActive()?.toDomain()

    override suspend fun upsertTimer(session: TimerSession) {
        database.withTransaction {
            database.activeTimerDao().clear()
            database.activeTimerDao().upsert(session.toEntity())
        }
    }

    override suspend fun clearActiveTimer() {
        database.activeTimerDao().clear()
    }
}
