package com.mathpulse.app.domain.generator

import com.mathpulse.app.domain.engine.MasterGeneratorRegistry
import com.mathpulse.app.domain.model.DifficultyLevel
import com.mathpulse.app.domain.model.MathProblem
import com.mathpulse.app.domain.model.MathToken
import com.mathpulse.app.domain.model.OperationType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.math.BigInteger
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Exhaustive JUnit 4 verification suite for all 10 MathPulse difficulty levels and generators.
 *
 * Every generator is tested across all 5 sub-tiers with at least 100 deterministic iterations
 * per tier (500 problems per level = 5,000+ independently verified problems). All answers are
 * cross-checked by independent token parsers, PEMDAS evaluators, symbolic differentiators, and
 * exact rational definite integrators—never by re-running generator formulas.
 */
class GeneratorsVerificationTest {

    companion object {
        private const val ITERATIONS_PER_TIER = 100
        private val ALL_TIERS = 1..5
        private const val TYP_MINUS = '−'
    }

    @Test
    fun level1_additionGenerator_allTiers_verified500Problems() {
        val random = Random(101L)
        val seenIds = HashSet<Long>(500)

        for (tier in ALL_TIERS) {
            repeat(ITERATIONS_PER_TIER) { iter ->
                val problem = AdditionGenerator.generate(
                    level = DifficultyLevel.LEVEL_1_ADDITION,
                    subTier = tier,
                    random = random
                )

                assertCommonInvariants(
                    problem = problem,
                    expectedLevel = DifficultyLevel.LEVEL_1_ADDITION,
                    expectedSubTier = tier,
                    context = "L1 tier=$tier iter=$iter"
                )
                assertTrue("Problem IDs must be unique", seenIds.add(problem.id))
                assertEquals(OperationType.ADDITION, problem.operation)
                assertFalse(
                    "Addition must not produce standalone 0 operand in plainText: ${problem.plainText}",
                    problem.plainText.split(" + ").any { it.trim() == "0" }
                )
                assertFalse(
                    "Addition should not require negative answers: ${problem.plainText}",
                    problem.allowsNegativeAnswer
                )

                // Verify every numeric operand is strictly positive (no 0 terms) and only '+' appears
                var operandCount = 0
                for (token in problem.tokens) {
                    when (token) {
                        is MathToken.Text -> {
                            val operand = parseSignedLong(token.value)
                            assertTrue(
                                "Addition operand must be > 0, got $operand in ${problem.plainText}",
                                operand > 0L
                            )
                            operandCount++
                        }
                        is MathToken.Operator -> assertEquals("+", token.symbol)
                        else -> failNow("Unexpected token $token in AdditionGenerator: ${problem.tokens}")
                    }
                }
                assertTrue("Expected 2 or 3 operands, got $operandCount", operandCount in 2..3)

                val evaluated = evaluateArithmeticTokens(problem.tokens, problem.plainText)
                assertEquals(
                    "Evaluated sum mismatch for '${problem.plainText}'",
                    evaluated,
                    problem.answer.toLong()
                )
                assertTrue(
                    "Addition answer ${problem.answer} out of human-solvable bounds [4..400]",
                    problem.answer in 4..400
                )
            }
        }
    }

    @Test
    fun level2_addSubGenerator_allTiers_verified500Problems() {
        val random = Random(202L)
        val seenOps = mutableSetOf<OperationType>()
        var negativeAnswerCount = 0

        for (tier in ALL_TIERS) {
            repeat(ITERATIONS_PER_TIER) { iter ->
                val problem = AddSubGenerator.generate(
                    level = DifficultyLevel.LEVEL_2_SUBTRACTION,
                    subTier = tier,
                    random = random
                )

                assertCommonInvariants(
                    problem = problem,
                    expectedLevel = DifficultyLevel.LEVEL_2_SUBTRACTION,
                    expectedSubTier = tier,
                    context = "L2 tier=$tier iter=$iter"
                )
                assertTrue(
                    "Unexpected operation ${problem.operation} for L2",
                    problem.operation == OperationType.ADDITION ||
                        problem.operation == OperationType.SUBTRACTION
                )
                seenOps.add(problem.operation)

                // Verify only Text and +/− Operator tokens appear
                for (token in problem.tokens) {
                    when (token) {
                        is MathToken.Text -> parseSignedLong(token.value)
                        is MathToken.Operator -> assertTrue(
                            "Unexpected operator '${token.symbol}' in L2",
                            token.symbol == "+" || token.symbol == "−"
                        )
                        else -> failNow("Unexpected token $token in AddSubGenerator")
                    }
                }

                val evaluated = evaluateArithmeticTokens(problem.tokens, problem.plainText)
                assertEquals(
                    "Evaluated add/sub mismatch for '${problem.plainText}'",
                    evaluated,
                    problem.answer.toLong()
                )

                if (tier <= 2) {
                    assertTrue(
                        "Tiers 1-2 must have strictly positive answers, got ${problem.answer} for '${problem.plainText}'",
                        problem.answer > 0
                    )
                    assertFalse(
                        "Tiers 1-2 should have allowsNegativeAnswer == false for '${problem.plainText}'",
                        problem.allowsNegativeAnswer
                    )
                }

                if (problem.answer < 0) {
                    negativeAnswerCount++
                    assertTrue(
                        "allowsNegativeAnswer must be true when answer < 0 (${problem.plainText} = ${problem.answer})",
                        problem.allowsNegativeAnswer
                    )
                }

                assertTrue(
                    "L2 answer ${problem.answer} out of human mental bounds [-150..200]",
                    problem.answer in -150..200
                )
            }
        }

        assertEquals(
            "L2 should generate both ADDITION and SUBTRACTION",
            setOf(OperationType.ADDITION, OperationType.SUBTRACTION),
            seenOps
        )
        assertTrue(
            "L2 tiers 3-5 should produce negative answers, got $negativeAnswerCount",
            negativeAnswerCount > 0
        )
    }

    @Test
    fun level3_multiplicationGenerator_allTiers_verified500Problems() {
        val random = Random(303L)

        for (tier in ALL_TIERS) {
            repeat(ITERATIONS_PER_TIER) { iter ->
                val problem = MultiplicationGenerator.generate(
                    level = DifficultyLevel.LEVEL_3_MULTIPLICATION,
                    subTier = tier,
                    random = random
                )

                assertCommonInvariants(
                    problem = problem,
                    expectedLevel = DifficultyLevel.LEVEL_3_MULTIPLICATION,
                    expectedSubTier = tier,
                    context = "L3 tier=$tier iter=$iter"
                )
                assertEquals(OperationType.MULTIPLICATION, problem.operation)
                assertEquals(
                    "Multiplication should emit exactly 3 tokens: ${problem.tokens}",
                    3,
                    problem.tokens.size
                )

                val leftToken = problem.tokens[0] as? MathToken.Text
                    ?: failNow("Expected Text left factor in ${problem.tokens}")
                val opToken = problem.tokens[1] as? MathToken.Operator
                    ?: failNow("Expected Operator in ${problem.tokens}")
                val rightToken = problem.tokens[2] as? MathToken.Text
                    ?: failNow("Expected Text right factor in ${problem.tokens}")

                assertEquals("×", opToken.symbol)
                val a = parseSignedLong(leftToken.value)
                val b = parseSignedLong(rightToken.value)

                assertTrue("Left factor should be >= 2 (non-trivial), got $a", a >= 2L)
                assertTrue("Right factor should be >= 2 (non-trivial), got $b", b >= 2L)
                assertEquals(
                    "Exact product mismatch for '${problem.plainText}'",
                    a * b,
                    problem.answer.toLong()
                )
                assertTrue(
                    "Multiplication answer ${problem.answer} out of human mental range [4..1000]",
                    problem.answer in 4..1000
                )
                assertFalse(problem.allowsNegativeAnswer)
            }
        }
    }

    @Test
    fun level4_exactDivisionGenerator_allTiers_verified500Problems() {
        val random = Random(404L)
        var negativeDivisionCount = 0

        for (tier in ALL_TIERS) {
            repeat(ITERATIONS_PER_TIER) { iter ->
                val problem = ExactDivisionGenerator.generate(
                    level = DifficultyLevel.LEVEL_4_DIVISION,
                    subTier = tier,
                    random = random
                )

                assertCommonInvariants(
                    problem = problem,
                    expectedLevel = DifficultyLevel.LEVEL_4_DIVISION,
                    expectedSubTier = tier,
                    context = "L4 tier=$tier iter=$iter"
                )
                assertEquals(OperationType.DIVISION, problem.operation)
                assertEquals(
                    "Division should emit exactly 3 tokens: ${problem.tokens}",
                    3,
                    problem.tokens.size
                )

                val dividendToken = problem.tokens[0] as? MathToken.Text
                    ?: failNow("Expected Text dividend in ${problem.tokens}")
                val opToken = problem.tokens[1] as? MathToken.Operator
                    ?: failNow("Expected Operator in ${problem.tokens}")
                val divisorToken = problem.tokens[2] as? MathToken.Text
                    ?: failNow("Expected Text divisor in ${problem.tokens}")

                assertEquals("÷", opToken.symbol)
                val dividend = parseSignedLong(dividendToken.value)
                val divisor = parseSignedLong(divisorToken.value)

                assertTrue("Divisor must not be zero: '${problem.plainText}'", divisor != 0L)
                assertTrue("Divisor should be >= 2, got $divisor", divisor >= 2L)
                assertEquals(
                    "Division must be exact (remainder == 0) for '${problem.plainText}'",
                    0L,
                    dividend % divisor
                )
                assertEquals(
                    "Quotient mismatch for '${problem.plainText}'",
                    dividend / divisor,
                    problem.answer.toLong()
                )
                assertEquals(
                    "allowsNegativeAnswer must match (answer < 0) for '${problem.plainText}'",
                    problem.answer < 0,
                    problem.allowsNegativeAnswer
                )

                if (problem.answer < 0) {
                    negativeDivisionCount++
                }
                assertTrue(
                    "Division quotient ${problem.answer} out of mental bounds [-30..40]",
                    problem.answer in -30..40
                )
            }
        }

        assertTrue(
            "L4 tiers 4-5 should generate negative exact divisions, got $negativeDivisionCount",
            negativeDivisionCount > 0
        )
    }

    @Test
    fun level5_exponentsGenerator_allTiers_verified500Problems() {
        val random = Random(505L)

        for (tier in ALL_TIERS) {
            repeat(ITERATIONS_PER_TIER) { iter ->
                val problem = ExponentsGenerator.generate(
                    level = DifficultyLevel.LEVEL_5_EXPONENTS,
                    subTier = tier,
                    random = random
                )

                assertCommonInvariants(
                    problem = problem,
                    expectedLevel = DifficultyLevel.LEVEL_5_EXPONENTS,
                    expectedSubTier = tier,
                    context = "L5 tier=$tier iter=$iter"
                )
                assertEquals(OperationType.EXPONENT, problem.operation)

                val powerTokens = problem.tokens.filterIsInstance<MathToken.Power>()
                assertTrue(
                    "Exponents problem must contain at least one MathToken.Power: ${problem.tokens}",
                    powerTokens.isNotEmpty()
                )
                for (power in powerTokens) {
                    val base = parseSignedLong(power.base)
                    val exp = parseSignedLong(power.exponent)
                    assertTrue("Power base must be >= 2, got $base", base >= 2L)
                    assertTrue("Power exponent must be >= 2, got $exp", exp >= 2L)
                }

                val evaluated = evaluateArithmeticTokens(problem.tokens, problem.plainText)
                assertEquals(
                    "Evaluated exponent expression mismatch for '${problem.plainText}'",
                    evaluated,
                    problem.answer.toLong()
                )
                assertTrue(
                    "Exponent answer ${problem.answer} out of mental range [1..10000]",
                    problem.answer in 1..10_000
                )
            }
        }
    }

    @Test
    fun level6_squareRootsGenerator_allTiers_verified500Problems() {
        val random = Random(606L)

        for (tier in ALL_TIERS) {
            repeat(ITERATIONS_PER_TIER) { iter ->
                val problem = SquareRootsGenerator.generate(
                    level = DifficultyLevel.LEVEL_6_SQUARE_ROOTS,
                    subTier = tier,
                    random = random
                )

                assertCommonInvariants(
                    problem = problem,
                    expectedLevel = DifficultyLevel.LEVEL_6_SQUARE_ROOTS,
                    expectedSubTier = tier,
                    context = "L6 tier=$tier iter=$iter"
                )
                assertEquals(OperationType.SQUARE_ROOT, problem.operation)

                val rootTokens = problem.tokens.filterIsInstance<MathToken.SquareRoot>()
                assertTrue(
                    "SquareRoot problem must contain at least one MathToken.SquareRoot: ${problem.tokens}",
                    rootTokens.isNotEmpty()
                )
                for (root in rootTokens) {
                    val radicand = parseSignedLong(root.radicand)
                    assertTrue("Radicand must be > 0, got $radicand", radicand > 0L)
                    val exactRoot = exactIntegerSqrt(radicand, problem.plainText)
                    assertEquals(
                        "Radicand $radicand must be an exact perfect square r*r",
                        radicand,
                        exactRoot * exactRoot
                    )
                }

                val evaluated = evaluateArithmeticTokens(problem.tokens, problem.plainText)
                assertEquals(
                    "Evaluated square root expression mismatch for '${problem.plainText}'",
                    evaluated,
                    problem.answer.toLong()
                )
                assertTrue(
                    "Square root answer ${problem.answer} out of mental range [1..250]",
                    problem.answer in 1..250
                )
            }
        }
    }

    @Test
    fun level7_combinedExpressionGenerator_allTiers_verified500Problems() {
        val random = Random(707L)

        for (tier in ALL_TIERS) {
            repeat(ITERATIONS_PER_TIER) { iter ->
                val problem = CombinedExpressionGenerator.generate(
                    level = DifficultyLevel.LEVEL_7_COMBINED,
                    subTier = tier,
                    random = random
                )

                assertCommonInvariants(
                    problem = problem,
                    expectedLevel = DifficultyLevel.LEVEL_7_COMBINED,
                    expectedSubTier = tier,
                    context = "L7 tier=$tier iter=$iter"
                )
                assertEquals(OperationType.COMBINED, problem.operation)
                assertTrue(
                    "Combined expression should have multiple tokens: ${problem.tokens}",
                    problem.tokens.size >= 5
                )

                // Verify every embedded SquareRoot radicand is a perfect square
                for (root in problem.tokens.filterIsInstance<MathToken.SquareRoot>()) {
                    val radicand = parseSignedLong(root.radicand)
                    val r = exactIntegerSqrt(radicand, problem.plainText)
                    assertEquals(radicand, r * r)
                }

                // Independent full PEMDAS evaluation (also verifies exact divisibility on every ÷)
                val evaluated = evaluateArithmeticTokens(problem.tokens, problem.plainText)
                assertEquals(
                    "PEMDAS evaluation mismatch for '${problem.plainText}' (tokens=${problem.tokens})",
                    evaluated,
                    problem.answer.toLong()
                )
                assertTrue(
                    "Combined expression answer ${problem.answer} out of mental bounds [-100..250]",
                    problem.answer in -100..250
                )
            }
        }
    }

    @Test
    fun level8_derivativeGenerator_allTiers_verified500Problems() {
        val random = Random(808L)
        var constantDerivativeCount = 0
        var linearDerivativeCount = 0
        var evaluatedPointCount = 0
        var negativeAnswerCount = 0

        for (tier in ALL_TIERS) {
            repeat(ITERATIONS_PER_TIER) { iter ->
                val problem = DerivativeGenerator.generate(
                    level = DifficultyLevel.LEVEL_8_DERIVATIVES,
                    subTier = tier,
                    random = random
                )

                assertCommonInvariants(
                    problem = problem,
                    expectedLevel = DifficultyLevel.LEVEL_8_DERIVATIVES,
                    expectedSubTier = tier,
                    context = "L8 tier=$tier iter=$iter"
                )
                assertEquals(OperationType.DERIVATIVE, problem.operation)
                assertFalse(
                    "PlainText must never contain '+ −' or '+ -': ${problem.plainText}",
                    problem.plainText.contains("+ −") || problem.plainText.contains("+ -")
                )

                val derivToken = verifyDerivativeProblem(problem)
                if (derivToken.evaluateAt == null) {
                    assertEquals("Only tier 1 should omit evaluateAt", 1, tier)
                    if (problem.answer == 0) {
                        constantDerivativeCount++
                    } else {
                        linearDerivativeCount++
                    }
                } else {
                    evaluatedPointCount++
                }

                if (problem.answer < 0) {
                    negativeAnswerCount++
                }
                assertTrue(
                    "Derivative answer ${problem.answer} out of mental range [-150..150]",
                    problem.answer in -150..150
                )
            }
        }

        assertTrue("Tier 1 should generate constant derivatives (answer = 0)", constantDerivativeCount > 0)
        assertTrue("Tier 1 should generate linear derivatives (answer = a)", linearDerivativeCount > 0)
        assertEquals("Tiers 2-5 (400 problems) should all evaluate at a point", 400, evaluatedPointCount)
        assertTrue("Tier 5 should generate negative derivative answers", negativeAnswerCount > 0)
    }

    @Test
    fun level9_definiteIntegralGenerator_allTiers_verified500Problems() {
        val random = Random(909L)
        var negativeLowerBoundCount = 0

        for (tier in ALL_TIERS) {
            repeat(ITERATIONS_PER_TIER) { iter ->
                val problem = DefiniteIntegralGenerator.generate(
                    level = DifficultyLevel.LEVEL_9_INTEGRALS,
                    subTier = tier,
                    random = random
                )

                assertCommonInvariants(
                    problem = problem,
                    expectedLevel = DifficultyLevel.LEVEL_9_INTEGRALS,
                    expectedSubTier = tier,
                    context = "L9 tier=$tier iter=$iter"
                )
                assertEquals(OperationType.INTEGRAL, problem.operation)
                assertFalse(
                    "PlainText must never contain '+ −' or '+ -': ${problem.plainText}",
                    problem.plainText.contains("+ −") || problem.plainText.contains("+ -")
                )

                val integralToken = verifyDefiniteIntegralProblem(problem)
                if (integralToken.lowerBound < 0) {
                    negativeLowerBoundCount++
                }
                assertTrue(
                    "Integral answer ${problem.answer} out of mental range [-150..150]",
                    problem.answer in -150..150
                )
            }
        }

        assertTrue(
            "Tier 5 should generate integrals with negative lower bounds, got $negativeLowerBoundCount",
            negativeLowerBoundCount > 0
        )
    }

    @Test
    fun level10_masterGeneratorRegistry_allTiers_verified500ProblemsAndDiversity() {
        val random = Random(1010L)
        val seenOperations = mutableSetOf<OperationType>()

        for (tier in ALL_TIERS) {
            repeat(ITERATIONS_PER_TIER) { iter ->
                val problem = MasterGeneratorRegistry.generate(
                    level = DifficultyLevel.LEVEL_10_MASTER,
                    subTier = tier,
                    random = random
                )

                assertCommonInvariants(
                    problem = problem,
                    expectedLevel = DifficultyLevel.LEVEL_10_MASTER,
                    expectedSubTier = tier,
                    context = "L10 tier=$tier iter=$iter"
                )
                seenOperations.add(problem.operation)

                // Independently verify every generated Master problem mathematically
                verifyProblemMathematically(problem)
            }
        }

        assertEquals(
            "LEVEL_10_MASTER must produce all 9 OperationTypes across 500 problems; missing=${OperationType.entries.toSet() - seenOperations}",
            OperationType.entries.toSet(),
            seenOperations
        )
    }

    @Test
    fun masterGeneratorRegistry_allLevels_andSubTierClamping() {
        val random = Random(2026L)
        val outOfBoundsTiers = listOf(-3 to 1, 0 to 1, 1 to 1, 5 to 5, 6 to 5, 99 to 5)

        for (level in DifficultyLevel.entries) {
            val generator = MasterGeneratorRegistry.generatorFor(level)
            assertNotNull("Generator must exist for $level", generator)

            for ((requestedTier, expectedClampedTier) in outOfBoundsTiers) {
                val problem = MasterGeneratorRegistry.generate(
                    level = level,
                    subTier = requestedTier,
                    random = random
                )
                assertCommonInvariants(
                    problem = problem,
                    expectedLevel = level,
                    expectedSubTier = expectedClampedTier,
                    context = "Registry level=$level requestedTier=$requestedTier"
                )
                verifyProblemMathematically(problem)
            }
        }
    }

    // -------------------------------------------------------------------------
    // Shared invariant assertions
    // -------------------------------------------------------------------------

    private fun assertCommonInvariants(
        problem: MathProblem,
        expectedLevel: DifficultyLevel,
        expectedSubTier: Int,
        context: String
    ) {
        assertTrue("[$context] id must be positive", problem.id > 0L)
        assertEquals("[$context] level mismatch", expectedLevel, problem.level)
        assertEquals("[$context] subTier mismatch", expectedSubTier, problem.subTier)
        assertTrue("[$context] tokens must not be empty", problem.tokens.isNotEmpty())
        assertTrue("[$context] plainText must not be blank", problem.plainText.isNotBlank())
        assertFalse(
            "[$context] hint must not be null or blank",
            problem.hint.isNullOrBlank()
        )
        if (problem.answer < 0) {
            assertTrue(
                "[$context] allowsNegativeAnswer must be true whenever answer < 0 (${problem.plainText} = ${problem.answer})",
                problem.allowsNegativeAnswer
            )
        }
    }

    // -------------------------------------------------------------------------
    // Unified independent mathematical verifier
    // -------------------------------------------------------------------------

    private fun verifyProblemMathematically(problem: MathProblem) {
        val firstToken = problem.tokens.first()
        when {
            problem.tokens.size == 1 && firstToken is MathToken.Derivative -> {
                verifyDerivativeProblem(problem)
            }
            problem.tokens.size == 1 && firstToken is MathToken.DefiniteIntegral -> {
                verifyDefiniteIntegralProblem(problem)
            }
            else -> {
                val evaluated = evaluateArithmeticTokens(problem.tokens, problem.plainText)
                assertEquals(
                    "Independent evaluation mismatch for '${problem.plainText}' (${problem.operation})",
                    evaluated,
                    problem.answer.toLong()
                )
            }
        }
    }

    private fun verifyDerivativeProblem(problem: MathProblem): MathToken.Derivative {
        assertEquals(
            "Derivative problem must have exactly 1 Derivative token: ${problem.tokens}",
            1,
            problem.tokens.size
        )
        val derivToken = problem.tokens[0] as? MathToken.Derivative
            ?: failNow("Expected MathToken.Derivative, got ${problem.tokens[0]}")

        val poly = parsePolynomialTokens(derivToken.expressionTokens, variable = "x")
        val derivativePoly = differentiatePolynomial(poly)

        val evaluateAt = derivToken.evaluateAt
        if (evaluateAt == null) {
            assertNull(derivToken.evaluateAt)
            val nonConstantTerms = derivativePoly.filter { (power, coeff) -> power > 0 && coeff != 0L }
            assertTrue(
                "When evaluateAt == null, f'(x) must be a constant, got $derivativePoly for '${problem.plainText}'",
                nonConstantTerms.isEmpty()
            )
            val constantDeriv = derivativePoly[0] ?: 0L
            assertEquals(
                "Symbolic constant derivative mismatch for '${problem.plainText}'",
                constantDeriv,
                problem.answer.toLong()
            )
        } else {
            val expectedValue = evaluatePolynomial(derivativePoly, evaluateAt)
            assertEquals(
                "Symbolic derivative f'($evaluateAt) mismatch for '${problem.plainText}' (poly=$poly, f'=$derivativePoly)",
                expectedValue,
                BigInteger.valueOf(problem.answer.toLong())
            )
        }
        return derivToken
    }

    private fun verifyDefiniteIntegralProblem(problem: MathProblem): MathToken.DefiniteIntegral {
        assertEquals(
            "Definite integral problem must have exactly 1 DefiniteIntegral token: ${problem.tokens}",
            1,
            problem.tokens.size
        )
        val integralToken = problem.tokens[0] as? MathToken.DefiniteIntegral
            ?: failNow("Expected MathToken.DefiniteIntegral, got ${problem.tokens[0]}")

        assertEquals("x", integralToken.variable)
        assertTrue(
            "Expected lowerBound < upperBound, got [${integralToken.lowerBound}..${integralToken.upperBound}]",
            integralToken.lowerBound < integralToken.upperBound
        )

        val integrandPoly = parsePolynomialTokens(
            tokens = integralToken.integrandTokens,
            variable = integralToken.variable
        )
        val exactIntegral = integratePolynomialDefinite(
            poly = integrandPoly,
            lowerBound = integralToken.lowerBound,
            upperBound = integralToken.upperBound
        )

        assertEquals(
            "Definite integral must evaluate to an exact integer (den == 1), got $exactIntegral for '${problem.plainText}'",
            BigInteger.ONE,
            exactIntegral.den
        )
        assertEquals(
            "Symbolic definite integral mismatch for '${problem.plainText}' (integrand=$integrandPoly)",
            exactIntegral.num,
            BigInteger.valueOf(problem.answer.toLong())
        )
        return integralToken
    }

    // -------------------------------------------------------------------------
    // Independent PEMDAS arithmetic token evaluator (Levels 1-7)
    // -------------------------------------------------------------------------

    private fun evaluateArithmeticTokens(tokens: List<MathToken>, plainText: String): Long {
        val evaluator = TokenExpressionEvaluator(tokens, plainText)
        return evaluator.evaluateAll()
    }

    private inner class TokenExpressionEvaluator(
        private val tokens: List<MathToken>,
        private val plainText: String
    ) {
        private var index = 0

        fun evaluateAll(): Long {
            val result = parseExpression()
            assertEquals(
                "Unconsumed tokens remaining at index $index in '$plainText' ($tokens)",
                tokens.size,
                index
            )
            return result
        }

        private fun parseExpression(): Long {
            var left = parseTerm()
            while (index < tokens.size) {
                val op = tokens[index] as? MathToken.Operator ?: break
                when (op.symbol) {
                    "+" -> {
                        index++
                        left += parseTerm()
                    }
                    "−", "-" -> {
                        index++
                        left -= parseTerm()
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parseTerm(): Long {
            var left = parseFactor()
            while (index < tokens.size) {
                val op = tokens[index] as? MathToken.Operator ?: break
                when (op.symbol) {
                    "×" -> {
                        index++
                        left *= parseFactor()
                    }
                    "÷" -> {
                        index++
                        val right = parseFactor()
                        assertTrue("Division by zero in '$plainText'", right != 0L)
                        assertEquals(
                            "Non-exact intermediate division ($left ÷ $right) in '$plainText'",
                            0L,
                            left % right
                        )
                        left /= right
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parseFactor(): Long {
            if (index >= tokens.size) {
                failNow("Unexpected end of tokens at index $index in '$plainText'")
            }
            return when (val token = tokens[index]) {
                is MathToken.Text -> {
                    if (token.value == "(") {
                        index++
                        val inner = parseExpression()
                        val closing = tokens.getOrNull(index) as? MathToken.Text
                        assertEquals(
                            "Expected closing ')' in '$plainText' at index $index",
                            ")",
                            closing?.value
                        )
                        index++
                        inner
                    } else {
                        index++
                        parseSignedLong(token.value)
                    }
                }
                is MathToken.Power -> {
                    index++
                    val base = parseSignedLong(token.base)
                    val exp = parseSignedLong(token.exponent).toInt()
                    assertTrue("Exponent must be non-negative in '$plainText'", exp >= 0)
                    exactLongPow(base, exp)
                }
                is MathToken.SquareRoot -> {
                    index++
                    val radicand = parseSignedLong(token.radicand)
                    exactIntegerSqrt(radicand, plainText)
                }
                is MathToken.Operator -> {
                    if (token.symbol == "−" || token.symbol == "-") {
                        index++
                        -parseFactor()
                    } else {
                        failNow("Unexpected operator '${token.symbol}' at index $index in '$plainText'")
                    }
                }
                else -> failNow("Unsupported arithmetic token $token in '$plainText'")
            }
        }
    }

    // -------------------------------------------------------------------------
    // Independent polynomial parser, differentiator & exact rational integrator
    // -------------------------------------------------------------------------

    private fun parsePolynomialTokens(
        tokens: List<MathToken>,
        variable: String = "x"
    ): Map<Int, Long> {
        assertTrue("Polynomial tokens must not be empty", tokens.isNotEmpty())
        val coeffsByPower = linkedMapOf<Int, Long>()
        var i = 0
        var expectOperator = false

        while (i < tokens.size) {
            var sign = 1L
            if (expectOperator) {
                val op = tokens[i] as? MathToken.Operator
                    ?: failNow("Expected Operator between polynomial terms at index $i in $tokens")
                sign = when (op.symbol) {
                    "+" -> 1L
                    "−", "-" -> -1L
                    else -> failNow("Unexpected operator '${op.symbol}' in polynomial $tokens")
                }
                i++
                assertTrue("Trailing operator in polynomial $tokens", i < tokens.size)
            } else {
                expectOperator = true
            }

            when (val current = tokens[i]) {
                is MathToken.Power -> {
                    assertEquals("Power base must match variable '$variable'", variable, current.base)
                    val power = current.exponent.toInt()
                    assertTrue("Polynomial power must be >= 0, got $power", power >= 0)
                    coeffsByPower[power] = (coeffsByPower[power] ?: 0L) + sign
                    i++
                }
                is MathToken.Text -> {
                    val normalized = current.value.replace(TYP_MINUS, '-')
                    if (i > 0) {
                        assertFalse(
                            "Malformed double sign after operator in polynomial $tokens (token='${current.value}')",
                            normalized.startsWith("-") || normalized.startsWith("+")
                        )
                    }
                    val next = tokens.getOrNull(i + 1)
                    if (next is MathToken.Power) {
                        assertEquals("Power base must match variable '$variable'", variable, next.base)
                        val coeffMag = when (normalized) {
                            "-" -> -1L
                            "+" -> 1L
                            else -> normalized.toLong()
                        }
                        val power = next.exponent.toInt()
                        assertTrue("Polynomial power must be >= 0, got $power", power >= 0)
                        coeffsByPower[power] = (coeffsByPower[power] ?: 0L) + sign * coeffMag
                        i += 2
                    } else if (normalized.endsWith(variable)) {
                        val coeffPrefix = normalized.removeSuffix(variable)
                        val coeffVal = when (coeffPrefix) {
                            "" -> 1L
                            "+" -> 1L
                            "-" -> -1L
                            else -> coeffPrefix.toLong()
                        }
                        coeffsByPower[1] = (coeffsByPower[1] ?: 0L) + sign * coeffVal
                        i++
                    } else {
                        val constant = normalized.toLong()
                        coeffsByPower[0] = (coeffsByPower[0] ?: 0L) + sign * constant
                        i++
                    }
                }
                else -> failNow("Unexpected token $current at index $i in polynomial $tokens")
            }
        }
        return coeffsByPower
    }

    private fun differentiatePolynomial(poly: Map<Int, Long>): Map<Int, Long> {
        val deriv = linkedMapOf<Int, Long>()
        for ((power, coeff) in poly) {
            if (power > 0 && coeff != 0L) {
                deriv[power - 1] = (deriv[power - 1] ?: 0L) + coeff * power.toLong()
            }
        }
        return deriv
    }

    private fun evaluatePolynomial(poly: Map<Int, Long>, x: Int): BigInteger {
        val bigX = BigInteger.valueOf(x.toLong())
        var sum = BigInteger.ZERO
        for ((power, coeff) in poly) {
            if (coeff != 0L) {
                sum = sum.add(BigInteger.valueOf(coeff).multiply(bigX.pow(power)))
            }
        }
        return sum
    }

    private fun integratePolynomialDefinite(
        poly: Map<Int, Long>,
        lowerBound: Int,
        upperBound: Int
    ): ExactRational {
        val bigLower = BigInteger.valueOf(lowerBound.toLong())
        val bigUpper = BigInteger.valueOf(upperBound.toLong())
        var total = ExactRational.ZERO

        for ((power, coeff) in poly) {
            if (coeff == 0L) continue
            val newPower = power + 1
            val boundDiff = bigUpper.pow(newPower).subtract(bigLower.pow(newPower))
            val termNum = BigInteger.valueOf(coeff).multiply(boundDiff)
            val termDen = BigInteger.valueOf(newPower.toLong())
            total = total + ExactRational.of(termNum, termDen)
        }
        return total
    }

    private data class ExactRational(val num: BigInteger, val den: BigInteger) {
        operator fun plus(other: ExactRational): ExactRational {
            val combinedNum = num.multiply(other.den).add(other.num.multiply(den))
            val combinedDen = den.multiply(other.den)
            return of(combinedNum, combinedDen)
        }

        override fun toString(): String = "$num/$den"

        companion object {
            val ZERO = ExactRational(BigInteger.ZERO, BigInteger.ONE)

            fun of(numerator: BigInteger, denominator: BigInteger): ExactRational {
                require(denominator != BigInteger.ZERO) { "Zero denominator" }
                if (numerator == BigInteger.ZERO) return ZERO
                val sign = if (denominator.signum() < 0) -1 else 1
                val adjNum = if (sign < 0) numerator.negate() else numerator
                val adjDen = denominator.abs()
                val g = adjNum.abs().gcd(adjDen)
                return ExactRational(adjNum.divide(g), adjDen.divide(g))
            }
        }
    }

    // -------------------------------------------------------------------------
    // Exact integer math helpers
    // -------------------------------------------------------------------------

    private fun parseSignedLong(raw: String): Long {
        val normalized = raw.trim().replace(TYP_MINUS, '-')
        return normalized.toLongOrNull()
            ?: failNow("Could not parse integer token '$raw'")
    }

    private fun exactIntegerSqrt(radicand: Long, context: String): Long {
        assertTrue("Radicand must be non-negative in '$context', got $radicand", radicand >= 0L)
        var r = sqrt(radicand.toDouble()).toLong()
        while ((r + 1L) * (r + 1L) <= radicand) r++
        while (r * r > radicand) r--
        assertEquals(
            "Radicand $radicand is not an exact perfect square in '$context'",
            radicand,
            r * r
        )
        return r
    }

    private fun exactLongPow(base: Long, exp: Int): Long {
        val bigResult = BigInteger.valueOf(base).pow(exp)
        assertTrue(
            "Power $base^$exp overflowed Long: $bigResult",
            bigResult >= BigInteger.valueOf(Long.MIN_VALUE) &&
                bigResult <= BigInteger.valueOf(Long.MAX_VALUE)
        )
        return bigResult.toLong()
    }

    private fun failNow(message: String): Nothing {
        fail(message)
        throw AssertionError(message)
    }
}
