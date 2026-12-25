package com.mathpulse.app.domain.model

import androidx.compose.runtime.Immutable

/**
 * A single numbered cognitive step in a mental math technique walkthrough.
 */
@Immutable
data class TechniqueStep(
    val title: String,
    val detail: String,
    val highlightFormula: String? = null
)

/**
 * Interactive quick-drill problem embedded inside an Academy lesson so the learner
 * practices the exact shortcut immediately without pressure.
 */
@Immutable
data class InteractiveDrillExample(
    val prompt: String,
    val answer: Int,
    val hint: String,
    val allowsNegative: Boolean = answer < 0
)

/**
 * Structured mental math lesson teaching a concrete fast-calculation technique.
 */
@Immutable
data class MentalMathLesson(
    val id: String,
    val level: DifficultyLevel,
    val operation: OperationType,
    val title: String,
    val tagline: String,
    val speedGainBadge: String,
    val whenToUse: String,
    val workedProblem: String,
    val workedAnswer: String,
    val steps: List<TechniqueStep>,
    val commonPitfall: String,
    val practiceDrills: List<InteractiveDrillExample>
)

/**
 * Persistent learning progress across the Mental Math Academy and Mistake Notebook.
 */
@Immutable
data class LearningProgress(
    val completedLessonIds: Set<String> = emptySet(),
    val totalMistakesMastered: Int = 0
)
