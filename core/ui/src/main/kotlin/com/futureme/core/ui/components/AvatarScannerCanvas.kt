package com.futureme.core.ui.components

import android.graphics.Matrix
import android.graphics.Region
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.futureme.core.model.AnatomyViewSide
import com.futureme.core.model.BodyZone
import com.futureme.core.model.BodyZoneSummary
import com.futureme.core.model.MuscleReadinessState
import com.futureme.core.model.TrainingLoadState
import com.futureme.core.ui.theme.FutureMeColors

enum class AnatomyMapOverlayMode(val label: String) {
    TRAINING_LOAD("Training Load"),
    ESTIMATED_READINESS("Estimated Readiness")
}

private data class ParsedAnatomicalPath(
    val meta: AnatomicalMusclePath,
    val baseAndroidPath: android.graphics.Path
)

/**
 * Interactive 2D anterior/posterior anatomical vector scanner rendered on Jetpack Compose Canvas.
 * Uses Apache-2.0 vulovix/body-muscles paths with pinch-to-zoom, pan, true Android Path/Region
 * hit testing (preserving left/right anatomical identity), and accessible zone chips.
 *
 * Modular seam preserved so a future GLB/3D renderer can swap behind the same BodyZoneSummary state.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AvatarScannerCanvas(
    summaries: Map<BodyZone, BodyZoneSummary>,
    selectedZone: BodyZone?,
    onZoneSelected: (BodyZone, AnatomicalMusclePath?) -> Unit,
    modifier: Modifier = Modifier
) {
    var viewSide by remember { mutableStateOf(AnatomyViewSide.FRONT) }
    var overlayMode by remember { mutableStateOf(AnatomyMapOverlayMode.TRAINING_LOAD) }
    var selectedPathId by remember { mutableStateOf<String?>(null) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val density = LocalDensity.current
    val hitTolerancePx = with(density) { 8.dp.toPx().toInt() }

    val activePaths = remember(viewSide) {
        val raw = if (viewSide == AnatomyViewSide.FRONT) {
            AnatomySvgCatalog.frontPaths
        } else {
            AnatomySvgCatalog.backPaths
        }
        raw.mapNotNull { item ->
            runCatching {
                val composePath: Path = PathParser().parsePathString(item.svgPathData).toPath()
                ParsedAnatomicalPath(item, composePath.asAndroidPath())
            }.getOrNull()
        }
    }

    val originX = if (viewSide == AnatomyViewSide.FRONT) {
        AnatomySvgCatalog.FRONT_ORIGIN_X
    } else {
        AnatomySvgCatalog.BACK_ORIGIN_X
    }

    fun buildTransformMatrix(size: IntSize, currentZoom: Float, currentPan: Offset): Matrix {
        val matrix = Matrix()
        if (size.width <= 0 || size.height <= 0) return matrix
        val w = size.width.toFloat()
        val h = size.height.toFloat()
        val baseScale = minOf(
            w / AnatomySvgCatalog.VIEW_WIDTH,
            h / AnatomySvgCatalog.VIEW_HEIGHT
        ) * 0.92f
        val effectiveScale = baseScale * currentZoom
        val centerX = originX + AnatomySvgCatalog.VIEW_WIDTH / 2f
        val centerY = AnatomySvgCatalog.VIEW_HEIGHT / 2f
        matrix.postTranslate(-centerX, -centerY)
        matrix.postScale(effectiveScale, effectiveScale)
        matrix.postTranslate(w / 2f + currentPan.x, h / 2f + currentPan.y)
        return matrix
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Controls: Front/Back + Load vs Readiness + Reset Zoom
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = viewSide == AnatomyViewSide.FRONT,
                    onClick = {
                        viewSide = AnatomyViewSide.FRONT
                        selectedPathId = null
                    },
                    label = { Text("Front") },
                    modifier = Modifier.testTag("anatomy_view_front")
                )
                FilterChip(
                    selected = viewSide == AnatomyViewSide.BACK,
                    onClick = {
                        viewSide = AnatomyViewSide.BACK
                        selectedPathId = null
                    },
                    label = { Text("Back") },
                    modifier = Modifier.testTag("anatomy_view_back")
                )
            }

            if (zoom > 1.05f || panOffset != Offset.Zero) {
                OutlinedButton(
                    onClick = {
                        zoom = 1f
                        panOffset = Offset.Zero
                    }
                ) {
                    Text("Reset View")
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AnatomyMapOverlayMode.entries.forEach { mode ->
                FilterChip(
                    selected = overlayMode == mode,
                    onClick = { overlayMode = mode },
                    label = { Text(mode.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = FutureMeColors.Promise.copy(alpha = 0.22f),
                        selectedLabelColor = FutureMeColors.Promise
                    ),
                    modifier = Modifier.testTag("anatomy_mode_${mode.name}")
                )
            }
        }

        // Interactive 2D Anatomy Scanner Box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(FutureMeColors.VoidPanel.copy(alpha = 0.88f))
                .border(1.dp, FutureMeColors.Paper.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                .onSizeChanged { canvasSize = it }
                .pointerInput(viewSide) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        val nextZoom = (zoom * gestureZoom).coerceIn(1f, 3.2f)
                        zoom = nextZoom
                        val maxPanX = (canvasSize.width * (nextZoom - 1f)) * 0.6f + 60f
                        val maxPanY = (canvasSize.height * (nextZoom - 1f)) * 0.6f + 60f
                        panOffset = Offset(
                            x = (panOffset.x + pan.x).coerceIn(-maxPanX, maxPanX),
                            y = (panOffset.y + pan.y).coerceIn(-maxPanY, maxPanY)
                        )
                    }
                }
                .pointerInput(viewSide, canvasSize, zoom, panOffset) {
                    detectTapGestures { tap ->
                        if (canvasSize.width <= 0 || canvasSize.height <= 0) return@detectTapGestures
                        val matrix = buildTransformMatrix(canvasSize, zoom, panOffset)
                        val clip = Region(0, 0, canvasSize.width, canvasSize.height)
                        val tx = tap.x.toInt()
                        val ty = tap.y.toInt()

                        var hit: ParsedAnatomicalPath? = null
                        val transformed = android.graphics.Path()
                        val region = Region()

                        // Pass 1: exact vector path containment
                        for (entry in activePaths.asReversed()) {
                            if (entry.meta.bodyZone == null) continue
                            transformed.reset()
                            entry.baseAndroidPath.transform(matrix, transformed)
                            region.setEmpty()
                            region.setPath(transformed, clip)
                            if (region.contains(tx, ty)) {
                                hit = entry
                                break
                            }
                        }

                        // Pass 2: narrow path tolerance (8dp) for slender groups like forearms/calves
                        if (hit == null && hitTolerancePx > 0) {
                            val offsets = listOf(
                                hitTolerancePx to 0,
                                -hitTolerancePx to 0,
                                0 to hitTolerancePx,
                                0 to -hitTolerancePx
                            )
                            outer@ for (entry in activePaths.asReversed()) {
                                if (entry.meta.bodyZone == null) continue
                                transformed.reset()
                                entry.baseAndroidPath.transform(matrix, transformed)
                                region.setEmpty()
                                region.setPath(transformed, clip)
                                for ((dx, dy) in offsets) {
                                    if (region.contains(tx + dx, ty + dy)) {
                                        hit = entry
                                        break@outer
                                    }
                                }
                            }
                        }

                        val zone = hit?.meta?.bodyZone
                        if (zone != null) {
                            selectedPathId = hit.meta.id
                            onZoneSelected(zone, hit.meta)
                        }
                    }
                }
                .semantics {
                    contentDescription = "Interactive 2D ${viewSide.name.lowercase()} anatomical map. Pinch to zoom, tap a muscle or use quick-select zone buttons below."
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val matrix = buildTransformMatrix(
                    IntSize(size.width.toInt(), size.height.toInt()),
                    zoom,
                    panOffset
                )

                // Subtle Obsidian HUD scanner reticle grid
                val gridStep = 28.dp.toPx()
                val gridColor = FutureMeColors.Promise.copy(alpha = 0.06f)
                var gx = gridStep
                while (gx < size.width) {
                    drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                    gx += gridStep
                }
                var gy = gridStep
                while (gy < size.height) {
                    drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                    gy += gridStep
                }

                // Draw non-muscle structural anatomy first, then interactive muscle paths
                val ordered = activePaths.sortedBy { if (it.meta.bodyZone == null) 0 else 1 }
                val tmpPath = android.graphics.Path()
                for (entry in ordered) {
                    tmpPath.reset()
                    entry.baseAndroidPath.transform(matrix, tmpPath)
                    val composePath = tmpPath.asComposePath()
                    val zone = entry.meta.bodyZone
                    if (zone == null) {
                        drawPath(
                            path = composePath,
                            color = Color(0xFF1A2034)
                        )
                        drawPath(
                            path = composePath,
                            color = FutureMeColors.Paper.copy(alpha = 0.14f),
                            style = Stroke(width = 1f)
                        )
                    } else {
                        val summary = summaries[zone]
                        val fillColor = resolveFillColor(overlayMode, summary)
                        val isZoneSelected = zone == selectedZone
                        val isExactPathSelected = entry.meta.id == selectedPathId

                        drawPath(
                            path = composePath,
                            color = if (isZoneSelected) fillColor.copy(alpha = 0.95f) else fillColor.copy(alpha = 0.78f)
                        )
                        drawPath(
                            path = composePath,
                            color = when {
                                isExactPathSelected -> FutureMeColors.Signal
                                isZoneSelected -> FutureMeColors.Promise
                                else -> FutureMeColors.VoidObsidian.copy(alpha = 0.85f)
                            },
                            style = Stroke(
                                width = when {
                                    isExactPathSelected -> 3.2f
                                    isZoneSelected -> 2.1f
                                    else -> 1.1f
                                }
                            )
                        )
                    }
                }
            }

            // Corner HUD tag identifying interactive 2D mode honestly
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                color = FutureMeColors.VoidObsidian.copy(alpha = 0.78f),
                contentColor = FutureMeColors.Paper,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, FutureMeColors.Paper.copy(alpha = 0.12f))
            ) {
                Text(
                    text = "2D Body Map · ${viewSide.name.lowercase().replaceFirstChar { it.uppercase() }} · ${String.format("%.1fx", zoom)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = FutureMeColors.Promise,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Accessible Legend (separate Load vs Readiness color systems)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val legendItems = if (overlayMode == AnatomyMapOverlayMode.TRAINING_LOAD) {
                listOf(
                    "High Load" to Color(0xFFE11D48),
                    "Moderate" to Color(0xFFF59E0B),
                    "Low" to Color(0xFF3B82F6),
                    "No Data" to Color(0xFF334155)
                )
            } else {
                listOf(
                    "Recovery in Progress" to Color(0xFFE11D48),
                    "Lighter Suggested" to Color(0xFFF59E0B),
                    "Readiness Favourable" to Color(0xFF14B8A6),
                    "Insufficient Data" to Color(0xFF475569)
                )
            }
            legendItems.forEach { (label, color) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(color)
                    )
                    Text(label, style = MaterialTheme.typography.labelSmall, color = FutureMeColors.MutedSlate)
                }
            }
        }

        // Accessible Zone Quick-Selector (fallback & TalkBack-friendly direct selection)
        Text(
            "Body Zones (Accessible Direct Select)",
            style = MaterialTheme.typography.labelLarge,
            color = FutureMeColors.MutedSlate
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BodyZone.entries.forEach { zone ->
                val summary = summaries[zone]
                val chipColor = resolveFillColor(overlayMode, summary)
                val selected = selectedZone == zone
                FilterChip(
                    selected = selected,
                    onClick = {
                        val matchingPath = (AnatomySvgCatalog.frontPaths + AnatomySvgCatalog.backPaths)
                            .firstOrNull { it.bodyZone == zone }
                        if (matchingPath != null) {
                            viewSide = matchingPath.view
                            selectedPathId = matchingPath.id
                        }
                        onZoneSelected(zone, matchingPath)
                    },
                    label = {
                        Text(
                            text = "${zone.code} · ${zone.displayName}",
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(chipColor)
                        )
                    },
                    modifier = Modifier.testTag("zone_chip_${zone.name}")
                )
            }
        }
        Spacer(Modifier.height(2.dp))
    }
}

internal fun resolveFillColor(mode: AnatomyMapOverlayMode, summary: BodyZoneSummary?): Color =
    if (mode == AnatomyMapOverlayMode.TRAINING_LOAD) {
        when (summary?.loadState ?: TrainingLoadState.NO_DATA) {
            TrainingLoadState.NO_DATA -> Color(0xFF334155)
            TrainingLoadState.LOW -> Color(0xFF3B82F6)
            TrainingLoadState.MODERATE -> Color(0xFFF59E0B)
            TrainingLoadState.HIGH -> Color(0xFFE11D48)
        }
    } else {
        when (summary?.readinessEstimate?.readinessState ?: MuscleReadinessState.INSUFFICIENT_DATA) {
            MuscleReadinessState.INSUFFICIENT_DATA -> Color(0xFF475569)
            MuscleReadinessState.RECOVERY_IN_PROGRESS -> Color(0xFFE11D48)
            MuscleReadinessState.LIGHTER_ACTIVITY_SUGGESTED -> Color(0xFFF59E0B)
            MuscleReadinessState.READINESS_FAVOURABLE -> Color(0xFF14B8A6)
        }
    }
