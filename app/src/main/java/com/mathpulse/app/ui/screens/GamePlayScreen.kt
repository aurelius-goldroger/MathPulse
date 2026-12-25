package com.mathpulse.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mathpulse.app.domain.model.AnswerFeedback
import com.mathpulse.app.domain.model.DifficultyLevel
import com.mathpulse.app.domain.model.GameMode
import com.mathpulse.app.domain.model.GameUiState
import com.mathpulse.app.domain.model.LearningFeedbackOverlay
import com.mathpulse.app.domain.model.MathProblem
import com.mathpulse.app.domain.model.OperationType
import com.mathpulse.app.ui.components.FastNumericKeypad
import com.mathpulse.app.ui.components.MathFormulaDisplay
import com.mathpulse.app.ui.components.TimerBar
import com.mathpulse.app.ui.theme.MathPulseTheme
import java.util.Locale

private val MathCardShape = RoundedCornerShape(24.dp)
private val AnswerBoxShape = RoundedCornerShape(18.dp)
private val HelperButtonShape = RoundedCornerShape(14.dp)
private val HintCardShape = RoundedCornerShape(16.dp)
private val PillShape = RoundedCornerShape(50)
private val PtBrLocale: Locale = Locale.forLanguageTag("pt-BR")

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
    onRevealHint: () -> Unit = {},
    onSkipAndLearn: () -> Unit = {},
    onRetryProblem: () -> Unit = {},
    onContinueAfterLearning: () -> Unit = {},
    onOpenLessonFromGame: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val extendedColors = MathPulseTheme.colors
    val colorScheme = MaterialTheme.colorScheme
    val isUntimed = !state.mode.isTimedPerQuestion && !state.mode.hasTotalTimer
    val isGuidedMode = state.mode.supportsGuidedLearning
    val activeLearningCard = if (isGuidedMode) state.learningCard else null
    val showKeypad = !isGuidedMode || activeLearningCard == null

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
            // Top HUD bar (takes stable primitives to skip 60fps timer recompositions)
            GameHudHeader(
                currentLevel = state.currentLevel,
                score = state.score,
                onTogglePause = onTogglePause,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            // Secondary HUD strip (Streak + Mistake Review progress / Graduated toast / Lives)
            GameStatusStrip(
                mode = state.mode,
                streak = state.streak,
                comboMultiplier = state.comboMultiplier,
                livesRemaining = state.livesRemaining,
                maxLives = state.maxLives,
                correctCount = state.correctCount,
                mistakeReviewRemaining = state.mistakeReviewRemaining,
                mistakeGraduatedToast = state.mistakeGraduatedToast,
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

            // Center Math Arena (zero-overhead in timed modes; guided helpers + learning card in guided modes)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .then(if (!showKeypad) Modifier.navigationBarsPadding() else Modifier)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!isGuidedMode) {
                    MathArenaCard(
                        problem = state.currentProblem,
                        inputText = state.inputText,
                        feedback = state.feedback,
                        questionCount = state.questionCount,
                        lastPointsDelta = state.lastPointsDelta,
                        lastReactionMs = state.lastReactionMs,
                        isPaused = state.isPaused,
                        compact = false,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Floating Level-Up toast banner (overlay so card never shifts)
                    LevelUpBannerOverlay(
                        level = state.levelUpBanner,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 4.dp)
                    )

                    // Non-blocking previous-answer learning toast in timed modes
                    PreviousAnswerToastOverlay(
                        answerText = state.lastCorrectAnswerToast,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 4.dp)
                    )
                } else {
                    AnimatedContent(
                        targetState = activeLearningCard,
                        transitionSpec = {
                            (fadeIn(tween(180)) + slideInVertically(tween(200)) { it / 12 })
                                .togetherWith(fadeOut(tween(140)))
                        },
                        label = "guided_learning_arena_transition",
                        modifier = Modifier.fillMaxWidth()
                    ) { learningCard ->
                        if (learningCard != null) {
                            InlineLearningCard(
                                card = learningCard,
                                onRetryProblem = onRetryProblem,
                                onContinue = onContinueAfterLearning,
                                onOpenLesson = onOpenLessonFromGame,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                MathArenaCard(
                                    problem = state.currentProblem,
                                    inputText = state.inputText,
                                    feedback = state.feedback,
                                    questionCount = state.questionCount,
                                    lastPointsDelta = state.lastPointsDelta,
                                    lastReactionMs = state.lastReactionMs,
                                    isPaused = state.isPaused,
                                    compact = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                val currentProblem = state.currentProblem
                                if (currentProblem != null) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    GuidedLearningHelperSection(
                                        hint = currentProblem.hint,
                                        strategyName = currentProblem.strategyName,
                                        hintRevealed = state.hintRevealed,
                                        onRevealHint = onRevealHint,
                                        onSkipAndLearn = onSkipAndLearn,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    LevelUpBannerOverlay(
                        level = state.levelUpBanner,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 4.dp)
                    )
                }
            }

            // Bottom-docked zero-latency keypad (untouched during active input)
            if (showKeypad) {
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
    currentLevel: DifficultyLevel,
    score: Int,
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
                    text = "Nível ${currentLevel.number}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.primary,
                    maxLines = 1
                )
                Text(
                    text = " • ${currentLevel.title}",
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
                text = formatIntegerScore(score),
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
    mode: GameMode,
    streak: Int,
    comboMultiplier: Float,
    livesRemaining: Int,
    maxLives: Int,
    correctCount: Int,
    mistakeReviewRemaining: Int,
    mistakeGraduatedToast: Boolean,
    modifier: Modifier = Modifier
) {
    val extendedColors = MathPulseTheme.colors
    val colorScheme = MaterialTheme.colorScheme

    Row(
        modifier = modifier.height(30.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Streak flame badge
        val hasStreak = streak > 0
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
                val multiplierSuffix = if (comboMultiplier > 1.0f) {
                    " • ${formatMultiplier(comboMultiplier)}x"
                } else {
                    ""
                }
                Text(
                    text = "${streak}x$multiplierSuffix",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.Bold
                    ),
                    color = streakContent,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Right cluster: graduated mistake toast + review progress / lives / mode counter
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
        ) {
            AnimatedVisibility(
                visible = mistakeGraduatedToast,
                enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.9f, animationSpec = tween(180)),
                exit = fadeOut(tween(220))
            ) {
                Surface(
                    shape = PillShape,
                    color = extendedColors.success.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, extendedColors.success.copy(alpha = 0.50f))
                ) {
                    Text(
                        text = "Erro dominado! ✓",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = extendedColors.success,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            when {
                mode == GameMode.MISTAKE_REVIEW && mistakeReviewRemaining > 0 -> {
                    val remainingText =
                        "Revisão • $mistakeReviewRemaining restante${if (mistakeReviewRemaining == 1) "" else "s"}"
                    Surface(
                        shape = PillShape,
                        color = colorScheme.primary.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = remainingText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum",
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                maxLives < Int.MAX_VALUE -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (index in 1..maxLives) {
                            val isAlive = index <= livesRemaining
                            Icon(
                                imageVector = if (isAlive) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = if (isAlive) "Vida ativa" else "Vida perdida",
                                tint = if (isAlive) extendedColors.danger else extendedColors.mutedText.copy(alpha = 0.55f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                else -> {
                    Surface(
                        shape = PillShape,
                        color = extendedColors.formulaSurface,
                        border = BorderStroke(1.dp, extendedColors.cardBorder)
                    ) {
                        Text(
                            text = "${mode.shortTitle} • $correctCount acertos",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum",
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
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
    compact: Boolean = false,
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

    val verticalPadding = if (compact) 14.dp else 18.dp
    val topSpacer = if (compact) 12.dp else 20.dp
    val bottomSpacer = if (compact) 12.dp else 16.dp
    val formulaMinHeight = if (compact) 88.dp else 104.dp
    val formulaMaxHeight = if (compact) 136.dp else 152.dp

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
                .padding(horizontal = 20.dp, vertical = verticalPadding),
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

            Spacer(modifier = Modifier.height(topSpacer))

            // Native mathematical typography display
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = formulaMinHeight, max = formulaMaxHeight),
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

            Spacer(modifier = Modifier.height(bottomSpacer))

            // Sleek answer preview box
            AnswerPreviewBox(
                inputText = inputText,
                feedback = feedback,
                allowsNegative = problem?.allowsNegativeAnswer ?: false,
                isPaused = isPaused,
                compact = compact,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun GuidedLearningHelperSection(
    hint: String?,
    strategyName: String?,
    hintRevealed: Boolean,
    onRevealHint: () -> Unit,
    onSkipAndLearn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = MathPulseTheme.colors
    val colorScheme = MaterialTheme.colorScheme
    val isHintActive = hintRevealed && hint != null
    var displayedHint by remember { mutableStateOf(hint) }
    var displayedStrategy by remember { mutableStateOf(strategyName) }
    if (isHintActive) {
        displayedHint = hint
        displayedStrategy = strategyName
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Clean 2-button helper row: "💡 Dica" + "Passo a passo"
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = onRevealHint,
                shape = HelperButtonShape,
                color = if (isHintActive) {
                    extendedColors.warning.copy(alpha = 0.16f)
                } else {
                    extendedColors.formulaSurface
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isHintActive) {
                        extendedColors.warning.copy(alpha = 0.55f)
                    } else {
                        extendedColors.cardBorder
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = "💡 Dica",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isHintActive) extendedColors.warning else colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                onClick = onSkipAndLearn,
                shape = HelperButtonShape,
                color = colorScheme.primary.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.38f)),
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.School,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Passo a passo",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Calm amber-tinted inline hint pill when revealed
        AnimatedVisibility(
            visible = isHintActive,
            enter = fadeIn(tween(180)) + expandVertically(tween(200)),
            exit = fadeOut(tween(140)) + shrinkVertically(tween(160))
        ) {
            val hintText = displayedHint ?: return@AnimatedVisibility
            Surface(
                shape = HintCardShape,
                color = extendedColors.warning.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, extendedColors.warning.copy(alpha = 0.42f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = extendedColors.warning,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(18.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val strategyText = displayedStrategy
                        if (!strategyText.isNullOrBlank()) {
                            Text(
                                text = strategyText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = extendedColors.warning
                            )
                        }
                        Text(
                            text = hintText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFeatureSettings = "tnum",
                                lineHeight = 18.sp
                            ),
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineLearningCard(
    card: LearningFeedbackOverlay,
    onRetryProblem: () -> Unit,
    onContinue: () -> Unit,
    onOpenLesson: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = MathPulseTheme.colors
    val colorScheme = MaterialTheme.colorScheme

    val isSkipped = card.skippedToLearn
    val accentColor = if (isSkipped) colorScheme.primary else extendedColors.warning
    val headerBadgeText = if (isSkipped) {
        "Vamos resolver juntos 💡"
    } else {
        "Aprenda com este cálculo ✨"
    }
    val resolvedStrategy = remember(card) {
        card.strategyName?.takeIf { it.isNotBlank() }
            ?: card.problem.strategyName?.takeIf { it.isNotBlank() }
    }
    val resolvedSteps = remember(card) {
        card.explanationSteps
            .ifEmpty { card.problem.solutionSteps }
            .ifEmpty { listOfNotNull(card.problem.hint) }
    }

    Surface(
        shape = MathCardShape,
        color = extendedColors.formulaSurface,
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            // Scrollable explanation body so nothing ever clips on small screens
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header badge + operation pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = PillShape,
                        color = accentColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f))
                    ) {
                        Text(
                            text = headerBadgeText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = PillShape,
                        color = colorScheme.surface,
                        border = BorderStroke(1.dp, extendedColors.cardBorder)
                    ) {
                        Text(
                            text = card.problem.operation.symbol,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = extendedColors.mutedText,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                // Problem & Answer summary box
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.surface,
                    border = BorderStroke(1.dp, extendedColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = card.problem.plainText,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFeatureSettings = "tnum",
                                fontWeight = FontWeight.Bold
                            ),
                            color = colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )

                        if (!isSkipped && card.userInput.isNotBlank()) {
                            Text(
                                text = "Você digitou: ${card.userInput}",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.Medium
                                ),
                                color = extendedColors.mutedText,
                                textAlign = TextAlign.Center
                            )
                        }

                        Surface(
                            shape = PillShape,
                            color = extendedColors.success.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, extendedColors.success.copy(alpha = 0.50f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = extendedColors.success,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Resposta correta: ${card.problem.answer}",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFeatureSettings = "tnum",
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = extendedColors.success
                                )
                            }
                        }
                    }
                }

                // Strategy chip
                if (resolvedStrategy != null) {
                    Surface(
                        shape = PillShape,
                        color = colorScheme.primary.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = resolvedStrategy,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.primary
                            )
                        }
                    }
                }

                // Numbered mental math steps (1..N)
                if (resolvedSteps.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "PASSO A PASSO MENTAL",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = extendedColors.mutedText,
                            letterSpacing = 0.8.sp
                        )

                        resolvedSteps.forEachIndexed { index, stepText ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = colorScheme.primary.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.42f)),
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = (index + 1).toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFeatureSettings = "tnum",
                                                fontWeight = FontWeight.ExtraBold
                                            ),
                                            color = colorScheme.primary
                                        )
                                    }
                                }

                                Text(
                                    text = stepText,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFeatureSettings = "tnum",
                                        lineHeight = 20.sp
                                    ),
                                    fontWeight = FontWeight.Medium,
                                    color = colorScheme.onSurface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(top = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = extendedColors.cardBorder
            )

            // Pinned action footer: Retry / Continue + optional Academy link
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onRetryProblem,
                        shape = HelperButtonShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Tentar de Novo",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FilledTonalButton(
                        onClick = onContinue,
                        shape = HelperButtonShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(
                            text = "Próximo →",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val lessonId = card.relatedLessonId
                if (!lessonId.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(
                        onClick = { onOpenLesson(lessonId) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Ver aula completa na Academia →",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviousAnswerToastOverlay(
    answerText: String?,
    modifier: Modifier = Modifier
) {
    val extendedColors = MathPulseTheme.colors
    val colorScheme = MaterialTheme.colorScheme
    var lastShownAnswer by remember { mutableStateOf(answerText) }
    if (answerText != null) {
        lastShownAnswer = answerText
    }

    AnimatedVisibility(
        visible = answerText != null,
        enter = fadeIn(tween(180)) + slideInVertically(tween(200)) { it / 3 },
        exit = fadeOut(tween(220)) + slideOutVertically(tween(180)) { it / 3 },
        modifier = modifier
    ) {
        val textToShow = lastShownAnswer ?: return@AnimatedVisibility
        Surface(
            shape = PillShape,
            color = colorScheme.surfaceVariant.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, extendedColors.warning.copy(alpha = 0.45f)),
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lightbulb,
                    contentDescription = null,
                    tint = extendedColors.warning,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Resposta anterior: $textToShow",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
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
    compact: Boolean = false,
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
        modifier = modifier.height(if (compact) 62.dp else 66.dp)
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
    var lastShownLevel by remember { mutableStateOf(level) }
    if (level != null) {
        lastShownLevel = level
    }

    AnimatedVisibility(
        visible = level != null,
        enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { -it / 2 },
        exit = fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 2 },
        modifier = modifier
    ) {
        val unlocked = lastShownLevel ?: return@AnimatedVisibility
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
    val isGuidedSummaryExit =
        (state.mode == GameMode.PRACTICE || state.mode == GameMode.MISTAKE_REVIEW) &&
            state.questionCount > 0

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
                    shape = HelperButtonShape,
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

                val exitTint = if (isGuidedSummaryExit) colorScheme.primary else extendedColors.danger
                OutlinedButton(
                    onClick = onExit,
                    shape = HelperButtonShape,
                    border = BorderStroke(1.dp, exitTint.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = exitTint
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = if (isGuidedSummaryExit) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isGuidedSummaryExit) "Encerrar e Ver Resumo" else "Sair da Partida",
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
    String.format(PtBrLocale, "%,d", score)

private fun formatMultiplier(multiplier: Float): String =
    String.format(Locale.US, "%.1f", multiplier)

private fun formatSecondsShort(ms: Long): String =
    String.format(Locale.US, "%.1f", ms / 1000f)
