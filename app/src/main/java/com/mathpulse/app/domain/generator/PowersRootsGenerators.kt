package com.mathpulse.app.domain.generator

import com.mathpulse.app.domain.model.DifficultyLevel
import com.mathpulse.app.domain.model.MathProblem
import com.mathpulse.app.domain.model.MathToken
import com.mathpulse.app.domain.model.OperationType
import kotlin.random.Random

/**
 * Level 5 — Potenciação.
 * Generates human-solvable squares, cubes, powers of 2/10, and crisp power combinations
 * using [MathToken.Power] with exact integer answers.
 */
object ExponentsGenerator : ProblemGenerator {

    private val tier1Base = intArrayOf(2, 2, 2, 3)
    private val tier1Exp = intArrayOf(3, 4, 5, 3)

    private val tier3SpecialBase = intArrayOf(3, 4, 5, 6)
    private val tier3SpecialExp = intArrayOf(4, 4, 3, 3)

    private val smallCombBase = intArrayOf(2, 2, 2, 3, 3, 4, 5, 6, 7, 8, 9, 10)
    private val smallCombExp = intArrayOf(3, 4, 5, 2, 3, 2, 2, 2, 2, 2, 2, 2)

    private val tier5PrimaryBase = intArrayOf(2, 2, 2, 3, 3, 4, 5, 6, 7, 8, 9, 10)
    private val tier5PrimaryExp = intArrayOf(4, 5, 6, 3, 4, 3, 3, 2, 2, 2, 2, 2)

    private val tier5SecondaryBase = intArrayOf(2, 2, 2, 3, 3, 4, 5, 6, 7)
    private val tier5SecondaryExp = intArrayOf(3, 4, 5, 2, 3, 2, 2, 2, 2)

    private val tier5MultBase = intArrayOf(2, 2, 2, 3, 3, 4, 5, 6, 7)
    private val tier5MultExp = intArrayOf(3, 4, 5, 2, 3, 2, 2, 2, 2)

    private val tier5SumBase = intArrayOf(2, 2, 3, 4, 4, 5, 6, 7, 8, 9, 10, 11, 12)
    private val tier5SumExp = intArrayOf(4, 5, 3, 2, 3, 2, 2, 2, 2, 2, 2, 2, 2)

    override fun generate(level: DifficultyLevel, subTier: Int, random: Random): MathProblem {
        val tier = subTier.coerceIn(1, 5)
        return when (tier) {
            1 -> generateTier1(level, tier, random)
            2 -> generateTier2(level, tier, random)
            3 -> generateTier3(level, tier, random)
            4 -> generateTier4(level, tier, random)
            else -> generateTier5(level, tier, random)
        }
    }

    private fun generateTier1(level: DifficultyLevel, tier: Int, random: Random): MathProblem {
        return if (random.nextInt(100) < 65) {
            singlePowerProblem(level, tier, base = random.nextInt(2, 11), exp = 2)
        } else {
            val idx = random.nextInt(tier1Base.size)
            singlePowerProblem(level, tier, base = tier1Base[idx], exp = tier1Exp[idx])
        }
    }

    private fun generateTier2(level: DifficultyLevel, tier: Int, random: Random): MathProblem {
        return when (random.nextInt(100)) {
            in 0..49 -> singlePowerProblem(level, tier, base = random.nextInt(6, 16), exp = 2)
            in 50..74 -> singlePowerProblem(level, tier, base = random.nextInt(2, 6), exp = 3)
            else -> singlePowerProblem(level, tier, base = 10, exp = random.nextInt(2, 5))
        }
    }

    private fun generateTier3(level: DifficultyLevel, tier: Int, random: Random): MathProblem {
        return when (random.nextInt(100)) {
            in 0..49 -> singlePowerProblem(level, tier, base = random.nextInt(11, 21), exp = 2)
            in 50..74 -> singlePowerProblem(level, tier, base = 2, exp = random.nextInt(5, 9))
            else -> {
                val idx = random.nextInt(tier3SpecialBase.size)
                singlePowerProblem(level, tier, base = tier3SpecialBase[idx], exp = tier3SpecialExp[idx])
            }
        }
    }

    private fun generateTier4(level: DifficultyLevel, tier: Int, random: Random): MathProblem {
        return when (random.nextInt(100)) {
            in 0..29 -> singlePowerProblem(level, tier, base = 2, exp = random.nextInt(6, 11))
            in 30..59 -> singlePowerProblem(level, tier, base = random.nextInt(16, 26), exp = 2)
            else -> {
                val i1 = random.nextInt(smallCombBase.size)
                val i2 = (i1 + 1 + random.nextInt(smallCombBase.size - 1)) % smallCombBase.size
                twoPowersProblem(
                    level = level,
                    tier = tier,
                    b1 = smallCombBase[i1],
                    e1 = smallCombExp[i1],
                    b2 = smallCombBase[i2],
                    e2 = smallCombExp[i2],
                    isAddition = random.nextBoolean()
                )
            }
        }
    }

    private fun generateTier5(level: DifficultyLevel, tier: Int, random: Random): MathProblem {
        return when (random.nextInt(4)) {
            0 -> {
                // Crisp difference of squares, e.g., 12² − 10²
                val a = random.nextInt(6, 16)
                val b = random.nextInt(2, a - 1)
                val v1 = a * a
                val v2 = b * b
                val answer = v1 - v2
                MathProblem(
                    id = ProblemIdGenerator.nextId(),
                    level = level,
                    subTier = tier,
                    operation = OperationType.EXPONENT,
                    tokens = listOf(
                        MathToken.Power(a.toString(), "2"),
                        MathToken.Operator(OP_MINUS),
                        MathToken.Power(b.toString(), "2")
                    ),
                    plainText = "$a² $OP_MINUS $b²",
                    answer = answer,
                    hint = "$a² = $v1 e $b² = $v2 → $v1 $OP_MINUS $v2 = $answer (ou ($a$OP_MINUS$b) × ($a+$b))"
                )
            }
            1 -> {
                // Mixed power ± power, e.g., 5² − 2⁴ or 3³ + 4²
                val i1 = random.nextInt(tier5PrimaryBase.size)
                var i2 = random.nextInt(tier5SecondaryBase.size)
                if (tier5PrimaryBase[i1] == tier5SecondaryBase[i2] &&
                    tier5PrimaryExp[i1] == tier5SecondaryExp[i2]
                ) {
                    i2 = (i2 + 1) % tier5SecondaryBase.size
                }
                twoPowersProblem(
                    level = level,
                    tier = tier,
                    b1 = tier5PrimaryBase[i1],
                    e1 = tier5PrimaryExp[i1],
                    b2 = tier5SecondaryBase[i2],
                    e2 = tier5SecondaryExp[i2],
                    isAddition = random.nextBoolean()
                )
            }
            2 -> {
                // Power × small integer, e.g., 2⁵ × 3
                val idx = random.nextInt(tier5MultBase.size)
                val b = tier5MultBase[idx]
                val e = tier5MultExp[idx]
                val powerVal = intPow(b, e)
                val maxMultiplier = if (powerVal >= 36) 5 else 6
                val multiplier = random.nextInt(2, maxMultiplier)
                val answer = powerVal * multiplier
                val expSup = toSuperscript(e)
                MathProblem(
                    id = ProblemIdGenerator.nextId(),
                    level = level,
                    subTier = tier,
                    operation = OperationType.EXPONENT,
                    tokens = listOf(
                        MathToken.Power(b.toString(), e.toString()),
                        MathToken.Operator(OP_MULT),
                        MathToken.Text(multiplier.toString())
                    ),
                    plainText = "$b$expSup $OP_MULT $multiplier",
                    answer = answer,
                    hint = "Primeiro a potência: $b$expSup = $powerVal → $powerVal $OP_MULT $multiplier = $answer"
                )
            }
            else -> {
                // Sum of two powers, e.g., 8² + 5² or 3³ + 2⁵
                val i1 = random.nextInt(tier5SumBase.size)
                val i2 = (i1 + 1 + random.nextInt(tier5SumBase.size - 1)) % tier5SumBase.size
                twoPowersProblem(
                    level = level,
                    tier = tier,
                    b1 = tier5SumBase[i1],
                    e1 = tier5SumExp[i1],
                    b2 = tier5SumBase[i2],
                    e2 = tier5SumExp[i2],
                    isAddition = true
                )
            }
        }
    }

    private fun singlePowerProblem(
        level: DifficultyLevel,
        tier: Int,
        base: Int,
        exp: Int
    ): MathProblem {
        val answer = intPow(base, exp)
        return MathProblem(
            id = ProblemIdGenerator.nextId(),
            level = level,
            subTier = tier,
            operation = OperationType.EXPONENT,
            tokens = listOf(MathToken.Power(base.toString(), exp.toString())),
            plainText = "$base${toSuperscript(exp)}",
            answer = answer,
            hint = singlePowerHint(base, exp, answer)
        )
    }

    private fun twoPowersProblem(
        level: DifficultyLevel,
        tier: Int,
        b1: Int,
        e1: Int,
        b2: Int,
        e2: Int,
        isAddition: Boolean
    ): MathProblem {
        var leftB = b1
        var leftE = e1
        var rightB = b2
        var rightE = e2
        var v1 = intPow(leftB, leftE)
        var v2 = intPow(rightB, rightE)

        val useAdd = isAddition || v1 == v2
        if (!useAdd && v1 < v2) {
            leftB = b2
            leftE = e2
            rightB = b1
            rightE = e1
            val tmp = v1
            v1 = v2
            v2 = tmp
        }

        val op = if (useAdd) OP_PLUS else OP_MINUS
        val answer = if (useAdd) v1 + v2 else v1 - v2
        val leftText = "$leftB${toSuperscript(leftE)}"
        val rightText = "$rightB${toSuperscript(rightE)}"

        return MathProblem(
            id = ProblemIdGenerator.nextId(),
            level = level,
            subTier = tier,
            operation = OperationType.EXPONENT,
            tokens = listOf(
                MathToken.Power(leftB.toString(), leftE.toString()),
                MathToken.Operator(op),
                MathToken.Power(rightB.toString(), rightE.toString())
            ),
            plainText = "$leftText $op $rightText",
            answer = answer,
            hint = "$leftText = $v1 e $rightText = $v2 → $v1 $op $v2 = $answer"
        )
    }

    private fun singlePowerHint(base: Int, exp: Int, answer: Int): String = when {
        base == 10 -> "1 seguido de $exp zeros = $answer"
        exp == 2 && base <= 10 -> "$base $OP_MULT $base = $answer"
        exp == 2 && base % 10 == 0 -> "${base / 10}² $OP_MULT 100 = $answer"
        exp == 2 && base % 10 == 5 -> {
            val tens = base / 10
            "Final 5: $tens $OP_MULT ${tens + 1} = ${tens * (tens + 1)}, junte 25 → $answer"
        }
        exp == 2 -> {
            val tens = (base / 10) * 10
            val ones = base % 10
            "$base $OP_MULT $base = ($base $OP_MULT $tens) + ($base $OP_MULT $ones) = ${base * tens} + ${base * ones} = $answer"
        }
        exp == 3 -> "$base $OP_MULT $base $OP_MULT $base = ${base * base} $OP_MULT $base = $answer"
        exp == 4 -> "($base²)² = ${base * base}² = $answer"
        base == 2 -> "Potência de 2: dobre passo a passo até 2${toSuperscript(exp)} = $answer"
        else -> "$base${toSuperscript(exp)} = $answer"
    }
}

/**
 * Level 6 — Raiz Quadrada.
 * Constructs every radicand backwards from an exact integer root `r` (`radicand = r * r`)
 * so that `√(r²) == r` is always an exact integer, rendered with [MathToken.SquareRoot].
 */
object SquareRootsGenerator : ProblemGenerator {

    private val cleanMultipleRoots = intArrayOf(30, 40, 50, 60, 70, 80, 90)

    override fun generate(level: DifficultyLevel, subTier: Int, random: Random): MathProblem {
        val tier = subTier.coerceIn(1, 5)
        return when (tier) {
            1 -> singleRootProblem(level, tier, r = random.nextInt(2, 11))
            2 -> singleRootProblem(level, tier, r = random.nextInt(6, 16))
            3 -> generateTier3(level, tier, random)
            4 -> generateTier4(level, tier, random)
            else -> generateTier5(level, tier, random)
        }
    }

    private fun generateTier3(level: DifficultyLevel, tier: Int, random: Random): MathProblem {
        return if (random.nextInt(100) < 65) {
            singleRootProblem(level, tier, r = random.nextInt(11, 21))
        } else {
            val r = cleanMultipleRoots[random.nextInt(cleanMultipleRoots.size)]
            val radicand = r * r
            val lead = r / 10
            MathProblem(
                id = ProblemIdGenerator.nextId(),
                level = level,
                subTier = tier,
                operation = OperationType.SQUARE_ROOT,
                tokens = listOf(MathToken.SquareRoot(radicand.toString())),
                plainText = "√$radicand",
                answer = r,
                hint = "√${lead * lead} = $lead e √100 = 10 → $lead $OP_MULT 10 = $r"
            )
        }
    }

    private fun generateTier4(level: DifficultyLevel, tier: Int, random: Random): MathProblem {
        return when (random.nextInt(3)) {
            0 -> {
                // Root + integer, e.g., √225 + 8
                val r = random.nextInt(4, 16)
                val k = random.nextInt(2, 16)
                val radicand = r * r
                val answer = r + k
                MathProblem(
                    id = ProblemIdGenerator.nextId(),
                    level = level,
                    subTier = tier,
                    operation = OperationType.SQUARE_ROOT,
                    tokens = listOf(
                        MathToken.SquareRoot(radicand.toString()),
                        MathToken.Operator(OP_PLUS),
                        MathToken.Text(k.toString())
                    ),
                    plainText = "√$radicand $OP_PLUS $k",
                    answer = answer,
                    hint = "√$radicand = $r → $r $OP_PLUS $k = $answer"
                )
            }
            1 -> {
                // Root − integer, e.g., √144 − 5
                val r = random.nextInt(6, 17)
                val k = random.nextInt(2, r)
                val radicand = r * r
                val answer = r - k
                MathProblem(
                    id = ProblemIdGenerator.nextId(),
                    level = level,
                    subTier = tier,
                    operation = OperationType.SQUARE_ROOT,
                    tokens = listOf(
                        MathToken.SquareRoot(radicand.toString()),
                        MathToken.Operator(OP_MINUS),
                        MathToken.Text(k.toString())
                    ),
                    plainText = "√$radicand $OP_MINUS $k",
                    answer = answer,
                    hint = "√$radicand = $r → $r $OP_MINUS $k = $answer"
                )
            }
            else -> {
                // Sum of two roots, e.g., √81 + √16
                val r1 = random.nextInt(3, 16)
                var r2 = random.nextInt(2, 13)
                if (r1 == r2) {
                    r2 = if (r2 > 2) r2 - 1 else r2 + 1
                }
                twoRootsProblem(level, tier, r1, r2, isAddition = true)
            }
        }
    }

    private fun generateTier5(level: DifficultyLevel, tier: Int, random: Random): MathProblem {
        return when (random.nextInt(3)) {
            0 -> {
                // Integer × root or root × integer, e.g., 3 × √49 = 21
                val r = random.nextInt(4, 16)
                val maxMultiplier = if (r > 11) 6 else 10
                val m = random.nextInt(2, maxMultiplier)
                val radicand = r * r
                val answer = m * r
                val multiplierFirst = random.nextBoolean()
                val tokens = if (multiplierFirst) {
                    listOf(
                        MathToken.Text(m.toString()),
                        MathToken.Operator(OP_MULT),
                        MathToken.SquareRoot(radicand.toString())
                    )
                } else {
                    listOf(
                        MathToken.SquareRoot(radicand.toString()),
                        MathToken.Operator(OP_MULT),
                        MathToken.Text(m.toString())
                    )
                }
                val plainText = if (multiplierFirst) "$m $OP_MULT √$radicand" else "√$radicand $OP_MULT $m"
                MathProblem(
                    id = ProblemIdGenerator.nextId(),
                    level = level,
                    subTier = tier,
                    operation = OperationType.SQUARE_ROOT,
                    tokens = tokens,
                    plainText = plainText,
                    answer = answer,
                    hint = "Primeiro a raiz: √$radicand = $r → $m $OP_MULT $r = $answer"
                )
            }
            1 -> {
                // Sum of two larger roots (r up to 25), e.g., √400 + √144 = 32
                val r1 = random.nextInt(11, 26)
                var r2 = random.nextInt(5, 21)
                if (r1 == r2) {
                    r2 = if (r2 > 5) r2 - 1 else r2 + 1
                }
                twoRootsProblem(level, tier, r1, r2, isAddition = true)
            }
            else -> {
                // Difference of two larger roots (r up to 25), e.g., √625 − √169 = 12
                val r1 = random.nextInt(12, 26)
                val r2 = random.nextInt(3, r1 - 1)
                twoRootsProblem(level, tier, r1, r2, isAddition = false)
            }
        }
    }

    private fun singleRootProblem(
        level: DifficultyLevel,
        tier: Int,
        r: Int
    ): MathProblem {
        val radicand = r * r
        val hint = if (r <= 10) {
            "Qual número ao quadrado dá $radicand? $r $OP_MULT $r = $radicand → $r"
        } else {
            "$r² = $radicand, portanto √$radicand = $r"
        }
        return MathProblem(
            id = ProblemIdGenerator.nextId(),
            level = level,
            subTier = tier,
            operation = OperationType.SQUARE_ROOT,
            tokens = listOf(MathToken.SquareRoot(radicand.toString())),
            plainText = "√$radicand",
            answer = r,
            hint = hint
        )
    }

    private fun twoRootsProblem(
        level: DifficultyLevel,
        tier: Int,
        r1: Int,
        r2: Int,
        isAddition: Boolean
    ): MathProblem {
        val rad1 = r1 * r1
        val rad2 = r2 * r2
        val op = if (isAddition) OP_PLUS else OP_MINUS
        val answer = if (isAddition) r1 + r2 else r1 - r2
        return MathProblem(
            id = ProblemIdGenerator.nextId(),
            level = level,
            subTier = tier,
            operation = OperationType.SQUARE_ROOT,
            tokens = listOf(
                MathToken.SquareRoot(rad1.toString()),
                MathToken.Operator(op),
                MathToken.SquareRoot(rad2.toString())
            ),
            plainText = "√$rad1 $op √$rad2",
            answer = answer,
            hint = "√$rad1 = $r1 e √$rad2 = $r2 → $r1 $op $r2 = $answer"
        )
    }
}

/**
 * Level 7 — Expressões Combinadas.
 * Order-of-operations (PEMDAS) mental problems constructed backwards whenever division or
 * square roots appear so every intermediate division and final answer is an exact integer.
 */
object CombinedExpressionGenerator : ProblemGenerator {

    override fun generate(level: DifficultyLevel, subTier: Int, random: Random): MathProblem {
        val tier = subTier.coerceIn(1, 5)
        return when (tier) {
            1 -> generateTier1(level, tier, random)
            2 -> generateTier2(level, tier, random)
            3 -> generateTier3(level, tier, random)
            4 -> generateTier4(level, tier, random)
            else -> generateTier5(level, tier, random)
        }
    }

    private fun generateTier1(level: DifficultyLevel, tier: Int, random: Random): MathProblem {
        val a = random.nextInt(2, 10)
        val b = random.nextInt(2, 10)
        val prod = a * b
        val isAdd = random.nextBoolean()
        val c = if (isAdd) {
            random.nextInt(2, 21)
        } else {
            random.nextInt(1, minOf(prod, 21))
        }
        val op = if (isAdd) OP_PLUS else OP_MINUS
        val answer = if (isAdd) prod + c else prod - c
        return MathProblem(
            id = ProblemIdGenerator.nextId(),
            level = level,
            subTier = tier,
            operation = OperationType.COMBINED,
            tokens = listOf(
                MathToken.Text(a.toString()),
                MathToken.Operator(OP_MULT),
                MathToken.Text(b.toString()),
                MathToken.Operator(op),
                MathToken.Text(c.toString())
            ),
            plainText = "$a $OP_MULT $b $op $c",
            answer = answer,
            hint = "1º multiplicação: $a $OP_MULT $b = $prod → $prod $op $c = $answer"
        )
    }

    private fun generateTier2(level: DifficultyLevel, tier: Int, random: Random): MathProblem {
        return when (random.nextInt(100)) {
            in 0..39 -> {
                // (a + b) × c
                val a = random.nextInt(2, 12)
                val b = random.nextInt(2, 10)
                val c = random.nextInt(2, 10)
                val sum = a + b
                val answer = sum * c
                MathProblem(
                    id = ProblemIdGenerator.nextId(),
                    level = level,
                    subTier = tier,
                    operation = OperationType.COMBINED,
                    tokens = listOf(
                        MathToken.Text("("),
                        MathToken.Text(a.toString()),
                        MathToken.Operator(OP_PLUS),
                        MathToken.Text(b.toString()),
                        MathToken.Text(")"),
                        MathToken.Operator(OP_MULT),
                        MathToken.Text(c.toString())
                    ),
                    plainText = "($a $OP_PLUS $b) $OP_MULT $c",
                    answer = answer,
                    hint = "1º parênteses: $a $OP_PLUS $b = $sum → $sum $OP_MULT $c = $answer"
                )
            }
            in 40..79 -> {
                // a + b × c (PEMDAS trap: multiplication before addition)
                val a = random.nextInt(3, 25)
                val b = random.nextInt(2, 10)
                val c = random.nextInt(2, 10)
                val prod = b * c
                val answer = a + prod
                MathProblem(
                    id = ProblemIdGenerator.nextId(),
                    level = level,
                    subTier = tier,
                    operation = OperationType.COMBINED,
                    tokens = listOf(
                        MathToken.Text(a.toString()),
                        MathToken.Operator(OP_PLUS),
                        MathToken.Text(b.toString()),
                        MathToken.Operator(OP_MULT),
                        MathToken.Text(c.toString())
                    ),
                    plainText = "$a $OP_PLUS $b $OP_MULT $c",
                    answer = answer,
                    hint = "1º multiplicação: $b $OP_MULT $c = $prod → $a $OP_PLUS $prod = $answer"
                )
            }
            else -> {
                // (a − b) × c
                val b = random.nextInt(2, 10)
                val diff = random.nextInt(2, 11)
                val a = b + diff
                val c = random.nextInt(2, 10)
                val answer = diff * c
                MathProblem(
                    id = ProblemIdGenerator.nextId(),
                    level = level,
                    subTier = tier,
                    operation = OperationType.COMBINED,
                    tokens = listOf(
                        MathToken.Text("("),
                        MathToken.Text(a.toString()),
                        MathToken.Operator(OP_MINUS),
                        MathToken.Text(b.toString()),
                        MathToken.Text(")"),
                        MathToken.Operator(OP_MULT),
                        MathToken.Text(c.toString())
                    ),
                    plainText = "($a $OP_MINUS $b) $OP_MULT $c",
                    answer = answer,
                    hint = "1º parênteses: $a $OP_MINUS $b = $diff → $diff $OP_MULT $c = $answer"
                )
            }
        }
    }

    private fun generateTier3(level: DifficultyLevel, tier: Int, random: Random): MathProblem {
        return if (random.nextBoolean()) {
            // Exact division + add/sub, e.g., 72 ÷ 8 + 15
            val divisor = random.nextInt(2, 13)
            val quotient = random.nextInt(3, 13)
            val dividend = divisor * quotient
            when (random.nextInt(3)) {
                0 -> {
                    val c = random.nextInt(3, 26)
                    val answer = quotient + c
                    MathProblem(
                        id = ProblemIdGenerator.nextId(),
                        level = level,
                        subTier = tier,
                        operation = OperationType.COMBINED,
                        tokens = listOf(
                            MathToken.Text(dividend.toString()),
                            MathToken.Operator(OP_DIV),
                            MathToken.Text(divisor.toString()),
                            MathToken.Operator(OP_PLUS),
                            MathToken.Text(c.toString())
                        ),
                        plainText = "$dividend $OP_DIV $divisor $OP_PLUS $c",
                        answer = answer,
                        hint = "1º divisão: $dividend $OP_DIV $divisor = $quotient → $quotient $OP_PLUS $c = $answer"
                    )
                }
                1 -> {
                    val c = random.nextInt(1, quotient)
                    val answer = quotient - c
                    MathProblem(
                        id = ProblemIdGenerator.nextId(),
                        level = level,
                        subTier = tier,
                        operation = OperationType.COMBINED,
                        tokens = listOf(
                            MathToken.Text(dividend.toString()),
                            MathToken.Operator(OP_DIV),
                            MathToken.Text(divisor.toString()),
                            MathToken.Operator(OP_MINUS),
                            MathToken.Text(c.toString())
                        ),
                        plainText = "$dividend $OP_DIV $divisor $OP_MINUS $c",
                        answer = answer,
                        hint = "1º divisão: $dividend $OP_DIV $divisor = $quotient → $quotient $OP_MINUS $c = $answer"
                    )
                }
                else -> {
                    val c = random.nextInt(3, 26)
                    val answer = c + quotient
                    MathProblem(
                        id = ProblemIdGenerator.nextId(),
                        level = level,
                        subTier = tier,
                        operation = OperationType.COMBINED,
                        tokens = listOf(
                            MathToken.Text(c.toString()),
                            MathToken.Operator(OP_PLUS),
                            MathToken.Text(dividend.toString()),
                            MathToken.Operator(OP_DIV),
                            MathToken.Text(divisor.toString())
                        ),
                        plainText = "$c $OP_PLUS $dividend $OP_DIV $divisor",
                        answer = answer,
                        hint = "1º divisão: $dividend $OP_DIV $divisor = $quotient → $c $OP_PLUS $quotient = $answer"
                    )
                }
            }
        } else {
            // a² + b × c (or a² − b × c when positive)
            val a = random.nextInt(3, 11)
            val b = random.nextInt(2, 9)
            val c = random.nextInt(2, 9)
            val sq = a * a
            val prod = b * c
            val isAdd = random.nextBoolean() || sq <= prod
            val op = if (isAdd) OP_PLUS else OP_MINUS
            val answer = if (isAdd) sq + prod else sq - prod
            MathProblem(
                id = ProblemIdGenerator.nextId(),
                level = level,
                subTier = tier,
                operation = OperationType.COMBINED,
                tokens = listOf(
                    MathToken.Power(a.toString(), "2"),
                    MathToken.Operator(op),
                    MathToken.Text(b.toString()),
                    MathToken.Operator(OP_MULT),
                    MathToken.Text(c.toString())
                ),
                plainText = "$a² $op $b $OP_MULT $c",
                answer = answer,
                hint = "1º potência ($a² = $sq) e produto ($b $OP_MULT $c = $prod) → $sq $op $prod = $answer"
            )
        }
    }

    private fun generateTier4(level: DifficultyLevel, tier: Int, random: Random): MathProblem {
        return if (random.nextBoolean()) {
            // √(r²) × a ± b
            val r = random.nextInt(3, 13)
            val radicand = r * r
            val a = if (r > 9) random.nextInt(2, 7) else random.nextInt(2, 9)
            val prod = r * a
            val isAdd = random.nextBoolean()
            val b = if (isAdd) {
                random.nextInt(2, 21)
            } else {
                random.nextInt(2, minOf(prod + 12, 26))
            }
            val op = if (isAdd) OP_PLUS else OP_MINUS
            val answer = if (isAdd) prod + b else prod - b
            MathProblem(
                id = ProblemIdGenerator.nextId(),
                level = level,
                subTier = tier,
                operation = OperationType.COMBINED,
                tokens = listOf(
                    MathToken.SquareRoot(radicand.toString()),
                    MathToken.Operator(OP_MULT),
                    MathToken.Text(a.toString()),
                    MathToken.Operator(op),
                    MathToken.Text(b.toString())
                ),
                plainText = "√$radicand $OP_MULT $a $op $b",
                answer = answer,
                hint = "1º raiz (√$radicand = $r) → 2º produto ($r $OP_MULT $a = $prod) → $prod $op $b = $answer",
                allowsNegativeAnswer = answer < 0
            )
        } else {
            // 2ⁿ − a × b (may yield clean small negative answers)
            val n = random.nextInt(3, 7)
            val powVal = intPow(2, n)
            val (a, b) = when (n) {
                3 -> random.nextInt(2, 6) to random.nextInt(2, 6)
                4 -> random.nextInt(2, 7) to random.nextInt(2, 7)
                5 -> random.nextInt(3, 9) to random.nextInt(3, 8)
                else -> random.nextInt(5, 10) to random.nextInt(5, 10)
            }
            val prod = a * b
            val answer = powVal - prod
            val expSup = toSuperscript(n)
            MathProblem(
                id = ProblemIdGenerator.nextId(),
                level = level,
                subTier = tier,
                operation = OperationType.COMBINED,
                tokens = listOf(
                    MathToken.Power("2", n.toString()),
                    MathToken.Operator(OP_MINUS),
                    MathToken.Text(a.toString()),
                    MathToken.Operator(OP_MULT),
                    MathToken.Text(b.toString())
                ),
                plainText = "2$expSup $OP_MINUS $a $OP_MULT $b",
                answer = answer,
                hint = "1º potência (2$expSup = $powVal) e produto ($a $OP_MULT $b = $prod) → $powVal $OP_MINUS $prod = $answer",
                allowsNegativeAnswer = answer < 0
            )
        }
    }

    private fun generateTier5(level: DifficultyLevel, tier: Int, random: Random): MathProblem {
        return when (random.nextInt(4)) {
            0 -> {
                // (a² ± k) ÷ d with 100% exact division, e.g., (3² + 7) ÷ 4
                val a = random.nextInt(3, 11)
                val sq = a * a
                val d = random.nextInt(2, 10)
                val maxSubQ = (sq - 1) / d
                val useSub = random.nextBoolean() && maxSubQ >= 2
                if (useSub) {
                    val minQ = maxOf(2, maxSubQ - 3)
                    val q = random.nextInt(minQ, maxSubQ + 1)
                    val dividend = d * q
                    val k = sq - dividend
                    MathProblem(
                        id = ProblemIdGenerator.nextId(),
                        level = level,
                        subTier = tier,
                        operation = OperationType.COMBINED,
                        tokens = listOf(
                            MathToken.Text("("),
                            MathToken.Power(a.toString(), "2"),
                            MathToken.Operator(OP_MINUS),
                            MathToken.Text(k.toString()),
                            MathToken.Text(")"),
                            MathToken.Operator(OP_DIV),
                            MathToken.Text(d.toString())
                        ),
                        plainText = "($a² $OP_MINUS $k) $OP_DIV $d",
                        answer = q,
                        hint = "1º parênteses: $a² $OP_MINUS $k = $sq $OP_MINUS $k = $dividend → $dividend $OP_DIV $d = $q"
                    )
                } else {
                    val minQ = (sq / d) + 1
                    val q = minQ + random.nextInt(0, 3)
                    val dividend = d * q
                    val k = dividend - sq
                    MathProblem(
                        id = ProblemIdGenerator.nextId(),
                        level = level,
                        subTier = tier,
                        operation = OperationType.COMBINED,
                        tokens = listOf(
                            MathToken.Text("("),
                            MathToken.Power(a.toString(), "2"),
                            MathToken.Operator(OP_PLUS),
                            MathToken.Text(k.toString()),
                            MathToken.Text(")"),
                            MathToken.Operator(OP_DIV),
                            MathToken.Text(d.toString())
                        ),
                        plainText = "($a² $OP_PLUS $k) $OP_DIV $d",
                        answer = q,
                        hint = "1º parênteses: $a² $OP_PLUS $k = $sq $OP_PLUS $k = $dividend → $dividend $OP_DIV $d = $q"
                    )
                }
            }
            1 -> {
                // √(r²) + 2ⁿ − a × b, e.g., √144 + 2⁴ − 5 × 3
                val r = random.nextInt(4, 16)
                val radicand = r * r
                val n = random.nextInt(3, 6)
                val powVal = intPow(2, n)
                val a = random.nextInt(2, 8)
                val b = random.nextInt(2, 7)
                val prod = a * b
                val answer = r + powVal - prod
                val expSup = toSuperscript(n)
                MathProblem(
                    id = ProblemIdGenerator.nextId(),
                    level = level,
                    subTier = tier,
                    operation = OperationType.COMBINED,
                    tokens = listOf(
                        MathToken.SquareRoot(radicand.toString()),
                        MathToken.Operator(OP_PLUS),
                        MathToken.Power("2", n.toString()),
                        MathToken.Operator(OP_MINUS),
                        MathToken.Text(a.toString()),
                        MathToken.Operator(OP_MULT),
                        MathToken.Text(b.toString())
                    ),
                    plainText = "√$radicand $OP_PLUS 2$expSup $OP_MINUS $a $OP_MULT $b",
                    answer = answer,
                    hint = "√$radicand = $r, 2$expSup = $powVal, $a $OP_MULT $b = $prod → $r $OP_PLUS $powVal $OP_MINUS $prod = $answer",
                    allowsNegativeAnswer = answer < 0
                )
            }
            2 -> {
                // (√(r²) + k) × m − c
                val r = random.nextInt(3, 13)
                val radicand = r * r
                val k = random.nextInt(2, 10)
                val inner = r + k
                val m = random.nextInt(2, 6)
                val prod = inner * m
                val c = random.nextInt(3, minOf(prod, 25))
                val answer = prod - c
                MathProblem(
                    id = ProblemIdGenerator.nextId(),
                    level = level,
                    subTier = tier,
                    operation = OperationType.COMBINED,
                    tokens = listOf(
                        MathToken.Text("("),
                        MathToken.SquareRoot(radicand.toString()),
                        MathToken.Operator(OP_PLUS),
                        MathToken.Text(k.toString()),
                        MathToken.Text(")"),
                        MathToken.Operator(OP_MULT),
                        MathToken.Text(m.toString()),
                        MathToken.Operator(OP_MINUS),
                        MathToken.Text(c.toString())
                    ),
                    plainText = "(√$radicand $OP_PLUS $k) $OP_MULT $m $OP_MINUS $c",
                    answer = answer,
                    hint = "1º parênteses: √$radicand $OP_PLUS $k = $r $OP_PLUS $k = $inner → 2º produto: $inner $OP_MULT $m = $prod → $prod $OP_MINUS $c = $answer"
                )
            }
            else -> {
                // dividend ÷ d + a² − b (100% exact division)
                val d = random.nextInt(2, 10)
                val q = random.nextInt(3, 13)
                val dividend = d * q
                val a = random.nextInt(2, 9)
                val sq = a * a
                val b = random.nextInt(3, 21)
                val answer = q + sq - b
                MathProblem(
                    id = ProblemIdGenerator.nextId(),
                    level = level,
                    subTier = tier,
                    operation = OperationType.COMBINED,
                    tokens = listOf(
                        MathToken.Text(dividend.toString()),
                        MathToken.Operator(OP_DIV),
                        MathToken.Text(d.toString()),
                        MathToken.Operator(OP_PLUS),
                        MathToken.Power(a.toString(), "2"),
                        MathToken.Operator(OP_MINUS),
                        MathToken.Text(b.toString())
                    ),
                    plainText = "$dividend $OP_DIV $d $OP_PLUS $a² $OP_MINUS $b",
                    answer = answer,
                    hint = "1º divisão ($dividend $OP_DIV $d = $q) e potência ($a² = $sq) → $q $OP_PLUS $sq $OP_MINUS $b = $answer",
                    allowsNegativeAnswer = answer < 0
                )
            }
        }
    }
}

private const val OP_PLUS = "+"
private const val OP_MINUS = "−"
private const val OP_MULT = "×"
private const val OP_DIV = "÷"

private fun intPow(base: Int, exp: Int): Int {
    var result = 1
    var b = base
    var e = exp
    while (e > 0) {
        if ((e and 1) == 1) result *= b
        b *= b
        e = e ushr 1
    }
    return result
}

private fun toSuperscript(exp: Int): String {
    val raw = exp.toString()
    val sb = StringBuilder(raw.length)
    for (ch in raw) {
        sb.append(
            when (ch) {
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
                '-' -> '⁻'
                else -> ch
            }
        )
    }
    return sb.toString()
}
