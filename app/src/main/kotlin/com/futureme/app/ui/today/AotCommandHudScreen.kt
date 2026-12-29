package com.futureme.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.futureme.app.ChallengeWithAnalysis
import com.futureme.app.FutureMeUiModel
import com.futureme.app.R
import com.futureme.core.domain.TimezoneDateRange
import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.DayResult
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.MissionDayStatus
import com.futureme.core.model.MissionDuelDayState
import com.futureme.core.model.ReadinessLevel
import com.futureme.core.model.TimerState
import com.futureme.core.ui.components.AotAtmosphereEffectLayer
import com.futureme.core.ui.components.AotChamferedPanel
import com.futureme.core.ui.components.AotWorldState
import com.futureme.core.ui.components.BladeSlashWipeOverlay
import com.futureme.core.ui.components.ExpeditionHorizonStrip
import com.futureme.core.ui.components.GlowingCircularRing
import com.futureme.core.ui.components.MiniConsistencyTiles
import com.futureme.core.ui.components.MomentumShieldPill
import com.futureme.core.ui.components.OdmBladeProgressBar
import com.futureme.core.ui.components.RitualBannerEvent
import com.futureme.core.ui.components.SurveyRankBadge
import com.futureme.core.ui.components.SurveyRankTier
import com.futureme.core.ui.components.TactileFlareActionButton
import com.futureme.core.ui.components.aotStaggeredEntrance
import com.futureme.core.ui.components.rememberBreathingPulseAlpha
import com.futureme.core.ui.components.rememberChamferedShape
import com.futureme.core.ui.components.tactileRecoil
import com.futureme.core.ui.theme.AotColors
import com.futureme.core.ui.theme.LocalReducedMotion
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale
import kotlin.math.roundToInt

private val SURVEY_OATHS = listOf(
    "DEDICATE YOUR HEART TO TODAY'S REPS.",
    "DISCIPLINE COMPOUNDS IN SILENCE.",
    "PROTECT YOUR HOURS. ADVANCE THE WALL.",
    "NO EXCUSES. NO RECKLESS COMPENSATION."
)

fun resolveAotWorldState(
    state: FutureMeUiModel,
    isBarracksDestination: Boolean
): AotWorldState {
    if (isBarracksDestination) return AotWorldState.BARRACKS
    if (state.activeTimer != null) return AotWorldState.SORTIE

    val active = state.challenges.filter { it.challenge.status == ChallengeStatus.ACTIVE }
    val duel = state.todayDuelSummary
    if (active.isNotEmpty() && duel?.result == DayResult.WIN) {
        return AotWorldState.VICTORY
    }
    if (state.workedAndSoreSummary?.requiresUrgentMedicalCare == true || state.isRestModeToday) {
        return AotWorldState.WALL_BREACH
    }
    return AotWorldState.COMMAND
}

@DrawableRes
private fun drawableForAotState(worldState: AotWorldState): Int = when (worldState) {
    AotWorldState.COMMAND -> R.drawable.aot_bg_command_levi
    AotWorldState.SORTIE -> R.drawable.aot_bg_sortie_titan
    AotWorldState.WALL_BREACH -> R.drawable.aot_bg_rumbling_push
    AotWorldState.VICTORY -> R.drawable.aot_bg_victory_dawn
    AotWorldState.BARRACKS -> R.drawable.aot_bg_barracks_gear
}

@Composable
fun AotAdaptiveBackdropHost(
    worldState: AotWorldState,
    flareTriggerKey: Int,
    flareColor: Color,
    surgeKey: Int = 0,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AotColors.SurveyObsidian)
    ) {
        Crossfade(
            targetState = worldState,
            animationSpec = tween(durationMillis = 700),
            label = "aot_world_crossfade"
        ) { target ->
            val align = when (target) {
                AotWorldState.VICTORY -> Alignment.BottomCenter
                AotWorldState.WALL_BREACH -> Alignment.CenterStart
                else -> Alignment.Center
            }
            Image(
                painter = painterResource(id = drawableForAotState(target)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = align,
                alpha = when (target) {
                    AotWorldState.SORTIE -> 0.50f
                    AotWorldState.VICTORY -> 0.44f
                    AotWorldState.BARRACKS -> 0.34f
                    else -> 0.24f
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        val scrimBrush = when (worldState) {
            AotWorldState.SORTIE -> Brush.horizontalGradient(
                colors = listOf(Color(0xE0090B0E), Color(0x77090B0E), Color(0x44090B0E))
            )
            AotWorldState.WALL_BREACH -> Brush.verticalGradient(
                colors = listOf(Color(0xD9120605), Color(0x77120605), Color(0xF00A0C0B))
            )
            AotWorldState.VICTORY -> Brush.verticalGradient(
                colors = listOf(Color(0xCC080C16), Color(0x55080C16), Color(0xF00A0C0B))
            )
            else -> Brush.verticalGradient(
                colors = listOf(Color(0xEB0A0C0B), Color(0xB30A0C0B), Color(0xF50A0C0B))
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimBrush)
        )

        AotAtmosphereEffectLayer(
            worldState = worldState,
            flareTriggerKey = flareTriggerKey,
            flareColor = flareColor,
            surgeKey = surgeKey
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AotCommandHudScreen(
    modifier: Modifier,
    state: FutureMeUiModel,
    worldState: AotWorldState,
    onFlareTriggered: (Color) -> Unit,
    onRitualTriggered: (RitualBannerEvent) -> Unit = {},
    onQuickStepChallenge: (Challenge, Double) -> Unit,
    onStepDownChallenge: (Challenge, Double) -> Unit = { _, _ -> },
    onOpenMissionQuickLog: (Challenge) -> Unit,
    onQuickCreatePresetMission: (String, Double, Long, String, ActivityCategory, MeasurementType) -> Unit,
    onOpenCreateChallenge: () -> Unit,
    onStartTimer: (String?, String, ActivityCategory, Boolean) -> Unit,
    onPauseResumeTimer: () -> Unit,
    onCompleteTimer: (Double?) -> Unit,
    onDiscardTimer: () -> Unit,
    onToggleRestMode: () -> Unit,
    onLogIntegrity: (Int) -> Unit,
    onActivateCountToday: (String) -> Unit,
    onOpenBodyMap: () -> Unit = {}
) {
    val haptics = LocalHapticFeedback.current
    val activeChallenges = state.challenges.filter { it.challenge.status == ChallengeStatus.ACTIVE }
    val duelById = remember(state.todayDuelSummary) {
        state.todayDuelSummary?.missionStates?.associateBy { it.challenge.id }.orEmpty()
    }

    val validLogs = remember(state.timeline) { state.timeline.filter { !it.isSuperseded } }
    val expeditionKm = remember(validLogs) {
        validLogs.sumOf { rec ->
            when (rec.measurementType) {
                MeasurementType.STEPS -> rec.quantity / 2000.0
                MeasurementType.TIME_MINUTES -> rec.quantity / 25.0
                MeasurementType.REPETITIONS -> if (rec.category == ActivityCategory.DSA_CODING) rec.quantity * 0.6 else rec.quantity * 0.05
                else -> rec.quantity * 0.25
            }
        }
    }

    val activeTimer = state.activeTimer
    if (activeTimer != null) {
        SortieFocusTimerOverlay(
            modifier = modifier,
            elapsedSeconds = activeTimer.elapsedSeconds,
            sessionTitle = activeTimer.session.title,
            timerState = activeTimer.session.state,
            expeditionKm = expeditionKm,
            onPauseResume = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onPauseResumeTimer()
            },
            onComplete = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onFlareTriggered(AotColors.GoldFlare)
                onRitualTriggered(
                    RitualBannerEvent(
                        title = "SORTIE COMPLETE",
                        subtitle = "${activeTimer.session.title} · +${(activeTimer.elapsedSeconds / 60).coerceAtLeast(1)}m logged",
                        tier = SurveyRankTier.fromProgress(state.usableHistoryDays, 0.5f),
                        accent = AotColors.GoldFlare
                    )
                )
                onCompleteTimer(null)
            },
            onDiscard = onDiscardTimer
        )
        return
    }

    var selectedIntegrity by remember(state.isRestModeToday) {
        mutableIntStateOf(if (state.isRestModeToday) 2 else 4)
    }
    var oathIndex by remember { mutableIntStateOf(LocalDate.now().dayOfMonth % SURVEY_OATHS.size) }

    val dailyCompletionFraction = remember(activeChallenges, duelById) {
        if (activeChallenges.isEmpty()) 0f
        else {
            activeChallenges.map { item ->
                val d = duelById[item.challenge.id]
                val target = (d?.savedRivalTarget ?: item.challenge.startingTarget ?: item.analysis.requiredDailyAverage).coerceAtLeast(1.0)
                val actual = d?.actualQuantity ?: 0.0
                (actual / target).toFloat().coerceIn(0f, 1f)
            }.average().toFloat()
        }
    }

    val rankTier = remember(state.usableHistoryDays, dailyCompletionFraction) {
        SurveyRankTier.fromProgress(state.usableHistoryDays, dailyCompletionFraction)
    }
    val todayPhase = remember {
        val hour = LocalTime.now().hour
        when {
            hour < 12 -> "MORNING WATCH"
            hour < 17 -> "MIDDAY PATROL"
            hour < 21 -> "TWILIGHT SORTIE"
            else -> "NIGHT VIGIL"
        }
    }

    val primaryStudy = remember(activeChallenges) {
        activeChallenges.firstOrNull {
            it.challenge.category == ActivityCategory.DSA_CODING ||
                it.challenge.category == ActivityCategory.COGNITIVE_CHESS
        }?.challenge ?: activeChallenges.firstOrNull()?.challenge
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("aot_command_hud_list"),
        contentPadding = PaddingValues(bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Living Hero Stage
        item {
            val reducedMotion = LocalReducedMotion.current
            val heroScale by if (reducedMotion) {
                remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
            } else {
                val heroDrift = rememberInfiniteTransition(label = "hero_drift")
                heroDrift.animateFloat(
                    initialValue = 1f,
                    targetValue = 1.045f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 18_000, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "hero_ken_burns"
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(236.dp)
                    .clip(RoundedCornerShape(0.dp))
                    .aotStaggeredEntrance(0)
            ) {
                val heroDrawable = if (worldState == AotWorldState.VICTORY) {
                    R.drawable.aot_bg_victory_dawn
                } else {
                    R.drawable.aot_bg_command_levi
                }
                Image(
                    painter = painterResource(id = heroDrawable),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = heroScale
                            scaleY = heroScale
                        }
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color(0x550A0C0B),
                                0.45f to Color(0x330A0C0B),
                                0.85f to Color(0xCC0A0C0B),
                                1.0f to AotColors.SurveyObsidian
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SurveyRankBadge(tier = rankTier, size = 28.dp)
                            Text(
                                text = "${rankTier.title} · ${state.usableHistoryDays}d",
                                style = MaterialTheme.typography.labelMedium,
                                color = rankTier.accent
                            )
                            state.momentumSummary?.let { m ->
                                MomentumShieldPill(
                                    momentumDays = m.currentMomentumDays,
                                    shieldsAvailable = m.shieldsAvailable,
                                    maxShields = m.maxShields
                                )
                            }
                        }
                        Text(
                            text = if (worldState == AotWorldState.VICTORY) {
                                "SECTOR CONQUERED"
                            } else {
                                "SHINZOU WO SASAGEYO"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = AotColors.Parchment
                        )
                        Text(
                            text = "$todayPhase · ${SURVEY_OATHS[oathIndex]}",
                            style = MaterialTheme.typography.labelMedium,
                            color = AotColors.Parchment.copy(alpha = 0.88f),
                            modifier = Modifier.clickable {
                                oathIndex = (oathIndex + 1) % SURVEY_OATHS.size
                            }
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlowingCircularRing(
                            fraction = dailyCompletionFraction,
                            centerPrimary = "${(dailyCompletionFraction * 100).roundToInt()}%",
                            accentColor = if (dailyCompletionFraction >= 1f) AotColors.GoldFlare else AotColors.GreenFlare,
                            size = 64.dp,
                            strokeWidth = 6.dp
                        )
                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onFlareTriggered(AotColors.GoldFlare)
                                onStartTimer(
                                    primaryStudy?.id,
                                    primaryStudy?.title ?: "Deep Focus Sortie",
                                    primaryStudy?.category ?: ActivityCategory.DSA_CODING,
                                    true
                                )
                            },
                            shape = rememberChamferedShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AotColors.GoldFlare,
                                contentColor = AotColors.SurveyObsidian
                            )
                        ) {
                            Icon(Icons.Outlined.Bolt, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Launch Sortie", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 2. Urgent Medical Gate (preserved if high-risk symptoms logged)
        val workedSore = state.workedAndSoreSummary
        if (workedSore?.requiresUrgentMedicalCare == true && workedSore.urgentMedicalMessage != null) {
            item {
                AotChamferedPanel(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    accentTopColor = AotColors.CrimsonFlare,
                    borderColor = AotColors.CrimsonFlare
                ) {
                    Text("URGENT MEDICAL CARE", style = MaterialTheme.typography.labelLarge, color = AotColors.CrimsonFlare)
                    Text(workedSore.urgentMedicalMessage!!, style = MaterialTheme.typography.bodyMedium, color = AotColors.Parchment)
                }
            }
        }

        // 3. Overlapping Live Dashboard Telemetry Strip (Steps + Readiness + Integrity + Expedition)
        item {
            val steps = state.hudSummary?.todayStepsTotal ?: state.preferences.lastHealthStepsToday ?: 0L
            val stepGoal = state.preferences.dailyStepGoal.coerceAtLeast(1_000L)
            val readinessLabel = when {
                selectedIntegrity <= 2 -> "Resupply · Rest"
                state.readinessAssessment?.level == ReadinessLevel.REST_AND_REASSESS -> "Rest & Reassess"
                state.readinessAssessment?.level == ReadinessLevel.INSUFFICIENT_RECOVERY -> "Low Recovery"
                state.readinessAssessment?.level == ReadinessLevel.LIGHTER_SESSION -> "Lighter Session"
                else -> "Ready · Normal"
            }
            val flareAccent = when (worldState) {
                AotWorldState.VICTORY -> AotColors.GoldFlare
                AotWorldState.WALL_BREACH -> AotColors.CrimsonFlare
                else -> AotColors.GreenFlare
            }
            val flareLabel = when (worldState) {
                AotWorldState.VICTORY -> "GOLD FLARE · SECTOR SECURED"
                AotWorldState.WALL_BREACH -> "CRIMSON FLARE · GARRISON RESUPPLY"
                AotWorldState.SORTIE -> "SORTIE ACTIVE"
                else -> "GREEN FLARE · READY FOR SORTIE"
            }

            AotChamferedPanel(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .aotStaggeredEntrance(1),
                accentTopColor = flareAccent,
                borderColor = flareAccent.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = flareLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = flareAccent,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onOpenBodyMap,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Outlined.FitnessCenter, contentDescription = null, modifier = Modifier.size(14.dp), tint = AotColors.TitanEyeCyan)
                        Spacer(Modifier.size(4.dp))
                        Text("Body Map", style = MaterialTheme.typography.labelSmall, color = AotColors.TitanEyeCyan)
                    }
                }

                // Core Dashboard Strip: Steps + Readiness
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp),
                        color = AotColors.SteelSurface,
                        border = BorderStroke(1.dp, AotColors.SteelHairline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.DirectionsWalk, contentDescription = null, tint = AotColors.GreenFlare, modifier = Modifier.size(18.dp))
                            Column {
                                Text("STEPS", style = MaterialTheme.typography.labelSmall, color = AotColors.MutedSage)
                                Text(
                                    text = "$steps / ${stepGoal / 1000}k",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AotColors.Parchment
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp),
                        color = AotColors.SteelSurface,
                        border = BorderStroke(1.dp, AotColors.SteelHairline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Shield, contentDescription = null, tint = AotColors.TitanEyeCyan, modifier = Modifier.size(18.dp))
                            Column {
                                Text("READINESS", style = MaterialTheme.typography.labelSmall, color = AotColors.MutedSage)
                                Text(
                                    text = readinessLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AotColors.Parchment
                                )
                            }
                        }
                    }
                }

                ExpeditionHorizonStrip(totalKm = expeditionKm)

                // Compact Regiment Integrity 1-5 Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "REGIMENT INTEGRITY",
                        style = MaterialTheme.typography.labelSmall,
                        color = AotColors.MutedSage
                    )
                    Spacer(Modifier.weight(1f))
                    (1..5).forEach { level ->
                        val active = selectedIntegrity == level
                        val chipColor = when {
                            active && level <= 2 -> AotColors.CrimsonFlare
                            active -> AotColors.ScoutEmerald
                            else -> AotColors.SteelSurface
                        }
                        Surface(
                            modifier = Modifier
                                .size(width = 30.dp, height = 26.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedIntegrity = level
                                    onLogIntegrity(level)
                                    if (level <= 2 && !state.isRestModeToday) {
                                        onFlareTriggered(AotColors.CrimsonFlare)
                                        onRitualTriggered(
                                            RitualBannerEvent(
                                                title = "GARRISON RESUPPLY",
                                                subtitle = "Integrity $level/5 · Quotas eased without losing progress",
                                                accent = AotColors.CrimsonFlare
                                            )
                                        )
                                        onToggleRestMode()
                                    } else if (level >= 3 && state.isRestModeToday) {
                                        onToggleRestMode()
                                    }
                                },
                            shape = RoundedCornerShape(4.dp),
                            color = chipColor,
                            border = BorderStroke(
                                1.dp,
                                if (active) AotColors.Parchment.copy(alpha = 0.7f) else AotColors.SteelHairline
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("$level", style = MaterialTheme.typography.labelMedium, color = AotColors.Parchment)
                            }
                        }
                    }
                }
            }
        }

        // 3. Art-Banner Mission Cards (MySkills-inspired Mosaic + HabitKit 10-day tiles)
        if (activeChallenges.isEmpty()) {
            item {
                AotChamferedPanel(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .aotStaggeredEntrance(2),
                    accentTopColor = AotColors.GoldFlare
                ) {
                    Text(
                        text = "SET FIRST MISSION",
                        style = MaterialTheme.typography.labelLarge,
                        color = AotColors.GoldFlare
                    )
                    Text(
                        text = "1 tap starts tracking daily volume.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AotColors.MutedSage
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TactileFlareActionButton(
                            label = "+ 1,000 Push-Ups",
                            accentColor = AotColors.GreenFlare,
                            onClick = {
                                onFlareTriggered(AotColors.GreenFlare)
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
                        TactileFlareActionButton(
                            label = "+ 300 DSA Problems",
                            accentColor = AotColors.TitanEyeCyan,
                            onClick = {
                                onFlareTriggered(AotColors.TitanEyeCyan)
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
                        OutlinedButton(
                            onClick = onOpenCreateChallenge,
                            shape = rememberChamferedShape(6.dp)
                        ) {
                            Text("Custom Mission")
                        }
                    }
                }
            }
        } else {
            itemsIndexed(activeChallenges, key = { _, it -> it.challenge.id }) { idx, item ->
                val activeLast10 = remember(validLogs, item.challenge.id) {
                    buildLast10DayFlags(validLogs, item.challenge.id)
                }
                AotArtBannerMissionCard(
                    index = idx,
                    isPrimaryFocus = idx == 0,
                    item = item,
                    duelState = duelById[item.challenge.id],
                    activeLast10Days = activeLast10,
                    onQuickStep = { delta ->
                        val nextActual = (duelById[item.challenge.id]?.actualQuantity ?: 0.0) + delta
                        val target = (duelById[item.challenge.id]?.savedRivalTarget
                            ?: item.challenge.startingTarget
                            ?: item.analysis.requiredDailyAverage).coerceAtLeast(1.0)
                        val clearedNow = nextActual >= target
                        val accent = if (clearedNow) AotColors.GoldFlare else AotColors.GreenFlare
                        onFlareTriggered(accent)
                        onRitualTriggered(
                            RitualBannerEvent(
                                title = if (clearedNow) "SECTOR CLEARED" else "REP LOGGED",
                                subtitle = "${item.challenge.title} · +${delta.roundToInt()} ${item.challenge.unitLabel}",
                                tier = SurveyRankTier.fromProgress(state.usableHistoryDays, (item.challenge.completedQuantity / item.challenge.targetQuantity.coerceAtLeast(1.0)).toFloat()),
                                accent = accent
                            )
                        )
                        onQuickStepChallenge(item.challenge, delta)
                    },
                    onStepDown = { decrement ->
                        onStepDownChallenge(item.challenge, decrement)
                    },
                    onOpenCustom = { onOpenMissionQuickLog(item.challenge) },
                    onActivateCountToday = { onActivateCountToday(item.challenge.id) }
                )
            }
        }
    }
}

private fun buildLast10DayFlags(logs: List<ActivityRecord>, challengeId: String): List<Boolean> {
    val today = LocalDate.now()
    val hitDates = logs
        .asSequence()
        .filter { it.challengeId == challengeId && it.quantity > 0.0 }
        .map { TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId) }
        .toSet()
    return (9L downTo 0L).map { offset -> hitDates.contains(today.minusDays(offset)) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AotArtBannerMissionCard(
    index: Int,
    isPrimaryFocus: Boolean,
    item: ChallengeWithAnalysis,
    duelState: MissionDuelDayState?,
    activeLast10Days: List<Boolean>,
    onQuickStep: (Double) -> Unit,
    onStepDown: (Double) -> Unit,
    onOpenCustom: () -> Unit,
    onActivateCountToday: () -> Unit
) {
    val ch = item.challenge
    val isCognitive = ch.category == ActivityCategory.DSA_CODING || ch.category == ActivityCategory.COGNITIVE_CHESS
    val todayTarget = (duelState?.savedRivalTarget ?: ch.startingTarget ?: item.analysis.requiredDailyAverage).coerceAtLeast(1.0)
    val todayActual = duelState?.actualQuantity ?: 0.0
    val todayFraction = (todayActual / todayTarget).toFloat().coerceIn(0f, 1f)
    val wonToday = todayActual >= todayTarget

    val accent = when {
        wonToday -> AotColors.GoldFlare
        isCognitive -> AotColors.TitanEyeCyan
        else -> AotColors.GreenFlare
    }
    val breathingAlpha = rememberBreathingPulseAlpha(enabled = isPrimaryFocus && !wonToday)
    val borderColor by animateColorAsState(
        targetValue = when {
            wonToday -> AotColors.GoldFlare.copy(alpha = 0.78f)
            isPrimaryFocus -> accent.copy(alpha = breathingAlpha)
            else -> AotColors.SteelHairline
        },
        animationSpec = tween(300),
        label = "card_border"
    )
    val bannerArt = if (isCognitive) R.drawable.aot_bg_sortie_titan else R.drawable.aot_bg_rumbling_push
    val missionTier = SurveyRankTier.fromProgress(
        activeDays = activeLast10Days.count { it },
        completionFraction = (ch.completedQuantity / ch.targetQuantity.coerceAtLeast(1.0)).toFloat()
    )
    var slashKey by remember { mutableIntStateOf(0) }
    var recoilKey by remember { mutableIntStateOf(0) }
    val primarySteps = if (isCognitive) listOf(1.0, 5.0) else listOf(10.0, 25.0)
    val downStep = if (isCognitive) 1.0 else 5.0
    val remainingToday = (todayTarget - todayActual).coerceAtLeast(0.0)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .aotStaggeredEntrance(index + 2)
            .tactileRecoil(recoilKey)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = if (wonToday) Color(0xEB151812) else Color(0xEB101412),
            border = BorderStroke(1.dp, borderColor)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Exposed Cropped Art Banner Header (MySkills style)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(86.dp)
                        .clickable(onClick = onOpenCustom)
                ) {
                    Image(
                        painter = painterResource(id = bannerArt),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color(0x440A0C0B),
                                    0.55f to Color(0x880E1210),
                                    1.0f to Color(0xFF101412)
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            SurveyRankBadge(tier = missionTier, size = 30.dp)
                            Column {
                                Text(
                                    text = if (isCognitive) "RECON · COGNITIVE" else "ODM BLADE · PHYSICAL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                                Text(
                                    text = ch.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AotColors.Parchment
                                )
                            }
                        }

                        AnimatedContent(
                            targetState = todayActual.roundToInt(),
                            transitionSpec = {
                                (slideInVertically { -it / 2 } + fadeIn()) togetherWith
                                    (slideOutVertically { it / 2 } + fadeOut())
                            },
                            label = "rep_counter"
                        ) { count ->
                            Text(
                                text = "$count / ${todayTarget.roundToInt()} ${ch.unitLabel}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                    }
                }

                // Compact Tactical Body: ODM Blade Gauge + 10-Day HabitKit Tiles + Tactile Burst Buttons
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OdmBladeProgressBar(
                        progressFraction = todayFraction,
                        accentColor = accent,
                        segments = 6
                    )

                    MiniConsistencyTiles(
                        activeLast10Days = activeLast10Days,
                        accentColor = accent
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Total ${ch.completedQuantity.roundToInt()} / ${ch.targetQuantity.roundToInt()} · ${item.analysis.remainingDays}d left",
                            style = MaterialTheme.typography.bodySmall,
                            color = AotColors.MutedSage
                        )
                        if (wonToday) {
                            Text(
                                text = "CLEARED",
                                style = MaterialTheme.typography.labelSmall,
                                color = AotColors.GoldFlare
                            )
                        }
                    }

                    if (duelState?.status == MissionDayStatus.EXCLUDED_STARTS_TOMORROW) {
                        OutlinedButton(
                            onClick = onActivateCountToday,
                            shape = rememberChamferedShape(6.dp)
                        ) {
                            Text("Activate Today (${todayTarget.roundToInt()} ${ch.unitLabel})")
                        }
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            primarySteps.forEach { step ->
                                TactileFlareActionButton(
                                    label = "+${step.roundToInt()}",
                                    accentColor = accent,
                                    onClick = {
                                        slashKey += 1
                                        recoilKey += 1
                                        onQuickStep(step)
                                    }
                                )
                            }
                            if (remainingToday > 0.0 && primarySteps.none { it.roundToInt() == remainingToday.roundToInt() }) {
                                TactileFlareActionButton(
                                    label = "Finish +${remainingToday.roundToInt()}",
                                    accentColor = AotColors.GoldFlare,
                                    onClick = {
                                        slashKey += 1
                                        recoilKey += 1
                                        onQuickStep(remainingToday)
                                    }
                                )
                            }
                            if (todayActual > 0.0) {
                                OutlinedButton(
                                    onClick = {
                                        recoilKey += 1
                                        onStepDown(minOf(downStep, todayActual))
                                    },
                                    shape = rememberChamferedShape(6.dp),
                                    border = BorderStroke(1.dp, AotColors.CrimsonFlare.copy(alpha = 0.6f))
                                ) {
                                    Text("-${minOf(downStep, todayActual).roundToInt()}", color = AotColors.CrimsonFlare)
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenCustom,
                                shape = rememberChamferedShape(6.dp),
                                border = BorderStroke(1.dp, AotColors.SteelHairline)
                            ) {
                                Text("Custom", color = AotColors.Parchment)
                            }
                        }
                    }
                }
            }
        }

        BladeSlashWipeOverlay(
            triggerKey = slashKey,
            color = accent,
            modifier = Modifier.matchParentSize()
        )
    }
}

@Composable
private fun SortieFocusTimerOverlay(
    modifier: Modifier,
    elapsedSeconds: Long,
    sessionTitle: String,
    timerState: TimerState,
    expeditionKm: Double,
    onPauseResume: () -> Unit,
    onComplete: () -> Unit,
    onDiscard: () -> Unit
) {
    val mins = elapsedSeconds / 60L
    val secs = elapsedSeconds % 60L
    val formatted = String.format(Locale.US, "%02d:%02d", mins, secs)
    val blockTargetSec = 25 * 60f
    val ringFraction = ((elapsedSeconds % blockTargetSec.toLong()) / blockTargetSec).coerceIn(0.03f, 1f)
    val pulseAlpha = rememberBreathingPulseAlpha(enabled = timerState == TimerState.RUNNING)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .testTag("aot_sortie_overlay"),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "EXPEDITION SORTIE IN PROGRESS",
                style = MaterialTheme.typography.labelLarge,
                color = AotColors.TitanEyeCyan
            )
            Text(
                text = sessionTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = AotColors.Parchment
            )
            ExpeditionHorizonStrip(totalKm = expeditionKm + (elapsedSeconds / 1500.0))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(224.dp)) {
                val stroke = 10.dp.toPx()
                drawArc(
                    color = AotColors.SteelHairline.copy(alpha = 0.45f),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Butt)
                )
                drawArc(
                    color = AotColors.TitanEyeCyan.copy(alpha = pulseAlpha * 0.45f),
                    startAngle = 135f,
                    sweepAngle = 270f * ringFraction,
                    useCenter = false,
                    style = Stroke(width = stroke * 1.9f, cap = StrokeCap.Butt)
                )
                drawArc(
                    color = if (timerState == TimerState.RUNNING) AotColors.TitanEyeCyan else AotColors.GoldFlare,
                    startAngle = 135f,
                    sweepAngle = 270f * ringFraction,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Butt)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = formatted,
                    style = MaterialTheme.typography.displayLarge,
                    color = AotColors.Parchment
                )
                Text(
                    text = if (timerState == TimerState.RUNNING) "ODM GAS FLOWING" else "HOLDING POSITION",
                    style = MaterialTheme.typography.labelMedium,
                    color = AotColors.TitanEyeCyan
                )
            }
        }

        AotChamferedPanel(
            accentTopColor = AotColors.GoldFlare,
            borderColor = AotColors.GoldFlare.copy(alpha = 0.5f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onPauseResume,
                    shape = rememberChamferedShape(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (timerState == TimerState.RUNNING) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        tint = AotColors.Parchment
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = if (timerState == TimerState.RUNNING) "Pause" else "Resume",
                        color = AotColors.Parchment
                    )
                }
                Button(
                    onClick = onComplete,
                    shape = rememberChamferedShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AotColors.GoldFlare,
                        contentColor = AotColors.SurveyObsidian
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Complete & Log", fontWeight = FontWeight.Bold)
                }
            }
            TextButton(
                onClick = onDiscard,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Retreat / Discard Sortie", color = AotColors.CrimsonFlare)
            }
        }
    }
}
