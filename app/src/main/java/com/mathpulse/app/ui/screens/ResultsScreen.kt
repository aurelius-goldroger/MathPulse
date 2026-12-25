package com.mathpulse.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathpulse.app.domain.model.DifficultyLevel
import com.mathpulse.app.domain.model.GameSessionSummary
import com.mathpulse.app.domain.model.RoundAnswerRecord
import com.mathpulse.app.ui.theme.MathPulseTheme
import java.util.Locale

private val CardShape = RoundedCornerShape(18.dp)
private val PillShape = RoundedCornerShape(50)

@Composable
fun ResultsScreen(
    summary: GameSessionSummary,
    onPlayAgain: () -> Unit,
    onNextLevel: (DifficultyLevel) -> Unit,
    onBackHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = MathPulseTheme.colors
    val colorScheme = MaterialTheme.colorScheme

    val missedRecords = remember(summary.history) {
        summary.history.filter { !it.isCorrect }
    }
    val nextLevel = remember(summary.highestLevelReached) {
        summary.highestLevelReached.nextOrNull()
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
                            text = "Revise os padrões e dicas mentais para acelerar na próxima partida",
                            style = MaterialTheme.typography.bodySmall,
                            color = extendedColors.mutedText
                        )
                    }
                }

                itemsIndexed(
                    items = missedRecords,
                    key = { index, record -> "${record.problem.id}_$index" }
                ) { _, record ->
                    MissedProblemReviewCard(record = record)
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

    val avgReactionText = if (summary.averageReactionMs <= 0L) {
        "—"
    } else {
        "${summary.averageReactionMs} ms"
    }
    val fastestSub = if (summary.fastestReactionMs > 0L) {
        "Mais rápido: ${formatReactionReadable(summary.fastestReactionMs)}"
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

@Composable
private fun MissedProblemReviewCard(record: RoundAnswerRecord) {
    val extendedColors = MathPulseTheme.colors
    val colorScheme = MaterialTheme.colorScheme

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
                    color = extendedColors.mutedText
                )
            }

            val hint = record.problem.hint
            if (!hint.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colorScheme.primary.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = hint,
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

private fun formatScoreBr(score: Int): String =
    String.format(Locale("pt", "BR"), "%,d", score)

private fun formatReactionReadable(ms: Long): String {
    return if (ms < 1000L) {
        "${ms}ms"
    } else {
        String.format(Locale.US, "%.2fs", ms / 1000f)
    }
}
