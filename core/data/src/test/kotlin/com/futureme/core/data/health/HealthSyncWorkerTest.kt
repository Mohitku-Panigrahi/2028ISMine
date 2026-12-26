package com.futureme.core.data.health

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import com.futureme.core.data.prefs.UserPreferencesDataStore
import com.futureme.core.domain.HealthConnectPort
import com.futureme.core.model.HealthSdkAvailability
import com.futureme.core.model.HealthSyncSnapshot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HealthSyncWorkerTest {

    @Test
    fun `worker returns success cleanly when Health Connect disabled or permission denied`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = UserPreferencesDataStore(context)
        prefs.setHealthConnectEnabled(false)

        val fakePort = object : HealthConnectPort {
            override fun checkSdkAvailability() = HealthSdkAvailability.UNAVAILABLE
            override suspend fun hasReadPermissions() = false
            override suspend fun syncIncremental(): Result<HealthSyncSnapshot> =
                Result.failure(IllegalStateException("Should not sync when denied"))
        }

        val worker = TestListenableWorkerBuilder<HealthSyncWorker>(context)
            .setWorkerFactory(object : WorkerFactory() {
                override fun createWorker(
                    appContext: Context,
                    workerClassName: String,
                    workerParameters: WorkerParameters
                ): ListenableWorker = HealthSyncWorker(appContext, workerParameters, fakePort, prefs)
            })
            .build()

        val result = worker.doWork()
        assertEquals(ListenableWorker.Result.success(), result)
    }
}
