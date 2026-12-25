package com.mathpulse.app.domain.engine

import androidx.compose.runtime.Immutable
import com.mathpulse.app.domain.model.MathProblem
import com.mathpulse.app.domain.model.MathToken
import com.mathpulse.app.domain.model.OperationType
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Structured, number-specific mental math explanation for a [MathProblem].
 * Designed for zero-overhead presentation in Guided Practice, Learning Overlays,
 * and the Mistake Notebook, with direct deep-linking to the Mental Math Academy.
 */
@Immutable
data class ProblemExplanation(
    val strategyName: String,
    val steps: List<String>,
    val shortHint: String,
    val relatedLessonId: String?
)

/**
 * Pure-Kotlin, zero-throw step-by-step mental math explainer engine for MathPulse v2.0.
 *
 * Inspects [MathProblem.solutionSteps], [MathProblem.tokens], [MathProblem.operation],
 * [MathProblem.answer], [MathProblem.plainText], [MathProblem.hint], and
 * [MathProblem.strategyName] to produce concrete PT-BR mental math steps for every
 * operation from integer addition through derivatives and definite integrals.
 */
object ProblemExplainer {

    private const val MINUS = "−"

    fun explain(problem: MathProblem): ProblemExplanation {
        return try {
            val prebuiltSteps = problem.solutionSteps.filter { it.isNotBlank() }
            if (prebuiltSteps.isNotEmpty()) {
                val strategy = problem.strategyName?.takeIf { it.isNotBlank() }
                    ?: defaultStrategyName(problem.operation)
                val hint = problem.hint?.takeIf { it.isNotBlank() }
                    ?: prebuiltSteps.first()
                return ProblemExplanation(
                    strategyName = strategy,
                    steps = prebuiltSteps,
                    shortHint = hint,
                    relatedLessonId = inferLessonId(problem)
                )
            }

            val computed = when (problem.operation) {
                OperationType.ADDITION -> explainAddition(problem)
                OperationType.SUBTRACTION -> explainSubtraction(problem)
                OperationType.MULTIPLICATION -> explainMultiplication(problem)
                OperationType.DIVISION -> explainDivision(problem)
                OperationType.EXPONENT -> explainExponent(problem)
                OperationType.SQUARE_ROOT -> explainSquareRoot(problem)
                OperationType.COMBINED -> explainCombined(problem)
                OperationType.DERIVATIVE -> explainDerivative(problem)
                OperationType.INTEGRAL -> explainIntegral(problem)
            }

            val customStrategy = problem.strategyName?.takeIf { it.isNotBlank() }
            if (customStrategy != null) {
                computed.copy(strategyName = customStrategy)
            } else {
                computed
            }
        } catch (_: Throwable) {
            fallbackExplanation(problem)
        }
    }

    // -------------------------------------------------------------------------
    // ADDITION
    // -------------------------------------------------------------------------

    private fun explainAddition(problem: MathProblem): ProblemExplanation {
        val tokens = problem.tokens

        // 2-term: a + b (including signed a, e.g. −35 + 48)
        if (tokens.size == 3) {
            val a = parseTextTokenInt(tokens[0])
            val op = (tokens[1] as? MathToken.Operator)?.symbol
            val b = parseTextTokenInt(tokens[2])
            if (a != null && b != null && op != null && isPlusOp(op) &&
                a.toLong() + b.toLong() == problem.answer.toLong()
            ) {
                return explainTwoTermAddition(problem, a, b)
            }
        }

        // 3-term: a + b + c or a + b − c
        if (tokens.size == 5) {
            val a = parseTextTokenInt(tokens[0])
            val op1 = (tokens[1] as? MathToken.Operator)?.symbol
            val b = parseTextTokenInt(tokens[2])
            val op2 = (tokens[3] as? MathToken.Operator)?.symbol
            val c = parseTextTokenInt(tokens[4])
            if (a != null && b != null && c != null && op1 != null && op2 != null && isPlusOp(op1)) {
                if (isPlusOp(op2) && a.toLong() + b.toLong() + c.toLong() == problem.answer.toLong()) {
                    return explainThreeTermAddition(problem, a, b, c)
                }
                if (isMinusOp(op2) && a.toLong() + b.toLong() - c.toLong() == problem.answer.toLong()) {
                    return explainAddThenSub(problem, a, b, c)
                }
            }
        }

        return fallbackExplanation(problem, defaultStrategyName(OperationType.ADDITION), "add_left_to_right")
    }

    private fun explainTwoTermAddition(problem: MathProblem, a: Int, b: Int): ProblemExplanation {
        // Signed addition (e.g., −35 + 48 or −50 + 20)
        if (a < 0 || b < 0) {
            return explainSignedAddition(problem, a, b)
        }

        // Check near multiple of 10 (ends in 8 or 9, >= 18) -> Compensação / Arredondamento
        val aNear = a >= 18 && (a % 10 == 8 || a % 10 == 9)
        val bNear = b >= 18 && (b % 10 == 8 || b % 10 == 9)
        if (aNear || bNear) {
            // Prefer rounding whichever is closer to the next ten (9 over 8), defaulting to b
            val roundB = when {
                aNear && bNear -> (b % 10) >= (a % 10)
                bNear -> true
                else -> false
            }
            val target = if (roundB) b else a
            val other = if (roundB) a else b
            val rounded = ((target / 10) + 1) * 10
            val diff = rounded - target
            val partial = other.toLong() + rounded.toLong()
            val steps = listOf(
                "Arredonde $target para $rounded (somando +$diff)",
                "Some com o número redondo: $other + $rounded = $partial",
                "Compense devolvendo $diff: $partial $MINUS $diff = ${problem.answer}"
            )
            return ProblemExplanation(
                strategyName = "Compensação / Arredondamento",
                steps = steps,
                shortHint = resolveShortHint(problem, "Arredonde: $other + $rounded $MINUS $diff"),
                relatedLessonId = "add_compensation"
            )
        }

        // Default: Soma da Esquerda para a Direita
        val steps = buildList(4) {
            when {
                a < 10 && b < 10 -> {
                    if (a == b) {
                        add("Reconheça o dobro rápido: $a + $a = 2 × $a")
                        add("Resultado: ${problem.answer}")
                    } else {
                        val big = maxOf(a, b)
                        val small = minOf(a, b)
                        if (big + small >= 10) {
                            val toTen = 10 - big
                            val rem = small - toTen
                            if (rem == 0) {
                                add("$big e $small formam um par complementar que fecha 10")
                                add("Resultado: $big + $small = 10")
                            } else {
                                add("Parta do maior ($big) e complete 10: $big + $toTen = 10")
                                add("Some o que sobrou ($small $MINUS $toTen = $rem): 10 + $rem = ${problem.answer}")
                            }
                        } else {
                            add("Parta do maior valor ($big) e avance $small unidades")
                            add("Resultado: $big + $small = ${problem.answer}")
                        }
                    }
                }

                b < 10 -> {
                    val aOnes = a % 10
                    val aBase = (a / 10) * 10
                    when {
                        aOnes == 0 -> {
                            add("$a é dezena exata — basta juntar $b nas unidades")
                            add("$a + $b = ${problem.answer}")
                        }
                        aOnes + b > 10 -> {
                            val toNextTen = 10 - aOnes
                            val nextTen = a + toNextTen
                            val rem = b - toNextTen
                            add("Complete a dezena em $nextTen: $a + $toNextTen = $nextTen")
                            add("Some o restante ($b $MINUS $toNextTen = $rem): $nextTen + $rem = ${problem.answer}")
                        }
                        aOnes + b == 10 -> {
                            add("As unidades fecham uma dezena exata: $aOnes + $b = 10")
                            add("Junte com $aBase: $aBase + 10 = ${problem.answer}")
                        }
                        else -> {
                            add("Mantenha $aBase e some as unidades: $aOnes + $b = ${aOnes + b}")
                            add("Resultado: $aBase + ${aOnes + b} = ${problem.answer}")
                        }
                    }
                }

                a < 10 -> {
                    val bOnes = b % 10
                    val bBase = (b / 10) * 10
                    add("Comece pelo maior valor pela comutatividade: $b + $a")
                    if (bOnes + a > 10) {
                        val toNextTen = 10 - bOnes
                        val nextTen = b + toNextTen
                        val rem = a - toNextTen
                        add("Complete a dezena: $b + $toNextTen = $nextTen, depois + $rem = ${problem.answer}")
                    } else {
                        add("Mantenha $bBase e some as unidades ($bOnes + $a = ${bOnes + a}) → ${problem.answer}")
                    }
                }

                else -> {
                    // Both >= 10: decompose b left-to-right (hundreds, tens, units)
                    val bHundreds = (b / 100) * 100
                    val bTens = ((b % 100) / 10) * 10
                    val bOnes = b % 10
                    when {
                        bHundreds > 0 -> {
                            val parts = buildDecompositionLabel(bHundreds, bTens, bOnes)
                            add("Decomponha $b da esquerda para a direita: $parts")
                            var acc = a.toLong() + bHundreds
                            if (bTens > 0) {
                                val prev = acc
                                acc += bTens
                                add("Some centenas e dezenas: $a + $bHundreds = $prev → + $bTens = $acc")
                            } else {
                                add("Some as centenas: $a + $bHundreds = $acc")
                            }
                            if (bOnes > 0) {
                                add("Finalize com as unidades: $acc + $bOnes = ${problem.answer}")
                            }
                        }

                        bOnes == 0 -> {
                            add("$b é dezena exata — some direto nas dezenas de $a")
                            add("$a + $b = ${problem.answer}")
                        }

                        a % 10 == 0 -> {
                            val afterTens = a.toLong() + bTens
                            add("Some as dezenas primeiro: $a + $bTens = $afterTens")
                            add("Junte a unidade $bOnes: $afterTens + $bOnes = ${problem.answer}")
                        }

                        else -> {
                            val afterTens = a.toLong() + bTens
                            add("Separe $b em dezenas e unidades: $bTens + $bOnes")
                            add("Some primeiro as dezenas: $a + $bTens = $afterTens")
                            add("Finalize somando as unidades: $afterTens + $bOnes = ${problem.answer}")
                        }
                    }
                }
            }
        }

        val fallbackHint = if (a >= 10 && b >= 10) {
            val bTens = (b / 10) * 10
            val bOnes = b % 10
            "Da esquerda para a direita: $a + $bTens = ${a + bTens}, depois + $bOnes"
        } else {
            "$a + $b = ${problem.answer}"
        }

        return ProblemExplanation(
            strategyName = "Soma da Esquerda para a Direita",
            steps = steps,
            shortHint = resolveShortHint(problem, fallbackHint),
            relatedLessonId = "add_left_to_right"
        )
    }

    private fun explainSignedAddition(problem: MathProblem, a: Int, b: Int): ProblemExplanation {
        val steps = buildList(3) {
            when {
                a < 0 && b >= 0 -> {
                    val magA = absLong(a)
                    val bLong = b.toLong()
                    when {
                        bLong > magA -> {
                            add("Sinais opostos com maior módulo positivo ($bLong > $magA)")
                            add("Inverta para uma subtração positiva: $bLong $MINUS $magA = ${problem.answer}")
                        }
                        bLong < magA -> {
                            val diff = magA - bLong
                            add("Sinais opostos com maior módulo negativo ($magA > $bLong): resultado negativo")
                            add("Subtraia os módulos: $magA $MINUS $bLong = $diff")
                            add("Aplique o sinal negativo: ${problem.answer}")
                        }
                        else -> {
                            add("${fmt(a)} e $b são números opostos de mesmo módulo")
                            add("Números opostos se anulam exatamente: 0")
                        }
                    }
                }

                a >= 0 && b < 0 -> {
                    val magB = absLong(b)
                    val aLong = a.toLong()
                    if (aLong >= magB) {
                        add("Somar um negativo equivale a subtrair: $aLong $MINUS $magB")
                        add("Resultado: ${problem.answer}")
                    } else {
                        val diff = magB - aLong
                        add("Como o resultado é negativo ($magB > $aLong), inverta a diferença")
                        add("$magB $MINUS $aLong = $diff → aplique o sinal $MINUS: ${problem.answer}")
                    }
                }

                else -> {
                    val magA = absLong(a)
                    val magB = absLong(b)
                    add("Sinais iguais negativos: some os módulos e mantenha o sinal $MINUS")
                    add("$magA + $magB = ${magA + magB} → resultado: ${problem.answer}")
                }
            }
        }
        return ProblemExplanation(
            strategyName = if (problem.answer < 0) "Inversão de Sinal" else "Soma com Sinais Opostos",
            steps = steps,
            shortHint = resolveShortHint(problem, steps.first()),
            relatedLessonId = "sub_negatives"
        )
    }

    private fun explainThreeTermAddition(problem: MathProblem, a: Int, b: Int, c: Int): ProblemExplanation {
        val steps = buildList(3) {
            val aOnes = a % 10
            val bOnes = b % 10
            val cOnes = c % 10
            when {
                a >= 0 && c >= 0 && aOnes != 0 && aOnes + cOnes == 10 -> {
                    val pair = a.toLong() + c.toLong()
                    add("Agrupe o par que fecha dezena exata: $a + $c = $pair")
                    add("Some o termo restante ($b): $pair + $b = ${problem.answer}")
                }
                a >= 0 && b >= 0 && aOnes != 0 && aOnes + bOnes == 10 -> {
                    val pair = a.toLong() + b.toLong()
                    add("Agrupe o par que fecha dezena exata: $a + $b = $pair")
                    add("Some o termo restante ($c): $pair + $c = ${problem.answer}")
                }
                b >= 0 && c >= 0 && bOnes != 0 && bOnes + cOnes == 10 -> {
                    val pair = b.toLong() + c.toLong()
                    add("Agrupe o par que fecha dezena exata: $b + $c = $pair")
                    add("Some o termo restante ($a): $pair + $a = ${problem.answer}")
                }
                else -> {
                    val firstTwo = a.toLong() + b.toLong()
                    add("Some primeiro os dois termos iniciais: $a + $b = $firstTwo")
                    if (c >= 10 && c % 10 != 0) {
                        val cTens = (c / 10) * 10
                        val cOnesPart = c % 10
                        add("Decomponha +$c em +$cTens e +$cOnesPart: $firstTwo + $cTens = ${firstTwo + cTens}")
                        add("Finalize com a unidade: ${firstTwo + cTens} + $cOnesPart = ${problem.answer}")
                    } else {
                        add("Adicione o terceiro termo: $firstTwo + $c = ${problem.answer}")
                    }
                }
            }
        }
        return ProblemExplanation(
            strategyName = "Soma da Esquerda para a Direita",
            steps = steps,
            shortHint = resolveShortHint(problem, "Agrupe em etapas até ${problem.answer}"),
            relatedLessonId = "add_left_to_right"
        )
    }

    private fun explainAddThenSub(problem: MathProblem, a: Int, b: Int, c: Int): ProblemExplanation {
        val sumAB = a.toLong() + b.toLong()
        return if (problem.answer < 0) {
            val invDiff = c.toLong() - sumAB
            val steps = listOf(
                "Some primeiro os termos positivos: $a + $b = $sumAB",
                "Como o resultado é negativo ($c > $sumAB), calcule o módulo invertido: $c $MINUS $sumAB = $invDiff",
                "Aplique o sinal negativo: ${problem.answer}"
            )
            ProblemExplanation(
                strategyName = "Inversão de Sinal",
                steps = steps,
                shortHint = resolveShortHint(problem, "Some $a + $b = $sumAB, depois inverta: $MINUS($c $MINUS $sumAB)"),
                relatedLessonId = "sub_negatives"
            )
        } else {
            val steps = listOf(
                "Resolva a soma inicial da esquerda para a direita: $a + $b = $sumAB",
                "Subtraia o terceiro termo: $sumAB $MINUS $c = ${problem.answer}"
            )
            ProblemExplanation(
                strategyName = "Soma da Esquerda para a Direita",
                steps = steps,
                shortHint = resolveShortHint(problem, "($a + $b) = $sumAB, depois $MINUS $c"),
                relatedLessonId = "add_left_to_right"
            )
        }
    }

    // -------------------------------------------------------------------------
    // SUBTRACTION
    // -------------------------------------------------------------------------

    private fun explainSubtraction(problem: MathProblem): ProblemExplanation {
        val tokens = problem.tokens

        // 2-term: a − b (including negative-start −a − b)
        if (tokens.size == 3) {
            val a = parseTextTokenInt(tokens[0])
            val op = (tokens[1] as? MathToken.Operator)?.symbol
            val b = parseTextTokenInt(tokens[2])
            if (a != null && b != null && op != null && isMinusOp(op) &&
                a.toLong() - b.toLong() == problem.answer.toLong()
            ) {
                return explainTwoTermSubtraction(problem, a, b)
            }
        }

        // 3-term: a − b + c or a − b − c
        if (tokens.size == 5) {
            val a = parseTextTokenInt(tokens[0])
            val op1 = (tokens[1] as? MathToken.Operator)?.symbol
            val b = parseTextTokenInt(tokens[2])
            val op2 = (tokens[3] as? MathToken.Operator)?.symbol
            val c = parseTextTokenInt(tokens[4])
            if (a != null && b != null && c != null && op1 != null && op2 != null && isMinusOp(op1)) {
                if (isPlusOp(op2) && a.toLong() - b.toLong() + c.toLong() == problem.answer.toLong()) {
                    return explainSubThenAdd(problem, a, b, c)
                }
                if (isMinusOp(op2) && a.toLong() - b.toLong() - c.toLong() == problem.answer.toLong()) {
                    return explainSubThenSub(problem, a, b, c)
                }
            }
        }

        // Generic negative fallback preserving required strategy
        if (problem.answer < 0) {
            val steps = buildList(3) {
                add("Como o resultado é negativo, calcule o módulo invertido e aplique o sinal $MINUS")
                problem.hint?.takeIf { it.isNotBlank() }?.let { add(it) }
                add("Resultado final: ${problem.answer}")
            }
            return ProblemExplanation(
                strategyName = "Inversão de Sinal",
                steps = steps,
                shortHint = resolveShortHint(problem, steps.first()),
                relatedLessonId = "sub_negatives"
            )
        }

        return fallbackExplanation(problem, defaultStrategyName(OperationType.SUBTRACTION), "sub_count_up")
    }

    private fun explainTwoTermSubtraction(problem: MathProblem, a: Int, b: Int): ProblemExplanation {
        // 1. Negative answer -> Inversão de Sinal
        if (problem.answer < 0) {
            val steps = if (a < 0 && b >= 0) {
                val magA = absLong(a)
                val sumMag = magA + b.toLong()
                listOf(
                    "Como os dois termos são negativos, some os módulos e aplique o sinal $MINUS",
                    "Some os módulos: $magA + $b = $sumMag",
                    "Aplique o sinal negativo: ${problem.answer}"
                )
            } else {
                val inv = b.toLong() - a.toLong()
                listOf(
                    "Como o resultado é negativo, calcule o módulo invertido e aplique o sinal $MINUS",
                    "Inverta a subtração: ${fmt(b)} $MINUS ${fmtWrapped(a)} = $inv",
                    "Aplique o sinal negativo: ${problem.answer}"
                )
            }
            return ProblemExplanation(
                strategyName = "Inversão de Sinal",
                steps = steps,
                shortHint = resolveShortHint(problem, "Inverta o módulo e aplique o sinal $MINUS → ${problem.answer}"),
                relatedLessonId = "sub_negatives"
            )
        }

        // Equal operands -> 0
        if (a == b) {
            return ProblemExplanation(
                strategyName = "Ponte na Dezena / Decomposição",
                steps = listOf(
                    "Os dois números são idênticos (${fmt(a)} e ${fmt(b)})",
                    "A diferença entre números iguais é sempre 0"
                ),
                shortHint = resolveShortHint(problem, "Números iguais subtraídos resultam em 0"),
                relatedLessonId = "sub_count_up"
            )
        }

        // Subtracting a negative (a − (−k) = a + k)
        if (b < 0) {
            val magB = absLong(b)
            return ProblemExplanation(
                strategyName = "Inversão de Sinal",
                steps = listOf(
                    "Subtrair um número negativo equivale a somar seu módulo",
                    "${fmt(a)} + $magB = ${problem.answer}"
                ),
                shortHint = resolveShortHint(problem, "${fmt(a)} + $magB = ${problem.answer}"),
                relatedLessonId = "sub_negatives"
            )
        }

        // 2. Subtrahend ends in 7, 8, or 9 (>= 17) -> Arredondamento do Subtraendo
        if (b >= 17 && (b % 10 == 7 || b % 10 == 8 || b % 10 == 9)) {
            val rounded = ((b / 10) + 1) * 10
            val comp = rounded - b
            val partial = a.toLong() - rounded.toLong()
            val steps = listOf(
                "Arredonde o subtraendo $b para $rounded (+$comp)",
                "Subtraia a dezena exata: $a $MINUS $rounded = ${fmtLong(partial)}",
                "Compense devolvendo os $comp subtraídos a mais: ${fmtLong(partial)} + $comp = ${problem.answer}"
            )
            return ProblemExplanation(
                strategyName = "Arredondamento do Subtraendo",
                steps = steps,
                shortHint = resolveShortHint(problem, "Arredonde: $a $MINUS $rounded + $comp"),
                relatedLessonId = "sub_rounding"
            )
        }

        // 3. Default -> Ponte na Dezena / Decomposição
        val steps = buildList(3) {
            if (b < 10) {
                val aOnes = a % 10
                val aTens = (a / 10) * 10
                when {
                    aOnes == 0 -> {
                        add("Parta da dezena exata $a e recue $b unidades")
                        add("$a $MINUS $b = ${problem.answer}")
                    }
                    b > aOnes -> {
                        val ten = a - aOnes
                        val rem = b - aOnes
                        add("Faça ponte na dezena $ten: $a $MINUS $aOnes = $ten")
                        add("Recue o restante ($b $MINUS $aOnes = $rem): $ten $MINUS $rem = ${problem.answer}")
                    }
                    else -> {
                        add("Mantenha $aTens e subtraia as unidades: $aOnes $MINUS $b = ${aOnes - b}")
                        add("Resultado: $aTens + ${aOnes - b} = ${problem.answer}")
                    }
                }
            } else {
                val bTens = (b / 10) * 10
                val bOnes = b % 10
                when {
                    bOnes == 0 -> {
                        add("$b é dezena exata — subtraia direto nas dezenas")
                        add("$a $MINUS $b = ${problem.answer}")
                    }
                    (a % 10) < bOnes -> {
                        // Count-up bridge (Ponte na Dezena): since a >= b and a%10 < b%10, a >= nextTen always holds
                        val nextTen = bTens + 10
                        val jump1 = nextTen - b
                        val jump2 = a - nextTen
                        add("Conte para frente de $b até a dezena $nextTen: +$jump1")
                        add("Avance de $nextTen até $a: +$jump2")
                        add("Some os dois saltos: $jump1 + $jump2 = ${problem.answer}")
                    }
                    else -> {
                        val afterTens = a - bTens
                        add("Decomponha $b em dezenas e unidades: $bTens + $bOnes")
                        add("Subtraia as dezenas: $a $MINUS $bTens = $afterTens")
                        add("Subtraia as unidades: $afterTens $MINUS $bOnes = ${problem.answer}")
                    }
                }
            }
        }
        return ProblemExplanation(
            strategyName = "Ponte na Dezena / Decomposição",
            steps = steps,
            shortHint = resolveShortHint(problem, steps.first()),
            relatedLessonId = "sub_count_up"
        )
    }

    private fun explainSubThenAdd(problem: MathProblem, a: Int, b: Int, c: Int): ProblemExplanation {
        if (problem.answer < 0) {
            val posSum = a.toLong() + c.toLong()
            val inv = b.toLong() - posSum
            val steps = listOf(
                "Como o resultado é negativo, calcule o módulo invertido e aplique o sinal $MINUS",
                "Some os positivos ($a + $c = $posSum) e inverta: $b $MINUS $posSum = $inv",
                "Aplique o sinal negativo: ${problem.answer}"
            )
            return ProblemExplanation(
                strategyName = "Inversão de Sinal",
                steps = steps,
                shortHint = resolveShortHint(problem, "Some positivos ($a + $c = $posSum) e inverta: $MINUS($b $MINUS $posSum)"),
                relatedLessonId = "sub_negatives"
            )
        }

        val steps = if (a < b) {
            val posSum = a.toLong() + c.toLong()
            listOf(
                "Agrupe os positivos primeiro para evitar negativos intermediários: $a + $c = $posSum",
                "Subtraia $b do total: $posSum $MINUS $b = ${problem.answer}"
            )
        } else {
            val first = a.toLong() - b.toLong()
            listOf(
                "Resolva a subtração inicial: $a $MINUS $b = $first",
                "Some o termo final: $first + $c = ${problem.answer}"
            )
        }
        return ProblemExplanation(
            strategyName = "Ponte na Dezena / Decomposição",
            steps = steps,
            shortHint = resolveShortHint(problem, steps.first()),
            relatedLessonId = "sub_count_up"
        )
    }

    private fun explainSubThenSub(problem: MathProblem, a: Int, b: Int, c: Int): ProblemExplanation {
        val totalSub = b.toLong() + c.toLong()
        if (problem.answer < 0) {
            val inv = totalSub - a.toLong()
            val steps = listOf(
                "Agrupe o total subtraído: $b + $c = $totalSub",
                "Como o resultado é negativo ($totalSub > $a), calcule o módulo invertido: $totalSub $MINUS $a = $inv",
                "Aplique o sinal negativo: ${problem.answer}"
            )
            return ProblemExplanation(
                strategyName = "Inversão de Sinal",
                steps = steps,
                shortHint = resolveShortHint(problem, "Agrupe: $a $MINUS $totalSub = ${problem.answer}"),
                relatedLessonId = "sub_negatives"
            )
        }

        if (totalSub >= 17L && (totalSub % 10L in 7L..9L)) {
            val rounded = ((totalSub / 10L) + 1L) * 10L
            val comp = rounded - totalSub
            val partial = a.toLong() - rounded
            val steps = listOf(
                "Agrupe o que será subtraído: $b + $c = $totalSub",
                "Arredonde $totalSub para $rounded: $a $MINUS $rounded = ${fmtLong(partial)}",
                "Devolva +$comp: ${fmtLong(partial)} + $comp = ${problem.answer}"
            )
            return ProblemExplanation(
                strategyName = "Arredondamento do Subtraendo",
                steps = steps,
                shortHint = resolveShortHint(problem, "$a $MINUS ($b + $c) = $a $MINUS $totalSub"),
                relatedLessonId = "sub_rounding"
            )
        }

        val steps = listOf(
            "Agrupe tudo que vai subtrair: $b + $c = $totalSub",
            "Faça uma única subtração: $a $MINUS $totalSub = ${problem.answer}"
        )
        return ProblemExplanation(
            strategyName = "Ponte na Dezena / Decomposição",
            steps = steps,
            shortHint = resolveShortHint(problem, "$a $MINUS ($b + $c) = $a $MINUS $totalSub"),
            relatedLessonId = "sub_count_up"
        )
    }

    // -------------------------------------------------------------------------
    // MULTIPLICATION
    // -------------------------------------------------------------------------

    private fun explainMultiplication(problem: MathProblem): ProblemExplanation {
        val tokens = problem.tokens
        if (tokens.size != 3) {
            return fallbackExplanation(problem, "Distributiva Mental", "mul_distributive")
        }
        val a = parseTextTokenInt(tokens[0])
        val op = (tokens[1] as? MathToken.Operator)?.symbol
        val b = parseTextTokenInt(tokens[2])
        if (a == null || b == null || op == null || !isMultOp(op) ||
            a.toLong() * b.toLong() != problem.answer.toLong()
        ) {
            return fallbackExplanation(problem, "Distributiva Mental", "mul_distributive")
        }

        if (a == 0 || b == 0) {
            return ProblemExplanation(
                strategyName = "Propriedade do Zero",
                steps = listOf("Qualquer número multiplicado por 0 resulta em 0", "Resultado: 0"),
                shortHint = resolveShortHint(problem, "Produto por 0 é sempre 0"),
                relatedLessonId = "mul_distributive"
            )
        }

        val absA = absLong(a)
        val absB = absLong(b)
        val absAns = absA * absB
        val isNegative = problem.answer < 0

        fun finish(strategy: String, lessonId: String, defaultHint: String, rawSteps: List<String>): ProblemExplanation {
            val finalSteps = if (isNegative) {
                rawSteps + "Sinais diferentes → resultado negativo: ${problem.answer}"
            } else {
                rawSteps
            }
            return ProblemExplanation(
                strategyName = strategy,
                steps = finalSteps,
                shortHint = resolveShortHint(problem, defaultHint),
                relatedLessonId = lessonId
            )
        }

        if (absA == 1L || absB == 1L) {
            val other = if (absA == 1L) absB else absA
            return finish(
                strategy = "Elemento Neutro",
                lessonId = "mul_distributive",
                defaultHint = "Multiplicar por 1 mantém o valor ($other)",
                rawSteps = listOf(
                    "Multiplicar por 1 mantém o outro fator inalterado",
                    "Resultado: $other"
                )
            )
        }

        // 1. × 25 shortcut (mul_double_halve)
        if (absA == 25L || absB == 25L) {
            val other = if (absA == 25L) absB else absA
            val steps = when {
                other % 4L == 0L -> {
                    val q = other / 4L
                    listOf(
                        "Troque × 25 por × 100 ÷ 4 (dobre 25 duas vezes: 25 → 50 → 100)",
                        "Divida $other por 4: $other ÷ 4 = $q",
                        "Multiplique por 100: $q × 100 = $absAns"
                    )
                }
                other % 2L == 0L -> {
                    val half = other / 2L
                    listOf(
                        "Dobre 25 para 50 e divida $other por 2 ($other ÷ 2 = $half)",
                        "Multiplique por 50: $half × 50 = $absAns"
                    )
                }
                else -> {
                    val q = other / 4L
                    val rem = other % 4L
                    if (q > 0L) {
                        val mult4 = q * 4L
                        listOf(
                            "Separe $other em múltiplo de 4 mais resto: $mult4 + $rem",
                            "$mult4 × 25 = ${q * 100L} e $rem × 25 = ${rem * 25L}",
                            "Some: ${q * 100L} + ${rem * 25L} = $absAns"
                        )
                    } else {
                        listOf(
                            "Some blocos de 25 ($other vezes): pense em moedas de 25 centavos",
                            "25 × $other = $absAns"
                        )
                    }
                }
            }
            return finish(
                strategy = "Atalho × 25 (Dobrar e Dividir)",
                lessonId = "mul_double_halve",
                defaultHint = "25 × $other = 100 × ($other ÷ 4)",
                rawSteps = steps
            )
        }

        // 2. × 11 shortcut (mul_distributive)
        if (absA == 11L || absB == 11L) {
            val other = if (absA == 11L) absB else absA
            val tenTimes = other * 10L
            return finish(
                strategy = "Atalho × 11 (Distributiva)",
                lessonId = "mul_distributive",
                defaultHint = "11 × $other = 10 × $other + $other",
                rawSteps = listOf(
                    "Separe 11 em 10 + 1",
                    "Multiplique por 10: $other × 10 = $tenTimes",
                    "Some mais uma vez o fator: $tenTimes + $other = $absAns"
                )
            )
        }

        // 3. Even × multiple of 5 (not multiple of 10, e.g. 5, 15, 35, 45) -> Dobrar e Dividir por 2
        val aIsOddFive = absA % 5L == 0L && absA % 10L != 0L
        val bIsOddFive = absB % 5L == 0L && absB % 10L != 0L
        if ((aIsOddFive && absB % 2L == 0L) || (bIsOddFive && absA % 2L == 0L)) {
            val mult5 = if (aIsOddFive) absA else absB
            val even = if (aIsOddFive) absB else absA
            val doubled = mult5 * 2L
            val halved = even / 2L
            return finish(
                strategy = "Dobrar e Dividir por 2",
                lessonId = "mul_double_halve",
                defaultHint = "$mult5 × $even = $doubled × $halved",
                rawSteps = listOf(
                    "Dobre $mult5 (→ $doubled) e divida $even por 2 (→ $halved)",
                    "Reescreva o produto com o múltiplo de 10: $doubled × $halved",
                    "Calcule direto: $doubled × $halved = $absAns"
                )
            )
        }

        // 4. Near-ten ending in 9 (× 9, 19, 29, 39, 49...)
        val aEnds9 = absA % 10L == 9L
        val bEnds9 = absB % 10L == 9L
        if (aEnds9 || bEnds9) {
            val near = when {
                aEnds9 && bEnds9 -> maxOf(absA, absB)
                aEnds9 -> absA
                else -> absB
            }
            val other = if (near == absA) absB else absA
            val roundTen = near + 1L
            val roundProd = roundTen * other
            return finish(
                strategy = "Arredondamento & Compensação",
                lessonId = "mul_distributive",
                defaultHint = "$near × $other = $roundTen × $other $MINUS $other",
                rawSteps = listOf(
                    "Reescreva $near como $roundTen $MINUS 1",
                    "Multiplique pela dezena exata: $roundTen × $other = $roundProd",
                    "Subtraia 1 × $other: $roundProd $MINUS $other = $absAns"
                )
            )
        }

        // 5. Multiple of 10
        if (absA % 10L == 0L || absB % 10L == 0L) {
            val tenFactor = if (absA % 10L == 0L) absA else absB
            val other = if (absA % 10L == 0L) absB else absA
            val lead = tenFactor / 10L
            val core = lead * other
            return finish(
                strategy = "Atalho da Dezena",
                lessonId = "mul_distributive",
                defaultHint = "$tenFactor × $other = ($lead × $other) × 10",
                rawSteps = listOf(
                    "Multiplique sem o zero: $lead × $other = $core",
                    "Recoloque o zero (× 10): $core × 10 = $absAns"
                )
            )
        }

        // 6. Default Distributiva Mental when at least one factor >= 10
        if (absA >= 10L || absB >= 10L) {
            // If only one factor >= 10, decompose it (e.g. 14 × 6 -> split 14 into 10 + 4).
            // If both >= 10, decompose the smaller factor so the partial products stay smaller.
            val split: Long
            val other: Long
            if (absA >= 10L && absB >= 10L) {
                if (absA <= absB) {
                    split = absA
                    other = absB
                } else {
                    split = absB
                    other = absA
                }
            } else if (absA >= 10L) {
                split = absA
                other = absB
            } else {
                split = absB
                other = absA
            }
            val tens = (split / 10L) * 10L
            val units = split % 10L
            val p1 = tens * other
            val p2 = units * other
            return finish(
                strategy = "Distributiva Mental",
                lessonId = "mul_distributive",
                defaultHint = "$split × $other = $tens × $other + $units × $other",
                rawSteps = listOf(
                    "Separe $split em $tens + $units",
                    "$tens × $other = $p1 e $units × $other = $p2",
                    "Some: $p1 + $p2 = $absAns"
                )
            )
        }

        // 7. Single-digit fast shortcuts (× 5, × 4, × 8, × 2)
        if (absA == 5L || absB == 5L) {
            val other = if (absA == 5L) absB else absA
            return finish(
                strategy = "Atalho × 5",
                lessonId = "mul_double_halve",
                defaultHint = "5 × $other = metade de ${other * 10L}",
                rawSteps = listOf(
                    "Multiplique por 10: $other × 10 = ${other * 10L}",
                    "Divida por 2: ${other * 10L} ÷ 2 = $absAns"
                )
            )
        }

        if (absA == 4L || absB == 4L) {
            val other = if (absA == 4L) absB else absA
            return finish(
                strategy = "Dobros Sucessivos (× 4)",
                lessonId = "mul_double_halve",
                defaultHint = "Dobre $other duas vezes",
                rawSteps = listOf(
                    "Para multiplicar por 4, dobre duas vezes",
                    "1º dobro: $other × 2 = ${other * 2L}",
                    "2º dobro: ${other * 2L} × 2 = $absAns"
                )
            )
        }

        if (absA == 8L || absB == 8L) {
            val other = if (absA == 8L) absB else absA
            return finish(
                strategy = "Dobros Sucessivos (× 8)",
                lessonId = "mul_double_halve",
                defaultHint = "Dobre $other três vezes",
                rawSteps = listOf(
                    "Para multiplicar por 8, dobre três vezes",
                    "$other → ${other * 2L} → ${other * 4L} → $absAns"
                )
            )
        }

        if (absA == 2L || absB == 2L) {
            val other = if (absA == 2L) absB else absA
            return finish(
                strategy = "Dobro Rápido",
                lessonId = "mul_double_halve",
                defaultHint = "Dobro de $other",
                rawSteps = listOf(
                    "Multiplicar por 2 equivale a somar o número com ele mesmo",
                    "$other + $other = $absAns"
                )
            )
        }

        // Remaining single-digit products (e.g. 7 × 6, 7 × 3, 6 × 3, 3 × 3) via 5-anchor distributive
        val big = maxOf(absA, absB)
        val small = minOf(absA, absB)
        return if (big > 5L) {
            val rem = big - 5L
            val p1 = 5L * small
            val p2 = rem * small
            finish(
                strategy = "Distributiva Mental",
                lessonId = "mul_distributive",
                defaultHint = "$big × $small = 5 × $small + $rem × $small",
                rawSteps = listOf(
                    "Separe $big em 5 + $rem",
                    "5 × $small = $p1 e $rem × $small = $p2",
                    "Some: $p1 + $p2 = $absAns"
                )
            )
        } else {
            finish(
                strategy = "Distributiva Mental",
                lessonId = "mul_distributive",
                defaultHint = "$absA × $absB = $absAns",
                rawSteps = listOf(
                    "Some o fator $big repetido $small vezes (tabuada base)",
                    "$absA × $absB = $absAns"
                )
            )
        }
    }

    // -------------------------------------------------------------------------
    // DIVISION
    // -------------------------------------------------------------------------

    private fun explainDivision(problem: MathProblem): ProblemExplanation {
        val tokens = problem.tokens
        if (tokens.size != 3) {
            return fallbackExplanation(problem, "Pensamento Inverso & Blocos", "div_chunking")
        }
        val dividend = parseTextTokenInt(tokens[0])
        val op = (tokens[1] as? MathToken.Operator)?.symbol
        val divisor = parseTextTokenInt(tokens[2])
        if (dividend == null || divisor == null || divisor == 0 || op == null || !isDivOp(op)) {
            return fallbackExplanation(problem, "Pensamento Inverso & Blocos", "div_chunking")
        }
        val expectedDividend = divisor.toLong() * problem.answer.toLong()
        if (expectedDividend != dividend.toLong()) {
            return fallbackExplanation(problem, "Pensamento Inverso & Blocos", "div_chunking")
        }

        val absDiv = absLong(divisor)
        val absNum = absLong(dividend)
        val absQ = absLong(problem.answer)
        val isNegative = problem.answer < 0
        val verification = "${fmt(divisor)} × ${fmtWrapped(problem.answer)} = ${fmt(dividend)}"

        if (dividend == 0) {
            return ProblemExplanation(
                strategyName = "Pensamento Inverso & Blocos",
                steps = listOf("Zero dividido por qualquer número diferente de zero é 0", "Prova real: $verification"),
                shortHint = resolveShortHint(problem, verification),
                relatedLessonId = "div_chunking"
            )
        }

        // Halving / shortcut divisors: 4, 5, 8, 25 -> div_halving_shortcuts
        when (absDiv) {
            4L -> {
                val half1 = absNum / 2L
                val steps = buildList(3) {
                    add("Dividir por 4 equivale a tirar a metade duas vezes")
                    add("1ª metade: $absNum ÷ 2 = $half1 → 2ª metade: $half1 ÷ 2 = $absQ")
                    if (isNegative) {
                        add("Aplique o sinal negativo (${problem.answer}). Prova real: $verification")
                    } else {
                        add("Prova real: $verification")
                    }
                }
                return ProblemExplanation(
                    strategyName = "Metades Sucessivas (÷ 4)",
                    steps = steps,
                    shortHint = resolveShortHint(problem, verification),
                    relatedLessonId = "div_halving_shortcuts"
                )
            }

            8L -> {
                val h1 = absNum / 2L
                val h2 = h1 / 2L
                val steps = buildList(3) {
                    add("Dividir por 8 equivale a tirar a metade três vezes")
                    add("Metades sucessivas: $absNum → $h1 → $h2 → $absQ")
                    if (isNegative) {
                        add("Aplique o sinal negativo (${problem.answer}). Prova real: $verification")
                    } else {
                        add("Prova real: $verification")
                    }
                }
                return ProblemExplanation(
                    strategyName = "Metades Sucessivas (÷ 8)",
                    steps = steps,
                    shortHint = resolveShortHint(problem, verification),
                    relatedLessonId = "div_halving_shortcuts"
                )
            }

            5L -> {
                val doubled = absNum * 2L
                val steps = buildList(3) {
                    add("Atalho ÷ 5: dobre o dividendo e divida por 10")
                    add("Dobre $absNum → $doubled; corte o zero (÷ 10) → $absQ")
                    if (isNegative) {
                        add("Aplique o sinal negativo (${problem.answer}). Prova real: $verification")
                    } else {
                        add("Prova real: $verification")
                    }
                }
                return ProblemExplanation(
                    strategyName = "Atalho da Divisão por 5",
                    steps = steps,
                    shortHint = resolveShortHint(problem, verification),
                    relatedLessonId = "div_halving_shortcuts"
                )
            }

            25L -> {
                val steps = buildList(3) {
                    if (absNum % 100L == 0L) {
                        val hundreds = absNum / 100L
                        add("Cada centena (100) tem exatamente 4 grupos de 25")
                        add("$absNum tem $hundreds centenas → $hundreds × 4 = $absQ")
                    } else {
                        val quad = absNum * 4L
                        add("Atalho ÷ 25: multiplique por 4 e divida por 100")
                        add("$absNum × 4 = $quad → $quad ÷ 100 = $absQ")
                    }
                    if (isNegative) {
                        add("Aplique o sinal negativo (${problem.answer}). Prova real: $verification")
                    } else {
                        add("Prova real: $verification")
                    }
                }
                return ProblemExplanation(
                    strategyName = "Atalho da Divisão por 25",
                    steps = steps,
                    shortHint = resolveShortHint(problem, verification),
                    relatedLessonId = "div_halving_shortcuts"
                )
            }
        }

        // General divisor -> Pensamento Inverso & Blocos (div_chunking)
        val steps = buildList(4) {
            if (absQ <= 10L) {
                add("Use o pensamento inverso: qual número × $absDiv resulta em $absNum?")
                if (isNegative) {
                    add("Como $absDiv × $absQ = $absNum e os sinais são opostos, o quociente é ${problem.answer}")
                } else {
                    add("Pela tabuada direta: $absDiv × $absQ = $absNum")
                }
                add("Prova real: $verification")
            } else {
                val qTens = (absQ / 10L) * 10L
                val qOnes = absQ % 10L
                val chunk1 = qTens * absDiv
                val chunk2 = qOnes * absDiv
                if (qOnes == 0L) {
                    add("Reconheça o múltiplo de 10: $absDiv × $qTens = $absNum")
                    if (isNegative) {
                        add("Com sinais diferentes, o resultado é ${problem.answer}")
                    }
                    add("Prova real: $verification")
                } else {
                    add("Quebre $absNum em blocos múltiplos de $absDiv: $chunk1 + $chunk2")
                    add("Divida cada bloco: $chunk1 ÷ $absDiv = $qTens e $chunk2 ÷ $absDiv = $qOnes")
                    if (isNegative) {
                        add("Some os quocientes ($qTens + $qOnes = $absQ) e aplique o sinal $MINUS: ${problem.answer}")
                    } else {
                        add("Some os quocientes: $qTens + $qOnes = $absQ")
                    }
                    add("Prova real: $verification")
                }
            }
        }
        return ProblemExplanation(
            strategyName = "Pensamento Inverso & Blocos",
            steps = steps,
            shortHint = resolveShortHint(problem, verification),
            relatedLessonId = "div_chunking"
        )
    }

    // -------------------------------------------------------------------------
    // EXPONENT
    // -------------------------------------------------------------------------

    private fun explainExponent(problem: MathProblem): ProblemExplanation {
        val tokens = problem.tokens

        // 1. Single MathToken.Power
        if (tokens.size == 1 && tokens[0] is MathToken.Power) {
            val power = tokens[0] as MathToken.Power
            val base = parseMathInt(power.base)
            val exp = parseMathInt(power.exponent)
            if (base != null && exp != null) {
                val evaluated = safeIntPow(base, exp)
                if (evaluated == problem.answer.toLong()) {
                    return explainSinglePower(problem, base, exp)
                }
            }
        }

        // 2. Two powers: b1^e1 ± b2^e2
        if (tokens.size == 3 &&
            tokens[0] is MathToken.Power &&
            tokens[1] is MathToken.Operator &&
            tokens[2] is MathToken.Power
        ) {
            val p1 = tokens[0] as MathToken.Power
            val op = (tokens[1] as MathToken.Operator).symbol
            val p2 = tokens[2] as MathToken.Power
            val b1 = parseMathInt(p1.base)
            val e1 = parseMathInt(p1.exponent)
            val b2 = parseMathInt(p2.base)
            val e2 = parseMathInt(p2.exponent)
            if (b1 != null && e1 != null && b2 != null && e2 != null) {
                val v1 = safeIntPow(b1, e1)
                val v2 = safeIntPow(b2, e2)
                if (v1 != null && v2 != null) {
                    val isSub = isMinusOp(op)
                    val isAdd = isPlusOp(op)
                    val expected = when {
                        isAdd -> v1 + v2
                        isSub -> v1 - v2
                        else -> null
                    }
                    if (expected == problem.answer.toLong()) {
                        // Difference of squares: a² − b² = (a − b)(a + b)
                        if (isSub && e1 == 2 && e2 == 2) {
                            val diff = b1.toLong() - b2.toLong()
                            val sum = b1.toLong() + b2.toLong()
                            val steps = listOf(
                                "Aplique a diferença de quadrados: a² $MINUS b² = (a $MINUS b) × (a + b)",
                                "Calcule os fatores: ($b1 $MINUS $b2) = ${fmtLong(diff)} e ($b1 + $b2) = $sum",
                                "Multiplique: ${fmtLong(diff)} × $sum = ${problem.answer} (ou $v1 $MINUS $v2 = ${problem.answer})"
                            )
                            return ProblemExplanation(
                                strategyName = "Diferença de Quadrados",
                                steps = steps,
                                shortHint = resolveShortHint(problem, "($b1 $MINUS $b2) × ($b1 + $b2) = ${problem.answer}"),
                                relatedLessonId = "pow_neighbor_diff"
                            )
                        }
                        val opSymbol = if (isSub) MINUS else "+"
                        val lessonId = if (b1 == 2 || b2 == 2 ||
                            (e1 == 2 && absLong(b1) % 10L == 5L) ||
                            (e2 == 2 && absLong(b2) % 10L == 5L)
                        ) {
                            "pow_anchors_fives"
                        } else {
                            "pow_neighbor_diff"
                        }
                        val steps = listOf(
                            "Calcule cada potência separadamente: $b1${toSuperscript(e1)} = $v1 e $b2${toSuperscript(e2)} = $v2",
                            "Combine os valores: $v1 $opSymbol $v2 = ${problem.answer}"
                        )
                        return ProblemExplanation(
                            strategyName = "Potências Combinadas",
                            steps = steps,
                            shortHint = resolveShortHint(problem, "$v1 $opSymbol $v2 = ${problem.answer}"),
                            relatedLessonId = lessonId
                        )
                    }
                }
            }
        }

        // 3. Power × integer (or integer × power)
        if (tokens.size == 3 && tokens[1] is MathToken.Operator && isMultOp((tokens[1] as MathToken.Operator).symbol)) {
            val powerFirst = tokens[0] is MathToken.Power && tokens[2] is MathToken.Text
            val powerSecond = tokens[0] is MathToken.Text && tokens[2] is MathToken.Power
            if (powerFirst || powerSecond) {
                val pTok = (if (powerFirst) tokens[0] else tokens[2]) as MathToken.Power
                val mTok = (if (powerFirst) tokens[2] else tokens[0]) as MathToken.Text
                val b = parseMathInt(pTok.base)
                val e = parseMathInt(pTok.exponent)
                val m = parseMathInt(mTok.value)
                if (b != null && e != null && m != null) {
                    val powVal = safeIntPow(b, e)
                    if (powVal != null && powVal * m.toLong() == problem.answer.toLong()) {
                        val lessonId = if (b == 2 || (e == 2 && absLong(b) % 10L == 5L)) {
                            "pow_anchors_fives"
                        } else {
                            "pow_neighbor_diff"
                        }
                        val steps = listOf(
                            "Resolva primeiro a potência: $b${toSuperscript(e)} = $powVal",
                            "Multiplique pelo fator restante: $powVal × $m = ${problem.answer}"
                        )
                        return ProblemExplanation(
                            strategyName = "Potência e Multiplicação",
                            steps = steps,
                            shortHint = resolveShortHint(problem, "$b${toSuperscript(e)} = $powVal → $powVal × $m = ${problem.answer}"),
                            relatedLessonId = lessonId
                        )
                    }
                }
            }
        }

        return fallbackExplanation(problem, "Potências & Âncoras", "pow_anchors_fives")
    }

    private fun explainSinglePower(problem: MathProblem, base: Int, exp: Int): ProblemExplanation {
        val sup = toSuperscript(exp)
        val absBase = absLong(base)

        if (exp == 0) {
            return ProblemExplanation(
                strategyName = "Expoente Zero",
                steps = listOf("Todo número não nulo elevado a 0 vale 1", "${fmt(base)}⁰ = ${problem.answer}"),
                shortHint = resolveShortHint(problem, "${fmt(base)}⁰ = 1"),
                relatedLessonId = "pow_anchors_fives"
            )
        }
        if (exp == 1) {
            return ProblemExplanation(
                strategyName = "Expoente Um",
                steps = listOf(
                    "Elevar à 1ª potência mantém a própria base",
                    "${fmt(base)}¹ = ${problem.answer}"
                ),
                shortHint = resolveShortHint(problem, "${fmt(base)}¹ = ${problem.answer}"),
                relatedLessonId = "pow_anchors_fives"
            )
        }

        // Base 10
        if (base == 10 && exp >= 2) {
            return ProblemExplanation(
                strategyName = "Potências de 10",
                steps = listOf(
                    "Na base 10, o expoente indica quantos zeros vêm após o 1",
                    "10$sup = 1 seguido de $exp zeros = ${problem.answer}"
                ),
                shortHint = resolveShortHint(problem, "1 seguido de $exp zeros = ${problem.answer}"),
                relatedLessonId = "pow_anchors_fives"
            )
        }

        // Base 2 anchors
        if (base == 2 && exp >= 3) {
            val steps = when {
                exp <= 5 -> listOf(
                    "Expanda dobrando a partir de 2: ${buildDoublingChain(2L, exp - 1)}",
                    "Portanto, 2$sup = ${problem.answer}"
                )
                exp >= 9 -> listOf(
                    "Parta da âncora conhecida 2⁸ = 256",
                    "Dobre mais ${exp - 8} vez(es): ${buildDoublingChain(256L, exp - 8)}",
                    "Portanto, 2$sup = ${problem.answer}"
                )
                else -> listOf(
                    "Parta da âncora conhecida 2⁵ = 32",
                    "Dobre mais ${exp - 5} vez(es): ${buildDoublingChain(32L, exp - 5)}",
                    "Portanto, 2$sup = ${problem.answer}"
                )
            }
            return ProblemExplanation(
                strategyName = "Âncoras de Potências de 2",
                steps = steps,
                shortHint = resolveShortHint(problem, "Use âncoras de potência de 2 → 2$sup = ${problem.answer}"),
                relatedLessonId = "pow_anchors_fives"
            )
        }

        // Squares ending in 5 (> 10, e.g. 15², 25², 35²)
        if (exp == 2 && absBase > 10L && absBase % 10L == 5L) {
            val tens = absBase / 10L
            val nextTens = tens + 1L
            val prefix = tens * nextTens
            return ProblemExplanation(
                strategyName = "Quadrado Terminado em 5",
                steps = listOf(
                    "Multiplique a dezena ($tens) pelo seu sucessor ($nextTens): $tens × $nextTens = $prefix",
                    "Junte 25 ao final do número obtido",
                    "${absBase}² = ${problem.answer}"
                ),
                shortHint = resolveShortHint(problem, "$tens × $nextTens = $prefix, junte 25 → ${problem.answer}"),
                relatedLessonId = "pow_anchors_fives"
            )
        }

        // Squares of exact multiples of 10 (e.g. 20², 30²)
        if (exp == 2 && absBase >= 10L && absBase % 10L == 0L) {
            val lead = absBase / 10L
            val leadSq = lead * lead
            return ProblemExplanation(
                strategyName = "Quadrado de Dezena Exata",
                steps = listOf(
                    "Eleve o dígito da dezena ao quadrado: ${lead}² = $leadSq",
                    "Multiplique por 100 (adicione dois zeros): $leadSq × 100 = ${problem.answer}"
                ),
                shortHint = resolveShortHint(problem, "${lead}² × 100 = ${problem.answer}"),
                relatedLessonId = "pow_anchors_fives"
            )
        }

        // Neighbor squares: ends in 1 or 9 (> 10, e.g. 11², 19², 21²)
        if (exp == 2 && absBase > 10L && (absBase % 10L == 1L || absBase % 10L == 9L)) {
            val isBelow = absBase % 10L == 9L
            val anchor = if (isBelow) absBase + 1L else absBase - 1L
            val anchorSq = anchor * anchor
            val twoN = 2L * anchor
            val intermediate = if (isBelow) anchorSq - twoN else anchorSq + twoN
            val signOp = if (isBelow) MINUS else "+"
            return ProblemExplanation(
                strategyName = "Quadrado Vizinho",
                steps = listOf(
                    "Use a âncora ${anchor}² = $anchorSq com (n $signOp 1)² = n² $signOp 2n + 1",
                    "Calcule: $anchorSq $signOp $twoN + 1 = $intermediate + 1",
                    "${absBase}² = ${problem.answer}"
                ),
                shortHint = resolveShortHint(problem, "${anchor}² $signOp $twoN + 1 = ${problem.answer}"),
                relatedLessonId = "pow_neighbor_diff"
            )
        }

        // General 2+ digit squares via difference of squares: n² = (n − d)(n + d) + d²
        if (exp == 2 && absBase > 10L) {
            val lowTen = (absBase / 10L) * 10L
            val highTen = lowTen + 10L
            val distLow = absBase - lowTen
            val distHigh = highTen - absBase
            val d = minOf(distLow, distHigh)
            val nMinusD = absBase - d
            val nPlusD = absBase + d
            val prod = nMinusD * nPlusD
            val dSq = d * d
            return ProblemExplanation(
                strategyName = "Diferença de Quadrados",
                steps = listOf(
                    "Desloque ±$d até a dezena mais próxima: ($absBase $MINUS $d) × ($absBase + $d) + ${d}²",
                    "Calcule o produto com dezena exata: $nMinusD × $nPlusD = $prod",
                    "Some o ajuste ${d}² = $dSq: $prod + $dSq = ${problem.answer}"
                ),
                shortHint = resolveShortHint(problem, "$nMinusD × $nPlusD + $dSq = ${problem.answer}"),
                relatedLessonId = "pow_neighbor_diff"
            )
        }

        // Small square (<= 10)
        if (exp == 2) {
            return ProblemExplanation(
                strategyName = "Quadrado Fundamental",
                steps = listOf(
                    "Expanda a potência: ${fmt(base)} × ${fmt(base)}",
                    "${fmt(base)}² = ${problem.answer}"
                ),
                shortHint = resolveShortHint(problem, "${fmt(base)} × ${fmt(base)} = ${problem.answer}"),
                relatedLessonId = "pow_anchors_fives"
            )
        }

        // Cube (exp == 3)
        if (exp == 3) {
            val sq = base.toLong() * base.toLong()
            return ProblemExplanation(
                strategyName = "Cubo por Etapas",
                steps = listOf(
                    "Expanda o cubo: ${fmt(base)} × ${fmt(base)} × ${fmt(base)}",
                    "Calcule o quadrado primeiro: ${fmt(base)}² = $sq",
                    "Multiplique pela base novamente: $sq × ${fmtWrapped(base)} = ${problem.answer}"
                ),
                shortHint = resolveShortHint(problem, "$sq × ${fmt(base)} = ${problem.answer}"),
                relatedLessonId = "pow_anchors_fives"
            )
        }

        // 4th power: (b²)²
        if (exp == 4) {
            val sq = base.toLong() * base.toLong()
            return ProblemExplanation(
                strategyName = "Quadrado do Quadrado",
                steps = listOf(
                    "Reescreva a 4ª potência como (${fmt(base)}²)²",
                    "Calcule o quadrado interno: ${fmt(base)}² = $sq",
                    "Eleve ao quadrado novamente: ${sq}² = ${problem.answer}"
                ),
                shortHint = resolveShortHint(problem, "(${fmt(base)}²)² = ${sq}² = ${problem.answer}"),
                relatedLessonId = "pow_anchors_fives"
            )
        }

        // Generic higher power
        val expansion = if (exp <= 6) {
            buildString {
                for (i in 0 until exp) {
                    if (i > 0) append(" × ")
                    append(fmt(base))
                }
            }
        } else {
            "${fmt(base)} multiplicado por si mesmo $exp vezes"
        }
        return ProblemExplanation(
            strategyName = "Expansão de Potência",
            steps = listOf(
                "Expanda a potência: $expansion",
                "${fmt(base)}$sup = ${problem.answer}"
            ),
            shortHint = resolveShortHint(problem, "${fmt(base)}$sup = ${problem.answer}"),
            relatedLessonId = "pow_anchors_fives"
        )
    }

    // -------------------------------------------------------------------------
    // SQUARE ROOT
    // -------------------------------------------------------------------------

    private fun explainSquareRoot(problem: MathProblem): ProblemExplanation {
        val tokens = problem.tokens

        // 1. Single √radicand
        if (tokens.size == 1 && tokens[0] is MathToken.SquareRoot) {
            val rad = parseMathInt((tokens[0] as MathToken.SquareRoot).radicand)
            if (rad != null) {
                val r = exactSqrt(rad)
                if (r != null && r == problem.answer) {
                    return explainSingleSquareRoot(problem, rad, r)
                }
            }
        }

        // 2. Two roots: √rad1 ± √rad2
        if (tokens.size == 3 &&
            tokens[0] is MathToken.SquareRoot &&
            tokens[1] is MathToken.Operator &&
            tokens[2] is MathToken.SquareRoot
        ) {
            val rad1 = parseMathInt((tokens[0] as MathToken.SquareRoot).radicand)
            val op = (tokens[1] as MathToken.Operator).symbol
            val rad2 = parseMathInt((tokens[2] as MathToken.SquareRoot).radicand)
            if (rad1 != null && rad2 != null) {
                val r1 = exactSqrt(rad1)
                val r2 = exactSqrt(rad2)
                if (r1 != null && r2 != null) {
                    val expected = when {
                        isPlusOp(op) -> r1.toLong() + r2.toLong()
                        isMinusOp(op) -> r1.toLong() - r2.toLong()
                        isMultOp(op) -> r1.toLong() * r2.toLong()
                        else -> null
                    }
                    if (expected == problem.answer.toLong()) {
                        val opSymbol = normalizeOpDisplay(op)
                        val isFactor = isMultipleOfHundredSquare(rad1) || isMultipleOfHundredSquare(rad2)
                        val steps = listOf(
                            "Extraia a 1ª raiz: ${conciseRootStep(rad1, r1)}",
                            "Extraia a 2ª raiz: ${conciseRootStep(rad2, r2)}",
                            "Combine os resultados: $r1 $opSymbol $r2 = ${problem.answer}"
                        )
                        return ProblemExplanation(
                            strategyName = if (isFactor) "Fatoração & Raízes Combinadas" else "Marcos & Raízes Combinadas",
                            steps = steps,
                            shortHint = resolveShortHint(problem, "√$rad1 = $r1 e √$rad2 = $r2 → $r1 $opSymbol $r2 = ${problem.answer}"),
                            relatedLessonId = if (isFactor) "sqrt_factoring" else "sqrt_landmarks_lastdigit"
                        )
                    }
                }
            }
        }

        // 3. Root op integer OR integer op Root (+, −, ×)
        if (tokens.size == 3 && tokens[1] is MathToken.Operator) {
            val op = (tokens[1] as MathToken.Operator).symbol
            val rootFirst = tokens[0] is MathToken.SquareRoot && tokens[2] is MathToken.Text
            val rootSecond = tokens[0] is MathToken.Text && tokens[2] is MathToken.SquareRoot
            if (rootFirst || rootSecond) {
                val rad = parseMathInt(((if (rootFirst) tokens[0] else tokens[2]) as MathToken.SquareRoot).radicand)
                val k = parseTextTokenInt(if (rootFirst) tokens[2] else tokens[0])
                if (rad != null && k != null) {
                    val r = exactSqrt(rad)
                    if (r != null) {
                        val left = if (rootFirst) r.toLong() else k.toLong()
                        val right = if (rootFirst) k.toLong() else r.toLong()
                        val expected = when {
                            isPlusOp(op) -> left + right
                            isMinusOp(op) -> left - right
                            isMultOp(op) -> left * right
                            else -> null
                        }
                        if (expected == problem.answer.toLong()) {
                            val opSymbol = normalizeOpDisplay(op)
                            val isFactor = isMultipleOfHundredSquare(rad)
                            val opName = when {
                                isMultOp(op) -> "multiplicação"
                                isMinusOp(op) -> "subtração"
                                else -> "adição"
                            }
                            val steps = listOf(
                                "Resolva a raiz primeiro: ${conciseRootStep(rad, r)}",
                                "Agora faça a $opName: $left $opSymbol $right = ${problem.answer}"
                            )
                            return ProblemExplanation(
                                strategyName = if (isFactor) "Fatoração de Raiz" else "Marcos de Raiz Quadrada",
                                steps = steps,
                                shortHint = resolveShortHint(problem, "√$rad = $r → $left $opSymbol $right = ${problem.answer}"),
                                relatedLessonId = if (isFactor) "sqrt_factoring" else "sqrt_landmarks_lastdigit"
                            )
                        }
                    }
                }
            }
        }

        return fallbackExplanation(problem, "Marcos de Raiz Quadrada", "sqrt_landmarks_lastdigit")
    }

    private fun explainSingleSquareRoot(problem: MathProblem, radicand: Int, root: Int): ProblemExplanation {
        // Multiple of 100 (e.g. √400, √900, √1600, ..., √8100) -> sqrt_factoring
        if (isMultipleOfHundredSquare(radicand)) {
            if (radicand == 100) {
                return ProblemExplanation(
                    strategyName = "Fatoração por 100",
                    steps = listOf(
                        "Marco fundamental: 10 × 10 = 100",
                        "Portanto, √100 = 10"
                    ),
                    shortHint = resolveShortHint(problem, "10² = 100 → √100 = 10"),
                    relatedLessonId = "sqrt_factoring"
                )
            }
            val leadSq = radicand / 100
            val lead = root / 10
            return ProblemExplanation(
                strategyName = "Fatoração por 100",
                steps = listOf(
                    "Separe o fator 100: √$radicand = √($leadSq × 100) = √$leadSq × √100",
                    "Extraia cada raiz: √$leadSq = $lead e √100 = 10",
                    "Multiplique: $lead × 10 = $root"
                ),
                shortHint = resolveShortHint(problem, "√$leadSq × √100 = $lead × 10 = $root"),
                relatedLessonId = "sqrt_factoring"
            )
        }

        // Small perfect square (root <= 10)
        if (root <= 10) {
            return ProblemExplanation(
                strategyName = "Marcos de Quadrados Perfeitos",
                steps = listOf(
                    "Busque na tabuada qual número ao quadrado resulta em $radicand",
                    "$root × $root = $radicand",
                    "Portanto, √$radicand = $root"
                ),
                shortHint = resolveShortHint(problem, "$root × $root = $radicand → √$radicand = $root"),
                relatedLessonId = "sqrt_landmarks_lastdigit"
            )
        }

        // Landmark multiple of 5 (15² = 225, 25² = 625, etc.)
        if (root % 5 == 0) {
            return ProblemExplanation(
                strategyName = "Marcos de Quadrados Perfeitos",
                steps = listOf(
                    "Radicando terminado em 25 indica raiz terminada em 5",
                    "Confirme no marco: ${root}² = $radicand",
                    "Portanto, √$radicand = $root"
                ),
                shortHint = resolveShortHint(problem, "${root}² = $radicand → √$radicand = $root"),
                relatedLessonId = "sqrt_landmarks_lastdigit"
            )
        }

        // Landmark bracketing + last-digit filtering (unique candidate in every (5k, 5k+5) interval)
        val low = (root / 5) * 5
        val high = low + 5
        val lowSq = low * low
        val highSq = high * high
        val lastDigit = radicand % 10
        val candidates = lastDigitRootCandidates(lastDigit)
        return ProblemExplanation(
            strategyName = "Marcos & Último Dígito",
            steps = listOf(
                "Cerque $radicand entre marcos: ${low}² = $lowSq e ${high}² = $highSq (raiz entre $low e $high)",
                "O final $lastDigit indica raiz terminada em $candidates",
                "Único candidato no intervalo: $root (confere: ${root}² = $radicand)"
            ),
            shortHint = resolveShortHint(problem, "Entre $low e $high, fim em $lastDigit → $root"),
            relatedLessonId = "sqrt_landmarks_lastdigit"
        )
    }

    private fun isMultipleOfHundredSquare(radicand: Int): Boolean =
        radicand >= 100 && radicand % 100 == 0

    private fun conciseRootStep(radicand: Int, root: Int): String = when {
        isMultipleOfHundredSquare(radicand) && radicand > 100 ->
            "√$radicand = √${radicand / 100} × √100 = ${root / 10} × 10 = $root"
        root > 10 && root % 5 != 0 -> {
            val low = (root / 5) * 5
            val high = low + 5
            "√$radicand fica entre ${low}² (${low * low}) e ${high}² (${high * high}), fim ${radicand % 10} → $root"
        }
        else -> "√$radicand = $root (pois ${root}² = $radicand)"
    }

    private fun lastDigitRootCandidates(lastDigit: Int): String = when (lastDigit) {
        0 -> "0"
        1 -> "1 ou 9"
        4 -> "2 ou 8"
        5 -> "5"
        6 -> "4 ou 6"
        9 -> "3 ou 7"
        else -> lastDigit.toString()
    }

    // -------------------------------------------------------------------------
    // COMBINED (PEMDAS)
    // -------------------------------------------------------------------------

    private fun explainCombined(problem: MathProblem): ProblemExplanation {
        val rawHint = problem.hint?.trim().orEmpty()
        val steps = buildList(5) {
            if (rawHint.isNotEmpty()) {
                val segments = rawHint.split('→').map { it.trim() }.filter { it.isNotEmpty() }
                if (segments.size >= 2) {
                    for (idx in segments.indices) {
                        val seg = segments[idx]
                        val formatted = when {
                            hasOrdinalPrefix(seg) -> seg
                            idx == 0 -> "Prioridade PEMDAS: $seg"
                            idx == segments.lastIndex -> "Combine os valores: $seg"
                            else -> "Em seguida: $seg"
                        }
                        add(formatted)
                    }
                } else {
                    add("Siga a ordem PEMDAS (parênteses → potências/raízes → × e ÷ → + e $MINUS)")
                    add(segments.first())
                }
            } else {
                addAll(buildTokenPemdasScanSteps(problem.tokens))
            }
            add("Resultado final: ${problem.answer}")
        }

        val fallbackShortHint = if (rawHint.isNotEmpty()) {
            rawHint
        } else {
            "Ordem PEMDAS: parênteses → potências/raízes → × e ÷ → + e $MINUS"
        }

        return ProblemExplanation(
            strategyName = "Varredura PEMDAS",
            steps = steps,
            shortHint = fallbackShortHint,
            relatedLessonId = "comb_pemdas_scan"
        )
    }

    private fun buildTokenPemdasScanSteps(tokens: List<MathToken>): List<String> = buildList(4) {
        val hasParens = tokens.any { it is MathToken.Text && (it.value == "(" || it.value == ")") }
        val powerNotes = mutableListOf<String>()
        val rootNotes = mutableListOf<String>()
        var hasMulDiv = false
        var hasAddSub = false

        for (tok in tokens) {
            when (tok) {
                is MathToken.Power -> {
                    val b = parseMathInt(tok.base)
                    val e = parseMathInt(tok.exponent)
                    val v = if (b != null && e != null) safeIntPow(b, e) else null
                    if (b != null && e != null && v != null) {
                        powerNotes.add("$b${toSuperscript(e)} = $v")
                    }
                }
                is MathToken.SquareRoot -> {
                    val rad = parseMathInt(tok.radicand)
                    val r = if (rad != null) exactSqrt(rad) else null
                    if (rad != null && r != null) {
                        rootNotes.add("√$rad = $r")
                    }
                }
                is MathToken.Operator -> {
                    if (isMultOp(tok.symbol) || isDivOp(tok.symbol)) hasMulDiv = true
                    if (isPlusOp(tok.symbol) || isMinusOp(tok.symbol)) hasAddSub = true
                }
                else -> Unit
            }
        }

        if (hasParens) {
            add("1º resolva o interior dos parênteses")
        }
        if (powerNotes.isNotEmpty() || rootNotes.isNotEmpty()) {
            val all = (rootNotes + powerNotes).joinToString(", ")
            add("Resolva potências e raízes: $all")
        }
        if (hasMulDiv) {
            add("Resolva multiplicações e divisões da esquerda para a direita")
        }
        if (hasAddSub) {
            add("Finalize com adições e subtrações da esquerda para a direita")
        }
        if (isEmpty()) {
            add("Siga a ordem PEMDAS: parênteses → potências/raízes → × e ÷ → + e $MINUS")
        }
    }

    private fun hasOrdinalPrefix(segment: String): Boolean =
        segment.length >= 2 && segment[0] in '1'..'9' && segment[1] == 'º'

    // -------------------------------------------------------------------------
    // DERIVATIVE
    // -------------------------------------------------------------------------

    private fun explainDerivative(problem: MathProblem): ProblemExplanation {
        val derivToken = problem.tokens.firstOrNull { it is MathToken.Derivative } as? MathToken.Derivative
        val lessonId = if (problem.subTier >= 4) "deriv_eval_mental" else "deriv_power_rule"

        if (derivToken == null) {
            return fallbackExplanation(problem, "Regra do Tombo", lessonId)
        }

        val evaluateAt = derivToken.evaluateAt
        val strategyName = if (problem.subTier >= 4 && evaluateAt != null) {
            "Regra do Tombo & Avaliação Mental"
        } else {
            "Regra do Tombo"
        }

        val terms = parsePolynomialTokens(derivToken.expressionTokens, variable = "x")
        if (terms != null && terms.isNotEmpty()) {
            val hasConstant = terms.any { it.power == 0 && it.coeff != 0 }
            val derivTerms = buildList(terms.size) {
                for (t in terms) {
                    if (t.power >= 1 && t.coeff != 0) {
                        add(PolyTerm(coeff = t.coeff * t.power, power = t.power - 1))
                    }
                }
            }
            val derivFormula = formatPolynomial(derivTerms, variable = "x")
            val symbolicEval = if (evaluateAt != null) {
                evalPolynomial(derivTerms, evaluateAt)
            } else if (derivTerms.all { it.power == 0 }) {
                derivTerms.sumOf { it.coeff.toLong() }
            } else {
                null
            }

            if (symbolicEval == null || symbolicEval == problem.answer.toLong()) {
                val steps = buildList(3) {
                    add("Aplique d/dx(a·xⁿ) = n·a·xⁿ⁻¹ termo a termo")
                    val formulaStep = when {
                        derivTerms.isEmpty() -> "Derivada de constante é sempre zero: f'(x) = 0"
                        hasConstant -> "f'(x) = $derivFormula (a constante zera)"
                        else -> "f'(x) = $derivFormula"
                    }
                    add(formulaStep)
                    if (evaluateAt != null) {
                        val evalBreakdown = formatPolynomialEvaluation(derivTerms, evaluateAt)
                        if (evalBreakdown != null) {
                            add("Substitua x = $evaluateAt e calcule ($evalBreakdown) → ${problem.answer}")
                        } else {
                            add("Substitua x = $evaluateAt e calcule → ${problem.answer}")
                        }
                    } else {
                        add("Resultado exato: ${problem.answer}")
                    }
                }

                val defaultHint = if (evaluateAt == null) {
                    "f'(x) = $derivFormula"
                } else {
                    "f'(x) = $derivFormula → f'($evaluateAt) = ${problem.answer}"
                }

                return ProblemExplanation(
                    strategyName = strategyName,
                    steps = steps,
                    shortHint = resolveShortHint(problem, defaultHint),
                    relatedLessonId = lessonId
                )
            }
        }

        // Graceful fallback if expressionTokens have an unexpected shape
        val fallbackSteps = buildList(3) {
            add("Aplique d/dx(a·xⁿ) = n·a·xⁿ⁻¹ termo a termo")
            problem.hint?.takeIf { it.isNotBlank() }?.let { add(it) }
            if (evaluateAt != null) {
                add("Substitua x = $evaluateAt e calcule → ${problem.answer}")
            } else {
                add("Resultado exato: ${problem.answer}")
            }
        }
        return ProblemExplanation(
            strategyName = strategyName,
            steps = fallbackSteps,
            shortHint = resolveShortHint(problem, "Aplique a Regra do Tombo → ${problem.answer}"),
            relatedLessonId = lessonId
        )
    }

    // -------------------------------------------------------------------------
    // DEFINITE INTEGRAL
    // -------------------------------------------------------------------------

    private fun explainIntegral(problem: MathProblem): ProblemExplanation {
        val integralToken = problem.tokens.firstOrNull { it is MathToken.DefiniteIntegral }
            as? MathToken.DefiniteIntegral
        val defaultLessonId = if (problem.subTier <= 2) "integ_antideriv_rule" else "integ_ftc_shortcuts"

        if (integralToken == null) {
            return fallbackExplanation(problem, "Antiderivada & Teorema Fundamental", defaultLessonId)
        }

        val lower = integralToken.lowerBound
        val upper = integralToken.upperBound
        val variable = integralToken.variable.ifBlank { "x" }
        val terms = parsePolynomialTokens(integralToken.integrandTokens, variable = variable)

        if (terms != null && terms.isNotEmpty()) {
            // Case 1: Constant integrand ∫[a..b] k dx = k · (b − a)
            if (terms.size == 1 && terms[0].power == 0) {
                val k = terms[0].coeff
                val width = upper.toLong() - lower.toLong()
                if (k.toLong() * width == problem.answer.toLong()) {
                    val antiFormula = formatPolynomial(listOf(PolyTerm(k, 1)), variable)
                    val steps = listOf(
                        "Integral de constante é a área do retângulo (F($variable) = $antiFormula): k·(b $MINUS a) = ${fmt(k)} × ($upper $MINUS ${fmtWrapped(lower)})",
                        "Calcule o intervalo ($upper $MINUS ${fmtWrapped(lower)} = $width) e multiplique: ${fmt(k)} × $width = ${problem.answer}",
                        "Resultado exato: ${problem.answer}"
                    )
                    return ProblemExplanation(
                        strategyName = "Antiderivada & Teorema Fundamental",
                        steps = steps,
                        shortHint = resolveShortHint(problem, "${fmt(k)} × ($upper $MINUS ${fmtWrapped(lower)}) = ${problem.answer}"),
                        relatedLessonId = "integ_ftc_shortcuts"
                    )
                }
            }

            // Case 2: Exact integer-coefficient antiderivative (all standard DefiniteIntegralGenerator problems)
            val allDivisible = terms.all { it.coeff % (it.power + 1) == 0 }
            if (allDivisible) {
                val antiTerms = terms.mapNotNull { t ->
                    if (t.coeff == 0) null
                    else PolyTerm(coeff = t.coeff / (t.power + 1), power = t.power + 1)
                }
                val fb = evalPolynomial(antiTerms, upper)
                val fa = evalPolynomial(antiTerms, lower)
                if (fb != null && fa != null && (fb - fa) == problem.answer.toLong()) {
                    val antiFormula = formatPolynomial(antiTerms, variable)
                    val lessonId = if (lower == 0 && antiTerms.size == 1) {
                        "integ_antideriv_rule"
                    } else {
                        "integ_ftc_shortcuts"
                    }
                    val step2 = if (lower == 0) {
                        "Avalie F($upper) $MINUS F(0): como F(0) = 0, basta calcular F($upper) = $fb"
                    } else {
                        "Avalie F($upper) $MINUS F($lower): ${fmtLong(fb)} $MINUS ${fmtWrappedLong(fa)} = ${problem.answer}"
                    }
                    val steps = listOf(
                        "Encontre a antiderivada (sobe 1 no expoente e divide): F($variable) = $antiFormula",
                        step2,
                        "Resultado exato: ${problem.answer}"
                    )
                    return ProblemExplanation(
                        strategyName = "Antiderivada & Teorema Fundamental",
                        steps = steps,
                        shortHint = resolveShortHint(problem, "F($variable) = $antiFormula → F($upper) $MINUS F($lower) = ${problem.answer}"),
                        relatedLessonId = lessonId
                    )
                }
            }
        }

        // Graceful fallback for fractional antiderivatives or custom integrands
        val lessonId = if (lower == 0) "integ_antideriv_rule" else "integ_ftc_shortcuts"
        val steps = listOf(
            "Encontre a antiderivada F($variable) somando 1 ao expoente e dividindo pelo novo expoente",
            problem.hint?.takeIf { it.isNotBlank() }
                ?: "Avalie F($upper) $MINUS F($lower) pelo Teorema Fundamental do Cálculo",
            "Resultado exato: ${problem.answer}"
        )
        return ProblemExplanation(
            strategyName = "Antiderivada & Teorema Fundamental",
            steps = steps,
            shortHint = resolveShortHint(problem, "Avalie F($upper) $MINUS F($lower) = ${problem.answer}"),
            relatedLessonId = lessonId
        )
    }

    // -------------------------------------------------------------------------
    // POLYNOMIAL PARSING & FORMATTING HELPERS
    // -------------------------------------------------------------------------

    private data class PolyTerm(val coeff: Int, val power: Int)

    /**
     * Parses polynomial [MathToken] lists emitted by DerivativeGenerator and DefiniteIntegralGenerator
     * (e.g., `3x² − 4x + 2`, `−x² + 5`, `4x³`, `7`) without regexes or allocations beyond the result list.
     * Returns `null` if any unexpected token structure is encountered.
     */
    private fun parsePolynomialTokens(tokens: List<MathToken>, variable: String): List<PolyTerm>? {
        if (tokens.isEmpty()) return null
        val result = ArrayList<PolyTerm>(tokens.size)
        var sign = 1
        var i = 0

        while (i < tokens.size) {
            when (val tok = tokens[i]) {
                is MathToken.Operator -> {
                    when {
                        isMinusOp(tok.symbol) -> sign = -1
                        isPlusOp(tok.symbol) -> sign = 1
                        else -> return null
                    }
                    i++
                }

                is MathToken.Power -> {
                    if (tok.base.trim() != variable) return null
                    val exp = parseMathInt(tok.exponent) ?: return null
                    if (exp < 0) return null
                    result.add(PolyTerm(coeff = sign, power = exp))
                    sign = 1
                    i++
                }

                is MathToken.Text -> {
                    val raw = tok.value.trim()
                    if (raw.isEmpty()) {
                        i++
                        continue
                    }
                    if (raw == MINUS || raw == "-") {
                        val next = tokens.getOrNull(i + 1)
                        if (next is MathToken.Power && next.base.trim() == variable) {
                            val exp = parseMathInt(next.exponent) ?: return null
                            if (exp < 0) return null
                            result.add(PolyTerm(coeff = -sign, power = exp))
                            sign = 1
                            i += 2
                        } else {
                            return null
                        }
                    } else if (raw == "+") {
                        i++
                    } else if (raw.endsWith(variable)) {
                        val coeffPart = raw.substring(0, raw.length - variable.length).trim()
                        val coeff = when {
                            coeffPart.isEmpty() || coeffPart == "+" -> 1
                            coeffPart == "-" || coeffPart == MINUS -> -1
                            else -> parseMathInt(coeffPart) ?: return null
                        }
                        result.add(PolyTerm(coeff = sign * coeff, power = 1))
                        sign = 1
                        i++
                    } else {
                        val num = parseMathInt(raw) ?: return null
                        val next = tokens.getOrNull(i + 1)
                        if (next is MathToken.Power && next.base.trim() == variable) {
                            val exp = parseMathInt(next.exponent) ?: return null
                            if (exp < 0) return null
                            result.add(PolyTerm(coeff = sign * num, power = exp))
                            sign = 1
                            i += 2
                        } else {
                            result.add(PolyTerm(coeff = sign * num, power = 0))
                            sign = 1
                            i++
                        }
                    }
                }

                else -> return null
            }
        }

        return if (result.isEmpty()) null else result
    }

    private fun formatPolynomial(terms: List<PolyTerm>, variable: String): String {
        val sb = StringBuilder(24)
        var emitted = false
        for (t in terms) {
            if (t.coeff == 0) continue
            val isNeg = t.coeff < 0
            val mag = absLong(t.coeff)
            if (!emitted) {
                emitted = true
                if (isNeg) sb.append(MINUS)
            } else {
                sb.append(if (isNeg) " $MINUS " else " + ")
            }
            when (t.power) {
                0 -> sb.append(mag)
                1 -> {
                    if (mag > 1L) sb.append(mag)
                    sb.append(variable)
                }
                else -> {
                    if (mag > 1L) sb.append(mag)
                    sb.append(variable)
                    sb.append(toSuperscript(t.power))
                }
            }
        }
        return if (emitted) sb.toString() else "0"
    }

    private fun evalPolynomial(terms: List<PolyTerm>, x: Int): Long? {
        var total = 0L
        for (t in terms) {
            val xp = safeIntPow(x, t.power) ?: return null
            val termVal = t.coeff.toLong() * xp
            total += termVal
        }
        return total
    }

    private fun formatPolynomialEvaluation(terms: List<PolyTerm>, x: Int): String? {
        val nonZero = terms.filter { it.coeff != 0 }
        if (nonZero.isEmpty()) return null

        // Single non-constant term: show product clearly, e.g. "6 × 3" or "4 × 8"
        if (nonZero.size == 1) {
            val t = nonZero[0]
            if (t.power == 0) return null
            val xp = safeIntPow(x, t.power) ?: return null
            return if (t.power == 1) {
                "${fmt(t.coeff)} × ${fmtWrapped(x)}"
            } else {
                "${fmt(t.coeff)} × ${fmtWrappedLong(xp)}"
            }
        }

        // Multiple terms: show evaluated sum/difference of each term, e.g. "12 − 4" or "6 + 2 + 5"
        val sb = StringBuilder(24)
        for (idx in nonZero.indices) {
            val t = nonZero[idx]
            val xp = safeIntPow(x, t.power) ?: return null
            val v = t.coeff.toLong() * xp
            if (idx == 0) {
                sb.append(fmtLong(v))
            } else if (v < 0L) {
                sb.append(" $MINUS ").append(abs(v))
            } else {
                sb.append(" + ").append(v)
            }
        }
        return sb.toString()
    }

    // -------------------------------------------------------------------------
    // FALLBACK & GENERAL UTILITIES
    // -------------------------------------------------------------------------

    private fun fallbackExplanation(
        problem: MathProblem,
        strategyName: String = defaultStrategyName(problem.operation),
        relatedLessonId: String? = inferLessonId(problem)
    ): ProblemExplanation {
        val hintText = problem.hint?.takeIf { it.isNotBlank() }
        val steps = buildList(3) {
            if (hintText != null) {
                add(hintText)
            } else if (problem.plainText.isNotBlank()) {
                add("Resolva passo a passo: ${problem.plainText}")
            }
            add("Resultado final: ${problem.answer}")
        }
        return ProblemExplanation(
            strategyName = strategyName,
            steps = steps,
            shortHint = hintText ?: "Resultado: ${problem.answer}",
            relatedLessonId = relatedLessonId
        )
    }

    private fun defaultStrategyName(operation: OperationType): String = when (operation) {
        OperationType.ADDITION -> "Soma da Esquerda para a Direita"
        OperationType.SUBTRACTION -> "Ponte na Dezena / Decomposição"
        OperationType.MULTIPLICATION -> "Distributiva Mental"
        OperationType.DIVISION -> "Pensamento Inverso & Blocos"
        OperationType.EXPONENT -> "Potências & Âncoras"
        OperationType.SQUARE_ROOT -> "Marcos de Raiz Quadrada"
        OperationType.COMBINED -> "Varredura PEMDAS"
        OperationType.DERIVATIVE -> "Regra do Tombo"
        OperationType.INTEGRAL -> "Antiderivada & Teorema Fundamental"
    }

    private fun inferLessonId(problem: MathProblem): String = when (problem.operation) {
        OperationType.ADDITION -> {
            val hasNearTen = problem.tokens.any { tok ->
                val v = parseTextTokenInt(tok)
                v != null && v >= 18 && (v % 10 == 8 || v % 10 == 9)
            }
            if (hasNearTen) "add_compensation" else "add_left_to_right"
        }
        OperationType.SUBTRACTION -> when {
            problem.answer < 0 -> "sub_negatives"
            problem.tokens.size == 3 -> {
                val b = parseTextTokenInt(problem.tokens[2])
                if (b != null && b >= 17 && (b % 10 in 7..9)) "sub_rounding" else "sub_count_up"
            }
            else -> "sub_count_up"
        }
        OperationType.MULTIPLICATION -> {
            val a = problem.tokens.getOrNull(0)?.let(::parseTextTokenInt)
            val b = problem.tokens.getOrNull(2)?.let(::parseTextTokenInt)
            if (a != null && b != null) {
                val absA = absLong(a)
                val absB = absLong(b)
                val isDoubleHalve = absA == 25L || absB == 25L ||
                    (absA % 5L == 0L && absA % 10L != 0L && absB % 2L == 0L) ||
                    (absB % 5L == 0L && absB % 10L != 0L && absA % 2L == 0L)
                if (isDoubleHalve) "mul_double_halve" else "mul_distributive"
            } else {
                "mul_distributive"
            }
        }
        OperationType.DIVISION -> {
            val divisor = problem.tokens.getOrNull(2)?.let(::parseTextTokenInt)
            val absDiv = if (divisor != null) absLong(divisor) else 0L
            if (absDiv == 4L || absDiv == 5L || absDiv == 8L || absDiv == 25L) {
                "div_halving_shortcuts"
            } else {
                "div_chunking"
            }
        }
        OperationType.EXPONENT -> {
            val hasDiffOfSquares = problem.tokens.size == 3 &&
                problem.tokens[0] is MathToken.Power &&
                problem.tokens[2] is MathToken.Power &&
                (problem.tokens[1] as? MathToken.Operator)?.symbol?.let(::isMinusOp) == true
            if (hasDiffOfSquares) "pow_neighbor_diff" else "pow_anchors_fives"
        }
        OperationType.SQUARE_ROOT -> {
            val hasHundredFactor = problem.tokens.any { tok ->
                tok is MathToken.SquareRoot &&
                    parseMathInt(tok.radicand)?.let(::isMultipleOfHundredSquare) == true
            }
            if (hasHundredFactor) "sqrt_factoring" else "sqrt_landmarks_lastdigit"
        }
        OperationType.COMBINED -> "comb_pemdas_scan"
        OperationType.DERIVATIVE -> if (problem.subTier >= 4) "deriv_eval_mental" else "deriv_power_rule"
        OperationType.INTEGRAL -> {
            val integral = problem.tokens.firstOrNull { it is MathToken.DefiniteIntegral }
                as? MathToken.DefiniteIntegral
            if (integral != null && integral.lowerBound == 0 && problem.subTier <= 2) {
                "integ_antideriv_rule"
            } else {
                "integ_ftc_shortcuts"
            }
        }
    }

    private fun resolveShortHint(problem: MathProblem, computedHint: String): String =
        problem.hint?.takeIf { it.isNotBlank() } ?: computedHint

    private fun parseTextTokenInt(token: MathToken): Int? =
        (token as? MathToken.Text)?.value?.let(::parseMathInt)

    private fun parseMathInt(raw: String): Int? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val normalized = if (trimmed.indexOf('−') >= 0) trimmed.replace('−', '-') else trimmed
        return normalized.toIntOrNull()
    }

    private fun isPlusOp(symbol: String): Boolean = symbol == "+"
    private fun isMinusOp(symbol: String): Boolean = symbol == MINUS || symbol == "-"
    private fun isMultOp(symbol: String): Boolean = symbol == "×" || symbol == "*" || symbol == "·"
    private fun isDivOp(symbol: String): Boolean = symbol == "÷" || symbol == "/"

    private fun normalizeOpDisplay(symbol: String): String = when {
        isMinusOp(symbol) -> MINUS
        isPlusOp(symbol) -> "+"
        isMultOp(symbol) -> "×"
        isDivOp(symbol) -> "÷"
        else -> symbol
    }

    private fun absLong(n: Int): Long = abs(n.toLong())

    private fun fmt(n: Int): String = fmtLong(n.toLong())

    private fun fmtLong(n: Long): String = if (n < 0L) "$MINUS${abs(n)}" else n.toString()

    private fun fmtWrapped(n: Int): String = fmtWrappedLong(n.toLong())

    private fun fmtWrappedLong(n: Long): String = if (n < 0L) "(${fmtLong(n)})" else n.toString()

    private fun buildDecompositionLabel(hundreds: Int, tens: Int, ones: Int): String {
        val sb = StringBuilder(16)
        if (hundreds > 0) sb.append(hundreds)
        if (tens > 0) {
            if (sb.isNotEmpty()) sb.append(" + ")
            sb.append(tens)
        }
        if (ones > 0) {
            if (sb.isNotEmpty()) sb.append(" + ")
            sb.append(ones)
        }
        return sb.toString()
    }

    private fun buildDoublingChain(start: Long, doublings: Int): String {
        val sb = StringBuilder(24)
        var current = start
        sb.append(current)
        for (i in 0 until doublings) {
            current *= 2L
            sb.append(" → ").append(current)
        }
        return sb.toString()
    }

    private fun safeIntPow(base: Int, exp: Int): Long? {
        if (exp < 0 || exp > 30) return null
        var result = 1L
        var b = base.toLong()
        var e = exp
        while (e > 0) {
            if ((e and 1) == 1) {
                result *= b
                if (abs(result) > 10_000_000_000L) return null
            }
            e = e ushr 1
            if (e > 0) {
                b *= b
                if (abs(b) > 10_000_000_000L) return null
            }
        }
        return result
    }

    private fun exactSqrt(radicand: Int): Int? {
        if (radicand < 0) return null
        val target = radicand.toLong()
        val r = sqrt(radicand.toDouble()).toInt()
        return when {
            r.toLong() * r.toLong() == target -> r
            (r + 1).toLong() * (r + 1).toLong() == target -> r + 1
            r > 0 && (r - 1).toLong() * (r - 1).toLong() == target -> r - 1
            else -> null
        }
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
}
