package com.mathpulse.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mathpulse.app.ui.theme.MathPulseTheme

private const val URGENT_THRESHOLD_MS = 3_000L

/**
 * High-FPS Canvas-rendered timer bar that avoids layout recomposition churn.
 * Transitions smoothly from teal/green (>50%) -> amber (25..50%) -> coral red (<25%)
 * with a subtle urgent pulse during the final 3 seconds and fixed-width tabular readout.
 */
@Composable
fun TimerBar(
    remainingTimeMs: Long,
    totalTimeMs: Long,
    isUntimed: Boolean,
    modifier: Modifier = Modifier
) {
    val fraction = if (isUntimed || totalTimeMs <= 0L) {
        1f
    } else {
        (remainingTimeMs.toFloat() / totalTimeMs.toFloat()).coerceIn(0f, 1f)
    }

    val isUrgent = !isUntimed && remainingTimeMs in 1L..URGENT_THRESHOLD_MS

    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val extendedColors = MathPulseTheme.colors

    val activeColor = if (isUntimed) {
        primaryColor
    } else {
        resolveTimerColor(
            fraction = fraction,
            primary = primaryColor,
            success = extendedColors.success,
            warning = extendedColors.warning,
            danger = extendedColors.danger
        )
    }

    val urgentPulseState = if (isUrgent) {
        val transition = rememberInfiniteTransition(label = "timerUrgentPulse")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "urgentPulseValue"
        )
    } else {
        null
    }

    val countdownText = if (isUntimed) "∞" else formatRemainingSeconds(remainingTimeMs)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(10.dp)
        ) {
            val barHeight = size.height
            val cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)

            drawRoundRect(
                color = trackColor,
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = cornerRadius
            )

            if (isUntimed) {
                drawRoundRect(
                    color = primaryColor.copy(alpha = 0.35f),
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = cornerRadius
                )
            } else if (fraction > 0f) {
                val pulse = urgentPulseState?.value ?: 0f
                val fillWidth = (size.width * fraction).coerceAtLeast(barHeight.coerceAtMost(size.width))
                val barAlpha = if (isUrgent) 0.78f + (0.22f * pulse) else 1f

                if (isUrgent) {
                    val glowPadding = 2.dp.toPx()
                    val glowHeight = barHeight + (glowPadding * 2f)
                    drawRoundRect(
                        color = activeColor.copy(alpha = 0.14f + (0.22f * pulse)),
                        topLeft = Offset(0f, -glowPadding),
                        size = Size(fillWidth, glowHeight),
                        cornerRadius = CornerRadius(glowHeight / 2f, glowHeight / 2f)
                    )
                }

                drawRoundRect(
                    color = activeColor.copy(alpha = barAlpha),
                    topLeft = Offset.Zero,
                    size = Size(fillWidth, barHeight),
                    cornerRadius = cornerRadius
                )

                val highlightHeight = barHeight * 0.32f
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.18f * barAlpha),
                    topLeft = Offset(barHeight * 0.2f, barHeight * 0.14f),
                    size = Size((fillWidth - barHeight * 0.4f).coerceAtLeast(0f), highlightHeight),
                    cornerRadius = CornerRadius(highlightHeight / 2f, highlightHeight / 2f)
                )
            }
        }

        Text(
            text = countdownText,
            modifier = Modifier.widthIn(min = 56.dp),
            textAlign = TextAlign.End,
            maxLines = 1,
            softWrap = false,
            color = if (isUntimed) primaryColor else activeColor,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            )
        )
    }
}

private fun resolveTimerColor(
    fraction: Float,
    primary: Color,
    success: Color,
    warning: Color,
    danger: Color
): Color = when {
    fraction > 0.50f -> {
        val t = ((fraction - 0.50f) / 0.50f).coerceIn(0f, 1f)
        lerp(success, primary, t)
    }

    fraction >= 0.25f -> {
        val t = ((fraction - 0.25f) / 0.25f).coerceIn(0f, 1f)
        lerp(warning, success, t)
    }

    else -> {
        val t = (fraction / 0.25f).coerceIn(0f, 1f)
        lerp(danger, warning, t)
    }
}

private fun formatRemainingSeconds(remainingTimeMs: Long): String {
    val clampedMs = remainingTimeMs.coerceAtLeast(0L)
    val tenths = (clampedMs + 99L) / 100L
    val seconds = tenths / 10L
    val decimal = tenths % 10L
    return "$seconds.${decimal}s"
}
