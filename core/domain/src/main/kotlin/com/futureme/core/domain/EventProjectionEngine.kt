package com.futureme.core.domain

import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.BodyMeasurementRecord
import com.futureme.core.model.BookReflectionRecord
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.ComparableBenchmarkRecord
import com.futureme.core.model.DailyMissionTargetRecord
import com.futureme.core.model.EventEnvelope
import com.futureme.core.model.EventPayload
import com.futureme.core.model.MissionSettingsVersion
import com.futureme.core.model.MuscleSorenessRecord
import com.futureme.core.model.RecoveryCheckIn
import com.futureme.core.model.RestDayRecord
import com.futureme.core.model.RestReason
import java.time.LocalDate

data class ProjectedState(
    val challenges: List<Challenge>,
    val activities: List<ActivityRecord>,
    val recoveryCheckIns: List<RecoveryCheckIn>,
    val dailyTargets: List<DailyMissionTargetRecord> = emptyList(),
    val missionSettingsVersions: List<MissionSettingsVersion> = emptyList(),
    val restDays: List<RestDayRecord> = emptyList(),
    val sorenessLogs: List<MuscleSorenessRecord> = emptyList(),
    val bookReflections: List<BookReflectionRecord> = emptyList(),
    val bodyMeasurements: List<BodyMeasurementRecord> = emptyList(),
    val benchmarks: List<ComparableBenchmarkRecord> = emptyList()
)

/**
 * Deterministic projection engine rebuilding challenges, unified activity timeline,
 * duel targets, rest records, soreness, Book reflections, body measurements, and benchmarks
 * strictly from the append-only event stream.
 */
class EventProjectionEngine {

    fun project(events: List<EventEnvelope>): ProjectedState {
        val ordered = events.sortedWith(
            compareBy<EventEnvelope> { it.sequenceOrder }.thenBy { it.recordedAtUtc }
        )

        val supersededEventIds = ordered.mapNotNull { it.supersedesEventId }.toSet()
        val challenges = linkedMapOf<String, Challenge>()
        val activities = linkedMapOf<String, ActivityRecord>()
        val checkIns = linkedMapOf<String, RecoveryCheckIn>()
        val dailyTargets = linkedMapOf<Pair<String, String>, DailyMissionTargetRecord>()
        val settingsVersions = mutableListOf<MissionSettingsVersion>()
        val versionCountsByChallenge = mutableMapOf<String, Int>()
        val restDays = linkedMapOf<String, RestDayRecord>()
        val sorenessLogs = linkedMapOf<String, MuscleSorenessRecord>()
        val bookReflections = linkedMapOf<String, BookReflectionRecord>()
        val bodyMeasurements = linkedMapOf<String, BodyMeasurementRecord>()
        val benchmarks = linkedMapOf<String, ComparableBenchmarkRecord>()

        for (event in ordered) {
            if (event.id in supersededEventIds) continue

            when (val payload = event.payload) {
                is EventPayload.ChallengeCreated -> {
                    val created = Challenge(
                        id = payload.challengeId,
                        title = payload.title,
                        description = payload.description,
                        category = payload.category,
                        measurementType = payload.measurementType,
                        unitLabel = payload.unitLabel,
                        targetQuantity = payload.targetQuantity,
                        completedQuantity = 0.0,
                        startDateIso = payload.startDateIso,
                        deadlineDateIso = payload.deadlineDateIso,
                        status = ChallengeStatus.ACTIVE,
                        difficulty = payload.difficulty,
                        maxSafeDailyCap = payload.maxSafeDailyCap,
                        minimumViableQuantity = payload.minimumViableQuantity,
                        createdAtUtc = event.occurredAtUtc,
                        questClassification = payload.questClassification,
                        startingTarget = payload.startingTarget,
                        legendTarget = payload.legendTarget,
                        legendLabel = payload.legendLabel,
                        countTodayEnabled = payload.countTodayEnabled
                    )
                    challenges[payload.challengeId] = created
                    val version = (versionCountsByChallenge[payload.challengeId] ?: 0) + 1
                    versionCountsByChallenge[payload.challengeId] = version
                    settingsVersions += MissionSettingsVersion(
                        id = "${payload.challengeId}-v$version",
                        challengeId = payload.challengeId,
                        effectiveFromUtc = event.recordedAtUtc,
                        versionNumber = version,
                        startingTarget = deriveEffectiveStartingTarget(created),
                        targetQuantity = created.targetQuantity,
                        deadlineDateIso = created.deadlineDateIso,
                        legendTarget = created.legendTarget,
                        legendLabel = created.legendLabel,
                        countTodayEnabled = created.countTodayEnabled
                    )
                }

                is EventPayload.ChallengeUpdated -> {
                    val existing = challenges[payload.challengeId] ?: continue
                    val updated = existing.copy(
                        title = payload.title ?: existing.title,
                        description = payload.description ?: existing.description,
                        targetQuantity = payload.targetQuantity ?: existing.targetQuantity,
                        deadlineDateIso = payload.deadlineDateIso ?: existing.deadlineDateIso,
                        maxSafeDailyCap = payload.maxSafeDailyCap ?: existing.maxSafeDailyCap,
                        minimumViableQuantity = payload.minimumViableQuantity ?: existing.minimumViableQuantity,
                        questClassification = payload.questClassification ?: existing.questClassification,
                        startingTarget = payload.startingTarget ?: existing.startingTarget,
                        legendTarget = payload.legendTarget ?: existing.legendTarget,
                        legendLabel = payload.legendLabel ?: existing.legendLabel,
                        countTodayEnabled = payload.countTodayEnabled ?: existing.countTodayEnabled
                    )
                    challenges[payload.challengeId] = updated
                    val version = (versionCountsByChallenge[payload.challengeId] ?: 0) + 1
                    versionCountsByChallenge[payload.challengeId] = version
                    settingsVersions += MissionSettingsVersion(
                        id = "${payload.challengeId}-v$version",
                        challengeId = payload.challengeId,
                        effectiveFromUtc = event.recordedAtUtc,
                        versionNumber = version,
                        startingTarget = deriveEffectiveStartingTarget(updated),
                        targetQuantity = updated.targetQuantity,
                        deadlineDateIso = updated.deadlineDateIso,
                        legendTarget = updated.legendTarget,
                        legendLabel = updated.legendLabel,
                        countTodayEnabled = updated.countTodayEnabled
                    )
                }

                is EventPayload.ChallengeStatusChanged -> {
                    val existing = challenges[payload.challengeId] ?: continue
                    challenges[payload.challengeId] = existing.copy(status = payload.newStatus)
                }

                is EventPayload.ActivityLogged -> {
                    val record = ActivityRecord(
                        id = payload.activityId,
                        sourceEventId = event.id,
                        challengeId = payload.challengeId,
                        title = payload.title,
                        category = payload.category,
                        measurementType = payload.measurementType,
                        quantity = payload.quantity,
                        unitLabel = payload.unitLabel,
                        occurredAtUtc = event.occurredAtUtc,
                        zoneId = event.zoneId,
                        durationSeconds = payload.durationSeconds,
                        sets = payload.sets,
                        reps = payload.reps,
                        weightKg = payload.weightKg,
                        distanceMeters = payload.distanceMeters,
                        primaryMuscle = payload.primaryMuscle,
                        secondaryMuscles = payload.secondaryMuscles,
                        movementPattern = payload.movementPattern,
                        rpe = payload.rpe,
                        source = event.source,
                        isSuperseded = false,
                        externalRecordId = payload.externalRecordId,
                        externalSourcePackage = payload.externalSourcePackage,
                        note = event.note
                    )
                    activities[record.id] = record
                }

                is EventPayload.ActivityCorrected -> {
                    val existing = activities[payload.activityId] ?: continue
                    activities[payload.activityId] = existing.copy(
                        quantity = payload.correctedQuantity,
                        durationSeconds = payload.correctedDurationSeconds ?: existing.durationSeconds,
                        isSuperseded = payload.correctedQuantity <= 0.0
                    )
                }

                is EventPayload.RecoveryCheckInLogged -> {
                    checkIns[payload.dateIso] = RecoveryCheckIn(
                        dateIso = payload.dateIso,
                        soreness = payload.soreness,
                        fatigue = payload.fatigue,
                        energy = payload.energy,
                        sleepHours = payload.sleepHours,
                        recordedAtUtc = event.recordedAtUtc
                    )
                }

                is EventPayload.DailyTargetLocked -> {
                    val key = payload.dateIso to payload.challengeId
                    // Locked once per mission per local day; never overwrite existing lock
                    if (!dailyTargets.containsKey(key)) {
                        dailyTargets[key] = DailyMissionTargetRecord(
                            dateIso = payload.dateIso,
                            challengeId = payload.challengeId,
                            rivalTarget = payload.rivalTarget,
                            settingsVersion = payload.settingsVersion,
                            lockedAtUtc = event.recordedAtUtc
                        )
                    }
                }

                is EventPayload.RestDayMarked -> {
                    val targetDate = runCatching { LocalDate.parse(payload.dateIso) }.getOrNull()
                    val recordedDate = TimezoneDateRange.toLocalDate(event.recordedAtUtc, event.zoneId)
                    val isLate = targetDate != null && recordedDate.isAfter(targetDate)
                    // Normal planned/soreness rest must be set before day ends; illness can be added later visibly marked
                    val isValid = !isLate || payload.reason == RestReason.ILLNESS
                    val isBackdatedIllness = isLate && payload.reason == RestReason.ILLNESS
                    val dedupKey = "${payload.dateIso}:${payload.challengeId ?: "WHOLE_DAY"}"
                    restDays[dedupKey] = RestDayRecord(
                        id = event.id,
                        dateIso = payload.dateIso,
                        challengeId = payload.challengeId,
                        reason = payload.reason,
                        recordedAtUtc = event.recordedAtUtc,
                        zoneId = event.zoneId,
                        isValidOnDay = isValid,
                        isBackdatedIllness = isBackdatedIllness
                    )
                }

                is EventPayload.MuscleSorenessLogged -> {
                    sorenessLogs[payload.dateIso] = MuscleSorenessRecord(
                        dateIso = payload.dateIso,
                        zoneScores = payload.zoneScores.mapValues { (_, v) -> v.coerceIn(0, 3) },
                        hasSharpOrJointPain = payload.hasSharpOrJointPain,
                        hasSwelling = payload.hasSwelling,
                        hasDarkUrine = payload.hasDarkUrine,
                        recordedAtUtc = event.recordedAtUtc
                    )
                }

                is EventPayload.BookReflectionSaved -> {
                    bookReflections[payload.dateIso] = BookReflectionRecord(
                        dateIso = payload.dateIso,
                        reflectionText = payload.reflectionText,
                        updatedAtUtc = event.recordedAtUtc
                    )
                }

                is EventPayload.BodyMeasurementLogged -> {
                    bodyMeasurements[payload.measurementId] = BodyMeasurementRecord(
                        id = payload.measurementId,
                        dateIso = payload.dateIso,
                        weightKg = payload.weightKg?.takeIf { it > 0.0 },
                        heightCm = payload.heightCm?.takeIf { it > 0.0 },
                        recordedAtUtc = event.recordedAtUtc
                    )
                }

                is EventPayload.ComparableBenchmarkLogged -> {
                    benchmarks[payload.benchmarkId] = ComparableBenchmarkRecord(
                        id = payload.benchmarkId,
                        challengeId = payload.challengeId,
                        title = payload.title,
                        category = payload.category,
                        scoreValue = payload.scoreValue,
                        unitLabel = payload.unitLabel,
                        occurredAtUtc = event.occurredAtUtc,
                        zoneId = event.zoneId,
                        conditionNote = payload.conditionNote
                    )
                }

                is EventPayload.CharacterUnlocked -> Unit
            }
        }

        val totalsByChallenge = activities.values
            .filter { !it.isSuperseded && it.challengeId != null }
            .groupBy { it.challengeId!! }
            .mapValues { (_, list) -> list.sumOf { it.quantity } }

        val finalChallenges = challenges.values.map { ch ->
            val completed = totalsByChallenge[ch.id] ?: 0.0
            val nextStatus = if (ch.status == ChallengeStatus.ACTIVE && completed >= ch.targetQuantity) {
                ChallengeStatus.COMPLETED
            } else {
                ch.status
            }
            ch.copy(completedQuantity = completed, status = nextStatus)
        }

        return ProjectedState(
            challenges = finalChallenges,
            activities = activities.values.sortedByDescending { it.occurredAtUtc },
            recoveryCheckIns = checkIns.values.sortedByDescending { it.dateIso },
            dailyTargets = dailyTargets.values.sortedByDescending { it.dateIso },
            missionSettingsVersions = settingsVersions,
            restDays = restDays.values.sortedByDescending { it.dateIso },
            sorenessLogs = sorenessLogs.values.sortedByDescending { it.dateIso },
            bookReflections = bookReflections.values.sortedByDescending { it.dateIso },
            bodyMeasurements = bodyMeasurements.values.sortedByDescending { it.recordedAtUtc },
            benchmarks = benchmarks.values.sortedByDescending { it.occurredAtUtc }
        )
    }

    companion object {
        fun deriveEffectiveStartingTarget(challenge: Challenge): Double {
            challenge.startingTarget?.takeIf { it > 0.0 }?.let { return kotlin.math.ceil(it) }
            val start = runCatching { LocalDate.parse(challenge.startDateIso) }.getOrNull()
            val end = runCatching { LocalDate.parse(challenge.deadlineDateIso) }.getOrNull()
            val days = if (start != null && end != null) {
                TimezoneDateRange.inclusiveDaysBetween(start, end).coerceAtLeast(1L)
            } else {
                30L
            }
            return kotlin.math.ceil(challenge.targetQuantity / days.toDouble()).coerceAtLeast(1.0)
        }
    }
}
