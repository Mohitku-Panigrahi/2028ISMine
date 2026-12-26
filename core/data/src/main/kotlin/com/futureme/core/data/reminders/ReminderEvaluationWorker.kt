package com.futureme.core.data.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.futureme.core.data.prefs.UserPreferencesDataStore
import com.futureme.core.domain.ActivityRepository
import com.futureme.core.domain.ChallengeRepository
import com.futureme.core.domain.ReminderPolicyEvaluator
import com.futureme.core.domain.ReminderRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

@HiltWorker
class ReminderEvaluationWorker @AssistedInject constructor(
    @Assisted private val appContext: Context,
    @Assisted params: WorkerParameters,
    private val reminderRepository: ReminderRepository,
    private val challengeRepository: ChallengeRepository,
    private val activityRepository: ActivityRepository,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val evaluator: ReminderPolicyEvaluator
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val rules = reminderRepository.getReminderRules()
        if (rules.none { it.enabled }) return Result.success()

        val nowUtc = System.currentTimeMillis()
        val zoneId = ZoneId.systemDefault().id
        val prefs = preferencesDataStore.preferences.first()
        val isRestToday = prefs.restModeTodayDateIso == LocalDate.now().toString()

        val eligible = evaluator.selectNextEligibleReminder(
            rules = rules,
            nowUtc = nowUtc,
            zoneId = zoneId,
            activeChallenges = challengeRepository.observeChallenges().first(),
            activities = activityRepository.observeUnifiedTimeline().first(),
            isRestModeToday = isRestToday
        ) ?: return Result.success()

        if (canPostNotifications()) {
            ensureChannel()
            val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(eligible.title)
                .setContentText(eligible.message)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(appContext).notify(eligible.id.hashCode(), notification)
            reminderRepository.upsertRule(eligible.copy(lastTriggeredUtc = nowUtc))
        }
        return Result.success()
    }

    private fun canPostNotifications(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(appContext).areNotificationsEnabled()
    }

    private fun ensureChannel() {
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "2028ISMINE Gentle Nudges",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "User-configured, quiet-hour-aware personal reminders."
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "future_me_reminders"
        private const val UNIQUE_WORK_NAME = "future_me_reminder_eval"

        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<ReminderEvaluationWorker>(2, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
        }
    }
}
