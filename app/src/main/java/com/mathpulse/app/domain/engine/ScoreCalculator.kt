package com.mathpulse.app.domain.engine

import com.mathpulse.app.domain.model.DifficultyLevel
import kotlin.math.roundToInt

/**
 * Pure scoring and survival pacing math for MathPulse sessions.
 */
object ScoreCalculator {

    private const val SUB_TIER_BONUS_STEP = 20
    private const val MAX_SPEED_BONUS_FACTOR = 0.5f
    private const val SURVIVAL_STEP_STREAK = 3
    private const val SURVIVAL_REDUCTION_PER_STEP_MS = 350L
    private const val MIN_SURVIVAL_DURATION_MS = 4_500L

    /**
     * Returns the combo score multiplier for the given consecutive answer streak.
     */
    fun multiplierForStreak(streak: Int): Float = when {
        streak >= 25 -> 3.0f
        streak >= 15 -> 2.5f
        streak >= 10 -> 2.0f
        streak >= 6 -> 1.5f
        streak >= 3 -> 1.25f
        else -> 1.0f
    }

    /**
     * Calculates points awarded for a single correct answer based on level,
     * sub-tier, combo streak, and answer speed relative to [maxTimeMs].
     */
    fun calculatePoints(
        level: DifficultyLevel,
        subTier: Int,
        streak: Int,
        reactionTimeMs: Long,
        maxTimeMs: Long
    ): Int {
        val basePoints = level.basePoints
        val subTierBonus = (subTier.coerceAtLeast(1) - 1) * SUB_TIER_BONUS_STEP
        val speedBonus = if (maxTimeMs > 0L) {
            val clampedReaction = reactionTimeMs.coerceIn(0L, maxTimeMs)
            val remainingRatio = (maxTimeMs - clampedReaction).toFloat() / maxTimeMs.toFloat()
            (basePoints * MAX_SPEED_BONUS_FACTOR * remainingRatio).roundToInt()
        } else {
            0
        }
        val multiplier = multiplierForStreak(streak)
        return ((basePoints + subTierBonus + speedBonus) * multiplier).roundToInt()
    }

    /**
     * Computes per-question duration for Survival mode.
     * Starts at [baseSeconds] * 1000ms and gently reduces by 350ms every 3 streak
     * down to a fair floor of 4,500ms.
     */
    fun survivalDurationMs(baseSeconds: Int, streak: Int): Long {
        val baseMs = baseSeconds.coerceAtLeast(1) * 1_000L
        val reductionSteps = streak.coerceAtLeast(0) / SURVIVAL_STEP_STREAK
        val adjustedMs = baseMs - (reductionSteps * SURVIVAL_REDUCTION_PER_STEP_MS)
        return adjustedMs.coerceAtLeast(MIN_SURVIVAL_DURATION_MS)
    }
}
