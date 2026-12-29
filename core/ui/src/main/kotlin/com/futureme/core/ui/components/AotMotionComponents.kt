package com.futureme.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.futureme.core.ui.theme.AotColors
import com.futureme.core.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class SurveyRankTier(
    val title: String,
    val accent: Color
) {
    CADET("CADET", Color(0xFF9BA69B)),
    SCOUT("SCOUT", Color(0xFF34D399)),
    VETERAN("VETERAN", Color(0xFF5EEAD4)),
    SQUAD_LEADER("SQUAD LEADER", Color(0xFFD4A359)),
    CAPTAIN("CAPTAIN", Color(0xFFEF4444));

    companion object {
        fun fromProgress(activeDays: Int, completionFraction: Float): SurveyRankTier = when {
            activeDays >= 60 || completionFraction >= 0.90f -> CAPTAIN
            activeDays >= 30 || completionFraction >= 0.65f -> SQUAD_LEADER
            activeDays >= 14 || completionFraction >= 0.35f -> VETERAN
            activeDays >= 3 || completionFraction >= 0.10f -> SCOUT
            else -> CADET
        }
    }
}

data class RitualBannerEvent(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val subtitle: String,
    val tier: SurveyRankTier? = null,
    val accent: Color = AotColors.GreenFlare
)

/**
 * Staggered spring entrance animation for cards & hero blocks (40ms cascade).
 */
fun Modifier.aotStaggeredEntrance(index: Int): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    if (reducedMotion) return@composed this

    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay((index.coerceIn(0, 6) * 40L))
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    val p = progress.value
    this.graphicsLayer {
        alpha = p.coerceIn(0f, 1f)
        translationY = (1f - p) * 24.dp.toPx()
        val s = 0.96f + 0.04f * p
        scaleX = s
        scaleY = s
    }
}

/**
 * Gentle breathing ambient pulse for the primary active target only.
 */
@Composable
fun rememberBreathingPulseAlpha(enabled: Boolean = true): Float {
    val reducedMotion = LocalReducedMotion.current
    if (!enabled || reducedMotion) return 0.36f
    val transition = rememberInfiniteTransition(label = "breathing_aura")
    val alpha by transition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.62f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_alpha"
    )
    return alpha
}

/**
 * Progressive Survey Corps Rank Crest inspired by MySkills' WarriorBadge.
 */
@Composable
fun SurveyRankBadge(
    tier: SurveyRankTier,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val accent = tier.accent
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Rank ${tier.title}" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val shield = Path().apply {
            moveTo(w * 0.50f, h * 0.04f)
            lineTo(w * 0.92f, h * 0.22f)
            lineTo(w * 0.86f, h * 0.72f)
            lineTo(w * 0.50f, h * 0.96f)
            lineTo(w * 0.14f, h * 0.72f)
            lineTo(w * 0.08f, h * 0.22f)
            close()
        }
        drawPath(path = shield, color = Color(0xFF101513))
        drawPath(path = shield, color = accent, style = Stroke(width = 1.6.dp.toPx()))

        // Crest insignia scales with rank tier
        val cx = w * 0.5f
        val cy = h * 0.48f
        when (tier) {
            SurveyRankTier.CADET -> {
                drawCircle(color = accent, radius = w * 0.18f, center = Offset(cx, cy), style = Stroke(1.6.dp.toPx()))
            }
            SurveyRankTier.SCOUT -> {
                drawLine(accent, Offset(w * 0.30f, h * 0.68f), Offset(w * 0.70f, h * 0.26f), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
                drawLine(accent, Offset(w * 0.70f, h * 0.68f), Offset(w * 0.30f, h * 0.26f), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
            }
            SurveyRankTier.VETERAN, SurveyRankTier.SQUAD_LEADER, SurveyRankTier.CAPTAIN -> {
                // Dual wings + center diamond
                val leftWing = Path().apply {
                    moveTo(cx - w * 0.03f, h * 0.66f)
                    lineTo(w * 0.24f, h * 0.40f)
                    lineTo(w * 0.34f, h * 0.26f)
                    lineTo(cx - w * 0.03f, h * 0.44f)
                    close()
                }
                val rightWing = Path().apply {
                    moveTo(cx + w * 0.03f, h * 0.66f)
                    lineTo(w * 0.76f, h * 0.40f)
                    lineTo(w * 0.66f, h * 0.26f)
                    lineTo(cx + w * 0.03f, h * 0.44f)
                    close()
                }
                drawPath(leftWing, color = AotColors.Parchment)
                drawPath(rightWing, color = accent)
                if (tier == SurveyRankTier.SQUAD_LEADER || tier == SurveyRankTier.CAPTAIN) {
                    val diamond = Path().apply {
                        moveTo(cx, cy - h * 0.12f)
                        lineTo(cx + w * 0.10f, cy)
                        lineTo(cx, cy + h * 0.12f)
                        lineTo(cx - w * 0.10f, cy)
                        close()
                    }
                    drawPath(diamond, color = AotColors.GoldFlare)
                }
            }
        }
    }
}

/**
 * Tactile spring-loaded action button with 3D bottom lip and starburst particle payoff.
 */
@Composable
fun TactileFlareActionButton(
    label: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongPress: (() -> Unit)? = null
) {
    val reducedMotion = LocalReducedMotion.current
    val haptics = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }
    var burstKey by remember { mutableIntStateOf(0) }
    val burstProgress = remember { Animatable(1.5f) }

    LaunchedEffect(burstKey) {
        if (burstKey > 0 && !reducedMotion) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing)
            )
        }
    }

    val pressScale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tactile_scale"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .semantics {
                role = Role.Button
                contentDescription = label
            }
            .pointerInput(onClick, onLongPress) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    },
                    onLongPress = if (onLongPress != null) {
                        {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongPress()
                        }
                    } else {
                        null
                    },
                    onTap = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        burstKey += 1
                        onClick()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = AotColors.SteelSurface,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.72f)),
            shadowElevation = if (pressed) 0.dp else 4.dp
        ) {
            Column {
                Box(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = AotColors.Parchment
                    )
                }
                // Tactile Duolingo/Not-Boring 3D bottom lip
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (pressed) 1.dp else 3.dp)
                        .background(accentColor.copy(alpha = 0.85f))
                )
            }
        }

        // Particle starburst on tap
        val bp = burstProgress.value
        if (bp in 0f..0.99f && !reducedMotion) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val maxDist = maxOf(size.width, size.height) * 0.85f
                val particleCount = 12
                for (i in 0 until particleCount) {
                    val angle = (i.toDouble() / particleCount) * 2.0 * PI
                    val dist = maxDist * bp
                    val px = cx + (cos(angle) * dist).toFloat()
                    val py = cy + (sin(angle) * dist).toFloat()
                    drawCircle(
                        color = accentColor.copy(alpha = (1f - bp) * 0.9f),
                        radius = (3.dp.toPx() * (1f - bp * 0.5f)),
                        center = Offset(px, py)
                    )
                }
            }
        }
    }
}

/**
 * Compact HabitKit-inspired 10-day consistency tile row (Today on the far right).
 */
@Composable
fun MiniConsistencyTiles(
    activeLast10Days: List<Boolean>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val normalized = remember(activeLast10Days) {
        if (activeLast10Days.size >= 10) {
            activeLast10Days.takeLast(10)
        } else {
            List(10 - activeLast10Days.size) { false } + activeLast10Days
        }
    }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
    ) {
        val count = normalized.size
        val gap = 4.dp.toPx()
        val tileW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(4f)
        val tileH = size.height
        val radius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        for (i in 0 until count) {
            val active = normalized[i]
            val x = i * (tileW + gap)
            drawRoundRect(
                color = if (active) accentColor else AotColors.Parchment.copy(alpha = 0.10f),
                topLeft = Offset(x, 0f),
                size = Size(tileW, tileH),
                cornerRadius = radius
            )
            if (i == count - 1) {
                drawRoundRect(
                    color = if (active) Color.White.copy(alpha = 0.65f) else accentColor.copy(alpha = 0.55f),
                    topLeft = Offset(x, 0f),
                    size = Size(tileW, tileH),
                    cornerRadius = radius,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }
    }
}

/**
 * MySkills-inspired bottom Ritual Celebration Banner sliding in on milestone / clear / rank-up.
 */
@Composable
fun RitualCelebrationBanner(
    event: RitualBannerEvent?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = event != null,
        enter = slideInVertically(
            initialOffsetY = { it / 2 },
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy)
        ) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
        modifier = modifier
    ) {
        event?.let { ev ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable(onClick = onDismiss),
                shape = RoundedCornerShape(8.dp),
                color = Color(0xF5121815),
                border = BorderStroke(1.dp, ev.accent),
                shadowElevation = 10.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(ev.accent.copy(alpha = 0.18f), Color.Transparent)
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SurveyRankBadge(
                        tier = ev.tier ?: SurveyRankTier.SCOUT,
                        size = 38.dp
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = ev.title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = AotColors.Parchment
                        )
                        Text(
                            text = ev.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = ev.accent
                        )
                    }
                    Text(
                        text = "DISMISS",
                        style = MaterialTheme.typography.labelSmall,
                        color = AotColors.MutedSage
                    )
                }
            }
        }
    }
}

fun Modifier.tactileRecoil(triggerKey: Int): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    val recoil = remember { Animatable(1f) }
    LaunchedEffect(triggerKey) {
        if (triggerKey > 0 && !reducedMotion) {
            recoil.snapTo(0.975f)
            recoil.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }
    this.graphicsLayer {
        scaleX = recoil.value
        scaleY = recoil.value
    }
}

@Composable
fun MomentumShieldPill(
    momentumDays: Int,
    shieldsAvailable: Int,
    maxShields: Int = 2,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = AotColors.SteelSurface.copy(alpha = 0.88f),
        border = BorderStroke(
            1.dp,
            if (momentumDays > 0) AotColors.GoldFlare.copy(alpha = 0.55f) else AotColors.SteelHairline
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.LocalFireDepartment,
                contentDescription = null,
                tint = if (momentumDays > 0) AotColors.GoldFlare else AotColors.MutedSage,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "${momentumDays}d",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = AotColors.Parchment
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(maxShields) { idx ->
                    val active = idx < shieldsAvailable
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = if (active) AotColors.GreenFlare else AotColors.SteelHairline.copy(alpha = 0.6f),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}
