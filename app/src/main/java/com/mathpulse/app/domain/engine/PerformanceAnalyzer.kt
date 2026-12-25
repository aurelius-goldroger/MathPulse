package com.mathpulse.app.domain.engine

import androidx.compose.runtime.Immutable
import com.mathpulse.app.domain.model.DifficultyLevel
import com.mathpulse.app.domain.model.GameSessionSummary
import com.mathpulse.app.domain.model.OperationType

/**
 * Aggregated performance metrics for a single mathematical operation within a session.
 */
@Immutable
data class OperationPerformance(
    val operation: OperationType,
    val attempted: Int,
    val correct: Int,
    val avgReactionMs: Long
) {
    val accuracyPercent: Int
        get() = if (attempted <= 0) 0 else ((correct * 100f) / attempted).toInt().coerceIn(0, 100)
}

/**
 * Adaptive analytics and next-step recommendation derived from a completed game session.
 */
@Immutable
data class SessionInsight(
    val speedRank: String,
    val strongestOperation: OperationType?,
    val weakestOperation: OperationType?,
    val recommendedNextLevel: DifficultyLevel,
    val summaryMessage: String,
    val operationBreakdown: List<OperationPerformance>
)

/**
 * Pure, stateless, allocation-conscious analytics engine for MathPulse sessions.
 */
object PerformanceAnalyzer {

    private const val RANK_LIGHTNING_MAX_MS = 1_800L
    private const val RANK_LIGHTNING_MIN_ACCURACY = 90
    private const val RANK_SPRINTER_MAX_MS = 3_000L
    private const val RANK_SPRINTER_MIN_ACCURACY = 85
    private const val RANK_PRECISE_MIN_ACCURACY = 90
    private const val RANK_EVOLVING_MIN_ACCURACY = 70

    private const val ADVANCE_MIN_ACCURACY = 80
    private const val ADVANCE_MIN_CORRECT = 5

    private val BREAKDOWN_ORDER = Comparator<OperationPerformance> { a, b ->
        val byAttempts = b.attempted.compareTo(a.attempted)
        if (byAttempts != 0) byAttempts else a.operation.ordinal.compareTo(b.operation.ordinal)
    }

    /**
     * Analyzes a completed [GameSessionSummary] into per-operation metrics, speed rank,
     * strongest/weakest operations, next-level recommendation, and personalized PT-BR feedback.
     */
    fun analyze(summary: GameSessionSummary): SessionInsight {
        val breakdown = computeOperationBreakdown(summary)

        var strongest: OperationPerformance? = null
        var weakest: OperationPerformance? = null
        if (breakdown.size >= 2) {
            var best = breakdown[0]
            var worst = breakdown[0]
            for (i in 1 until breakdown.size) {
                val candidate = breakdown[i]
                if (compareStrength(candidate, best) > 0) {
                    best = candidate
                }
                if (compareStrength(candidate, worst) < 0) {
                    worst = candidate
                }
            }
            strongest = best
            weakest = worst
        }

        val speedRank = computeSpeedRank(summary)
        val recommendedNextLevel = recommendNextLevel(summary)
        val summaryMessage = buildSummaryMessage(
            summary = summary,
            strongest = strongest,
            weakest = weakest,
            recommendedNextLevel = recommendedNextLevel
        )

        return SessionInsight(
            speedRank = speedRank,
            strongestOperation = strongest?.operation,
            weakestOperation = weakest?.operation,
            recommendedNextLevel = recommendedNextLevel,
            summaryMessage = summaryMessage,
            operationBreakdown = breakdown
        )
    }

    /**
     * Formats reaction time in milliseconds into a compact, locale-independent string:
     * - `<= 0L` -> `"—"`
     * - `< 1000ms` -> two decimals in seconds (e.g. `850L` -> `"0.85s"`)
     * - `>= 1000ms` -> one decimal in seconds (e.g. `2340L` -> `"2.3s"`)
     */
    fun formatReactionTime(ms: Long): String {
        if (ms <= 0L) return "—"

        if (ms < 1_000L) {
            val hundredths = ((ms + 5L) / 10L).coerceAtLeast(1L)
            if (hundredths >= 100L) return "1.0s"
            return if (hundredths < 10L) {
                "0.0${hundredths}s"
            } else {
                "0.${hundredths}s"
            }
        }

        val tenths = (ms + 50L) / 100L
        val wholeSeconds = tenths / 10L
        val fracTenth = tenths % 10L
        return "$wholeSeconds.${fracTenth}s"
    }

    private fun computeOperationBreakdown(summary: GameSessionSummary): List<OperationPerformance> {
        val history = summary.history
        if (history.isEmpty()) return emptyList()

        val operations = OperationType.entries
        val opCount = operations.size
        val attemptedCounts = IntArray(opCount)
        val correctCounts = IntArray(opCount)
        val reactionTotals = LongArray(opCount)
        val reactionSamples = IntArray(opCount)
        var distinctOps = 0

        for (i in 0 until history.size) {
            val record = history[i]
            val idx = record.problem.operation.ordinal
            if (attemptedCounts[idx] == 0) {
                distinctOps++
            }
            attemptedCounts[idx]++
            if (record.isCorrect) {
                correctCounts[idx]++
            }
            val reactionMs = record.reactionTimeMs
            if (reactionMs > 0L) {
                reactionTotals[idx] += reactionMs
                reactionSamples[idx]++
            }
        }

        val result = ArrayList<OperationPerformance>(distinctOps)
        for (idx in 0 until opCount) {
            val attempted = attemptedCounts[idx]
            if (attempted > 0) {
                val samples = reactionSamples[idx]
                val avgMs = if (samples > 0) reactionTotals[idx] / samples else 0L
                result.add(
                    OperationPerformance(
                        operation = operations[idx],
                        attempted = attempted,
                        correct = correctCounts[idx],
                        avgReactionMs = avgMs
                    )
                )
            }
        }

        if (result.size > 1) {
            result.sortWith(BREAKDOWN_ORDER)
        }
        return result
    }

    /**
     * Deterministic strength comparator:
     * 1. Higher exact accuracy ratio (`correct / attempted`)
     * 2. Faster average reaction time (smaller positive `avgReactionMs`)
     * 3. More correct answers
     * 4. More attempts
     * 5. Lower enum ordinal (ensures strict total order when distinct operations tie)
     */
    private fun compareStrength(a: OperationPerformance, b: OperationPerformance): Int {
        val aCross = a.correct.toLong() * b.attempted.toLong()
        val bCross = b.correct.toLong() * a.attempted.toLong()
        val byAccuracy = aCross.compareTo(bCross)
        if (byAccuracy != 0) return byAccuracy

        val aMs = if (a.avgReactionMs > 0L) a.avgReactionMs else Long.MAX_VALUE
        val bMs = if (b.avgReactionMs > 0L) b.avgReactionMs else Long.MAX_VALUE
        val bySpeed = bMs.compareTo(aMs)
        if (bySpeed != 0) return bySpeed

        val byCorrect = a.correct.compareTo(b.correct)
        if (byCorrect != 0) return byCorrect

        val byAttempted = a.attempted.compareTo(b.attempted)
        if (byAttempted != 0) return byAttempted

        return b.operation.ordinal.compareTo(a.operation.ordinal)
    }

    private fun computeSpeedRank(summary: GameSessionSummary): String {
        if (summary.totalAttempted == 0 || summary.correctCount == 0) {
            return "Aquecendo 🔥"
        }

        val accuracy = summary.accuracyPercent
        val avgMs = summary.averageReactionMs

        return when {
            avgMs in 1L until RANK_LIGHTNING_MAX_MS && accuracy >= RANK_LIGHTNING_MIN_ACCURACY ->
                "Relâmpago ⚡"
            avgMs in 1L until RANK_SPRINTER_MAX_MS && accuracy >= RANK_SPRINTER_MIN_ACCURACY ->
                "Velocista 🚀"
            accuracy >= RANK_PRECISE_MIN_ACCURACY ->
                "Preciso 🎯"
            accuracy >= RANK_EVOLVING_MIN_ACCURACY ->
                "Em Evolução 📈"
            else ->
                "Aquecendo 🔥"
        }
    }

    private fun recommendNextLevel(summary: GameSessionSummary): DifficultyLevel {
        val currentLevel = summary.highestLevelReached
        return if (
            summary.accuracyPercent >= ADVANCE_MIN_ACCURACY &&
            summary.correctCount >= ADVANCE_MIN_CORRECT
        ) {
            currentLevel.nextOrNull() ?: currentLevel
        } else {
            currentLevel
        }
    }

    private fun buildSummaryMessage(
        summary: GameSessionSummary,
        strongest: OperationPerformance?,
        weakest: OperationPerformance?,
        recommendedNextLevel: DifficultyLevel
    ): String {
        if (summary.totalAttempted == 0) {
            return "Nenhuma questão respondida ainda. Faça uma rodada para aquecer o raciocínio!"
        }

        val accuracy = summary.accuracyPercent
        val currentLevel = summary.highestLevelReached
        val hasAvgTime = summary.averageReactionMs > 0L
        val formattedAvg = formatReactionTime(summary.averageReactionMs)

        if (
            currentLevel == DifficultyLevel.LEVEL_10_MASTER &&
            accuracy >= ADVANCE_MIN_ACCURACY &&
            summary.correctCount >= ADVANCE_MIN_CORRECT
        ) {
            return if (hasAvgTime) {
                "Domínio incrível no Nível ${currentLevel.number}! Média de $formattedAvg com $accuracy% de precisão."
            } else {
                "Domínio incrível no Nível ${currentLevel.number} com $accuracy% de precisão!"
            }
        }

        if (recommendedNextLevel != currentLevel) {
            return when {
                strongest != null && weakest != null && strongest.accuracyPercent > weakest.accuracyPercent -> {
                    if (hasAvgTime) {
                        "Excelente ritmo ($formattedAvg)! Destaque em ${strongest.operation.displayName}; pronto para o Nível ${recommendedNextLevel.number} (${recommendedNextLevel.title})."
                    } else {
                        "Destaque em ${strongest.operation.displayName} com $accuracy% de precisão! Pronto para o Nível ${recommendedNextLevel.number} (${recommendedNextLevel.title})."
                    }
                }
                summary.bestStreak >= 5 -> {
                    "Sequência de ${summary.bestStreak} acertos e $accuracy% de precisão! Avance para o Nível ${recommendedNextLevel.number} (${recommendedNextLevel.title})."
                }
                hasAvgTime -> {
                    "Ótima precisão de $accuracy% em $formattedAvg! Você está pronto para o Nível ${recommendedNextLevel.number} (${recommendedNextLevel.title})."
                }
                else -> {
                    "Ótima precisão de $accuracy%! Você está pronto para o Nível ${recommendedNextLevel.number} (${recommendedNextLevel.title})."
                }
            }
        }

        if (accuracy >= ADVANCE_MIN_ACCURACY && summary.correctCount < ADVANCE_MIN_CORRECT) {
            return "Boa precisão de $accuracy%! Acerte pelo menos $ADVANCE_MIN_CORRECT questões para avançar com segurança."
        }

        if (weakest != null && weakest.accuracyPercent < ADVANCE_MIN_ACCURACY) {
            return "Bom treino! Reforce ${weakest.operation.displayName} (${weakest.accuracyPercent}% de precisão) no Nível ${recommendedNextLevel.number} para ganhar ritmo."
        }

        return if (accuracy >= 60) {
            "Evolução constante com $accuracy% de precisão! Mais uma rodada no Nível ${recommendedNextLevel.number} vai consolidar sua agilidade."
        } else {
            "Aquecimento concluído! Pratique com calma no Nível ${recommendedNextLevel.number} para ganhar ritmo e precisão."
        }
    }
}
