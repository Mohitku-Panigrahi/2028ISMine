package com.futureme.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.futureme.app.FutureMeUiModel
import com.futureme.app.R
import com.futureme.core.domain.TimezoneDateRange
import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.DayConsistencyState
import com.futureme.core.model.InsightSeverity
import com.futureme.core.model.MomentumDayBadgeStatus
import com.futureme.core.ui.components.FutureMeCard
import com.futureme.core.ui.components.MomentumShieldPill
import com.futureme.core.ui.components.ObsidianGlassPanel
import com.futureme.core.ui.components.SquareContributionMatrix
import com.futureme.core.ui.theme.AotColors
import com.futureme.core.ui.theme.FutureMeColors
import com.futureme.core.ui.theme.LocalReducedMotion
import java.time.LocalDate

enum class EvolutionSubTab(val label: String) {
    OVERVIEW("Overview & Growth"),
    BOOK_AND_BATTLE_LOG("The Book · Battle Log")
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ProgressScreen(
    modifier: Modifier,
    state: FutureMeUiModel,
    selectedSubTab: EvolutionSubTab = EvolutionSubTab.OVERVIEW,
    onSelectSubTab: (EvolutionSubTab) -> Unit = {},
    onQuickLog: () -> Unit = {},
    onOpenQuickLogForDaysAgo: (Long) -> Unit = {},
    onStartTimer: (String?, String, ActivityCategory, Boolean) -> Unit = { _, _, _, _ -> },
    onPauseResumeTimer: () -> Unit = {},
    onCompleteTimer: (Double?) -> Unit = {},
    onDiscardTimer: () -> Unit = {},
    onCorrectActivity: (ActivityRecord, Double, String?) -> Unit = { _, _, _ -> },
    onOpenRecordBenchmark: () -> Unit = {},
    onSaveBookReflection: (String, String) -> Unit = { _, _ -> }
) {
    val reducedMotion = LocalReducedMotion.current
    var selectedDaysAgo by remember { mutableStateOf<Long?>(null) }
    val subTabHeader: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = Color(0xEB101412)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.aot_bg_victory_dawn),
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
                                    0.0f to Color(0x550A0C0B),
                                    0.55f to Color(0x990E1210),
                                    1.0f to Color(0xF00A0C0B)
                                )
                            )
                    )
                    Text(
                        text = "Chronicle",
                        style = MaterialTheme.typography.titleLarge,
                        color = AotColors.Parchment,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EvolutionSubTab.entries.forEach { tab ->
                    FilterChip(
                        selected = selectedSubTab == tab,
                        onClick = { onSelectSubTab(tab) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    }

    AnimatedContent(
        targetState = selectedSubTab,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(tween(1)) togetherWith fadeOut(tween(1))
            } else {
                fadeIn(tween(180)) togetherWith fadeOut(tween(140))
            }
        },
        label = "chronicle_subtab"
    ) { tab ->
        if (tab == EvolutionSubTab.BOOK_AND_BATTLE_LOG) {
            ActivityTimelineScreen(
                modifier = modifier,
                state = state,
                onQuickLog = onQuickLog,
                onStartTimer = onStartTimer,
                onPauseResumeTimer = onPauseResumeTimer,
                onCompleteTimer = onCompleteTimer,
                onDiscardTimer = onDiscardTimer,
                onCorrectActivity = onCorrectActivity,
                headerContent = subTabHeader,
                onSaveBookReflection = onSaveBookReflection
            )
        } else {
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 6.dp, bottom = 116.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { subTabHeader() }

                state.hudSummary?.let { hud ->
                    item {
                        ObsidianGlassPanel(glowAccent = FutureMeColors.Signal) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("28-Day Sector Map", style = MaterialTheme.typography.titleMedium)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    state.momentumSummary?.let { m ->
                                        MomentumShieldPill(
                                            momentumDays = m.currentMomentumDays,
                                            shieldsAvailable = m.shieldsAvailable,
                                            maxShields = m.maxShields
                                        )
                                    }
                                    Text(
                                        "${hud.disciplineSummary.distinctActiveDays}d active",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = FutureMeColors.Signal
                                    )
                                }
                            }
                            val badges = state.momentumSummary?.recentDayBadges.orEmpty()
                            val tileColors = hud.activityDensityMatrix28.mapIndexed { idx, hits ->
                                val bStatus = badges.getOrNull(idx)?.status
                                when {
                                    bStatus == MomentumDayBadgeStatus.REST || bStatus == MomentumDayBadgeStatus.SHIELD_SAVED ->
                                        AotColors.TitanEyeCyan
                                    hits >= 2 || bStatus == MomentumDayBadgeStatus.CONQUERED ->
                                        AotColors.GoldFlare
                                    hits == 1 -> AotColors.GreenFlare
                                    else -> AotColors.SteelSurface
                                }
                            }
                            listOf(0..13, 14..27).forEach { range ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    range.forEach { globalIdx ->
                                        val tileColor = tileColors.getOrElse(globalIdx) { AotColors.SteelSurface }
                                        val daysAgo = (27 - globalIdx).toLong()
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(18.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(tileColor)
                                                .border(
                                                    width = if (daysAgo == 0L) 1.dp else 0.5.dp,
                                                    color = if (daysAgo == 0L) AotColors.Parchment else AotColors.SteelHairline,
                                                    shape = RoundedCornerShape(3.dp)
                                                )
                                                .clickable { selectedDaysAgo = daysAgo }
                                                .testTag("sector_tile_$daysAgo")
                                        )
                                    }
                                }
                            }
                            Text(
                                "Tap any tile to inspect or backfill.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

        item {
            val validLogs = state.timeline.filter { !it.isSuperseded }
            val physicalCount = validLogs.count { it.category == ActivityCategory.STRENGTH || it.category == ActivityCategory.MOBILITY_FLEXIBILITY }
            val walkingCount = validLogs.count { it.category == ActivityCategory.WALKING_CARDIO }
            val cognitiveCount = validLogs.count { it.category == ActivityCategory.DSA_CODING || it.category == ActivityCategory.COGNITIVE_CHESS }
            val coordDisciplineCount = validLogs.count { it.category == ActivityCategory.COORDINATION || it.category == ActivityCategory.DISCIPLINE || it.category == ActivityCategory.HABIT }

            ObsidianGlassPanel(glowAccent = FutureMeColors.Promise) {
                Text("Records by Area (Real Logs Only)", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Physical: $physicalCount · Cardio: $walkingCount · DSA/Mind: $cognitiveCount · Discipline: $coordDisciplineCount",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FutureMeColors.Promise
                )
            }
        }

        state.evolutionOverview?.let { evo ->
            item {
                ObsidianGlassPanel(glowAccent = FutureMeColors.Signal) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "BENCHMARKS & CONSISTENCY",
                            style = MaterialTheme.typography.labelLarge,
                            color = FutureMeColors.Signal,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        OutlinedButton(
                            onClick = onOpenRecordBenchmark,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        ) {
                            Text("Record Benchmark", maxLines = 1)
                        }
                    }
                    Text("Activity: ${evo.activitySummary}", style = MaterialTheme.typography.bodyMedium)
                    Text("Consistency: ${evo.consistencySummary}", style = MaterialTheme.typography.bodyMedium, color = FutureMeColors.Promise)
                    if (evo.improvementComparisons.isEmpty()) {
                        Text(
                            "Repeat after 14–28d to compare.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        evo.improvementComparisons.forEach { comp ->
                            Text(
                                "${comp.title}: ${comp.sufficiencyNote}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (comp.isComparable) FutureMeColors.EmeraldGlow else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        val snapshot = state.intelligenceSnapshot
        if (snapshot != null && snapshot.evaluationReport != null && state.usableHistoryDays >= state.preferences.forecastMinDays) {
            snapshot.evaluationReport?.let { eval ->
                item {
                    FutureMeCard {
                        Text("Trajectory Evaluation", style = MaterialTheme.typography.titleMedium)
                        Text(eval.summary, style = MaterialTheme.typography.bodyMedium, color = FutureMeColors.Promise)
                    }
                }
            }
        }

        if (snapshot != null && snapshot.forecastsByChallengeId.values.any { it.isSufficient }) {
            item {
                Text("Goal Forecast Bands", style = MaterialTheme.typography.titleLarge)
            }
            items(snapshot.forecastsByChallengeId.values.filter { it.isSufficient }, key = { "fc_${it.challengeId}" }) { fc ->
                FutureMeCard {
                    Text(fc.challengeTitle, style = MaterialTheme.typography.titleMedium)
                    val opt = fc.optimisticDateIso ?: "-"
                    val likely = fc.likelyDateIso ?: "Pace too low"
                    val cons = fc.conservativeDateIso ?: "Beyond horizon"
                    Text(
                        "Likely: $likely ($opt – $cons) · ${fc.confidence.name}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FutureMeColors.Signal
                    )
                    Text(
                        "14d avg: ${String.format("%.1f", fc.trailing14DayMean)}/day · Trend: ${fc.trendDirection.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (snapshot != null && snapshot.insights.isNotEmpty()) {
            item {
                Text("Insights", style = MaterialTheme.typography.titleLarge)
            }
            items(snapshot.insights, key = { it.id }) { insight ->
                val accent = when (insight.severity) {
                    InsightSeverity.POSITIVE -> FutureMeColors.Signal
                    InsightSeverity.ATTENTION -> FutureMeColors.Rest
                    InsightSeverity.NEUTRAL -> FutureMeColors.Promise
                }
                FutureMeCard {
                    Text(insight.title, style = MaterialTheme.typography.titleMedium, color = accent)
                    Text(insight.summary, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "${insight.explanation} (${insight.traceableRecordIds.size} records)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        state.muscleBalance?.let { mb ->
            item {
                FutureMeCard {
                    Text("14-Day Strength Balance", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Push: ${mb.pushScore.toInt()} · Pull: ${mb.pullScore.toInt()} · Lower: ${mb.lowerBodyScore.toInt()} weighted sets",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FutureMeColors.Promise
                    )
                    mb.imbalanceNotice?.let { notice ->
                        Text(notice, style = MaterialTheme.typography.bodySmall, color = FutureMeColors.Rest)
                    }
                }
            }
        }

        if (state.personalRecords.isNotEmpty()) {
            item {
                Text("Personal Records", style = MaterialTheme.typography.titleLarge)
            }
            items(state.personalRecords, key = { "${it.exerciseTitle}_${it.unitLabel}" }) { pr ->
                FutureMeCard {
                    Text(pr.exerciseTitle, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Best: ${pr.maxSingleQuantity.toInt()} ${pr.unitLabel}" +
                            (pr.maxWeightKg?.let { " · ${it}kg" } ?: ""),
                        style = MaterialTheme.typography.bodyMedium,
                        color = FutureMeColors.Signal
                    )
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    selectedDaysAgo?.let { daysAgo ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val targetDate = LocalDate.now().minusDays(daysAgo)
        val dayLogs = state.timeline.filter {
            !it.isSuperseded && TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId) == targetDate
        }
        val dayBadge = state.momentumSummary?.recentDayBadges?.getOrNull((27L - daysAgo).toInt())
        ModalBottomSheet(
            onDismissRequest = { selectedDaysAgo = null },
            sheetState = sheetState,
            containerColor = FutureMeColors.VoidPanel
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(targetDate.toString(), style = MaterialTheme.typography.titleLarge, color = FutureMeColors.Signal)
                    Text(
                        text = dayBadge?.status?.name?.replace('_', ' ') ?: "OPEN",
                        style = MaterialTheme.typography.labelMedium,
                        color = AotColors.GoldFlare
                    )
                }
                if (dayLogs.isEmpty()) {
                    Text(
                        "No entries logged.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    dayLogs.forEach { rec ->
                        Text(
                            "• ${rec.title}: ${rec.quantity.toInt()} ${rec.unitLabel}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Button(
                    onClick = {
                        selectedDaysAgo = null
                        onOpenQuickLogForDaysAgo(daysAgo)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (daysAgo == 0L) "+ Log Today" else "+ Backfill (${daysAgo}d ago)")
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}
