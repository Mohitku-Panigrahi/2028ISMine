package com.futureme.core.domain

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.EventEnvelope
import com.futureme.core.model.EventPayload
import com.futureme.core.model.EventSource
import com.futureme.core.model.EventType
import com.futureme.core.model.ExternalWorkoutSample
import com.futureme.core.model.HealthSdkAvailability
import com.futureme.core.model.HealthSyncDelta
import com.futureme.core.model.HealthSyncSnapshot
import com.futureme.core.model.MeasurementType
import java.time.LocalDate
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

interface HealthConnectPort {
    fun checkSdkAvailability(): HealthSdkAvailability
    suspend fun hasReadPermissions(): Boolean
    suspend fun syncIncremental(): Result<HealthSyncSnapshot>
}

/**
 * Pure-Kotlin deduplication engine between Health Connect records and manual/timer logs.
 * Prevents double-counting both across incremental step updates and overlapping workouts.
 */
class HealthSyncDeduplicator {

    fun buildEventsFromDelta(
        delta: HealthSyncDelta,
        existingActivities: List<ActivityRecord>,
        activeChallenges: List<Challenge>,
        nowUtc: Long
    ): List<EventEnvelope> {
        val out = mutableListOf<EventEnvelope>()
        val activeStepChallenge = activeChallenges.firstOrNull {
            it.status == ChallengeStatus.ACTIVE &&
                it.measurementType == MeasurementType.STEPS
        }

        val activeByExternalId = existingActivities
            .filter { !it.isSuperseded && it.externalRecordId != null }
            .associateBy { it.externalRecordId!! }

        // 1. Daily aggregated steps: update existing daily record via ACTIVITY_CORRECTED if increased/changed
        for (stepDay in delta.dailySteps) {
            if (stepDay.totalSteps <= 0L) continue
            val externalKey = "hc-steps-${stepDay.dateIso}"
            val existing = activeByExternalId[externalKey]
            val targetQty = stepDay.totalSteps.toDouble()

            if (existing == null) {
                val noonUtc = LocalDate.parse(stepDay.dateIso)
                    .atTime(12, 0)
                    .atZone(TimezoneDateRange.safeZoneId(stepDay.zoneId))
                    .toInstant()
                    .toEpochMilli()
                out += EventEnvelope(
                    id = UUID.randomUUID().toString(),
                    eventType = EventType.ACTIVITY_LOGGED,
                    occurredAtUtc = noonUtc,
                    recordedAtUtc = nowUtc,
                    zoneId = stepDay.zoneId,
                    source = EventSource.HEALTH_CONNECT,
                    payload = EventPayload.ActivityLogged(
                        activityId = externalKey,
                        challengeId = activeStepChallenge?.id,
                        title = "Daily Walking (Health Connect)",
                        category = ActivityCategory.WALKING_CARDIO,
                        measurementType = MeasurementType.STEPS,
                        quantity = targetQty,
                        unitLabel = "steps",
                        externalRecordId = externalKey,
                        externalSourcePackage = "health_connect_aggregate"
                    )
                )
            } else if (kotlin.math.abs(existing.quantity - targetQty) >= 1.0) {
                out += EventEnvelope(
                    id = UUID.randomUUID().toString(),
                    eventType = EventType.ACTIVITY_CORRECTED,
                    occurredAtUtc = existing.occurredAtUtc,
                    recordedAtUtc = nowUtc,
                    zoneId = stepDay.zoneId,
                    source = EventSource.HEALTH_CONNECT,
                    payload = EventPayload.ActivityCorrected(
                        activityId = existing.id,
                        correctedQuantity = targetQty,
                        reason = "Health Connect step aggregate refresh"
                    )
                )
            }
        }

        // 2. External workout sessions: deduplicate against existing external IDs AND manual/timer overlaps
        val manualAndTimer = existingActivities.filter {
            !it.isSuperseded && (it.source == EventSource.MANUAL || it.source == EventSource.TIMER || it.source == EventSource.BACKFILL)
        }

        for (workout in delta.upsertedWorkouts) {
            val durationSec = max(60L, (workout.endTimeUtc - workout.startTimeUtc) / 1000L)
            val durationMin = kotlin.math.round((durationSec / 60.0) * 10.0) / 10.0
            val existingExternal = activeByExternalId[workout.externalRecordId]

            if (existingExternal != null) {
                if (kotlin.math.abs(existingExternal.quantity - durationMin) >= 1.0) {
                    out += EventEnvelope(
                        id = UUID.randomUUID().toString(),
                        eventType = EventType.ACTIVITY_CORRECTED,
                        occurredAtUtc = workout.startTimeUtc,
                        recordedAtUtc = nowUtc,
                        zoneId = workout.zoneId,
                        source = EventSource.HEALTH_CONNECT,
                        payload = EventPayload.ActivityCorrected(
                            activityId = existingExternal.id,
                            correctedQuantity = durationMin,
                            correctedDurationSeconds = durationSec,
                            reason = "Health Connect workout update"
                        )
                    )
                }
                continue
            }

            if (overlapsManualOrTimer(workout, manualAndTimer)) {
                // Skip inserting duplicate workout when user already logged/timed this interval manually
                continue
            }

            val linkedChallenge = activeChallenges.firstOrNull {
                it.status == ChallengeStatus.ACTIVE &&
                    it.category == workout.category &&
                    it.measurementType == MeasurementType.TIME_MINUTES
            }

            out += EventEnvelope(
                id = UUID.randomUUID().toString(),
                eventType = EventType.ACTIVITY_LOGGED,
                occurredAtUtc = workout.startTimeUtc,
                recordedAtUtc = nowUtc,
                zoneId = workout.zoneId,
                source = EventSource.HEALTH_CONNECT,
                payload = EventPayload.ActivityLogged(
                    activityId = "hc-${workout.externalRecordId}",
                    challengeId = linkedChallenge?.id,
                    title = workout.title,
                    category = workout.category,
                    measurementType = MeasurementType.TIME_MINUTES,
                    quantity = durationMin,
                    unitLabel = "min",
                    durationSeconds = durationSec,
                    distanceMeters = workout.distanceMeters,
                    externalRecordId = workout.externalRecordId,
                    externalSourcePackage = workout.sourcePackage
                )
            )
        }

        // 3. Deleted Health Connect records: supersede cleanly by correcting quantity to 0
        for (deletedId in delta.deletedExternalIds) {
            val existing = activeByExternalId[deletedId] ?: continue
            out += EventEnvelope(
                id = UUID.randomUUID().toString(),
                eventType = EventType.ACTIVITY_CORRECTED,
                occurredAtUtc = existing.occurredAtUtc,
                recordedAtUtc = nowUtc,
                zoneId = existing.zoneId,
                source = EventSource.HEALTH_CONNECT,
                payload = EventPayload.ActivityCorrected(
                    activityId = existing.id,
                    correctedQuantity = 0.0,
                    correctedDurationSeconds = 0L,
                    reason = "Deleted in Health Connect"
                )
            )
        }

        return out
    }

    private fun overlapsManualOrTimer(
        workout: ExternalWorkoutSample,
        manualRecords: List<ActivityRecord>
    ): Boolean {
        val hcStart = workout.startTimeUtc
        val hcEnd = max(hcStart + 60_000L, workout.endTimeUtc)
        val hcLen = (hcEnd - hcStart).toDouble()

        return manualRecords.any { manual ->
            val mStart = manual.occurredAtUtc
            val mLenMs = ((manual.durationSeconds ?: 1800L) * 1000L).coerceAtLeast(60_000L)
            val mEnd = mStart + mLenMs
            val overlapMs = min(hcEnd, mEnd) - max(hcStart, mStart)
            if (overlapMs <= 0L) {
                false
            } else {
                val shorterLen = min(hcLen, mLenMs.toDouble())
                (overlapMs.toDouble() / shorterLen) >= 0.60
            }
        }
    }
}
