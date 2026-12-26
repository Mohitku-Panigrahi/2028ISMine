package com.futureme.core.model

enum class HealthSdkAvailability {
    AVAILABLE,
    UPDATE_REQUIRED,
    UNAVAILABLE
}

data class HealthSyncSnapshot(
    val syncedAtUtc: Long,
    val todaySteps: Long?,
    val latestSleepHours: Double?,
    val averageHeartRateBpm: Long?,
    val importedWorkoutsCount: Int,
    val permissionGranted: Boolean,
    val todayDistanceMeters: Double? = null,
    val todayActiveCaloriesKcal: Double? = null
)

data class ExternalWorkoutSample(
    val externalRecordId: String,
    val sourcePackage: String,
    val title: String,
    val category: ActivityCategory,
    val startTimeUtc: Long,
    val endTimeUtc: Long,
    val zoneId: String,
    val distanceMeters: Double? = null
)

data class DailyStepsSample(
    val dateIso: String,
    val zoneId: String,
    val totalSteps: Long
)

data class HealthSyncDelta(
    val dailySteps: List<DailyStepsSample>,
    val upsertedWorkouts: List<ExternalWorkoutSample>,
    val deletedExternalIds: List<String>,
    val latestSleepHours: Double?,
    val averageHeartRateBpm: Long?,
    val todayDistanceMeters: Double? = null,
    val todayActiveCaloriesKcal: Double? = null
)
