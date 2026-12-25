package com.mathpulse.app.domain.generator

import com.mathpulse.app.domain.model.DifficultyLevel
import com.mathpulse.app.domain.model.MathProblem
import com.mathpulse.app.domain.model.MathToken
import com.mathpulse.app.domain.model.OperationType
import kotlin.random.Random

/**
 * Level 3 — Multiplicação.
 *
 * Escalona suavemente do domínio da tabuada (subTier 1) até atalhos mentais
 * rápidos de 2 dígitos (subTier 5), garantindo que todo produto seja resolvível
 * mentalmente em menos de 10 segundos.
 */
object MultiplicationGenerator : ProblemGenerator {

    private val SUB_TIER_5_SMALL_FACTORS = intArrayOf(6, 7, 8, 9, 11, 12)
    private val NEAR_TEN_FACTORS = intArrayOf(19, 21, 29, 31, 39, 41, 49)

    override fun generate(level: DifficultyLevel, subTier: Int, random: Random): MathProblem {
        val tier = subTier.coerceIn(1, 5)
        var a: Int
        var b: Int

        when (tier) {
            1 -> {
                // Tabuada clássica veloz (2..9 × 2..9)
                a = random.nextInt(2, 10)
                b = random.nextInt(2, 10)
            }

            2 -> {
                // Tabuada estendida (3..12 × 3..12)
                a = random.nextInt(3, 13)
                b = random.nextInt(3, 13)
            }

            3 -> {
                // 2 dígitos × 1 dígito (12..25 × 3..9)
                a = random.nextInt(12, 26)
                b = random.nextInt(3, 10)
                if (random.nextInt(100) < 30) {
                    val tmp = a
                    a = b
                    b = tmp
                }
            }

            4 -> {
                // Produtos mentais mais ágeis (13..35 × 4..9 ou 11..19 × 11..15)
                if (random.nextInt(100) < 60) {
                    a = random.nextInt(13, 36)
                    if (a % 10 == 0) a += random.nextInt(1, 5)
                    b = random.nextInt(4, 10)
                    if (random.nextInt(100) < 30) {
                        val tmp = a
                        a = b
                        b = tmp
                    }
                } else {
                    a = random.nextInt(11, 20)
                    b = random.nextInt(11, 16)
                    if (random.nextBoolean()) {
                        val tmp = a
                        a = b
                        b = tmp
                    }
                }
            }

            else -> {
                // subTier 5: atalhos mentais elegantes e produtos 12..49 × 6..12
                val roll = random.nextInt(100)
                when {
                    roll < 12 -> {
                        // Atalho × 25 com múltiplo de 4 (ex.: 25 × 12, 25 × 16)
                        a = 25
                        b = random.nextInt(2, 10) * 4
                    }

                    roll < 24 -> {
                        // Atalho × 15 com par (ex.: 15 × 14, 18 × 15)
                        a = 15
                        b = random.nextInt(4, 13) * 2
                    }

                    roll < 34 -> {
                        // Atalho × 11 (ex.: 11 × 24, 35 × 11)
                        a = 11
                        b = random.nextInt(12, 50)
                    }

                    roll < 44 -> {
                        // Arredondamento próximo de múltiplo de 10 (ex.: 29 × 7, 41 × 8)
                        a = NEAR_TEN_FACTORS[random.nextInt(NEAR_TEN_FACTORS.size)]
                        b = random.nextInt(6, 10)
                    }

                    else -> {
                        // Produtos diretos 12..49 × 6..12 (sem o trivial × 10)
                        b = SUB_TIER_5_SMALL_FACTORS[random.nextInt(SUB_TIER_5_SMALL_FACTORS.size)]
                        a = if (b >= 11) random.nextInt(12, 40) else random.nextInt(12, 50)
                        if (a % 10 == 0) a += random.nextInt(1, 5)
                    }
                }
                if (random.nextInt(100) < 35) {
                    val tmp = a
                    a = b
                    b = tmp
                }
            }
        }

        val answer = a * b
        return MathProblem(
            id = ProblemIdGenerator.nextId(),
            level = level,
            subTier = tier,
            operation = OperationType.MULTIPLICATION,
            tokens = listOf(
                MathToken.Text(a.toString()),
                MathToken.Operator("×"),
                MathToken.Text(b.toString())
            ),
            plainText = "$a × $b",
            answer = answer,
            hint = buildMultiplicationHint(a, b),
            allowsNegativeAnswer = answer < 0
        )
    }

    private fun buildMultiplicationHint(a: Int, b: Int): String = when {
        a == 25 && b % 4 == 0 -> "25 × $b = 100 × ${b / 4}"
        b == 25 && a % 4 == 0 -> "$a × 25 = ${a / 4} × 100"
        a == 25 && b % 2 == 0 -> "25 × $b = 50 × ${b / 2}"
        b == 25 && a % 2 == 0 -> "$a × 25 = ${a / 2} × 50"
        a == 15 && b % 2 == 0 -> "15 × $b = 30 × ${b / 2}"
        b == 15 && a % 2 == 0 -> "$a × 15 = ${a / 2} × 30"
        a % 10 == 0 -> "$a × $b = (${a / 10}×$b) × 10"
        b % 10 == 0 -> "$a × $b = ($a×${b / 10}) × 10"
        a == 11 -> "11 × $b = 10×$b + $b"
        b == 11 -> "$a × 11 = $a×10 + $a"
        a == 12 -> "12 × $b = 10×$b + 2×$b"
        b == 12 -> "$a × 12 = $a×10 + $a×2"
        a == 9 -> "9 × $b = 10×$b − $b"
        b == 9 -> "$a × 9 = $a×10 − $a"
        a >= 19 && a % 10 == 9 -> "$a × $b = ${a + 1}×$b − $b"
        b >= 19 && b % 10 == 9 -> "$a × $b = $a×${b + 1} − $a"
        a >= 10 -> {
            val tens = (a / 10) * 10
            val units = a % 10
            "$a × $b = $tens×$b + $units×$b"
        }

        b >= 10 -> {
            val tens = (b / 10) * 10
            val units = b % 10
            "$a × $b = $a×$tens + $a×$units"
        }

        a == 5 -> "5 × $b = metade de ${b * 10}"
        b == 5 -> "$a × 5 = metade de ${a * 10}"
        a == 2 -> "Dobro de $b"
        b == 2 -> "Dobro de $a"
        a == 4 -> "Dobre $b duas vezes"
        b == 4 -> "Dobre $a duas vezes"
        a == 8 -> "Dobre $b três vezes"
        b == 8 -> "Dobre $a três vezes"
        b > 5 -> {
            val rem = b - 5
            if (rem == 1) "$a × $b = $a×5 + $a" else "$a × $b = $a×5 + $a×$rem"
        }

        a > 5 -> {
            val rem = a - 5
            if (rem == 1) "$a × $b = 5×$b + $b" else "$a × $b = 5×$b + $rem×$b"
        }

        else -> "$a × $b = $a + $a + $a"
    }
}

/**
 * Level 4 — Divisão Exata.
 *
 * Sempre constrói de trás para frente: escolhe divisor b >= 2 e quociente inteiro q,
 * definindo dividendo = b * q. Assim, dividendo ÷ b == q é garantidamente exato,
 * sem resto e sem divisão por zero.
 */
object ExactDivisionGenerator : ProblemGenerator {

    private val MENTAL_DIVISORS = intArrayOf(12, 15, 25)

    override fun generate(level: DifficultyLevel, subTier: Int, random: Random): MathProblem {
        val tier = subTier.coerceIn(1, 5)
        val divisor: Int
        val quotient: Int

        when (tier) {
            1 -> {
                // Divisor 2..9, quociente 2..9
                divisor = random.nextInt(2, 10)
                quotient = random.nextInt(2, 10)
            }

            2 -> {
                // Divisor 3..12, quociente 3..12
                divisor = random.nextInt(3, 13)
                quotient = random.nextInt(3, 13)
            }

            3 -> {
                // Divisor 3..12, quociente 8..20 (ex.: 144 ÷ 12, 135 ÷ 9)
                divisor = random.nextInt(3, 13)
                quotient = random.nextInt(8, 21)
            }

            4 -> {
                // Divisor 4..15, quociente 10..25 + divisão exata negativa ocasional (ex.: -72 ÷ 8 = -9)
                if (random.nextInt(100) < 25) {
                    divisor = random.nextInt(3, 13)
                    quotient = -random.nextInt(4, 16)
                } else {
                    divisor = random.nextInt(4, 16)
                    quotient = if (divisor <= 12) {
                        random.nextInt(10, 26)
                    } else {
                        random.nextInt(10, 19)
                    }
                }
            }

            else -> {
                // subTier 5: divisões mentais por 25/15/12, divisões limpas maiores (5..18 × 12..30) ou negativas
                val roll = random.nextInt(100)
                when {
                    roll < 35 -> {
                        divisor = MENTAL_DIVISORS[random.nextInt(MENTAL_DIVISORS.size)]
                        quotient = when (divisor) {
                            25 -> random.nextInt(4, 25)
                            15 -> random.nextInt(6, 25)
                            else -> random.nextInt(10, 26)
                        }
                    }

                    roll < 50 -> {
                        // Divisão exata negativa mais desafiadora
                        divisor = random.nextInt(4, 16)
                        quotient = -random.nextInt(8, 21)
                    }

                    else -> {
                        // Divisor 5..18, quociente 12..30 (limitado para resolução ágil em <10s)
                        divisor = random.nextInt(5, 19)
                        quotient = if (divisor <= 12) {
                            random.nextInt(12, 31)
                        } else {
                            random.nextInt(12, 21)
                        }
                    }
                }
            }
        }

        val dividend = divisor * quotient
        val isNegative = quotient < 0

        return MathProblem(
            id = ProblemIdGenerator.nextId(),
            level = level,
            subTier = tier,
            operation = OperationType.DIVISION,
            tokens = listOf(
                MathToken.Text(dividend.toString()),
                MathToken.Operator("÷"),
                MathToken.Text(divisor.toString())
            ),
            plainText = "$dividend ÷ $divisor",
            answer = quotient,
            hint = buildDivisionHint(dividend, divisor, quotient),
            allowsNegativeAnswer = isNegative
        )
    }

    private fun buildDivisionHint(dividend: Int, divisor: Int, quotient: Int): String =
        if (quotient < 0) {
            "$divisor × ($quotient) = $dividend"
        } else {
            "$divisor × $quotient = $dividend"
        }
}
