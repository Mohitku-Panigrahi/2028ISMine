package com.futureme.core.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.futureme.core.ui.theme.AotColors
import com.futureme.core.ui.theme.LocalReducedMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class AotWorldState {
    COMMAND,
    SORTIE,
    WALL_BREACH,
    VICTORY,
    BARRACKS
}

/**
 * Crisp tactical bevel shape for buttons & interactive controls.
 */
@Composable
fun rememberChamferedShape(cutSize: Dp = 4.dp): RoundedCornerShape =
    remember(cutSize) { RoundedCornerShape(cutSize.coerceAtMost(6.dp)) }

@Composable
fun AotChamferedPanel(
    modifier: Modifier = Modifier,
    borderColor: Color = AotColors.SteelHairline,
    backgroundColor: Color = AotColors.GunmetalPanel,
    accentTopColor: Color = AotColors.GreenFlare,
    cutSize: Dp = 10.dp,
    contentPadding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val cutDp = cutSize
    Box(
        modifier = modifier.fillMaxWidth()
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val c = cutDp.toPx().coerceAtMost(minOf(size.width, size.height) * 0.35f)
            val chamferPath = Path().apply {
                moveTo(c, 0f)
                lineTo(size.width - c, 0f)
                lineTo(size.width, c)
                lineTo(size.width, size.height - c)
                lineTo(size.width - c, size.height)
                lineTo(c, size.height)
                lineTo(0f, size.height - c)
                lineTo(0f, c)
                close()
            }
            drawPath(path = chamferPath, color = backgroundColor)
            drawPath(path = chamferPath, color = borderColor, style = Stroke(width = 1.dp.toPx()))
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        accentTopColor.copy(alpha = 0.90f),
                        accentTopColor.copy(alpha = 0.25f),
                        Color.Transparent
                    )
                ),
                start = Offset(c, 1.dp.toPx()),
                end = Offset(size.width - c, 1.dp.toPx()),
                strokeWidth = 2.dp.toPx()
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

/**
 * Slanted 6-segment ODM replaceable steel blade gauge.
 */
@Composable
fun OdmBladeProgressBar(
    progressFraction: Float,
    accentColor: Color = AotColors.GreenFlare,
    segments: Int = 6,
    height: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    val clamped = progressFraction.coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = clamped,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "odm_blade_fill"
    )
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val gap = 4.dp.toPx()
        val skew = 6.dp.toPx()
        val segWidth = ((size.width - gap * (segments - 1) - skew) / segments).coerceAtLeast(4f)
        val exactFill = animatedFraction * segments

        for (i in 0 until segments) {
            val left = i * (segWidth + gap)
            val path = Path().apply {
                moveTo(left + skew, 0f)
                lineTo(left + skew + segWidth, 0f)
                lineTo(left + segWidth, size.height)
                lineTo(left, size.height)
                close()
            }
            val segProgress = (exactFill - i).coerceIn(0f, 1f)
            drawPath(
                path = path,
                color = AotColors.SteelSurface.copy(alpha = 0.9f)
            )
            if (segProgress > 0f) {
                drawPath(
                    path = path,
                    color = accentColor.copy(alpha = 0.35f + 0.65f * segProgress)
                )
            }
            drawPath(
                path = path,
                color = if (segProgress >= 1f) accentColor else AotColors.SteelHairline,
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

/**
 * Diagonal blade-slash glint that sweeps across a row when a user logs reps or DSA problems.
 */
@Composable
fun BladeSlashWipeOverlay(
    triggerKey: Int,
    color: Color = AotColors.GreenFlare,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val progress = remember { Animatable(1.5f) }

    LaunchedEffect(triggerKey) {
        if (triggerKey > 0 && !reducedMotion) {
            progress.snapTo(-0.4f)
            progress.animateTo(
                targetValue = 1.4f,
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
            )
        }
    }

    if (progress.value in -0.35f..1.35f && !reducedMotion) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val cx = size.width * progress.value
            val halfSpan = size.width * 0.16f
            val brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, color.copy(alpha = 0.45f), Color.White.copy(alpha = 0.7f), Color.Transparent),
                start = Offset(cx - halfSpan, 0f),
                end = Offset(cx + halfSpan, size.height)
            )
            drawRect(brush = brush)
        }
    }
}

/**
 * Minimalist Wall-to-Wall Survey Corps Expedition strip (Trost -> Wall Rose -> Wall Maria -> Shiganshina -> Ocean).
 */
@Composable
fun ExpeditionHorizonStrip(
    totalKm: Double,
    modifier: Modifier = Modifier
) {
    val milestones = listOf(
        0.0 to "Trost",
        25.0 to "Wall Rose",
        75.0 to "Wall Maria",
        150.0 to "Shiganshina",
        250.0 to "The Ocean"
    )
    val nextIdx = milestones.indexOfFirst { it.first > totalKm }.let { if (it == -1) milestones.lastIndex else it }
    val prevMilestone = milestones[(nextIdx - 1).coerceAtLeast(0)]
    val nextMilestone = milestones[nextIdx]
    val span = (nextMilestone.first - prevMilestone.first).coerceAtLeast(1.0)
    val localFraction = if (totalKm >= milestones.last().first) {
        1f
    } else {
        ((totalKm - prevMilestone.first) / span).toFloat().coerceIn(0f, 1f)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "EXPEDITION · ${String.format("%.1f", totalKm)} KM",
                style = MaterialTheme.typography.labelMedium,
                color = AotColors.GoldFlare
            )
            Text(
                text = if (totalKm >= milestones.last().first) {
                    "Ocean Reached"
                } else {
                    "${String.format("%.1f", (nextMilestone.first - totalKm).coerceAtLeast(0.0))} km to ${nextMilestone.second}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = AotColors.MutedSage
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
        ) {
            val y = size.height / 2f
            drawLine(
                color = AotColors.SteelHairline,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            val fillX = size.width * localFraction
            drawLine(
                color = AotColors.GoldFlare,
                start = Offset(0f, y),
                end = Offset(fillX, y),
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = AotColors.Parchment,
                radius = 4.dp.toPx(),
                center = Offset(fillX, y)
            )
        }
    }
}

private const val AOT_PARTICLE_AGSL = """
uniform float2 iResolution;
uniform float iTime;
uniform float iMode; // 0=ash, 1=mist, 2=embers, 3=dawn
uniform float4 iTint;

float hash21(float2 p) {
    p = fract(p * float2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(iResolution, float2(1.0, 1.0));
    float accum = 0.0;

    // Layer 1: subtle ambient particles (ash/embers/motes)
    for (int i = 0; i < 14; i++) {
        float fi = float(i);
        float seed = hash21(float2(fi * 1.37, iMode * 3.1 + 1.0));
        float speed = (iMode > 1.5 && iMode < 2.5) ? -(0.06 + seed * 0.08) : (0.02 + seed * 0.04);
        float px = fract(seed + sin(iTime * 0.4 + fi) * 0.04 + (iMode > 0.5 && iMode < 1.5 ? iTime * 0.018 : 0.0));
        float py = fract(hash21(float2(fi, 9.2)) + iTime * speed);
        float2 d = (uv - float2(px, py)) * float2(1.0, iResolution.y / max(iResolution.x, 1.0));
        float r = (iMode > 0.5 && iMode < 1.5) ? 0.09 : (0.004 + seed * 0.005);
        float glow = smoothstep(r, 0.0, length(d));
        accum += glow * ((iMode > 0.5 && iMode < 1.5) ? 0.07 : 0.42);
    }

    float edgeVignette = smoothstep(0.15, 0.95, length(uv - float2(0.5, 0.48)));
    float modeBoost = (iMode > 1.5 && iMode < 2.5) ? 0.16 * edgeVignette : 0.05 * edgeVignette;
    return half4(iTint.rgb * half(accum + modeBoost), half(clamp(accum + modeBoost, 0.0, 0.55)));
}
"""

/**
 * Lightweight atmospheric particle + signal-flare shockwave overlay.
 * Uses Android 13+ AGSL RuntimeShader when available, with an automatic Canvas fallback.
 */
@Composable
fun AotAtmosphereEffectLayer(
    worldState: AotWorldState,
    flareTriggerKey: Int,
    flareColor: Color,
    modifier: Modifier = Modifier,
    surgeKey: Int = 0
) {
    val reducedMotion = LocalReducedMotion.current
    val infiniteTransition = rememberInfiniteTransition(label = "aot_atmosphere")
    val timeSec by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 60f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 60_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aot_time"
    )

    val shockwaveRadius = remember { Animatable(0f) }
    val shockwaveAlpha = remember { Animatable(0f) }
    val surgeMultiplier = remember { Animatable(1f) }

    LaunchedEffect(flareTriggerKey) {
        if (flareTriggerKey > 0 && !reducedMotion) {
            shockwaveRadius.snapTo(0.05f)
            shockwaveAlpha.snapTo(0.75f)
            shockwaveRadius.animateTo(
                targetValue = 1.25f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
            shockwaveAlpha.snapTo(0f)
        }
    }

    LaunchedEffect(surgeKey, flareTriggerKey) {
        if ((surgeKey > 0 || flareTriggerKey > 0) && !reducedMotion) {
            surgeMultiplier.snapTo(2.5f)
            surgeMultiplier.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing)
            )
        }
    }

    val (modeFloat, tintColor) = when (worldState) {
        AotWorldState.COMMAND -> 0f to AotColors.Parchment
        AotWorldState.SORTIE -> 1f to AotColors.TitanEyeCyan
        AotWorldState.WALL_BREACH -> 2f to AotColors.CrimsonFlare
        AotWorldState.VICTORY -> 3f to AotColors.GoldFlare
        AotWorldState.BARRACKS -> 0f to AotColors.MutedSage
    }

    val runtimeShader = remember(Build.VERSION.SDK_INT) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(AOT_PARTICLE_AGSL) }.getOrNull()
        } else {
            null
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val activeTime = if (reducedMotion) 4f else timeSec * surgeMultiplier.value

        val drawnByShader = if (runtimeShader != null && size.width > 0f && size.height > 0f) {
            runCatching {
                runtimeShader.setFloatUniform("iResolution", size.width, size.height)
                runtimeShader.setFloatUniform("iTime", activeTime)
                runtimeShader.setFloatUniform("iMode", modeFloat)
                runtimeShader.setFloatUniform("iTint", tintColor.red, tintColor.green, tintColor.blue, 1f)
                drawRect(brush = ShaderBrush(runtimeShader))
                true
            }.getOrDefault(false)
        } else {
            false
        }

        if (!drawnByShader) {
            // Deterministic lightweight Canvas fallback for API 26-32 / Robolectric
            val count = 16
            val upward = worldState == AotWorldState.WALL_BREACH
            for (i in 0 until count) {
                val seedX = ((i * 73 + 19) % 100) / 100f
                val seedY = ((i * 41 + 7) % 100) / 100f
                val drift = activeTime * (if (upward) -0.045f else 0.018f) * (0.7f + (i % 3) * 0.25f)
                val x = (seedX + sin((activeTime * 0.5f + i).toDouble()).toFloat() * 0.025f) * size.width
                val y = (((seedY + drift) % 1f + 1f) % 1f) * size.height
                drawCircle(
                    color = tintColor.copy(alpha = 0.28f),
                    radius = (1.8f + (i % 3) * 1.1f).dp.toPx(),
                    center = Offset(x, y)
                )
            }
        }

        // Expanding Signal Flare Shockwave ring on log
        if (shockwaveAlpha.value > 0.01f && !reducedMotion) {
            val maxR = maxOf(size.width, size.height) * 0.65f
            val r = maxR * shockwaveRadius.value
            val alpha = (1f - shockwaveRadius.value.coerceIn(0f, 1f)) * shockwaveAlpha.value
            val origin = Offset(size.width * 0.5f, size.height * 0.68f)
            drawCircle(
                color = flareColor.copy(alpha = alpha * 0.18f),
                radius = r,
                center = origin
            )
            drawCircle(
                color = flareColor.copy(alpha = alpha),
                radius = r,
                center = origin,
                style = Stroke(width = 3.dp.toPx())
            )
        }
    }
}
