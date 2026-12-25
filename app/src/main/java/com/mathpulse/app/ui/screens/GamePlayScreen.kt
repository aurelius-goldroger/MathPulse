package com.mathpulse.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mathpulse.app.domain.model.AnswerFeedback
import com.mathpulse.app.domain.model.DifficultyLevel
import com.mathpulse.app.domain.model.GameUiState
import com.mathpulse.app.domain.model.MathProblem
import com.mathpulse.app.domain.model.OperationType
import com.mathpulse.app.ui.components.FastNumericKeypad
import com.mathpulse.app.ui.components.MathFormulaDisplay
import com.mathpulse.app.ui.components.TimerBar
import com.mathpulse.app.ui.theme.MathPulseTheme
import java.util.Locale

private val MathCardShape = RoundedCornerShape(24.dp)
private val AnswerBoxShape = RoundedCornerShape(18.dp)
private val PillShape = RoundedCornerShape(50)

@Composable
fun GamePlayScreen(
    state: GameUiState,
    autoSubmitEnabled: Boolean,
    onDigit: (Char) -> Unit,
    onToggleSign: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit,
    onTogglePause: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = MathPulseTheme.colors
    val colorScheme = MaterialTheme.colorScheme
    val isUntimed = !state.mode.isTimedPerQuestion && !state.mode.hasTotalTimer

    BackHandler(enabled = !state.isPaused) {
        onTogglePause()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Top HUD bar
            GameHudHeader(
                state = state,
                onTogglePause = onTogglePause,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            // Secondary HUD strip (Streak + Lives / Mode)
            GameStatusStrip(
                state = state,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 8.dp)
            )

            // Timer bar
            TimerBar(
                remainingTimeMs = state.remainingTimeMs,
                totalTimeMs = state.totalTimeMs,
                isUntimed = isUntimed,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )

            // Center Math Arena with floating Level-Up banner
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                MathArenaCard(
                    problem = state.currentProblem,
                    inputText = state.inputText,
                    feedback = state.feedback,
                    questionCount = state.questionCount,
                    lastPointsDelta = state.lastPointsDelta,
                    lastReactionMs = state.lastReactionMs,
                    isPaused = state.isPaused,
                    modifier = Modifier.fillMaxWidth()
                )

                // Floating Level-Up toast banner (overlay so card never shifts)
                LevelUpBannerOverlay(
                    level = state.levelUpBanner,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 4.dp)
                )
            }

            // Bottom-docked zero-latency keypad
            Surface(
                color = colorScheme.surface.copy(alpha = 0.92f),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = extendedColors.cardBorder
                    )
                    FastNumericKeypad(
                        allowNegative = state.currentProblem?.allowsNegativeAnswer ?: false,
                        showSubmitButton = !autoSubmitEnabled,
                        onDigit = onDigit,
                        onToggleSign = onToggleSign,
                        onBackspace = onBackspace,
                        onClear = onClear,
                        onSubmit = onSubmit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    )
                }
            }
        }

        if (state.isPaused) {
            PauseOverlayDialog(
                state = state,
                onResume = onTogglePause,
                onExit = onExit
            )
        }
    }
}

@Composable
private fun GameHudHeader(
    state: GameUiState,
    onTogglePause: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = MathPulseTheme.colors
    val colorScheme = MaterialTheme.colorScheme

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = extendedColors.keypadActionSurface,
            border = BorderStroke(1.dp, extendedColors.cardBorder)
        ) {
            IconButton(
                onClick = onTogglePause,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Pause,
                    contentDescription = "Pausar partida",
                    tint = colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Level pill
        Surface(
            shape = PillShape,
            color = extendedColors.formulaSurface,
            border = BorderStroke(1.dp, extendedColors.cardBorder),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Nível ${state.currentLevel.number}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.primary,
                    maxLines = 1
                )
                Text(
                    text = " • ${state.currentLevel.title}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Live Score (tabular)
        Column(
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = formatIntegerScore(state.score),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.ExtraBold
                ),
                color = colorScheme.onBackground,
                maxLines = 1
            )
            Text(
                text = "PONTOS",
                style = MaterialTheme.typography.labelSmall,
                color = extendedColors.mutedText,
                letterSpacing = 0.8.sp
            )
        }
    }
}

@Composable
private fun GameStatusStrip(
    state: GameUiState,
    modifier: Modifier = Modifier
) {
    val extendedColors = MathPulseTheme.colors
    val colorScheme = MaterialTheme.colorScheme

    Row(
        modifier = modifier.height(30.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Streak flame badge
        val hasStreak = state.streak > 0
        val streakBg = if (hasStreak) {
            extendedColors.warning.copy(alpha = 0.16f)
        } else {
            extendedColors.formulaSurface
        }
        val streakContent = if (hasStreak) {
            extendedColors.warning
        } else {
            extendedColors.mutedText
        }

        Surface(
            shape = PillShape,
            color = streakBg,
            border = BorderStroke(
                width = 1.dp,
                color = if (hasStreak) extendedColors.warning.copy(alpha = 0.45f) else extendedColors.cardBorder
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = streakContent,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                val multiplierSuffix = if (state.comboMultiplier > 1.0f) {
                    " • ${formatMultiplier(state.comboMultiplier)}x"
                } else {
                    ""
                }
                Text(
                    text = "${state.streak}x$multiplierSuffix",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.Bold
                    ),
                    color = streakContent
                )
            }
        }

        // Lives hearts OR mode + solved pill for infinite-life modes
        if (state.maxLives < Int.MAX_VALUE) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (index in 1..state.maxLives) {
                    val isAlive = index <= state.livesRemaining
                    Icon(
                        imageVector = if (isAlive) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isAlive) "Vida ativa" else "Vida perdida",
                        tint = if (isAlive) extendedColors.danger else extendedColors.mutedText.copy(alpha = 0.55f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        } else {
            Surface(
                shape = PillShape,
                color = extendedColors.formulaSurface,
                border = BorderStroke(1.dp, extendedColors.cardBorder)
            ) {
                Text(
                    text = "${state.mode.shortTitle} • ${state.correctCount} acertos",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun MathArenaCard(
    problem: MathProblem?,
    inputText: String,
    feedback: AnswerFeedback,
    questionCount: Int,
    lastPointsDelta: Int,
    lastReactionMs: Long,
    isPaused: Boolean,
    modifier: Modifier = Modifier
) {
    val extendedColors = MathPulseTheme.colors
    val colorScheme = MaterialTheme.colorScheme

    // GPU-only horizontal shake on WRONG / TIMEOUT
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(feedback, questionCount) {
        if (feedback == AnswerFeedback.WRONG || feedback == AnswerFeedback.TIMEOUT) {
            val keyframes = floatArrayOf(-14f, 14f, -10f, 10f, -5f, 0f)
            for (target in keyframes) {
                shakeOffset.animateTo(
                    targetValue = target,
                    animationSpec = tween(durationMillis = 36, easing = FastOutLinearInEasing)
                )
            }
        } else {
            shakeOffset.snapTo(0f)
        }
    }

    val cardBorderColor = when (feedback) {
        AnswerFeedback.CORRECT -> extendedColors.success.copy(alpha = 0.85f)
        AnswerFeedback.WRONG, AnswerFeedback.TIMEOUT -> extendedColors.danger.copy(alpha = 0.85f)
        AnswerFeedback.NONE -> extendedColors.cardBorder
    }

    Surface(
        shape = MathCardShape,
        color = extendedColors.formulaSurface,
        border = BorderStroke(1.5.dp, cardBorderColor),
        modifier = modifier.graphicsLayer {
            translationX = shakeOffset.value
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Card top row: Operation badge + Reaction / Points delta pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (problem != null) {
                    Surface(
                        shape = PillShape,
                        color = colorScheme.primary.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = "${problem.operation.symbol}  ${problem.operation.displayName}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                ReactionFeedbackPill(
                    feedback = feedback,
                    lastPointsDelta = lastPointsDelta,
                    lastReactionMs = lastReactionMs
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Native mathematical typography display
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 104.dp, max = 152.dp),
                contentAlignment = Alignment.Center
            ) {
                if (problem != null) {
                    val formulaFontSize = remember(problem.operation, problem.plainText.length) {
                        computeFormulaFontSizeSp(problem)
                    }
                    MathFormulaDisplay(
                        tokens = problem.tokens,
                        fontSizeSp = formulaFontSize,
                        color = colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Sleek answer preview box
            AnswerPreviewBox(
                inputText = inputText,
                feedback = feedback,
                allowsNegative = problem?.allowsNegativeAnswer ?: false,
                isPaused = isPaused,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ReactionFeedbackPill(
    feedback: AnswerFeedback,
    lastPointsDelta: Int,
    lastReactionMs: Long
) {
    val extendedColors = MathPulseTheme.colors

    when (feedback) {
        AnswerFeedback.CORRECT -> {
            val parts = buildString {
                if (lastPointsDelta > 0) append("+$lastPointsDelta")
                if (lastReactionMs > 0L) {
                    if (isNotEmpty()) append(" • ")
                    append("${formatSecondsShort(lastReactionMs)}s")
                }
            }.ifEmpty { "Correto!" }

            Surface(
                shape = PillShape,
                color = extendedColors.success.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, extendedColors.success.copy(alpha = 0.55f))
            ) {
                Text(
                    text = parts,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.Bold
                    ),
                    color = extendedColors.success,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        AnswerFeedback.WRONG -> {
            Surface(
                shape = PillShape,
                color = extendedColors.danger.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, extendedColors.danger.copy(alpha = 0.55f))
            ) {
                Text(
                    text = "Incorreto",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = extendedColors.danger,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        AnswerFeedback.TIMEOUT -> {
            Surface(
                shape = PillShape,
                color = extendedColors.danger.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, extendedColors.danger.copy(alpha = 0.55f))
            ) {
                Text(
                    text = "Tempo esgotado",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = extendedColors.danger,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        AnswerFeedback.NONE -> {
            if (lastReactionMs > 0L && lastPointsDelta > 0) {
                Text(
                    text = "+$lastPointsDelta • ${formatSecondsShort(lastReactionMs)}s",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.Medium
                    ),
                    color = extendedColors.mutedText
                )
            }
        }
    }
}

@Composable
private fun AnswerPreviewBox(
    inputText: String,
    feedback: AnswerFeedback,
    allowsNegative: Boolean,
    isPaused: Boolean,
    modifier: Modifier = Modifier
) {
    val extendedColors = MathPulseTheme.colors
    val colorScheme = MaterialTheme.colorScheme

    val boxBg = when (feedback) {
        AnswerFeedback.CORRECT -> extendedColors.success.copy(alpha = 0.14f)
        AnswerFeedback.WRONG, AnswerFeedback.TIMEOUT -> extendedColors.danger.copy(alpha = 0.14f)
        AnswerFeedback.NONE -> colorScheme.surface
    }
    val boxBorder = when (feedback) {
        AnswerFeedback.CORRECT -> extendedColors.success
        AnswerFeedback.WRONG, AnswerFeedback.TIMEOUT -> extendedColors.danger
        AnswerFeedback.NONE -> if (inputText.isNotEmpty()) {
            colorScheme.primary.copy(alpha = 0.65f)
        } else {
            extendedColors.cardBorder
        }
    }
    val textColor = when (feedback) {
        AnswerFeedback.CORRECT -> extendedColors.success
        AnswerFeedback.WRONG, AnswerFeedback.TIMEOUT -> extendedColors.danger
        AnswerFeedback.NONE -> colorScheme.onSurface
    }

    Surface(
        shape = AnswerBoxShape,
        color = boxBg,
        border = BorderStroke(1.5.dp, boxBorder),
        modifier = modifier.height(66.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "=",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Medium,
                color = extendedColors.mutedText,
                modifier = Modifier.align(Alignment.CenterStart)
            )

            if (inputText.isNotEmpty()) {
                Text(
                    text = inputText,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = textColor,
                    maxLines = 1
                )
            } else {
                PulsingPlaceholder(
                    isPaused = isPaused,
                    color = extendedColors.mutedText
                )
            }

            if (allowsNegative && inputText.isEmpty()) {
                Text(
                    text = "±",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.primary.copy(alpha = 0.75f),
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
        }
    }
}

@Composable
private fun PulsingPlaceholder(
    isPaused: Boolean,
    color: Color
) {
    if (isPaused) {
        Text(
            text = "?",
            fontSize = 30.sp,
            fontWeight = FontWeight.SemiBold,
            color = color.copy(alpha = 0.45f)
        )
        return
    }

    val transition = rememberInfiniteTransition(label = "placeholder_pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750),
            repeatMode = RepeatMode.Reverse
        ),
        label = "placeholder_alpha"
    )
    Text(
        text = "?",
        fontSize = 30.sp,
        fontWeight = FontWeight.SemiBold,
        color = color.copy(alpha = alpha)
    )
}

@Composable
private fun LevelUpBannerOverlay(
    level: DifficultyLevel?,
    modifier: Modifier = Modifier
) {
    val extendedColors = MathPulseTheme.colors

    AnimatedVisibility(
        visible = level != null,
        enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { -it / 2 },
        exit = fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 2 },
        modifier = modifier
    ) {
        val unlocked = level ?: return@AnimatedVisibility
        Surface(
            shape = PillShape,
            color = extendedColors.success,
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = extendedColors.onSuccess,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Nível ${unlocked.number} • ${unlocked.title}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = extendedColors.onSuccess
                )
            }
        }
    }
}

@Composable
private fun PauseOverlayDialog(
    state: GameUiState,
    onResume: () -> Unit,
    onExit: () -> Unit
) {
    val extendedColors = MathPulseTheme.colors
    val colorScheme = MaterialTheme.colorScheme

    Dialog(
        onDismissRequest = onResume,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colorScheme.surface,
            border = BorderStroke(1.dp, extendedColors.cardBorder),
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Jogo Pausado",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${state.mode.title} • Nível ${state.currentLevel.number}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extendedColors.mutedText
                )

                Spacer(modifier = Modifier.height(20.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = extendedColors.formulaSurface,
                    border = BorderStroke(1.dp, extendedColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp, horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        PauseStatColumn(label = "Pontos", value = formatIntegerScore(state.score))
                        PauseStatColumn(label = "Acertos", value = state.correctCount.toString())
                        PauseStatColumn(label = "Combo", value = "${state.bestStreak}x")
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Button(
                    onClick = onResume,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Continuar",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onExit,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, extendedColors.danger.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = extendedColors.danger
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Sair da Partida",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun PauseStatColumn(
    label: String,
    value: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFeatureSettings = "tnum",
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MathPulseTheme.colors.mutedText
        )
    }
}

private fun computeFormulaFontSizeSp(problem: MathProblem): Float {
    return when (problem.operation) {
        OperationType.INTEGRAL -> 36f
        OperationType.DERIVATIVE -> 36f
        OperationType.COMBINED -> if (problem.plainText.length > 14) 36f else 42f
        else -> 44f
    }
}

private fun formatIntegerScore(score: Int): String =
    String.format(Locale("pt", "BR"), "%,d", score)

private fun formatMultiplier(multiplier: Float): String =
    String.format(Locale.US, "%.1f", multiplier)

private fun formatSecondsShort(ms: Long): String =
    String.format(Locale.US, "%.1f", ms / 1000f)
