package com.futureme.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.futureme.core.domain.EventProjectionEngine
import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeStatus
import java.time.LocalDate
import com.futureme.core.model.DayDuelSummary
import com.futureme.core.model.DayResult
import com.futureme.core.model.EvidenceTier
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.MissionDayStatus
import com.futureme.core.model.MissionDuelDayState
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

@OptIn(ExperimentalLayoutApi::class)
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
    onDismissReminder: (com.futureme.core.model.ReminderRule) -> Unit = {},
    onActivateCountToday: (String) -> Unit = {},
    onMarkMissionRestToday: (String) -> Unit = {},
    onOpenSorenessCheckIn: () -> Unit = {},
    onConfirmSorenessRest: (List<String>) -> Unit = {}
) {
    val activeChallenges = state.challenges.filter { it.challenge.status == ChallengeStatus.ACTIVE }
    val primaryChallenge = activeChallenges.firstOrNull()
    val hud = state.hudSummary
    val duelSummary = state.todayDuelSummary
    val duelStatesById = remember(duelSummary) {
        duelSummary?.missionStates?.associateBy { it.challenge.id }.orEmpty()
    }
    val gamified = state.preferences.gamificationHudEnabled

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Next action & Today's Duel first (before character art)
        val primaryDuel = duelSummary?.missionStates?.firstOrNull { it.status == MissionDayStatus.OPEN }
            ?: duelSummary?.missionStates?.firstOrNull()
        if (primaryDuel != null || activeChallenges.isNotEmpty()) {
            item {
                val targetCh = primaryDuel?.challenge ?: primaryChallenge!!.challenge
                val targetAnalysis = state.challenges.firstOrNull { it.challenge.id == targetCh.id }?.analysis
                val rivalTarget = primaryDuel?.savedRivalTarget
                    ?: targetCh.startingTarget
                    ?: targetAnalysis?.requiredDailyAverage
                    ?: 1.0
                val todayQty = primaryDuel?.actualQuantity ?: 0.0
                val lastSet = primaryDuel?.lastLoggedQuantity
                val statusTag = when (duelSummary?.result) {
                    DayResult.WIN -> "DUEL WON"
                    DayResult.REST -> "REST DAY"
                    DayResult.LOSS -> "DAY CLOSED"
                    DayResult.NO_RESULT -> "NO RESULT TODAY"
                    DayResult.IN_PROGRESS, null -> "DUEL OPEN · TO WIN TODAY"
                }

                ObsidianGlassPanel(glowAccent = FutureMeColors.Signal) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("NEXT ACTION", style = MaterialTheme.typography.labelLarge, color = FutureMeColors.Signal)
                        Text(statusTag, style = MaterialTheme.typography.labelMedium, color = FutureMeColors.Promise)
                    }

                    Text(
                        text = targetCh.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (primaryDuel?.status == MissionDayStatus.EXCLUDED_STARTS_TOMORROW) {
                        Text(
                            text = "Starts tomorrow · ${todayQty.toInt()} ${targetCh.unitLabel} counted in total",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(onClick = { onActivateCountToday(targetCh.id) }) {
                            Text("Count today (${rivalTarget.toInt()} ${targetCh.unitLabel} to win)")
                        }
                    } else {
                        Text(
                            text = "Today: ${todayQty.toInt()} / ${rivalTarget.toInt()} ${targetCh.unitLabel} to win",
                            style = MaterialTheme.typography.titleMedium,
                            color = FutureMeColors.Signal
                        )
                    }

                    targetAnalysis?.let { an ->
                        Text(
                            text = "Pace needed for deadline: ${String.format("%.1f", an.requiredDailyAverage)}/day (separate from duel)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (duelSummary?.hasAnyBackfilledEntry == true ||
                        duelSummary?.hasBackdatedIllness == true ||
                        primaryDuel?.hasLateAutoSync == true
                    ) {
                        val tags = buildList {
                            if (primaryDuel?.hasLateAutoSync == true) add("Auto-synced")
                            if (duelSummary?.hasAnyBackfilledEntry == true) add("Backfilled")
                            if (duelSummary?.hasBackdatedIllness == true) add("Illness Rest (Backdated)")
                        }
                        Text(
                            text = tags.joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = FutureMeColors.Rest
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(onClick = { onQuickStepChallenge(targetCh, 10.0) }) {
                            Text("+10")
                        }
                        OutlinedButton(onClick = { onQuickStepChallenge(targetCh, 25.0) }) {
                            Text("+25")
                        }
                        if (lastSet != null && lastSet > 0.0) {
                            OutlinedButton(onClick = { onQuickStepChallenge(targetCh, lastSet) }) {
                                Text("Last +${formatStepCompact(lastSet)}")
                            }
                        }
                        Button(onClick = { onOpenMissionQuickLog(targetCh) }) {
                            Text("Custom")
                        }
                    }
                }
            }
        }

        item {
            ShadowWarriorHero(
                personaMode = state.activePersona,
                warning = hud?.warning,
                discipline = hud?.disciplineSummary,
                gamificationEnabled = gamified,
                usePersonalPortrait = state.preferences.usePersonalPortraitInHero,
                personalPortraitResId = CharacterArtworkMapper.resolve(state.characterProfile),
                warriorArtworkResId = R.drawable.aot_bg_command_levi
            )
        }

        // Compact Worked & Sore summary card on Arena
        val workedSore = state.workedAndSoreSummary
        if (workedSore != null && (workedSore.workedZonesRecently.isNotEmpty() || workedSore.sorenessLogToday != null)) {
            item {
                ObsidianGlassPanel(
                    glowAccent = if (workedSore.requiresUrgentMedicalCare) FutureMeColors.DarkCrimson else FutureMeColors.Rest
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("WORKED & SORE", style = MaterialTheme.typography.labelLarge, color = FutureMeColors.Rest)
                        TextButton(onClick = onOpenSorenessCheckIn) { Text("Update Soreness") }
                    }
                    if (workedSore.requiresUrgentMedicalCare && workedSore.urgentMedicalMessage != null) {
                        Text(
                            text = workedSore.urgentMedicalMessage!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = FutureMeColors.DarkCrimson
                        )
                    } else {
                        if (workedSore.workedZonesRecently.isNotEmpty()) {
                            Text(
                                text = "Worked recently: ${workedSore.workedZonesRecently.joinToString(", ") { it.displayName }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (workedSore.zoneGuidance.isNotEmpty()) {
                            Text(
                                text = workedSore.zoneGuidance.joinToString(" · ") { "${it.zone.displayName}: ${it.score}/3" },
                                style = MaterialTheme.typography.bodySmall,
                                color = FutureMeColors.Signal
                            )
                        } else {
                            Text(
                                text = "Tap Update Soreness to log morning soreness (0–3).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (workedSore.suggestedRestMissionIds.isNotEmpty()) {
                            OutlinedButton(onClick = { onConfirmSorenessRest(workedSore.suggestedRestMissionIds) }) {
                                Text("Confirm Rest Today (Soreness 2–3)")
                            }
                        }
                    }
                }
            }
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
                        val duelState = duelStatesById[cardState.challenge.id]
                        MissionBentoTile(
                            card = cardState,
                            duelState = duelState,
                            gamified = gamified,
                            modifier = Modifier.weight(1f),
                            onQuickStep = { step -> onQuickStepChallenge(cardState.challenge, step) },
                            onActivateCountToday = { onActivateCountToday(cardState.challenge.id) },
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

        item { Spacer(Modifier.height(8.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MissionBentoTile(
    card: MissionHudCardState,
    duelState: MissionDuelDayState?,
    gamified: Boolean,
    modifier: Modifier = Modifier,
    onQuickStep: (Double) -> Unit,
    onActivateCountToday: () -> Unit,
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

        val todayLogged = duelState?.actualQuantity ?: card.todayLogged
        val rivalTarget = duelState?.savedRivalTarget ?: ch.startingTarget ?: card.dailyQuota
        val lastQty = duelState?.lastLoggedQuantity

        if (duelState?.status == MissionDayStatus.EXCLUDED_STARTS_TOMORROW) {
            Text(
                text = "Starts tomorrow · ${todayLogged.toInt()} logged",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = onActivateCountToday) {
                Text("Count today")
            }
        } else {
            Text(
                text = "Today: ${todayLogged.toInt()} / ${rivalTarget.toInt()} ${ch.unitLabel} to win",
                style = MaterialTheme.typography.bodySmall,
                color = if (todayLogged >= rivalTarget) FutureMeColors.EmeraldGlow else MaterialTheme.colorScheme.onSurface
            )
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(10.0, 25.0).forEach { step ->
                Surface(
                    onClick = { onQuickStep(step) },
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.16f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "+${formatStepCompact(step)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp)
                    )
                }
            }
            if (lastQty != null && lastQty > 0.0) {
                Surface(
                    onClick = { onQuickStep(lastQty) },
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.12f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.3f))
                ) {
                    Text(
                        text = "Last +${formatStepCompact(lastQty)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp)
                    )
                }
            }
            Surface(
                onClick = onOpenCustomLog,
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Text(
                    text = "Custom",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp)
                )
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

private enum class MissionAreaFilter(val label: String) {
    ALL("All"),
    PHYSICAL("Physical"),
    MIND_AND_HABIT("Mind & Habit")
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
    onDelete: (Challenge) -> Unit = {},
    onEditChallenge: (Challenge) -> Unit,
    onQuickStepChallenge: (Challenge, Double) -> Unit = { _, _ -> },
    onStepDownChallenge: (Challenge, Double) -> Unit = { _, _ -> },
    todayDuelSummary: DayDuelSummary? = null,
    onOpenBodyTraining: () -> Unit = {},
    onActivateCountToday: (String) -> Unit = {},
    onMarkMissionRest: (String) -> Unit = {},
    onRecordBenchmark: (Challenge) -> Unit = {}
) {
    var showDiscover by remember { mutableStateOf(false) }
    var tierFilter by remember { mutableStateOf<EvidenceTier?>(null) }
    var areaFilter by remember { mutableStateOf(MissionAreaFilter.ALL) }
    var deletingChallenge by remember { mutableStateOf<Challenge?>(null) }
    val activeOrArchived = remember(challenges) {
        challenges.filter { it.challenge.status != ChallengeStatus.DELETED }
    }
    val cardsById = remember(hudCards) { hudCards.associateBy { it.challenge.id } }
    val duelById = remember(todayDuelSummary) {
        todayDuelSummary?.missionStates?.associateBy { it.challenge.id }.orEmpty()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 116.dp),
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
                    if (showDiscover) "Protocols" else "Missions",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Button(onClick = onCreateChallenge) { Text("New Mission") }
            }
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !showDiscover,
                    onClick = { showDiscover = false },
                    label = { Text("Active Missions (${activeOrArchived.size})") }
                )
                FilterChip(
                    selected = showDiscover,
                    onClick = { showDiscover = true },
                    label = { Text("Skill Discovery (${techniques.size})") }
                )
                OutlinedButton(onClick = onOpenBodyTraining) {
                    Text("2D Body Map")
                }
            }
        }

        if (!showDiscover) {
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MissionAreaFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = areaFilter == filter,
                            onClick = { areaFilter = filter },
                            label = { Text(filter.label) }
                        )
                    }
                }
            }

            val visibleChallenges = activeOrArchived.filter { item ->
                when (areaFilter) {
                    MissionAreaFilter.ALL -> true
                    MissionAreaFilter.PHYSICAL ->
                        item.challenge.category == ActivityCategory.STRENGTH ||
                            item.challenge.category == ActivityCategory.WALKING_CARDIO ||
                            item.challenge.category == ActivityCategory.MOBILITY_FLEXIBILITY
                    MissionAreaFilter.MIND_AND_HABIT ->
                        item.challenge.category == ActivityCategory.DSA_CODING ||
                            item.challenge.category == ActivityCategory.COGNITIVE_CHESS ||
                            item.challenge.category == ActivityCategory.COORDINATION ||
                            item.challenge.category == ActivityCategory.DISCIPLINE ||
                            item.challenge.category == ActivityCategory.HABIT ||
                            item.challenge.category == ActivityCategory.OTHER
                }
            }

            if (visibleChallenges.isEmpty()) {
                item {
                    ObsidianGlassPanel(glowAccent = FutureMeColors.Promise) {
                        Text("No active missions", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Tap New Mission to begin.",
                            style = MaterialTheme.typography.bodySmall,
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
                        val missionDuel = duelById[ch.id]
                        if (missionDuel != null) {
                            Text(
                                "Today: ${missionDuel.actualQuantity.toInt()} / ${missionDuel.savedRivalTarget.toInt()} ${ch.unitLabel} to win · Starting target: ${(ch.startingTarget ?: missionDuel.savedRivalTarget).toInt()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = FutureMeColors.Signal
                            )
                            if (missionDuel.status == MissionDayStatus.EXCLUDED_STARTS_TOMORROW) {
                                TextButton(onClick = { onActivateCountToday(ch.id) }) {
                                    Text("Count today")
                                }
                            }
                        }
                        if (ch.legendTarget != null) {
                            Text(
                                "Legend goal: ${ch.legendTarget!!.toInt()} ${ch.unitLabel}${ch.legendLabel?.let { " ($it)" } ?: ""} · Benchmark only",
                                style = MaterialTheme.typography.bodySmall,
                                color = FutureMeColors.Rest
                            )
                        }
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
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val downDelta = if (ch.category == ActivityCategory.DSA_CODING || ch.measurementType == MeasurementType.SESSIONS) 1.0 else 5.0
                            val todayLogged = missionDuel?.actualQuantity ?: 0.0
                            if (todayLogged > 0.0) {
                                OutlinedButton(onClick = { onStepDownChallenge(ch, minOf(downDelta, todayLogged)) }) {
                                    Text("-${minOf(downDelta, todayLogged).toInt()}")
                                }
                            }
                            OutlinedButton(onClick = { onQuickStepChallenge(ch, 10.0) }) { Text("+10") }
                            OutlinedButton(onClick = { onQuickStepChallenge(ch, 25.0) }) { Text("+25") }
                            val lastSet = missionDuel?.lastLoggedQuantity
                            if (lastSet != null && lastSet > 0.0) {
                                OutlinedButton(onClick = { onQuickStepChallenge(ch, lastSet) }) {
                                    Text("Last +${formatStepCompact(lastSet)}")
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
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { onEditChallenge(ch) }) { Text("Edit") }
                            if (ch.status == ChallengeStatus.ACTIVE) {
                                TextButton(onClick = { onRecordBenchmark(ch) }) { Text("Record Benchmark") }
                                TextButton(onClick = { onMarkMissionRest(ch.id) }) { Text("Rest Today") }
                            }
                            if (ch.status == ChallengeStatus.ACTIVE || ch.status == ChallengeStatus.PAUSED) {
                                TextButton(onClick = { onTogglePause(ch) }) {
                                    Text(if (ch.status == ChallengeStatus.PAUSED) "Resume" else "Pause")
                                }
                            }
                            if (ch.status != ChallengeStatus.ABANDONED) {
                                TextButton(onClick = { onArchive(ch) }) { Text("Archive") }
                            }
                            TextButton(onClick = { deletingChallenge = ch }) {
                                Text("Delete", color = FutureMeColors.DarkCrimson)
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
        item { Spacer(Modifier.height(8.dp)) }
    }

    deletingChallenge?.let { ch ->
        AlertDialog(
            onDismissRequest = { deletingChallenge = null },
            title = { Text("Delete mission?") },
            text = { Text("Remove \"${ch.title}\" from active plans?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(ch)
                        deletingChallenge = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FutureMeColors.DarkCrimson)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingChallenge = null }) { Text("Cancel") }
            }
        )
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

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun EditChallengeDialog(
    challenge: Challenge,
    onDismiss: () -> Unit,
    onSave: (Double?, String?, Double?, Double?) -> Unit,
    onDelete: () -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var target by remember { mutableStateOf(challenge.targetQuantity.toInt().toString()) }
    var dailyTarget by remember {
        mutableStateOf(EventProjectionEngine.deriveEffectiveStartingTarget(challenge).toInt().toString())
    }
    var deadline by remember { mutableStateOf(challenge.deadlineDateIso) }
    var cap by remember { mutableStateOf(challenge.maxSafeDailyCap?.toInt()?.toString() ?: "") }
    var confirmDelete by remember { mutableStateOf(false) }

    val targetSteps = if (challenge.measurementType == MeasurementType.STEPS) listOf(-500, -100, 100, 500) else listOf(-10, -1, 1, 10)
    val dailySteps = if (challenge.measurementType == MeasurementType.STEPS) listOf(-500, -100, 100, 500) else listOf(-5, -1, 1, 5)

    fun adjustIntField(raw: String, delta: Int, minVal: Int = 1): String {
        val current = raw.toIntOrNull() ?: minVal
        return (current + delta).coerceAtLeast(minVal).toString()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = FutureMeColors.VoidPanel
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Edit ${challenge.title}", style = MaterialTheme.typography.titleLarge, color = FutureMeColors.Signal)

            OutlinedTextField(
                value = target,
                onValueChange = { target = it },
                label = { Text("Total target (${challenge.unitLabel})") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                targetSteps.forEach { d ->
                    OutlinedButton(
                        onClick = { target = adjustIntField(target, d) },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (d > 0) "+$d" else "$d", maxLines = 1)
                    }
                }
            }

            OutlinedTextField(
                value = dailyTarget,
                onValueChange = { dailyTarget = it },
                label = { Text("Daily start target (${challenge.unitLabel})") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                dailySteps.forEach { d ->
                    OutlinedButton(
                        onClick = { dailyTarget = adjustIntField(dailyTarget, d) },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (d > 0) "+$d" else "$d", maxLines = 1)
                    }
                }
            }

            OutlinedTextField(
                value = deadline,
                onValueChange = { deadline = it },
                label = { Text("Deadline (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val parsed = runCatching { LocalDate.parse(deadline) }.getOrNull()
                        if (parsed != null) deadline = parsed.minusDays(7L).toString()
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("-7d", maxLines = 1) }
                OutlinedButton(
                    onClick = {
                        val parsed = runCatching { LocalDate.parse(deadline) }.getOrNull()
                        if (parsed != null) deadline = parsed.plusDays(7L).toString()
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("+7d", maxLines = 1) }
            }

            OutlinedTextField(
                value = cap,
                onValueChange = { cap = it },
                label = { Text("Safe daily cap (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (confirmDelete) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { confirmDelete = false },
                        modifier = Modifier.weight(1f)
                    ) { Text("Keep Plan") }
                    Button(
                        onClick = {
                            confirmDelete = false
                            onDelete()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FutureMeColors.DarkCrimson),
                        modifier = Modifier.weight(1f)
                    ) { Text("Confirm Delete") }
                }
            } else {
                TextButton(onClick = { confirmDelete = true }) {
                    Text("Delete Mission", color = FutureMeColors.DarkCrimson)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                Button(
                    onClick = {
                        onSave(
                            target.toDoubleOrNull()?.coerceAtLeast(1.0),
                            deadline.takeIf { it.isNotBlank() },
                            cap.toDoubleOrNull(),
                            dailyTarget.toDoubleOrNull()?.coerceAtLeast(1.0)
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Update") }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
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
