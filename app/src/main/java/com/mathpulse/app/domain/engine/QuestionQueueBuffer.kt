package com.mathpulse.app.domain.engine

import com.mathpulse.app.domain.model.DifficultyLevel
import com.mathpulse.app.domain.model.MathProblem
import kotlin.random.Random

/**
 * Ultra-low-latency lookahead queue that keeps pre-generated [MathProblem] instances warm
 * for <1ms question transitions while suppressing consecutive duplicate expressions.
 */
class QuestionQueueBuffer(
    private val registry: MasterGeneratorRegistry = MasterGeneratorRegistry,
    private val random: Random = Random.Default,
    private val capacity: Int = 4
) {
    private val targetCapacity: Int = capacity.coerceAtLeast(1)
    private val buffer = ArrayDeque<MathProblem>(targetCapacity)
    private val recentPlainTexts = ArrayDeque<String>(RECENT_HISTORY_LIMIT + 1)

    val bufferedCount: Int
        @Synchronized
        get() = buffer.size

    /**
     * Fills the lookahead buffer to [capacity] problems for the requested [level] and [subTier].
     */
    @Synchronized
    fun prime(level: DifficultyLevel, subTier: Int) {
        val safeSubTier = subTier.coerceIn(MIN_SUB_TIER, MAX_SUB_TIER)
        val head = buffer.firstOrNull()
        if (head != null && (head.level != level || head.subTier != safeSubTier)) {
            buffer.clear()
        }
        fillToCapacity(level, safeSubTier)
    }

    /**
     * Returns the next [MathProblem] for [level] and [subTier] immediately from the head of the
     * buffer when matched, or generates a fresh problem and re-primes the buffer otherwise.
     */
    @Synchronized
    fun nextProblem(level: DifficultyLevel, subTier: Int): MathProblem {
        val safeSubTier = subTier.coerceIn(MIN_SUB_TIER, MAX_SUB_TIER)
        val head = buffer.firstOrNull()

        val selected = if (head != null && head.level == level && head.subTier == safeSubTier) {
            buffer.removeFirst()
        } else {
            buffer.clear()
            generateUnique(level, safeSubTier)
        }

        fillToCapacity(level, safeSubTier)
        return selected
    }

    /**
     * Resets both the pre-generated lookahead buffer and recent duplicate-tracking history.
     */
    @Synchronized
    fun clear() {
        buffer.clear()
        recentPlainTexts.clear()
    }

    private fun fillToCapacity(level: DifficultyLevel, safeSubTier: Int) {
        while (buffer.size < targetCapacity) {
            buffer.addLast(generateUnique(level, safeSubTier))
        }
    }

    private fun generateUnique(level: DifficultyLevel, safeSubTier: Int): MathProblem {
        var candidate = registry.generate(level, safeSubTier, random)
        var retries = 0
        while (retries < MAX_DUPLICATE_RETRIES && isRecent(candidate.plainText)) {
            candidate = registry.generate(level, safeSubTier, random)
            retries++
        }
        recordRecent(candidate.plainText)
        return candidate
    }

    private fun isRecent(plainText: String): Boolean {
        for (i in 0 until recentPlainTexts.size) {
            if (recentPlainTexts[i] == plainText) {
                return true
            }
        }
        return false
    }

    private fun recordRecent(plainText: String) {
        if (recentPlainTexts.size >= RECENT_HISTORY_LIMIT) {
            recentPlainTexts.removeFirst()
        }
        recentPlainTexts.addLast(plainText)
    }

    companion object {
        private const val MIN_SUB_TIER = 1
        private const val MAX_SUB_TIER = 5
        const val RECENT_HISTORY_LIMIT: Int = 6
        const val MAX_DUPLICATE_RETRIES: Int = 8
    }
}
