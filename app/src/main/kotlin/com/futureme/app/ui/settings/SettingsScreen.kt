package com.futureme.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import com.futureme.app.FutureMeUiModel
import com.futureme.app.MainViewModel
import com.futureme.app.R
import com.futureme.core.data.health.HealthConnectAdapter
import com.futureme.core.data.prefs.ThemeSetting
import com.futureme.core.model.HealthSdkAvailability
import com.futureme.core.model.ReminderRule
import com.futureme.core.ui.components.FutureMeCard
import com.futureme.core.ui.theme.AotColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileAndPrivacyScreen(
    modifier: Modifier,
    state: FutureMeUiModel,
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    var pendingExportJson by remember { mutableStateOf<String?>(null) }
    var pendingReminderToEnable by remember { mutableStateOf<ReminderRule?>(null) }
    var showNoticesDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val payload = pendingExportJson
        if (uri != null && payload != null) {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(payload.toByteArray(Charsets.UTF_8))
            }
        }
        pendingExportJson = null
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (content != null) viewModel.importBackup(content)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        pendingReminderToEnable?.let { rule ->
            viewModel.toggleReminder(context, rule, enabled = true)
        }
        pendingReminderToEnable = null
    }

    val healthPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        val hasRequired = granted.containsAll(HealthConnectAdapter.REQUIRED_PERMISSIONS)
        viewModel.onHealthPermissionsResult(context, hasRequired)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 6.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = Color(0xEB101412)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(82.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.aot_bg_barracks_gear),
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
                                    0.55f to Color(0x990E1210),
                                    1.0f to Color(0xF00A0C0B)
                                )
                            )
                    )
                    Text(
                        text = "Barracks · Targets & Settings",
                        style = MaterialTheme.typography.titleLarge,
                        color = AotColors.Parchment,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // 1. Daily Targets & Display
        item {
            FutureMeCard {
                Text("Daily Targets & Display", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Daily Step Goal (${state.preferences.dailyStepGoal / 1000}k steps)",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(5_000L, 8_000L, 10_000L, 12_000L).forEach { goal ->
                        FilterChip(
                            selected = state.preferences.dailyStepGoal == goal,
                            onClick = { viewModel.setDailyStepGoal(goal) },
                            label = { Text("${goal / 1000}k") }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Dark Mode", style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = state.preferences.themeSetting == ThemeSetting.DARK,
                        onCheckedChange = { isDark ->
                            viewModel.setTheme(if (isDark) ThemeSetting.DARK else ThemeSetting.LIGHT)
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Reduce Motion", style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = state.preferences.reducedMotionOverride,
                        onCheckedChange = viewModel::setReducedMotion
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Survey Corps Tactical HUD",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Switch(
                        checked = state.preferences.aotSurveyHudEnabled,
                        onCheckedChange = viewModel::setAotSurveyHudEnabled
                    )
                }
            }
        }

        // 2. Quiet Reminders
        item {
            FutureMeCard {
                Text("Reminders (22:00–07:00 Quiet)", style = MaterialTheme.typography.titleMedium)
                state.reminderRules.forEach { rule ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${rule.title} (${String.format("%02d:%02d", rule.triggerHour, rule.triggerMinute)})",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = rule.enabled,
                            onCheckedChange = { wantEnabled ->
                                if (wantEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    pendingReminderToEnable = rule
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.toggleReminder(context, rule, wantEnabled)
                                }
                            }
                        )
                    }
                }
            }
        }

        // 3. Health Connect (Optional)
        item {
            FutureMeCard {
                Text("Health Connect (Optional)", style = MaterialTheme.typography.titleMedium)
                val hcLabel = when (state.healthSdkAvailability) {
                    HealthSdkAvailability.AVAILABLE -> if (state.healthPermissionsGranted) {
                        "Connected · Local steps & workouts."
                    } else {
                        "Available · Optional offline sync."
                    }
                    HealthSdkAvailability.UPDATE_REQUIRED -> "Update Health Connect."
                    HealthSdkAvailability.UNAVAILABLE -> "Unavailable · Manual mode active."
                }
                Text(hcLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (state.healthSdkAvailability == HealthSdkAvailability.AVAILABLE) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!state.healthPermissionsGranted) {
                            Button(onClick = {
                                healthPermissionLauncher.launch(HealthConnectAdapter.REQUIRED_PERMISSIONS)
                            }) { Text("Connect Steps & Workouts") }
                        } else {
                            Button(onClick = viewModel::syncHealthNow) { Text("Sync Now") }
                            OutlinedButton(onClick = { viewModel.disconnectHealthConnect(context) }) {
                                Text("Pause Sync")
                            }
                            OutlinedButton(onClick = {
                                healthPermissionLauncher.launch(setOf(HealthConnectAdapter.SLEEP_PERMISSION))
                            }) { Text("Sleep") }
                            OutlinedButton(onClick = {
                                healthPermissionLauncher.launch(setOf(HealthConnectAdapter.HEART_RATE_PERMISSION))
                            }) { Text("Heart Rate") }
                        }
                    }
                }
            }
        }

        // 4. Local Backup & Licenses
        item {
            FutureMeCard {
                Text("Privacy & Backup", style = MaterialTheme.typography.titleMedium)
                Text(
                    "On-device only. Auto-backup off.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        viewModel.exportBackup { json ->
                            pendingExportJson = json
                            exportLauncher.launch("2028ismine_backup.json")
                        }
                    }) { Text("Export JSON") }
                    OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json")) }) {
                        Text("Import JSON")
                    }
                    OutlinedButton(onClick = { showNoticesDialog = true }) {
                        Text("Licenses")
                    }
                }
                TextButton(onClick = viewModel::clearAllData) {
                    Text("Clear Local Data", color = AotColors.CrimsonFlare)
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showNoticesDialog) {
        AlertDialog(
            onDismissRequest = { showNoticesDialog = false },
            title = { Text("Third-Party Notices") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "1. vulovix/body-muscles (Apache License 2.0)\n" +
                            "Source: https://github.com/vulovix/body-muscles\n" +
                            "Used for the pure-Compose 2D interactive anatomical map.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "2. Space Grotesk & Inter (SIL Open Font License 1.1)\n" +
                            "Static font families bundled locally.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "3. Survey Corps / Atmospheric Artwork\n" +
                            "Bundled WebP backdrop visuals only; user photographs in Images/ are never bundled in the APK.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showNoticesDialog = false }) { Text("Close") }
            }
        )
    }
}
