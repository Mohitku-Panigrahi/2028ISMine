package com.futureme.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.futureme.app.ChallengeWithAnalysis
import com.futureme.app.FutureMeUiModel
import com.futureme.app.R
import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.EvidenceTier
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.MissionHudCardState
import com.futureme.core.model.QuestClassification
import com.futureme.core.model.RankedTechnique
import com.futureme.core.model.ReadinessLevel
import com.futureme.core.model.TargetFeasibility
import com.futureme.core.model.TechniqueItem
import com.futureme.core.ui.components.FutureMeCard
import com.futureme.core.ui.components.GlowingCircularRing
import com.futureme.core.ui.components.InteractiveOathCheckbox
import com.futureme.core.ui.components.MiniGlowSparkline
import com.futureme.core.ui.components.ObsidianGlassPanel
import com.futureme.core.ui.components.ShadowWarriorHero
import com.futureme.core.ui.components.SquareContributionMatrix
import com.futureme.core.ui.components.TwoTimelineChart
import com.futureme.core.ui.theme.FutureMeColors
import kotlin.math.max

@Composable
fun TodayOverviewScreen(
    modifier: Modifier,
    state: FutureMeUiModel,
    onCreateChallenge: () -> Unit,
    onQuickLog: () -> Unit,
    onAcceptNextAction: () -> Unit,
    onToggleRestMode: () -> Unit,
    onOpenTimerTab: () -> Unit,
    onOpenRecoveryCheckIn: () -> Unit,
    onQuickStepChallenge: (Challenge, Double) -> Unit = { _, _ -> },
    onQuickCreatePresetMission: (String, Double, Long, String, ActivityCategory, MeasurementType) -> Unit = { _, _, _, _, _, _ -> },
    onOpenMissionQuickLog: (Challenge) -> Unit = { _ -> onQuickLog() },
    onOpenTimelineTab: () -> Unit = onOpenTimerTab,
    onSnoozeReminder: (com.futureme.core.model.ReminderRule) -> Unit = {},
    onDismissReminder: (com.futureme.core.model.ReminderRule) -> Unit = {}
) {
    val activeChallenges = state.challenges.filter { it.challenge.status == ChallengeStatus.ACTIVE }
    val primaryChallenge = activeChallenges.firstOrNull()
    val hud = state.hudSummary
    val gamified = state.preferences.gamificationHudEnabled

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ShadowWarriorHero(
                personaMode = state.activePersona,
                warning = hud?.warning,
                discipline = hud?.disciplineSummary,
                gamificationEnabled = gamified,
                usePersonalPortrait = state.preferences.usePersonalPortraitInHero,
                personalPortraitResId = CharacterArtworkMapper.resolve(state.characterProfile),
                warriorArtworkResId = R.drawable.bg_alter_ego_warrior
            )
        }

        // Interactive Mission Battle Cards (2-column asymmetrical Bento layout)
        val missionCards = hud?.activeMissionCards.orEmpty()
        if (missionCards.isEmpty()) {
            item {
                ObsidianGlassPanel(glowAccent = FutureMeColors.Signal) {
                    Text(
                        "START YOUR FIRST MISSION",
                        style = MaterialTheme.typography.labelLarge,
                        color = FutureMeColors.Signal
                    )
                    Text(
                        "Pick a mission once. 2028ISMINE calculates daily quotas, consistency grids, and your trajectory.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MissionPresetTile(
                            title = "1,000 Push-Ups",
                            subtitle = "60 Days · Daily Quota",
                            accent = FutureMeColors.DarkCrimson,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                onQuickCreatePresetMission(
                                    "1,000 Push-Ups",
                                    1000.0,
                                    60L,
                                    "reps",
                                    ActivityCategory.STRENGTH,
                                    MeasurementType.REPETITIONS
                                )
                            }
                        )
                        MissionPresetTile(
                            title = "300 DSA Problems",
                            subtitle = "60 Days · Deep Work",
                            accent = FutureMeColors.Promise,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                onQuickCreatePresetMission(
                                    "DSA Problems Solved",
                                    300.0,
                                    60L,
                                    "problems",
                                    ActivityCategory.DSA_CODING,
                                    MeasurementType.REPETITIONS
                                )
                            }
                        )
                    }
                }
            }
        } else {
            val paired = missionCards.chunked(2)
            items(paired.size) { rowIdx ->
                val rowCards = paired[rowIdx]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowCards.forEach { cardState ->
                        MissionBentoTile(
                            card = cardState,
                            gamified = gamified,
                            modifier = Modifier.weight(1f),
                            onQuickStep = { step -> onQuickStepChallenge(cardState.challenge, step) },
                            onToggleTodayOath = {
                                val remainingToday = (cardState.dailyQuota - cardState.todayLogged)
                                if (remainingToday > 0.0) {
                                    onQuickStepChallenge(cardState.challenge, remainingToday)
                                } else {
                                    onOpenMissionQuickLog(cardState.challenge)
                                }
                            },
                            onOpenCustomLog = { onOpenMissionQuickLog(cardState.challenge) }
                        )
                    }
                    if (rowCards.size == 1) {
                        // Asymmetrical Telemetry Filler Tile when odd number of active missions
                        TelemetryReadinessTile(
                            state = state,
                            modifier = Modifier.weight(1f),
                            onOpenRecoveryCheckIn = onOpenRecoveryCheckIn
                        )
                    }
                }
            }
        }

        // Asymmetrical Telemetry Row: Steps Today Ring + Recovery / Consistency Matrix
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val steps = hud?.todayStepsTotal ?: state.preferences.lastHealthStepsToday ?: 0L
                val stepGoal = state.preferences.dailyStepGoal.coerceAtLeast(1_000L)
                val stepFraction = (steps / stepGoal.toFloat()).coerceIn(0f, 1f)
                ObsidianGlassPanel(
                    modifier = Modifier.weight(1f),
                    glowAccent = FutureMeColors.Promise
                ) {
                    Text("STEPS TODAY", style = MaterialTheme.typography.labelLarge, color = FutureMeColors.Promise)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = formatCompactNumber(steps),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Goal ${formatStepCompact(stepGoal.toDouble())}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        GlowingCircularRing(
                            fraction = stepFraction,
                            centerPrimary = "${(stepFraction * 100).toInt()}%",
                            accentColor = FutureMeColors.Promise,
                            size = 64.dp,
                            strokeWidth = 6.dp
                        )
                    }
                }

                if (missionCards.size % 2 == 0) {
                    TelemetryReadinessTile(
                        state = state,
                        modifier = Modifier.weight(1f),
                        onOpenRecoveryCheckIn = onOpenRecoveryCheckIn
                    )
                } else {
                    ObsidianGlassPanel(
                        modifier = Modifier.weight(1f),
                        glowAccent = FutureMeColors.Rest
                    ) {
                        Text("CONSISTENCY", style = MaterialTheme.typography.labelLarge, color = FutureMeColors.Rest)
                        Text(
                            text = "${hud?.overallConsistencyPercent14 ?: 0}%",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "14-day mission rhythm",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Two-Timeline Closeness Trajectory Graph
        if (primaryChallenge != null) {
            item {
                TwoTimelineChart(
                    challenge = primaryChallenge.challenge,
                    analysis = primaryChallenge.analysis,
                    usableHistoryDays = state.usableHistoryDays,
                    forecastBand = state.intelligenceSnapshot?.forecastsByChallengeId?.get(primaryChallenge.challenge.id),
                    minForecastDays = state.preferences.forecastMinDays
                )
            }
        }

        // Warrior Pillar Balance (14-Day Distinct Active Days — Fair Cross-Category Comparison)
        hud?.pillars?.let { pillars ->
            item {
                ObsidianGlassPanel(glowAccent = FutureMeColors.Rest) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("14-DAY PILLARS", style = MaterialTheme.typography.labelLarge, color = FutureMeColors.Rest)
                        Text(
                            "${hud.overallConsistencyPercent14}% steady",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FutureMeColors.Signal
                        )
                    }
                    PillarBarRow("STR · Strength", pillars.strengthDaysRatio, FutureMeColors.DarkCrimson)
                    PillarBarRow("FOC · DSA & Mind", pillars.focusDaysRatio, FutureMeColors.Promise)
                    PillarBarRow("MOV · Walk & Mobility", pillars.movementDaysRatio, FutureMeColors.EmeraldGlow)
                }
            }
        }

        state.eligibleReminderNudge?.let { nudge ->
            item {
                ObsidianGlassPanel(glowAccent = FutureMeColors.Promise) {
                    Text(nudge.title, style = MaterialTheme.typography.titleMedium, color = FutureMeColors.Promise)
                    Text(nudge.message, style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onSnoozeReminder(nudge) }) { Text("Snooze 24h") }
                        TextButton(onClick = { onDismissReminder(nudge) }) { Text("Dismiss") }
                    }
                }
            }
        }

        // Lightweight quick actions row (center '+' dock button handles logging/timer)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onToggleRestMode) {
                    Text(if (state.isRestModeToday) "Exit Rest Mode" else "Plan Rest Day")
                }
                TextButton(onClick = onCreateChallenge) {
                    Text("+ Custom Mission")
                }
                TextButton(onClick = onOpenTimelineTab) {
                    Text("Arena →")
                }
            }
        }

        item { Spacer(Modifier.height(92.dp)) }
    }
}

@Composable
private fun MissionBentoTile(
    card: MissionHudCardState,
    gamified: Boolean,
    modifier: Modifier = Modifier,
    onQuickStep: (Double) -> Unit,
    onToggleTodayOath: () -> Unit,
    onOpenCustomLog: () -> Unit
) {
    val ch = card.challenge
    val accent = when (ch.category) {
        ActivityCategory.STRENGTH -> FutureMeColors.DarkCrimson
        ActivityCategory.DSA_CODING, ActivityCategory.COGNITIVE_CHESS -> FutureMeColors.Promise
        ActivityCategory.WALKING_CARDIO -> FutureMeColors.EmeraldGlow
        else -> FutureMeColors.Signal
    }
    val deltaText = if (card.analysis.paceDelta >= 0.0) {
        "+${card.analysis.paceDelta.toInt()} ahead"
    } else {
        "${card.analysis.remainingQuantity.toInt()} left"
    }

    ObsidianGlassPanel(
        modifier = modifier.clickable(onClick = onOpenCustomLog),
        glowAccent = accent
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (gamified) "${card.rank.label.uppercase()} · ${card.completionPercent}%" else "${card.completionPercent}%",
                style = MaterialTheme.typography.labelLarge,
                color = accent
            )
            Text(
                text = deltaText,
                style = MaterialTheme.typography.bodyMedium,
                color = if (card.analysis.paceDelta >= 0.0) FutureMeColors.EmeraldGlow else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Text(
            text = ch.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Text(
            text = "${ch.completedQuantity.toInt()} / ${ch.targetQuantity.toInt()} ${ch.unitLabel}",
            style = MaterialTheme.typography.bodyLarge,
            color = FutureMeColors.Signal
        )

        MiniGlowSparkline(values = card.last7DaysSeries, accentColor = accent)

        SquareContributionMatrix(
            states = card.last14DaysGrid.takeLast(7),
            accentColor = accent,
            squareSize = 10.dp
        )

        InteractiveOathCheckbox(
            checked = card.todayConquered,
            label = if (card.todayConquered) {
                "Today done (${card.todayLogged.toInt()})"
            } else {
                "Today: ${card.todayLogged.toInt()}/${card.dailyQuota.toInt()}"
            },
            accentColor = accent,
            onToggle = onToggleTodayOath
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            card.quickStepOptions.take(2).forEach { step ->
                Surface(
                    onClick = { onQuickStep(step) },
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.16f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "+${formatStepCompact(step)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryReadinessTile(
    state: FutureMeUiModel,
    modifier: Modifier = Modifier,
    onOpenRecoveryCheckIn: () -> Unit
) {
    val readiness = state.readinessAssessment
    val hasRealSignal = state.timeline.isNotEmpty() ||
        (readiness?.signalsUsed?.any { it.contains("check-in", ignoreCase = true) || it.contains("sleep", ignoreCase = true) } == true)

    val (scoreFraction, label, color) = if (!hasRealSignal) {
        Triple(0f, "Baseline", FutureMeColors.Rest)
    } else {
        when (readiness?.level) {
            ReadinessLevel.READY_NORMAL -> Triple(0.88f, "Ready", FutureMeColors.EmeraldGlow)
            ReadinessLevel.LIGHTER_SESSION -> Triple(0.62f, "Lighter", FutureMeColors.Signal)
            ReadinessLevel.INSUFFICIENT_RECOVERY -> Triple(0.38f, "Recover", FutureMeColors.Rest)
            ReadinessLevel.REST_AND_REASSESS -> Triple(0.22f, "Rest", FutureMeColors.DarkCrimson)
            null -> Triple(0f, "Baseline", FutureMeColors.Rest)
        }
    }

    ObsidianGlassPanel(
        modifier = modifier.clickable(onClick = onOpenRecoveryCheckIn),
        glowAccent = color
    ) {
        Text("READINESS", style = MaterialTheme.typography.labelLarge, color = color)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    text = "Tap for 10s check-in",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            GlowingCircularRing(
                fraction = scoreFraction,
                centerPrimary = "${(scoreFraction * 100).toInt()}%",
                accentColor = color,
                size = 64.dp,
                strokeWidth = 6.dp
            )
        }
    }
}

@Composable
private fun MissionPresetTile(
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.14f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = accent)
        }
    }
}

@Composable
private fun PillarBarRow(label: String, ratio: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text("${(ratio * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium, color = color)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(FutureMeColors.Paper.copy(alpha = 0.08f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio.coerceIn(0.03f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChallengesScreen(
    modifier: Modifier,
    challenges: List<ChallengeWithAnalysis>,
    techniques: List<TechniqueItem>,
    rankedTechniques: List<RankedTechnique> = emptyList(),
    hudCards: List<MissionHudCardState> = emptyList(),
    onCreateChallenge: () -> Unit,
    onAdoptTechnique: (TechniqueItem) -> Unit,
    onExtendDeadline7d: (Challenge) -> Unit,
    onTogglePause: (Challenge) -> Unit,
    onArchive: (Challenge) -> Unit,
    onEditChallenge: (Challenge) -> Unit,
    onQuickStepChallenge: (Challenge, Double) -> Unit = { _, _ -> }
) {
    var showDiscover by remember { mutableStateOf(false) }
    var tierFilter by remember { mutableStateOf<EvidenceTier?>(null) }
    var questFilter by remember { mutableStateOf<QuestClassification?>(null) }
    val cardsById = remember(hudCards) { hudCards.associateBy { it.challenge.id } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (showDiscover) "Knowledge Archive" else "Quest Board",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Button(onClick = onCreateChallenge) { Text("New Quest") }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showDiscover,
                    onClick = { showDiscover = false },
                    label = { Text("Active Quests (${challenges.size})") }
                )
                FilterChip(
                    selected = showDiscover,
                    onClick = { showDiscover = true },
                    label = { Text("Skill Discovery (${techniques.size})") }
                )
            }
        }

        if (!showDiscover) {
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = questFilter == null,
                        onClick = { questFilter = null },
                        label = { Text("All Quests") }
                    )
                    QuestClassification.entries.forEach { qc ->
                        FilterChip(
                            selected = questFilter == qc,
                            onClick = { questFilter = qc },
                            label = { Text(qc.displayLabel) }
                        )
                    }
                }
            }

            val visibleChallenges = challenges.filter {
                questFilter == null || it.challenge.questClassification == questFilter
            }

            if (visibleChallenges.isEmpty()) {
                item {
                    ObsidianGlassPanel(glowAccent = FutureMeColors.Promise) {
                        Text("Your Quest Board is open", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Create physical, cognitive, coordination (like left-hand brushing), discipline, or custom quests—kept cleanly independent from The Forge anatomy map.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(visibleChallenges, key = { it.challenge.id }) { item ->
                    val ch = item.challenge
                    val analysis = item.analysis
                    val hudCard = cardsById[ch.id]
                    val progress = (ch.completedQuantity / ch.targetQuantity.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)

                    ObsidianGlassPanel(glowAccent = FutureMeColors.Signal) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${ch.questClassification.displayLabel} · ${categoryDisplayName(ch.category)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FutureMeColors.Promise
                                )
                                Text(ch.title, style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                hudCard?.rank?.label ?: ch.status.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (ch.status == ChallengeStatus.COMPLETED) FutureMeColors.Signal else FutureMeColors.Promise
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth(),
                            color = FutureMeColors.Signal,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Text(
                            "${ch.completedQuantity.toInt()} / ${ch.targetQuantity.toInt()} ${ch.unitLabel} · ${analysis.remainingDays} days left (until ${ch.deadlineDateIso})",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (hudCard != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SquareContributionMatrix(
                                    states = hudCard.last14DaysGrid,
                                    accentColor = FutureMeColors.Signal,
                                    squareSize = 9.dp
                                )
                                Text(
                                    "${hudCard.consistencyPercent14}% consistent",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = FutureMeColors.Promise
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                hudCard.quickStepOptions.forEach { step ->
                                    OutlinedButton(onClick = { onQuickStepChallenge(ch, step) }) {
                                        Text("+${formatStepCompact(step)}")
                                    }
                                }
                            }
                        }
                        Text(
                            "Daily quota: ${String.format("%.1f", analysis.requiredDailyAverage)}/day (${String.format("%.1f", analysis.requiredWeeklyAverage)}/wk) · ${feasibilityLabel(analysis.feasibility)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FutureMeColors.Promise
                        )
                        analysis.safetyMessage?.let { msg ->
                            Text(msg, style = MaterialTheme.typography.bodyMedium, color = FutureMeColors.Rest)
                            if (analysis.feasibility == TargetFeasibility.OVERLOADED || analysis.feasibility == TargetFeasibility.DEADLINE_PASSED) {
                                OutlinedButton(onClick = { onExtendDeadline7d(ch) }) {
                                    Text("Extend Deadline +7 Days")
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { onEditChallenge(ch) }) { Text("Edit") }
                            if (ch.status == ChallengeStatus.ACTIVE || ch.status == ChallengeStatus.PAUSED) {
                                TextButton(onClick = { onTogglePause(ch) }) {
                                    Text(if (ch.status == ChallengeStatus.PAUSED) "Resume" else "Pause")
                                }
                            }
                            if (ch.status != ChallengeStatus.ABANDONED) {
                                TextButton(onClick = { onArchive(ch) }) { Text("Archive") }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = tierFilter == null, onClick = { tierFilter = null }, label = { Text("All") })
                    FilterChip(
                        selected = tierFilter == EvidenceTier.STRONG_EVIDENCE,
                        onClick = { tierFilter = EvidenceTier.STRONG_EVIDENCE },
                        label = { Text("Strong Evidence") }
                    )
                    FilterChip(
                        selected = tierFilter == EvidenceTier.PROMISING_LIMITED,
                        onClick = { tierFilter = EvidenceTier.PROMISING_LIMITED },
                        label = { Text("Promising · Limited") }
                    )
                    FilterChip(
                        selected = tierFilter == EvidenceTier.EXPERIMENTAL_PERSONAL,
                        onClick = { tierFilter = EvidenceTier.EXPERIMENTAL_PERSONAL },
                        label = { Text("Experimental") }
                    )
                }
            }

            val orderedRanked = if (rankedTechniques.isNotEmpty()) {
                rankedTechniques.filter { tierFilter == null || it.technique.evidenceTier == tierFilter }
            } else {
                techniques
                    .filter { tierFilter == null || it.evidenceTier == tierFilter }
                    .map { RankedTechnique(it, matchScore = 0.0, matchReasons = emptyList()) }
            }
            items(orderedRanked, key = { it.technique.id }) { ranked ->
                val tech = ranked.technique
                val tierLabel = when (tech.evidenceTier) {
                    EvidenceTier.STRONG_EVIDENCE -> "Strong Evidence"
                    EvidenceTier.MODERATE_EVIDENCE -> "Moderate Evidence"
                    EvidenceTier.PROMISING_LIMITED -> "Promising · Limited Evidence"
                    EvidenceTier.EXPERIMENTAL_PERSONAL -> "Experimental / Personal Quest"
                }
                val tierColor = when (tech.evidenceTier) {
                    EvidenceTier.STRONG_EVIDENCE -> FutureMeColors.Signal
                    EvidenceTier.MODERATE_EVIDENCE -> FutureMeColors.EmeraldGlow
                    EvidenceTier.PROMISING_LIMITED -> FutureMeColors.Promise
                    EvidenceTier.EXPERIMENTAL_PERSONAL -> FutureMeColors.Rest
                }
                FutureMeCard {
                    Text(tierLabel, style = MaterialTheme.typography.labelLarge, color = tierColor)
                    Text(tech.title, style = MaterialTheme.typography.titleMedium)
                    if (ranked.matchReasons.isNotEmpty()) {
                        Text(
                            "Personalized fit: ${ranked.matchReasons.joinToString(" · ")}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FutureMeColors.Promise
                        )
                    }
                    Text(tech.summary, style = MaterialTheme.typography.bodyMedium)
                    Text("How to practice safely: ${tech.safeInstructions}", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Limitations: ${tech.limitations}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FutureMeColors.Rest
                    )
                    Text(
                        "Source: ${tech.citation} (${tech.publicationYear ?: "n/a"})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(onClick = { onAdoptTechnique(tech) }) {
                        Text("Adopt as Mission")
                    }
                }
            }
        }
        item { Spacer(Modifier.height(84.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CreateChallengeDialog(
    prefill: TechniqueItem? = null,
    onDismiss: () -> Unit,
    onCreate: (String, String, Double, Long, String, ActivityCategory, MeasurementType, Double?, QuestClassification) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(prefill?.id) { mutableStateOf(prefill?.title ?: "") }
    var description by remember(prefill?.id) { mutableStateOf(prefill?.expectedBenefit ?: "") }
    var target by remember(prefill?.id) {
        mutableStateOf(prefill?.defaultTargetQuantity?.toInt()?.toString() ?: "1000")
    }
    var days by remember(prefill?.id) {
        mutableStateOf(prefill?.defaultDurationDays?.toString() ?: "60")
    }
    var unit by remember(prefill?.id) { mutableStateOf(prefill?.defaultUnitLabel ?: "reps") }
    var safeCap by remember { mutableStateOf("") }
    var category by remember(prefill?.id) { mutableStateOf(prefill?.category ?: ActivityCategory.STRENGTH) }
    var measurement by remember(prefill?.id) {
        mutableStateOf(prefill?.defaultMeasurementType ?: MeasurementType.REPETITIONS)
    }
    var questClass by remember { mutableStateOf(QuestClassification.MAIN_QUEST) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = FutureMeColors.VoidPanel
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                if (prefill != null) "Adopt Quest" else "Launch New Quest",
                style = MaterialTheme.typography.titleLarge,
                color = FutureMeColors.Signal
            )
            if (prefill == null) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        Triple("1,000 Push-Ups", 1000.0 to 60L, ActivityCategory.STRENGTH to "reps"),
                        Triple("Brush Left Hand", 30.0 to 30L, ActivityCategory.COORDINATION to "days"),
                        Triple("Daily Mental Maths", 60.0 to 60L, ActivityCategory.COGNITIVE_CHESS to "sessions"),
                        Triple("DSA Problems Solved", 300.0 to 60L, ActivityCategory.DSA_CODING to "problems"),
                        Triple("300k Steps", 300000.0 to 30L, ActivityCategory.WALKING_CARDIO to "steps")
                    ).forEach { (presetTitle, qtyDays, catUnit) ->
                        FilterChip(
                            selected = title == presetTitle,
                            onClick = {
                                title = presetTitle
                                target = qtyDays.first.toInt().toString()
                                days = qtyDays.second.toString()
                                category = catUnit.first
                                unit = catUnit.second
                                measurement = when (catUnit.first) {
                                    ActivityCategory.WALKING_CARDIO -> MeasurementType.STEPS
                                    ActivityCategory.COORDINATION,
                                    ActivityCategory.COGNITIVE_CHESS -> MeasurementType.SESSIONS
                                    else -> MeasurementType.REPETITIONS
                                }
                            },
                            label = { Text(presetTitle) }
                        )
                    }
                }
            }
            Text("Quest Classification", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                QuestClassification.entries.forEach { qc ->
                    FilterChip(
                        selected = questClass == qc,
                        onClick = { questClass = qc },
                        label = { Text(qc.displayLabel) }
                    )
                }
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Mission name") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it },
                    label = { Text("Total target") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = days,
                    onValueChange = { days = it },
                    label = { Text("Days") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text("Unit") },
                    modifier = Modifier.weight(1f)
                )
            }
            Text("Category", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    ActivityCategory.STRENGTH to "Strength",
                    ActivityCategory.DSA_CODING to "DSA / Coding",
                    ActivityCategory.WALKING_CARDIO to "Walking",
                    ActivityCategory.MOBILITY_FLEXIBILITY to "Mobility",
                    ActivityCategory.COGNITIVE_CHESS to "Cognitive",
                    ActivityCategory.COORDINATION to "Coordination",
                    ActivityCategory.DISCIPLINE to "Discipline",
                    ActivityCategory.HABIT to "Habit",
                    ActivityCategory.OTHER to "Custom"
                ).forEach { (cat, label) ->
                    FilterChip(
                        selected = category == cat,
                        onClick = {
                            category = cat
                            when (cat) {
                                ActivityCategory.WALKING_CARDIO -> {
                                    measurement = MeasurementType.STEPS
                                    unit = "steps"
                                }
                                ActivityCategory.DSA_CODING -> {
                                    measurement = MeasurementType.REPETITIONS
                                    unit = "problems"
                                    if (title.isBlank()) title = "DSA Problems Solved"
                                }
                                ActivityCategory.MOBILITY_FLEXIBILITY,
                                ActivityCategory.COGNITIVE_CHESS,
                                ActivityCategory.COORDINATION,
                                ActivityCategory.DISCIPLINE,
                                ActivityCategory.HABIT -> {
                                    measurement = MeasurementType.SESSIONS
                                    unit = "sessions"
                                }
                                else -> {
                                    measurement = MeasurementType.REPETITIONS
                                    unit = "reps"
                                }
                            }
                        },
                        label = { Text(label) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                Button(
                    onClick = {
                        onCreate(
                            title,
                            description,
                            target.toDoubleOrNull() ?: 0.0,
                            days.toLongOrNull() ?: 0L,
                            unit,
                            category,
                            measurement,
                            safeCap.toDoubleOrNull(),
                            questClass
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Launch Quest") }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun RecoveryCheckInDialog(
    onDismiss: () -> Unit,
    onSave: (soreness: Int, fatigue: Int, energy: Int, sleepHours: Double?) -> Unit
) {
    var soreness by remember { mutableFloatStateOf(2f) }
    var fatigue by remember { mutableFloatStateOf(2f) }
    var energy by remember { mutableFloatStateOf(4f) }
    var sleepText by remember { mutableStateOf("7.5") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("10-Second Recovery Check-In") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Soreness: ${soreness.toInt()} / 5", style = MaterialTheme.typography.bodyMedium)
                Slider(value = soreness, onValueChange = { soreness = it }, valueRange = 1f..5f, steps = 3)
                Text("Fatigue: ${fatigue.toInt()} / 5", style = MaterialTheme.typography.bodyMedium)
                Slider(value = fatigue, onValueChange = { fatigue = it }, valueRange = 1f..5f, steps = 3)
                Text("Energy: ${energy.toInt()} / 5", style = MaterialTheme.typography.bodyMedium)
                Slider(value = energy, onValueChange = { energy = it }, valueRange = 1f..5f, steps = 3)
                OutlinedTextField(
                    value = sleepText,
                    onValueChange = { sleepText = it },
                    label = { Text("Sleep hours (optional)") }
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    soreness.toInt(),
                    fatigue.toInt(),
                    energy.toInt(),
                    sleepText.toDoubleOrNull()
                )
            }) { Text("Save Check-In") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun EditChallengeDialog(
    challenge: Challenge,
    onDismiss: () -> Unit,
    onSave: (Double?, String?, Double?) -> Unit
) {
    var target by remember { mutableStateOf(challenge.targetQuantity.toInt().toString()) }
    var deadline by remember { mutableStateOf(challenge.deadlineDateIso) }
    var cap by remember { mutableStateOf(challenge.maxSafeDailyCap?.toInt()?.toString() ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit ${challenge.title}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = target, onValueChange = { target = it }, label = { Text("Target (${challenge.unitLabel})") })
                OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("Deadline (YYYY-MM-DD)") })
                OutlinedTextField(value = cap, onValueChange = { cap = it }, label = { Text("Safe daily cap (optional)") })
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    target.toDoubleOrNull(),
                    deadline.takeIf { it.isNotBlank() },
                    cap.toDoubleOrNull()
                )
            }) { Text("Update") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun categoryDisplayName(category: ActivityCategory): String = when (category) {
    ActivityCategory.STRENGTH -> "Strength"
    ActivityCategory.WALKING_CARDIO -> "Walking & Cardio"
    ActivityCategory.MOBILITY_FLEXIBILITY -> "Mobility"
    ActivityCategory.FACIAL_EXERCISE -> "Facial Exercise"
    ActivityCategory.DSA_CODING -> "DSA / Coding"
    ActivityCategory.COGNITIVE_CHESS -> "Cognitive"
    ActivityCategory.COORDINATION -> "Coordination"
    ActivityCategory.DISCIPLINE -> "Discipline"
    ActivityCategory.HABIT -> "Habit"
    ActivityCategory.OTHER -> "Custom"
}

private fun feasibilityLabel(feasibility: TargetFeasibility): String = when (feasibility) {
    TargetFeasibility.COMPLETED -> "Completed"
    TargetFeasibility.ON_PACE -> "On Pace"
    TargetFeasibility.STRETCHED -> "Stretched"
    TargetFeasibility.OVERLOADED -> "Urgent Pace"
    TargetFeasibility.DEADLINE_PASSED -> "Deadline Passed"
}

private fun formatStepCompact(value: Double): String =
    when {
        value >= 1000.0 && value % 1000.0 == 0.0 -> "${(value / 1000.0).toInt()}k"
        value % 1.0 == 0.0 -> value.toLong().toString()
        else -> String.format("%.1f", value)
    }

private fun formatCompactNumber(value: Long): String =
    if (value >= 1000L) String.format("%,d", value) else value.toString()
