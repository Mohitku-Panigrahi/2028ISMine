package com.futureme.core.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.futureme.core.ui.theme.AotColors
import com.futureme.core.ui.theme.LocalReducedMotion

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Empty(val title: String, val message: String) : UiState<Nothing>
    data class Error(val message: String) : UiState<Nothing>
    data class Content<T>(val data: T) : UiState<T>
}

@Composable
fun <T> FutureMeStateScaffold(
    state: UiState<T>,
    onRetry: (() -> Unit)? = null,
    emptyActionLabel: String? = null,
    onEmptyAction: (() -> Unit)? = null,
    content: @Composable (T) -> Unit
) {
    when (state) {
        UiState.Loading -> AotLoadingSkeletonFeed(modifier = Modifier.fillMaxSize())

        is UiState.Empty -> Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = state.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = state.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)
            )
            if (emptyActionLabel != null && onEmptyAction != null) {
                Button(onClick = onEmptyAction) {
                    Text(emptyActionLabel)
                }
            }
        }

        is UiState.Error -> Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = state.message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            if (onRetry != null) {
                Button(onClick = onRetry) {
                    Text("Retry")
                }
            }
        }

        is UiState.Content -> content(state.data)
    }
}

@Composable
fun FutureMeCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
fun AotLoadingSkeletonFeed(
    modifier: Modifier = Modifier,
    cardCount: Int = 3
) {
    Column(
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("aot_loading_skeleton"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AotSkeletonCard(height = 164.dp)
        repeat(cardCount) {
            AotSkeletonCard(height = 112.dp)
        }
    }
}

@Composable
fun AotSkeletonCard(
    modifier: Modifier = Modifier,
    height: Dp = 112.dp
) {
    val reducedMotion = LocalReducedMotion.current
    val shift by if (reducedMotion) {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0.5f) }
    } else {
        val transition = rememberInfiniteTransition(label = "aot_scanline")
        transition.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "aot_scanline_shift"
        )
    }

    val shimmerBrush = Brush.linearGradient(
        colors = listOf(
            AotColors.GunmetalPanel,
            AotColors.SteelSurface.copy(alpha = 0.92f),
            AotColors.GoldFlare.copy(alpha = 0.16f),
            AotColors.GunmetalPanel
        ),
        start = Offset(shift * 600f - 220f, 0f),
        end = Offset(shift * 600f + 220f, 180f)
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        shape = RoundedCornerShape(8.dp),
        color = AotColors.GunmetalPanel,
        border = BorderStroke(1.dp, AotColors.SteelHairline.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(shimmerBrush)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(128.dp)
                    .height(12.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(AotColors.SteelHairline.copy(alpha = 0.45f))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.74f)
                    .height(18.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(AotColors.SteelHairline.copy(alpha = 0.35f))
            )
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .width(64.dp)
                        .height(24.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(AotColors.SteelHairline.copy(alpha = 0.32f))
                )
                Box(
                    modifier = Modifier
                        .width(64.dp)
                        .height(24.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(AotColors.SteelHairline.copy(alpha = 0.28f))
                )
            }
        }
    }
}
