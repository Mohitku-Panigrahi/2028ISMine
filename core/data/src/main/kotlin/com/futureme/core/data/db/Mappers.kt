package com.futureme.core.data.db

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.BodyMeasurementRecord
import com.futureme.core.model.BodyZone
import com.futureme.core.model.BookReflectionRecord
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeDifficulty
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.ComparableBenchmarkRecord
import com.futureme.core.model.DailyMissionTargetRecord
import com.futureme.core.model.EventEnvelope
import com.futureme.core.model.EventPayload
import com.futureme.core.model.EventSource
import com.futureme.core.model.EventType
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.MissionSettingsVersion
import com.futureme.core.model.MovementPattern
import com.futureme.core.model.MuscleGroup
import com.futureme.core.model.MuscleSorenessRecord
import com.futureme.core.model.QuestClassification
import com.futureme.core.model.RecoveryCheckIn
import com.futureme.core.model.ReminderRule
import com.futureme.core.model.ReminderTargetType
import com.futureme.core.model.RestDayRecord
import com.futureme.core.model.RestReason
import com.futureme.core.model.TimerSession
import com.futureme.core.model.TimerState
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

internal val dataJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

internal fun EventEntity.toDomain(): EventEnvelope = EventEnvelope(
    id = id,
    sequenceOrder = sequenceOrder,
    eventType = EventType.valueOf(eventType),
    occurredAtUtc = occurredAtUtc,
    recordedAtUtc = recordedAtUtc,
    zoneId = zoneId,
    source = EventSource.valueOf(source),
    supersedesEventId = supersedesEventId,
    payloadVersion = payloadVersion,
    payload = dataJson.decodeFromString<EventPayload>(payloadJson),
    note = note
)

internal fun EventEnvelope.toEntity(sequenceOverride: Long = sequenceOrder): EventEntity = EventEntity(
    id = id,
    sequenceOrder = sequenceOverride,
    eventType = eventType.name,
    occurredAtUtc = occurredAtUtc,
    recordedAtUtc = recordedAtUtc,
    zoneId = zoneId,
    source = source.name,
    supersedesEventId = supersedesEventId,
    payloadVersion = payloadVersion,
    payloadJson = dataJson.encodeToString<EventPayload>(payload),
    note = note
)

internal fun ChallengeEntity.toDomain(): Challenge = Challenge(
    id = id,
    title = title,
    description = description,
    category = ActivityCategory.valueOf(category),
    measurementType = MeasurementType.valueOf(measurementType),
    unitLabel = unitLabel,
    targetQuantity = targetQuantity,
    completedQuantity = completedQuantity,
    startDateIso = startDateIso,
    deadlineDateIso = deadlineDateIso,
    status = ChallengeStatus.valueOf(status),
    difficulty = ChallengeDifficulty.valueOf(difficulty),
    maxSafeDailyCap = maxSafeDailyCap,
    minimumViableQuantity = minimumViableQuantity,
    createdAtUtc = createdAtUtc,
    questClassification = runCatching { QuestClassification.valueOf(questClassification) }
        .getOrDefault(QuestClassification.MAIN_QUEST),
    startingTarget = startingTarget,
    legendTarget = legendTarget,
    legendLabel = legendLabel,
    countTodayEnabled = countTodayEnabled
)

internal fun Challenge.toEntity(): ChallengeEntity = ChallengeEntity(
    id = id,
    title = title,
    description = description,
    category = category.name,
    measurementType = measurementType.name,
    unitLabel = unitLabel,
    targetQuantity = targetQuantity,
    completedQuantity = completedQuantity,
    startDateIso = startDateIso,
    deadlineDateIso = deadlineDateIso,
    status = status.name,
    difficulty = difficulty.name,
    maxSafeDailyCap = maxSafeDailyCap,
    minimumViableQuantity = minimumViableQuantity,
    createdAtUtc = createdAtUtc,
    questClassification = questClassification.name,
    startingTarget = startingTarget,
    legendTarget = legendTarget,
    legendLabel = legendLabel,
    countTodayEnabled = countTodayEnabled
)

internal fun ActivityRecordEntity.toDomain(): ActivityRecord = ActivityRecord(
    id = id,
    sourceEventId = sourceEventId,
    challengeId = challengeId,
    title = title,
    category = ActivityCategory.valueOf(category),
    measurementType = MeasurementType.valueOf(measurementType),
    quantity = quantity,
    unitLabel = unitLabel,
    occurredAtUtc = occurredAtUtc,
    zoneId = zoneId,
    durationSeconds = durationSeconds,
    sets = sets,
    reps = reps,
    weightKg = weightKg,
    distanceMeters = distanceMeters,
    primaryMuscle = MuscleGroup.valueOf(primaryMuscle),
    secondaryMuscles = dataJson.decodeFromString<List<MuscleGroup>>(secondaryMusclesJson),
    movementPattern = MovementPattern.valueOf(movementPattern),
    rpe = rpe,
    source = EventSource.valueOf(source),
    isSuperseded = isSuperseded,
    externalRecordId = externalRecordId,
    externalSourcePackage = externalSourcePackage,
    note = note
)

internal fun ActivityRecord.toEntity(): ActivityRecordEntity = ActivityRecordEntity(
    id = id,
    sourceEventId = sourceEventId,
    challengeId = challengeId,
    title = title,
    category = category.name,
    measurementType = measurementType.name,
    quantity = quantity,
    unitLabel = unitLabel,
    occurredAtUtc = occurredAtUtc,
    zoneId = zoneId,
    durationSeconds = durationSeconds,
    sets = sets,
    reps = reps,
    weightKg = weightKg,
    distanceMeters = distanceMeters,
    primaryMuscle = primaryMuscle.name,
    secondaryMusclesJson = dataJson.encodeToString(secondaryMuscles),
    movementPattern = movementPattern.name,
    rpe = rpe,
    source = source.name,
    isSuperseded = isSuperseded,
    externalRecordId = externalRecordId,
    externalSourcePackage = externalSourcePackage,
    note = note
)

internal fun RecoveryCheckInEntity.toDomain(): RecoveryCheckIn = RecoveryCheckIn(
    dateIso = dateIso,
    soreness = soreness,
    fatigue = fatigue,
    energy = energy,
    sleepHours = sleepHours,
    recordedAtUtc = recordedAtUtc
)

internal fun RecoveryCheckIn.toEntity(): RecoveryCheckInEntity = RecoveryCheckInEntity(
    dateIso = dateIso,
    soreness = soreness,
    fatigue = fatigue,
    energy = energy,
    sleepHours = sleepHours,
    recordedAtUtc = recordedAtUtc
)

internal fun ActiveTimerEntity.toDomain(): TimerSession = TimerSession(
    id = id,
    challengeId = challengeId,
    title = title,
    category = ActivityCategory.valueOf(category),
    measurementType = MeasurementType.valueOf(measurementType),
    unitLabel = unitLabel,
    startedAtUtc = startedAtUtc,
    accumulatedPausedMs = accumulatedPausedMs,
    lastPausedAtUtc = lastPausedAtUtc,
    state = TimerState.valueOf(state),
    targetDurationSeconds = targetDurationSeconds,
    isIntenseSession = isIntenseSession
)

internal fun TimerSession.toEntity(): ActiveTimerEntity = ActiveTimerEntity(
    id = id,
    challengeId = challengeId,
    title = title,
    category = category.name,
    measurementType = measurementType.name,
    unitLabel = unitLabel,
    startedAtUtc = startedAtUtc,
    accumulatedPausedMs = accumulatedPausedMs,
    lastPausedAtUtc = lastPausedAtUtc,
    state = state.name,
    targetDurationSeconds = targetDurationSeconds,
    isIntenseSession = isIntenseSession
)

internal fun ReminderRuleEntity.toDomain(): ReminderRule = ReminderRule(
    id = id,
    targetType = ReminderTargetType.valueOf(targetType),
    title = title,
    message = message,
    enabled = enabled,
    triggerHour = triggerHour,
    triggerMinute = triggerMinute,
    quietStartMinute = quietStartMinute,
    quietEndMinute = quietEndMinute,
    minIntervalHours = minIntervalHours,
    lastTriggeredUtc = lastTriggeredUtc,
    snoozedUntilUtc = snoozedUntilUtc
)

internal fun ReminderRule.toEntity(): ReminderRuleEntity = ReminderRuleEntity(
    id = id,
    targetType = targetType.name,
    title = title,
    message = message,
    enabled = enabled,
    triggerHour = triggerHour,
    triggerMinute = triggerMinute,
    quietStartMinute = quietStartMinute,
    quietEndMinute = quietEndMinute,
    minIntervalHours = minIntervalHours,
    lastTriggeredUtc = lastTriggeredUtc,
    snoozedUntilUtc = snoozedUntilUtc
)

internal fun DailyMissionTargetEntity.toDomain(): DailyMissionTargetRecord = DailyMissionTargetRecord(
    dateIso = dateIso,
    challengeId = challengeId,
    rivalTarget = rivalTarget,
    settingsVersion = settingsVersion,
    lockedAtUtc = lockedAtUtc
)

internal fun DailyMissionTargetRecord.toEntity(): DailyMissionTargetEntity = DailyMissionTargetEntity(
    dateIso = dateIso,
    challengeId = challengeId,
    rivalTarget = rivalTarget,
    settingsVersion = settingsVersion,
    lockedAtUtc = lockedAtUtc
)

internal fun MissionSettingsVersionEntity.toDomain(): MissionSettingsVersion = MissionSettingsVersion(
    id = id,
    challengeId = challengeId,
    effectiveFromUtc = effectiveFromUtc,
    versionNumber = versionNumber,
    startingTarget = startingTarget,
    targetQuantity = targetQuantity,
    deadlineDateIso = deadlineDateIso,
    legendTarget = legendTarget,
    legendLabel = legendLabel,
    countTodayEnabled = countTodayEnabled
)

internal fun MissionSettingsVersion.toEntity(): MissionSettingsVersionEntity = MissionSettingsVersionEntity(
    id = id,
    challengeId = challengeId,
    effectiveFromUtc = effectiveFromUtc,
    versionNumber = versionNumber,
    startingTarget = startingTarget,
    targetQuantity = targetQuantity,
    deadlineDateIso = deadlineDateIso,
    legendTarget = legendTarget,
    legendLabel = legendLabel,
    countTodayEnabled = countTodayEnabled
)

internal fun RestDayRecordEntity.toDomain(): RestDayRecord = RestDayRecord(
    id = id,
    dateIso = dateIso,
    challengeId = challengeId,
    reason = runCatching { RestReason.valueOf(reason) }.getOrDefault(RestReason.PLANNED_REST),
    recordedAtUtc = recordedAtUtc,
    zoneId = zoneId,
    isValidOnDay = isValidOnDay,
    isBackdatedIllness = isBackdatedIllness
)

internal fun RestDayRecord.toEntity(): RestDayRecordEntity = RestDayRecordEntity(
    id = id,
    dateIso = dateIso,
    challengeId = challengeId,
    reason = reason.name,
    recordedAtUtc = recordedAtUtc,
    zoneId = zoneId,
    isValidOnDay = isValidOnDay,
    isBackdatedIllness = isBackdatedIllness
)

internal fun MuscleSorenessLogEntity.toDomain(): MuscleSorenessRecord = MuscleSorenessRecord(
    dateIso = dateIso,
    zoneScores = dataJson.decodeFromString<Map<BodyZone, Int>>(zoneScoresJson),
    hasSharpOrJointPain = hasSharpOrJointPain,
    hasSwelling = hasSwelling,
    hasDarkUrine = hasDarkUrine,
    recordedAtUtc = recordedAtUtc
)

internal fun MuscleSorenessRecord.toEntity(): MuscleSorenessLogEntity = MuscleSorenessLogEntity(
    dateIso = dateIso,
    zoneScoresJson = dataJson.encodeToString(zoneScores),
    hasSharpOrJointPain = hasSharpOrJointPain,
    hasSwelling = hasSwelling,
    hasDarkUrine = hasDarkUrine,
    recordedAtUtc = recordedAtUtc
)

internal fun BookReflectionEntity.toDomain(): BookReflectionRecord = BookReflectionRecord(
    dateIso = dateIso,
    reflectionText = reflectionText,
    updatedAtUtc = updatedAtUtc
)

internal fun BookReflectionRecord.toEntity(): BookReflectionEntity = BookReflectionEntity(
    dateIso = dateIso,
    reflectionText = reflectionText,
    updatedAtUtc = updatedAtUtc
)

internal fun BodyMeasurementEntity.toDomain(): BodyMeasurementRecord = BodyMeasurementRecord(
    id = id,
    dateIso = dateIso,
    weightKg = weightKg,
    heightCm = heightCm,
    recordedAtUtc = recordedAtUtc
)

internal fun BodyMeasurementRecord.toEntity(): BodyMeasurementEntity = BodyMeasurementEntity(
    id = id,
    dateIso = dateIso,
    weightKg = weightKg,
    heightCm = heightCm,
    recordedAtUtc = recordedAtUtc
)

internal fun ComparableBenchmarkEntity.toDomain(): ComparableBenchmarkRecord = ComparableBenchmarkRecord(
    id = id,
    challengeId = challengeId,
    title = title,
    category = ActivityCategory.valueOf(category),
    scoreValue = scoreValue,
    unitLabel = unitLabel,
    occurredAtUtc = occurredAtUtc,
    zoneId = zoneId,
    conditionNote = conditionNote
)

internal fun ComparableBenchmarkRecord.toEntity(): ComparableBenchmarkEntity = ComparableBenchmarkEntity(
    id = id,
    challengeId = challengeId,
    title = title,
    category = category.name,
    scoreValue = scoreValue,
    unitLabel = unitLabel,
    occurredAtUtc = occurredAtUtc,
    zoneId = zoneId,
    conditionNote = conditionNote
)
