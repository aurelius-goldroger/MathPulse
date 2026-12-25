package com.mathpulse.app.domain.generator

import com.mathpulse.app.domain.model.DifficultyLevel
import com.mathpulse.app.domain.model.MathProblem
import com.mathpulse.app.domain.model.MathToken
import com.mathpulse.app.domain.model.OperationType
import kotlin.random.Random

private const val PLUS = "+"
private const val MINUS = "−" // U+2212 typographic minus
private val PLUS_TOKEN = MathToken.Operator(PLUS)
private val MINUS_TOKEN = MathToken.Operator(MINUS)

/**
 * Level 1 — Adição Rápida.
 * Scales smoothly from single-digit mental sums to 3-term and 3-digit + 2-digit fast additions.
 */
object AdditionGenerator : ProblemGenerator {

    override fun generate(level: DifficultyLevel, subTier: Int, random: Random): MathProblem {
        val tier = subTier.coerceIn(1, 5)
        return when (tier) {
            1 -> buildTwoTermAddition(
                level = level,
                subTier = tier,
                a = random.nextInt(2, 10),
                b = random.nextInt(2, 10)
            )
            2 -> buildTwoTermAddition(
                level = level,
                subTier = tier,
                a = random.nextInt(11, 40),
                b = random.nextInt(3, 20)
            )
            3 -> buildTwoTermAddition(
                level = level,
                subTier = tier,
                a = random.nextInt(12, 60),
                b = random.nextInt(11, 50)
            )
            4 -> buildTwoTermAddition(
                level = level,
                subTier = tier,
                a = random.nextInt(25, 96),
                b = random.nextInt(15, 86)
            )
            else -> if (random.nextBoolean()) {
                buildThreeTermAddition(
                    level = level,
                    subTier = tier,
                    a = random.nextInt(11, 45),
                    b = random.nextInt(12, 40),
                    c = random.nextInt(4, 25)
                )
            } else {
                buildTwoTermAddition(
                    level = level,
                    subTier = tier,
                    a = random.nextInt(105, 291),
                    b = random.nextInt(15, 96)
                )
            }
        }
    }
}

/**
 * Level 2 — Soma & Subtração.
 * Mixes subtraction (70%) and addition (30%) across positive integers, signed integers,
 * and 3-term mixed add/sub expressions.
 */
object AddSubGenerator : ProblemGenerator {

    override fun generate(level: DifficultyLevel, subTier: Int, random: Random): MathProblem {
        val tier = subTier.coerceIn(1, 5)
        val isSubtraction = random.nextInt(100) < 70

        return when (tier) {
            1 -> if (isSubtraction) {
                buildSubtraction(
                    level = level,
                    subTier = tier,
                    a = random.nextInt(10, 26),
                    b = random.nextInt(2, 10),
                    allowsNegative = false
                )
            } else {
                buildTwoTermAddition(
                    level = level,
                    subTier = tier,
                    a = random.nextInt(10, 30),
                    b = random.nextInt(3, 16)
                )
            }

            2 -> if (isSubtraction) {
                val a = random.nextInt(25, 76)
                val bMax = minOf(49, a - 1)
                val b = random.nextInt(11, bMax + 1)
                buildSubtraction(
                    level = level,
                    subTier = tier,
                    a = a,
                    b = b,
                    allowsNegative = false
                )
            } else {
                buildTwoTermAddition(
                    level = level,
                    subTier = tier,
                    a = random.nextInt(20, 65),
                    b = random.nextInt(12, 45)
                )
            }

            3 -> if (isSubtraction) {
                val a = random.nextInt(5, 26)
                var b = random.nextInt(10, 36)
                if (b == a) {
                    b = if (b < 35) b + 1 else b - 1
                }
                buildSubtraction(
                    level = level,
                    subTier = tier,
                    a = a,
                    b = b,
                    allowsNegative = true
                )
            } else {
                buildTwoTermAddition(
                    level = level,
                    subTier = tier,
                    a = random.nextInt(25, 75),
                    b = random.nextInt(15, 55)
                )
            }

            4 -> if (isSubtraction) {
                if (random.nextInt(100) < 65) {
                    val a = random.nextInt(15, 86)
                    var b = random.nextInt(22, 95)
                    if (b == a) {
                        b = if (b < 94) b + 1 else b - 1
                    }
                    buildSubtraction(
                        level = level,
                        subTier = tier,
                        a = a,
                        b = b,
                        allowsNegative = true
                    )
                } else {
                    buildNegativeStartSubtraction(
                        level = level,
                        subTier = tier,
                        negMagnitude = random.nextInt(8, 45),
                        b = random.nextInt(6, 39)
                    )
                }
            } else {
                buildSignedAddition(
                    level = level,
                    subTier = tier,
                    negMagnitude = random.nextInt(12, 65),
                    b = random.nextInt(10, 75)
                )
            }

            else -> if (isSubtraction) {
                if (random.nextInt(100) < 60) {
                    buildSubThenAdd(
                        level = level,
                        subTier = tier,
                        a = random.nextInt(12, 65),
                        b = random.nextInt(12, 55),
                        c = random.nextInt(4, 25)
                    )
                } else {
                    buildSubThenSub(
                        level = level,
                        subTier = tier,
                        a = random.nextInt(15, 75),
                        b = random.nextInt(10, 38),
                        c = random.nextInt(5, 25)
                    )
                }
            } else {
                buildAddThenSub(
                    level = level,
                    subTier = tier,
                    a = random.nextInt(12, 48),
                    b = random.nextInt(8, 36),
                    c = random.nextInt(15, 65)
                )
            }
        }
    }
}

private fun buildTwoTermAddition(
    level: DifficultyLevel,
    subTier: Int,
    a: Int,
    b: Int
): MathProblem {
    val answer = a + b
    return MathProblem(
        id = ProblemIdGenerator.nextId(),
        level = level,
        subTier = subTier,
        operation = OperationType.ADDITION,
        tokens = listOf(
            MathToken.Text(a.toString()),
            PLUS_TOKEN,
            MathToken.Text(b.toString())
        ),
        plainText = "$a $PLUS $b",
        answer = answer,
        hint = buildAdditionHint(a, b),
        allowsNegativeAnswer = false
    )
}

private fun buildThreeTermAddition(
    level: DifficultyLevel,
    subTier: Int,
    a: Int,
    b: Int,
    c: Int
): MathProblem {
    val answer = a + b + c
    return MathProblem(
        id = ProblemIdGenerator.nextId(),
        level = level,
        subTier = subTier,
        operation = OperationType.ADDITION,
        tokens = listOf(
            MathToken.Text(a.toString()),
            PLUS_TOKEN,
            MathToken.Text(b.toString()),
            PLUS_TOKEN,
            MathToken.Text(c.toString())
        ),
        plainText = "$a $PLUS $b $PLUS $c",
        answer = answer,
        hint = buildThreeTermAdditionHint(a, b, c),
        allowsNegativeAnswer = false
    )
}

private fun buildSubtraction(
    level: DifficultyLevel,
    subTier: Int,
    a: Int,
    b: Int,
    allowsNegative: Boolean
): MathProblem {
    val answer = a - b
    return MathProblem(
        id = ProblemIdGenerator.nextId(),
        level = level,
        subTier = subTier,
        operation = OperationType.SUBTRACTION,
        tokens = listOf(
            MathToken.Text(a.toString()),
            MINUS_TOKEN,
            MathToken.Text(b.toString())
        ),
        plainText = "$a $MINUS $b",
        answer = answer,
        hint = buildSubtractionHint(a, b),
        allowsNegativeAnswer = allowsNegative || answer < 0
    )
}

private fun buildNegativeStartSubtraction(
    level: DifficultyLevel,
    subTier: Int,
    negMagnitude: Int,
    b: Int
): MathProblem {
    val answer = -negMagnitude - b
    val firstText = "$MINUS$negMagnitude"
    return MathProblem(
        id = ProblemIdGenerator.nextId(),
        level = level,
        subTier = subTier,
        operation = OperationType.SUBTRACTION,
        tokens = listOf(
            MathToken.Text(firstText),
            MINUS_TOKEN,
            MathToken.Text(b.toString())
        ),
        plainText = "$firstText $MINUS $b",
        answer = answer,
        hint = "Sinais iguais: some $negMagnitude $PLUS $b e mantenha o sinal negativo",
        allowsNegativeAnswer = true
    )
}

private fun buildSignedAddition(
    level: DifficultyLevel,
    subTier: Int,
    negMagnitude: Int,
    b: Int
): MathProblem {
    val answer = -negMagnitude + b
    val firstText = "$MINUS$negMagnitude"
    val hint = when {
        b > negMagnitude -> "Inverta a ordem: $b $MINUS $negMagnitude"
        b < negMagnitude -> "Subtraia os módulos e mantenha o sinal negativo: $MINUS($negMagnitude $MINUS $b)"
        else -> "Números opostos se anulam e resultam em zero"
    }
    return MathProblem(
        id = ProblemIdGenerator.nextId(),
        level = level,
        subTier = subTier,
        operation = OperationType.ADDITION,
        tokens = listOf(
            MathToken.Text(firstText),
            PLUS_TOKEN,
            MathToken.Text(b.toString())
        ),
        plainText = "$firstText $PLUS $b",
        answer = answer,
        hint = hint,
        allowsNegativeAnswer = true
    )
}

private fun buildSubThenAdd(
    level: DifficultyLevel,
    subTier: Int,
    a: Int,
    b: Int,
    c: Int
): MathProblem {
    val answer = a - b + c
    val hint = if (a - b < 0) {
        "Some os positivos primeiro: ($a $PLUS $c) $MINUS $b = ${a + c} $MINUS $b"
    } else {
        "Resolva por etapas: ($a $MINUS $b) = ${a - b}, depois $PLUS $c"
    }
    return MathProblem(
        id = ProblemIdGenerator.nextId(),
        level = level,
        subTier = subTier,
        operation = OperationType.SUBTRACTION,
        tokens = listOf(
            MathToken.Text(a.toString()),
            MINUS_TOKEN,
            MathToken.Text(b.toString()),
            PLUS_TOKEN,
            MathToken.Text(c.toString())
        ),
        plainText = "$a $MINUS $b $PLUS $c",
        answer = answer,
        hint = hint,
        allowsNegativeAnswer = true
    )
}

private fun buildSubThenSub(
    level: DifficultyLevel,
    subTier: Int,
    a: Int,
    b: Int,
    c: Int
): MathProblem {
    val answer = a - b - c
    val totalSubtracted = b + c
    return MathProblem(
        id = ProblemIdGenerator.nextId(),
        level = level,
        subTier = subTier,
        operation = OperationType.SUBTRACTION,
        tokens = listOf(
            MathToken.Text(a.toString()),
            MINUS_TOKEN,
            MathToken.Text(b.toString()),
            MINUS_TOKEN,
            MathToken.Text(c.toString())
        ),
        plainText = "$a $MINUS $b $MINUS $c",
        answer = answer,
        hint = "Agrupe o que vai subtrair: $a $MINUS ($b $PLUS $c) = $a $MINUS $totalSubtracted",
        allowsNegativeAnswer = true
    )
}

private fun buildAddThenSub(
    level: DifficultyLevel,
    subTier: Int,
    a: Int,
    b: Int,
    c: Int
): MathProblem {
    val answer = a + b - c
    return MathProblem(
        id = ProblemIdGenerator.nextId(),
        level = level,
        subTier = subTier,
        operation = OperationType.ADDITION,
        tokens = listOf(
            MathToken.Text(a.toString()),
            PLUS_TOKEN,
            MathToken.Text(b.toString()),
            MINUS_TOKEN,
            MathToken.Text(c.toString())
        ),
        plainText = "$a $PLUS $b $MINUS $c",
        answer = answer,
        hint = "Some primeiro: ($a $PLUS $b) = ${a + b}, depois $MINUS $c",
        allowsNegativeAnswer = true
    )
}

private fun buildAdditionHint(a: Int, b: Int): String {
    if (a < 10 && b < 10) {
        if (a == b) return "Dobro rápido: 2 × $a"
        val big = maxOf(a, b)
        val small = minOf(a, b)
        return if (big + small >= 10) {
            val toTen = 10 - big
            val rem = small - toTen
            if (rem == 0) {
                "Par complementar: $big $PLUS $small fecha exatamente 10"
            } else {
                "Complete 10: $big $PLUS $toTen = 10, depois $PLUS $rem"
            }
        } else {
            "Parta do maior ($big) e some $small unidades"
        }
    }

    if (a >= 100) {
        val bOnes = b % 10
        if (bOnes >= 8) {
            val roundB = ((b / 10) + 1) * 10
            val diff = roundB - b
            return "Arredonde: $a $PLUS $roundB $MINUS $diff"
        }
        val hundreds = (a / 100) * 100
        val remA = a % 100
        return if (remA == 0) {
            "Some direto na centena: $hundreds $PLUS $b"
        } else {
            "Separe a centena: $hundreds $PLUS ($remA $PLUS $b)"
        }
    }

    if (b < 10) {
        val aOnes = a % 10
        val aTens = (a / 10) * 10
        return when {
            aOnes == 0 -> "Dezena exata: junte $b a $a"
            aOnes + b > 10 -> {
                val toNextTen = 10 - aOnes
                val nextTen = a + toNextTen
                val rem = b - toNextTen
                "Complete a dezena: $a $PLUS $toNextTen = $nextTen, depois $PLUS $rem"
            }
            aOnes + b == 10 -> "As unidades ($aOnes $PLUS $b) fecham uma dezena exata"
            else -> "Mantenha $aTens e some as unidades: $aOnes $PLUS $b"
        }
    }

    val aOnes = a % 10
    val bOnes = b % 10
    val aTens = (a / 10) * 10
    val bTens = (b / 10) * 10
    return when {
        bOnes >= 8 -> {
            val roundB = bTens + 10
            val diff = roundB - b
            "Arredonde: $a $PLUS $roundB $MINUS $diff"
        }
        aOnes >= 8 -> {
            val roundA = aTens + 10
            val diff = roundA - a
            "Arredonde: $roundA $PLUS $b $MINUS $diff"
        }
        aOnes == 0 || bOnes == 0 -> "Some as dezenas ($aTens $PLUS $bTens) e mantenha a unidade"
        else -> "Separe dezenas e unidades: ($aTens $PLUS $bTens) $PLUS ($aOnes $PLUS $bOnes)"
    }
}

private fun buildThreeTermAdditionHint(a: Int, b: Int, c: Int): String = when {
    (a % 10) + (c % 10) == 10 -> "Agrupe os que fecham dezena: ($a $PLUS $c) = ${a + c}, depois $PLUS $b"
    (a % 10) + (b % 10) == 10 -> "Agrupe os que fecham dezena: ($a $PLUS $b) = ${a + b}, depois $PLUS $c"
    (b % 10) + (c % 10) == 10 -> "Agrupe os que fecham dezena: ($b $PLUS $c) = ${b + c}, depois $PLUS $a"
    else -> "Some em etapas: ($a $PLUS $b) = ${a + b}, depois $PLUS $c"
}

private fun buildSubtractionHint(a: Int, b: Int): String {
    if (a < b) {
        return "Como $b > $a, inverta e use sinal negativo: $MINUS($b $MINUS $a)"
    }
    if (a == b) {
        return "Números iguais subtraídos resultam em zero"
    }
    if (b < 10) {
        val aOnes = a % 10
        return when {
            aOnes == 0 -> "Desça $b unidades a partir da dezena exata $a"
            b > aOnes -> {
                val ten = a - aOnes
                val rem = b - aOnes
                "Desça até $ten: $a $MINUS $aOnes = $ten, depois $MINUS $rem"
            }
            else -> "Mantenha a dezena (${(a / 10) * 10}) e faça $aOnes $MINUS $b"
        }
    }

    val bOnes = b % 10
    val bTens = (b / 10) * 10
    return when {
        bOnes >= 8 -> {
            val roundB = bTens + 10
            val diff = roundB - b
            "Arredonde: $a $MINUS $roundB $PLUS $diff"
        }
        bOnes == 0 -> "Subtraia apenas as dezenas: $a $MINUS $bTens"
        else -> {
            val afterTens = a - bTens
            "Em etapas: $a $MINUS $bTens = $afterTens, depois $MINUS $bOnes"
        }
    }
}
