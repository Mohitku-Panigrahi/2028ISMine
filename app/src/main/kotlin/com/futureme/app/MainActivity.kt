package com.futureme.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.futureme.app.ui.AotAdaptiveBackdropHost
import com.futureme.app.ui.AotCommandHudScreen
import com.futureme.app.ui.BodyForgeScreen
import com.futureme.app.ui.BodyMeasurementDialog
import com.futureme.app.ui.ChallengesScreen
import com.futureme.app.ui.CharacterArtworkMapper
import com.futureme.app.ui.CreateChallengeDialog
import com.futureme.app.ui.DailyBriefingOverlay
import com.futureme.app.ui.EditChallengeDialog
import com.futureme.app.ui.EvolutionSubTab
import com.futureme.app.ui.FirstLaunchFlowScreen
import com.futureme.app.ui.MorningSorenessDialog
import com.futureme.app.ui.ProfileAndPrivacyScreen
import com.futureme.app.ui.ProgressScreen
import com.futureme.app.ui.QuickLogDialog
import com.futureme.app.ui.RecordBenchmarkDialog
import com.futureme.app.ui.RecoveryCheckInDialog
import com.futureme.app.ui.TodayOverviewScreen
import com.futureme.app.ui.UpgradeSetupSheetScreen
import com.futureme.app.ui.resolveAotWorldState
import com.futureme.core.ui.theme.AotColors
import com.futureme.core.data.prefs.ThemeSetting
import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.ExerciseDefinition
import com.futureme.core.model.LaunchGateState
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.PersonaMode
import com.futureme.core.model.RestReason
import com.futureme.core.model.TechniqueItem
import com.futureme.core.ui.components.AotLoadingSkeletonFeed
import com.futureme.core.ui.components.MomentumShieldPill
import com.futureme.core.ui.components.OdmBladeProgressBar
import com.futureme.core.ui.components.RitualBannerEvent
import com.futureme.core.ui.components.RitualCelebrationBanner
import com.futureme.core.ui.components.SquarePixelBackdrop
import com.futureme.core.ui.components.SurveyRankBadge
import com.futureme.core.ui.components.SurveyRankTier
import com.futureme.core.ui.theme.FutureMeColors
import com.futureme.core.ui.theme.FutureMeTheme
import com.futureme.core.ui.theme.LocalReducedMotion
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class DrawerDestination(val label: String, val icon: ImageVector) {
    ARENA("Arena", Icons.Outlined.Bolt),
    MISSIONS("Missions", Icons.Outlined.CheckCircle),
    EVOLUTION("Evolution", Icons.Outlined.Insights),
    BODY_TRAINING("Body & Training", Icons.Outlined.FitnessCenter)
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = hiltViewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = when (state.preferences.themeSetting) {
                ThemeSetting.DARK -> true
                ThemeSetting.LIGHT -> false
                ThemeSetting.SYSTEM -> isSystemInDarkTheme()
            }
            FutureMeTheme(
                darkTheme = darkTheme,
                reducedMotionOverride = state.preferences.reducedMotionOverride
            ) {
                FutureMeShell(state = state, viewModel = viewModel)
            }
        }
    }
}

@Composable
fun FutureMeShell(
    state: FutureMeUiModel,
    viewModel: MainViewModel
) {
    var selectedDestination by remember { mutableStateOf(DrawerDestination.ARENA) }
    var showIdentitySettings by remember { mutableStateOf(false) }
    var evolutionSubTab by remember { mutableStateOf(EvolutionSubTab.OVERVIEW) }
    var showCreateChallenge by remember { mutableStateOf(false) }
    var prefillTechnique by remember { mutableStateOf<TechniqueItem?>(null) }
    var showQuickLog by remember { mutableStateOf(false) }
    var quickLogPreselect by remember { mutableStateOf<Challenge?>(null) }
    var quickLogExercisePreselect by remember { mutableStateOf<ExerciseDefinition?>(null) }
    var quickLogDaysAgo by remember { mutableStateOf(0L) }
    var showRecoveryCheckIn by remember { mutableStateOf(false) }
    var showMorningSoreness by remember { mutableStateOf(false) }
    var showBodyMeasurement by remember { mutableStateOf(false) }
    var showRecordBenchmark by remember { mutableStateOf(false) }
    var benchmarkPreselect by remember { mutableStateOf<Challenge?>(null) }
    var editingChallenge by remember { mutableStateOf<Challenge?>(null) }

    when (state.launchGateState) {
        LaunchGateState.FIRST_LAUNCH -> {
            FirstLaunchFlowScreen(
                initialPersona = state.preferences.personaPreference,
                onCompleteFirstLaunch = viewModel::completeFirstLaunchSetup
            )
            return
        }

        LaunchGateState.UPGRADE_SETUP -> {
            UpgradeSetupSheetScreen(
                initialPersona = state.preferences.personaPreference,
                existingChallenges = state.challenges,
                onCompleteUpgrade = viewModel::completeUpgradeSetup
            )
            return
        }

        LaunchGateState.DAILY_BRIEFING -> {
            val briefing = state.dailyBriefing
            if (briefing != null) {
                DailyBriefingOverlay(
                    briefing = briefing,
                    onContinueToArena = {
                        viewModel.dismissDailyBriefing()
                        selectedDestination = DrawerDestination.ARENA
                    },
                    onCreateMissionFromEmpty = {
                        viewModel.dismissDailyBriefing()
                        selectedDestination = DrawerDestination.MISSIONS
                        prefillTechnique = null
                        showCreateChallenge = true
                    },
                    onSkip = { viewModel.dismissDailyBriefing() }
                )
                return
            }
        }

        LaunchGateState.READY -> Unit
    }

    FutureMeMainLayout(
        state = state,
        selectedDestination = selectedDestination,
        showIdentitySettings = showIdentitySettings,
        evolutionSubTab = evolutionSubTab,
        onSelectDestination = { dest ->
            selectedDestination = dest
            showIdentitySettings = false
        },
        onOpenIdentitySettings = { showIdentitySettings = true },
        onCloseIdentitySettings = { showIdentitySettings = false },
        onSelectEvolutionSubTab = { evolutionSubTab = it },
        onDismissBanner = viewModel::dismissBanner,
        onOpenCreateChallenge = { tech ->
            prefillTechnique = tech
            showCreateChallenge = true
        },
        onOpenQuickLog = { ch, ex ->
            quickLogPreselect = ch
            quickLogExercisePreselect = ex
            quickLogDaysAgo = 0L
            showQuickLog = true
        },
        onOpenQuickLogForDaysAgo = { daysAgo ->
            quickLogPreselect = null
            quickLogExercisePreselect = null
            quickLogDaysAgo = daysAgo
            showQuickLog = true
        },
        onAcceptNextAction = {
            val next = state.nextAction
            if (next != null) {
                val linked = state.challenges.firstOrNull { it.challenge.id == next.challengeId }?.challenge
                viewModel.logActivity(
                    challengeId = next.challengeId,
                    title = next.title,
                    quantity = next.suggestedQuantity,
                    unitLabel = next.unitLabel,
                    category = linked?.category ?: ActivityCategory.MOBILITY_FLEXIBILITY,
                    measurementType = linked?.measurementType ?: MeasurementType.TIME_MINUTES
                )
            }
        },
        onToggleRestMode = viewModel::toggleRestModeToday,
        onOpenRecoveryCheckIn = { showRecoveryCheckIn = true },
        onQuickStepChallenge = viewModel::quickStepChallenge,
        onStepDownChallenge = viewModel::stepDownChallenge,
        onDeleteChallenge = { ch -> viewModel.deleteChallenge(ch.id) },
        onQuickCreatePresetMission = { t, target, days, unit, cat, meas ->
            viewModel.createChallenge(
                title = t,
                description = "Personal Mission",
                targetQuantity = target,
                durationDays = days,
                unitLabel = unit,
                category = cat,
                measurementType = meas,
                maxSafeDailyCap = null
            )
        },
        onActivateCountToday = viewModel::activateCountToday,
        onMarkMissionRestToday = { chId -> viewModel.markRestDay(chId, RestReason.PLANNED_REST) },
        onSnoozeReminder = viewModel::snoozeReminder,
        onDismissReminder = viewModel::dismissReminder,
        onExtendDeadline7d = { ch -> viewModel.extendChallengeDeadlineByDays(ch, 7L) },
        onTogglePause = { ch ->
            val nextStatus = if (ch.status == ChallengeStatus.PAUSED) ChallengeStatus.ACTIVE else ChallengeStatus.PAUSED
            viewModel.setChallengeStatus(ch.id, nextStatus)
        },
        onArchive = { ch -> viewModel.setChallengeStatus(ch.id, ChallengeStatus.ABANDONED) },
        onEditChallenge = { ch -> editingChallenge = ch },
        onLogProtocolSession = viewModel::logProtocolSession,
        onStartProtocolTimer = { tech ->
            viewModel.startTimer(
                challengeId = null,
                title = tech.title,
                category = tech.category,
                isIntense = tech.category == ActivityCategory.STRENGTH
            )
            selectedDestination = DrawerDestination.EVOLUTION
            evolutionSubTab = EvolutionSubTab.BOOK_AND_BATTLE_LOG
            showIdentitySettings = false
        },
        onStartTimer = viewModel::startTimer,
        onPauseResumeTimer = viewModel::pauseOrResumeTimer,
        onCompleteTimer = viewModel::completeTimer,
        onDiscardTimer = viewModel::discardTimer,
        onCorrectActivity = { rec, qty, reason -> viewModel.correctActivity(rec.id, qty, reason) },
        onOpenSorenessCheckIn = { showMorningSoreness = true },
        onConfirmSorenessRest = viewModel::confirmSorenessRestForMissions,
        onOpenBodyMeasurement = { showBodyMeasurement = true },
        onOpenRecordBenchmark = { ch ->
            benchmarkPreselect = ch
            showRecordBenchmark = true
        },
        onSaveBookReflection = viewModel::saveBookReflection,
        onLogIntegrity = { level ->
            val inverted = (6 - level).coerceIn(1, 5)
            viewModel.logRecoveryCheckIn(
                soreness = inverted,
                fatigue = inverted,
                energy = level.coerceIn(1, 5),
                sleepHours = null
            )
        },
        identitySettingsContent = { innerModifier ->
            ProfileAndPrivacyScreen(
                modifier = innerModifier,
                state = state,
                viewModel = viewModel
            )
        }
    )

    if (showCreateChallenge) {
        CreateChallengeDialog(
            prefill = prefillTechnique,
            onDismiss = { showCreateChallenge = false; prefillTechnique = null },
            onCreate = { title, desc, target, days, unit, cat, meas, cap, questClass ->
                viewModel.createChallenge(
                    title = title,
                    description = desc,
                    targetQuantity = target,
                    durationDays = days,
                    unitLabel = unit,
                    category = cat,
                    measurementType = meas,
                    maxSafeDailyCap = cap,
                    questClassification = questClass
                )
                showCreateChallenge = false
                prefillTechnique = null
            }
        )
    }

    if (showRecoveryCheckIn) {
        RecoveryCheckInDialog(
            onDismiss = { showRecoveryCheckIn = false },
            onSave = { soreness, fatigue, energy, sleepHours ->
                viewModel.logRecoveryCheckIn(soreness, fatigue, energy, sleepHours)
                showRecoveryCheckIn = false
            }
        )
    }

    editingChallenge?.let { ch ->
        EditChallengeDialog(
            challenge = ch,
            onDismiss = { editingChallenge = null },
            onSave = { target, deadline, cap, startingTarget ->
                viewModel.updateChallengeTargetOrDeadline(
                    challengeId = ch.id,
                    newTarget = target,
                    newDeadlineIso = deadline,
                    newSafeCap = cap,
                    startingTarget = startingTarget
                )
                editingChallenge = null
            },
            onDelete = {
                viewModel.deleteChallenge(ch.id)
                editingChallenge = null
            }
        )
    }

    if (showQuickLog) {
        QuickLogDialog(
            challenges = state.challenges.map { it.challenge }.filter { it.status != ChallengeStatus.DELETED },
            preselectedChallenge = quickLogPreselect,
            preselectedExercise = quickLogExercisePreselect,
            initialDaysAgo = quickLogDaysAgo,
            onDismiss = {
                showQuickLog = false
                quickLogPreselect = null
                quickLogExercisePreselect = null
                quickLogDaysAgo = 0L
            },
            onLog = { challengeId, title, qty, unit, cat, meas, sets, reps, weightKg, muscle, secondary, pattern, daysAgo ->
                viewModel.logActivity(
                    challengeId = challengeId,
                    title = title,
                    quantity = qty,
                    unitLabel = unit,
                    category = cat,
                    measurementType = meas,
                    sets = sets,
                    reps = reps,
                    weightKg = weightKg,
                    primaryMuscle = muscle,
                    secondaryMuscles = secondary,
                    movementPattern = pattern,
                    daysAgoBackfill = daysAgo
                )
                showQuickLog = false
                quickLogPreselect = null
                quickLogExercisePreselect = null
                quickLogDaysAgo = 0L
            }
        )
    }

    if (showMorningSoreness) {
        MorningSorenessDialog(
            initialWorkedZones = state.workedAndSoreSummary?.workedZonesRecently.orEmpty(),
            onDismiss = { showMorningSoreness = false },
            onSave = { scores, sharp, swell, darkUrine ->
                viewModel.logMorningSoreness(scores, sharp, swell, darkUrine)
                showMorningSoreness = false
            }
        )
    }

    if (showBodyMeasurement) {
        BodyMeasurementDialog(
            currentWeightKg = state.bodyStatsSummary?.latestWeightKg,
            currentHeightCm = state.bodyStatsSummary?.latestHeightCm,
            onDismiss = { showBodyMeasurement = false },
            onSave = { w, h ->
                viewModel.logBodyMeasurement(w, h)
                showBodyMeasurement = false
            }
        )
    }

    if (showRecordBenchmark) {
        RecordBenchmarkDialog(
            challenges = state.challenges.map { it.challenge }.filter { it.status == ChallengeStatus.ACTIVE },
            preselectedChallenge = benchmarkPreselect,
            onDismiss = {
                showRecordBenchmark = false
                benchmarkPreselect = null
            },
            onSave = { chId, title, cat, score, unit, cond ->
                viewModel.recordComparableBenchmark(chId, title, cat, score, unit, cond)
                showRecordBenchmark = false
                benchmarkPreselect = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FutureMeMainLayout(
    state: FutureMeUiModel,
    selectedDestination: DrawerDestination,
    showIdentitySettings: Boolean,
    evolutionSubTab: EvolutionSubTab,
    onSelectDestination: (DrawerDestination) -> Unit,
    onOpenIdentitySettings: () -> Unit,
    onCloseIdentitySettings: () -> Unit,
    onSelectEvolutionSubTab: (EvolutionSubTab) -> Unit,
    onDismissBanner: () -> Unit = {},
    onOpenCreateChallenge: (TechniqueItem?) -> Unit = {},
    onOpenQuickLog: (Challenge?, ExerciseDefinition?) -> Unit = { _, _ -> },
    onOpenQuickLogForDaysAgo: (Long) -> Unit = {},
    onAcceptNextAction: () -> Unit = {},
    onToggleRestMode: () -> Unit = {},
    onOpenRecoveryCheckIn: () -> Unit = {},
    onQuickStepChallenge: (Challenge, Double) -> Unit = { _, _ -> },
    onStepDownChallenge: (Challenge, Double) -> Unit = { _, _ -> },
    onDeleteChallenge: (Challenge) -> Unit = {},
    onQuickCreatePresetMission: (String, Double, Long, String, ActivityCategory, MeasurementType) -> Unit = { _, _, _, _, _, _ -> },
    onActivateCountToday: (String) -> Unit = {},
    onMarkMissionRestToday: (String) -> Unit = {},
    onSnoozeReminder: (com.futureme.core.model.ReminderRule) -> Unit = {},
    onDismissReminder: (com.futureme.core.model.ReminderRule) -> Unit = {},
    onExtendDeadline7d: (Challenge) -> Unit = {},
    onTogglePause: (Challenge) -> Unit = {},
    onArchive: (Challenge) -> Unit = {},
    onEditChallenge: (Challenge) -> Unit = {},
    onLogProtocolSession: (TechniqueItem, com.futureme.core.domain.ProtocolCalculationSummary, Int) -> Unit = { _, _, _ -> },
    onStartProtocolTimer: (TechniqueItem) -> Unit = {},
    onStartTimer: (String?, String, ActivityCategory, Boolean) -> Unit = { _, _, _, _ -> },
    onPauseResumeTimer: () -> Unit = {},
    onCompleteTimer: (Double?) -> Unit = {},
    onDiscardTimer: () -> Unit = {},
    onCorrectActivity: (ActivityRecord, Double, String?) -> Unit = { _, _, _ -> },
    onOpenSorenessCheckIn: () -> Unit = {},
    onConfirmSorenessRest: (List<String>) -> Unit = {},
    onOpenBodyMeasurement: () -> Unit = {},
    onOpenRecordBenchmark: (Challenge?) -> Unit = {},
    onSaveBookReflection: (String, String) -> Unit = { _, _ -> },
    onLogIntegrity: (Int) -> Unit = {},
    identitySettingsContent: @Composable (Modifier) -> Unit
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showFabActionSheet by remember { mutableStateOf(false) }
    var aotFlareKey by remember { mutableIntStateOf(0) }
    var aotSurgeKey by remember { mutableIntStateOf(0) }
    var aotFlareColor by remember { mutableStateOf(AotColors.GreenFlare) }
    var activeRitual by remember { mutableStateOf<RitualBannerEvent?>(null) }
    val reducedMotion = LocalReducedMotion.current
    var showAwakeningVeil by remember(state.preferences.aotSurveyHudEnabled, reducedMotion) {
        mutableStateOf(state.preferences.aotSurveyHudEnabled && !reducedMotion)
    }
    val snackbarHostState = remember { SnackbarHostState() }

    val awakeningProgress = remember { Animatable(0f) }

    LaunchedEffect(showAwakeningVeil) {
        if (showAwakeningVeil) {
            awakeningProgress.snapTo(0f)
            awakeningProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing)
            )
            delay(80L)
            showAwakeningVeil = false
        }
    }

    LaunchedEffect(activeRitual?.id) {
        if (activeRitual != null) {
            delay(2600L)
            activeRitual = null
        }
    }

    BackHandler(enabled = showIdentitySettings || drawerState.isOpen) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else if (showIdentitySettings) {
            onCloseIdentitySettings()
        }
    }

    LaunchedEffect(state.statusBanner) {
        val msg = state.statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onDismissBanner()
        }
    }

    val aotEnabled = state.preferences.aotSurveyHudEnabled
    val backdropAccent = when {
        aotEnabled -> AotColors.GoldFlare
        state.activePersona == PersonaMode.DARK_ALTER_EGO -> FutureMeColors.DarkCrimson
        else -> FutureMeColors.Rest
    }

    val drawerMomentum = state.momentumSummary
    val rankTier = SurveyRankTier.fromProgress(
        activeDays = state.usableHistoryDays,
        completionFraction = (state.hudSummary?.overallConsistencyPercent14 ?: 0) / 100f
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = true,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                drawerContentColor = MaterialTheme.colorScheme.onSurface,
                drawerShape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_survey_crest),
                            contentDescription = null,
                            modifier = Modifier.size(30.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "2028ISMINE",
                                style = MaterialTheme.typography.headlineSmall,
                                color = FutureMeColors.Signal
                            )
                            Text(
                                text = when {
                                    aotEnabled -> "${rankTier.title} · ${state.usableHistoryDays}d ACTIVE"
                                    state.activePersona == PersonaMode.DARK_ALTER_EGO -> "Dark Alter Ego"
                                    else -> "Ideal Future Self"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (aotEnabled) AotColors.GreenFlare else backdropAccent
                            )
                        }
                        if (aotEnabled) {
                            SurveyRankBadge(tier = rankTier, size = 30.dp)
                        }
                    }
                    if (aotEnabled && drawerMomentum != null) {
                        MomentumShieldPill(
                            momentumDays = drawerMomentum.currentMomentumDays,
                            shieldsAvailable = drawerMomentum.shieldsAvailable,
                            maxShields = drawerMomentum.maxShields
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outline
                    )

                    DrawerDestination.entries.forEach { dest ->
                        val selected = !showIdentitySettings && selectedDestination == dest
                        val itemLabel = when {
                            aotEnabled && dest == DrawerDestination.ARENA -> "Today"
                            aotEnabled && dest == DrawerDestination.EVOLUTION -> "Chronicle"
                            else -> dest.label
                        }
                        NavigationDrawerItem(
                            icon = { Icon(imageVector = dest.icon, contentDescription = null) },
                            label = { Text(itemLabel) },
                            selected = selected,
                            onClick = {
                                onSelectDestination(dest)
                                scope.launch { drawerState.close() }
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = backdropAccent.copy(alpha = 0.20f),
                                selectedIconColor = FutureMeColors.Signal,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                unselectedContainerColor = Color.Transparent,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            shape = RoundedCornerShape(8.dp)
                        )
                    }

                    if (aotEnabled) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            color = MaterialTheme.colorScheme.outline
                        )
                        NavigationDrawerItem(
                            icon = { Icon(imageVector = Icons.Outlined.Settings, contentDescription = null) },
                            label = { Text("Settings") },
                            selected = showIdentitySettings,
                            onClick = {
                                onOpenIdentitySettings()
                                scope.launch { drawerState.close() }
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = backdropAccent.copy(alpha = 0.20f),
                                selectedIconColor = FutureMeColors.Signal,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                unselectedContainerColor = Color.Transparent,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            shape = RoundedCornerShape(8.dp)
                        )
                        NavigationDrawerItem(
                            icon = { Icon(imageVector = Icons.Outlined.Shield, contentDescription = null) },
                            label = { Text(if (state.isRestModeToday) "Exit Rest Day" else "Rest Day") },
                            selected = state.isRestModeToday,
                            onClick = {
                                onToggleRestMode()
                                scope.launch { drawerState.close() }
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = AotColors.GoldFlare.copy(alpha = 0.18f),
                                selectedIconColor = AotColors.GoldFlare,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                unselectedContainerColor = Color.Transparent,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            shape = RoundedCornerShape(8.dp)
                        )
                    }
                }
            }
        }
    ) {
        val aotWorldState = resolveAotWorldState(
            state = state,
            isBarracksDestination = showIdentitySettings || selectedDestination == DrawerDestination.MISSIONS
        )

        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            if (aotEnabled) {
                AotAdaptiveBackdropHost(
                    worldState = aotWorldState,
                    flareTriggerKey = aotFlareKey,
                    flareColor = aotFlareColor,
                    surgeKey = aotSurgeKey
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.aot_bg_command_levi),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = 0.20f,
                    modifier = Modifier.fillMaxSize()
                )
                SquarePixelBackdrop(
                    density28 = state.hudSummary?.activityDensityMatrix28 ?: emptyList(),
                    accentColor = backdropAccent
                )
            }

            Scaffold(
                containerColor = Color.Transparent,
                topBar = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.background.copy(alpha = 0.90f),
                                        MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (showIdentitySettings) {
                                IconButton(onClick = onCloseIdentitySettings) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                        contentDescription = "Back",
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            } else {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Menu,
                                        contentDescription = "Open navigation menu",
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_survey_crest),
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp)
                                )
                                Column {
                                    Text(
                                        text = "2028ISMINE",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = when {
                                            showIdentitySettings -> "Identity & Settings"
                                            aotEnabled && selectedDestination == DrawerDestination.ARENA -> "Today"
                                            aotEnabled && selectedDestination == DrawerDestination.EVOLUTION -> "Chronicle"
                                            else -> selectedDestination.label
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = FutureMeColors.Signal
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (aotEnabled && !showIdentitySettings) {
                                IconButton(onClick = { showFabActionSheet = true }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = "Quick Add",
                                        tint = AotColors.GoldFlare
                                    )
                                }
                            }
                            IconButton(onClick = onOpenRecoveryCheckIn) {
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsNone,
                                    contentDescription = "Recovery Check-In",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onOpenIdentitySettings)
                                    .semantics { contentDescription = "Open Identity and Settings" },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(FutureMeColors.VoidPanel)
                                        .border(1.5.dp, backdropAccent, CircleShape)
                                ) {
                                    Image(
                                        painter = painterResource(
                                            id = when {
                                                state.preferences.usePersonalPortraitInHero -> CharacterArtworkMapper.resolve(state.characterProfile)
                                                else -> R.drawable.aot_bg_command_levi
                                            }
                                        ),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        alignment = Alignment.TopCenter,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                },
                snackbarHost = { SnackbarHost(snackbarHostState) },
                floatingActionButton = {
                    if (!showIdentitySettings && !aotEnabled) {
                        FloatingActionButton(
                            onClick = { showFabActionSheet = true },
                            containerColor = FutureMeColors.Promise,
                            contentColor = FutureMeColors.VoidObsidian,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Quick Log or Timer"
                            )
                        }
                    }
                },
                floatingActionButtonPosition = FabPosition.End
            ) { padding ->
                if (state.isHydrating) {
                    AotLoadingSkeletonFeed(
                        modifier = Modifier
                            .padding(padding)
                            .fillMaxSize()
                    )
                } else {
                    AnimatedContent(
                        targetState = if (showIdentitySettings) null else selectedDestination,
                        transitionSpec = {
                            if (reducedMotion) {
                                fadeIn(animationSpec = tween(1)) togetherWith fadeOut(animationSpec = tween(1))
                            } else {
                                (fadeIn(tween(210)) + slideInHorizontally(tween(210)) { it / 16 }) togetherWith
                                    (fadeOut(tween(150)) + slideOutHorizontally(tween(150)) { -it / 18 })
                            }
                        },
                        label = "screen_switch"
                    ) { activeDest ->
                        if (activeDest == null) {
                            identitySettingsContent(Modifier.padding(padding))
                        } else {
                            when (activeDest) {
                                DrawerDestination.ARENA -> if (aotEnabled) {
                                    AotCommandHudScreen(
                                        modifier = Modifier.padding(padding),
                                        state = state,
                                        worldState = aotWorldState,
                                        onFlareTriggered = { color ->
                                            aotFlareColor = color
                                            aotFlareKey += 1
                                            aotSurgeKey += 1
                                        },
                                        onRitualTriggered = { event ->
                                            activeRitual = event
                                        },
                                        onQuickStepChallenge = onQuickStepChallenge,
                                        onStepDownChallenge = onStepDownChallenge,
                                        onOpenMissionQuickLog = { ch -> onOpenQuickLog(ch, null) },
                                        onQuickCreatePresetMission = onQuickCreatePresetMission,
                                        onOpenCreateChallenge = { onOpenCreateChallenge(null) },
                                        onStartTimer = onStartTimer,
                                        onPauseResumeTimer = onPauseResumeTimer,
                                        onCompleteTimer = onCompleteTimer,
                                        onDiscardTimer = onDiscardTimer,
                                        onToggleRestMode = onToggleRestMode,
                                        onLogIntegrity = onLogIntegrity,
                                        onActivateCountToday = onActivateCountToday,
                                        onOpenBodyMap = { onSelectDestination(DrawerDestination.BODY_TRAINING) }
                                    )
                                } else {
                                    TodayOverviewScreen(
                                        modifier = Modifier.padding(padding),
                                        state = state,
                                        onCreateChallenge = { onOpenCreateChallenge(null) },
                                        onQuickLog = { onOpenQuickLog(null, null) },
                                        onAcceptNextAction = onAcceptNextAction,
                                        onToggleRestMode = onToggleRestMode,
                                        onOpenTimerTab = {
                                            onSelectDestination(DrawerDestination.EVOLUTION)
                                            onSelectEvolutionSubTab(EvolutionSubTab.BOOK_AND_BATTLE_LOG)
                                        },
                                        onOpenRecoveryCheckIn = onOpenRecoveryCheckIn,
                                        onQuickStepChallenge = onQuickStepChallenge,
                                        onQuickCreatePresetMission = onQuickCreatePresetMission,
                                        onOpenMissionQuickLog = { ch -> onOpenQuickLog(ch, null) },
                                        onOpenTimelineTab = {
                                            onSelectDestination(DrawerDestination.EVOLUTION)
                                            onSelectEvolutionSubTab(EvolutionSubTab.BOOK_AND_BATTLE_LOG)
                                        },
                                        onSnoozeReminder = onSnoozeReminder,
                                        onDismissReminder = onDismissReminder,
                                        onActivateCountToday = onActivateCountToday,
                                        onMarkMissionRestToday = onMarkMissionRestToday,
                                        onOpenSorenessCheckIn = onOpenSorenessCheckIn,
                                        onConfirmSorenessRest = onConfirmSorenessRest
                                    )
                                }

                                DrawerDestination.MISSIONS -> ChallengesScreen(
                                    modifier = Modifier.padding(padding),
                                    challenges = state.challenges,
                                    techniques = state.techniques,
                                    rankedTechniques = state.intelligenceSnapshot?.rankedTechniques ?: emptyList(),
                                    hudCards = state.hudSummary?.activeMissionCards ?: emptyList(),
                                    onCreateChallenge = { onOpenCreateChallenge(null) },
                                    onAdoptTechnique = { tech -> onOpenCreateChallenge(tech) },
                                    onExtendDeadline7d = onExtendDeadline7d,
                                    onTogglePause = onTogglePause,
                                    onArchive = onArchive,
                                    onDelete = onDeleteChallenge,
                                    onEditChallenge = onEditChallenge,
                                    onQuickStepChallenge = onQuickStepChallenge,
                                    onStepDownChallenge = onStepDownChallenge,
                                    todayDuelSummary = state.todayDuelSummary,
                                    onOpenBodyTraining = { onSelectDestination(DrawerDestination.BODY_TRAINING) },
                                    onActivateCountToday = onActivateCountToday,
                                    onMarkMissionRest = onMarkMissionRestToday,
                                    onRecordBenchmark = { ch -> onOpenRecordBenchmark(ch) }
                                )

                                DrawerDestination.EVOLUTION -> ProgressScreen(
                                    modifier = Modifier.padding(padding),
                                    state = state,
                                    selectedSubTab = evolutionSubTab,
                                    onSelectSubTab = onSelectEvolutionSubTab,
                                    onQuickLog = { onOpenQuickLog(null, null) },
                                    onOpenQuickLogForDaysAgo = onOpenQuickLogForDaysAgo,
                                    onStartTimer = onStartTimer,
                                    onPauseResumeTimer = onPauseResumeTimer,
                                    onCompleteTimer = onCompleteTimer,
                                    onDiscardTimer = onDiscardTimer,
                                    onCorrectActivity = onCorrectActivity,
                                    onOpenRecordBenchmark = { onOpenRecordBenchmark(null) },
                                    onSaveBookReflection = onSaveBookReflection
                                )

                                DrawerDestination.BODY_TRAINING -> BodyForgeScreen(
                                    modifier = Modifier.padding(padding),
                                    state = state,
                                    onQuickLogExercise = { ex -> onOpenQuickLog(null, ex) },
                                    onLogProtocolSession = onLogProtocolSession,
                                    onStartProtocolTimer = onStartProtocolTimer,
                                    onAdoptTechniqueAsQuest = { tech -> onOpenCreateChallenge(tech) },
                                    onOpenRecoveryCheckIn = onOpenRecoveryCheckIn,
                                    onOpenSorenessCheckIn = onOpenSorenessCheckIn,
                                    onConfirmSorenessRest = onConfirmSorenessRest,
                                    onOpenBodyMeasurement = onOpenBodyMeasurement
                                )
                            }
                        }
                    }
                }
            }

            if (aotEnabled && !showIdentitySettings) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    RitualCelebrationBanner(
                        event = activeRitual,
                        onDismiss = { activeRitual = null }
                    )
                }
            }

            AnimatedVisibility(
                visible = showAwakeningVeil,
                enter = fadeIn(),
                exit = fadeOut(animationSpec = tween(280))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(AotColors.SurveyObsidian)
                        .clickable { showAwakeningVeil = false },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(40.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_survey_crest),
                            contentDescription = null,
                            modifier = Modifier.size(64.dp)
                        )
                        OdmBladeProgressBar(
                            progressFraction = awakeningProgress.value,
                            accentColor = AotColors.GoldFlare,
                            segments = 5,
                            modifier = Modifier.fillMaxWidth(0.58f)
                        )
                        Text(
                            text = "SHINZOU WO SASAGEYO",
                            style = MaterialTheme.typography.titleMedium,
                            color = AotColors.Parchment
                        )
                    }
                }
            }
        }
    }

    if (showFabActionSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFabActionSheet = false },
            sheetState = sheetState,
            containerColor = FutureMeColors.VoidPanel
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Quick Action", style = MaterialTheme.typography.titleLarge, color = FutureMeColors.Signal)
                Button(
                    onClick = {
                        showFabActionSheet = false
                        onOpenQuickLog(null, null)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Log Activity (2 taps)") }
                OutlinedButton(
                    onClick = {
                        showFabActionSheet = false
                        onSelectDestination(DrawerDestination.EVOLUTION)
                        onSelectEvolutionSubTab(EvolutionSubTab.BOOK_AND_BATTLE_LOG)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Open Battle Log & Timer") }
                OutlinedButton(
                    onClick = {
                        showFabActionSheet = false
                        onSelectDestination(DrawerDestination.BODY_TRAINING)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Open Body & Training") }
                OutlinedButton(
                    onClick = {
                        showFabActionSheet = false
                        onOpenCreateChallenge(null)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Launch New Mission") }
                OutlinedButton(
                    onClick = {
                        showFabActionSheet = false
                        onOpenSorenessCheckIn()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Morning Soreness Check-In (0–3)") }
                OutlinedButton(
                    onClick = {
                        showFabActionSheet = false
                        onOpenRecordBenchmark(null)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Record Comparable Benchmark") }
                OutlinedButton(
                    onClick = {
                        showFabActionSheet = false
                        onOpenRecoveryCheckIn()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("10-Second Recovery Check-In") }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
