package com.mathpulse.app.domain.generator

import com.mathpulse.app.domain.model.DifficultyLevel
import com.mathpulse.app.domain.model.MathProblem
import com.mathpulse.app.domain.model.MathToken
import com.mathpulse.app.domain.model.OperationType
import kotlin.math.abs
import kotlin.random.Random

/**
 * Level 8 — Derivação Simples.
 * Generates human-solvable polynomial derivatives with guaranteed exact integer answers
 * that scale smoothly across micro-difficulty sub-tiers 1..5.
 */
object DerivativeGenerator : ProblemGenerator {

    private val subTier3Points = intArrayOf(0, 1, 1, 2, 2, 2, 3, 3, 4)
    private val subTier5Points = intArrayOf(-2, -1, 1, 2, 3)
    private val quarticPoints = intArrayOf(-2, -1, 1, 2)

    override fun generate(level: DifficultyLevel, subTier: Int, random: Random): MathProblem {
        val tier = subTier.coerceIn(1, 5)
        return when (tier) {
            1 -> generateSubTier1(level, tier, random)
            2 -> generateSubTier2(level, tier, random)
            3 -> generateSubTier3(level, tier, random)
            4 -> generateSubTier4(level, tier, random)
            else -> generateSubTier5(level, tier, random)
        }
    }

    /**
     * Sub-tier 1: Derivative of linear `ax + c` (answer = a) or constant `c` (answer = 0).
     */
    private fun generateSubTier1(
        level: DifficultyLevel,
        tier: Int,
        random: Random
    ): MathProblem {
        // ~20% constant function, ~80% linear function
        if (random.nextInt(5) == 0) {
            val c = random.nextInt(2, 26)
            val terms = listOf(c to 0)
            return buildDerivativeProblem(
                level = level,
                tier = tier,
                exprTerms = terms,
                derivTerms = listOf(0 to 0),
                evaluateAt = null,
                answer = 0,
                hint = "Derivada de constante é sempre 0"
            )
        }

        val a = random.nextInt(1, 16)
        val c = when (random.nextInt(10)) {
            0 -> 0
            in 1..5 -> random.nextInt(1, 13)
            else -> -random.nextInt(1, 13)
        }
        val terms = listOf(a to 1, c to 0)
        val hint = if (c == 0) {
            "f'(x) = $a"
        } else {
            "f'(x) = $a (constante zera)"
        }
        return buildDerivativeProblem(
            level = level,
            tier = tier,
            exprTerms = terms,
            derivTerms = listOf(a to 0),
            evaluateAt = null,
            answer = a,
            hint = hint
        )
    }

    /**
     * Sub-tier 2: Derivative of `ax²` evaluated at `x = p` (p in 1..5, a in 1..6).
     */
    private fun generateSubTier2(
        level: DifficultyLevel,
        tier: Int,
        random: Random
    ): MathProblem {
        val a = random.nextInt(1, 7)
        val p = random.nextInt(1, 6)
        val answer = 2 * a * p
        return buildDerivativeProblem(
            level = level,
            tier = tier,
            exprTerms = listOf(a to 2),
            derivTerms = listOf(2 * a to 1),
            evaluateAt = p,
            answer = answer
        )
    }

    /**
     * Sub-tier 3: Derivative of `ax² + bx + c` evaluated at `x = p` (p in 0..4).
     */
    private fun generateSubTier3(
        level: DifficultyLevel,
        tier: Int,
        random: Random
    ): MathProblem {
        val a = random.nextInt(1, 5)
        val p = subTier3Points[random.nextInt(subTier3Points.size)]
        var b = randomNonZeroInt(random, -7, 7)
        if (2 * a * p + b < 0) {
            b = abs(b)
        }
        val c = if (random.nextInt(4) == 0) 0 else randomNonZeroInt(random, -9, 9)
        val answer = 2 * a * p + b
        return buildDerivativeProblem(
            level = level,
            tier = tier,
            exprTerms = listOf(a to 2, b to 1, c to 0),
            derivTerms = listOf(2 * a to 1, b to 0),
            evaluateAt = p,
            answer = answer
        )
    }

    /**
     * Sub-tier 4: Derivative of `ax³` or `ax³ + bx` evaluated at `x = p` (p in 1..3, a in 1..4).
     */
    private fun generateSubTier4(
        level: DifficultyLevel,
        tier: Int,
        random: Random
    ): MathProblem {
        val p = random.nextInt(1, 4)
        val maxA = if (p == 3) 2 else 4
        val a = random.nextInt(1, maxA + 1)
        val includeLinear = random.nextInt(3) != 0
        var b = if (includeLinear) randomNonZeroInt(random, -6, 6) else 0
        if (3 * a * p * p + b < 0) {
            b = abs(b)
        }
        val c = if (random.nextInt(3) == 0) randomNonZeroInt(random, -5, 5) else 0
        val answer = 3 * a * p * p + b
        return buildDerivativeProblem(
            level = level,
            tier = tier,
            exprTerms = listOf(a to 3, b to 1, c to 0),
            derivTerms = listOf(3 * a to 2, b to 0),
            evaluateAt = p,
            answer = answer
        )
    }

    /**
     * Sub-tier 5: Derivative of `ax³ + bx² + cx` at `x = p` (p in -2..3, may be negative)
     * or quartic `ax⁴` / `x⁴ + bx` at small `x = p`.
     */
    private fun generateSubTier5(
        level: DifficultyLevel,
        tier: Int,
        random: Random
    ): MathProblem {
        // ~25% quartic (`x⁴` or `x⁴ + bx`), ~75% full cubic `ax³ + bx² + cx`
        if (random.nextInt(4) == 0) {
            val p = quarticPoints[random.nextInt(quarticPoints.size)]
            val includeLinear = random.nextBoolean()
            val a = if (!includeLinear && abs(p) == 1) random.nextInt(1, 4) else 1
            val b = if (includeLinear) randomNonZeroInt(random, -5, 5) else 0
            val answer = 4 * a * p * p * p + b
            return buildDerivativeProblem(
                level = level,
                tier = tier,
                exprTerms = listOf(a to 4, b to 1),
                derivTerms = listOf(4 * a to 3, b to 0),
                evaluateAt = p,
                answer = answer
            )
        }

        val p = subTier5Points[random.nextInt(subTier5Points.size)]
        val a = if (p == 3) 1 else random.nextInt(1, 3)
        val b = randomNonZeroInt(random, -4, 4)
        val c = randomNonZeroInt(random, -5, 5)
        val answer = 3 * a * p * p + 2 * b * p + c
        return buildDerivativeProblem(
            level = level,
            tier = tier,
            exprTerms = listOf(a to 3, b to 2, c to 1),
            derivTerms = listOf(3 * a to 2, 2 * b to 1, c to 0),
            evaluateAt = p,
            answer = answer
        )
    }

    private fun buildDerivativeProblem(
        level: DifficultyLevel,
        tier: Int,
        exprTerms: List<Pair<Int, Int>>,
        derivTerms: List<Pair<Int, Int>>,
        evaluateAt: Int?,
        answer: Int,
        hint: String? = null
    ): MathProblem {
        val exprTokens = buildPolynomialTokens(exprTerms)
        val exprPlain = formatPolynomialPlain(exprTerms)
        val plainText = if (evaluateAt == null) {
            "d/dx ($exprPlain)"
        } else {
            "d/dx ($exprPlain) em x = ${formatSignedInt(evaluateAt)}"
        }
        val resolvedHint = hint ?: run {
            val derivPlain = formatPolynomialPlain(derivTerms)
            if (evaluateAt == null) {
                "f'(x) = $derivPlain"
            } else {
                "f'(x) = $derivPlain → f'(${formatSignedInt(evaluateAt)}) = ${formatSignedInt(answer)}"
            }
        }
        return MathProblem(
            id = ProblemIdGenerator.nextId(),
            level = level,
            subTier = tier,
            operation = OperationType.DERIVATIVE,
            tokens = listOf(
                MathToken.Derivative(
                    expressionTokens = exprTokens,
                    evaluateAt = evaluateAt
                )
            ),
            plainText = plainText,
            answer = answer,
            hint = resolvedHint,
            allowsNegativeAnswer = answer < 0
        )
    }
}

/**
 * Level 9 — Integração Simples.
 * Every integral is constructed directly from an exact integer-coefficient antiderivative
 * F(x) = a4·x⁴ + a3·x³ + a2·x² + a1·x, guaranteeing exact integer results solvable mentally.
 */
object DefiniteIntegralGenerator : ProblemGenerator {

    private val quarticLowerBounds = intArrayOf(-1, 0, 1)

    override fun generate(level: DifficultyLevel, subTier: Int, random: Random): MathProblem {
        val tier = subTier.coerceIn(1, 5)
        return when (tier) {
            1 -> generateSubTier1(level, tier, random)
            2 -> generateSubTier2(level, tier, random)
            3 -> generateSubTier3(level, tier, random)
            4 -> generateSubTier4(level, tier, random)
            else -> generateSubTier5(level, tier, random)
        }
    }

    /**
     * Sub-tier 1: Constant function `∫[a..b] k dx = k · (b − a)`.
     */
    private fun generateSubTier1(
        level: DifficultyLevel,
        tier: Int,
        random: Random
    ): MathProblem {
        val lower = random.nextInt(0, 4)
        val upper = random.nextInt(lower + 1, lower + 6)
        val k = random.nextInt(2, 10)
        return buildIntegralProblem(
            level = level,
            tier = tier,
            lower = lower,
            upper = upper,
            a4 = 0,
            a3 = 0,
            a2 = 0,
            a1 = k
        )
    }

    /**
     * Sub-tier 2: Linear `∫[0..b] 2k·x dx = k·b²`.
     */
    private fun generateSubTier2(
        level: DifficultyLevel,
        tier: Int,
        random: Random
    ): MathProblem {
        val k = random.nextInt(1, 5)
        val upper = random.nextInt(1, 6)
        return buildIntegralProblem(
            level = level,
            tier = tier,
            lower = 0,
            upper = upper,
            a4 = 0,
            a3 = 0,
            a2 = k,
            a1 = 0
        )
    }

    /**
     * Sub-tier 3: Non-zero lower bound `∫[a..b] 2k·x dx` OR `∫[0..b] (2k·x + c) dx`.
     */
    private fun generateSubTier3(
        level: DifficultyLevel,
        tier: Int,
        random: Random
    ): MathProblem {
        if (random.nextBoolean()) {
            val lower = random.nextInt(1, 4)
            val upper = random.nextInt(lower + 1, 6)
            val k = random.nextInt(1, 4)
            return buildIntegralProblem(
                level = level,
                tier = tier,
                lower = lower,
                upper = upper,
                a4 = 0,
                a3 = 0,
                a2 = k,
                a1 = 0
            )
        }

        val k = random.nextInt(1, 4)
        val upper = random.nextInt(1, 5)
        var c = randomNonZeroInt(random, -5, 6)
        if (k * upper * upper + c * upper < 0) {
            c = abs(c)
        }
        return buildIntegralProblem(
            level = level,
            tier = tier,
            lower = 0,
            upper = upper,
            a4 = 0,
            a3 = 0,
            a2 = k,
            a1 = c
        )
    }

    /**
     * Sub-tier 4: Quadratic `∫[a..b] 3k·x² dx = k·(b³ − a³)`.
     */
    private fun generateSubTier4(
        level: DifficultyLevel,
        tier: Int,
        random: Random
    ): MathProblem {
        val lower = random.nextInt(0, 3)
        val upper = random.nextInt(lower + 1, 4)
        val k = random.nextInt(1, 4)
        return buildIntegralProblem(
            level = level,
            tier = tier,
            lower = lower,
            upper = upper,
            a4 = 0,
            a3 = k,
            a2 = 0,
            a1 = 0
        )
    }

    /**
     * Sub-tier 5: Combined `∫[0..b] (3k·x² + 2m·x + c) dx`, cubic `∫[a..b] 4k·x³ dx`,
     * or negative lower bound integrals `∫[-1..2] 2x dx`, keeping arithmetic fast (< 100).
     */
    private fun generateSubTier5(
        level: DifficultyLevel,
        tier: Int,
        random: Random
    ): MathProblem {
        return when (random.nextInt(4)) {
            0 -> {
                // Quartic antiderivative: ∫[a..b] 4k·x³ dx = k·(b⁴ − a⁴)
                val lower = quarticLowerBounds[random.nextInt(quarticLowerBounds.size)]
                val upper = if (lower == -1 && random.nextBoolean()) 1 else 2
                val k = random.nextInt(1, 3)
                buildIntegralProblem(
                    level = level,
                    tier = tier,
                    lower = lower,
                    upper = upper,
                    a4 = k,
                    a3 = 0,
                    a2 = 0,
                    a1 = 0
                )
            }
            1 -> {
                // Negative lower bound: ∫[a..b] (2k·x + c) dx or ∫[-1..b] 3k·x² dx
                if (random.nextInt(3) == 0) {
                    val lower = -1
                    val upper = random.nextInt(1, 3)
                    val k = random.nextInt(1, 3)
                    buildIntegralProblem(
                        level = level,
                        tier = tier,
                        lower = lower,
                        upper = upper,
                        a4 = 0,
                        a3 = k,
                        a2 = 0,
                        a1 = 0
                    )
                } else {
                    val lower = if (random.nextBoolean()) -1 else -2
                    val upper = random.nextInt(1, 4)
                    val k = random.nextInt(1, 4)
                    val c = if (random.nextBoolean()) 0 else randomNonZeroInt(random, -3, 3)
                    buildIntegralProblem(
                        level = level,
                        tier = tier,
                        lower = lower,
                        upper = upper,
                        a4 = 0,
                        a3 = 0,
                        a2 = k,
                        a1 = c
                    )
                }
            }
            else -> {
                // Combined polynomial: ∫[0..b] (3k·x² + 2m·x + c) dx
                val upper = random.nextInt(1, 4)
                val k = if (upper == 3) 1 else random.nextInt(1, 3)
                val m = randomNonZeroInt(random, -3, 3)
                val c = if (random.nextInt(3) == 0) 0 else randomNonZeroInt(random, -4, 4)
                buildIntegralProblem(
                    level = level,
                    tier = tier,
                    lower = 0,
                    upper = upper,
                    a4 = 0,
                    a3 = k,
                    a2 = m,
                    a1 = c
                )
            }
        }
    }

    private fun buildIntegralProblem(
        level: DifficultyLevel,
        tier: Int,
        lower: Int,
        upper: Int,
        a4: Int,
        a3: Int,
        a2: Int,
        a1: Int
    ): MathProblem {
        val integrandTerms = listOf(
            (4 * a4) to 3,
            (3 * a3) to 2,
            (2 * a2) to 1,
            a1 to 0
        )
        val antiderivTerms = listOf(
            a4 to 4,
            a3 to 3,
            a2 to 2,
            a1 to 1
        )

        val fb = evalAntiderivative(a4, a3, a2, a1, upper)
        val fa = evalAntiderivative(a4, a3, a2, a1, lower)
        val answer = fb - fa

        val integrandTokens = buildPolynomialTokens(integrandTerms)
        val integrandPlain = formatPolynomialPlain(integrandTerms)
        val nonZeroTermCount = integrandTerms.count { it.first != 0 }
        val formattedIntegrand = if (nonZeroTermCount > 1) "($integrandPlain)" else integrandPlain
        val boundsSuffix = "${toSubscript(lower)}${toSuperscript(upper)}"
        val plainText = "∫$boundsSuffix $formattedIntegrand dx"

        val antiderivPlain = formatPolynomialPlain(antiderivTerms)
        val hint = "[$antiderivPlain]$boundsSuffix = ${formatDifference(fb, fa, answer)}"

        return MathProblem(
            id = ProblemIdGenerator.nextId(),
            level = level,
            subTier = tier,
            operation = OperationType.INTEGRAL,
            tokens = listOf(
                MathToken.DefiniteIntegral(
                    lowerBound = lower,
                    upperBound = upper,
                    integrandTokens = integrandTokens,
                    variable = "x"
                )
            ),
            plainText = plainText,
            answer = answer,
            hint = hint,
            allowsNegativeAnswer = answer < 0
        )
    }

    private fun evalAntiderivative(a4: Int, a3: Int, a2: Int, a1: Int, x: Int): Int {
        val x2 = x * x
        val x3 = x2 * x
        val x4 = x2 * x2
        return a4 * x4 + a3 * x3 + a2 * x2 + a1 * x
    }
}

private const val MINUS_SIGN = "−"

private fun randomNonZeroInt(random: Random, min: Int, max: Int): Int {
    val raw = random.nextInt(min, max)
    return if (raw >= 0) raw + 1 else raw
}

/**
 * Converts polynomial `(coefficient, power)` pairs into clean, idiomatic [MathToken]s.
 * Omits zero terms, omits unit variable coefficients (`1x` → `x`), and never emits `+ −`.
 */
private fun buildPolynomialTokens(terms: List<Pair<Int, Int>>): List<MathToken> {
    var hasEmitted = false
    return buildList(terms.size * 2) {
        for ((coeff, power) in terms) {
            if (coeff == 0) continue
            val isNeg = coeff < 0
            val mag = abs(coeff)

            if (!hasEmitted) {
                hasEmitted = true
                when (power) {
                    0 -> add(MathToken.Text(if (isNeg) "$MINUS_SIGN$mag" else mag.toString()))
                    1 -> {
                        val prefix = if (isNeg) MINUS_SIGN else ""
                        val value = if (mag == 1) "${prefix}x" else "${prefix}${mag}x"
                        add(MathToken.Text(value))
                    }
                    else -> {
                        if (isNeg) {
                            add(MathToken.Text(if (mag == 1) MINUS_SIGN else "$MINUS_SIGN$mag"))
                        } else if (mag > 1) {
                            add(MathToken.Text(mag.toString()))
                        }
                        add(MathToken.Power("x", power.toString()))
                    }
                }
            } else {
                add(MathToken.Operator(if (isNeg) MINUS_SIGN else "+"))
                when (power) {
                    0 -> add(MathToken.Text(mag.toString()))
                    1 -> add(MathToken.Text(if (mag == 1) "x" else "${mag}x"))
                    else -> {
                        if (mag > 1) {
                            add(MathToken.Text(mag.toString()))
                        }
                        add(MathToken.Power("x", power.toString()))
                    }
                }
            }
        }
        if (!hasEmitted) {
            add(MathToken.Text("0"))
        }
    }
}

/**
 * Formats polynomial `(coefficient, power)` pairs into crisp Unicode mathematical text.
 */
private fun formatPolynomialPlain(terms: List<Pair<Int, Int>>): String {
    val sb = StringBuilder(24)
    var hasEmitted = false
    for ((coeff, power) in terms) {
        if (coeff == 0) continue
        val isNeg = coeff < 0
        val mag = abs(coeff)

        if (!hasEmitted) {
            hasEmitted = true
            if (isNeg) sb.append(MINUS_SIGN)
        } else {
            sb.append(if (isNeg) " $MINUS_SIGN " else " + ")
        }

        when (power) {
            0 -> sb.append(mag)
            1 -> {
                if (mag > 1) sb.append(mag)
                sb.append('x')
            }
            else -> {
                if (mag > 1) sb.append(mag)
                sb.append('x')
                sb.append(toSuperscript(power))
            }
        }
    }
    return if (hasEmitted) sb.toString() else "0"
}

private fun formatSignedInt(value: Int): String =
    if (value < 0) "$MINUS_SIGN${abs(value)}" else value.toString()

private fun formatDifference(fb: Int, fa: Int, answer: Int): String {
    val fbStr = formatSignedInt(fb)
    val faStr = if (fa < 0) "(${formatSignedInt(fa)})" else fa.toString()
    return "$fbStr $MINUS_SIGN $faStr = ${formatSignedInt(answer)}"
}

private fun toSuperscript(value: Int): String {
    val str = value.toString()
    val sb = StringBuilder(str.length)
    for (ch in str) {
        sb.append(
            when (ch) {
                '-' -> '⁻'
                '0' -> '⁰'
                '1' -> '¹'
                '2' -> '²'
                '3' -> '³'
                '4' -> '⁴'
                '5' -> '⁵'
                '6' -> '⁶'
                '7' -> '⁷'
                '8' -> '⁸'
                '9' -> '⁹'
                else -> ch
            }
        )
    }
    return sb.toString()
}

private fun toSubscript(value: Int): String {
    val str = value.toString()
    val sb = StringBuilder(str.length)
    for (ch in str) {
        sb.append(
            when (ch) {
                '-' -> '₋'
                '0' -> '₀'
                '1' -> '₁'
                '2' -> '₂'
                '3' -> '₃'
                '4' -> '₄'
                '5' -> '₅'
                '6' -> '₆'
                '7' -> '₇'
                '8' -> '₈'
                '9' -> '₉'
                else -> ch
            }
        )
    }
    return sb.toString()
}
