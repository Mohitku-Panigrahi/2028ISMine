package com.futureme.core.data.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.changes.DeletionChange
import androidx.health.connect.client.changes.UpsertionChange
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ChangesTokenRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.futureme.core.data.prefs.UserPreferencesDataStore
import com.futureme.core.domain.ActivityRepository
import com.futureme.core.domain.ChallengeRepository
import com.futureme.core.domain.EventRepository
import com.futureme.core.domain.HealthConnectPort
import com.futureme.core.domain.HealthSyncDeduplicator
import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.DailyStepsSample
import com.futureme.core.model.ExternalWorkoutSample
import com.futureme.core.model.HealthSdkAvailability
import com.futureme.core.model.HealthSyncDelta
import com.futureme.core.model.HealthSyncSnapshot
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HealthConnectAdapter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val eventRepository: EventRepository,
    private val activityRepository: ActivityRepository,
    private val challengeRepository: ChallengeRepository,
    private val deduplicator: HealthSyncDeduplicator
) : HealthConnectPort {

    companion object {
        val REQUIRED_PERMISSIONS: Set<String> = setOf(
            HealthPermission.getReadPermission(StepsRecord::class),
            HealthPermission.getReadPermission(ExerciseSessionRecord::class)
        )

        val SLEEP_PERMISSION: String = HealthPermission.getReadPermission(SleepSessionRecord::class)
        val HEART_RATE_PERMISSION: String = HealthPermission.getReadPermission(HeartRateRecord::class)
        val DISTANCE_PERMISSION: String = HealthPermission.getReadPermission(DistanceRecord::class)
        val ACTIVE_CALORIES_PERMISSION: String =
            HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class)

        val OPTIONAL_PERMISSIONS: Set<String> = REQUIRED_PERMISSIONS + setOf(
            SLEEP_PERMISSION,
            HEART_RATE_PERMISSION,
            DISTANCE_PERMISSION,
            ACTIVE_CALORIES_PERMISSION
        )
    }

    override fun checkSdkAvailability(): HealthSdkAvailability =
        when (HealthConnectClient.getSdkStatus(context)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthSdkAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthSdkAvailability.UPDATE_REQUIRED
            else -> HealthSdkAvailability.UNAVAILABLE
        }

    override suspend fun hasReadPermissions(): Boolean {
        if (checkSdkAvailability() != HealthSdkAvailability.AVAILABLE) return false
        val client = HealthConnectClient.getOrCreate(context)
        val granted = client.permissionController.getGrantedPermissions()
        return granted.containsAll(REQUIRED_PERMISSIONS)
    }

    override suspend fun syncIncremental(): Result<HealthSyncSnapshot> = runCatching {
        check(checkSdkAvailability() == HealthSdkAvailability.AVAILABLE) {
            "Health Connect unavailable on this device."
        }
        val client = HealthConnectClient.getOrCreate(context)
        val granted = client.permissionController.getGrantedPermissions()
        val nowUtc = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)

        if (!granted.containsAll(REQUIRED_PERMISSIONS)) {
            return@runCatching HealthSyncSnapshot(
                syncedAtUtc = nowUtc,
                todaySteps = null,
                latestSleepHours = null,
                averageHeartRateBpm = null,
                importedWorkoutsCount = 0,
                permissionGranted = false
            )
        }

        // 1. Aggregate daily steps across trailing 7 days (Health Connect handles priority dedup)
        val dailySteps = mutableListOf<DailyStepsSample>()
        var todayStepsTotal: Long? = null
        for (offset in 0L..6L) {
            val day = today.minusDays(offset)
            val start = day.atStartOfDay(zone).toInstant()
            val end = if (offset == 0L) Instant.ofEpochMilli(nowUtc) else day.plusDays(1).atStartOfDay(zone).toInstant()
            if (!end.isAfter(start)) continue
            val agg = client.aggregate(
                AggregateRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(start, end)
                )
            )
            val steps = agg[StepsRecord.COUNT_TOTAL]
            if (steps != null && steps > 0L) {
                dailySteps += DailyStepsSample(dateIso = day.toString(), zoneId = zone.id, totalSteps = steps)
                if (offset == 0L) todayStepsTotal = steps
            }
        }

        // 2. Incremental ExerciseSessionRecord sync via per-type changes token (with 30-day fallback)
        val prefs = preferencesDataStore.preferences.first()
        val savedToken = prefs.healthExerciseChangesToken
        var token: String? = savedToken
        val upsertedWorkouts = mutableListOf<ExternalWorkoutSample>()
        val deletedIds = mutableListOf<String>()

        if (savedToken == null) {
            val windowStart = Instant.ofEpochMilli(nowUtc).minus(Duration.ofDays(14))
            val initial = client.readRecords(
                ReadRecordsRequest(
                    recordType = ExerciseSessionRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(windowStart, Instant.ofEpochMilli(nowUtc))
                )
            )
            initial.records
                .filter { it.metadata.dataOrigin.packageName != context.packageName }
                .mapTo(upsertedWorkouts) { it.toExternalSample(zone.id) }
            token = client.getChangesToken(ChangesTokenRequest(recordTypes = setOf(ExerciseSessionRecord::class)))
        } else {
            var nextToken: String = savedToken
            var expired = false
            do {
                val resp = client.getChanges(nextToken)
                if (resp.changesTokenExpired) {
                    expired = true
                    break
                }
                resp.changes.forEach { change ->
                    when (change) {
                        is UpsertionChange -> {
                            val rec = change.record as? ExerciseSessionRecord
                            if (rec != null && rec.metadata.dataOrigin.packageName != context.packageName) {
                                upsertedWorkouts += rec.toExternalSample(zone.id)
                            }
                        }
                        is DeletionChange -> deletedIds += change.recordId
                    }
                }
                nextToken = resp.nextChangesToken
            } while (resp.hasMore)

            token = if (expired) {
                val windowStart = Instant.ofEpochMilli(nowUtc).minus(Duration.ofDays(14))
                val refreshed = client.readRecords(
                    ReadRecordsRequest(
                        recordType = ExerciseSessionRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(windowStart, Instant.ofEpochMilli(nowUtc))
                    )
                )
                refreshed.records
                    .filter { it.metadata.dataOrigin.packageName != context.packageName }
                    .mapTo(upsertedWorkouts) { it.toExternalSample(zone.id) }
                client.getChangesToken(ChangesTokenRequest(recordTypes = setOf(ExerciseSessionRecord::class)))
            } else {
                nextToken
            }
        }

        // 3. Optional Sleep & HeartRate summaries if granted (never fail if denied)
        val latestSleepHours = if (granted.contains(HealthPermission.getReadPermission(SleepSessionRecord::class))) {
            val sleepStart = Instant.ofEpochMilli(nowUtc).minus(Duration.ofHours(36))
            val sleepRecords = client.readRecords(
                ReadRecordsRequest(
                    recordType = SleepSessionRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(sleepStart, Instant.ofEpochMilli(nowUtc))
                )
            ).records
            sleepRecords.maxByOrNull { it.endTime }?.let { rec ->
                val mins = Duration.between(rec.startTime, rec.endTime).toMinutes()
                kotlin.math.round((mins / 60.0) * 10.0) / 10.0
            }
        } else {
            null
        }

        val avgHeartRate = if (granted.contains(HEART_RATE_PERMISSION)) {
            val hrStart = Instant.ofEpochMilli(nowUtc).minus(Duration.ofHours(24))
            val hrAgg = client.aggregate(
                AggregateRequest(
                    metrics = setOf(HeartRateRecord.BPM_AVG),
                    timeRangeFilter = TimeRangeFilter.between(hrStart, Instant.ofEpochMilli(nowUtc))
                )
            )
            hrAgg[HeartRateRecord.BPM_AVG]
        } else {
            null
        }

        val todayStart = today.atStartOfDay(zone).toInstant()
        val nowInstant = Instant.ofEpochMilli(nowUtc)

        val todayDistanceMeters = if (granted.contains(DISTANCE_PERMISSION) && nowInstant.isAfter(todayStart)) {
            val distAgg = client.aggregate(
                AggregateRequest(
                    metrics = setOf(DistanceRecord.DISTANCE_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(todayStart, nowInstant)
                )
            )
            distAgg[DistanceRecord.DISTANCE_TOTAL]?.inMeters
        } else {
            null
        }

        val todayActiveCaloriesKcal = if (granted.contains(ACTIVE_CALORIES_PERMISSION) && nowInstant.isAfter(todayStart)) {
            val calAgg = client.aggregate(
                AggregateRequest(
                    metrics = setOf(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(todayStart, nowInstant)
                )
            )
            calAgg[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories
        } else {
            null
        }

        // 4. Deduplicate against manual/timer entries and append atomically
        val existingActivities = activityRepository.observeUnifiedTimeline().first()
        val activeChallenges = challengeRepository.observeChallenges().first()
        val eventsToAppend = deduplicator.buildEventsFromDelta(
            delta = HealthSyncDelta(
                dailySteps = dailySteps,
                upsertedWorkouts = upsertedWorkouts,
                deletedExternalIds = deletedIds,
                latestSleepHours = latestSleepHours,
                averageHeartRateBpm = avgHeartRate,
                todayDistanceMeters = todayDistanceMeters,
                todayActiveCaloriesKcal = todayActiveCaloriesKcal
            ),
            existingActivities = existingActivities,
            activeChallenges = activeChallenges,
            nowUtc = nowUtc
        )
        eventRepository.appendEvents(eventsToAppend)

        preferencesDataStore.saveHealthSyncState(
            syncedAtUtc = nowUtc,
            todaySteps = todayStepsTotal,
            sleepHours = latestSleepHours,
            avgHeartRateBpm = avgHeartRate,
            exerciseChangesToken = token,
            todayDistanceMeters = todayDistanceMeters,
            todayActiveCaloriesKcal = todayActiveCaloriesKcal
        )

        HealthSyncSnapshot(
            syncedAtUtc = nowUtc,
            todaySteps = todayStepsTotal,
            latestSleepHours = latestSleepHours,
            averageHeartRateBpm = avgHeartRate,
            importedWorkoutsCount = upsertedWorkouts.size,
            permissionGranted = true,
            todayDistanceMeters = todayDistanceMeters,
            todayActiveCaloriesKcal = todayActiveCaloriesKcal
        )
    }

    private fun ExerciseSessionRecord.toExternalSample(fallbackZoneId: String): ExternalWorkoutSample {
        val zoneId = startZoneOffset?.id ?: fallbackZoneId
        val mappedCategory = when (exerciseType) {
            ExerciseSessionRecord.EXERCISE_TYPE_WALKING,
            ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
            ExerciseSessionRecord.EXERCISE_TYPE_BIKING -> ActivityCategory.WALKING_CARDIO
            ExerciseSessionRecord.EXERCISE_TYPE_YOGA,
            ExerciseSessionRecord.EXERCISE_TYPE_STRETCHING -> ActivityCategory.MOBILITY_FLEXIBILITY
            ExerciseSessionRecord.EXERCISE_TYPE_CALISTHENICS,
            ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING -> ActivityCategory.STRENGTH
            else -> ActivityCategory.OTHER
        }
        val cleanTitle = title?.takeIf { it.isNotBlank() } ?: when (mappedCategory) {
            ActivityCategory.WALKING_CARDIO -> "Walking / Cardio (Health Connect)"
            ActivityCategory.MOBILITY_FLEXIBILITY -> "Mobility (Health Connect)"
            ActivityCategory.STRENGTH -> "Strength (Health Connect)"
            else -> "Workout (Health Connect)"
        }
        return ExternalWorkoutSample(
            externalRecordId = metadata.id,
            sourcePackage = metadata.dataOrigin.packageName,
            title = cleanTitle,
            category = mappedCategory,
            startTimeUtc = startTime.toEpochMilli(),
            endTimeUtc = endTime.toEpochMilli(),
            zoneId = zoneId
        )
    }
}
