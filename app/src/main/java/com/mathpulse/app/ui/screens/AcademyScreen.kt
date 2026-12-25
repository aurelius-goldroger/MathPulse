package com.mathpulse.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathpulse.app.domain.academy.MentalMathAcademy
import com.mathpulse.app.domain.model.DifficultyLevel
import com.mathpulse.app.domain.model.MentalMathLesson
import com.mathpulse.app.ui.theme.MathPulseTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcademyScreen(
    initialLevelFilter: DifficultyLevel?,
    completedLessonIds: Set<String>,
    onOpenLesson: (MentalMathLesson) -> Unit,
    onPracticeLevel: (DifficultyLevel) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val allLessons = remember { MentalMathAcademy.allLessons }
    val levels = remember { DifficultyLevel.entries }

    var selectedFilter by rememberSaveable(initialLevelFilter) {
        mutableStateOf(initialLevelFilter)
    }

    val completedCount = remember(completedLessonIds, allLessons) {
        allLessons.count { it.id in completedLessonIds }
    }
    val totalCount = allLessons.size

    val filteredLessons = remember(selectedFilter) {
        val activeFilter = selectedFilter
        if (activeFilter == null) {
            MentalMathAcademy.allLessons
        } else {
            MentalMathAcademy.lessonsForLevel(activeFilter)
        }
    }

    val masteredLevels = remember(completedLessonIds, allLessons) {
        levels.filter { level ->
            val levelLessons = MentalMathAcademy.lessonsForLevel(level)
            levelLessons.isNotEmpty() && levelLessons.all { it.id in completedLessonIds }
        }.toSet()
    }

    val chipRowState = rememberLazyListState()
    LaunchedEffect(initialLevelFilter) {
        if (initialLevelFilter != null) {
            chipRowState.animateScrollToItem(index = (initialLevelFilter.ordinal + 1).coerceAtLeast(0))
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Academia Mental",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Técnicas rápidas da adição às integrais",
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.background,
                    titleContentColor = colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "mastery_progress") {
                AcademyMasteryProgressCard(
                    completedCount = completedCount,
                    totalCount = totalCount,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }

            item(key = "level_filter_strip") {
                LevelFilterStrip(
                    levels = levels,
                    selectedFilter = selectedFilter,
                    masteredLevels = masteredLevels,
                    listState = chipRowState,
                    onSelectFilter = { selectedFilter = it }
                )
            }

            item(key = "section_summary") {
                val activeFilter = selectedFilter
                val sectionCompleted = remember(filteredLessons, completedLessonIds) {
                    filteredLessons.count { it.id in completedLessonIds }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (activeFilter == null) {
                            "Todas as Técnicas"
                        } else {
                            "Nível ${activeFilter.number} • ${activeFilter.title}"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "$sectionCompleted/${filteredLessons.size} dominadas",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }

            items(
                items = filteredLessons,
                key = { it.id }
            ) { lesson ->
                AcademyLessonCard(
                    lesson = lesson,
                    isCompleted = lesson.id in completedLessonIds,
                    onClick = { onOpenLesson(lesson) },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }

            val activeFilter = selectedFilter
            if (activeFilter != null) {
                item(key = "practice_level_footer_${activeFilter.number}") {
                    PracticeLevelFooterBanner(
                        level = activeFilter,
                        onPracticeLevel = { onPracticeLevel(activeFilter) },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AcademyMasteryProgressCard(
    completedCount: Int,
    totalCount: Int,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = MathPulseTheme.colors

    val targetProgress = if (totalCount <= 0) {
        0f
    } else {
        (completedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 450),
        label = "academyMasteryProgress"
    )
    val percent = (targetProgress * 100f).toInt()
    val allMastered = totalCount > 0 && completedCount >= totalCount

    val encouragement = when {
        allMastered -> "Domínio completo! Seu repertório mental vai da soma às integrais."
        completedCount == 0 -> "Aprenda um atalho por vez e ganhe velocidade real sem decorar fórmulas."
        targetProgress >= 0.7f -> "Quase lá! Faltam poucas técnicas para concluir toda a Academia."
        targetProgress >= 0.35f -> "Ótimo progresso! Cada técnica nova corta segundos nas rodadas."
        else -> "Excelente começo! Pratique os mini-desafios para fixar cada atalho."
    }

    val containerColor = if (allMastered) {
        extendedColors.success.copy(alpha = 0.14f)
    } else {
        colorScheme.primaryContainer.copy(alpha = 0.50f)
    }
    val borderColor = if (allMastered) {
        extendedColors.success.copy(alpha = 0.42f)
    } else {
        colorScheme.primary.copy(alpha = 0.25f)
    }
    val accentTint = if (allMastered) extendedColors.success else colorScheme.primary
    val primaryTextColor = if (allMastered) colorScheme.onSurface else colorScheme.onPrimaryContainer

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(accentTint.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (allMastered) Icons.Rounded.CheckCircle else Icons.Rounded.School,
                        contentDescription = null,
                        tint = accentTint,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$completedCount / $totalCount técnicas dominadas",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            color = primaryTextColor,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = accentTint.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "$percent%",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = accentTint,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = encouragement,
                        style = MaterialTheme.typography.bodySmall,
                        color = primaryTextColor.copy(alpha = 0.82f)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = accentTint,
                trackColor = colorScheme.surface.copy(alpha = 0.65f)
            )
        }
    }
}

@Composable
private fun LevelFilterStrip(
    levels: List<DifficultyLevel>,
    selectedFilter: DifficultyLevel?,
    masteredLevels: Set<DifficultyLevel>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onSelectFilter: (DifficultyLevel?) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = MathPulseTheme.colors

    LazyRow(
        state = listState,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "filter_all") {
            val isSelected = selectedFilter == null
            FilterChip(
                selected = isSelected,
                onClick = { onSelectFilter(null) },
                label = {
                    Text(
                        text = "Todos",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = colorScheme.surface,
                    labelColor = colorScheme.onSurface,
                    selectedContainerColor = colorScheme.primary,
                    selectedLabelColor = colorScheme.onPrimary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = extendedColors.cardBorder,
                    selectedBorderColor = Color.Transparent
                )
            )
        }

        items(
            items = levels,
            key = { "filter_level_${it.number}" }
        ) { level ->
            val isSelected = selectedFilter == level
            val isLevelMastered = level in masteredLevels
            FilterChip(
                selected = isSelected,
                onClick = { onSelectFilter(level) },
                label = {
                    Text(
                        text = "N${level.number} • ${level.badge}",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                trailingIcon = if (isLevelMastered) {
                    {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Nível dominado",
                            tint = if (isSelected) colorScheme.onPrimary else extendedColors.success,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                } else {
                    null
                },
                shape = RoundedCornerShape(12.dp),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = colorScheme.surface,
                    labelColor = colorScheme.onSurface,
                    selectedContainerColor = colorScheme.primary,
                    selectedLabelColor = colorScheme.onPrimary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = extendedColors.cardBorder,
                    selectedBorderColor = Color.Transparent
                )
            )
        }
    }
}

@Composable
private fun AcademyLessonCard(
    lesson: MentalMathLesson,
    isCompleted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = MathPulseTheme.colors
    val accentColor = academyLevelAccent(lesson.level.number)

    val workedPreview = remember(lesson.workedProblem, lesson.workedAnswer, colorScheme) {
        buildAnnotatedString {
            withStyle(SpanStyle(color = colorScheme.onSurface, fontWeight = FontWeight.SemiBold)) {
                append(lesson.workedProblem)
            }
            withStyle(SpanStyle(color = colorScheme.onSurfaceVariant, fontWeight = FontWeight.Normal)) {
                append("  →  ")
            }
            withStyle(SpanStyle(color = colorScheme.primary, fontWeight = FontWeight.ExtraBold)) {
                append(lesson.workedAnswer)
            }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isCompleted) {
                extendedColors.success.copy(alpha = 0.48f)
            } else {
                extendedColors.cardBorder
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Mathematical level badge
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accentColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.30f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = lesson.level.badge,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = accentColor
                            )
                            Text(
                                text = "N${lesson.level.number}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = accentColor.copy(alpha = 0.90f)
                            )
                        }
                    }

                    // Speed gain pill
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colorScheme.primaryContainer.copy(alpha = 0.65f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = lesson.speedGainBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (isCompleted) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = extendedColors.success.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, extendedColors.success.copy(alpha = 0.40f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Técnica dominada",
                                tint = extendedColors.success,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Dominada",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = extendedColors.success
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = lesson.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface
                )
                Text(
                    text = lesson.tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Monospace/tabular worked preview pill
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = extendedColors.formulaSurface,
                border = BorderStroke(1.dp, extendedColors.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = workedPreview,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontFeatureSettings = "tnum",
                            fontSize = 14.sp
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Abrir técnica",
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PracticeLevelFooterBanner(
    level: DifficultyLevel,
    onPracticeLevel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val accentColor = academyLevelAccent(level.number)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onPracticeLevel),
        shape = RoundedCornerShape(18.dp),
        color = colorScheme.secondaryContainer.copy(alpha = 0.52f),
        border = BorderStroke(1.dp, colorScheme.secondary.copy(alpha = 0.30f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Praticar Nível ${level.number} no Treino Guiado",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSecondaryContainer
                )
                Text(
                    text = "Aplique ${level.title} sem cronômetro e com feedback passo a passo",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSecondaryContainer.copy(alpha = 0.80f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = colorScheme.secondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private fun academyLevelAccent(levelNumber: Int): Color = when (levelNumber) {
    1, 2 -> Color(0xFF06B6D4) // Cyan: arithmetic basics
    3, 4 -> Color(0xFF3B82F6) // Blue: multiplication & division
    5, 6 -> Color(0xFF8B5CF6) // Violet: powers & roots
    7 -> Color(0xFFEC4899)    // Pink: combined expressions
    8, 9 -> Color(0xFFF97316) // Orange: calculus
    else -> Color(0xFFD97706) // Gold/Amber: master (high legibility on dark & light)
}
