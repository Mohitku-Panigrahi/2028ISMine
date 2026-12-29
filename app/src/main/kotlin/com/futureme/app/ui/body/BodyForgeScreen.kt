package com.futureme.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.futureme.app.FutureMeUiModel
import com.futureme.core.domain.LadderWorkoutCalculator
import com.futureme.core.domain.ProtocolCalculationSummary
import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.AnatomicalMuscleMeta
import com.futureme.core.model.BodyZone
import com.futureme.core.model.BodyZoneSummary
import com.futureme.core.model.EvidenceTier
import com.futureme.core.model.ExerciseDefinition
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.MuscleReadinessState
import com.futureme.core.model.SorenessRestGuidance
import com.futureme.core.model.TechniqueCategory
import com.futureme.core.model.TechniqueItem
import com.futureme.core.model.TrainingLoadState
import com.futureme.core.ui.components.AnatomicalMusclePath
import com.futureme.core.ui.components.BodyScannerViewport
import com.futureme.core.ui.components.FutureMeCard
import com.futureme.core.ui.components.ObsidianGlassPanel
import com.futureme.core.ui.theme.FutureMeColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private enum class ForgeSubTab(val label: String) {
    AVATAR_SCANNER("Avatar Scanner"),
    TECHNIQUE_ARCHIVE("Technique Archive"),
    REGENERATION("Regeneration")
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun BodyForgeScreen(
    modifier: Modifier,
    state: FutureMeUiModel,
    onQuickLogExercise: (ExerciseDefinition) -> Unit,
    onLogProtocolSession: (TechniqueItem, ProtocolCalculationSummary, Int) -> Unit,
    onStartProtocolTimer: (TechniqueItem) -> Unit,
    onAdoptTechniqueAsQuest: (TechniqueItem) -> Unit,
    onOpenRecoveryCheckIn: () -> Unit,
    onOpenSorenessCheckIn: () -> Unit = {},
    onConfirmSorenessRest: (List<String>) -> Unit = {},
    onOpenBodyMeasurement: () -> Unit = {}
) {
    var activeTab by remember { mutableStateOf(ForgeSubTab.AVATAR_SCANNER) }
    var selectedZone by remember { mutableStateOf<BodyZone?>(null) }
    var selectedPath by remember { mutableStateOf<AnatomicalMusclePath?>(null) }
    var selectedStructure by remember { mutableStateOf<AnatomicalMuscleMeta?>(null) }
    var selectedAncillary by remember { mutableStateOf<AnatomicalMuscleMeta?>(null) }
    var categoryFilter by remember { mutableStateOf<TechniqueCategory?>(null) }
    var tierFilter by remember { mutableStateOf<EvidenceTier?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var inspectedProtocolTechnique by remember { mutableStateOf<TechniqueItem?>(null) }

    val summaries = state.bodyZoneSummaries
    val calculator = remember { LadderWorkoutCalculator() }
    val listState = rememberLazyListState()

    LaunchedEffect(activeTab) {
        listState.scrollToItem(0)
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("forge_lazy_list"),
        contentPadding = PaddingValues(top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(top = 8.dp)) {
                Text(
                    text = "Body & Training Lab",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ForgeSubTab.entries.forEach { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(tab.label) },
                        modifier = Modifier.testTag("forge_tab_${tab.name}")
                    )
                }
            }
        }

        when (activeTab) {
            ForgeSubTab.AVATAR_SCANNER -> {
                item {
                    ObsidianGlassPanel(glowAccent = FutureMeColors.Promise) {
                        BodyScannerViewport(
                            summaries = summaries,
                            selectedZone = selectedZone,
                            selectedStructure = selectedStructure ?: selectedAncillary,
                            onZoneSelected = { zone, path, structure ->
                                selectedZone = zone
                                selectedPath = path
                                selectedStructure = structure
                                selectedAncillary = null
                            },
                            onAncillaryStructureTapped = { structure ->
                                selectedZone = null
                                selectedPath = null
                                selectedStructure = null
                                selectedAncillary = structure
                            }
                        )
                    }
                }

                selectedAncillary?.let { ancillary ->
                    item {
                        FutureMeCard {
                            Text(
                                text = "${ancillary.displayName} (${ancillary.anatomicalRegion})",
                                style = MaterialTheme.typography.titleMedium,
                                color = FutureMeColors.Promise
                            )
                            Text(
                                text = "Ancillary muscle (${ancillary.id}) — outside the 12 workout zones.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(onClick = { selectedAncillary = null }) {
                                Text("Clear")
                            }
                        }
                    }
                }

                // Step 5: Worked Load vs Morning Soreness (0-3) & Urgent Medical Gate
                item {
                    val ws = state.workedAndSoreSummary
                    ObsidianGlassPanel(
                        glowAccent = if (ws?.requiresUrgentMedicalCare == true) FutureMeColors.DarkCrimson else FutureMeColors.Rest
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("WORKED & SORENESS (0–3)", style = MaterialTheme.typography.labelLarge, color = FutureMeColors.Rest)
                            OutlinedButton(onClick = onOpenSorenessCheckIn) {
                                Text("Log Soreness")
                            }
                        }

                        if (ws?.requiresUrgentMedicalCare == true && ws.urgentMedicalMessage != null) {
                            Surface(
                                color = FutureMeColors.DarkCrimson.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, FutureMeColors.DarkCrimson)
                            ) {
                                Text(
                                    text = ws.urgentMedicalMessage!!,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        val workedText = if (ws == null || ws.workedZonesRecently.isEmpty()) {
                            "Worked recently: None logged in last 48h"
                        } else {
                            "Worked recently: ${ws.workedZonesRecently.joinToString(", ") { it.displayName }}"
                        }
                        Text(workedText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)

                        val guidances = ws?.zoneGuidance.orEmpty()
                        if (guidances.isEmpty()) {
                            Text(
                                "Soreness not logged today (load does not confirm recovery).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            guidances.forEach { g ->
                                Text(
                                    "${g.zone.displayName}: ${g.guidance.label}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (g.score >= 2) FutureMeColors.Signal else FutureMeColors.Promise
                                )
                            }
                            if (ws != null && ws.suggestedRestMissionIds.isNotEmpty() && !ws.requiresUrgentMedicalCare) {
                                Button(onClick = { onConfirmSorenessRest(ws.suggestedRestMissionIds) }) {
                                    Text("Confirm Rest Today (${ws.suggestedRestMissionIds.size} suggested)")
                                }
                            }
                        }
                    }
                }

                // Step 5: Optional Local Body Stats (Indian BMI cut-offs)
                item {
                    val bs = state.bodyStatsSummary
                    FutureMeCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Body Stats (Local Only)", style = MaterialTheme.typography.titleMedium)
                            OutlinedButton(onClick = onOpenBodyMeasurement) {
                                Text(if (bs?.latestWeightKg == null) "Add Stats" else "Update")
                            }
                        }
                        if (bs == null || (bs.latestWeightKg == null && bs.latestHeightCm == null)) {
                            Text(
                                "Optional local weight & height.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val weightLine = buildList {
                                bs.latestWeightKg?.let { add("Weight: $it kg") }
                                bs.weightDeltaKg?.let { d ->
                                    add("Trend: ${if (d >= 0) "+" else ""}$d kg")
                                }
                                bs.latestHeightCm?.let { add("Height: $it cm") }
                            }.joinToString(" · ")
                            if (weightLine.isNotBlank()) {
                                Text(weightLine, style = MaterialTheme.typography.bodyMedium, color = FutureMeColors.Promise)
                            }
                            if (bs.bmi != null && bs.bmiCategory != null) {
                                Text(
                                    "BMI ${bs.bmi} · ${bs.bmiCategory!!.label}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = FutureMeColors.Signal
                                )
                            }
                            Text(
                                bs.disclaimer,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                val activeZones = BodyZone.entries
                    .mapNotNull { summaries[it] }
                    .filter { it.loadState != TrainingLoadState.NO_DATA }

                if (activeZones.isEmpty()) {
                    item {
                        FutureMeCard {
                            Text("No Body Zone activity yet", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Tap a muscle or zone chip to log a workout.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(activeZones, key = { it.zone.name }) { summary ->
                        BodyZoneMiniRowCard(
                            summary = summary,
                            onClick = { selectedZone = summary.zone; selectedPath = null }
                        )
                    }
                }
            }

            ForgeSubTab.TECHNIQUE_ARCHIVE -> {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Search ladder, superset, progression, mobility...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("technique_search_input")
                    )
                }

                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = categoryFilter == null,
                            onClick = { categoryFilter = null },
                            label = { Text("All Types") }
                        )
                        TechniqueCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = categoryFilter == cat,
                                onClick = { categoryFilter = cat },
                                label = { Text(cat.label) }
                            )
                        }
                    }
                }

                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = tierFilter == null,
                            onClick = { tierFilter = null },
                            label = { Text("Any Evidence") }
                        )
                        EvidenceTier.entries.forEach { tier ->
                            FilterChip(
                                selected = tierFilter == tier,
                                onClick = { tierFilter = tier },
                                label = { Text(evidenceTierShortLabel(tier)) }
                            )
                        }
                    }
                }

                val filtered = state.techniques.filter { tech ->
                    val matchesCat = categoryFilter == null || tech.techniqueCategory == categoryFilter
                    val matchesTier = tierFilter == null || tech.evidenceTier == tierFilter
                    val q = searchQuery.trim().lowercase()
                    val matchesQuery = q.isBlank() ||
                        tech.title.lowercase().contains(q) ||
                        tech.summary.lowercase().contains(q) ||
                        tech.targetBodyZones.any { it.displayName.lowercase().contains(q) }
                    matchesCat && matchesTier && matchesQuery
                }

                items(filtered, key = { it.id }) { tech ->
                    TechniqueArchiveCard(
                        tech = tech,
                        calculator = calculator,
                        onOpenBuilder = { inspectedProtocolTechnique = tech },
                        onStartTimer = { onStartProtocolTimer(tech) },
                        onAdoptAsQuest = { onAdoptTechniqueAsQuest(tech) }
                    )
                }
            }

            ForgeSubTab.REGENERATION -> {
                item {
                    ObsidianGlassPanel(glowAccent = FutureMeColors.Rest) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Systemic Readiness", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = state.readinessAssessment?.headline ?: "Log check-ins & workouts",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = FutureMeColors.Rest
                                )
                            }
                            OutlinedButton(onClick = onOpenRecoveryCheckIn) {
                                Text("Check-In")
                            }
                        }
                        state.readinessAssessment?.let { r ->
                            Text(r.guidance, style = MaterialTheme.typography.bodyMedium)
                            if (r.missingSignals.isNotEmpty()) {
                                Text(
                                    "Missing optional signals: ${r.missingSignals.joinToString(", ")}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = FutureMeColors.MutedSlate
                                )
                            }
                        }
                    }
                }

                item {
                    FutureMeCard {
                        Text(
                            "Transparent Muscle Readiness Policy",
                            style = MaterialTheme.typography.titleMedium,
                            color = FutureMeColors.Promise
                        )
                        Text(
                            "These estimates combine logged zone load, time elapsed, check-ins, and optional Health Connect sleep/HR. The app never measures biological tissue healing directly and never declares fixed 48h automatic clearance. All rest or training suggestions remain optional.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(BodyZone.entries, key = { it.name }) { zone ->
                    val summary = summaries[zone]
                    if (summary != null) {
                        BodyZoneMiniRowCard(
                            summary = summary,
                            onClick = { selectedZone = zone; selectedPath = null }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(84.dp)) }
    }

    // Body-Zone Inspector Modal Sheet
    selectedZone?.let { zone ->
        val summary = summaries[zone]
        if (summary != null) {
            BodyZoneInspectorSheet(
                summary = summary,
                tappedPath = selectedPath,
                tappedStructure = selectedStructure,
                onDismiss = { selectedZone = null; selectedPath = null; selectedStructure = null },
                onLogExercise = { ex ->
                    selectedZone = null
                    selectedPath = null
                    selectedStructure = null
                    onQuickLogExercise(ex)
                },
                onFilterTechniquesForZone = {
                    selectedZone = null
                    selectedPath = null
                    selectedStructure = null
                    searchQuery = zone.displayName
                    activeTab = ForgeSubTab.TECHNIQUE_ARCHIVE
                }
            )
        }
    }

    // Protocol & Ladder Builder Sheet
    inspectedProtocolTechnique?.let { tech ->
        tech.protocolSpec?.let { spec ->
            ProtocolBuilderSheet(
                technique = tech,
                protocol = spec,
                calculator = calculator,
                onDismiss = { inspectedProtocolTechnique = null },
                onLogCompletedRun = { calc, customRounds ->
                    inspectedProtocolTechnique = null
                    onLogProtocolSession(tech, calc, customRounds)
                },
                onStartTimer = {
                    inspectedProtocolTechnique = null
                    onStartProtocolTimer(tech)
                },
                onConvertToQuest = {
                    inspectedProtocolTechnique = null
                    onAdoptTechniqueAsQuest(tech)
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BodyZoneMiniRowCard(
    summary: BodyZoneSummary,
    onClick: () -> Unit
) {
    val loadColor = when (summary.loadState) {
        TrainingLoadState.HIGH -> FutureMeColors.DarkCrimson
        TrainingLoadState.MODERATE -> FutureMeColors.Signal
        TrainingLoadState.LOW -> Color(0xFF3B82F6)
        TrainingLoadState.NO_DATA -> FutureMeColors.MutedSlate
    }
    val readyColor = when (summary.readinessEstimate.readinessState) {
        MuscleReadinessState.RECOVERY_IN_PROGRESS -> FutureMeColors.DarkCrimson
        MuscleReadinessState.LIGHTER_ACTIVITY_SUGGESTED -> FutureMeColors.Signal
        MuscleReadinessState.READINESS_FAVOURABLE -> Color(0xFF14B8A6)
        MuscleReadinessState.INSUFFICIENT_DATA -> FutureMeColors.MutedSlate
    }

    FutureMeCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "${summary.zone.code} · ${summary.zone.displayName}",
                    style = MaterialTheme.typography.titleMedium
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Load: ${summary.loadState.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = loadColor
                    )
                    Text(
                        "Readiness: ${summary.readinessEstimate.readinessState.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = readyColor
                    )
                }
                Text(
                    summary.readinessEstimate.suggestion,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(onClick = onClick) {
                Text("Inspect")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun BodyZoneInspectorSheet(
    summary: BodyZoneSummary,
    tappedPath: AnatomicalMusclePath?,
    tappedStructure: AnatomicalMuscleMeta?,
    onDismiss: () -> Unit,
    onLogExercise: (ExerciseDefinition) -> Unit,
    onFilterTechniquesForZone: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val formatter = remember { DateTimeFormatter.ofPattern("dd MMM · HH:mm") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = FutureMeColors.VoidPanel
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "${summary.zone.displayName.uppercase()} — ${summary.zone.code}",
                style = MaterialTheme.typography.titleLarge,
                color = FutureMeColors.Signal
            )
            tappedStructure?.let { structure ->
                Text(
                    text = "Selected 3D muscle: ${structure.displayName} (${structure.anatomicalRegion} region)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FutureMeColors.Promise
                )
            }
            tappedPath?.let { path ->
                Text(
                    text = "Selected anatomical region: ${path.displayName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FutureMeColors.Promise
                )
            }

            // Independent Dimension 1: Training Load
            Surface(
                color = FutureMeColors.VoidObsidian.copy(alpha = 0.7f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, FutureMeColors.Paper.copy(alpha = 0.12f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "1. Recent Training Load: ${summary.loadState.label}",
                        style = MaterialTheme.typography.titleMedium,
                        color = FutureMeColors.Signal
                    )
                    Text(
                        "7d weighted load: ${String.format("%.1f", summary.recentLoadScore7d)} · 14d sessions: ${summary.sessionCount14d} · Sets logged: ${summary.totalSets14d}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Estimated 1.0x primary / 0.5x secondary load weighting",
                        style = MaterialTheme.typography.labelSmall,
                        color = FutureMeColors.MutedSlate
                    )
                }
            }

            // Independent Dimension 2: Estimated Readiness
            Surface(
                color = FutureMeColors.VoidObsidian.copy(alpha = 0.7f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, FutureMeColors.Rest.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "2. Estimated Readiness: ${summary.readinessEstimate.readinessState.label}",
                        style = MaterialTheme.typography.titleMedium,
                        color = FutureMeColors.Rest
                    )
                    Text("Confidence: ${summary.readinessEstimate.confidenceLabel}", style = MaterialTheme.typography.bodyMedium)
                    summary.readinessEstimate.reasoning.forEach { reason ->
                        Text("• $reason", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (summary.readinessEstimate.missingSignals.isNotEmpty()) {
                        Text(
                            "Missing signals: ${summary.readinessEstimate.missingSignals.joinToString(", ")}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FutureMeColors.MutedSlate
                        )
                    }
                    Text(
                        summary.readinessEstimate.suggestion,
                        style = MaterialTheme.typography.bodyMedium,
                        color = FutureMeColors.Promise
                    )
                    Text(
                        summary.readinessEstimate.disclaimer,
                        style = MaterialTheme.typography.labelSmall,
                        color = FutureMeColors.MutedSlate
                    )
                }
            }

            summary.personalRecord?.let { pr ->
                Text(
                    "Record of Strength: ${pr.exerciseTitle} · Best ${pr.maxSingleQuantity.toInt()} ${pr.unitLabel}" +
                        (pr.maxWeightKg?.let { " (${it}kg)" } ?: ""),
                    style = MaterialTheme.typography.bodyMedium,
                    color = FutureMeColors.Signal
                )
            }

            OutlinedButton(
                onClick = onFilterTechniquesForZone,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("explore_zone_techniques")
            ) {
                Text("Explore ${summary.zone.displayName} Techniques")
            }

            Text("Traceable Contributing Records", style = MaterialTheme.typography.titleMedium)
            if (summary.contributingRecords.isEmpty()) {
                Text(
                    "No logged resistance sessions for ${summary.zone.displayName} yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                summary.contributingRecords.take(5).forEach { rec ->
                    val timeStr = Instant.ofEpochMilli(rec.occurredAtUtc)
                        .atZone(ZoneId.systemDefault())
                        .format(formatter)
                    Text(
                        "• $timeStr · ${rec.exerciseTitle} (${rec.contributionRole} ${rec.contributionWeight}x) · ${rec.quantity.toInt()} ${rec.unitLabel}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Text("Suitable Exercises", style = MaterialTheme.typography.titleMedium)
            summary.recommendedExercises.forEach { ex ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ex.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${ex.equipment} · ${ex.cueSummary}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(onClick = { onLogExercise(ex) }) {
                        Text("Log")
                    }
                }
                HorizontalDivider(color = FutureMeColors.Paper.copy(alpha = 0.08f))
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TechniqueArchiveCard(
    tech: TechniqueItem,
    calculator: LadderWorkoutCalculator,
    onOpenBuilder: () -> Unit,
    onStartTimer: () -> Unit,
    onAdoptAsQuest: () -> Unit
) {
    var showCitations by remember { mutableStateOf(false) }
    val tierColor = when (tech.evidenceTier) {
        EvidenceTier.STRONG_EVIDENCE -> FutureMeColors.Signal
        EvidenceTier.MODERATE_EVIDENCE -> Color(0xFF14B8A6)
        EvidenceTier.PROMISING_LIMITED -> FutureMeColors.Promise
        EvidenceTier.EXPERIMENTAL_PERSONAL -> FutureMeColors.Rest
    }

    FutureMeCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                evidenceTierShortLabel(tech.evidenceTier),
                style = MaterialTheme.typography.labelLarge,
                color = tierColor
            )
            Text(
                "${tech.techniqueCategory.label} · ${tech.experienceLevel.name.lowercase().replaceFirstChar { it.uppercase() }}",
                style = MaterialTheme.typography.labelSmall,
                color = FutureMeColors.MutedSlate
            )
        }
        Text(tech.title, style = MaterialTheme.typography.titleMedium)
        Text(tech.summary, style = MaterialTheme.typography.bodyMedium)

        if (tech.targetBodyZones.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tech.targetBodyZones.forEach { z ->
                    Surface(
                        color = FutureMeColors.VoidObsidian.copy(alpha = 0.7f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, FutureMeColors.Paper.copy(alpha = 0.12f))
                    ) {
                        Text(
                            z.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = FutureMeColors.Promise,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        tech.protocolSpec?.let { spec ->
            val preview = calculator.calculate(spec)
            val totalsText = preview.totalRepsByExercise.entries.joinToString(" + ") { "${it.value} ${it.key}" }
            Text(
                text = if (spec.isLadder) {
                    "Protocol (${spec.rounds} rounds ladder): $totalsText · ${spec.restGuidance}"
                } else {
                    "Protocol (${spec.rounds} rounds): $totalsText · ${spec.restGuidance}"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = FutureMeColors.Signal
            )
        }

        Text("How to perform: ${tech.safeInstructions}", style = MaterialTheme.typography.bodyMedium)
        Text(
            "Limitations & safety: ${tech.limitations}",
            style = MaterialTheme.typography.bodyMedium,
            color = FutureMeColors.Rest
        )

        if (tech.evidenceReferences.isNotEmpty()) {
            TextButton(onClick = { showCitations = !showCitations }) {
                Text(if (showCitations) "Hide Citations (${tech.evidenceReferences.size})" else "Show Verified Citations (${tech.evidenceReferences.size})")
            }
            AnimatedVisibility(visible = showCitations) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    tech.evidenceReferences.forEach { ref ->
                        Surface(
                            color = FutureMeColors.VoidObsidian.copy(alpha = 0.65f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(ref.paperTitle, style = MaterialTheme.typography.labelLarge, color = FutureMeColors.Promise)
                                Text("${ref.authors} (${ref.publicationDate}) · ${ref.doiOrPmid}", style = MaterialTheme.typography.labelSmall)
                                Text("Supported claim: ${ref.claimSupported}", style = MaterialTheme.typography.bodyMedium)
                                Text("Study limit: ${ref.limitations}", style = MaterialTheme.typography.bodyMedium, color = FutureMeColors.MutedSlate)
                            }
                        }
                    }
                }
            }
        } else {
            Text(
                "Source: ${tech.citation} (${tech.publicationYear ?: "n/a"})",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (tech.protocolSpec != null) {
                Button(onClick = onOpenBuilder, modifier = Modifier.testTag("open_protocol_${tech.id}")) {
                    Text(if (tech.protocolSpec?.isLadder == true) "Open Ladder Builder" else "Configure Protocol")
                }
            }
            OutlinedButton(onClick = onStartTimer) { Text("Start Timer") }
            OutlinedButton(onClick = onAdoptAsQuest) { Text("Convert to Quest") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProtocolBuilderSheet(
    technique: TechniqueItem,
    protocol: com.futureme.core.model.TrainingProtocolSpec,
    calculator: LadderWorkoutCalculator,
    onDismiss: () -> Unit,
    onLogCompletedRun: (ProtocolCalculationSummary, Int) -> Unit,
    onStartTimer: () -> Unit,
    onConvertToQuest: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var roundsFloat by remember(protocol.id) { mutableFloatStateOf(protocol.rounds.toFloat()) }
    var restFloat by remember(protocol.id) { mutableFloatStateOf(protocol.restSecondsBetweenRounds.toFloat()) }
    val rounds = roundsFloat.roundToInt().coerceIn(2, 15)
    val restSeconds = restFloat.roundToInt().coerceIn(15, 180)
    val calc = remember(protocol, rounds, restSeconds) {
        calculator.calculate(protocol, customRounds = rounds, customRestSeconds = restSeconds)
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
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(technique.title, style = MaterialTheme.typography.titleLarge, color = FutureMeColors.Signal)
            Text(
                calc.safetyNote,
                style = MaterialTheme.typography.bodyMedium,
                color = FutureMeColors.Rest
            )

            Text("Rounds: $rounds", style = MaterialTheme.typography.titleMedium)
            Slider(value = roundsFloat, onValueChange = { roundsFloat = it }, valueRange = 2f..15f, steps = 12)

            Text("Rest between rounds: ${restSeconds}s", style = MaterialTheme.typography.titleMedium)
            Slider(value = restFloat, onValueChange = { restFloat = it }, valueRange = 15f..180f)

            Surface(
                color = FutureMeColors.VoidObsidian.copy(alpha = 0.78f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, FutureMeColors.Signal.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val totalsLine = calc.totalRepsByExercise.entries.joinToString(" + ") { "${it.value} ${it.key}" }
                    Text(
                        "Total: $totalsLine (${calc.grandTotalReps} total reps)",
                        style = MaterialTheme.typography.titleMedium,
                        color = FutureMeColors.Signal,
                        modifier = Modifier.testTag("ladder_total_summary")
                    )
                    calc.estimatedMinutesRange?.let { range ->
                        Text(
                            "Estimated pacing window: ${range.first}–${range.last} minutes",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FutureMeColors.Promise
                        )
                    }
                    HorizontalDivider(color = FutureMeColors.Paper.copy(alpha = 0.08f))
                    calc.rounds.forEach { entry ->
                        val rowText = entry.countsByExercise.entries.joinToString(" + ") { "${it.value} ${it.key}" }
                        Text("Round ${entry.roundNumber}: $rowText", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onLogCompletedRun(calc, rounds) },
                    modifier = Modifier.weight(1f)
                ) { Text("Log Run") }
                OutlinedButton(
                    onClick = onStartTimer,
                    modifier = Modifier.weight(1f)
                ) { Text("Guided Timer") }
            }
            OutlinedButton(
                onClick = onConvertToQuest,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Convert to Personal Quest") }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun evidenceTierShortLabel(tier: EvidenceTier): String = when (tier) {
    EvidenceTier.STRONG_EVIDENCE -> "Strong Evidence"
    EvidenceTier.MODERATE_EVIDENCE -> "Moderate Evidence"
    EvidenceTier.PROMISING_LIMITED -> "Promising · Limited"
    EvidenceTier.EXPERIMENTAL_PERSONAL -> "Experimental / Personal"
}
