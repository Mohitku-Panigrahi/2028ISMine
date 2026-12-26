package com.futureme.core.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.futureme.core.model.CharacterEvolutionStage
import com.futureme.core.model.CharacterProfileState
import com.futureme.core.model.CharacterSceneContext
import com.futureme.core.model.PersonaMode
import com.futureme.core.ui.theme.FutureMeColors
import com.futureme.core.ui.theme.LocalReducedMotion

/**
 * Displays the active persona representation (Ideal Future Self vs. Dark Alter Ego)
 * with bundled scene artwork on the right and crisp text scrim on the left,
 * subtle battery-conscious rim lighting respecting Reduced Motion,
 * and stage evolution driven strictly by real user milestones.
 */
@Composable
fun PersonaContextBanner(
    personaMode: PersonaMode,
    subtitle: String,
    modifier: Modifier = Modifier,
    characterProfile: CharacterProfileState? = null,
    @DrawableRes artworkResId: Int? = null
) {
    val reducedMotion = LocalReducedMotion.current
    val resolvedPersona = characterProfile?.activePersona ?: personaMode
    val isDarkPersona = resolvedPersona == PersonaMode.DARK_ALTER_EGO
    val containerColor = if (isDarkPersona) FutureMeColors.Obsidian else MaterialTheme.colorScheme.surface
    val accentColor = if (isDarkPersona) FutureMeColors.DarkCrimson else FutureMeColors.Promise
    val secondaryGlow = when (characterProfile?.sceneContext) {
        CharacterSceneContext.COMEBACK_SUNRISE -> FutureMeColors.Signal
        CharacterSceneContext.RECOVERY_REST -> FutureMeColors.Rest
        else -> if (isDarkPersona) FutureMeColors.Night else FutureMeColors.Signal
    }
    val title = if (isDarkPersona) "Dark Alter Ego" else "Ideal Future Self"
    val stage = characterProfile?.activeStage ?: CharacterEvolutionStage.STAGE_1_INITIATE
    val contextLabel = when (characterProfile?.sceneContext) {
        CharacterSceneContext.STUDY_DEEP_WORK -> "Deep Work"
        CharacterSceneContext.WORKOUT_TRAINING -> "Training"
        CharacterSceneContext.COMEBACK_SUNRISE -> "Comeback"
        CharacterSceneContext.RECOVERY_REST -> "Recovery"
        else -> "Daily Plan"
    }

    val breatheScale = if (reducedMotion) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "personaAuraBreathe")
        val anim by transition.animateFloat(
            initialValue = 0.2f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600),
                repeatMode = RepeatMode.Reverse
            ),
            label = "auraAlpha"
        )
        anim
    }

    val semanticText = "$title. Stage ${stage.levelNumber}: ${stage.label}. $contextLabel context. $subtitle"

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = semanticText
            },
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .heightIn(min = if (artworkResId != null) 176.dp else 104.dp)
        ) {
            if (artworkResId != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(210.dp)
                        .fillMaxHeight()
                ) {
                    Image(
                        painter = painterResource(id = artworkResId),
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
                                    0.0f to containerColor,
                                    0.42f to containerColor.copy(alpha = 0.25f),
                                    1.0f to Color.Transparent
                                )
                            )
                    )
                }
            }

            // Battery-conscious vector ambient aura (stops immediately under Reduced Motion)
            Canvas(modifier = Modifier.matchParentSize()) {
                val center = Offset(size.width * 0.86f, size.height * 0.35f)
                val radius = (size.maxDimension * 0.52f).coerceAtLeast(1f)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.10f + 0.08f * breatheScale),
                            secondaryGlow.copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius
                    )
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth(if (artworkResId != null) 0.58f else 1f)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = accentColor
                )
                Text(
                    text = "Lv ${stage.levelNumber} · ${stage.label} · $contextLabel",
                    style = MaterialTheme.typography.labelLarge,
                    color = FutureMeColors.Signal
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isDarkPersona || artworkResId != null) {
                        FutureMeColors.Paper
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                if (characterProfile != null) {
                    Text(
                        text = "Path to 2028",
                        style = MaterialTheme.typography.labelLarge,
                        color = accentColor.copy(alpha = 0.9f)
                    )
                }
            }
        }
    }
}
