package com.mathpulse.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// "Obsidian Slate" — Dark Palette (calm, eye-friendly, high-contrast)
val DarkBackground = Color(0xFF0D1117)
val DarkSurface = Color(0xFF161B22)
val DarkSurfaceVariant = Color(0xFF21262D)
val DarkPrimary = Color(0xFF2DD4BF)
val DarkOnPrimary = Color(0xFF042F2E)
val DarkPrimaryContainer = Color(0xFF113A3A)
val DarkOnPrimaryContainer = Color(0xFF99F6E4)
val DarkSecondary = Color(0xFF38BDF8)
val DarkOnSecondary = Color(0xFF082F49)
val DarkSecondaryContainer = Color(0xFF113047)
val DarkOnSecondaryContainer = Color(0xFFBAE6FD)
val DarkAccent = Color(0xFFF59E0B)
val DarkOnAccent = Color(0xFF451A03)
val DarkAccentContainer = Color(0xFF3F2B0D)
val DarkOnAccentContainer = Color(0xFFFDE68A)
val DarkSuccess = Color(0xFF22C55E)
val DarkOnSuccess = Color(0xFF052E16)
val DarkError = Color(0xFFF43F5E)
val DarkOnError = Color(0xFFFFFFFF)
val DarkErrorContainer = Color(0xFF4C0F1D)
val DarkOnErrorContainer = Color(0xFFFECDD3)
val DarkOnBackground = Color(0xFFE6EDF3)
val DarkMutedText = Color(0xFF8B949E)
val DarkCardBorder = Color(0xFF30363D)
val DarkKeypadSurface = Color(0xFF1C222B)
val DarkKeypadActionSurface = Color(0xFF252D38)
val DarkKeypadPressed = Color(0xFF2E3846)
val DarkFormulaSurface = Color(0xFF131920)

// "Warm Paper" — Light Palette (crisp, glare-free, high-contrast)
val LightBackground = Color(0xFFF8FAFC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEDF2F7)
val LightPrimary = Color(0xFF0D9488)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFCCFBF1)
val LightOnPrimaryContainer = Color(0xFF134E4A)
val LightSecondary = Color(0xFF0284C7)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFE0F2FE)
val LightOnSecondaryContainer = Color(0xFF0C4A6E)
val LightAccent = Color(0xFFD97706)
val LightOnAccent = Color(0xFFFFFFFF)
val LightAccentContainer = Color(0xFFFEF3C7)
val LightOnAccentContainer = Color(0xFF78350F)
val LightSuccess = Color(0xFF16A34A)
val LightOnSuccess = Color(0xFFFFFFFF)
val LightError = Color(0xFFE11D48)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFE4E6)
val LightOnErrorContainer = Color(0xFF881337)
val LightOnBackground = Color(0xFF0F172A)
val LightMutedText = Color(0xFF475569)
val LightCardBorder = Color(0xFFE2E8F0)
val LightKeypadSurface = Color(0xFFFFFFFF)
val LightKeypadActionSurface = Color(0xFFE2E8F0)
val LightKeypadPressed = Color(0xFFCBD5E1)
val LightFormulaSurface = Color(0xFFF1F5F9)

/**
 * Extended semantic color tokens tailored for MathPulse's keypad, formula stage,
 * and instant answer feedback states.
 */
@Immutable
data class MathPulseExtendedColors(
    val success: Color,
    val onSuccess: Color,
    val warning: Color,
    val danger: Color,
    val keypadSurface: Color,
    val keypadActionSurface: Color,
    val keypadPressed: Color,
    val cardBorder: Color,
    val formulaSurface: Color,
    val mutedText: Color
)

val DarkMathPulseExtendedColors = MathPulseExtendedColors(
    success = DarkSuccess,
    onSuccess = DarkOnSuccess,
    warning = DarkAccent,
    danger = DarkError,
    keypadSurface = DarkKeypadSurface,
    keypadActionSurface = DarkKeypadActionSurface,
    keypadPressed = DarkKeypadPressed,
    cardBorder = DarkCardBorder,
    formulaSurface = DarkFormulaSurface,
    mutedText = DarkMutedText
)

val LightMathPulseExtendedColors = MathPulseExtendedColors(
    success = LightSuccess,
    onSuccess = LightOnSuccess,
    warning = LightAccent,
    danger = LightError,
    keypadSurface = LightKeypadSurface,
    keypadActionSurface = LightKeypadActionSurface,
    keypadPressed = LightKeypadPressed,
    cardBorder = LightCardBorder,
    formulaSurface = LightFormulaSurface,
    mutedText = LightMutedText
)

val LocalMathPulseColors = staticCompositionLocalOf { DarkMathPulseExtendedColors }
