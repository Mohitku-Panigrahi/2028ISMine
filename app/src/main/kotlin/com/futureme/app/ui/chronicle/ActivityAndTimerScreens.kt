package com.futureme.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.futureme.app.FutureMeUiModel
import com.futureme.app.R
import com.futureme.core.domain.ExerciseCatalog
import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.BodyZone
import com.futureme.core.model.BookDayPage
import com.futureme.core.model.Challenge
import com.futureme.core.model.EventSource
import com.futureme.core.model.ExerciseDefinition
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.MovementPattern
import com.futureme.core.model.MuscleGroup
import com.futureme.core.model.ReconciledTimerState
import com.futureme.core.model.TimerState
import com.futureme.core.ui.components.FutureMeCard
import com.futureme.core.ui.theme.FutureMeColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun ActivityTimelineScreen(
    modifier: Modifier,
    state: FutureMeUiModel,
    onQuickLog: () -> Unit,
    onStartTimer: (String?, String, ActivityCategory, Boolean) -> Unit,
    onPauseResumeTimer: () -> Unit,
    onCompleteTimer: (Double?) -> Unit,
    onDiscardTimer: () -> Unit,
    onCorrectActivity: (ActivityRecord, Double, String?) -> Unit,
    headerContent: (@Composable () -> Unit)? = null,
    onSaveBookReflection: (String, String) -> Unit = { _, _ -> }
) {
    val formatter = remember { DateTimeFormatter.ofPattern("dd MMM · HH:mm") }
    var editingRecord by remember { mutableStateOf<ActivityRecord?>(null) }
    var editingBookPage by remember { mutableStateOf<BookDayPage?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (headerContent != null) {
            item { headerContent() }
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Battle Log & Timer",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Button(onClick = onQuickLog) { Text("Log / Backfill") }
            }
        }

        if (state.bookPages.isNotEmpty()) {
            item {
                Text(
                    "The Book · Daily Pages",
                    style = MaterialTheme.typography.titleLarge,
                    color = FutureMeColors.Signal
                )
            }
            items(state.bookPages.take(7), key = { "book_${it.dateIso}" }) { page ->
                FutureMeCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(page.dateIso, style = MaterialTheme.typography.titleMedium, color = FutureMeColors.Promise)
                        TextButton(onClick = { editingBookPage = page }) {
                            Text(if (page.userReflection == null) "Write Reflection" else "Edit Reflection")
                        }
                    }
                    Text(
                        page.autoSummaryText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    page.userReflection?.let { refl ->
                        Text(
                            "My Reflection: ${refl.reflectionText}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        item {
            TimerSectionCard(
                activeTimer = state.activeTimer,
                challenges = state.challenges.map { it.challenge },
                onStart = onStartTimer,
                onPauseResume = onPauseResumeTimer,
                onComplete = onCompleteTimer,
                onDiscard = onDiscardTimer
            )
        }

        if (state.timeline.isEmpty()) {
            item {
                FutureMeCard {
                    Text("No activity logged yet", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Manual workouts, timed sessions, and Health Connect walks will appear together in one chronological timeline.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(state.timeline, key = { it.id }) { act ->
                val timeStr = Instant.ofEpochMilli(act.occurredAtUtc)
                    .atZone(ZoneId.systemDefault())
                    .format(formatter)
                val sourceTag = when (act.source) {
                    EventSource.BACKFILL -> "Manual · Backfilled"
                    EventSource.TIMER -> "Timer · Recorded"
                    EventSource.HEALTH_CONNECT -> "Health Connect · Auto-synced"
                    else -> "Manual"
                }

                FutureMeCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(act.title, style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { editingRecord = act }) { Text("Correct") }
                    }
                    Text(
                        "$timeStr · ${formatQuantity(act.quantity)} ${act.unitLabel} · $sourceTag",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (act.primaryMuscle != MuscleGroup.NONE) {
                        val muscleName = act.primaryMuscle.name.lowercase().replace('_', ' ')
                            .replaceFirstChar { it.uppercase() }
                        val patternPart = if (act.movementPattern != MovementPattern.NONE) {
                            " (${act.movementPattern.name.lowercase().replaceFirstChar { it.uppercase() }})"
                        } else {
                            ""
                        }
                        Text(
                            "Muscle: $muscleName$patternPart" +
                                (act.sets?.let { " · ${it}x${act.reps ?: 0}" } ?: ""),
                            style = MaterialTheme.typography.bodyMedium,
                            color = FutureMeColors.Promise
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    editingBookPage?.let { page ->
        var text by remember(page.dateIso) { mutableStateOf(page.userReflection?.reflectionText ?: "") }
        AlertDialog(
            onDismissRequest = { editingBookPage = null },
            title = { Text("The Book · ${page.dateIso}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        page.autoSummaryText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("Your reflection for today") },
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = text.isNotBlank(),
                    onClick = {
                        onSaveBookReflection(page.dateIso, text)
                        editingBookPage = null
                    }
                ) { Text("Save Reflection") }
            },
            dismissButton = { TextButton(onClick = { editingBookPage = null }) { Text("Cancel") } }
        )
    }

    editingRecord?.let { rec ->
        var newQty by remember(rec.id) { mutableStateOf(rec.quantity.toString()) }
        var reason by remember(rec.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { editingRecord = null },
            title = { Text("Adjust ${rec.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newQty,
                        onValueChange = { newQty = it },
                        label = { Text("Amount (${rec.unitLabel})") }
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Note (optional)") }
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        onCorrectActivity(rec, 0.0, reason.ifBlank { "Voided log" })
                        editingRecord = null
                    }) { Text("Void (0)", color = FutureMeColors.DarkCrimson) }
                    Button(onClick = {
                        val qty = newQty.toDoubleOrNull()
                        if (qty != null && qty >= 0.0) {
                            onCorrectActivity(rec, qty, reason)
                            editingRecord = null
                        }
                    }) { Text("Save") }
                }
            },
            dismissButton = { TextButton(onClick = { editingRecord = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun TimerSectionCard(
    activeTimer: ReconciledTimerState?,
    challenges: List<Challenge>,
    onStart: (String?, String, ActivityCategory, Boolean) -> Unit,
    onPauseResume: () -> Unit,
    onComplete: (Double?) -> Unit,
    onDiscard: () -> Unit
) {
    if (activeTimer == null) {
        var timerTitle by remember { mutableStateOf("Strength Training") }
        var intense by remember { mutableStateOf(true) }
        FutureMeCard {
            Text("Session Timer", style = MaterialTheme.typography.titleMedium)
            Text(
                "Persists UTC timestamps — survives app restarts and device reboots.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = timerTitle,
                onValueChange = { timerTitle = it },
                label = { Text("Session label") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("High-intensity focus (Dark Alter Ego)", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = intense, onCheckedChange = { intense = it })
            }
            Button(
                onClick = {
                    val cat = if (intense) ActivityCategory.STRENGTH else ActivityCategory.MOBILITY_FLEXIBILITY
                    onStart(challenges.firstOrNull()?.id, timerTitle, cat, intense)
                }
            ) {
                Text("Start Reliable Timer")
            }
        }
    } else {
        var adjustedMinutes by remember(activeTimer.session.id) {
            mutableStateOf((activeTimer.elapsedSeconds / 60L).coerceAtLeast(1L).toString())
        }
        val hrs = activeTimer.elapsedSeconds / 3600L
        val mins = (activeTimer.elapsedSeconds % 3600L) / 60L
        val secs = activeTimer.elapsedSeconds % 60L
        val clockText = String.format("%02d:%02d:%02d", hrs, mins, secs)

        val timerArtworkRes = if (activeTimer.session.isIntenseSession) {
            R.drawable.aot_bg_sortie_titan
        } else {
            R.drawable.aot_bg_command_levi
        }
        val timerAccent = if (activeTimer.session.isIntenseSession) FutureMeColors.DarkCrimson else FutureMeColors.Signal

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = FutureMeColors.Obsidian,
            contentColor = FutureMeColors.Paper,
            border = BorderStroke(1.dp, timerAccent.copy(alpha = 0.6f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .heightIn(min = 176.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(205.dp)
                        .fillMaxHeight()
                ) {
                    Image(
                        painter = painterResource(id = timerArtworkRes),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = BiasAlignment(0.25f, -0.35f),
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to FutureMeColors.Obsidian,
                                    0.45f to FutureMeColors.Obsidian.copy(alpha = 0.25f),
                                    1.0f to Color.Transparent
                                )
                            )
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(activeTimer.session.title, style = MaterialTheme.typography.titleMedium, color = FutureMeColors.Paper)
                    Text(
                        clockText,
                        style = MaterialTheme.typography.headlineMedium,
                        color = timerAccent
                    )
                    activeTimer.anomalyReason?.let { reason ->
                        Text(reason, style = MaterialTheme.typography.bodyMedium, color = FutureMeColors.Rest)
                        OutlinedTextField(
                            value = adjustedMinutes,
                            onValueChange = { adjustedMinutes = it },
                            label = { Text("Confirm actual minutes") }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(0.62f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(onClick = onPauseResume) {
                            Text(if (activeTimer.session.state == TimerState.PAUSED) "Resume" else "Pause")
                        }
                        Button(onClick = {
                            val overrideMin = if (activeTimer.requiresAnomalyConfirmation) adjustedMinutes.toDoubleOrNull() else null
                            onComplete(overrideMin)
                        }) {
                            Text("Save")
                        }
                    }
                    TextButton(onClick = onDiscard) { Text("Discard session") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun QuickLogDialog(
    challenges: List<Challenge>,
    preselectedChallenge: Challenge? = null,
    preselectedExercise: ExerciseDefinition? = null,
    initialDaysAgo: Long = 0L,
    onDismiss: () -> Unit,
    onLog: (
        challengeId: String?,
        title: String,
        quantity: Double,
        unit: String,
        category: ActivityCategory,
        measurementType: MeasurementType,
        sets: Int?,
        reps: Int?,
        weightKg: Double?,
        muscle: MuscleGroup,
        secondaryMuscles: List<MuscleGroup>,
        pattern: MovementPattern,
        daysAgoBackfill: Long
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialChallenge = preselectedChallenge ?: if (preselectedExercise == null) challenges.firstOrNull() else null
    var selectedChallengeId by remember { mutableStateOf(initialChallenge?.id) }
    var title by remember { mutableStateOf(preselectedExercise?.name ?: initialChallenge?.title ?: "Push-ups") }
    var quantity by remember {
        mutableStateOf(
            when {
                preselectedExercise != null -> "20"
                initialChallenge?.category == ActivityCategory.DSA_CODING -> "3"
                initialChallenge?.measurementType == MeasurementType.STEPS -> "2500"
                else -> "25"
            }
        )
    }
    var unit by remember { mutableStateOf(if (preselectedExercise != null) "reps" else initialChallenge?.unitLabel ?: "reps") }
    var showAdvanced by remember(preselectedExercise, initialDaysAgo) { mutableStateOf(preselectedExercise != null || initialDaysAgo > 0L) }
    var sets by remember { mutableStateOf(if (preselectedExercise != null) "3" else "") }
    var reps by remember { mutableStateOf(if (preselectedExercise != null) "10" else "") }
    var weightKg by remember { mutableStateOf("") }
    var daysAgo by remember(initialDaysAgo) { mutableStateOf(initialDaysAgo.toString()) }
    var category by remember { mutableStateOf(preselectedExercise?.category ?: initialChallenge?.category ?: ActivityCategory.STRENGTH) }
    var measurementType by remember {
        mutableStateOf(
            if (preselectedExercise != null) MeasurementType.REPETITIONS
            else initialChallenge?.measurementType ?: MeasurementType.REPETITIONS
        )
    }
    var muscle by remember {
        val matched = ExerciseCatalog.matchExercise(title, category)
        mutableStateOf(
            preselectedExercise?.primaryZones?.firstOrNull()?.toDialogMuscleGroup()
                ?: matched?.primaryZones?.firstOrNull()?.toDialogMuscleGroup()
                ?: if (category == ActivityCategory.STRENGTH) MuscleGroup.UNCLASSIFIED else MuscleGroup.NONE
        )
    }
    val secondaryMuscles by remember(preselectedExercise) {
        mutableStateOf(
            preselectedExercise?.secondaryZones?.map { it.toDialogMuscleGroup() }?.distinct() ?: emptyList()
        )
    }
    var pattern by remember {
        val matched = ExerciseCatalog.matchExercise(title, category)
        mutableStateOf(if (matched != null || preselectedExercise != null) MovementPattern.PUSH else MovementPattern.NONE)
    }

    val presets = when {
        measurementType == MeasurementType.STEPS -> listOf(1000.0, 2500.0, 5000.0, 8000.0)
        category == ActivityCategory.DSA_CODING -> listOf(1.0, 3.0, 5.0, 10.0)
        measurementType == MeasurementType.TIME_MINUTES -> listOf(10.0, 20.0, 30.0, 45.0)
        measurementType == MeasurementType.SESSIONS -> listOf(1.0, 2.0, 3.0, 4.0)
        else -> listOf(10.0, 25.0, 50.0, 100.0)
    }
    val stepDelta = when {
        measurementType == MeasurementType.STEPS -> 500.0
        category == ActivityCategory.DSA_CODING || measurementType == MeasurementType.SESSIONS -> 1.0
        else -> 5.0
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = FutureMeColors.VoidPanel
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Log Today's Work", style = MaterialTheme.typography.titleLarge, color = FutureMeColors.Signal)

            if (challenges.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    challenges.take(4).forEach { ch ->
                        FilterChip(
                            selected = selectedChallengeId == ch.id,
                            onClick = {
                                selectedChallengeId = ch.id
                                title = ch.title
                                unit = ch.unitLabel
                                category = ch.category
                                measurementType = ch.measurementType
                                val matched = ExerciseCatalog.matchExercise(ch.title, ch.category)
                                muscle = when {
                                    matched != null -> matched.primaryZones.firstOrNull()?.toDialogMuscleGroup() ?: MuscleGroup.UNCLASSIFIED
                                    ch.category == ActivityCategory.STRENGTH -> MuscleGroup.UNCLASSIFIED
                                    else -> MuscleGroup.NONE
                                }
                            },
                            label = { Text(ch.title) }
                        )
                    }
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    Triple(ActivityCategory.STRENGTH, "Strength", "reps" to MeasurementType.REPETITIONS),
                    Triple(ActivityCategory.DSA_CODING, "DSA", "problems" to MeasurementType.REPETITIONS),
                    Triple(ActivityCategory.WALKING_CARDIO, "Walking", "steps" to MeasurementType.STEPS),
                    Triple(ActivityCategory.MOBILITY_FLEXIBILITY, "Mobility", "min" to MeasurementType.TIME_MINUTES),
                    Triple(ActivityCategory.COGNITIVE_CHESS, "Cognitive", "sessions" to MeasurementType.SESSIONS),
                    Triple(ActivityCategory.COORDINATION, "Coordination", "sessions" to MeasurementType.SESSIONS),
                    Triple(ActivityCategory.DISCIPLINE, "Discipline", "sessions" to MeasurementType.SESSIONS)
                ).forEach { (cat, label, unitAndType) ->
                    FilterChip(
                        selected = category == cat,
                        onClick = {
                            category = cat
                            val linked = challenges.firstOrNull { it.category == cat }
                            selectedChallengeId = linked?.id
                            title = linked?.title ?: when (cat) {
                                ActivityCategory.DSA_CODING -> "DSA Problems Solved"
                                ActivityCategory.WALKING_CARDIO -> "Walk"
                                ActivityCategory.MOBILITY_FLEXIBILITY -> "Mobility Session"
                                ActivityCategory.COGNITIVE_CHESS -> "Cognitive Practice"
                                ActivityCategory.COORDINATION -> "Left-Hand / Coordination"
                                ActivityCategory.DISCIPLINE -> "Discipline Practice"
                                else -> "Push-ups"
                            }
                            unit = linked?.unitLabel ?: unitAndType.first
                            measurementType = linked?.measurementType ?: unitAndType.second
                            val matched = ExerciseCatalog.matchExercise(title, cat)
                            muscle = when {
                                matched != null -> matched.primaryZones.firstOrNull()?.toDialogMuscleGroup() ?: MuscleGroup.UNCLASSIFIED
                                cat == ActivityCategory.STRENGTH -> MuscleGroup.UNCLASSIFIED
                                else -> MuscleGroup.NONE
                            }
                        },
                        label = { Text(label) }
                    )
                }
            }

            if (category == ActivityCategory.STRENGTH) {
                Text(
                    text = if (muscle == MuscleGroup.UNCLASSIFIED) {
                        "Muscle group (optional — stays Unclassified if not chosen)"
                    } else {
                        "Target muscle group"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        Triple(MuscleGroup.UNCLASSIFIED, MovementPattern.NONE, "Unclassified"),
                        Triple(MuscleGroup.CHEST, MovementPattern.PUSH, "Chest"),
                        Triple(MuscleGroup.BACK, MovementPattern.PULL, "Back"),
                        Triple(MuscleGroup.SHOULDERS, MovementPattern.PUSH, "Shoulders"),
                        Triple(MuscleGroup.ARMS, MovementPattern.PULL, "Arms"),
                        Triple(MuscleGroup.LEGS, MovementPattern.SQUAT, "Legs"),
                        Triple(MuscleGroup.CORE, MovementPattern.NONE, "Core")
                    ).forEach { (m, p, label) ->
                        FilterChip(
                            selected = muscle == m,
                            onClick = { muscle = m; pattern = p },
                            label = { Text(label) }
                        )
                    }
                }
            }

            // Hybrid Stepper + Direct Number Input
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = {
                    val cur = (quantity.toDoubleOrNull() ?: 0.0) - stepDelta
                    quantity = cur.coerceAtLeast(1.0).toInt().toString()
                }) { Text("-${stepDelta.toInt()}") }

                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    label = { Text("Amount ($unit)") },
                    modifier = Modifier.weight(1f)
                )

                OutlinedButton(onClick = {
                    val cur = (quantity.toDoubleOrNull() ?: 0.0) + stepDelta
                    quantity = cur.toInt().toString()
                }) { Text("+${stepDelta.toInt()}") }
            }

            // 1-Tap Presets
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                presets.forEach { preset ->
                    FilterChip(
                        selected = quantity.toDoubleOrNull() == preset,
                        onClick = { quantity = preset.toInt().toString() },
                        label = { Text("${preset.toInt()} $unit") }
                    )
                }
            }

            TextButton(onClick = { showAdvanced = !showAdvanced }) {
                Text(if (showAdvanced) "Hide optional details" else "Optional details (sets, weight, backfill)")
            }

            if (showAdvanced) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { nextTitle ->
                        title = nextTitle
                        if (category == ActivityCategory.STRENGTH) {
                            val matched = ExerciseCatalog.matchExercise(nextTitle, category)
                            muscle = matched?.primaryZones?.firstOrNull()?.toDialogMuscleGroup()
                                ?: MuscleGroup.UNCLASSIFIED
                        }
                    },
                    label = { Text("Activity title") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = daysAgo, onValueChange = { daysAgo = it }, label = { Text("Days ago (0=today)") }, modifier = Modifier.fillMaxWidth())
                if (category == ActivityCategory.STRENGTH) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = sets, onValueChange = { sets = it }, label = { Text("Sets") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = reps, onValueChange = { reps = it }, label = { Text("Reps") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = weightKg, onValueChange = { weightKg = it }, label = { Text("Kg") }, modifier = Modifier.weight(1f))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                Button(
                    onClick = {
                        onLog(
                            selectedChallengeId,
                            title,
                            quantity.toDoubleOrNull() ?: 0.0,
                            unit,
                            category,
                            measurementType,
                            sets.toIntOrNull(),
                            reps.toIntOrNull(),
                            weightKg.toDoubleOrNull(),
                            if (category == ActivityCategory.STRENGTH) muscle else MuscleGroup.NONE,
                            if (category == ActivityCategory.STRENGTH) secondaryMuscles else emptyList(),
                            if (category == ActivityCategory.STRENGTH) pattern else MovementPattern.NONE,
                            daysAgo.toLongOrNull() ?: 0L
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Save Progress") }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun BodyZone.toDialogMuscleGroup(): MuscleGroup = when (this) {
    BodyZone.CHEST -> MuscleGroup.CHEST
    BodyZone.SHOULDERS -> MuscleGroup.SHOULDERS
    BodyZone.BICEPS, BodyZone.TRICEPS, BodyZone.FOREARMS -> MuscleGroup.ARMS
    BodyZone.ABS -> MuscleGroup.CORE
    BodyZone.UPPER_BACK, BodyZone.LOWER_BACK -> MuscleGroup.BACK
    BodyZone.GLUTES, BodyZone.QUADRICEPS, BodyZone.HAMSTRINGS, BodyZone.CALVES -> MuscleGroup.LEGS
}

private fun formatQuantity(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else String.format("%.1f", value)
