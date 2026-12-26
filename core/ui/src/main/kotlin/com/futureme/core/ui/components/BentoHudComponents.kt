package com.futureme.core.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.futureme.core.model.DayConsistencyState
import com.futureme.core.model.DisciplineProgressSummary
import com.futureme.core.model.FutureSelfWarning
import com.futureme.core.model.PersonaMode
import com.futureme.core.model.WarningTone
import com.futureme.core.ui.theme.FutureMeColors
import com.futureme.core.ui.theme.LocalReducedMotion
import kotlin.math.max

/**
 * Signature square-pixel background pattern inspired by GitHub contribution matrices.
 * Renders scattered clusters of tiny squares across the obsidian backdrop, illuminating selected
 * squares proportionally to the user's real 28-day activity density.
 */
@Composable
fun SquarePixelBackdrop(
    density28: List<Int>,
    accentColor: Color = FutureMeColors.Rest,
    modifier: Modifier = Modifier
) {
    val activeDaysRatio = if (density28.isEmpty()) 0f else density28.count { it > 0 } / 28f

    Canvas(modifier = modifier.fillMaxSize()) {
        val cols = 16
        val cellW = size.width / cols
        val rows = (size.height / cellW).toInt().coerceIn(8, 36)

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                // Deterministic clustered pseudo-random hash for signature pixel groups
                val clusterHash = (((r / 2) * 73856093) xor ((c / 2) * 19349663)) and 0x7FFFFFFF
                val cellHash = ((r * 83492791) xor (c * 297121507)) and 0x7FFFFFFF
                val showInCluster = (clusterHash % 100) < 44 && (cellHash % 100) < 62
                if (showInCluster) {
                    val densityIndex = cellHash % max(1, density28.size)
                    val hits = density28.getOrElse(densityIndex) { 0 }
                    val isLit = hits > 0 && (cellHash % 100) < (24 + (activeDaysRatio * 55).toInt())
                    val sqSize = when {
                        cellHash % 3 == 0 -> cellW * 0.42f
                        cellHash % 2 == 0 -> cellW * 0.30f
                        else -> cellW * 0.22f
                    }
                    val alpha = when {
                        isLit && hits >= 2 -> 0.34f
                        isLit -> 0.20f
                        else -> 0.08f + (cellHash % 4) * 0.015f
                    }
                    val sqColor = when {
                        isLit && (cellHash % 4 == 0) -> FutureMeColors.Signal
                        isLit -> accentColor
                        else -> FutureMeColors.Paper
                    }
                    val x = c * cellW + (cellW - sqSize) * 0.5f
                    val y = r * cellW + (cellW - sqSize) * 0.5f
                    drawRoundRect(
                        color = sqColor.copy(alpha = alpha),
                        topLeft = Offset(x, y),
                        size = Size(sqSize, sqSize),
                        cornerRadius = CornerRadius(3.5f, 3.5f)
                    )
                }
            }
        }
    }
}

/**
 * Full-bleed custom Shadow-Warrior Alter Ego hero scene rendered in pure Compose Canvas
 * (keeps user's personal photos separate unless opted in via Profile preferences).
 */
@Composable
fun ShadowWarriorHero(
    personaMode: PersonaMode,
    warning: FutureSelfWarning?,
    discipline: DisciplineProgressSummary?,
    gamificationEnabled: Boolean,
    usePersonalPortrait: Boolean,
    @DrawableRes personalPortraitResId: Int? = null,
    @DrawableRes warriorArtworkResId: Int? = null,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val isDarkPersona = personaMode == PersonaMode.DARK_ALTER_EGO
    val accent = when (warning?.tone) {
        WarningTone.SURGE -> FutureMeColors.Signal
        WarningTone.RECOVERY -> FutureMeColors.Rest
        WarningTone.COMEBACK -> FutureMeColors.Promise
        else -> if (isDarkPersona) FutureMeColors.DarkCrimson else FutureMeColors.Promise
    }

    val pulse = if (reducedMotion) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "heroStarPulse")
        val value by transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.9f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200),
                repeatMode = RepeatMode.Reverse
            ),
            label = "starGlow"
        )
        value
    }

    val activeResId = if (usePersonalPortrait && personalPortraitResId != null) {
        personalPortraitResId
    } else {
        warriorArtworkResId
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 236.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "${warning?.headline ?: "2028ISMINE"}. ${warning?.quote ?: ""}"
            }
    ) {
        if (activeResId != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxWidth(0.76f)
                    .height(236.dp)
            ) {
                Image(
                    painter = painterResource(id = activeResId),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = BiasAlignment(0f, -0.45f),
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to FutureMeColors.VoidObsidian,
                                0.35f to FutureMeColors.VoidObsidian.copy(alpha = 0.45f),
                                1.0f to Color.Transparent
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to FutureMeColors.VoidObsidian.copy(alpha = 0.35f),
                                0.55f to Color.Transparent,
                                1.0f to FutureMeColors.VoidObsidian
                            )
                        )
                )
            }
        } else {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .height(236.dp)
            ) {
                val w = size.width
                val h = size.height
                val moonCenter = Offset(w * 0.78f, h * 0.28f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.28f + 0.12f * pulse),
                            FutureMeColors.Rest.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        center = moonCenter,
                        radius = h * 0.56f
                    ),
                    center = moonCenter,
                    radius = h * 0.56f
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.66f)
                .padding(horizontal = 4.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(accent)
                )
                Text(
                    text = warning?.headline ?: "TODAY'S FOCUS",
                    style = MaterialTheme.typography.labelLarge,
                    color = accent
                )
            }

            Text(
                text = "“${warning?.quote ?: "Every rep logged builds tomorrow."}”",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = "— ${warning?.attribution ?: "2028ISMINE"}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (gamificationEnabled && discipline != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FutureMeColors.VoidPanel.copy(alpha = 0.84f),
                    contentColor = FutureMeColors.Paper,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = discipline.tierTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = FutureMeColors.Signal
                            )
                            Text(
                                text = if (discipline.distinctActiveDays == 1) {
                                    "1 active day"
                                } else {
                                    "${discipline.distinctActiveDays} active days"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = FutureMeColors.Promise
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(FutureMeColors.Paper.copy(alpha = 0.1f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(discipline.progressToNextMilestone.coerceIn(0.06f, 1f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(accent, FutureMeColors.Signal)
                                        )
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * GitHub-inspired square contribution grid distinguishing conquered, partial, and unlogged days.
 */
@Composable
fun SquareContributionMatrix(
    states: List<DayConsistencyState>,
    accentColor: Color = FutureMeColors.Signal,
    squareSize: Dp = 11.dp,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        states.forEach { state ->
            when (state) {
                DayConsistencyState.CONQUERED -> Box(
                    modifier = Modifier
                        .size(squareSize)
                        .clip(RoundedCornerShape(2.5.dp))
                        .background(accentColor)
                )
                DayConsistencyState.PARTIAL -> Box(
                    modifier = Modifier
                        .size(squareSize)
                        .clip(RoundedCornerShape(2.5.dp))
                        .background(accentColor.copy(alpha = 0.28f))
                        .border(1.dp, accentColor, RoundedCornerShape(2.5.dp))
                )
                DayConsistencyState.UNLOGGED -> Box(
                    modifier = Modifier
                        .size(squareSize)
                        .clip(RoundedCornerShape(2.5.dp))
                        .background(FutureMeColors.Paper.copy(alpha = 0.07f))
                )
            }
        }
    }
}

@Composable
fun GlowingCircularRing(
    fraction: Float,
    centerPrimary: String,
    centerSecondary: String? = null,
    accentColor: Color,
    size: Dp = 74.dp,
    strokeWidth: Dp = 7.dp,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val animatedFraction by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = if (reducedMotion) tween(0) else tween(500),
        label = "ringFraction"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f + 2f
            val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)

            drawArc(
                color = FutureMeColors.Paper.copy(alpha = 0.1f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (animatedFraction > 0.01f) {
                // Soft outer halo
                drawArc(
                    color = accentColor.copy(alpha = 0.22f),
                    startAngle = -90f,
                    sweepAngle = 360f * animatedFraction,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx * 1.9f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = accentColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedFraction,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerPrimary,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (centerSecondary != null) {
                Text(
                    text = centerSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = accentColor
                )
            }
        }
    }
}

@Composable
fun MiniGlowSparkline(
    values: List<Double>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
    ) {
        if (values.size < 2) return@Canvas
        val maxVal = max(1.0, values.maxOrNull() ?: 1.0)
        val pad = 4f
        val w = (size.width - pad * 2f).coerceAtLeast(1f)
        val h = (size.height - pad * 2f).coerceAtLeast(1f)

        val points = values.mapIndexed { idx, v ->
            val x = pad + (idx.toFloat() / (values.size - 1).toFloat()) * w
            val y = pad + h * (1f - (v / maxVal).toFloat().coerceIn(0f, 1f))
            Offset(x, y)
        }

        val linePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
                lineTo(points[i].x, points[i].y)
            }
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(points.last().x, size.height)
            lineTo(points.first().x, size.height)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(accentColor.copy(alpha = 0.28f), Color.Transparent)
            )
        )
        drawPath(
            path = linePath,
            color = accentColor,
            style = Stroke(width = 3.5f, cap = StrokeCap.Round)
        )
        drawCircle(
            color = accentColor,
            radius = 5f,
            center = points.last()
        )
    }
}

@Composable
fun InteractiveOathCheckbox(
    checked: Boolean,
    label: String,
    accentColor: Color = FutureMeColors.Signal,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val boxFill by animateColorAsState(
        targetValue = if (checked) accentColor else FutureMeColors.Paper.copy(alpha = 0.06f),
        animationSpec = tween(220),
        label = "oathCheckFill"
    )
    val borderCol = if (checked) accentColor else FutureMeColors.Paper.copy(alpha = 0.28f)

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                role = Role.Checkbox,
                onClickLabel = label
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggle()
            }
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(boxFill)
                .border(1.5.dp, borderCol, RoundedCornerShape(5.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = FutureMeColors.VoidObsidian,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (checked) accentColor else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun ObsidianGlassPanel(
    modifier: Modifier = Modifier,
    glowAccent: Color = FutureMeColors.Paper.copy(alpha = 0.14f),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(0.75.dp, FutureMeColors.Paper.copy(alpha = 0.08f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}
