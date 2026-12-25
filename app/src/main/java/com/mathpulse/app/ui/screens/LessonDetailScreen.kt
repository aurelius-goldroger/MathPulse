package com.mathpulse.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathpulse.app.domain.model.DifficultyLevel
import com.mathpulse.app.domain.model.InteractiveDrillExample
import com.mathpulse.app.domain.model.MentalMathLesson
import com.mathpulse.app.domain.model.TechniqueStep
import com.mathpulse.app.ui.theme.MathPulseTheme
import kotlin.math.abs
import kotlinx.coroutines.delay

private enum class MiniDrillFeedback {
    IDLE,
    CORRECT,
    RETRY
}

private val CompactKeyShape = RoundedCornerShape(13.dp)
private val CompactKeyHeight = 46.dp
private val CompactKeySpacing = 6.dp
private const val DRILL_ADVANCE_DELAY_MS = 650L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonDetailScreen(
    lesson: MentalMathLesson,
    isCompleted: Boolean,
    onMarkCompleted: (String) -> Unit,
    onPracticeLevel: (DifficultyLevel) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = MathPulseTheme.colors
    val levelAccent = lessonDetailLevelAccent(lesson.level.number)
    val scrollState = rememberScrollState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = levelAccent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, levelAccent.copy(alpha = 0.34f))
                        ) {
                            Text(
                                text = "Nível ${lesson.level.number} • ${lesson.level.badge}",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = levelAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Voltar"
                        )
                    }
                },
                actions = {
                    AnimatedVisibility(
                        visible = isCompleted,
                        enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.88f),
                        exit = fadeOut(tween(150))
                    ) {
                        Surface(
                            modifier = Modifier.padding(end = 14.dp),
                            shape = RoundedCornerShape(999.dp),
                            color = extendedColors.success.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, extendedColors.success.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "Dominada ✓",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = extendedColors.success,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.background,
                    titleContentColor = colorScheme.onBackground
                )
            )
        },
        bottomBar = {
            LessonDockedActionBar(
                levelNumber = lesson.level.number,
                isCompleted = isCompleted,
                onPracticeLevel = { onPracticeLevel(lesson.level) },
                onMarkCompleted = { onMarkCompleted(lesson.id) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LessonHeroCard(lesson = lesson)

            InteractiveWorkedExampleCard(lesson = lesson)

            CommonPitfallCard(pitfall = lesson.commonPitfall)

            if (lesson.practiceDrills.isNotEmpty()) {
                InteractiveMiniDrillCard(
                    lessonId = lesson.id,
                    drills = lesson.practiceDrills,
                    onAllDrillsCompleted = { onMarkCompleted(lesson.id) }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun LessonHeroCard(lesson: MentalMathLesson) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = MathPulseTheme.colors

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colorScheme.surface,
        border = BorderStroke(1.dp, extendedColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colorScheme.primaryContainer.copy(alpha = 0.75f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = lesson.speedGainBadge,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onPrimaryContainer
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colorScheme.surfaceVariant.copy(alpha = 0.70f)
                ) {
                    Text(
                        text = lesson.operation.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = lesson.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface
                )
                Text(
                    text = lesson.tagline,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant
                )
            }

            // "Quando usar" highlight box
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = colorScheme.primaryContainer.copy(alpha = 0.40f),
                border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.28f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "Quando usar",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.primary
                        )
                    }
                    Text(
                        text = lesson.whenToUse,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun InteractiveWorkedExampleCard(lesson: MentalMathLesson) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = MathPulseTheme.colors
    val haptics = LocalHapticFeedback.current
    val totalSteps = lesson.steps.size

    var revealedStepCount by remember(lesson.id) {
        mutableIntStateOf(if (totalSteps > 0) 1 else 0)
    }
    val allStepsRevealed = revealedStepCount >= totalSteps

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colorScheme.surface,
        border = BorderStroke(1.dp, extendedColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Exemplo Passo a Passo",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (totalSteps > 0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "$revealedStepCount/$totalSteps",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                if (!allStepsRevealed) {
                    TextButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            revealedStepCount = totalSteps
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Ver todos",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            // Prominent worked problem display
            val workedProblemFontSize = if (lesson.workedProblem.length > 18) 19.sp else 24.sp
            val workedProblemLineHeight = if (lesson.workedProblem.length > 18) 26.sp else 30.sp
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = extendedColors.formulaSurface,
                border = BorderStroke(1.dp, extendedColors.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "CALCULE MENTALMENTE",
                        style = MaterialTheme.typography.labelSmall,
                        color = extendedColors.mutedText,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = lesson.workedProblem,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontFeatureSettings = "tnum",
                            fontSize = workedProblemFontSize,
                            lineHeight = workedProblemLineHeight
                        ),
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Step cards revealed progressively
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                lesson.steps.forEachIndexed { index, step ->
                    AnimatedVisibility(
                        visible = index < revealedStepCount,
                        enter = fadeIn(tween(220)) + expandVertically(tween(240)),
                        exit = fadeOut(tween(150)) + shrinkVertically(tween(180))
                    ) {
                        WorkedStepCard(
                            stepNumber = index + 1,
                            step = step,
                            isLatest = index == revealedStepCount - 1 && !allStepsRevealed
                        )
                    }
                }
            }

            if (!allStepsRevealed) {
                FilledTonalButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        revealedStepCount = (revealedStepCount + 1).coerceAtMost(totalSteps)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = "Próximo passo",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                // Final highlighted answer
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = extendedColors.success.copy(alpha = 0.14f),
                    border = BorderStroke(1.5.dp, extendedColors.success.copy(alpha = 0.52f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Resposta final",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = extendedColors.success
                            )
                            Text(
                                text = "= ${lesson.workedAnswer}",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = extendedColors.success
                            )
                        }

                        if (totalSteps > 1) {
                            TextButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    revealedStepCount = 1
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Replay,
                                    contentDescription = null,
                                    tint = extendedColors.success,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Rever",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = extendedColors.success
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkedStepCard(
    stepNumber: Int,
    step: TechniqueStep,
    isLatest: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = MathPulseTheme.colors

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isLatest) {
                colorScheme.primary.copy(alpha = 0.45f)
            } else {
                extendedColors.cardBorder
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stepNumber.toString(),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onPrimary
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = step.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface
                )
                Text(
                    text = step.detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant
                )

                val formula = step.highlightFormula
                if (!formula.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colorScheme.primaryContainer.copy(alpha = 0.68f),
                        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.30f))
                    ) {
                        Text(
                            text = formula,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = FontFamily.Monospace,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommonPitfallCard(pitfall: String) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = MathPulseTheme.colors

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.tertiaryContainer.copy(alpha = 0.52f),
        border = BorderStroke(1.dp, extendedColors.warning.copy(alpha = 0.42f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(extendedColors.warning.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = extendedColors.warning,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Armadilha Comum",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onTertiaryContainer
                )
                Text(
                    text = pitfall,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun InteractiveMiniDrillCard(
    lessonId: String,
    drills: List<InteractiveDrillExample>,
    onAllDrillsCompleted: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = MathPulseTheme.colors
    val haptics = LocalHapticFeedback.current

    var currentIndex by remember(lessonId) { mutableIntStateOf(0) }
    var input by remember(lessonId) { mutableStateOf("") }
    var hintVisible by remember(lessonId) { mutableStateOf(false) }
    var feedback by remember(lessonId) { mutableStateOf(MiniDrillFeedback.IDLE) }
    var solvedCount by remember(lessonId) { mutableIntStateOf(0) }
    var allDone by remember(lessonId) { mutableStateOf(false) }

    val safeIndex = currentIndex.coerceIn(0, drills.lastIndex)
    val currentDrill = drills[safeIndex]
    val maxDigits = remember(currentDrill) {
        maxOf(6, abs(currentDrill.answer).toString().length + 2)
    }

    val latestOnAllDrillsCompleted by rememberUpdatedState(onAllDrillsCompleted)

    LaunchedEffect(feedback, safeIndex, lessonId) {
        if (feedback == MiniDrillFeedback.CORRECT) {
            delay(DRILL_ADVANCE_DELAY_MS)
            if (safeIndex < drills.lastIndex) {
                currentIndex = safeIndex + 1
                input = ""
                hintVisible = false
                feedback = MiniDrillFeedback.IDLE
            } else {
                allDone = true
                feedback = MiniDrillFeedback.IDLE
                latestOnAllDrillsCompleted()
            }
        }
    }

    fun isExactMatch(candidate: String, target: Int): Boolean {
        if (candidate.isEmpty() || candidate == "-" || candidate == "-0") return false
        return candidate.toIntOrNull() == target
    }

    fun acceptCorrectAnswer() {
        feedback = MiniDrillFeedback.CORRECT
        solvedCount = maxOf(solvedCount, safeIndex + 1)
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun handleDigit(digit: Char) {
        if (feedback == MiniDrillFeedback.CORRECT || allDone) return
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val baseInput = if (feedback == MiniDrillFeedback.RETRY) "" else input
        val digitCount = baseInput.count { it.isDigit() }
        if (digitCount >= maxDigits && baseInput != "0" && baseInput != "-0") return

        val nextInput = when (baseInput) {
            "0" -> digit.toString()
            "-0" -> "-$digit"
            else -> baseInput + digit
        }
        input = nextInput
        if (isExactMatch(nextInput, currentDrill.answer)) {
            acceptCorrectAnswer()
        } else {
            feedback = MiniDrillFeedback.IDLE
        }
    }

    fun handleToggleSign() {
        if (!currentDrill.allowsNegative || feedback == MiniDrillFeedback.CORRECT || allDone) return
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val baseInput = if (feedback == MiniDrillFeedback.RETRY) "" else input
        val nextInput = if (baseInput.startsWith("-")) baseInput.drop(1) else "-$baseInput"
        input = nextInput
        if (isExactMatch(nextInput, currentDrill.answer)) {
            acceptCorrectAnswer()
        } else {
            feedback = MiniDrillFeedback.IDLE
        }
    }

    fun handleBackspace() {
        if (feedback == MiniDrillFeedback.CORRECT || allDone) return
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (feedback == MiniDrillFeedback.RETRY) {
            input = ""
            feedback = MiniDrillFeedback.IDLE
            return
        }
        if (input.isNotEmpty()) {
            input = input.dropLast(1)
        }
    }

    fun handleClear() {
        if (feedback == MiniDrillFeedback.CORRECT || allDone) return
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        input = ""
        feedback = MiniDrillFeedback.IDLE
    }

    fun handleSubmit() {
        if (feedback == MiniDrillFeedback.CORRECT || allDone) return
        if (input.isEmpty() || input == "-") return
        if (isExactMatch(input, currentDrill.answer)) {
            acceptCorrectAnswer()
        } else {
            feedback = MiniDrillFeedback.RETRY
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (allDone) {
                extendedColors.success.copy(alpha = 0.50f)
            } else {
                extendedColors.cardBorder
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Teste Agora — Sem Pressão",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface
                )
                Text(
                    text = "A resposta certa é aceita na hora • erre à vontade para aprender",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
            }

            // Progress pills (1/3, 2/3, 3/3)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                drills.indices.forEach { index ->
                    val isDrillSolved = allDone || index < solvedCount
                    val isCurrent = !allDone && index == safeIndex
                    val pillBg = when {
                        isDrillSolved -> extendedColors.success.copy(alpha = 0.18f)
                        isCurrent -> colorScheme.primary
                        else -> colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    }
                    val pillContent = when {
                        isDrillSolved -> extendedColors.success
                        isCurrent -> colorScheme.onPrimary
                        else -> colorScheme.onSurfaceVariant
                    }
                    val pillBorder = when {
                        isDrillSolved -> BorderStroke(1.dp, extendedColors.success.copy(alpha = 0.45f))
                        isCurrent -> null
                        else -> BorderStroke(1.dp, extendedColors.cardBorder)
                    }

                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(999.dp),
                        color = pillBg,
                        border = pillBorder
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isDrillSolved) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = pillContent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                            }
                            Text(
                                text = "${index + 1}/${drills.size}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = pillContent
                            )
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = allDone,
                transitionSpec = {
                    (fadeIn(tween(240)) + scaleIn(initialScale = 0.96f, animationSpec = tween(240)))
                        .togetherWith(fadeOut(tween(180)))
                },
                label = "miniDrillCompletionTransition"
            ) { finished ->
                if (finished) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = extendedColors.success.copy(alpha = 0.14f),
                        border = BorderStroke(1.5.dp, extendedColors.success.copy(alpha = 0.50f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(extendedColors.success.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = extendedColors.success,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                text = "Técnica Dominada! 🎯",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = extendedColors.success,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Você acertou todos os ${drills.size} mini-desafios desta técnica. Agora leve essa velocidade para o treino!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            OutlinedButton(
                                onClick = {
                                    currentIndex = 0
                                    input = ""
                                    hintVisible = false
                                    feedback = MiniDrillFeedback.IDLE
                                    solvedCount = 0
                                    allDone = false
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, extendedColors.success.copy(alpha = 0.45f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Replay,
                                    contentDescription = null,
                                    tint = extendedColors.success,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Praticar de novo",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = extendedColors.success
                                )
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        val stageBorderColor by animateColorAsState(
                            targetValue = when (feedback) {
                                MiniDrillFeedback.CORRECT -> extendedColors.success
                                MiniDrillFeedback.RETRY -> extendedColors.warning
                                MiniDrillFeedback.IDLE -> extendedColors.cardBorder
                            },
                            animationSpec = tween(180),
                            label = "drillStageBorder"
                        )
                        val stageBgColor by animateColorAsState(
                            targetValue = when (feedback) {
                                MiniDrillFeedback.CORRECT -> extendedColors.success.copy(alpha = 0.12f)
                                MiniDrillFeedback.RETRY -> extendedColors.warning.copy(alpha = 0.08f)
                                MiniDrillFeedback.IDLE -> extendedColors.formulaSurface
                            },
                            animationSpec = tween(180),
                            label = "drillStageBg"
                        )
                        val inputTextColor = when {
                            feedback == MiniDrillFeedback.CORRECT -> extendedColors.success
                            feedback == MiniDrillFeedback.RETRY -> extendedColors.warning
                            input.isEmpty() -> extendedColors.mutedText
                            else -> colorScheme.primary
                        }

                        // Prompt + live zero-IME answer display
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = stageBgColor,
                            border = BorderStroke(
                                width = if (feedback == MiniDrillFeedback.IDLE) 1.dp else 1.5.dp,
                                color = stageBorderColor
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val drillPromptFontSize = if (currentDrill.prompt.length > 18) 18.sp else 23.sp
                                val drillPromptLineHeight = if (currentDrill.prompt.length > 18) 25.sp else 29.sp
                                Text(
                                    text = currentDrill.prompt,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontFeatureSettings = "tnum",
                                        fontSize = drillPromptFontSize,
                                        lineHeight = drillPromptLineHeight
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "=",
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontFamily = FontFamily.Monospace
                                        ),
                                        color = colorScheme.onSurfaceVariant
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = colorScheme.surface,
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = if (feedback == MiniDrillFeedback.IDLE) {
                                                extendedColors.cardBorder
                                            } else {
                                                stageBorderColor
                                            }
                                        )
                                    ) {
                                        Text(
                                            text = input.ifEmpty { "?" },
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = inputTextColor,
                                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                // Instant feedback or gentle retry nudge
                                when (feedback) {
                                    MiniDrillFeedback.CORRECT -> {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = extendedColors.success,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Exato! Mandou bem!",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = extendedColors.success
                                            )
                                        }
                                    }

                                    MiniDrillFeedback.RETRY -> {
                                        Text(
                                            text = "Quase! Veja a dica e tente de novo",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = extendedColors.warning,
                                            textAlign = TextAlign.Center
                                        )
                                    }

                                    MiniDrillFeedback.IDLE -> {
                                        Text(
                                            text = if (currentDrill.allowsNegative) {
                                                "Use o teclado abaixo (± para sinal negativo)"
                                            } else {
                                                "Digite o resultado no teclado abaixo"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extendedColors.mutedText,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }

                        // On-demand hint toggle
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        hintVisible = !hintVisible
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, colorScheme.secondary.copy(alpha = 0.28f))
                            ) {
                                Text(
                                    text = if (hintVisible) "💡 Ocultar Dica" else "💡 Ver Dica",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }

                            AnimatedVisibility(
                                visible = hintVisible,
                                enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                                exit = fadeOut(tween(140)) + shrinkVertically(tween(160))
                            ) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = colorScheme.secondaryContainer.copy(alpha = 0.36f),
                                    border = BorderStroke(1.dp, colorScheme.secondary.copy(alpha = 0.25f))
                                ) {
                                    Text(
                                        text = currentDrill.hint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }

                        // Compact zero-IME numeric keypad
                        CompactDrillKeypad(
                            allowNegative = currentDrill.allowsNegative,
                            onDigit = { handleDigit(it) },
                            onToggleSign = { handleToggleSign() },
                            onBackspace = { handleBackspace() },
                            onClear = { handleClear() },
                            onSubmit = { handleSubmit() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactDrillKeypad(
    allowNegative: Boolean,
    onDigit: (Char) -> Unit,
    onToggleSign: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = MathPulseTheme.colors

    val digitBg = extendedColors.keypadSurface
    val pressedBg = extendedColors.keypadPressed
    val digitBorder = BorderStroke(1.dp, extendedColors.cardBorder)
    val actionBg = extendedColors.keypadActionSurface
    val signBg = colorScheme.primary.copy(alpha = 0.15f)
    val signBorder = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.45f))

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CompactKeySpacing)
    ) {
        if (allowNegative) {
            // 4-column layout with dedicated ± and C keys when negative answers are allowed
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CompactKeySpacing)
            ) {
                CompactDigitKey('7', digitBg, pressedBg, colorScheme.onSurface, digitBorder, onDigit, Modifier.weight(1f))
                CompactDigitKey('8', digitBg, pressedBg, colorScheme.onSurface, digitBorder, onDigit, Modifier.weight(1f))
                CompactDigitKey('9', digitBg, pressedBg, colorScheme.onSurface, digitBorder, onDigit, Modifier.weight(1f))
                CompactKeyButton(
                    backgroundColor = actionBg,
                    pressedBackgroundColor = pressedBg,
                    border = digitBorder,
                    description = "Apagar dígito",
                    onClick = onBackspace,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CompactKeySpacing)
            ) {
                CompactDigitKey('4', digitBg, pressedBg, colorScheme.onSurface, digitBorder, onDigit, Modifier.weight(1f))
                CompactDigitKey('5', digitBg, pressedBg, colorScheme.onSurface, digitBorder, onDigit, Modifier.weight(1f))
                CompactDigitKey('6', digitBg, pressedBg, colorScheme.onSurface, digitBorder, onDigit, Modifier.weight(1f))
                CompactKeyButton(
                    backgroundColor = signBg,
                    pressedBackgroundColor = pressedBg,
                    border = signBorder,
                    description = "Alternar sinal negativo",
                    onClick = onToggleSign,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "±",
                        color = colorScheme.primary,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CompactKeySpacing)
            ) {
                CompactDigitKey('1', digitBg, pressedBg, colorScheme.onSurface, digitBorder, onDigit, Modifier.weight(1f))
                CompactDigitKey('2', digitBg, pressedBg, colorScheme.onSurface, digitBorder, onDigit, Modifier.weight(1f))
                CompactDigitKey('3', digitBg, pressedBg, colorScheme.onSurface, digitBorder, onDigit, Modifier.weight(1f))
                CompactKeyButton(
                    backgroundColor = actionBg,
                    pressedBackgroundColor = pressedBg,
                    border = digitBorder,
                    description = "Limpar resposta",
                    onClick = onClear,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "C",
                        color = colorScheme.onSurfaceVariant,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CompactKeySpacing)
            ) {
                CompactDigitKey('0', digitBg, pressedBg, colorScheme.onSurface, digitBorder, onDigit, Modifier.weight(2f))
                CompactKeyButton(
                    backgroundColor = colorScheme.primary,
                    pressedBackgroundColor = colorScheme.primary.copy(alpha = 0.80f),
                    border = null,
                    description = "Confirmar resposta",
                    onClick = onSubmit,
                    modifier = Modifier.weight(2f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        } else {
            // Sleek 3-column layout for non-negative drills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CompactKeySpacing)
            ) {
                CompactDigitKey('7', digitBg, pressedBg, colorScheme.onSurface, digitBorder, onDigit, Modifier.weight(1f))
                CompactDigitKey('8', digitBg, pressedBg, colorScheme.onSurface, digitBorder, onDigit, Modifier.weight(1f))
                CompactDigitKey('9', digitBg, pressedBg, colorScheme.onSurface, digitBorder, onDigit, Modifier.weight(1f))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CompactKeySpacing)
            ) {
                CompactDigitKey('4', digitBg, pressedBg, colorScheme.onSurface, digitBorder, onDigit, Modifier.weight(1f))
                CompactDigitKey('5', digitBg, pressedBg, colorScheme.onSurface, digitBorder, onDigit, Modifier.weight(1f))
                CompactDigitKey('6', digitBg, pressedBg, colorScheme.onSurface, digitBorder, onDigit, Modifier.weight(1f))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CompactKeySpacing)
            ) {
                CompactDigitKey('1', digitBg, pressedBg, colorScheme.onSurface, digitBorder, onDigit, Modifier.weight(1f))
                CompactDigitKey('2', digitBg, pressedBg, colorScheme.onSurface, digitBorder, onDigit, Modifier.weight(1f))
                CompactDigitKey('3', digitBg, pressedBg, colorScheme.onSurface, digitBorder, onDigit, Modifier.weight(1f))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CompactKeySpacing)
            ) {
                CompactKeyButton(
                    backgroundColor = actionBg,
                    pressedBackgroundColor = pressedBg,
                    border = digitBorder,
                    description = "Apagar dígito",
                    onClick = onBackspace,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                CompactDigitKey('0', digitBg, pressedBg, colorScheme.onSurface, digitBorder, onDigit, Modifier.weight(1f))
                CompactKeyButton(
                    backgroundColor = colorScheme.primary,
                    pressedBackgroundColor = colorScheme.primary.copy(alpha = 0.80f),
                    border = null,
                    description = "Confirmar resposta",
                    onClick = onSubmit,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactDigitKey(
    digit: Char,
    backgroundColor: Color,
    pressedBackgroundColor: Color,
    contentColor: Color,
    border: BorderStroke,
    onDigit: (Char) -> Unit,
    modifier: Modifier = Modifier
) {
    CompactKeyButton(
        backgroundColor = backgroundColor,
        pressedBackgroundColor = pressedBackgroundColor,
        border = border,
        description = "Dígito $digit",
        onClick = { onDigit(digit) },
        modifier = modifier
    ) {
        Text(
            text = digit.toString(),
            style = MaterialTheme.typography.titleLarge.copy(
                fontFeatureSettings = "tnum",
                fontSize = 20.sp
            ),
            fontWeight = FontWeight.SemiBold,
            color = contentColor
        )
    }
}

@Composable
private fun CompactKeyButton(
    backgroundColor: Color,
    pressedBackgroundColor: Color,
    border: BorderStroke?,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val activeBg = if (isPressed) pressedBackgroundColor else backgroundColor
    val borderModifier = if (border != null) {
        Modifier.border(border = border, shape = CompactKeyShape)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .height(CompactKeyHeight)
            .graphicsLayer {
                val scale = if (isPressed) 0.96f else 1f
                scaleX = scale
                scaleY = scale
            }
            .clip(CompactKeyShape)
            .background(activeBg)
            .then(borderModifier)
            .semantics {
                contentDescription = description
                role = Role.Button
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun LessonDockedActionBar(
    levelNumber: Int,
    isCompleted: Boolean,
    onPracticeLevel: () -> Unit,
    onMarkCompleted: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = MathPulseTheme.colors

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = extendedColors.cardBorder)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onPracticeLevel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Treinar Nível $levelNumber Agora",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                AnimatedVisibility(
                    visible = !isCompleted,
                    enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                    exit = fadeOut(tween(160)) + shrinkVertically(tween(180))
                ) {
                    OutlinedButton(
                        onClick = onMarkCompleted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, extendedColors.cardBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Marcar como Dominada",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

private fun lessonDetailLevelAccent(levelNumber: Int): Color = when (levelNumber) {
    1, 2 -> Color(0xFF06B6D4) // Cyan: arithmetic basics
    3, 4 -> Color(0xFF3B82F6) // Blue: multiplication & division
    5, 6 -> Color(0xFF8B5CF6) // Violet: powers & roots
    7 -> Color(0xFFEC4899)    // Pink: combined expressions
    8, 9 -> Color(0xFFF97316) // Orange: calculus
    else -> Color(0xFFD97706) // Gold/Amber: master
}
