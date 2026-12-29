package com.futureme.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.BodyZone
import com.futureme.core.model.Challenge
import com.futureme.core.ui.theme.FutureMeColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MorningSorenessDialog(
    initialWorkedZones: List<BodyZone>,
    onDismiss: () -> Unit,
    onSave: (Map<BodyZone, Int>, Boolean, Boolean, Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scores = remember(initialWorkedZones) {
        mutableStateMapOf<BodyZone, Int>().apply {
            initialWorkedZones.forEach { put(it, 1) }
        }
    }
    var showAllZones by remember { mutableStateOf(initialWorkedZones.isEmpty()) }
    var sharpOrJointPain by remember { mutableStateOf(false) }
    var swelling by remember { mutableStateOf(false) }
    var darkUrine by remember { mutableStateOf(false) }

    val displayedZones = if (showAllZones) {
        BodyZone.entries
    } else {
        (initialWorkedZones + BodyZone.CHEST + BodyZone.QUADRICEPS + BodyZone.UPPER_BACK).distinct()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "Morning Soreness (0–3)",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "0 Normal · 1 Light · 2–3 Rest suggested",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            displayedZones.forEach { zone ->
                val current = scores[zone] ?: 0
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(zone.displayName, style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0 to "0 None", 1 to "1 Mild", 2 to "2 Mod", 3 to "3 Severe").forEach { (valInt, lbl) ->
                                FilterChip(
                                    selected = current == valInt,
                                    onClick = { scores[zone] = valInt },
                                    label = { Text(lbl) }
                                )
                            }
                        }
                    }
                }
            }

            if (!showAllZones) {
                TextButton(onClick = { showAllZones = true }) {
                    Text("Show all 12 muscle groups")
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = FutureMeColors.DarkCrimson.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, FutureMeColors.DarkCrimson.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Safety Red Flags",
                        style = MaterialTheme.typography.labelLarge,
                        color = FutureMeColors.DarkCrimson
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = sharpOrJointPain, onCheckedChange = { sharpOrJointPain = it })
                        Text("Sharp or joint pain", style = MaterialTheme.typography.bodyMedium)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = swelling, onCheckedChange = { swelling = it })
                        Text("Visible swelling", style = MaterialTheme.typography.bodyMedium)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = darkUrine, onCheckedChange = { darkUrine = it })
                        Text("Dark urine (seek urgent care immediately if paired with muscle pain/weakness)", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Button(
                onClick = { onSave(scores.toMap(), sharpOrJointPain, swelling, darkUrine) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Morning Check-In")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun BodyMeasurementDialog(
    currentWeightKg: Double?,
    currentHeightCm: Double?,
    onDismiss: () -> Unit,
    onSave: (Double?, Double?) -> Unit
) {
    var weightText by remember { mutableStateOf(currentWeightKg?.toString() ?: "") }
    var heightText by remember { mutableStateOf(currentHeightCm?.toString() ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Optional Local Body Stats") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Stored locally on device only. BMI is a rough screening number (Indian overweight cut-off >= 23) and cannot separate muscle from fat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text("Weight (kg)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                OutlinedTextField(
                    value = heightText,
                    onValueChange = { heightText = it },
                    label = { Text("Height (cm)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(weightText.toDoubleOrNull(), heightText.toDoubleOrNull()) }) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecordBenchmarkDialog(
    challenges: List<Challenge>,
    preselectedChallenge: Challenge? = null,
    onDismiss: () -> Unit,
    onSave: (challengeId: String?, title: String, category: ActivityCategory, scoreValue: Double, unitLabel: String, conditionNote: String?) -> Unit
) {
    var selectedChallengeId by remember { mutableStateOf(preselectedChallenge?.id) }
    var title by remember {
        mutableStateOf(
            preselectedChallenge?.let { "Max ${it.title} Check" } ?: "Max Strict Push-Ups Check"
        )
    }
    var category by remember { mutableStateOf(preselectedChallenge?.category ?: ActivityCategory.STRENGTH) }
    var scoreText by remember { mutableStateOf("") }
    var unitText by remember { mutableStateOf(preselectedChallenge?.unitLabel ?: "reps") }
    var conditionText by remember { mutableStateOf("Rested, consistent form & tempo") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Comparable Benchmark") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Repeat every 14–28 days under matching conditions to measure genuine improvement.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (challenges.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        challenges.forEach { ch ->
                            FilterChip(
                                selected = selectedChallengeId == ch.id,
                                onClick = {
                                    selectedChallengeId = ch.id
                                    title = "Max ${ch.title} Check"
                                    category = ch.category
                                    unitText = ch.unitLabel
                                },
                                label = { Text(ch.title) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Benchmark name") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = scoreText,
                        onValueChange = { scoreText = it },
                        label = { Text("Score") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unitText,
                        onValueChange = { unitText = it },
                        label = { Text("Unit") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = conditionText,
                    onValueChange = { conditionText = it },
                    label = { Text("Matching conditions note") }
                )
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && (scoreText.toDoubleOrNull() ?: 0.0) > 0.0,
                onClick = {
                    val v = scoreText.toDoubleOrNull() ?: return@Button
                    onSave(selectedChallengeId, title, category, v, unitText, conditionText)
                }
            ) { Text("Save Benchmark") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
