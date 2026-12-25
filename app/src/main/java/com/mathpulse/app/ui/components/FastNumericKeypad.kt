package com.mathpulse.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathpulse.app.ui.theme.MathPulseTheme

private val KeyCornerShape = RoundedCornerShape(16.dp)
private val KeySpacing = 8.dp
private val KeyHeight = 60.dp
private const val BACKSPACE_LONG_PRESS_MS = 420L

/**
 * Zero-latency tactile numeric keypad designed for speed mental-math gameplay.
 *
 * Uses raw [pointerInput] + [awaitFirstDown] so every digit and action registers
 * immediately on finger press-down (<1 frame) without tap-slop or pointer-up delay.
 */
@Composable
fun FastNumericKeypad(
    allowNegative: Boolean,
    showSubmitButton: Boolean,
    onDigit: (Char) -> Unit,
    onToggleSign: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = MathPulseTheme.colors
    val colorScheme = MaterialTheme.colorScheme

    val digitBg = extendedColors.keypadSurface
    val digitPressedBg = extendedColors.keypadPressed
    val digitContent = colorScheme.onSurface
    val digitBorder = BorderStroke(1.dp, extendedColors.cardBorder)

    val actionBg = extendedColors.keypadActionSurface
    val actionPressedBg = extendedColors.keypadPressed
    val actionContent = colorScheme.onSurfaceVariant

    val signBg = if (allowNegative) {
        colorScheme.primary.copy(alpha = 0.16f)
    } else {
        actionBg
    }
    val signContent = if (allowNegative) {
        colorScheme.primary
    } else {
        extendedColors.mutedText
    }
    val signBorder = if (allowNegative) {
        BorderStroke(1.2.dp, colorScheme.primary.copy(alpha = 0.55f))
    } else {
        digitBorder
    }

    val submitBg = if (showSubmitButton) {
        colorScheme.primary
    } else {
        colorScheme.primary.copy(alpha = 0.18f)
    }
    val submitPressedBg = if (showSubmitButton) {
        colorScheme.primary.copy(alpha = 0.80f)
    } else {
        colorScheme.primary.copy(alpha = 0.34f)
    }
    val submitContent = if (showSubmitButton) {
        colorScheme.onPrimary
    } else {
        colorScheme.primary
    }
    val submitBorder = if (showSubmitButton) {
        null
    } else {
        BorderStroke(1.2.dp, colorScheme.primary.copy(alpha = 0.45f))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(KeySpacing)
    ) {
        // Row 1: 7 | 8 | 9 | ⌫ (long-press clears all)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(KeySpacing)
        ) {
            DigitKey('7', digitBg, digitPressedBg, digitContent, digitBorder, onDigit, Modifier.weight(1f))
            DigitKey('8', digitBg, digitPressedBg, digitContent, digitBorder, onDigit, Modifier.weight(1f))
            DigitKey('9', digitBg, digitPressedBg, digitContent, digitBorder, onDigit, Modifier.weight(1f))
            PressDownKey(
                backgroundColor = actionBg,
                pressedBackgroundColor = actionPressedBg,
                border = digitBorder,
                description = "Apagar dígito. Segure para limpar tudo",
                onPress = onBackspace,
                onLongPress = onClear,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                    contentDescription = null,
                    tint = actionContent,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // Row 2: 4 | 5 | 6 | C
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(KeySpacing)
        ) {
            DigitKey('4', digitBg, digitPressedBg, digitContent, digitBorder, onDigit, Modifier.weight(1f))
            DigitKey('5', digitBg, digitPressedBg, digitContent, digitBorder, onDigit, Modifier.weight(1f))
            DigitKey('6', digitBg, digitPressedBg, digitContent, digitBorder, onDigit, Modifier.weight(1f))
            PressDownKey(
                backgroundColor = actionBg,
                pressedBackgroundColor = actionPressedBg,
                border = digitBorder,
                description = "Limpar resposta",
                onPress = onClear,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "C",
                    color = actionContent,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Row 3: 1 | 2 | 3 | ±
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(KeySpacing)
        ) {
            DigitKey('1', digitBg, digitPressedBg, digitContent, digitBorder, onDigit, Modifier.weight(1f))
            DigitKey('2', digitBg, digitPressedBg, digitContent, digitBorder, onDigit, Modifier.weight(1f))
            DigitKey('3', digitBg, digitPressedBg, digitContent, digitBorder, onDigit, Modifier.weight(1f))
            PressDownKey(
                backgroundColor = signBg,
                pressedBackgroundColor = actionPressedBg,
                border = signBorder,
                description = "Alternar sinal positivo ou negativo",
                onPress = onToggleSign,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "±",
                    color = signContent,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Row 4: [ 0 (weight 2f) ] | [ ✓ OK (weight 2f) ]
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(KeySpacing)
        ) {
            DigitKey('0', digitBg, digitPressedBg, digitContent, digitBorder, onDigit, Modifier.weight(2f))
            PressDownKey(
                backgroundColor = submitBg,
                pressedBackgroundColor = submitPressedBg,
                border = submitBorder,
                description = "Confirmar resposta",
                onPress = onSubmit,
                modifier = Modifier.weight(2f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = submitContent,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "OK",
                        color = submitContent,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun DigitKey(
    digit: Char,
    backgroundColor: Color,
    pressedBackgroundColor: Color,
    contentColor: Color,
    border: BorderStroke,
    onDigit: (Char) -> Unit,
    modifier: Modifier = Modifier
) {
    PressDownKey(
        backgroundColor = backgroundColor,
        pressedBackgroundColor = pressedBackgroundColor,
        border = border,
        description = "Dígito $digit",
        onPress = { onDigit(digit) },
        modifier = modifier
    ) {
        Text(
            text = digit.toString(),
            color = contentColor,
            fontSize = 27.sp,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFeatureSettings = "tnum"
            )
        )
    }
}

@Composable
private fun PressDownKey(
    backgroundColor: Color,
    pressedBackgroundColor: Color,
    border: BorderStroke?,
    description: String,
    onPress: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = KeyHeight,
    onLongPress: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }
    val currentOnPress by rememberUpdatedState(onPress)
    val currentOnLongPress by rememberUpdatedState(onLongPress)

    val activeBg = if (isPressed) pressedBackgroundColor else backgroundColor
    val borderModifier = if (border != null) {
        Modifier.border(border = border, shape = KeyCornerShape)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                val scale = if (isPressed) 0.96f else 1f
                scaleX = scale
                scaleY = scale
            }
            .clip(KeyCornerShape)
            .background(activeBg)
            .then(borderModifier)
            .semantics {
                contentDescription = description
                role = Role.Button
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isPressed = true
                    try {
                        currentOnPress()
                        if (currentOnLongPress != null) {
                            val liftedEarly = withTimeoutOrNull(BACKSPACE_LONG_PRESS_MS) {
                                waitForUpOrCancellation()
                                true
                            }
                            if (liftedEarly == null) {
                                currentOnLongPress?.invoke()
                                waitForUpOrCancellation()
                            }
                        } else {
                            waitForUpOrCancellation()
                        }
                    } finally {
                        isPressed = false
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
