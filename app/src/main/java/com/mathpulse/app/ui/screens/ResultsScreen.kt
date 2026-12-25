package com.mathpulse.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathpulse.app.domain.engine.OperationPerformance
import com.mathpulse.app.domain.engine.PerformanceAnalyzer
import com.mathpulse.app.domain.engine.ProblemExplainer
import com.mathpulse.app.domain.engine.SessionInsight
import com.mathpulse.app.domain.model.DifficultyLevel
import com.mathpulse.app.domain.model.GameSessionSummary
import com.mathpulse.app.domain.model.MathProblem
import com.mathpulse.app.domain.model.OperationType
import com.mathpulse.app.domain.model.RoundAnswerRecord
import com.mathpulse.app.ui.theme.MathPulseTheme
import java.util.Locale

private val CardShape = RoundedCornerShape(18.dp)
private val PillShape = RoundedCornerShape(50)
private val PtBrLocale: Locale = Locale.forLanguageTag("pt-BR")

@Immutable
private data class NextStepLearningTarget(
    val operationLabel: String,
    val targetLevel: DifficultyLevel,
    val lessonId: String?
)

@Composable
fun ResultsScreen(
    summary: GameSessionSummary,
    onPlayAgain: () -> Unit,
    onNextLevel: (DifficultyLevel) -> Unit,
    onBackHome: () -> Unit,
    onPracticeSessionMistakes: (List<MathProblem>) -> Unit = {},
    onOpenAcademyForLevel: (DifficultyLevel) -> Unit = {},
    onOpenLesson: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val extendedColors = MathPulseTheme.colors
    val colorScheme = MaterialTheme.colorScheme

    val insight = remember(summary) {
        PerformanceAnalyzer.analyze(summary)
    }
    val missedRecords = remember(summary.history) {
        summary.history.filter { !it.isCorrect }
    }
    val uniqueMissedProblems = remember(missedRecords) {
        missedRecords.map { it.problem }.distinctBy { it.plainText }
    }
    val nextLevel = remember(summary.highestLevelReached) {
        summary.highestLevelReached.nextOrNull()
    }
    val learningTarget = remember(summary, insight, missedRecords) {
        resolveNextStepLearningTarget(
            summary = summary,
            insight = insight,
            missedRecords = missedRecords
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .statusBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero Score Card
            item(key = "hero_score") {
                ScoreHeroCard(summary = summary)
            }

            // 4 KPI Tiles (2x2)
            item(key = "kpi_grid") {
                ResultsKpiGrid(summary = summary)
            }

            // Coach & Rank Card + Per-Operation Breakdown
            item(key = "coach_insight") {
                CoachInsightCard(insight = insight)
            }

            // Smart Next-Step Learning Callout Card
            item(key = "learning_next_step") {
                SmartNextStepCard(
                    missedCount = missedRecords.size,
                    uniqueMissedProblems = uniqueMissedProblems,
                    learningTarget = learningTarget,
                    onPracticeSessionMistakes = onPracticeSessionMistakes,
                    onOpenAcademyForLevel = onOpenAcademyForLevel,
                    onOpenLesson = onOpenLesson
                )
            }

            // Missed / Timed-Out Review Section
            if (missedRecords.isNotEmpty()) {
                item(key = "review_header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    ) {
                        Text(
                            text = "Revisão de Erros (${missedRecords.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Veja a estratégia mental passo a passo para dominar cada cálculo",
                            style = MaterialTheme.typography.bodySmall,
                            color = extendedColors.mutedText
                        )
                    }
                }

                itemsIndexed(
                    items = missedRecords,
                    key = { index, record -> "${record.problem.id}_$index" }
                ) { _, record ->
                    MissedProblemReviewCard(
                        record = record,
                        onOpenLesson = onOpenLesson,
                        onOpenAcademyForLevel = onOpenAcademyForLevel
                    )
                }
            } else if (summary.correctCount > 0) {
                item(key = "perfect_card") {
                    PerfectAccuracyCard(correctCount = summary.correctCount)
                }
            }
        }

        // Bottom Docked Action Buttons
        ResultsActionFooter(
            nextLevel = nextLevel,
            onPlayAgain = onPlayAgain,
            onNextLevel = onNextLevel,
            onBackHome = onBackHome
        )
    }
}

@Composable
private fun ScoreHeroCard(summary: GameSessionSummary) {
    val extendedColors = MathPulseTheme.colors
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = extendedColors.formulaSurface,
        border = BorderStroke(
            width = if (summary.isNewHighScore) 1.5.dp else 1.dp,
            color = if (summary.isNewHighScore) extendedColors.warning.copy(alpha = 0.7f) else extendedColors.cardBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (summary.isNewHighScore) {
                Surface(
                    shape = PillShape,
                    color = extendedColors.warning.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, extendedColors.warning.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = extendedColors.warning,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Novo Recorde!",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = extendedColors.warning
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            val levelSpan = if (summary.startLevel == summary.highestLevelReached) {
                "Nível ${summary.startLevel.number} • ${summary.startLevel.title}"
            } else {
                "Nível ${summary.startLevel.number} → Nível ${summary.highestLevelReached.number}"
            }
            Text(
                text = "${summary.mode.title}  •  $levelSpan",
                style = MaterialTheme.typography.labelLarge,
                color = extendedColors.mutedText,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = formatScoreBr(summary.totalScore),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 54.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum"
                ),
                color = colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = "PONTUAÇÃO TOTAL",
                style = MaterialTheme.typography.labelSmall,
                color = extendedColors.mutedText,
                letterSpacing = 1.2.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiniCountTag(
                    label = "${summary.correctCount} acertos",
                    color = extendedColors.success
                )
                MiniCountTag(
                    label = "${summary.wrongCount} erros",
                    color = if (summary.wrongCount > 0) extendedColors.danger else extendedColors.mutedText
                )
                if (summary.timeoutCount > 0) {
                    MiniCountTag(
                        label = "${summary.timeoutCount} tempo",
                        color = extendedColors.warning
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniCountTag(
    label: String,
    color: Color
) {
    Surface(
        shape = PillShape,
        color = color.copy(alpha = 0.13f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFeatureSettings = "tnum",
                fontWeight = FontWeight.SemiBold
            ),
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun ResultsKpiGrid(summary: GameSessionSummary) {
    val extendedColors = MathPulseTheme.colors
    val colorScheme = MaterialTheme.colorScheme

    val accuracyColor = when {
        summary.totalAttempted == 0 -> extendedColors.mutedText
        summary.accuracyPercent >= 85 -> extendedColors.success
        summary.accuracyPercent >= 60 -> extendedColors.warning
        else -> extendedColors.danger
    }

    val avgReactionText = PerformanceAnalyzer.formatReactionTime(summary.averageReactionMs)
    val fastestSub = if (summary.fastestReactionMs > 0L) {
        "Mais rápido: ${PerformanceAnalyzer.formatReactionTime(summary.fastestReactionMs)}"
    } else {
        "Sem tempo registrado"
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiTile(
                title = "Precisão",
                value = "${summary.accuracyPercent}%",
                subtitle = "${summary.correctCount} de ${summary.totalAttempted}",
                valueColor = accuracyColor,
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                title = "Melhor Combo",
                value = "${summary.bestStreak}x",
                subtitle = if (summary.bestStreak >= 5) "Ritmo excelente" else "Sequência máxima",
                valueColor = if (summary.bestStreak >= 5) extendedColors.warning else colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiTile(
                title = "Tempo Médio",
                value = avgReactionText,
                subtitle = fastestSub,
                valueColor = colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                title = "Nível Máximo",
                value = "Nv. ${summary.highestLevelReached.number}",
                subtitle = summary.highestLevelReached.title,
                valueColor = colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun KpiTile(
    title: String,
    value: String,
    subtitle: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val extendedColors = MathPulseTheme.colors

    Surface(
        shape = CardShape,
        color = extendedColors.formulaSurface,
        border = BorderStroke(1.dp, extendedColors.cardBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = extendedColors.mutedText
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Bold
                ),
                color = valueColor,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = extendedColors.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoachInsightCard(insight: SessionInsight) {
    val extendedColors = MathPulseTheme.colors
    val colorScheme = MaterialTheme.colorScheme

    val rankAccent = when {
        insight.speedRank.startsWith("Relâmpago") -> colorScheme.primary
        insight.speedRank.startsWith("Velocista") -> colorScheme.secondary
        insight.speedRank.startsWith("Preciso") -> extendedColors.success
        else -> extendedColors.warning
    }

    Surface(
        shape = CardShape,
        color = extendedColors.formulaSurface,
        border = BorderStroke(1.dp, extendedColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Title + Speed Rank Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Análise do Treinador",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = PillShape,
                    color = rankAccent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, rankAccent.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = insight.speedRank,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = rankAccent,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Personalized PT-BR Summary Message
            Text(
                text = insight.summaryMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurface
            )

            // Strongest & Weakest Operation Badges
            val strongest = insight.strongestOperation
            val weakest = insight.weakestOperation
            if (strongest != null || weakest != null) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (strongest != null) {
                        InsightOperationBadge(
                            icon = Icons.Rounded.Star,
                            label = "Ponto forte: ${strongest.displayName}",
                            accentColor = extendedColors.success
                        )
                    }
                    if (weakest != null && weakest != strongest) {
                        InsightOperationBadge(
                            icon = Icons.Rounded.TrackChanges,
                            label = "Foco: ${weakest.displayName}",
                            accentColor = extendedColors.warning
                        )
                    }
                }
            }

            // Per-Operation Accuracy & Speed Breakdown
            if (insight.operationBreakdown.isNotEmpty()) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = extendedColors.cardBorder.copy(alpha = 0.75f)
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Desempenho por Operação",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = extendedColors.mutedText
                    )

                    insight.operationBreakdown.forEach { op ->
                        OperationBreakdownRow(performance = op)
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightOperationBadge(
    icon: ImageVector,
    label: String,
    accentColor: Color
) {
    Surface(
        shape = PillShape,
        color = accentColor.copy(alpha = 0.13f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OperationBreakdownRow(performance: OperationPerformance) {
    val extendedColors = MathPulseTheme.colors
    val colorScheme = MaterialTheme.colorScheme

    val accuracyColor = when {
        performance.accuracyPercent >= 85 -> extendedColors.success
        performance.accuracyPercent >= 60 -> extendedColors.warning
        else -> extendedColors.danger
    }
    val formattedAvgTime = PerformanceAnalyzer.formatReactionTime(performance.avgReactionMs)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(min = 28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colorScheme.primary.copy(alpha = 0.12f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = performance.operation.symbol,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.primary,
                        maxLines = 1
                    )
                }

                Text(
                    text = performance.operation.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "${performance.correct}/${performance.attempted}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = extendedColors.mutedText,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "${performance.accuracyPercent}%",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.Bold
                    ),
                    color = accuracyColor,
                    maxLines = 1
                )
                Text(
                    text = "•",
                    style = MaterialTheme.typography.labelSmall,
                    color = extendedColors.mutedText
                )
                Text(
                    text = formattedAvgTime,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = extendedColors.mutedText,
                    maxLines = 1
                )
            }
        }

        LinearProgressIndicator(
            progress = { (performance.accuracyPercent / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(PillShape),
            color = accuracyColor,
            trackColor = colorScheme.surfaceVariant.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun SmartNextStepCard(
    missedCount: Int,
    uniqueMissedProblems: List<MathProblem>,
    learningTarget: NextStepLearningTarget,
    onPracticeSessionMistakes: (List<MathProblem>) -> Unit,
    onOpenAcademyForLevel: (DifficultyLevel) -> Unit,
    onOpenLesson: (String) -> Unit
) {
    val extendedColors = MathPulseTheme.colors
    val colorScheme = MaterialTheme.colorScheme

    val onStudyTechniqueClick: () -> Unit = {
        val targetLessonId = learningTarget.lessonId
        if (!targetLessonId.isNullOrBlank()) {
            onOpenLesson(targetLessonId)
        } else {
            onOpenAcademyForLevel(learningTarget.targetLevel)
        }
    }

    Surface(
        shape = CardShape,
        color = extendedColors.formulaSurface,
        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.38f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.School,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = "Próximo Passo de Aprendizado",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface
                )
            }

            if (missedCount > 0 && uniqueMissedProblems.isNotEmpty()) {
                val practiceLabel = if (missedCount == 1) {
                    "Treinar o 1 Erro Agora (Sem Tempo)"
                } else {
                    "Treinar os $missedCount Erros Agora (Sem Tempo)"
                }

                FilledTonalButton(
                    onClick = { onPracticeSessionMistakes(uniqueMissedProblems) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TrackChanges,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = practiceLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdded,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(15.dp)
                    )
                    Text(
                        text = "Seus erros também foram salvos no Caderno de Erros para revisão.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extendedColors.mutedText
                    )
                }
            }

            val academyButtonLabel = "Aprender técnica rápida de ${learningTarget.operationLabel}"

            if (missedCount > 0) {
                OutlinedButton(
                    onClick = onStudyTechniqueClick,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.45f)),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                ) {
                    AcademyCtaContent(
                        label = academyButtonLabel,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                FilledTonalButton(
                    onClick = onStudyTechniqueClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    AcademyCtaContent(
                        label = academyButtonLabel,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun RowScope.AcademyCtaContent(
    label: String,
    fontWeight: FontWeight
) {
    Icon(
        imageVector = Icons.Rounded.Lightbulb,
        contentDescription = null,
        modifier = Modifier.size(18.dp)
    )
    Spacer(modifier = Modifier.width(8.dp))
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = fontWeight,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f)
    )
    Spacer(modifier = Modifier.width(6.dp))
    Icon(
        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
        contentDescription = null,
        modifier = Modifier.size(16.dp)
    )
}

@Composable
private fun MissedProblemReviewCard(
    record: RoundAnswerRecord,
    onOpenLesson: (String) -> Unit,
    onOpenAcademyForLevel: (DifficultyLevel) -> Unit
) {
    val extendedColors = MathPulseTheme.colors
    val colorScheme = MaterialTheme.colorScheme

    val explanation = remember(record.problem.id, record.problem.plainText) {
        ProblemExplainer.explain(record.problem)
    }
    val rawStrategyName: String? = explanation.strategyName
    val strategyBadgeText = rawStrategyName?.takeIf { it.isNotBlank() } ?: "Estratégia Mental"
    val explanationSteps: List<String> = explanation.steps
    val relatedLessonId: String? = explanation.relatedLessonId

    val onOpenStudyClick: () -> Unit = {
        if (!relatedLessonId.isNullOrBlank()) {
            onOpenLesson(relatedLessonId)
        } else {
            onOpenAcademyForLevel(record.problem.level)
        }
    }

    Surface(
        shape = CardShape,
        color = extendedColors.formulaSurface,
        border = BorderStroke(1.dp, extendedColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = record.problem.plainText,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.Bold
                    ),
                    color = colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = PillShape,
                    color = extendedColors.success.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, extendedColors.success.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "= ${record.problem.answer}",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Bold
                        ),
                        color = extendedColors.success,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (record.timedOut) {
                    Icon(
                        imageVector = Icons.Rounded.TimerOff,
                        contentDescription = null,
                        tint = extendedColors.warning,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Tempo esgotado",
                        style = MaterialTheme.typography.labelMedium,
                        color = extendedColors.warning,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    val userAnswer = record.userInput.ifBlank { "—" }
                    Text(
                        text = "Sua resposta: $userAnswer",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = extendedColors.danger,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = "• ${record.problem.operation.displayName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = extendedColors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (record.reactionTimeMs > 0L) {
                    Text(
                        text = "• ${PerformanceAnalyzer.formatReactionTime(record.reactionTimeMs)}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = extendedColors.mutedText,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Mental Math Strategy + Numbered Steps + Academy Lesson Action
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colorScheme.primary.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.18f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = PillShape,
                            color = colorScheme.primary.copy(alpha = 0.14f),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lightbulb,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = strategyBadgeText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Surface(
                            shape = PillShape,
                            color = colorScheme.primary.copy(alpha = 0.13f),
                            modifier = Modifier
                                .clip(PillShape)
                                .clickable(role = Role.Button, onClick = onOpenStudyClick)
                        ) {
                            Text(
                                text = "Ver aula →",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.primary,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    if (explanationSteps.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            explanationSteps.forEachIndexed { index, stepText ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(colorScheme.primary.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFeatureSettings = "tnum",
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = stepText,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = colorScheme.onSurface,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(top = 1.dp)
                                    )
                                }
                            }
                        }
                    } else if (!record.problem.hint.isNullOrBlank()) {
                        Text(
                            text = record.problem.hint,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PerfectAccuracyCard(correctCount: Int) {
    val extendedColors = MathPulseTheme.colors

    Surface(
        shape = CardShape,
        color = extendedColors.success.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, extendedColors.success.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = extendedColors.success,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Precisão Impecável!",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = extendedColors.success
                )
                Text(
                    text = "Você acertou todos os $correctCount cálculos sem nenhum erro.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ResultsActionFooter(
    nextLevel: DifficultyLevel?,
    onPlayAgain: () -> Unit,
    onNextLevel: (DifficultyLevel) -> Unit,
    onBackHome: () -> Unit
) {
    val extendedColors = MathPulseTheme.colors
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        color = colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            HorizontalDivider(thickness = 1.dp, color = extendedColors.cardBorder)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onPlayAgain,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Replay,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Jogar Novamente",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (nextLevel != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onBackHome,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, extendedColors.cardBorder),
                            modifier = Modifier
                                .weight(0.38f)
                                .height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Início",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }

                        FilledTonalButton(
                            onClick = { onNextLevel(nextLevel) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(0.62f)
                                .height(48.dp)
                        ) {
                            Text(
                                text = "Avançar para Nível ${nextLevel.number}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = onBackHome,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, extendedColors.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Início",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

private fun resolveNextStepLearningTarget(
    summary: GameSessionSummary,
    insight: SessionInsight,
    missedRecords: List<RoundAnswerRecord>
): NextStepLearningTarget {
    val weakestOp = insight.weakestOperation
    val matchingMissed = if (weakestOp != null) {
        missedRecords.firstOrNull { it.problem.operation == weakestOp }?.problem
    } else {
        missedRecords.firstOrNull()?.problem
    }
    val focusProblem = matchingMissed ?: missedRecords.firstOrNull()?.problem

    val lessonId: String? = focusProblem
        ?.takeIf { weakestOp == null || it.operation == weakestOp }
        ?.let { ProblemExplainer.explain(it).relatedLessonId }

    val targetOp: OperationType? = weakestOp
        ?: focusProblem?.operation
        ?: insight.operationBreakdown.firstOrNull()?.operation
        ?: summary.highestLevelReached.primaryOperations.firstOrNull()

    val targetLevel: DifficultyLevel = when {
        weakestOp != null -> levelForOperation(weakestOp)
        focusProblem != null -> {
            if (focusProblem.level == DifficultyLevel.LEVEL_10_MASTER) {
                levelForOperation(focusProblem.operation)
            } else {
                focusProblem.level
            }
        }
        else -> summary.highestLevelReached
    }

    return NextStepLearningTarget(
        operationLabel = targetOp?.displayName ?: targetLevel.title,
        targetLevel = targetLevel,
        lessonId = lessonId
    )
}

private fun levelForOperation(operation: OperationType): DifficultyLevel = when (operation) {
    OperationType.ADDITION -> DifficultyLevel.LEVEL_1_ADDITION
    OperationType.SUBTRACTION -> DifficultyLevel.LEVEL_2_SUBTRACTION
    OperationType.MULTIPLICATION -> DifficultyLevel.LEVEL_3_MULTIPLICATION
    OperationType.DIVISION -> DifficultyLevel.LEVEL_4_DIVISION
    OperationType.EXPONENT -> DifficultyLevel.LEVEL_5_EXPONENTS
    OperationType.SQUARE_ROOT -> DifficultyLevel.LEVEL_6_SQUARE_ROOTS
    OperationType.COMBINED -> DifficultyLevel.LEVEL_7_COMBINED
    OperationType.DERIVATIVE -> DifficultyLevel.LEVEL_8_DERIVATIVES
    OperationType.INTEGRAL -> DifficultyLevel.LEVEL_9_INTEGRALS
}

private fun formatScoreBr(score: Int): String =
    String.format(PtBrLocale, "%,d", score)
