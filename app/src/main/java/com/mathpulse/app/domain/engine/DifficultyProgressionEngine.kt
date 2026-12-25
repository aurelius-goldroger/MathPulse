package com.mathpulse.app.domain.engine

import androidx.compose.runtime.Immutable
import com.mathpulse.app.domain.model.DifficultyLevel

/**
 * Result of an adaptive progression step after evaluating a player's answer or timeout.
 */
@Immutable
data class ProgressionSnapshot(
    val level: DifficultyLevel,
    val subTier: Int,
    val leveledUp: Boolean
)

/**
 * Computes smooth, gradual difficulty escalation across micro-tiers (1..5) and levels (1..10)
 * based on correctness, streak momentum, and reaction speed.
 */
class DifficultyProgressionEngine {

    fun computeNext(
        currentLevel: DifficultyLevel,
        currentSubTier: Int,
        streak: Int,
        reactionMs: Long,
        autoEscalate: Boolean,
        isCorrect: Boolean
    ): ProgressionSnapshot {
        val safeSubTier = currentSubTier.coerceIn(MIN_SUB_TIER, MAX_SUB_TIER)

        if (!isCorrect) {
            return ProgressionSnapshot(
                level = currentLevel,
                subTier = (safeSubTier - 1).coerceAtLeast(MIN_SUB_TIER),
                leveledUp = false
            )
        }

        val isFastStreak = reactionMs <= FAST_REACTION_THRESHOLD_MS && streak >= FAST_STREAK_STEP
        val shouldAdvanceSubTier = if (isFastStreak) {
            streak % FAST_STREAK_STEP == 0
        } else {
            streak >= NORMAL_STREAK_STEP && streak % NORMAL_STREAK_STEP == 0
        }

        if (!shouldAdvanceSubTier) {
            return ProgressionSnapshot(
                level = currentLevel,
                subTier = safeSubTier,
                leveledUp = false
            )
        }

        val nextSubTier = safeSubTier + 1
        if (nextSubTier > MAX_SUB_TIER) {
            val nextLevel = currentLevel.nextOrNull()
            return if (autoEscalate && nextLevel != null) {
                ProgressionSnapshot(
                    level = nextLevel,
                    subTier = MIN_SUB_TIER,
                    leveledUp = true
                )
            } else {
                ProgressionSnapshot(
                    level = currentLevel,
                    subTier = MAX_SUB_TIER,
                    leveledUp = false
                )
            }
        }

        return ProgressionSnapshot(
            level = currentLevel,
            subTier = nextSubTier,
            leveledUp = false
        )
    }

    companion object {
        const val MIN_SUB_TIER: Int = 1
        const val MAX_SUB_TIER: Int = 5
        const val FAST_REACTION_THRESHOLD_MS: Long = 3_500L
        const val FAST_STREAK_STEP: Int = 2
        const val NORMAL_STREAK_STEP: Int = 3
    }
}
