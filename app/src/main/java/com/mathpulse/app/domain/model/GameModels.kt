package com.mathpulse.app.domain.model

import androidx.compose.runtime.Immutable

enum class GameMode(
    val title: String,
    val shortTitle: String,
    val description: String,
    val isTimedPerQuestion: Boolean,
    val hasTotalTimer: Boolean,
    val maxLives: Int,
    val autoEscalateLevel: Boolean,
    val supportsGuidedLearning: Boolean = false
) {
    CHALLENGE_10S(
        title = "Desafio 10s",
        shortTitle = "10s",
        description = "10s por cálculo • Dificuldade sobe com acertos",
        isTimedPerQuestion = true,
        hasTotalTimer = false,
        maxLives = 3,
        autoEscalateLevel = true,
        supportsGuidedLearning = false
    ),
    SPRINT_60S(
        title = "Sprint 60s",
        shortTitle = "60s",
        description = "Resolva o máximo possível em 60 segundos",
        isTimedPerQuestion = false,
        hasTotalTimer = true,
        maxLives = Int.MAX_VALUE,
        autoEscalateLevel = true,
        supportsGuidedLearning = false
    ),
    SURVIVAL(
        title = "Sobrevivência",
        shortTitle = "3 Vidas",
        description = "3 vidas • Tempo acelera conforme seu combo cresce",
        isTimedPerQuestion = true,
        hasTotalTimer = false,
        maxLives = 3,
        autoEscalateLevel = true,
        supportsGuidedLearning = false
    ),
    PRACTICE(
        title = "Treino Guiado",
        shortTitle = "Guiado",
        description = "Sem tempo • Dicas, passo a passo e liberdade para errar",
        isTimedPerQuestion = false,
        hasTotalTimer = false,
        maxLives = Int.MAX_VALUE,
        autoEscalateLevel = false,
        supportsGuidedLearning = true
    ),
    MISTAKE_REVIEW(
        title = "Revisão de Erros",
        shortTitle = "Erros",
        description = "Transforme seus erros passados em domínio real, sem pressa",
        isTimedPerQuestion = false,
        hasTotalTimer = false,
        maxLives = Int.MAX_VALUE,
        autoEscalateLevel = false,
        supportsGuidedLearning = true
    )
}

enum class AnswerFeedback {
    NONE,
    CORRECT,
    WRONG,
    TIMEOUT
}

enum class AppThemeMode(val label: String) {
    SYSTEM("Automático"),
    DARK("Escuro"),
    LIGHT("Claro")
}

@Immutable
data class LearningFeedbackOverlay(
    val problem: MathProblem,
    val userInput: String,
    val timedOut: Boolean = false,
    val skippedToLearn: Boolean = false,
    val strategyName: String? = null,
    val explanationSteps: List<String> = emptyList(),
    val relatedLessonId: String? = null
)

@Immutable
data class SavedMistake(
    val id: String,
    val plainText: String,
    val tokens: List<MathToken>,
    val answer: Int,
    val level: DifficultyLevel,
    val subTier: Int,
    val operation: OperationType,
    val hint: String? = null,
    val strategyName: String? = null,
    val solutionSteps: List<String> = emptyList(),
    val lastWrongInput: String = "",
    val failCount: Int = 1,
    val masteryHits: Int = 0,
    val lastSeenEpochMs: Long = 0L
) {
    val requiredMasteryHits: Int get() = if (failCount >= 2) 2 else 1

    fun toMathProblem(problemId: Long): MathProblem = MathProblem(
        id = problemId,
        level = level,
        subTier = subTier,
        operation = operation,
        tokens = tokens,
        plainText = plainText,
        answer = answer,
        hint = hint,
        allowsNegativeAnswer = answer < 0,
        strategyName = strategyName,
        solutionSteps = solutionSteps
    )
}

@Immutable
data class RoundAnswerRecord(
    val problem: MathProblem,
    val userInput: String,
    val isCorrect: Boolean,
    val timedOut: Boolean,
    val reactionTimeMs: Long,
    val pointsAwarded: Int
)

@Immutable
data class GameSessionSummary(
    val mode: GameMode,
    val startLevel: DifficultyLevel,
    val highestLevelReached: DifficultyLevel,
    val totalScore: Int,
    val isNewHighScore: Boolean,
    val correctCount: Int,
    val wrongCount: Int,
    val timeoutCount: Int,
    val bestStreak: Int,
    val averageReactionMs: Long,
    val fastestReactionMs: Long,
    val history: List<RoundAnswerRecord>
) {
    val totalAttempted: Int get() = correctCount + wrongCount + timeoutCount
    val accuracyPercent: Int
        get() = if (totalAttempted == 0) 0 else ((correctCount * 100f) / totalAttempted).toInt()
}

@Immutable
data class GameUiState(
    val isActive: Boolean = false,
    val isPaused: Boolean = false,
    val isFinished: Boolean = false,
    val mode: GameMode = GameMode.CHALLENGE_10S,
    val startLevel: DifficultyLevel = DifficultyLevel.LEVEL_1_ADDITION,
    val currentLevel: DifficultyLevel = DifficultyLevel.LEVEL_1_ADDITION,
    val currentSubTier: Int = 1,
    val currentProblem: MathProblem? = null,
    val inputText: String = "",
    val score: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val comboMultiplier: Float = 1.0f,
    val livesRemaining: Int = 3,
    val maxLives: Int = 3,
    val remainingTimeMs: Long = 10_000L,
    val totalTimeMs: Long = 10_000L,
    val questionCount: Int = 0,
    val correctCount: Int = 0,
    val lastReactionMs: Long = 0L,
    val lastPointsDelta: Int = 0,
    val feedback: AnswerFeedback = AnswerFeedback.NONE,
    val levelUpBanner: DifficultyLevel? = null,
    val summary: GameSessionSummary? = null,
    val hintRevealed: Boolean = false,
    val learningCard: LearningFeedbackOverlay? = null,
    val lastCorrectAnswerToast: String? = null,
    val mistakeReviewRemaining: Int = 0,
    val mistakeGraduatedToast: Boolean = false
) {
    val timerFraction: Float
        get() = if (totalTimeMs <= 0L) 1f else (remainingTimeMs.toFloat() / totalTimeMs.toFloat()).coerceIn(0f, 1f)
}

@Immutable
data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val autoSubmitEnabled: Boolean = true,
    val challengeTimerSeconds: Int = 10
)

@Immutable
data class LevelStats(
    val level: DifficultyLevel,
    val bestScore: Int = 0,
    val totalSolved: Int = 0,
    val totalAttempted: Int = 0,
    val bestStreak: Int = 0,
    val bestAvgReactionMs: Long = 0L
) {
    val accuracyPercent: Int
        get() = if (totalAttempted == 0) 0 else ((totalSolved * 100f) / totalAttempted).toInt()

    val masteryStars: Int
        get() = when {
            totalSolved >= 30 && accuracyPercent >= 90 -> 3
            totalSolved >= 15 && accuracyPercent >= 80 -> 2
            totalSolved >= 5 && accuracyPercent >= 65 -> 1
            else -> 0
        }
}

@Immutable
data class PlayerStats(
    val highScoreByMode: Map<GameMode, Int> = emptyMap(),
    val totalGamesPlayed: Int = 0,
    val totalProblemsSolved: Int = 0,
    val totalProblemsAttempted: Int = 0,
    val allTimeBestStreak: Int = 0,
    val overallAverageReactionMs: Long = 0L,
    val highestLevelReached: DifficultyLevel = DifficultyLevel.LEVEL_1_ADDITION,
    val levelStats: Map<DifficultyLevel, LevelStats> = emptyMap()
) {
    val overallAccuracyPercent: Int
        get() = if (totalProblemsAttempted == 0) 0
        else ((totalProblemsSolved * 100f) / totalProblemsAttempted).toInt()
}
