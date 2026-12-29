package com.futureme.app.ui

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.futureme.app.ChallengeWithAnalysis
import com.futureme.app.FirstLaunchMissionDraft
import com.futureme.app.R
import com.futureme.app.UpgradeMissionTargetUpdate
import com.futureme.core.domain.EventProjectionEngine
import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.BriefingVariant
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.DailyBriefing
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.PersonaMode
import com.futureme.core.model.PersonaPreference
import com.futureme.core.ui.theme.FutureMeColors

private data class StarterMissionOption(
    val id: String,
    val title: String,
    val description: String,
    val category: ActivityCategory,
    val measurementType: MeasurementType,
    val unitLabel: String,
    val targetQuantity: Double,
    val durationDays: Long,
    val defaultStartingTarget: String
)

private val starterMissionOptions = listOf(
    StarterMissionOption(
        id = "pushups",
        title = "1,000 Push-Ups",
        description = "Upper-body strength consistency",
        category = ActivityCategory.STRENGTH,
        measurementType = MeasurementType.REPETITIONS,
        unitLabel = "reps",
        targetQuantity = 1000.0,
        durationDays = 60L,
        defaultStartingTarget = "15"
    ),
    StarterMissionOption(
        id = "steps",
        title = "300,000 Steps",
        description = "Daily aerobic movement baseline",
        category = ActivityCategory.WALKING_CARDIO,
        measurementType = MeasurementType.STEPS,
        unitLabel = "steps",
        targetQuantity = 300_000.0,
        durationDays = 30L,
        defaultStartingTarget = "8000"
    ),
    StarterMissionOption(
        id = "dsa",
        title = "100 DSA Problems",
        description = "Focused algorithmic problem solving",
        category = ActivityCategory.DSA_CODING,
        measurementType = MeasurementType.REPETITIONS,
        unitLabel = "problems",
        targetQuantity = 100.0,
        durationDays = 60L,
        defaultStartingTarget = "2"
    ),
    StarterMissionOption(
        id = "mobility",
        title = "30 Mobility Sessions",
        description = "Joint recovery and flexibility",
        category = ActivityCategory.MOBILITY_FLEXIBILITY,
        measurementType = MeasurementType.SESSIONS,
        unitLabel = "sessions",
        targetQuantity = 30.0,
        durationDays = 45L,
        defaultStartingTarget = "1"
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FirstLaunchFlowScreen(
    initialPersona: PersonaPreference,
    onCompleteFirstLaunch: (PersonaPreference, List<FirstLaunchMissionDraft>) -> Unit
) {
    var selectedPersona by remember { mutableStateOf(initialPersona) }
    val selectedIds = remember { mutableStateListOf("pushups") }
    val startingTargetInputs = remember {
        mutableStateOf(starterMissionOptions.associate { it.id to it.defaultStartingTarget })
    }
    var customEnabled by remember { mutableStateOf(false) }
    var customTitle by remember { mutableStateOf("") }
    var customUnit by remember { mutableStateOf("reps") }
    var customTotal by remember { mutableStateOf("100") }
    var customDays by remember { mutableStateOf("30") }
    var customStart by remember { mutableStateOf("3") }

    val totalSelectedCount = selectedIds.size + if (customEnabled && customTitle.isNotBlank()) 1 else 0
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "2028ISMINE",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = "Set your Alter Ego and 1–3 starter missions in under 2 minutes.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground
        )

        // 1. Alter Ego selector
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "1. Choose Your Alter Ego",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PersonaPreference.entries.forEach { pref ->
                        val label = when (pref) {
                            PersonaPreference.ALWAYS_IDEAL -> "Ideal Future Self"
                            PersonaPreference.ALWAYS_DARK -> "Dark Alter Ego"
                            PersonaPreference.AUTO -> "Auto by Activity"
                        }
                        FilterChip(
                            selected = selectedPersona == pref,
                            onClick = { selectedPersona = pref },
                            label = { Text(label) }
                        )
                    }
                }
                Text(
                    text = when (selectedPersona) {
                        PersonaPreference.ALWAYS_IDEAL -> "Calm, strategic accountability focused on sustainable standards."
                        PersonaPreference.ALWAYS_DARK -> "Intense, direct challenge — rules and health safeguards stay identical."
                        PersonaPreference.AUTO -> "Switches cleanly between Ideal (planning/recovery) and Dark (intense training)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 2. Choose 1-3 Missions & Starting Targets
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "2. Choose 1–3 Missions",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "$totalSelectedCount / 3 selected",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                starterMissionOptions.forEach { opt ->
                    val isSelected = opt.id in selectedIds
                    val startValue = startingTargetInputs.value[opt.id] ?: opt.defaultStartingTarget
                    Surface(
                        color = if (isSelected) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isSelected) {
                                    selectedIds.remove(opt.id)
                                } else if (totalSelectedCount < 3) {
                                    selectedIds.add(opt.id)
                                }
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(opt.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        "${opt.targetQuantity.toInt()} ${opt.unitLabel} in ${opt.durationDays}d · ${opt.description}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = if (isSelected) "Selected" else "Tap to add",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                OutlinedTextField(
                                    value = startValue,
                                    onValueChange = { raw ->
                                        startingTargetInputs.value = startingTargetInputs.value + (opt.id to raw)
                                    },
                                    label = { Text("Starting target (${opt.unitLabel} to win daily)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        if (customEnabled) {
                            customEnabled = false
                        } else if (totalSelectedCount < 3) {
                            customEnabled = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (customEnabled) "Remove Custom Mission" else "+ Add Custom Mission")
                }

                if (customEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customTitle,
                            onValueChange = { customTitle = it },
                            label = { Text("Mission name (e.g. Left-hand Brushing)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = customTotal,
                                onValueChange = { customTotal = it },
                                label = { Text("Goal total") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = customDays,
                                onValueChange = { customDays = it },
                                label = { Text("Days") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = customStart,
                                onValueChange = { customStart = it },
                                label = { Text("Starting daily target") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = customUnit,
                                onValueChange = { customUnit = it },
                                label = { Text("Unit") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 3. How the Duel works
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "3. How the Duel Works",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "• Your only daily rival is My Best — your peak 7-day rolling average from your own records, never below your starting target.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "• Match or beat My Best to win the day. Rest days marked before midnight exclude the day without loss.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "• New missions begin counting tomorrow unless you choose Count today. Your first Daily Briefing starts tomorrow.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        val drafts = buildList {
            selectedIds.forEach { id ->
                val opt = starterMissionOptions.firstOrNull { it.id == id } ?: return@forEach
                val startVal = (startingTargetInputs.value[id]?.toDoubleOrNull() ?: opt.defaultStartingTarget.toDouble())
                    .coerceAtLeast(1.0)
                add(
                    FirstLaunchMissionDraft(
                        title = opt.title,
                        description = opt.description,
                        category = opt.category,
                        measurementType = opt.measurementType,
                        unitLabel = opt.unitLabel,
                        targetQuantity = opt.targetQuantity,
                        durationDays = opt.durationDays,
                        startingTarget = startVal
                    )
                )
            }
            if (customEnabled && customTitle.isNotBlank()) {
                val total = customTotal.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 30.0
                val days = customDays.toLongOrNull()?.takeIf { it > 0L } ?: 30L
                val start = customStart.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 1.0
                add(
                    FirstLaunchMissionDraft(
                        title = customTitle.trim(),
                        description = "Personal experiment",
                        category = ActivityCategory.OTHER,
                        measurementType = MeasurementType.CUSTOM,
                        unitLabel = customUnit.ifBlank { "units" },
                        targetQuantity = total,
                        durationDays = days,
                        startingTarget = start
                    )
                )
            }
        }.take(3)

        Button(
            onClick = { onCompleteFirstLaunch(selectedPersona, drafts) },
            enabled = drafts.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text("Enter Arena (${drafts.size} mission${if (drafts.size == 1) "" else "s"})")
        }
        Spacer(Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UpgradeSetupSheetScreen(
    initialPersona: PersonaPreference,
    existingChallenges: List<ChallengeWithAnalysis>,
    onCompleteUpgrade: (PersonaPreference, List<UpgradeMissionTargetUpdate>) -> Unit
) {
    val activeChallenges = remember(existingChallenges) {
        existingChallenges
            .map { it.challenge }
            .filter { it.status == ChallengeStatus.ACTIVE }
    }
    var selectedPersona by remember { mutableStateOf(initialPersona) }
    val startingInputs = remember(activeChallenges) {
        mutableStateOf(
            activeChallenges.associate { ch ->
                ch.id to EventProjectionEngine.deriveEffectiveStartingTarget(ch).toInt().toString()
            }
        )
    }
    val legendTargetInputs = remember(activeChallenges) {
        mutableStateOf(activeChallenges.associate { it.id to (it.legendTarget?.toInt()?.toString() ?: "") })
    }
    val legendLabelInputs = remember(activeChallenges) {
        mutableStateOf(activeChallenges.associate { it.id to (it.legendLabel ?: "") })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "2028ISMINE v0.2 Setup",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = "Your existing records are preserved. Confirm your Alter Ego and daily targets to activate duels.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Alter Ego", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PersonaPreference.entries.forEach { pref ->
                        val label = when (pref) {
                            PersonaPreference.ALWAYS_IDEAL -> "Ideal Future Self"
                            PersonaPreference.ALWAYS_DARK -> "Dark Alter Ego"
                            PersonaPreference.AUTO -> "Auto"
                        }
                        FilterChip(
                            selected = selectedPersona == pref,
                            onClick = { selectedPersona = pref },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        activeChallenges.forEach { ch ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(ch.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = "${ch.completedQuantity.toInt()} / ${ch.targetQuantity.toInt()} ${ch.unitLabel} recorded",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = startingInputs.value[ch.id] ?: "1",
                        onValueChange = { raw -> startingInputs.value = startingInputs.value + (ch.id to raw) },
                        label = { Text("Starting target (${ch.unitLabel} to win today)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = legendTargetInputs.value[ch.id] ?: "",
                            onValueChange = { raw -> legendTargetInputs.value = legendTargetInputs.value + (ch.id to raw) },
                            label = { Text("Legend target (optional)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = legendLabelInputs.value[ch.id] ?: "",
                            onValueChange = { raw -> legendLabelInputs.value = legendLabelInputs.value + (ch.id to raw) },
                            label = { Text("Benchmark standard") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = "Legend targets measure long-term benchmark aspirations only and never decide daily win or loss.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Text(
            text = "Daily Briefing will appear on your next local day.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Button(
            onClick = {
                val updates = activeChallenges.map { ch ->
                    val startTarget = startingInputs.value[ch.id]?.toDoubleOrNull()?.takeIf { it > 0.0 }
                        ?: EventProjectionEngine.deriveEffectiveStartingTarget(ch)
                    val legendVal = legendTargetInputs.value[ch.id]?.toDoubleOrNull()?.takeIf { it > 0.0 }
                    val legendLbl = legendLabelInputs.value[ch.id]?.takeIf { it.isNotBlank() }
                    UpgradeMissionTargetUpdate(
                        challengeId = ch.id,
                        startingTarget = startTarget,
                        legendTarget = legendVal,
                        legendLabel = legendLbl
                    )
                }
                onCompleteUpgrade(selectedPersona, updates)
            },
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text("Save & Enter Arena")
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun DailyBriefingOverlay(
    briefing: DailyBriefing,
    onContinueToArena: () -> Unit,
    onCreateMissionFromEmpty: () -> Unit,
    onSkip: () -> Unit
) {
    val accent = if (briefing.personaMode == PersonaMode.DARK_ALTER_EGO) {
        FutureMeColors.DarkCrimson
    } else {
        MaterialTheme.colorScheme.secondary
    }
    val artRes = when {
        briefing.variant == BriefingVariant.REST_DAY -> R.drawable.aot_bg_victory_dawn
        briefing.personaMode == PersonaMode.DARK_ALTER_EGO && briefing.variant == BriefingVariant.SETBACK_RECOVERY ->
            R.drawable.aot_bg_rumbling_push
        briefing.personaMode == PersonaMode.DARK_ALTER_EGO -> R.drawable.aot_bg_command_levi
        else -> R.drawable.aot_bg_sortie_titan
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Image(
            painter = painterResource(id = artRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.34f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xD90A0C0B),
                            Color(0x880A0C0B),
                            Color(0xF20A0C0B)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_survey_crest),
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "2028ISMINE · BRIEFING",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                TextButton(onClick = onSkip) {
                    Text("Skip")
                }
            }

        // Compact Alter Ego identity header — secondary to actions
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = artRes),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${briefing.greeting}.",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = if (briefing.personaMode == PersonaMode.DARK_ALTER_EGO) {
                                "Dark Alter Ego"
                            } else {
                                "Ideal Future Self"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                    }
                }

                Text(
                    text = briefing.headline,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = briefing.challengePrompt,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (briefing.primaryMissionTitle != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "TODAY'S PRIMARY MISSION",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = briefing.primaryMissionTitle.orEmpty(),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            briefing.rivalTargetText?.let { target ->
                                Text(
                                    text = target,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Grounded in records: ${briefing.factsSummary}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (briefing.variant == BriefingVariant.EMPTY_NO_MISSIONS) {
            Button(
                onClick = onCreateMissionFromEmpty,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text("Create Mission")
            }
            OutlinedButton(
                onClick = onSkip,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Enter Empty Arena")
            }
        } else {
            Button(
                onClick = onContinueToArena,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text("Accept & Enter Arena")
            }
        }
        Spacer(Modifier.height(16.dp))
        }
    }
}
