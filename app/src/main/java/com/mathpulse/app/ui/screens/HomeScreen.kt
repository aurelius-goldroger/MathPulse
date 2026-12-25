package com.mathpulse.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathpulse.app.domain.model.DifficultyLevel
import com.mathpulse.app.domain.model.GameMode
import com.mathpulse.app.domain.model.PlayerStats
import com.mathpulse.app.domain.model.UserPreferences
import com.mathpulse.app.ui.theme.MathPulseTheme
import java.util.Locale

private val PRIMARY_HOME_MODES = listOf(
    GameMode.CHALLENGE_10S,
    GameMode.SPRINT_60S,
    GameMode.SURVIVAL,
    GameMode.PRACTICE
)

@Composable
fun HomeScreen(
    selectedMode: GameMode,
    selectedLevel: DifficultyLevel,
    stats: PlayerStats,
    preferences: UserPreferences,
    onSelectMode: (GameMode) -> Unit,
    onSelectLevel: (DifficultyLevel) -> Unit,
    onStartGame: () -> Unit,
    onOpenLevels: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    pendingMistakesCount: Int = 0,
    completedLessonsCount: Int = 0,
    totalLessonsCount: Int = 21,
    onOpenAcademy: () -> Unit = {},
    onOpenMistakes: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val scrollState = rememberScrollState()
    val bestScoreOverall = stats.highScoreByMode.values.maxOrNull() ?: 0

    Surface(
        modifier = modifier.fillMaxSize(),
        color = colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            HomeHeader(
                onOpenStats = onOpenStats,
                onOpenSettings = onOpenSettings
            )

            HeroQuickPlayCard(
                selectedMode = selectedMode,
                selectedLevel = selectedLevel,
                challengeTimerSeconds = preferences.challengeTimerSeconds,
                onStartGame = onStartGame
            )

            CompactStatsStrip(
                bestScore = bestScoreOverall,
                bestStreak = stats.allTimeBestStreak,
                avgReactionMs = stats.overallAverageReactionMs,
                onClick = onOpenStats
            )

            LearnAndGrowSection(
                completedLessonsCount = completedLessonsCount,
                totalLessonsCount = totalLessonsCount,
                pendingMistakesCount = pendingMistakesCount,
                onOpenAcademy = onOpenAcademy,
                onOpenMistakes = onOpenMistakes
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Modo de Jogo",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onBackground
                )

                val modes = PRIMARY_HOME_MODES
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GameModeCard(
                            mode = modes[0],
                            selected = selectedMode == modes[0],
                            challengeTimerSeconds = preferences.challengeTimerSeconds,
                            onClick = { onSelectMode(modes[0]) },
                            modifier = Modifier.weight(1f)
                        )
                        GameModeCard(
                            mode = modes[1],
                            selected = selectedMode == modes[1],
                            challengeTimerSeconds = preferences.challengeTimerSeconds,
                            onClick = { onSelectMode(modes[1]) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GameModeCard(
                            mode = modes[2],
                            selected = selectedMode == modes[2],
                            challengeTimerSeconds = preferences.challengeTimerSeconds,
                            onClick = { onSelectMode(modes[2]) },
                            modifier = Modifier.weight(1f)
                        )
                        GameModeCard(
                            mode = modes[3],
                            selected = selectedMode == modes[3],
                            challengeTimerSeconds = preferences.challengeTimerSeconds,
                            onClick = { onSelectMode(modes[3]) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Nível Inicial",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onBackground
                    )
                    TextButton(
                        onClick = onOpenLevels,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Ver Todos os 10 Níveis",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(end = 4.dp)
                ) {
                    items(
                        items = DifficultyLevel.entries,
                        key = { it.number }
                    ) { level ->
                        QuickLevelChip(
                            level = level,
                            selected = level == selectedLevel,
                            stars = stats.levelStats[level]?.masteryStars ?: 0,
                            onClick = { onSelectLevel(level) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun HomeHeader(
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(colorScheme.primary, colorScheme.tertiary)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = "MathPulse",
                    tint = colorScheme.onPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Column {
                Text(
                    text = "MathPulse",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = colorScheme.onBackground,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "Cálculo mental em alta velocidade",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                shape = CircleShape,
                color = colorScheme.surfaceVariant.copy(alpha = 0.7f),
                tonalElevation = 1.dp
            ) {
                IconButton(onClick = onOpenStats) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = "Estatísticas",
                        tint = colorScheme.onSurface
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = colorScheme.surfaceVariant.copy(alpha = 0.7f),
                tonalElevation = 1.dp
            ) {
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Configurações",
                        tint = colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroQuickPlayCard(
    selectedMode: GameMode,
    selectedLevel: DifficultyLevel,
    challengeTimerSeconds: Int,
    onStartGame: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val ctaLabel = when (selectedMode) {
        GameMode.CHALLENGE_10S -> "Iniciar Desafio ${challengeTimerSeconds}s"
        else -> "Iniciar ${selectedMode.title}"
    }
    val modeHint = when (selectedMode) {
        GameMode.CHALLENGE_10S -> "${challengeTimerSeconds}s por cálculo • Dificuldade progressiva"
        else -> selectedMode.description
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        colorScheme.primaryContainer,
                        colorScheme.secondaryContainer
                    )
                )
            )
            .clickable(onClick = onStartGame)
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colorScheme.primary.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = modeIcon(selectedMode),
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = selectedMode.title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onPrimaryContainer
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colorScheme.surface.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = "Nível ${selectedLevel.number} • ${selectedLevel.badge}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = selectedLevel.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = colorScheme.onPrimaryContainer
                )
                Text(
                    text = modeHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onPrimaryContainer.copy(alpha = 0.82f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = onStartGame,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                ),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 2.dp,
                    pressedElevation = 0.dp
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = ctaLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun CompactStatsStrip(
    bestScore: Int,
    bestStreak: Int,
    avgReactionMs: Long,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MiniStatMetric(
                icon = Icons.Rounded.EmojiEvents,
                value = formatCompactScore(bestScore),
                label = "Recorde",
                tint = Color(0xFFF59E0B),
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(30.dp)
                    .background(colorScheme.outlineVariant.copy(alpha = 0.6f))
            )
            MiniStatMetric(
                icon = Icons.Rounded.LocalFireDepartment,
                value = "${bestStreak}x",
                label = "Combo",
                tint = Color(0xFFEF4444),
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(30.dp)
                    .background(colorScheme.outlineVariant.copy(alpha = 0.6f))
            )
            MiniStatMetric(
                icon = Icons.Rounded.Speed,
                value = if (avgReactionMs > 0L) "${avgReactionMs}ms" else "—",
                label = "Reação",
                tint = colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MiniStatMetric(
    icon: ImageVector,
    value: String,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface,
                maxLines = 1
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LearnAndGrowSection(
    completedLessonsCount: Int,
    totalLessonsCount: Int,
    pendingMistakesCount: Int,
    onOpenAcademy: () -> Unit,
    onOpenMistakes: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = MathPulseTheme.colors
    val hasPendingMistakes = pendingMistakesCount > 0
    val allLessonsDone = totalLessonsCount > 0 && completedLessonsCount >= totalLessonsCount

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Aprender & Evoluir",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = colorScheme.onBackground
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LearningEcosystemCard(
                icon = Icons.Rounded.School,
                iconTint = colorScheme.primary,
                iconBg = colorScheme.primary.copy(alpha = 0.16f),
                title = "Academia Mental",
                subtitle = "Atalhos: soma até ∫",
                badgeText = "$completedLessonsCount/$totalLessonsCount aulas",
                badgeTint = if (allLessonsDone) extendedColors.success else colorScheme.primary,
                badgeBg = if (allLessonsDone) {
                    extendedColors.success.copy(alpha = 0.16f)
                } else {
                    colorScheme.primary.copy(alpha = 0.14f)
                },
                borderColor = colorScheme.primary.copy(alpha = 0.30f),
                onClick = onOpenAcademy,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )

            LearningEcosystemCard(
                icon = Icons.Rounded.AutoStories,
                iconTint = if (hasPendingMistakes) extendedColors.warning else extendedColors.success,
                iconBg = if (hasPendingMistakes) {
                    extendedColors.warning.copy(alpha = 0.16f)
                } else {
                    extendedColors.success.copy(alpha = 0.16f)
                },
                title = "Caderno de Erros",
                subtitle = "Aprenda com seus erros",
                badgeText = if (hasPendingMistakes) {
                    "$pendingMistakesCount para dominar"
                } else {
                    "Tudo dominado ✓"
                },
                badgeTint = if (hasPendingMistakes) extendedColors.warning else extendedColors.success,
                badgeBg = if (hasPendingMistakes) {
                    extendedColors.warning.copy(alpha = 0.18f)
                } else {
                    extendedColors.success.copy(alpha = 0.16f)
                },
                borderColor = if (hasPendingMistakes) {
                    extendedColors.warning.copy(alpha = 0.42f)
                } else {
                    extendedColors.success.copy(alpha = 0.32f)
                },
                onClick = onOpenMistakes,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun LearningEcosystemCard(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    badgeText: String,
    badgeTint: Color,
    badgeBg: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = colorScheme.surfaceVariant.copy(alpha = 0.52f),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = badgeBg,
                border = BorderStroke(1.dp, badgeTint.copy(alpha = 0.35f))
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = badgeTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun GameModeCard(
    mode: GameMode,
    selected: Boolean,
    challengeTimerSeconds: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            colorScheme.primaryContainer.copy(alpha = 0.7f)
        } else {
            colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        label = "modeCardBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            colorScheme.primary
        } else {
            colorScheme.outlineVariant.copy(alpha = 0.45f)
        },
        label = "modeCardBorder"
    )

    val displayTitle = if (mode == GameMode.CHALLENGE_10S) {
        "Desafio ${challengeTimerSeconds}s"
    } else {
        mode.title
    }
    val shortSummary = when (mode) {
        GameMode.CHALLENGE_10S -> "${challengeTimerSeconds}s/questão • Sobe nível"
        GameMode.SPRINT_60S -> "60s totais • Máximo de acertos"
        GameMode.SURVIVAL -> "3 vidas • Ritmo acelerado"
        GameMode.PRACTICE -> "Sem tempo • Dicas e passo a passo"
        GameMode.MISTAKE_REVIEW -> "Sem tempo • Revise seus erros"
    }

    Surface(
        modifier = modifier
            .height(104.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (selected) colorScheme.primary else colorScheme.surface
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = modeIcon(mode),
                        contentDescription = null,
                        tint = if (selected) colorScheme.onPrimary else colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = if (mode == GameMode.CHALLENGE_10S) "${challengeTimerSeconds}s" else mode.shortTitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) colorScheme.primary else colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = shortSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun QuickLevelChip(
    level: DifficultyLevel,
    selected: Boolean,
    stars: Int,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = if (selected) colorScheme.primary else colorScheme.surfaceVariant.copy(alpha = 0.55f),
        label = "levelChipBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colorScheme.onPrimary else colorScheme.onSurface,
        label = "levelChipFg"
    )

    Surface(
        modifier = Modifier
            .width(106.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = if (selected) null else BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "NV ${level.number}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = contentColor.copy(alpha = if (selected) 0.9f else 0.7f)
                )
                Text(
                    text = level.badge,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = contentColor
                )
            }

            Text(
                text = level.title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = buildString {
                    repeat(3) { idx -> append(if (idx < stars) "★" else "☆") }
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) {
                    Color(0xFFFDE68A)
                } else if (stars > 0) {
                    Color(0xFFF59E0B)
                } else {
                    colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                }
            )
        }
    }
}

private fun modeIcon(mode: GameMode): ImageVector = when (mode) {
    GameMode.CHALLENGE_10S -> Icons.Rounded.Bolt
    GameMode.SPRINT_60S -> Icons.Rounded.Timer
    GameMode.SURVIVAL -> Icons.Rounded.Favorite
    GameMode.PRACTICE -> Icons.Rounded.AllInclusive
    GameMode.MISTAKE_REVIEW -> Icons.Rounded.AutoStories
}

private fun formatCompactScore(score: Int): String = when {
    score >= 1_000_000 -> String.format(Locale("pt", "BR"), "%.1fM", score / 1_000_000f)
    score >= 10_000 -> String.format(Locale("pt", "BR"), "%.1fk", score / 1_000f)
    else -> score.toString()
}
