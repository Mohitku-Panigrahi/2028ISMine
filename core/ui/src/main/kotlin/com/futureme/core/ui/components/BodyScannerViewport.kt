package com.futureme.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.futureme.core.model.AnatomicalMuscleMeta
import com.futureme.core.model.BodyZone
import com.futureme.core.model.BodyZoneSummary

/**
 * Pure-Compose interactive 2D anatomical muscle scanner (Apache-2.0 vulovix/body-muscles).
 * Zero native JNI/OpenGL dependencies, instant load, and crash-free across device lifecycles.
 */
@Composable
fun BodyScannerViewport(
    summaries: Map<BodyZone, BodyZoneSummary>,
    selectedZone: BodyZone?,
    selectedStructure: AnatomicalMuscleMeta?,
    onZoneSelected: (BodyZone, AnatomicalMusclePath?, AnatomicalMuscleMeta?) -> Unit,
    onAncillaryStructureTapped: (AnatomicalMuscleMeta) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAttributionDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "2D Interactive Muscle Map",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary
            )
            OutlinedButton(
                onClick = { showAttributionDialog = true },
                modifier = Modifier.testTag("anatomy_attribution_button")
            ) {
                Text(
                    text = "2D License",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        AvatarScannerCanvas(
            summaries = summaries,
            selectedZone = selectedZone,
            onZoneSelected = { zone, path -> onZoneSelected(zone, path, null) }
        )
    }

    if (showAttributionDialog) {
        AlertDialog(
            onDismissRequest = { showAttributionDialog = false },
            title = { Text("Anatomy Assets & Licensing") },
            text = {
                Text(
                    text = "2D Anatomical Map: vulovix/body-muscles (Apache License 2.0), commit 15c8085.\n" +
                        "Pure Compose vector rendering with Front/Back views, pinch-to-zoom, and 12 muscle zone overlays.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(onClick = { showAttributionDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}
