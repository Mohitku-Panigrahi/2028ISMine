package com.futureme.app

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.futureme.core.data.health.HealthSyncWorker
import com.futureme.core.data.prefs.ThemeSetting
import com.futureme.core.data.prefs.UserPreferences
import com.futureme.core.data.prefs.UserPreferencesDataStore
import com.futureme.core.data.reminders.ReminderEvaluationWorker
import com.futureme.core.domain.ActivityRepository
import com.futureme.core.domain.BackupRepository
import com.futureme.core.domain.BodyAnatomyAnalyzer
import com.futureme.core.domain.ChallengeRepository
import com.futureme.core.domain.CharacterEvolutionEngine
import com.futureme.core.domain.EventRepository
import com.futureme.core.domain.ExerciseCatalog
import com.futureme.core.domain.HealthConnectPort
import com.futureme.core.domain.LadderWorkoutCalculator
import com.futureme.core.domain.MuscleBalanceAnalyzer
import com.futureme.core.domain.NextActionEngine
import com.futureme.core.domain.PersonalRecordCalculator
import com.futureme.core.domain.ProtocolCalculationSummary
import com.futureme.core.domain.RecoveryReadinessCalculator
import com.futureme.core.domain.RecoveryRepository
import com.futureme.core.domain.ReminderPolicyEvaluator
import com.futureme.core.domain.ReminderRepository
import com.futureme.core.domain.ReverseTargetCalculator
import com.futureme.core.domain.TechniqueRepository
import com.futureme.core.domain.TimerReconciler
import com.futureme.core.domain.TimerRepository
import com.futureme.core.domain.TimezoneDateRange
import com.futureme.core.domain.WarriorHudUseCase
import com.futureme.core.intelligence.IntelligenceOrchestrator
import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.BodyZone
import com.futureme.core.model.BodyZoneSummary
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeDifficulty
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.CharacterProfileState
import com.futureme.core.model.EventEnvelope
import com.futureme.core.model.EventPayload
import com.futureme.core.model.EventSource
import com.futureme.core.model.EventType
import com.futureme.core.model.HealthSdkAvailability
import com.futureme.core.model.IntelligenceSnapshot
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.MovementPattern
import com.futureme.core.model.MuscleBalanceSummary
import com.futureme.core.model.MuscleGroup
import com.futureme.core.model.NextActionRecommendation
import com.futureme.core.model.PersonaMode
import com.futureme.core.model.PersonaPreference
import com.futureme.core.model.PersonaVisualStyle
import com.futureme.core.model.PersonalRecord
import com.futureme.core.model.QuestClassification
import com.futureme.core.model.ReadinessAssessment
import com.futureme.core.model.ReconciledTimerState
import com.futureme.core.model.RecoveryCheckIn
import com.futureme.core.model.ReminderRule
import com.futureme.core.model.ReverseTargetAnalysis
import com.futureme.core.model.TechniqueItem
import com.futureme.core.model.TimerSession
import com.futureme.core.model.TimerState
import com.futureme.core.model.WarriorHudSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject

data class ChallengeWithAnalysis(
    val challenge: Challenge,
    val analysis: ReverseTargetAnalysis
)

data class FutureMeUiModel(
    val challenges: List<ChallengeWithAnalysis> = emptyList(),
    val timeline: List<ActivityRecord> = emptyList(),
    val activeTimer: ReconciledTimerState? = null,
    val nextAction: NextActionRecommendation? = null,
    val personalRecords: List<PersonalRecord> = emptyList(),
    val muscleBalance: MuscleBalanceSummary? = null,
    val bodyZoneSummaries: Map<BodyZone, BodyZoneSummary> = emptyMap(),
    val usableHistoryDays: Int = 0,
    val intelligenceSnapshot: IntelligenceSnapshot? = null,
    val isRestModeToday: Boolean = false,
    val activePersona: PersonaMode = PersonaMode.IDEAL_FUTURE_SELF,
    val characterProfile: CharacterProfileState? = null,
    val hudSummary: WarriorHudSummary? = null,
    val readinessAssessment: ReadinessAssessment? = null,
    val techniques: List<TechniqueItem> = emptyList(),
    val reminderRules: List<ReminderRule> = emptyList(),
    val eligibleReminderNudge: ReminderRule? = null,
    val healthSdkAvailability: HealthSdkAvailability = HealthSdkAvailability.UNAVAILABLE,
    val healthPermissionsGranted: Boolean = false,
    val eventCount: Int = 0,
    val preferences: UserPreferences = UserPreferences(),
    val statusBanner: String? = null
)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val eventRepository: EventRepository,
    challengeRepository: ChallengeRepository,
    activityRepository: ActivityRepository,
    recoveryRepository: RecoveryRepository,
    techniqueRepository: TechniqueRepository,
    private val reminderRepository: ReminderRepository,
    private val timerRepository: TimerRepository,
    private val backupRepository: BackupRepository,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val reverseTargetCalculator: ReverseTargetCalculator,
    private val timerReconciler: TimerReconciler,
    private val personalRecordCalculator: PersonalRecordCalculator,
    private val muscleBalanceAnalyzer: MuscleBalanceAnalyzer,
    private val nextActionEngine: NextActionEngine,
    private val characterEvolutionEngine: CharacterEvolutionEngine,
    private val healthConnectPort: HealthConnectPort,
    private val recoveryReadinessCalculator: RecoveryReadinessCalculator,
    private val reminderPolicyEvaluator: ReminderPolicyEvaluator,
    private val intelligenceOrchestrator: IntelligenceOrchestrator,
    private val warriorHudUseCase: WarriorHudUseCase,
    private val bodyAnatomyAnalyzer: BodyAnatomyAnalyzer,
    private val ladderWorkoutCalculator: LadderWorkoutCalculator
) : ViewModel() {

    private val statusBanner = MutableStateFlow<String?>(null)
    private val healthPermissionsGrantedFlow = MutableStateFlow(false)

    init {
        refreshHealthStatus()
        viewModelScope.launch {
            reminderRepository.ensureDefaultRulesExist()
        }
    }

    private val clockFlow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1_000L)
        }
    }

    private val baseDataFlow = combine(
        challengeRepository.observeChallenges(),
        activityRepository.observeUnifiedTimeline(),
        eventRepository.observeEvents(),
        preferencesDataStore.preferences,
        statusBanner
    ) { challenges, timeline, events, prefs, banner ->
        BaseDataTuple(challenges, timeline, events.size, prefs, banner)
    }

    private val extraDataFlow = combine(
        recoveryRepository.observeLatestCheckIn(),
        techniqueRepository.observeTechniques(),
        reminderRepository.observeReminderRules()
    ) { latestCheckIn, techniques, reminders ->
        ExtraDataTuple(latestCheckIn, techniques, reminders)
    }

    val uiState: StateFlow<FutureMeUiModel> = combine(
        baseDataFlow,
        extraDataFlow,
        timerRepository.observeActiveTimer(),
        clockFlow,
        healthPermissionsGrantedFlow
    ) { base, extra, timerSession, nowUtc, hcGranted ->
        val latestCheckIn = extra.latestCheckIn
        val techniques = extra.techniques
        val reminders = extra.reminderRules
        val today = LocalDate.now()
        val todayIso = today.toString()
        val isRestToday = base.preferences.restModeTodayDateIso == todayIso

        val usableDays = base.timeline
            .filter { !it.isSuperseded }
            .map { TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId) }
            .distinct()
            .size

        val challengeAnalyses = base.challenges.map { ch ->
            val cutoff = today.minusDays(13L)
            val trailingSum = base.timeline
                .filter {
                    !it.isSuperseded &&
                        it.challengeId == ch.id &&
                        !TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId).isBefore(cutoff)
                }
                .sumOf { it.quantity }
            val trailingAvg = if (usableDays >= 14 && trailingSum > 0.0) trailingSum / 14.0 else null
            ChallengeWithAnalysis(
                challenge = ch,
                analysis = reverseTargetCalculator.analyze(ch, asOfDate = today, trailing14DayAverage = trailingAvg)
            )
        }

        val reconciledTimer = timerSession?.let { timerReconciler.reconcile(it, nowUtc) }
        val nextAction = nextActionEngine.suggestNextAction(
            challenges = base.challenges,
            recentActivities = base.timeline,
            asOfDate = today,
            isRestMode = isRestToday,
            personaPreference = base.preferences.personaPreference
        )

        val activeContextCategory = when {
            reconciledTimer != null -> reconciledTimer.session.category
            nextAction != null -> base.challenges.firstOrNull { it.id == nextAction.challengeId }?.category
                ?: ActivityCategory.OTHER
            else -> ActivityCategory.OTHER
        }
        val isIntenseContext = when {
            reconciledTimer != null -> reconciledTimer.session.isIntenseSession
            nextAction != null -> nextAction.personaMode == PersonaMode.DARK_ALTER_EGO
            else -> false
        }
        val characterProfile = characterEvolutionEngine.evaluate(
            challenges = base.challenges,
            activities = base.timeline,
            usableHistoryDays = usableDays,
            activeCategory = activeContextCategory,
            isIntenseSession = isIntenseContext,
            isRestModeToday = isRestToday,
            personaPreference = base.preferences.personaPreference,
            visualStyle = base.preferences.personaVisualStyle,
            asOfDate = today
        )
        val activePersona = characterProfile.activePersona

        val readiness = recoveryReadinessCalculator.assess(
            activities = base.timeline,
            latestCheckIn = latestCheckIn,
            asOfDate = today,
            healthSleepHours = base.preferences.lastHealthSleepHours,
            healthAvgHeartRateBpm = base.preferences.lastHealthAvgHeartRateBpm
        )

        val muscleBalance = muscleBalanceAnalyzer.analyze(base.timeline, asOfDate = today, windowDays = 14)

        val bodyZoneSummaries = bodyAnatomyAnalyzer.analyzeAllZones(
            activities = base.timeline,
            latestCheckIn = latestCheckIn,
            techniques = techniques,
            asOfDate = today,
            nowUtc = nowUtc,
            healthSleepHours = base.preferences.lastHealthSleepHours,
            healthAvgHeartRateBpm = base.preferences.lastHealthAvgHeartRateBpm
        )

        val hudSummary = warriorHudUseCase.buildSummary(
            challenges = base.challenges,
            analysesById = challengeAnalyses.associate { it.challenge.id to it.analysis },
            activities = base.timeline,
            healthStepsToday = base.preferences.lastHealthStepsToday,
            readiness = readiness,
            isRestModeToday = isRestToday,
            asOfDate = today
        )

        val intelligenceSnapshot = intelligenceOrchestrator.buildSnapshot(
            challenges = base.challenges,
            activities = base.timeline,
            techniques = techniques,
            muscleBalance = muscleBalance,
            readiness = readiness,
            usableHistoryDays = usableDays,
            asOfDate = today,
            minHistoryDays = base.preferences.forecastMinDays
        )

        val eligibleReminder = reminderPolicyEvaluator.selectNextEligibleReminder(
            rules = reminders,
            nowUtc = nowUtc,
            zoneId = ZoneId.systemDefault().id,
            activeChallenges = base.challenges,
            activities = base.timeline,
            isRestModeToday = isRestToday
        )

        FutureMeUiModel(
            challenges = challengeAnalyses,
            timeline = base.timeline,
            activeTimer = reconciledTimer,
            nextAction = nextAction,
            personalRecords = personalRecordCalculator.computeRecords(base.timeline),
            muscleBalance = muscleBalance,
            bodyZoneSummaries = bodyZoneSummaries,
            usableHistoryDays = usableDays,
            intelligenceSnapshot = intelligenceSnapshot,
            isRestModeToday = isRestToday,
            activePersona = activePersona,
            characterProfile = characterProfile,
            hudSummary = hudSummary,
            readinessAssessment = readiness,
            techniques = techniques,
            reminderRules = reminders,
            eligibleReminderNudge = eligibleReminder,
            healthSdkAvailability = healthConnectPort.checkSdkAvailability(),
            healthPermissionsGranted = hcGranted,
            eventCount = base.eventCount,
            preferences = base.preferences,
            statusBanner = base.statusBanner
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FutureMeUiModel()
    )

    fun createChallenge(
        title: String,
        description: String,
        targetQuantity: Double,
        durationDays: Long,
        unitLabel: String,
        category: ActivityCategory,
        measurementType: MeasurementType,
        maxSafeDailyCap: Double?,
        questClassification: QuestClassification = QuestClassification.MAIN_QUEST
    ) {
        if (title.isBlank() || targetQuantity <= 0.0 || durationDays <= 0L) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val start = LocalDate.now()
            val deadline = start.plusDays(durationDays - 1L)
            eventRepository.appendEvent(
                EventEnvelope(
                    id = UUID.randomUUID().toString(),
                    eventType = EventType.CHALLENGE_CREATED,
                    occurredAtUtc = now,
                    recordedAtUtc = now,
                    zoneId = ZoneId.systemDefault().id,
                    source = EventSource.MANUAL,
                    payload = EventPayload.ChallengeCreated(
                        challengeId = UUID.randomUUID().toString(),
                        title = title.trim(),
                        description = description.trim(),
                        category = category,
                        measurementType = measurementType,
                        unitLabel = unitLabel.ifBlank { "units" },
                        targetQuantity = targetQuantity,
                        startDateIso = start.toString(),
                        deadlineDateIso = deadline.toString(),
                        difficulty = ChallengeDifficulty.MODERATE,
                        maxSafeDailyCap = maxSafeDailyCap?.takeIf { it > 0.0 },
                        questClassification = questClassification
                    )
                )
            )
            statusBanner.value = "Quest launched."
        }
    }

    fun updateChallengeTargetOrDeadline(
        challengeId: String,
        newTarget: Double?,
        newDeadlineIso: String?,
        newSafeCap: Double?
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            eventRepository.appendEvent(
                EventEnvelope(
                    id = UUID.randomUUID().toString(),
                    eventType = EventType.CHALLENGE_UPDATED,
                    occurredAtUtc = now,
                    recordedAtUtc = now,
                    zoneId = ZoneId.systemDefault().id,
                    source = EventSource.MANUAL,
                    payload = EventPayload.ChallengeUpdated(
                        challengeId = challengeId,
                        targetQuantity = newTarget?.takeIf { it > 0.0 },
                        deadlineDateIso = newDeadlineIso?.takeIf { it.isNotBlank() },
                        maxSafeDailyCap = newSafeCap?.takeIf { it > 0.0 }
                    )
                )
            )
            statusBanner.value = "Challenge updated."
        }
    }

    fun extendChallengeDeadlineByDays(challenge: Challenge, extraDays: Long) {
        val currentDeadline = runCatching { LocalDate.parse(challenge.deadlineDateIso) }.getOrNull() ?: return
        val newDeadline = currentDeadline.plusDays(extraDays).toString()
        updateChallengeTargetOrDeadline(
            challengeId = challenge.id,
            newTarget = null,
            newDeadlineIso = newDeadline,
            newSafeCap = null
        )
    }

    fun setChallengeStatus(challengeId: String, status: ChallengeStatus) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            eventRepository.appendEvent(
                EventEnvelope(
                    id = UUID.randomUUID().toString(),
                    eventType = EventType.CHALLENGE_STATUS_CHANGED,
                    occurredAtUtc = now,
                    recordedAtUtc = now,
                    zoneId = ZoneId.systemDefault().id,
                    source = EventSource.MANUAL,
                    payload = EventPayload.ChallengeStatusChanged(
                        challengeId = challengeId,
                        newStatus = status
                    )
                )
            )
            statusBanner.value = "Challenge marked ${status.name.lowercase()}."
        }
    }

    fun logActivity(
        challengeId: String?,
        title: String,
        quantity: Double,
        unitLabel: String,
        category: ActivityCategory,
        measurementType: MeasurementType,
        sets: Int? = null,
        reps: Int? = null,
        weightKg: Double? = null,
        durationSeconds: Long? = null,
        distanceMeters: Double? = null,
        primaryMuscle: MuscleGroup = MuscleGroup.NONE,
        secondaryMuscles: List<MuscleGroup> = emptyList(),
        movementPattern: MovementPattern = MovementPattern.NONE,
        rpe: Int? = null,
        daysAgoBackfill: Long = 0L,
        note: String? = null
    ) {
        if (title.isBlank() || quantity <= 0.0) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val zone = ZoneId.systemDefault()
            val safeBackfillDays = daysAgoBackfill.coerceIn(0L, 365L)
            val occurredAt = if (safeBackfillDays == 0L) {
                now
            } else {
                LocalDate.now(zone).minusDays(safeBackfillDays)
                    .atTime(12, 0)
                    .atZone(zone)
                    .toInstant()
                    .toEpochMilli()
            }
            val source = if (safeBackfillDays > 0L) EventSource.BACKFILL else EventSource.MANUAL
            eventRepository.appendEvent(
                EventEnvelope(
                    id = UUID.randomUUID().toString(),
                    eventType = EventType.ACTIVITY_LOGGED,
                    occurredAtUtc = occurredAt,
                    recordedAtUtc = now,
                    zoneId = zone.id,
                    source = source,
                    payload = EventPayload.ActivityLogged(
                        activityId = UUID.randomUUID().toString(),
                        challengeId = challengeId,
                        title = title.trim(),
                        category = category,
                        measurementType = measurementType,
                        quantity = quantity,
                        unitLabel = unitLabel.ifBlank { "units" },
                        durationSeconds = durationSeconds,
                        sets = sets,
                        reps = reps,
                        weightKg = weightKg,
                        distanceMeters = distanceMeters,
                        primaryMuscle = primaryMuscle,
                        secondaryMuscles = secondaryMuscles,
                        movementPattern = movementPattern,
                        rpe = rpe
                    ),
                    note = note?.takeIf { it.isNotBlank() }
                )
            )
            statusBanner.value = if (source == EventSource.BACKFILL) {
                "Backfilled log added."
            } else {
                "Activity recorded."
            }
        }
    }

    fun correctActivity(activityId: String, correctedQuantity: Double, reason: String?) {
        if (correctedQuantity <= 0.0) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            eventRepository.appendEvent(
                EventEnvelope(
                    id = UUID.randomUUID().toString(),
                    eventType = EventType.ACTIVITY_CORRECTED,
                    occurredAtUtc = now,
                    recordedAtUtc = now,
                    zoneId = ZoneId.systemDefault().id,
                    source = EventSource.MANUAL,
                    payload = EventPayload.ActivityCorrected(
                        activityId = activityId,
                        correctedQuantity = correctedQuantity,
                        reason = reason?.takeIf { it.isNotBlank() }
                    )
                )
            )
            statusBanner.value = "Correction event recorded."
        }
    }

    fun startTimer(
        challengeId: String?,
        title: String,
        category: ActivityCategory,
        isIntense: Boolean
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            timerRepository.upsertTimer(
                TimerSession(
                    id = UUID.randomUUID().toString(),
                    challengeId = challengeId,
                    title = title.trim(),
                    category = category,
                    measurementType = MeasurementType.TIME_MINUTES,
                    unitLabel = "min",
                    startedAtUtc = now,
                    state = TimerState.RUNNING,
                    isIntenseSession = isIntense
                )
            )
        }
    }

    fun pauseOrResumeTimer() {
        viewModelScope.launch {
            val current = timerRepository.getActiveTimer() ?: return@launch
            val now = System.currentTimeMillis()
            val updated = when (current.state) {
                TimerState.RUNNING -> timerReconciler.pause(current, now)
                TimerState.PAUSED -> timerReconciler.resume(current, now)
                TimerState.IDLE -> current
            }
            timerRepository.upsertTimer(updated)
        }
    }

    fun completeTimer(confirmedDurationMinutes: Double? = null) {
        viewModelScope.launch {
            val current = timerRepository.getActiveTimer() ?: return@launch
            val now = System.currentTimeMillis()
            val reconciled = timerReconciler.reconcile(current, now)
            val durationSec = confirmedDurationMinutes?.let { (it * 60.0).toLong().coerceAtLeast(1L) }
                ?: reconciled.elapsedSeconds.coerceAtLeast(1L)
            val loggedMinutes = confirmedDurationMinutes
                ?: (reconciled.elapsedSeconds / 60.0).coerceAtLeast(1.0)

            eventRepository.appendEvent(
                EventEnvelope(
                    id = UUID.randomUUID().toString(),
                    eventType = EventType.ACTIVITY_LOGGED,
                    occurredAtUtc = current.startedAtUtc,
                    recordedAtUtc = now,
                    zoneId = ZoneId.systemDefault().id,
                    source = EventSource.TIMER,
                    payload = EventPayload.ActivityLogged(
                        activityId = UUID.randomUUID().toString(),
                        challengeId = current.challengeId,
                        title = current.title,
                        category = current.category,
                        measurementType = MeasurementType.TIME_MINUTES,
                        quantity = kotlin.math.round(loggedMinutes * 10.0) / 10.0,
                        unitLabel = "min",
                        durationSeconds = durationSec
                    )
                )
            )
            timerRepository.clearActiveTimer()
            statusBanner.value = "Timed session saved."
        }
    }

    fun discardTimer() {
        viewModelScope.launch {
            timerRepository.clearActiveTimer()
            statusBanner.value = "Timer discarded."
        }
    }

    fun toggleRestModeToday() {
        viewModelScope.launch {
            val todayIso = LocalDate.now().toString()
            val next = if (uiState.value.isRestModeToday) null else todayIso
            preferencesDataStore.setRestModeDate(next)
            statusBanner.value = if (next != null) {
                "Rest Mode active for today."
            } else {
                "Resumed normal mode."
            }
        }
    }

    fun logRecoveryCheckIn(
        soreness: Int,
        fatigue: Int,
        energy: Int,
        sleepHours: Double?
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val zone = ZoneId.systemDefault()
            val todayIso = LocalDate.now(zone).toString()
            eventRepository.appendEvent(
                EventEnvelope(
                    id = UUID.randomUUID().toString(),
                    eventType = EventType.RECOVERY_CHECKIN_LOGGED,
                    occurredAtUtc = now,
                    recordedAtUtc = now,
                    zoneId = zone.id,
                    source = EventSource.MANUAL,
                    payload = EventPayload.RecoveryCheckInLogged(
                        dateIso = todayIso,
                        soreness = soreness.coerceIn(1, 5),
                        fatigue = fatigue.coerceIn(1, 5),
                        energy = energy.coerceIn(1, 5),
                        sleepHours = sleepHours?.takeIf { it in 0.0..24.0 }
                    )
                )
            )
            statusBanner.value = "Recovery check-in recorded."
        }
    }

    fun setTheme(theme: ThemeSetting) {
        viewModelScope.launch { preferencesDataStore.setTheme(theme) }
    }

    fun setReducedMotion(enabled: Boolean) {
        viewModelScope.launch { preferencesDataStore.setReducedMotionOverride(enabled) }
    }

    fun setPersonaPreference(preference: PersonaPreference) {
        viewModelScope.launch { preferencesDataStore.setPersonaPreference(preference) }
    }

    fun setPersonaVisualStyle(style: PersonaVisualStyle) {
        viewModelScope.launch { preferencesDataStore.setPersonaVisualStyle(style) }
    }

    fun setUsePersonalPortraitInHero(enabled: Boolean) {
        viewModelScope.launch { preferencesDataStore.setUsePersonalPortraitInHero(enabled) }
    }

    fun setGamificationHudEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesDataStore.setGamificationHudEnabled(enabled) }
    }

    fun setDailyStepGoal(goal: Long) {
        viewModelScope.launch { preferencesDataStore.setDailyStepGoal(goal) }
    }

    fun setForecastMinDays(days: Int) {
        viewModelScope.launch { preferencesDataStore.setForecastMinDays(days) }
    }

    fun quickStepChallenge(challenge: Challenge, delta: Double) {
        if (delta <= 0.0) return
        val matched = ExerciseCatalog.matchExercise(challenge.title, challenge.category)
        val defaultMuscle = when {
            matched != null -> matched.primaryZones.firstOrNull()?.toLegacyMuscleGroup() ?: MuscleGroup.UNCLASSIFIED
            challenge.category == ActivityCategory.STRENGTH -> MuscleGroup.UNCLASSIFIED
            else -> MuscleGroup.NONE
        }
        val secondaryMuscles = matched?.secondaryZones?.map { it.toLegacyMuscleGroup() }?.distinct().orEmpty()
        val titleLower = challenge.title.lowercase()
        val defaultPattern = when (challenge.category) {
            ActivityCategory.STRENGTH -> when {
                "push" in titleLower || "dip" in titleLower || "press" in titleLower -> MovementPattern.PUSH
                "pull" in titleLower || "row" in titleLower || "chin" in titleLower -> MovementPattern.PULL
                "squat" in titleLower || "lunge" in titleLower -> MovementPattern.SQUAT
                "hinge" in titleLower || "deadlift" in titleLower -> MovementPattern.HINGE
                else -> MovementPattern.NONE
            }
            ActivityCategory.WALKING_CARDIO -> MovementPattern.LOCOMOTION
            ActivityCategory.MOBILITY_FLEXIBILITY -> MovementPattern.MOBILITY
            ActivityCategory.DSA_CODING, ActivityCategory.COGNITIVE_CHESS -> MovementPattern.COGNITIVE
            else -> MovementPattern.NONE
        }
        logActivity(
            challengeId = challenge.id,
            title = challenge.title,
            quantity = delta,
            unitLabel = challenge.unitLabel,
            category = challenge.category,
            measurementType = challenge.measurementType,
            primaryMuscle = defaultMuscle,
            secondaryMuscles = secondaryMuscles,
            movementPattern = defaultPattern
        )
    }

    fun refreshHealthStatus() {
        viewModelScope.launch {
            healthPermissionsGrantedFlow.value = healthConnectPort.hasReadPermissions()
        }
    }

    fun onHealthPermissionsResult(context: Context, granted: Boolean) {
        viewModelScope.launch {
            healthPermissionsGrantedFlow.value = granted
            preferencesDataStore.setHealthConnectEnabled(granted)
            if (granted) {
                HealthSyncWorker.schedulePeriodic(context)
                syncHealthNow()
            } else {
                HealthSyncWorker.cancel(context)
                statusBanner.value = "Health Connect denied — manual logging remains active."
            }
        }
    }

    fun logProtocolSession(
        technique: TechniqueItem,
        summary: ProtocolCalculationSummary,
        roundsCompleted: Int
    ) {
        if (summary.grandTotalReps <= 0) return
        val primaryZone = technique.targetBodyZones.firstOrNull()
        val primaryMuscle = primaryZone?.toLegacyMuscleGroup() ?: MuscleGroup.FULL_BODY
        val secondaryMuscles = technique.targetBodyZones.drop(1).map { it.toLegacyMuscleGroup() }.distinct()
        val linkedChallenge = uiState.value.challenges
            .firstOrNull {
                it.challenge.status == ChallengeStatus.ACTIVE &&
                    it.challenge.category == technique.category
            }?.challenge
        val breakdown = summary.totalRepsByExercise.entries.joinToString(" + ") { "${it.value} ${it.key}" }
        logActivity(
            challengeId = linkedChallenge?.id,
            title = "${technique.title} ($roundsCompleted rounds)",
            quantity = summary.grandTotalReps.toDouble(),
            unitLabel = "reps",
            category = technique.category,
            measurementType = MeasurementType.REPETITIONS,
            sets = roundsCompleted,
            primaryMuscle = primaryMuscle,
            secondaryMuscles = secondaryMuscles,
            movementPattern = if (technique.category == ActivityCategory.MOBILITY_FLEXIBILITY) {
                MovementPattern.MOBILITY
            } else {
                MovementPattern.PUSH
            },
            note = breakdown
        )
    }

    private fun BodyZone.toLegacyMuscleGroup(): MuscleGroup = when (this) {
        BodyZone.CHEST -> MuscleGroup.CHEST
        BodyZone.SHOULDERS -> MuscleGroup.SHOULDERS
        BodyZone.BICEPS, BodyZone.TRICEPS, BodyZone.FOREARMS -> MuscleGroup.ARMS
        BodyZone.ABS -> MuscleGroup.CORE
        BodyZone.UPPER_BACK, BodyZone.LOWER_BACK -> MuscleGroup.BACK
        BodyZone.GLUTES, BodyZone.QUADRICEPS, BodyZone.HAMSTRINGS, BodyZone.CALVES -> MuscleGroup.LEGS
    }

    fun syncHealthNow() {
        viewModelScope.launch {
            val res = healthConnectPort.syncIncremental()
            res.fold(
                onSuccess = { snap ->
                    healthPermissionsGrantedFlow.value = snap.permissionGranted
                    statusBanner.value = if (snap.permissionGranted) {
                        val extra = buildList {
                            snap.todayDistanceMeters?.let { add("${String.format("%.2f", it / 1000.0)} km") }
                            snap.todayActiveCaloriesKcal?.let { add("${it.toInt()} kcal") }
                        }.joinToString(" · ")
                        "Synced Health Connect (${snap.todaySteps ?: 0} steps, ${snap.importedWorkoutsCount} workouts" +
                            (if (extra.isNotBlank()) ", $extra" else "") + ")."
                    } else {
                        "Health Connect permission not granted."
                    }
                },
                onFailure = { err ->
                    statusBanner.value = "Health Connect sync unavailable: ${err.message ?: "error"}"
                }
            )
        }
    }

    fun disconnectHealthConnect(context: Context) {
        viewModelScope.launch {
            preferencesDataStore.setHealthConnectEnabled(false)
            HealthSyncWorker.cancel(context)
            statusBanner.value = "Automatic Health Connect sync paused."
        }
    }

    fun exportBackup(onReady: (String) -> Unit) {
        viewModelScope.launch {
            onReady(backupRepository.exportAllAsJson())
        }
    }

    fun importBackup(rawJson: String) {
        viewModelScope.launch {
            val res = backupRepository.importFromJson(rawJson)
            statusBanner.value = res.fold(
                onSuccess = { count -> "Restored $count events safely." },
                onFailure = { err -> "Import rejected: ${err.message ?: "invalid format"}" }
            )
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            timerRepository.clearActiveTimer()
            eventRepository.clearAllLocalData()
            statusBanner.value = "All local records cleared."
        }
    }

    fun dismissBanner() {
        statusBanner.value = null
    }

    fun toggleReminder(context: Context, rule: ReminderRule, enabled: Boolean) {
        viewModelScope.launch {
            reminderRepository.upsertRule(rule.copy(enabled = enabled))
            val updatedRules = reminderRepository.getReminderRules()
            if (updatedRules.any { it.enabled }) {
                ReminderEvaluationWorker.schedulePeriodic(context)
            } else {
                ReminderEvaluationWorker.cancel(context)
            }
        }
    }

    fun snoozeReminder(rule: ReminderRule, hours: Long = 24L) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            reminderRepository.upsertRule(rule.copy(snoozedUntilUtc = now + hours * 3_600_000L))
            statusBanner.value = "Reminder snoozed for ${hours}h."
        }
    }

    fun dismissReminder(rule: ReminderRule) {
        viewModelScope.launch {
            reminderRepository.upsertRule(rule.copy(lastTriggeredUtc = System.currentTimeMillis()))
        }
    }

    private data class BaseDataTuple(
        val challenges: List<Challenge>,
        val timeline: List<ActivityRecord>,
        val eventCount: Int,
        val preferences: UserPreferences,
        val statusBanner: String?
    )

    private data class ExtraDataTuple(
        val latestCheckIn: RecoveryCheckIn?,
        val techniques: List<TechniqueItem>,
        val reminderRules: List<ReminderRule>
    )
}
