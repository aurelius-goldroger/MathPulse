package com.mathpulse.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathpulse.app.domain.engine.ProblemExplainer
import com.mathpulse.app.domain.model.DifficultyLevel
import com.mathpulse.app.domain.model.OperationType
import com.mathpulse.app.domain.model.SavedMistake
import com.mathpulse.app.ui.components.MathFormulaDisplay
import com.mathpulse.app.ui.theme.MathPulseTheme

private val HeroCardShape = RoundedCornerShape(22.dp)
private val MistakeCardShape = RoundedCornerShape(20.dp)
private val FormulaStageShape = RoundedCornerShape(14.dp)
private val ChipShape = RoundedCornerShape(12.dp)
private val PillShape = RoundedCornerShape(999.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MistakeNotebookScreen(
    mistakes: List<SavedMistake>,
    totalMistakesMastered: Int,
    onStartMistakeReview: () -> Unit,
    onPracticeSpecificMistake: (SavedMistake) -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenAcademyForLevel: (DifficultyLevel) -> Unit,
    onRemoveMistake: (String) -> Unit,
    onClearAll: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = MathPulseTheme.colors

    var selectedOperation by remember { mutableStateOf<OperationType?>(null) }
    var expandedIds by remember { mutableStateOf(emptySet<String>()) }
    var showClearDialog by remember { mutableStateOf(false) }

    val presentOperations = remember(mistakes) {
        buildList {
            for (op in OperationType.entries) {
                val count = mistakes.count { it.operation == op }
                if (count > 0) {
                    add(op to count)
                }
            }
        }
    }

    val activeFilter = remember(selectedOperation, presentOperations) {
        if (selectedOperation != null && presentOperations.any { it.first == selectedOperation }) {
            selectedOperation
        } else {
            null
        }
    }

    val filteredMistakes = remember(mistakes, activeFilter) {
        if (activeFilter == null) {
            mistakes
        } else {
            mistakes.filter { it.operation == activeFilter }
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
                            text = "Caderno de Erros",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Erre sem medo — transforme cada erro em domínio",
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
                actions = {
                    if (mistakes.isNotEmpty()) {
                        TextButton(
                            onClick = { showClearDialog = true },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = extendedColors.danger
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Limpar",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.background,
                    titleContentColor = colorScheme.onBackground,
                    navigationIconContentColor = colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "summary_hero") {
                MistakeSummaryHeroBanner(
                    pendingCount = mistakes.size,
                    totalMistakesMastered = totalMistakesMastered,
                    onStartMistakeReview = onStartMistakeReview
                )
            }

            if (mistakes.isEmpty()) {
                item(key = "empty_state") {
                    EmptyNotebookCard(
                        onExploreAcademy = {
                            onOpenAcademyForLevel(DifficultyLevel.LEVEL_1_ADDITION)
                        }
                    )
                }
            } else {
                item(key = "operation_filters") {
                    OperationFilterRow(
                        totalCount = mistakes.size,
                        presentOperations = presentOperations,
                        activeFilter = activeFilter,
                        onSelectFilter = { selectedOperation = it }
                    )
                }

                items(
                    items = filteredMistakes,
                    key = { it.id }
                ) { mistake ->
                    val isExpanded = mistake.id in expandedIds
                    MistakeNotebookCard(
                        mistake = mistake,
                        isExpanded = isExpanded,
                        onToggleExpand = {
                            expandedIds = if (isExpanded) {
                                expandedIds - mistake.id
                            } else {
                                expandedIds + mistake.id
                            }
                        },
                        onPracticeSpecificMistake = { onPracticeSpecificMistake(mistake) },
                        onOpenLesson = onOpenLesson,
                        onOpenAcademyForLevel = onOpenAcademyForLevel,
                        onRemove = {
                            expandedIds = expandedIds - mistake.id
                            onRemoveMistake(mistake.id)
                        }
                    )
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }

    if (showClearDialog) {
        val pendingMessage = if (mistakes.size == 1) {
            "O erro pendente será removido do caderno."
        } else {
            "Os ${mistakes.size} erros pendentes serão removidos do caderno."
        }
        val masteredMessage = if (totalMistakesMastered == 1) {
            "1 erro dominado"
        } else {
            "$totalMistakesMastered erros dominados"
        }

        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = colorScheme.surface,
            title = {
                Text(
                    text = "Limpar Caderno de Erros?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "$pendingMessage Seu histórico de $masteredMessage continuará salvo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        expandedIds = emptySet()
                        selectedOperation = null
                        onClearAll()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = extendedColors.danger
                    )
                ) {
                    Text(
                        text = "Limpar",
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(text = "Cancelar")
                }
            }
        )
    }
}

@Composable
private fun MistakeSummaryHeroBanner(
    pendingCount: Int,
    totalMistakesMastered: Int,
    onStartMistakeReview: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = MathPulseTheme.colors

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = HeroCardShape,
        color = colorScheme.surface,
        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            colorScheme.primaryContainer.copy(alpha = 0.42f),
                            colorScheme.secondaryContainer.copy(alpha = 0.24f)
                        )
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroCounterTile(
                    icon = Icons.Rounded.Refresh,
                    iconTint = if (pendingCount > 0) extendedColors.warning else extendedColors.success,
                    count = pendingCount,
                    label = "pendentes",
                    accentBorderColor = if (pendingCount > 0) {
                        extendedColors.warning.copy(alpha = 0.35f)
                    } else {
                        extendedColors.success.copy(alpha = 0.35f)
                    },
                    modifier = Modifier.weight(1f)
                )
                HeroCounterTile(
                    icon = Icons.Rounded.CheckCircle,
                    iconTint = extendedColors.success,
                    count = totalMistakesMastered,
                    label = "dominados",
                    accentBorderColor = extendedColors.success.copy(alpha = 0.35f),
                    modifier = Modifier.weight(1f)
                )
            }

            if (pendingCount > 0) {
                Button(
                    onClick = onStartMistakeReview,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.primary,
                        contentColor = colorScheme.onPrimary
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 1.dp,
                        pressedElevation = 0.dp
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Treinar Meus Erros (Sem Tempo)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Acerte um erro 1× (ou 2× se repetido) na revisão para dominá-lo!",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HeroCounterTile(
    icon: ImageVector,
    iconTint: Color,
    count: Int,
    label: String,
    accentBorderColor: Color,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val counterText = remember(count, label, colorScheme.onSurface, colorScheme.onSurfaceVariant) {
        buildAnnotatedString {
            withStyle(
                SpanStyle(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colorScheme.onSurface
                )
            ) {
                append(count.toString())
            }
            append(" ")
            withStyle(
                SpanStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurfaceVariant
                )
            ) {
                append(label)
            }
        }
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(15.dp),
        color = colorScheme.surface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, accentBorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = counterText,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OperationFilterRow(
    totalCount: Int,
    presentOperations: List<Pair<OperationType, Int>>,
    activeFilter: OperationType?,
    onSelectFilter: (OperationType?) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = MathPulseTheme.colors

    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 2.dp)
    ) {
        item(key = "filter_all") {
            val selected = activeFilter == null
            FilterChip(
                selected = selected,
                onClick = { onSelectFilter(null) },
                label = {
                    Text(
                        text = "Todos ($totalCount)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                shape = ChipShape,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = colorScheme.surface,
                    labelColor = colorScheme.onSurfaceVariant,
                    selectedContainerColor = colorScheme.primary,
                    selectedLabelColor = colorScheme.onPrimary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = extendedColors.cardBorder,
                    selectedBorderColor = colorScheme.primary
                )
            )
        }

        items(
            items = presentOperations,
            key = { it.first.name }
        ) { (operation, count) ->
            val selected = activeFilter == operation
            FilterChip(
                selected = selected,
                onClick = { onSelectFilter(if (selected) null else operation) },
                label = {
                    Text(
                        text = "${operation.symbol} ${operation.displayName} ($count)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                shape = ChipShape,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = colorScheme.surface,
                    labelColor = colorScheme.onSurfaceVariant,
                    selectedContainerColor = colorScheme.primary,
                    selectedLabelColor = colorScheme.onPrimary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = extendedColors.cardBorder,
                    selectedBorderColor = colorScheme.primary
                )
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MistakeNotebookCard(
    mistake: SavedMistake,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onPracticeSpecificMistake: () -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenAcademyForLevel: (DifficultyLevel) -> Unit,
    onRemove: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = MathPulseTheme.colors

    val levelBadgeContainer = when {
        mistake.level.number <= 4 -> colorScheme.primaryContainer.copy(alpha = 0.7f)
        mistake.level.number <= 7 -> colorScheme.secondaryContainer.copy(alpha = 0.7f)
        else -> colorScheme.tertiaryContainer.copy(alpha = 0.7f)
    }
    val levelBadgeContent = when {
        mistake.level.number <= 4 -> colorScheme.onPrimaryContainer
        mistake.level.number <= 7 -> colorScheme.onSecondaryContainer
        else -> colorScheme.onTertiaryContainer
    }

    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "expandChevron"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MistakeCardShape,
        color = colorScheme.surface,
        border = BorderStroke(1.dp, extendedColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Meta Row + Compact Dismiss Action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MetaBadgePill(
                        text = "N${mistake.level.number} • ${mistake.operation.displayName}",
                        containerColor = levelBadgeContainer,
                        contentColor = levelBadgeContent
                    )

                    val hasProgress = mistake.masteryHits > 0
                    MetaBadgePill(
                        text = "${mistake.masteryHits}/${mistake.requiredMasteryHits} para dominar",
                        containerColor = if (hasProgress) {
                            extendedColors.success.copy(alpha = 0.14f)
                        } else {
                            colorScheme.surfaceVariant.copy(alpha = 0.75f)
                        },
                        contentColor = if (hasProgress) {
                            extendedColors.success
                        } else {
                            colorScheme.onSurfaceVariant
                        },
                        borderColor = if (hasProgress) {
                            extendedColors.success.copy(alpha = 0.35f)
                        } else {
                            null
                        }
                    )

                    if (mistake.failCount >= 2) {
                        MetaBadgePill(
                            text = "${mistake.failCount}×",
                            containerColor = extendedColors.danger.copy(alpha = 0.14f),
                            contentColor = extendedColors.danger,
                            borderColor = extendedColors.danger.copy(alpha = 0.35f)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dispensar erro do caderno",
                        tint = extendedColors.mutedText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Native Formula Display Stage
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = FormulaStageShape,
                color = extendedColors.formulaSurface,
                border = BorderStroke(1.dp, extendedColors.cardBorder.copy(alpha = 0.65f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (mistake.tokens.isNotEmpty()) {
                        MathFormulaDisplay(
                            tokens = mistake.tokens,
                            fontSizeSp = 28f,
                            color = colorScheme.onSurface
                        )
                    } else {
                        Text(
                            text = mistake.plainText,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }

            // Answer Comparison Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isTimeout = mistake.lastWrongInput.isBlank()
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (isTimeout) {
                        Icon(
                            imageVector = Icons.Rounded.TimerOff,
                            contentDescription = null,
                            tint = extendedColors.warning,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = "Seu último: ${mistake.lastWrongInput.ifBlank { "Tempo esgotado" }}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isTimeout) extendedColors.warning else extendedColors.danger,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Surface(
                    shape = PillShape,
                    color = extendedColors.success.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, extendedColors.success.copy(alpha = 0.42f))
                ) {
                    Text(
                        text = "Correta: ${mistake.answer}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = extendedColors.success,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = extendedColors.cardBorder.copy(alpha = 0.6f)
            )

            // Expandable Step-by-Step Trigger
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Psychology,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Ver passo a passo mental",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.primary
                    )
                }

                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = if (isExpanded) "Recolher explicação" else "Expandir explicação",
                    tint = colorScheme.primary,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(chevronRotation)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(180)),
                exit = shrinkVertically(animationSpec = tween(200)) + fadeOut(animationSpec = tween(140))
            ) {
                ExpandedMentalWalkthrough(
                    mistake = mistake,
                    onPracticeSpecificMistake = onPracticeSpecificMistake,
                    onOpenLesson = onOpenLesson,
                    onOpenAcademyForLevel = onOpenAcademyForLevel
                )
            }
        }
    }
}

@Composable
private fun ExpandedMentalWalkthrough(
    mistake: SavedMistake,
    onPracticeSpecificMistake: () -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenAcademyForLevel: (DifficultyLevel) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = MathPulseTheme.colors

    val explanation = remember(mistake.id) {
        ProblemExplainer.explain(mistake.toMathProblem(0L))
    }
    val strategyName = explanation.strategyName.orEmpty()
    val steps = explanation.steps

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.primary.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.18f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (strategyName.isNotBlank()) {
                Surface(
                    shape = PillShape,
                    color = colorScheme.primaryContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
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
                            text = strategyName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            if (steps.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    steps.forEachIndexed { index, step ->
                        NumberedStepRow(
                            stepNumber = index + 1,
                            stepText = step
                        )
                    }
                }
            } else if (!mistake.hint.isNullOrBlank()) {
                NumberedStepRow(
                    stepNumber = 1,
                    stepText = mistake.hint
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onPracticeSpecificMistake,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Replay,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Praticar este",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = {
                        val lessonId = explanation.relatedLessonId?.takeIf { it.isNotBlank() }
                        if (lessonId != null) {
                            onOpenLesson(lessonId)
                        } else {
                            onOpenAcademyForLevel(mistake.level)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, extendedColors.cardBorder),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.School,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Estudar técnica",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun NumberedStepRow(
    stepNumber: Int,
    stepText: String
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(colorScheme.primary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stepNumber.toString(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = colorScheme.primary
            )
        }
        Text(
            text = stepText,
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MetaBadgePill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color? = null
) {
    Surface(
        shape = PillShape,
        color = containerColor,
        border = borderColor?.let { BorderStroke(1.dp, it) }
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun EmptyNotebookCard(
    onExploreAcademy: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = MathPulseTheme.colors

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colorScheme.surface,
        border = BorderStroke(1.dp, extendedColors.success.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(extendedColors.success.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = extendedColors.success,
                    modifier = Modifier.size(38.dp)
                )
            }

            Text(
                text = "Caderno de Erros Limpo!",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Nenhum erro pendente. Continue desafiando níveis mais altos ou explore novas técnicas na Academia Mental.",
                style = MaterialTheme.typography.bodyMedium,
                color = extendedColors.mutedText,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onExploreAcademy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.School,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Explorar Academia Mental",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
