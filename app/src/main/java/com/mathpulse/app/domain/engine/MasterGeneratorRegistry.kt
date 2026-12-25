package com.mathpulse.app.domain.engine

import com.mathpulse.app.domain.generator.AddSubGenerator
import com.mathpulse.app.domain.generator.AdditionGenerator
import com.mathpulse.app.domain.generator.CombinedExpressionGenerator
import com.mathpulse.app.domain.generator.DefiniteIntegralGenerator
import com.mathpulse.app.domain.generator.DerivativeGenerator
import com.mathpulse.app.domain.generator.ExactDivisionGenerator
import com.mathpulse.app.domain.generator.ExponentsGenerator
import com.mathpulse.app.domain.generator.MultiplicationGenerator
import com.mathpulse.app.domain.generator.ProblemGenerator
import com.mathpulse.app.domain.generator.SquareRootsGenerator
import com.mathpulse.app.domain.model.DifficultyLevel
import com.mathpulse.app.domain.model.MathProblem
import kotlin.random.Random

/**
 * Central registry mapping each [DifficultyLevel] to its [ProblemGenerator],
 * including the adaptive weighted mix for [DifficultyLevel.LEVEL_10_MASTER].
 */
object MasterGeneratorRegistry {

    private const val MIN_SUB_TIER = 1
    private const val MAX_SUB_TIER = 5

    /**
     * Ordered array of the 9 base difficulty levels (indices 0..8 -> L1..L9)
     * used for zero-allocation weighted selection in [DifficultyLevel.LEVEL_10_MASTER].
     */
    private val baseLevels: Array<DifficultyLevel> = arrayOf(
        DifficultyLevel.LEVEL_1_ADDITION,
        DifficultyLevel.LEVEL_2_SUBTRACTION,
        DifficultyLevel.LEVEL_3_MULTIPLICATION,
        DifficultyLevel.LEVEL_4_DIVISION,
        DifficultyLevel.LEVEL_5_EXPONENTS,
        DifficultyLevel.LEVEL_6_SQUARE_ROOTS,
        DifficultyLevel.LEVEL_7_COMBINED,
        DifficultyLevel.LEVEL_8_DERIVATIVES,
        DifficultyLevel.LEVEL_9_INTEGRALS
    )

    /**
     * Cumulative weight tables (out of 100) for [DifficultyLevel.LEVEL_10_MASTER],
     * indexed by `subTier - 1` (0..4). Every level remains active across all sub-tiers,
     * while probability mass shifts progressively toward higher levels as sub-tier rises.
     *
     * Raw weights per sub-tier (L1..L9):
     * - Tier 1: [10, 12, 14, 14, 12, 12, 12,  8,  6]
     * - Tier 2: [ 6,  8, 12, 13, 14, 14, 15, 10,  8]
     * - Tier 3: [ 4,  5,  9, 11, 14, 15, 16, 14, 12]
     * - Tier 4: [ 2,  3,  6,  8, 12, 14, 18, 19, 18]
     * - Tier 5: [ 1,  2,  4,  6, 10, 12, 18, 23, 24]
     */
    private val masterCumulativeWeights: Array<IntArray> = arrayOf(
        intArrayOf(10, 22, 36, 50, 62, 74, 86, 94, 100),
        intArrayOf(6, 14, 26, 39, 53, 67, 82, 92, 100),
        intArrayOf(4, 9, 18, 29, 43, 58, 74, 88, 100),
        intArrayOf(2, 5, 11, 19, 31, 45, 63, 82, 100),
        intArrayOf(1, 3, 7, 13, 23, 35, 53, 76, 100)
    )

    private val masterGenerator = ProblemGenerator { _, subTier, random ->
        generateMasterProblem(subTier, random)
    }

    fun generatorFor(level: DifficultyLevel): ProblemGenerator = when (level) {
        DifficultyLevel.LEVEL_1_ADDITION -> AdditionGenerator
        DifficultyLevel.LEVEL_2_SUBTRACTION -> AddSubGenerator
        DifficultyLevel.LEVEL_3_MULTIPLICATION -> MultiplicationGenerator
        DifficultyLevel.LEVEL_4_DIVISION -> ExactDivisionGenerator
        DifficultyLevel.LEVEL_5_EXPONENTS -> ExponentsGenerator
        DifficultyLevel.LEVEL_6_SQUARE_ROOTS -> SquareRootsGenerator
        DifficultyLevel.LEVEL_7_COMBINED -> CombinedExpressionGenerator
        DifficultyLevel.LEVEL_8_DERIVATIVES -> DerivativeGenerator
        DifficultyLevel.LEVEL_9_INTEGRALS -> DefiniteIntegralGenerator
        DifficultyLevel.LEVEL_10_MASTER -> masterGenerator
    }

    fun generate(
        level: DifficultyLevel,
        subTier: Int,
        random: Random = Random.Default
    ): MathProblem {
        val safeSubTier = subTier.coerceIn(MIN_SUB_TIER, MAX_SUB_TIER)
        if (level == DifficultyLevel.LEVEL_10_MASTER) {
            return generateMasterProblem(safeSubTier, random)
        }
        return generatorFor(level).generate(level, safeSubTier, random)
    }

    private fun generateMasterProblem(subTier: Int, random: Random): MathProblem {
        val safeSubTier = subTier.coerceIn(MIN_SUB_TIER, MAX_SUB_TIER)
        val cumulative = masterCumulativeWeights[safeSubTier - 1]
        val totalWeight = cumulative[cumulative.lastIndex]
        val roll = random.nextInt(totalWeight)

        var selectedIndex = baseLevels.lastIndex
        for (i in cumulative.indices) {
            if (roll < cumulative[i]) {
                selectedIndex = i
                break
            }
        }

        val pickedLevel = baseLevels[selectedIndex]
        // Keep foundational arithmetic challenging when sampled inside Master mode.
        val effectiveSubTier = if (pickedLevel.number <= 4) {
            (safeSubTier + 1).coerceIn(3, MAX_SUB_TIER)
        } else {
            safeSubTier
        }

        val problem = generatorFor(pickedLevel).generate(pickedLevel, effectiveSubTier, random)
        return problem.copy(
            level = DifficultyLevel.LEVEL_10_MASTER,
            subTier = safeSubTier
        )
    }
}
