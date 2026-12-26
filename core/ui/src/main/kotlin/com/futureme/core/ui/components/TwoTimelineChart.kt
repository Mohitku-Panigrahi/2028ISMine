package com.futureme.core.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeForecastBand
import com.futureme.core.model.ReverseTargetAnalysis
import com.futureme.core.model.TrendDirection
import com.futureme.core.ui.theme.FutureMeColors
import com.futureme.core.ui.theme.LocalReducedMotion

/**
 * Core visual identity of Future Me:
 * - Solid Signal (#FFC857) line: actual accumulated progress to date.
 * - Dashed Promise (#8EC5FF) line: intended pace from start to deadline.
 * - Honest gap + baseline sufficiency label (never promises certainty).
 */
@Composable
fun TwoTimelineChart(
    challenge: Challenge,
    analysis: ReverseTargetAnalysis,
    usableHistoryDays: Int,
    modifier: Modifier = Modifier,
    forecastBand: ChallengeForecastBand? = null,
    minForecastDays: Int = 14
) {
    val thresholdDays = minForecastDays.coerceIn(7, 60)
    val reducedMotion = LocalReducedMotion.current
    val targetFraction = (analysis.completedQuantity / analysis.targetQuantity.coerceAtLeast(1.0))
        .toFloat()
        .coerceIn(0f, 1f)
    val timeFraction = (analysis.elapsedDays.toFloat() / analysis.totalDays.coerceAtLeast(1L).toFloat())
        .coerceIn(0f, 1f)

    val animatedProgress by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = if (reducedMotion) tween(durationMillis = 0) else tween(durationMillis = 450),
        label = "solidTimelineProgress"
    )

    val summaryDesc = buildString {
        append("Two-timeline trajectory for ${challenge.title}. ")
        append("Completed ${challenge.completedQuantity.toInt()} of ${challenge.targetQuantity.toInt()} ${challenge.unitLabel}. ")
        append("Expected by now: ${analysis.expectedCompletedByNow.toInt()}. ")
        append("Required pace: ${String.format("%.1f", analysis.requiredDailyAverage)} ${challenge.unitLabel} per day.")
    }

    FutureMeCard(modifier = modifier) {
        Text(
            text = "${challenge.title} · Trajectory",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .semantics { contentDescription = summaryDesc }
        ) {
            val padX = 12f
            val padY = 16f
            val w = (size.width - padX * 2f).coerceAtLeast(1f)
            val h = (size.height - padY * 2f).coerceAtLeast(1f)

            val startPt = Offset(padX, padY + h)
            val endTargetPt = Offset(padX + w, padY)

            // Subtle square-dot reference grid along baseline & target
            val dotCount = 12
            for (i in 0..dotCount) {
                val gx = padX + (w * i / dotCount.toFloat())
                drawRect(
                    color = FutureMeColors.Paper.copy(alpha = 0.11f),
                    topLeft = Offset(gx - 2f, padY + h - 2f),
                    size = androidx.compose.ui.geometry.Size(4f, 4f)
                )
                drawRect(
                    color = FutureMeColors.Paper.copy(alpha = 0.11f),
                    topLeft = Offset(gx - 2f, padY - 2f),
                    size = androidx.compose.ui.geometry.Size(4f, 4f)
                )
            }

            // Dashed Promise line (intended trajectory from start to deadline)
            drawLine(
                color = FutureMeColors.Promise,
                start = startPt,
                end = endTargetPt,
                strokeWidth = 4f,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
            )

            // Current position on time axis vs. actual completion
            val currentX = padX + w * timeFraction.coerceAtLeast(0.06f)
            val currentY = padY + h * (1f - animatedProgress)
            val actualPt = Offset(currentX, currentY)

            val solidPath = Path().apply {
                moveTo(startPt.x, startPt.y)
                lineTo(actualPt.x, actualPt.y)
            }
            drawPath(
                path = solidPath,
                color = FutureMeColors.Signal,
                style = Stroke(width = 6f, cap = StrokeCap.Round)
            )

            // Honest uncertainty band when >= configured baseline days exist
            val showUnlockedBand = (forecastBand?.isSufficient == true || usableHistoryDays >= thresholdDays) &&
                animatedProgress > 0f && timeFraction < 1f
            if (showUnlockedBand) {
                val slope = animatedProgress / timeFraction.coerceAtLeast(0.05f)
                val centerY = (padY + h * (1f - slope.coerceIn(0f, 1.15f))).coerceIn(padY, padY + h)
                val spreadPx = (h * 0.14f)
                val optY = (centerY - spreadPx).coerceIn(padY, padY + h)
                val consY = (centerY + spreadPx).coerceIn(padY, padY + h)

                val conePath = Path().apply {
                    moveTo(actualPt.x, actualPt.y)
                    lineTo(padX + w, optY)
                    lineTo(padX + w, consY)
                    close()
                }
                drawPath(
                    path = conePath,
                    color = FutureMeColors.Signal.copy(alpha = 0.14f)
                )
                drawLine(
                    color = FutureMeColors.Signal.copy(alpha = 0.55f),
                    start = actualPt,
                    end = Offset(padX + w, centerY),
                    strokeWidth = 3f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f), 0f)
                )
            }

            // Current point marker
            drawCircle(
                color = FutureMeColors.Signal,
                radius = 7f,
                center = actualPt
            )
            // Expected point marker on dashed Promise line
            drawCircle(
                color = FutureMeColors.Promise,
                radius = 5f,
                center = Offset(currentX, padY + h * (1f - timeFraction))
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Solid: Current (${challenge.completedQuantity.toInt()})",
                style = MaterialTheme.typography.bodyMedium,
                color = FutureMeColors.Signal
            )
            Text(
                text = "Dashed: Target (${challenge.targetQuantity.toInt()})",
                style = MaterialTheme.typography.bodyMedium,
                color = FutureMeColors.Promise
            )
        }

        val confidenceLabel = when {
            usableHistoryDays < thresholdDays ->
                "Building your baseline ($usableHistoryDays/$thresholdDays active ${if (usableHistoryDays == 1) "day" else "days"}) — forecast range unlocks at $thresholdDays days."
            forecastBand != null && forecastBand.isSufficient -> {
                val trend = when (forecastBand.trendDirection) {
                    TrendDirection.IMPROVING -> "improving"
                    TrendDirection.STEADY -> "steady"
                    TrendDirection.DECLINING -> "slowing"
                    TrendDirection.INSUFFICIENT_DATA -> "building"
                }
                val likely = forecastBand.likelyDateIso ?: "pace too low to project"
                val opt = forecastBand.optimisticDateIso ?: likely
                val cons = forecastBand.conservativeDateIso ?: "beyond horizon"
                "Estimated range ($trend · ${forecastBand.confidence.name.lowercase()}): $opt to $cons (likely $likely). Not a guarantee."
            }
            else -> {
                val projected = analysis.projectedCompletionDateIso ?: "Insufficient pace"
                "Estimated completion at recent pace: $projected (uncertainty range, not a guarantee)."
            }
        }
        Text(
            text = confidenceLabel,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
