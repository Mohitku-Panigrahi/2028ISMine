package com.futureme.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.health.connect.client.PermissionController
import com.futureme.app.FutureMeUiModel
import com.futureme.app.MainViewModel
import com.futureme.app.R
import com.futureme.core.data.health.HealthConnectAdapter
import com.futureme.core.data.prefs.ThemeSetting
import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.DayConsistencyState
import com.futureme.core.model.HealthSdkAvailability
import com.futureme.core.model.InsightSeverity
import com.futureme.core.model.PersonaPreference
import com.futureme.core.model.PersonaVisualStyle
import com.futureme.core.model.ReminderRule
import com.futureme.core.ui.components.FutureMeCard
import com.futureme.core.ui.components.ObsidianGlassPanel
import com.futureme.core.ui.components.SquareContributionMatrix
import com.futureme.core.ui.theme.FutureMeColors

@Composable
fun ProgressScreen(
    modifier: Modifier,
    state: FutureMeUiModel
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Evolution · Multi-Dimensional Stats",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                "Independent progression metrics derived directly from logged records — no arbitrary cross-category Life Score.",
                style = MaterialTheme.typography.bodyMedium,
                color = FutureMeColors.MutedSlate
            )
        }

        // Independent category stats (zero misleading single-number combining)
        item {
            val validLogs = state.timeline.filter { !it.isSuperseded }
            val physicalCount = validLogs.count { it.category == ActivityCategory.STRENGTH || it.category == ActivityCategory.MOBILITY_FLEXIBILITY }
            val walkingCount = validLogs.count { it.category == ActivityCategory.WALKING_CARDIO }
            val cognitiveCount = validLogs.count { it.category == ActivityCategory.DSA_CODING || it.category == ActivityCategory.COGNITIVE_CHESS }
            val coordDisciplineCount = validLogs.count { it.category == ActivityCategory.COORDINATION || it.category == ActivityCategory.DISCIPLINE || it.category == ActivityCategory.HABIT }

            ObsidianGlassPanel(glowAccent = FutureMeColors.Promise) {
                Text("Records by Area (Real Logs Only)", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Physical Training: $physicalCount logs · Walking & Cardio: $walkingCount logs · Cognitive/DSA: $cognitiveCount logs · Coordination & Discipline: $coordDisciplineCount logs",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FutureMeColors.Promise
                )
            }
        }

        state.hudSummary?.let { hud ->
            item {
                ObsidianGlassPanel(glowAccent = FutureMeColors.Signal) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("28-Day Square Matrix", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (hud.disciplineSummary.distinctActiveDays == 1) {
                                "1 active day"
                            } else {
                                "${hud.disciplineSummary.distinctActiveDays} active days"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = FutureMeColors.Signal
                        )
                    }
                    val mapped = hud.activityDensityMatrix28.map { hits ->
                        when {
                            hits >= 2 -> DayConsistencyState.CONQUERED
                            hits == 1 -> DayConsistencyState.PARTIAL
                            else -> DayConsistencyState.UNLOGGED
                        }
                    }
                    SquareContributionMatrix(
                        states = mapped.take(14),
                        accentColor = FutureMeColors.Promise,
                        squareSize = 14.dp
                    )
                    SquareContributionMatrix(
                        states = mapped.drop(14),
                        accentColor = FutureMeColors.Signal,
                        squareSize = 14.dp
                    )
                }
            }
        }

        item {
            val minDays = state.preferences.forecastMinDays
            FutureMeCard {
                Text("Data Sufficiency", style = MaterialTheme.typography.titleMedium)
                val status = if (state.usableHistoryDays < minDays) {
                    "Building your baseline (${state.usableHistoryDays}/$minDays active ${if (state.usableHistoryDays == 1) "day" else "days"}). Statistical forecasts remain suppressed until $minDays days."
                } else {
                    "Baseline active (${state.usableHistoryDays} distinct active days across ${state.eventCount} immutable events)."
                }
                Text(status, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                state.intelligenceSnapshot?.evaluationReport?.let { eval ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        eval.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = FutureMeColors.Promise
                    )
                }
            }
        }

        val snapshot = state.intelligenceSnapshot
        if (snapshot != null && snapshot.forecastsByChallengeId.isNotEmpty()) {
            item {
                Text("Goal Forecast Bands", style = MaterialTheme.typography.titleLarge)
            }
            items(snapshot.forecastsByChallengeId.values.toList(), key = { "fc_${it.challengeId}" }) { fc ->
                FutureMeCard {
                    Text(fc.challengeTitle, style = MaterialTheme.typography.titleMedium)
                    if (!fc.isSufficient) {
                        Text(
                            fc.suppressionReason ?: "Suppressed below 14 active days.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val opt = fc.optimisticDateIso ?: "-"
                        val likely = fc.likelyDateIso ?: "Pace too low to project"
                        val cons = fc.conservativeDateIso ?: "Beyond horizon"
                        Text(
                            "Likely: $likely (Range: $opt to $cons) · ${fc.confidence.name}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FutureMeColors.Signal
                        )
                        Text(
                            "14d avg: ${String.format("%.1f", fc.trailing14DayMean)}/day · 7d avg: ${String.format("%.1f", fc.trailing7DayMean)}/day · Trend: ${fc.trendDirection.name}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            "${fc.provenanceSummary} ${fc.disclaimer}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (snapshot != null && snapshot.insights.isNotEmpty()) {
            item {
                Text("Explainable Insights", style = MaterialTheme.typography.titleLarge)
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
                        "Why: ${insight.explanation} (${insight.evidenceWindow} · ${insight.traceableRecordIds.size} records)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (state.preferences.lastHealthStepsToday != null ||
            state.preferences.lastHealthSleepHours != null ||
            state.preferences.lastHealthAvgHeartRateBpm != null ||
            state.preferences.lastHealthDistanceMeters != null ||
            state.preferences.lastHealthActiveCaloriesKcal != null
        ) {
            item {
                FutureMeCard {
                    Text("Health Connect Signals (Optional)", style = MaterialTheme.typography.titleMedium)
                    val parts = buildList {
                        state.preferences.lastHealthStepsToday?.let { add("Steps today: $it") }
                        state.preferences.lastHealthDistanceMeters?.let { add("Distance: ${String.format("%.2f", it / 1000.0)} km") }
                        state.preferences.lastHealthActiveCaloriesKcal?.let { add("Active energy: ${it.toInt()} kcal") }
                        state.preferences.lastHealthSleepHours?.let { add("Sleep: ${it}h") }
                        state.preferences.lastHealthAvgHeartRateBpm?.let { add("Avg HR: $it bpm") }
                    }
                    Text(
                        parts.joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = FutureMeColors.Promise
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
                    if (mb.exposures.isNotEmpty()) {
                        Text(
                            mb.exposures.joinToString(" · ") { "${it.muscleGroup.name}: ${it.weightedSets.toInt()}" },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    mb.imbalanceNotice?.let { notice ->
                        Text(notice, style = MaterialTheme.typography.bodyMedium, color = FutureMeColors.Rest)
                    }
                }
            }
        }

        item {
            Text("Records of Strength (Preserved)", style = MaterialTheme.typography.titleLarge)
        }
        if (state.personalRecords.isEmpty()) {
            item {
                FutureMeCard {
                    Text(
                        "No recorded performances yet. Records stay preserved even when you rest.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(state.personalRecords, key = { "${it.exerciseTitle}_${it.unitLabel}" }) { pr ->
                FutureMeCard {
                    Text(pr.exerciseTitle, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Best single log: ${pr.maxSingleQuantity.toInt()} ${pr.unitLabel}" +
                            (pr.maxWeightKg?.let { " · Max load ${it}kg" } ?: ""),
                        style = MaterialTheme.typography.bodyMedium,
                        color = FutureMeColors.Signal
                    )
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Profile & Privacy",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        item {
            FutureMeCard {
                Text("Smart Reminders (Quiet Hours 22:00–07:00)", style = MaterialTheme.typography.titleMedium)
                Text(
                    "User-controlled, calm nudges. Snooze or disable anytime.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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

        item {
            FutureMeCard {
                Text("Health Connect (Optional)", style = MaterialTheme.typography.titleMedium)
                val hcLabel = when (state.healthSdkAvailability) {
                    HealthSdkAvailability.AVAILABLE -> if (state.healthPermissionsGranted) {
                        "Connected · Core Steps/Workouts enabled. Optional telemetry can be requested individually below without double-counting."
                    } else {
                        "Available · Permission not granted (manual logging works fully)."
                    }
                    HealthSdkAvailability.UPDATE_REQUIRED -> "Health Connect update required on this device."
                    HealthSdkAvailability.UNAVAILABLE -> "Not available on this device — manual logging active."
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
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Optional Telemetry (request individually only if needed):",
                        style = MaterialTheme.typography.labelLarge,
                        color = FutureMeColors.MutedSlate
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = {
                            healthPermissionLauncher.launch(setOf(HealthConnectAdapter.SLEEP_PERMISSION))
                        }) { Text("Grant Sleep") }
                        OutlinedButton(onClick = {
                            healthPermissionLauncher.launch(setOf(HealthConnectAdapter.HEART_RATE_PERMISSION))
                        }) { Text("Grant Heart Rate") }
                        OutlinedButton(onClick = {
                            healthPermissionLauncher.launch(setOf(HealthConnectAdapter.DISTANCE_PERMISSION))
                        }) { Text("Grant Distance") }
                        OutlinedButton(onClick = {
                            healthPermissionLauncher.launch(setOf(HealthConnectAdapter.ACTIVE_CALORIES_PERMISSION))
                        }) { Text("Grant Active kcal") }
                    }
                }
            }
        }

        item {
            FutureMeCard {
                Text("Appearance & Motion", style = MaterialTheme.typography.titleMedium)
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
                    Text("Game HUD & Mastery Ranks", style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = state.preferences.gamificationHudEnabled,
                        onCheckedChange = viewModel::setGamificationHudEnabled
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Use Personal Portrait in Hero", style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = state.preferences.usePersonalPortraitInHero,
                        onCheckedChange = viewModel::setUsePersonalPortraitInHero
                    )
                }
                Text("Character Persona Rule", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        PersonaPreference.AUTO to "Auto (Context)",
                        PersonaPreference.ALWAYS_IDEAL to "Ideal Self",
                        PersonaPreference.ALWAYS_DARK to "Dark Alter Ego"
                    ).forEach { (pref, label) ->
                        FilterChip(
                            selected = state.preferences.personaPreference == pref,
                            onClick = { viewModel.setPersonaPreference(pref) },
                            label = { Text(label) }
                        )
                    }
                }
                Text("Character Visual Style", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        PersonaVisualStyle.ANIME to "Anime",
                        PersonaVisualStyle.PHOTOREALISTIC to "Photorealistic"
                    ).forEach { (style, label) ->
                        FilterChip(
                            selected = state.preferences.personaVisualStyle == style,
                            onClick = { viewModel.setPersonaVisualStyle(style) },
                            label = { Text(label) }
                        )
                    }
                }
                Text(
                    "Daily Step Goal (${state.preferences.dailyStepGoal} steps)",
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
                Text(
                    "Forecast Unlock Threshold (${state.preferences.forecastMinDays} days)",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(7, 14, 21, 30).forEach { days ->
                        FilterChip(
                            selected = state.preferences.forecastMinDays == days,
                            onClick = { viewModel.setForecastMinDays(days) },
                            label = { Text("${days}d") }
                        )
                    }
                }
            }
        }

        state.characterProfile?.let { profile ->
            item {
                FutureMeCard {
                    Text(
                        "Character Evolution (Lv ${profile.activeStage.levelNumber} · ${profile.activeStage.label})",
                        style = MaterialTheme.typography.titleMedium,
                        color = FutureMeColors.Signal
                    )
                    Text(
                        "Unlocked by consistent training days and completed challenges — never arbitrary login streaks.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(
                                painter = painterResource(id = R.drawable.anime_ideal_planning),
                                contentDescription = "Ideal Future Self artwork",
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Text("Ideal Future Self", style = MaterialTheme.typography.labelLarge, color = FutureMeColors.Promise)
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(
                                painter = painterResource(id = R.drawable.anime_dark_planning),
                                contentDescription = "Dark Alter Ego artwork",
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Text("Dark Alter Ego", style = MaterialTheme.typography.labelLarge, color = FutureMeColors.DarkCrimson)
                        }
                    }
                    profile.milestones.forEach { m ->
                        Text(
                            text = if (m.unlocked) "Unlocked · ${m.title}: ${m.requirement}" else "Locked · ${m.title}: ${m.requirement}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (m.unlocked) FutureMeColors.Promise else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            FutureMeCard {
                Text("Data Sovereignty (Local-First)", style = MaterialTheme.typography.titleMedium)
                Text(
                    "All records stay on-device. Android cloud auto-backup is disabled.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        viewModel.exportBackup { json ->
                            pendingExportJson = json
                            exportLauncher.launch("future_me_backup.json")
                        }
                    }) { Text("Export JSON") }
                    OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json")) }) {
                        Text("Import JSON")
                    }
                }
                TextButton(onClick = viewModel::clearAllData) {
                    Text("Clear Local Data")
                }
            }
        }
        item {
            FutureMeCard {
                Text("Third-Party Notices & Asset Provenance", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Interactive 2D anatomical muscle vectors adapted from vulovix/body-muscles (Apache-2.0); typography uses Space Grotesk & Inter (SIL OFL-1.1).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(onClick = { showNoticesDialog = true }) {
                    Text("View Licenses & Provenance")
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
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "1. vulovix/body-muscles (Apache License 2.0)\n" +
                            "Source: https://github.com/vulovix/body-muscles\n" +
                            "Commit: 15c8085ee97cb94c51f92c75224416b15f955b5c\n" +
                            "Used for the 2D interactive anatomical map in The Forge.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "2. Space Grotesk & Inter (SIL Open Font License 1.1)\n" +
                            "Static font families bundled locally.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "3. Pixabay Atmospheric Artwork (Pixabay Content License)\n" +
                            "Bundled WebP backdrop visuals only; user reference photographs in Images/ are never bundled in the APK.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showNoticesDialog = false }) { Text("Close") }
            }
        )
    }
}
