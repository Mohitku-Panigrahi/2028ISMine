package com.futureme.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.futureme.app.ui.ActivityTimelineScreen
import com.futureme.app.ui.BodyForgeScreen
import com.futureme.app.ui.ChallengesScreen
import com.futureme.app.ui.CharacterArtworkMapper
import com.futureme.app.ui.CreateChallengeDialog
import com.futureme.app.ui.EditChallengeDialog
import com.futureme.app.ui.ProfileAndPrivacyScreen
import com.futureme.app.ui.ProgressScreen
import com.futureme.app.ui.QuickLogDialog
import com.futureme.app.ui.RecoveryCheckInDialog
import com.futureme.app.ui.TodayOverviewScreen
import com.futureme.core.data.prefs.ThemeSetting
import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.ExerciseDefinition
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.PersonaMode
import com.futureme.core.model.TechniqueItem
import com.futureme.core.ui.components.SquarePixelBackdrop
import com.futureme.core.ui.theme.FutureMeColors
import com.futureme.core.ui.theme.FutureMeTheme
import dagger.hilt.android.AndroidEntryPoint

private enum class TopDestination(val label: String, val icon: ImageVector) {
    COMMAND("Command", Icons.Outlined.Bolt),
    QUESTS("Quests", Icons.Outlined.CheckCircle),
    FORGE("Forge", Icons.Outlined.FitnessCenter),
    BATTLE_LOG("Battle", Icons.Outlined.History),
    EVOLUTION("Evolution", Icons.Outlined.Insights),
    IDENTITY("Identity", Icons.Outlined.Person)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FutureMeShell(
    state: FutureMeUiModel,
    viewModel: MainViewModel
) {
    var selectedTab by remember { mutableStateOf(TopDestination.COMMAND) }
    var showCreateChallenge by remember { mutableStateOf(false) }
    var prefillTechnique by remember { mutableStateOf<TechniqueItem?>(null) }
    var showQuickLog by remember { mutableStateOf(false) }
    var quickLogPreselect by remember { mutableStateOf<Challenge?>(null) }
    var quickLogExercisePreselect by remember { mutableStateOf<ExerciseDefinition?>(null) }
    var showCenterActionSheet by remember { mutableStateOf(false) }
    var showRecoveryCheckIn by remember { mutableStateOf(false) }
    var editingChallenge by remember { mutableStateOf<Challenge?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusBanner) {
        val msg = state.statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissBanner()
        }
    }

    val backdropAccent = if (state.activePersona == PersonaMode.DARK_ALTER_EGO) {
        FutureMeColors.DarkCrimson
    } else {
        FutureMeColors.Rest
    }

    Box(modifier = Modifier.fillMaxSize().background(FutureMeColors.VoidObsidian)) {
        Image(
            painter = painterResource(id = R.drawable.bg_blood_moon),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.22f,
            modifier = Modifier.fillMaxSize()
        )
        SquarePixelBackdrop(
            density28 = state.hudSummary?.activityDensityMatrix28 ?: emptyList(),
            accentColor = backdropAccent
        )

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(FutureMeColors.Rest.copy(alpha = 0.18f))
                                .border(1.dp, FutureMeColors.Rest.copy(alpha = 0.55f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = FutureMeColors.Promise,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "2028ISMINE",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Personal Transformation",
                                style = MaterialTheme.typography.bodyMedium,
                                color = FutureMeColors.Signal
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(onClick = { showRecoveryCheckIn = true }) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsNone,
                                contentDescription = "Recovery Check-In",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(FutureMeColors.VoidPanel)
                                .border(1.5.dp, backdropAccent, CircleShape)
                                .clickable { selectedTab = TopDestination.IDENTITY },
                            contentAlignment = Alignment.Center
                        ) {
                            if (state.preferences.usePersonalPortraitInHero) {
                                Image(
                                    painter = painterResource(id = CharacterArtworkMapper.resolve(state.characterProfile)),
                                    contentDescription = "Profile",
                                    contentScale = ContentScale.Crop,
                                    alignment = Alignment.TopCenter,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.bg_alter_ego_warrior),
                                    contentDescription = "Profile",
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
            bottomBar = {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = FutureMeColors.VoidPanel.copy(alpha = 0.94f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, FutureMeColors.Paper.copy(alpha = 0.12f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DockNavItem(
                            dest = TopDestination.COMMAND,
                            selected = selectedTab == TopDestination.COMMAND,
                            onClick = { selectedTab = TopDestination.COMMAND },
                            modifier = Modifier.weight(1f)
                        )
                        DockNavItem(
                            dest = TopDestination.QUESTS,
                            selected = selectedTab == TopDestination.QUESTS,
                            onClick = { selectedTab = TopDestination.QUESTS },
                            modifier = Modifier.weight(1f)
                        )
                        DockNavItem(
                            dest = TopDestination.FORGE,
                            selected = selectedTab == TopDestination.FORGE,
                            onClick = { selectedTab = TopDestination.FORGE },
                            modifier = Modifier.weight(1f)
                        )
                        // Center glowing Action Button
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(FutureMeColors.Rest, FutureMeColors.Promise)
                                    )
                                )
                                .clickable { showCenterActionSheet = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Quick Log or Timer",
                                tint = FutureMeColors.VoidObsidian,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        DockNavItem(
                            dest = TopDestination.BATTLE_LOG,
                            selected = selectedTab == TopDestination.BATTLE_LOG,
                            onClick = { selectedTab = TopDestination.BATTLE_LOG },
                            modifier = Modifier.weight(1f)
                        )
                        DockNavItem(
                            dest = TopDestination.EVOLUTION,
                            selected = selectedTab == TopDestination.EVOLUTION,
                            onClick = { selectedTab = TopDestination.EVOLUTION },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        ) { padding ->
            when (selectedTab) {
                TopDestination.COMMAND -> TodayOverviewScreen(
                    modifier = Modifier.padding(padding),
                    state = state,
                    onCreateChallenge = { prefillTechnique = null; showCreateChallenge = true },
                    onQuickLog = { quickLogPreselect = null; quickLogExercisePreselect = null; showQuickLog = true },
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
                    onOpenTimerTab = { selectedTab = TopDestination.BATTLE_LOG },
                    onOpenRecoveryCheckIn = { showRecoveryCheckIn = true },
                    onQuickStepChallenge = viewModel::quickStepChallenge,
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
                    onOpenMissionQuickLog = { ch ->
                        quickLogPreselect = ch
                        quickLogExercisePreselect = null
                        showQuickLog = true
                    },
                    onOpenTimelineTab = { selectedTab = TopDestination.BATTLE_LOG },
                    onSnoozeReminder = { rule -> viewModel.snoozeReminder(rule) },
                    onDismissReminder = { rule -> viewModel.dismissReminder(rule) }
                )

                TopDestination.QUESTS -> ChallengesScreen(
                    modifier = Modifier.padding(padding),
                    challenges = state.challenges,
                    techniques = state.techniques,
                    rankedTechniques = state.intelligenceSnapshot?.rankedTechniques ?: emptyList(),
                    hudCards = state.hudSummary?.activeMissionCards ?: emptyList(),
                    onCreateChallenge = { prefillTechnique = null; showCreateChallenge = true },
                    onAdoptTechnique = { tech -> prefillTechnique = tech; showCreateChallenge = true },
                    onExtendDeadline7d = { ch -> viewModel.extendChallengeDeadlineByDays(ch, 7L) },
                    onTogglePause = { ch ->
                        val nextStatus = if (ch.status == ChallengeStatus.PAUSED) {
                            ChallengeStatus.ACTIVE
                        } else {
                            ChallengeStatus.PAUSED
                        }
                        viewModel.setChallengeStatus(ch.id, nextStatus)
                    },
                    onArchive = { ch -> viewModel.setChallengeStatus(ch.id, ChallengeStatus.ABANDONED) },
                    onEditChallenge = { ch -> editingChallenge = ch },
                    onQuickStepChallenge = viewModel::quickStepChallenge
                )

                TopDestination.FORGE -> BodyForgeScreen(
                    modifier = Modifier.padding(padding),
                    state = state,
                    onQuickLogExercise = { ex ->
                        quickLogPreselect = null
                        quickLogExercisePreselect = ex
                        showQuickLog = true
                    },
                    onLogProtocolSession = { tech, calc, rounds ->
                        viewModel.logProtocolSession(tech, calc, rounds)
                    },
                    onStartProtocolTimer = { tech ->
                        viewModel.startTimer(
                            challengeId = null,
                            title = tech.title,
                            category = tech.category,
                            isIntense = tech.category == ActivityCategory.STRENGTH
                        )
                        selectedTab = TopDestination.BATTLE_LOG
                    },
                    onAdoptTechniqueAsQuest = { tech ->
                        prefillTechnique = tech
                        showCreateChallenge = true
                    },
                    onOpenRecoveryCheckIn = { showRecoveryCheckIn = true }
                )

                TopDestination.BATTLE_LOG -> ActivityTimelineScreen(
                    modifier = Modifier.padding(padding),
                    state = state,
                    onQuickLog = {
                        quickLogPreselect = null
                        quickLogExercisePreselect = null
                        showQuickLog = true
                    },
                    onStartTimer = viewModel::startTimer,
                    onPauseResumeTimer = viewModel::pauseOrResumeTimer,
                    onCompleteTimer = viewModel::completeTimer,
                    onDiscardTimer = viewModel::discardTimer,
                    onCorrectActivity = { rec, qty, reason ->
                        viewModel.correctActivity(rec.id, qty, reason)
                    }
                )

                TopDestination.EVOLUTION -> ProgressScreen(
                    modifier = Modifier.padding(padding),
                    state = state
                )

                TopDestination.IDENTITY -> ProfileAndPrivacyScreen(
                    modifier = Modifier.padding(padding),
                    state = state,
                    viewModel = viewModel
                )
            }
        }
    }

    if (showCenterActionSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCenterActionSheet = false },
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
                        showCenterActionSheet = false
                        quickLogPreselect = null
                        quickLogExercisePreselect = null
                        showQuickLog = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Log Daily Number (2 taps)") }
                OutlinedButton(
                    onClick = { showCenterActionSheet = false; selectedTab = TopDestination.FORGE },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Open Body Map & Techniques") }
                OutlinedButton(
                    onClick = { showCenterActionSheet = false; selectedTab = TopDestination.BATTLE_LOG },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Open Battle Log & Timer") }
                OutlinedButton(
                    onClick = { showCenterActionSheet = false; prefillTechnique = null; showCreateChallenge = true },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Launch New Quest") }
                OutlinedButton(
                    onClick = { showCenterActionSheet = false; showRecoveryCheckIn = true },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("10-Second Recovery Check-In") }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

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
            onSave = { target, deadline, cap ->
                viewModel.updateChallengeTargetOrDeadline(ch.id, target, deadline, cap)
                editingChallenge = null
            }
        )
    }

    if (showQuickLog) {
        QuickLogDialog(
            challenges = state.challenges.map { it.challenge },
            preselectedChallenge = quickLogPreselect,
            preselectedExercise = quickLogExercisePreselect,
            onDismiss = {
                showQuickLog = false
                quickLogPreselect = null
                quickLogExercisePreselect = null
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
            }
        )
    }
}

@Composable
private fun DockNavItem(
    dest: TopDestination,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (selected) FutureMeColors.Promise else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(imageVector = dest.icon, contentDescription = dest.label, tint = tint, modifier = Modifier.size(20.dp))
        Text(
            text = dest.label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
            softWrap = false
        )
    }
}
