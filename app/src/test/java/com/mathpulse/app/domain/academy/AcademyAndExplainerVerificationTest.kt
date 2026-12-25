package com.mathpulse.app.domain.academy

import com.mathpulse.app.domain.engine.MasterGeneratorRegistry
import com.mathpulse.app.domain.engine.ProblemExplainer
import com.mathpulse.app.domain.engine.ProblemExplanation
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
import kotlin.random.Random

/**
 * Comprehensive JUnit 4 verification suite for MathPulse v2.0's Mental Math Academy
 * catalog and [ProblemExplainer] step-by-step mental math engine.
 */
class AcademyAndExplainerVerificationTest {

    @Test
    fun academyCatalog_has21UniqueLessonsCoveringAll10LevelsAndAllOperations() {
        val allLessons = MentalMathAcademy.allLessons

        assertEquals("Academy catalog must contain exactly 21 lessons", 21, allLessons.size)

        val seenIds = HashSet<String>(allLessons.size)
        for (lesson in allLessons) {
            assertTrue("Lesson ID must be non-blank", lesson.id.isNotBlank())
            assertTrue(
                "Duplicate lesson ID detected: '${lesson.id}'",
                seenIds.add(lesson.id)
            )
            assertEquals(
                "lessonById must resolve '${lesson.id}' to the exact catalog entry",
                lesson,
                MentalMathAcademy.lessonById(lesson.id)
            )
        }
        assertNull(
            "Unknown lesson ID must return null",
            MentalMathAcademy.lessonById("non_existent_lesson_id")
        )

        // Every DifficultyLevel (1..10) must have at least 1 curated lesson.
        var totalByLevel = 0
        for (level in DifficultyLevel.entries) {
            val levelLessons = MentalMathAcademy.lessonsForLevel(level)
            assertTrue(
                "DifficultyLevel ${level.name} (L${level.number}) must have at least 1 lesson",
                levelLessons.isNotEmpty()
            )
            for (lesson in levelLessons) {
                assertEquals(
                    "Lesson '${lesson.id}' returned by lessonsForLevel(${level.name}) has mismatched level",
                    level,
                    lesson.level
                )
            }
            totalByLevel += levelLessons.size
        }
        assertEquals(
            "Sum of lessons across all 10 DifficultyLevels must match allLessons.size",
            allLessons.size,
            totalByLevel
        )

        // Every OperationType must have at least 1 lesson and a valid primaryLessonFor resolution.
        for (operation in OperationType.entries) {
            val opLessons = MentalMathAcademy.lessonsForOperation(operation)
            assertTrue(
                "OperationType ${operation.name} must have at least 1 lesson",
                opLessons.isNotEmpty()
            )
            for (lesson in opLessons) {
                assertEquals(
                    "Lesson '${lesson.id}' returned by lessonsForOperation(${operation.name}) has mismatched operation",
                    operation,
                    lesson.operation
                )
            }

            val defaultPrimary = MentalMathAcademy.primaryLessonFor(operation)
            assertTrue(
                "primaryLessonFor(${operation.name}) must belong to allLessons",
                defaultPrimary in allLessons
            )
            assertEquals(
                "primaryLessonFor(${operation.name}) must teach ${operation.name}",
                operation,
                defaultPrimary.operation
            )

            for (level in DifficultyLevel.entries) {
                val resolved = MentalMathAcademy.primaryLessonFor(operation, level)
                assertTrue(
                    "primaryLessonFor(${operation.name}, ${level.name}) must return a valid catalog lesson",
                    resolved in allLessons
                )
            }
        }

        // Verify level-specific priority resolution on Master vs Level 7 combined expressions.
        assertEquals(
            "master_visual_triage",
            MentalMathAcademy.primaryLessonFor(
                OperationType.COMBINED,
                DifficultyLevel.LEVEL_10_MASTER
            ).id
        )
        assertEquals(
            "comb_pemdas_scan",
            MentalMathAcademy.primaryLessonFor(
                OperationType.COMBINED,
                DifficultyLevel.LEVEL_7_COMBINED
            ).id
        )

        // Verify pedagogical completeness and interactive drills for all 21 lessons.
        for (lesson in allLessons) {
            val ctx = "lesson='${lesson.id}'"
            assertTrue("title must be non-blank ($ctx)", lesson.title.isNotBlank())
            assertTrue("tagline must be non-blank ($ctx)", lesson.tagline.isNotBlank())
            assertTrue("speedGainBadge must be non-blank ($ctx)", lesson.speedGainBadge.isNotBlank())
            assertTrue("whenToUse must be non-blank ($ctx)", lesson.whenToUse.isNotBlank())
            assertTrue("workedProblem must be non-blank ($ctx)", lesson.workedProblem.isNotBlank())
            assertTrue("workedAnswer must be non-blank ($ctx)", lesson.workedAnswer.isNotBlank())
            assertTrue("commonPitfall must be non-blank ($ctx)", lesson.commonPitfall.isNotBlank())

            assertTrue(
                "Lesson must have at least 3 technique steps, found ${lesson.steps.size} ($ctx)",
                lesson.steps.size >= 3
            )
            lesson.steps.forEachIndexed { idx, step ->
                assertTrue(
                    "Step #$idx title must be non-blank ($ctx)",
                    step.title.isNotBlank()
                )
                assertTrue(
                    "Step #$idx detail must be non-blank ($ctx)",
                    step.detail.isNotBlank()
                )
                step.highlightFormula?.let { formula ->
                    assertTrue(
                        "Step #$idx highlightFormula must be non-blank when non-null ($ctx)",
                        formula.isNotBlank()
                    )
                }
            }

            assertEquals(
                "Lesson must have exactly 3 practice drills ($ctx)",
                3,
                lesson.practiceDrills.size
            )
            lesson.practiceDrills.forEachIndexed { idx, drill ->
                val drillCtx = "$ctx drill#$idx '${drill.prompt}'"
                assertTrue("Drill prompt must be non-blank ($drillCtx)", drill.prompt.isNotBlank())
                assertTrue("Drill hint must be non-blank ($drillCtx)", drill.hint.isNotBlank())
                assertEquals(
                    "allowsNegative must match (answer < 0) for answer=${drill.answer} ($drillCtx)",
                    drill.answer < 0,
                    drill.allowsNegative
                )
                if (drill.answer < 0) {
                    assertTrue(
                        "Negative drill answer must have allowsNegative == true ($drillCtx)",
                        drill.allowsNegative
                    )
                }
            }
        }
    }

    @Test
    fun problemExplainer_all10Levels_2000Problems_zeroErrorsAndValidLessonLinks() {
        val random = Random(2026L)
        val seenOperations = HashSet<OperationType>(OperationType.entries.size)
        val violations = mutableListOf<String>()
        var totalChecked = 0

        for (level in DifficultyLevel.entries) {
            for (subTier in 1..5) {
                repeat(40) { iter ->
                    val problem = MasterGeneratorRegistry.generate(
                        level = level,
                        subTier = subTier,
                        random = random
                    )
                    totalChecked++
                    seenOperations.add(problem.operation)

                    val ctx = "L${level.number}(${level.name}) tier=$subTier iter=$iter " +
                        "op=${problem.operation} plain='${problem.plainText}' ans=${problem.answer}"

                    val explanation = try {
                        ProblemExplainer.explain(problem)
                    } catch (t: Throwable) {
                        violations.add("THREW ${t::class.simpleName}(${t.message}) on $ctx")
                        return@repeat
                    }

                    if (explanation.strategyName.isBlank()) {
                        violations.add("Blank strategyName on $ctx")
                    }
                    if (explanation.shortHint.isBlank()) {
                        violations.add("Blank shortHint on $ctx")
                    }
                    if (explanation.steps.size < 2) {
                        violations.add(
                            "Expected steps.size >= 2, got ${explanation.steps.size} " +
                                "(strategy='${explanation.strategyName}', steps=${explanation.steps}) on $ctx"
                        )
                    }
                    if (explanation.steps.any { it.isBlank() }) {
                        violations.add("Blank step string in ${explanation.steps} on $ctx")
                    }

                    val lessonId = explanation.relatedLessonId
                    if (lessonId == null) {
                        violations.add("Null relatedLessonId on $ctx")
                    } else if (MentalMathAcademy.lessonById(lessonId) == null) {
                        violations.add("Broken Academy link relatedLessonId='$lessonId' on $ctx")
                    }

                    val answerToken = problem.answer.toString()
                    if (explanation.steps.none { it.contains(answerToken) }) {
                        violations.add(
                            "No step contains exact answer '$answerToken' in ${explanation.steps} on $ctx"
                        )
                    }
                }
            }
        }

        assertEquals("Must verify exactly 2,000 problems across all 10 levels", 2_000, totalChecked)
        assertEquals(
            "All 9 OperationTypes should be exercised across the 2,000 generated problems",
            OperationType.entries.toSet(),
            seenOperations
        )
        if (violations.isNotEmpty()) {
            val preview = violations.take(15).joinToString(separator = "\n")
            fail(
                "Found ${violations.size} ProblemExplainer violation(s) across $totalChecked problems:\n$preview"
            )
        }
    }

    @Test
    fun problemExplainer_handlesEdgeAndMalformedTokensGracefully() {
        // 1. Empty token lists across every OperationType (with plainText) and completely bare input.
        for (operation in OperationType.entries) {
            val emptyTokenProblem = MathProblem(
                id = 1000L + operation.ordinal,
                level = DifficultyLevel.LEVEL_1_ADDITION,
                subTier = 2,
                operation = operation,
                tokens = emptyList(),
                plainText = "Conta de teste (${operation.displayName})",
                answer = 42,
                hint = null
            )
            val explanation = ProblemExplainer.explain(emptyTokenProblem)
            assertValidExplanation(
                explanation = explanation,
                expectedAnswer = 42,
                minSteps = 2,
                context = "empty tokens for ${operation.name}"
            )
        }

        val bareEmptyProblem = MathProblem(
            id = 1099L,
            level = DifficultyLevel.LEVEL_1_ADDITION,
            subTier = 1,
            operation = OperationType.ADDITION,
            tokens = emptyList(),
            plainText = "",
            answer = 17,
            hint = null
        )
        assertValidExplanation(
            explanation = ProblemExplainer.explain(bareEmptyProblem),
            expectedAnswer = 17,
            minSteps = 1,
            context = "bare problem with empty tokens, blank plainText, null hint"
        )

        // 2. Malformed / adversarial token payloads must never throw and must link valid lessons.
        val malformedCases = listOf(
            MathProblem(
                id = 1101L,
                level = DifficultyLevel.LEVEL_1_ADDITION,
                subTier = 1,
                operation = OperationType.ADDITION,
                tokens = listOf(
                    MathToken.Text("abc"),
                    MathToken.Operator("?"),
                    MathToken.Text("xyz")
                ),
                plainText = "abc ? xyz",
                answer = 10
            ),
            MathProblem(
                id = 1102L,
                level = DifficultyLevel.LEVEL_4_DIVISION,
                subTier = 1,
                operation = OperationType.DIVISION,
                tokens = listOf(
                    MathToken.Text("42"),
                    MathToken.Operator("÷"),
                    MathToken.Text("0")
                ),
                plainText = "42 ÷ 0",
                answer = 0
            ),
            MathProblem(
                id = 1103L,
                level = DifficultyLevel.LEVEL_6_SQUARE_ROOTS,
                subTier = 1,
                operation = OperationType.SQUARE_ROOT,
                tokens = listOf(MathToken.SquareRoot("-16")),
                plainText = "√-16",
                answer = 0
            ),
            MathProblem(
                id = 1104L,
                level = DifficultyLevel.LEVEL_5_EXPONENTS,
                subTier = 5,
                operation = OperationType.EXPONENT,
                tokens = listOf(MathToken.Power("9", "99")),
                plainText = "9^99",
                answer = 1
            ),
            MathProblem(
                id = 1105L,
                level = DifficultyLevel.LEVEL_8_DERIVATIVES,
                subTier = 3,
                operation = OperationType.DERIVATIVE,
                tokens = listOf(
                    MathToken.Derivative(
                        expressionTokens = listOf(MathToken.SquareRoot("x")),
                        evaluateAt = 2
                    )
                ),
                plainText = "d/dx (√x) em x = 2",
                answer = 1
            ),
            MathProblem(
                id = 1106L,
                level = DifficultyLevel.LEVEL_9_INTEGRALS,
                subTier = 2,
                operation = OperationType.INTEGRAL,
                tokens = listOf(
                    MathToken.DefiniteIntegral(
                        lowerBound = 0,
                        upperBound = 2,
                        integrandTokens = listOf(MathToken.Text("???")),
                        variable = "x"
                    )
                ),
                plainText = "∫₀² ??? dx",
                answer = 5
            )
        )
        for (malformed in malformedCases) {
            val explanation = ProblemExplainer.explain(malformed)
            assertValidExplanation(
                explanation = explanation,
                expectedAnswer = malformed.answer,
                minSteps = 2,
                context = "malformed '${malformed.plainText}'"
            )
        }

        // 3. Pre-populated solutionSteps: preserves non-blank steps, filters blanks, respects hint/strategy.
        val prePopulated = MathProblem(
            id = 1201L,
            level = DifficultyLevel.LEVEL_1_ADDITION,
            subTier = 3,
            operation = OperationType.ADDITION,
            tokens = listOf(
                MathToken.Text("48"),
                MathToken.Operator("+"),
                MathToken.Text("25")
            ),
            plainText = "48 + 25",
            answer = 73,
            hint = null,
            strategyName = null,
            solutionSteps = listOf(
                "Passo 1: arredonde 48 para 50 (+2)",
                "   ",
                "Passo 2: 50 + 25 − 2 = 73"
            )
        )
        val prePopulatedExplanation = ProblemExplainer.explain(prePopulated)
        assertEquals(
            listOf(
                "Passo 1: arredonde 48 para 50 (+2)",
                "Passo 2: 50 + 25 − 2 = 73"
            ),
            prePopulatedExplanation.steps
        )
        assertEquals("Passo 1: arredonde 48 para 50 (+2)", prePopulatedExplanation.shortHint)
        assertValidExplanation(
            explanation = prePopulatedExplanation,
            expectedAnswer = 73,
            minSteps = 2,
            context = "pre-populated solutionSteps"
        )

        val blankOnlySolutionSteps = prePopulated.copy(
            id = 1202L,
            solutionSteps = listOf("", "   \t  ")
        )
        val computedAfterBlankSteps = ProblemExplainer.explain(blankOnlySolutionSteps)
        assertValidExplanation(
            explanation = computedAfterBlankSteps,
            expectedAnswer = 73,
            minSteps = 2,
            context = "blank-only solutionSteps fallback"
        )

        // 4. Custom strategyName (preserved when non-blank; ignored when blank).
        val customStrategyProblem = MathProblem(
            id = 1301L,
            level = DifficultyLevel.LEVEL_3_MULTIPLICATION,
            subTier = 5,
            operation = OperationType.MULTIPLICATION,
            tokens = listOf(
                MathToken.Text("15"),
                MathToken.Operator("×"),
                MathToken.Text("14")
            ),
            plainText = "15 × 14",
            answer = 210,
            strategyName = "Estratégia Personalizada VIP"
        )
        val customStrategyExplanation = ProblemExplainer.explain(customStrategyProblem)
        assertEquals("Estratégia Personalizada VIP", customStrategyExplanation.strategyName)
        assertValidExplanation(
            explanation = customStrategyExplanation,
            expectedAnswer = 210,
            minSteps = 2,
            context = "custom strategyName"
        )

        val blankStrategyExplanation = ProblemExplainer.explain(
            customStrategyProblem.copy(id = 1302L, strategyName = "   ")
        )
        assertFalse(
            "Blank custom strategyName must be ignored in favor of computed strategyName",
            blankStrategyExplanation.strategyName.isBlank()
        )
        assertValidExplanation(
            explanation = blankStrategyExplanation,
            expectedAnswer = 210,
            minSteps = 2,
            context = "blank custom strategyName"
        )

        // 5. Negative subtraction (2-term, negative-start, 3-term, and fallback).
        val negSubSimple = MathProblem(
            id = 1401L,
            level = DifficultyLevel.LEVEL_2_SUBTRACTION,
            subTier = 3,
            operation = OperationType.SUBTRACTION,
            tokens = listOf(
                MathToken.Text("18"),
                MathToken.Operator("−"),
                MathToken.Text("31")
            ),
            plainText = "18 − 31",
            answer = -13,
            allowsNegativeAnswer = true
        )
        val negSubSimpleExp = ProblemExplainer.explain(negSubSimple)
        assertEquals("Inversão de Sinal", negSubSimpleExp.strategyName)
        assertEquals("sub_negatives", negSubSimpleExp.relatedLessonId)
        assertValidExplanation(negSubSimpleExp, expectedAnswer = -13, minSteps = 2, context = "18 - 31")

        val negSubNegativeStart = MathProblem(
            id = 1402L,
            level = DifficultyLevel.LEVEL_2_SUBTRACTION,
            subTier = 4,
            operation = OperationType.SUBTRACTION,
            tokens = listOf(
                MathToken.Text("−25"),
                MathToken.Operator("−"),
                MathToken.Text("17")
            ),
            plainText = "−25 − 17",
            answer = -42,
            allowsNegativeAnswer = true
        )
        val negSubStartExp = ProblemExplainer.explain(negSubNegativeStart)
        assertEquals("Inversão de Sinal", negSubStartExp.strategyName)
        assertEquals("sub_negatives", negSubStartExp.relatedLessonId)
        assertValidExplanation(negSubStartExp, expectedAnswer = -42, minSteps = 2, context = "-25 - 17")

        val negSubEmptyTokens = MathProblem(
            id = 1403L,
            level = DifficultyLevel.LEVEL_2_SUBTRACTION,
            subTier = 4,
            operation = OperationType.SUBTRACTION,
            tokens = emptyList(),
            plainText = "10 − 20",
            answer = -10,
            allowsNegativeAnswer = true
        )
        val negSubFallbackExp = ProblemExplainer.explain(negSubEmptyTokens)
        assertEquals("Inversão de Sinal", negSubFallbackExp.strategyName)
        assertEquals("sub_negatives", negSubFallbackExp.relatedLessonId)
        assertValidExplanation(negSubFallbackExp, expectedAnswer = -10, minSteps = 2, context = "neg sub empty tokens")

        // 6. Derivatives with evaluateAt = null (linear & constant) and evaluateAt = -2 (positive & negative answers).
        val derivEvalNullLinear = MathProblem(
            id = 1501L,
            level = DifficultyLevel.LEVEL_8_DERIVATIVES,
            subTier = 1,
            operation = OperationType.DERIVATIVE,
            tokens = listOf(
                MathToken.Derivative(
                    expressionTokens = listOf(
                        MathToken.Text("7x"),
                        MathToken.Operator("−"),
                        MathToken.Text("11")
                    ),
                    evaluateAt = null
                )
            ),
            plainText = "d/dx (7x − 11)",
            answer = 7
        )
        val derivNullLinearExp = ProblemExplainer.explain(derivEvalNullLinear)
        assertEquals("deriv_power_rule", derivNullLinearExp.relatedLessonId)
        assertValidExplanation(derivNullLinearExp, expectedAnswer = 7, minSteps = 2, context = "deriv evaluateAt=null linear")

        val derivEvalNullConstant = MathProblem(
            id = 1502L,
            level = DifficultyLevel.LEVEL_8_DERIVATIVES,
            subTier = 1,
            operation = OperationType.DERIVATIVE,
            tokens = listOf(
                MathToken.Derivative(
                    expressionTokens = listOf(MathToken.Text("15")),
                    evaluateAt = null
                )
            ),
            plainText = "d/dx (15)",
            answer = 0
        )
        val derivNullConstExp = ProblemExplainer.explain(derivEvalNullConstant)
        assertEquals("deriv_power_rule", derivNullConstExp.relatedLessonId)
        assertValidExplanation(derivNullConstExp, expectedAnswer = 0, minSteps = 2, context = "deriv evaluateAt=null constant")

        // d/dx(x³ − 3x² + 2x) = 3x² − 6x + 2; at x = -2 -> 12 + 12 + 2 = 26
        val derivEvalNegTwoPos = MathProblem(
            id = 1503L,
            level = DifficultyLevel.LEVEL_8_DERIVATIVES,
            subTier = 5,
            operation = OperationType.DERIVATIVE,
            tokens = listOf(
                MathToken.Derivative(
                    expressionTokens = listOf(
                        MathToken.Power("x", "3"),
                        MathToken.Operator("−"),
                        MathToken.Text("3"),
                        MathToken.Power("x", "2"),
                        MathToken.Operator("+"),
                        MathToken.Text("2x")
                    ),
                    evaluateAt = -2
                )
            ),
            plainText = "d/dx (x³ − 3x² + 2x) em x = −2",
            answer = 26
        )
        val derivNegTwoPosExp = ProblemExplainer.explain(derivEvalNegTwoPos)
        assertEquals("deriv_eval_mental", derivNegTwoPosExp.relatedLessonId)
        assertTrue(
            "Steps should reference evaluation point -2: ${derivNegTwoPosExp.steps}",
            derivNegTwoPosExp.steps.any { it.contains("-2") || it.contains("−2") }
        )
        assertValidExplanation(derivNegTwoPosExp, expectedAnswer = 26, minSteps = 2, context = "deriv evaluateAt=-2 pos")

        // d/dx(x⁴ − 5x) = 4x³ − 5; at x = -2 -> 4(-8) − 5 = -37
        val derivEvalNegTwoNeg = MathProblem(
            id = 1504L,
            level = DifficultyLevel.LEVEL_8_DERIVATIVES,
            subTier = 5,
            operation = OperationType.DERIVATIVE,
            tokens = listOf(
                MathToken.Derivative(
                    expressionTokens = listOf(
                        MathToken.Power("x", "4"),
                        MathToken.Operator("−"),
                        MathToken.Text("5x")
                    ),
                    evaluateAt = -2
                )
            ),
            plainText = "d/dx (x⁴ − 5x) em x = −2",
            answer = -37,
            allowsNegativeAnswer = true
        )
        val derivNegTwoNegExp = ProblemExplainer.explain(derivEvalNegTwoNeg)
        assertEquals("deriv_eval_mental", derivNegTwoNegExp.relatedLessonId)
        assertTrue(
            "Steps should reference evaluation point -2: ${derivNegTwoNegExp.steps}",
            derivNegTwoNegExp.steps.any { it.contains("-2") || it.contains("−2") }
        )
        assertValidExplanation(derivNegTwoNegExp, expectedAnswer = -37, minSteps = 2, context = "deriv evaluateAt=-2 neg")

        // 7. Definite integrals with negative lower bounds (polynomial, negative result, constant, fractional fallback).
        // ∫[-1..2] 3x² dx = [x³]_{-1}^{2} = 8 − (−1) = 9
        val integralNegLowerPoly = MathProblem(
            id = 1601L,
            level = DifficultyLevel.LEVEL_9_INTEGRALS,
            subTier = 5,
            operation = OperationType.INTEGRAL,
            tokens = listOf(
                MathToken.DefiniteIntegral(
                    lowerBound = -1,
                    upperBound = 2,
                    integrandTokens = listOf(MathToken.Text("3"), MathToken.Power("x", "2")),
                    variable = "x"
                )
            ),
            plainText = "∫₋₁² 3x² dx",
            answer = 9
        )
        val integralNegLowerPolyExp = ProblemExplainer.explain(integralNegLowerPoly)
        assertEquals("integ_ftc_shortcuts", integralNegLowerPolyExp.relatedLessonId)
        assertTrue(
            "Steps should mention negative lower bound -1: ${integralNegLowerPolyExp.steps}",
            integralNegLowerPolyExp.steps.any { it.contains("-1") || it.contains("−1") }
        )
        assertValidExplanation(integralNegLowerPolyExp, expectedAnswer = 9, minSteps = 2, context = "integral [-1..2] 3x²")

        // ∫[-2..1] 2x dx = [x²]_{-2}^{1} = 1 − 4 = -3
        val integralNegLowerNegAns = MathProblem(
            id = 1602L,
            level = DifficultyLevel.LEVEL_9_INTEGRALS,
            subTier = 5,
            operation = OperationType.INTEGRAL,
            tokens = listOf(
                MathToken.DefiniteIntegral(
                    lowerBound = -2,
                    upperBound = 1,
                    integrandTokens = listOf(MathToken.Text("2x")),
                    variable = "x"
                )
            ),
            plainText = "∫₋₂¹ 2x dx",
            answer = -3,
            allowsNegativeAnswer = true
        )
        val integralNegLowerNegAnsExp = ProblemExplainer.explain(integralNegLowerNegAns)
        assertEquals("integ_ftc_shortcuts", integralNegLowerNegAnsExp.relatedLessonId)
        assertValidExplanation(integralNegLowerNegAnsExp, expectedAnswer = -3, minSteps = 2, context = "integral [-2..1] 2x")

        // ∫[-3..2] 4 dx = 4 × (2 − (−3)) = 20
        val integralNegLowerConst = MathProblem(
            id = 1603L,
            level = DifficultyLevel.LEVEL_9_INTEGRALS,
            subTier = 1,
            operation = OperationType.INTEGRAL,
            tokens = listOf(
                MathToken.DefiniteIntegral(
                    lowerBound = -3,
                    upperBound = 2,
                    integrandTokens = listOf(MathToken.Text("4")),
                    variable = "x"
                )
            ),
            plainText = "∫₋₃² 4 dx",
            answer = 20
        )
        val integralNegLowerConstExp = ProblemExplainer.explain(integralNegLowerConst)
        assertEquals("integ_ftc_shortcuts", integralNegLowerConstExp.relatedLessonId)
        assertTrue(
            "Steps should mention negative lower bound -3: ${integralNegLowerConstExp.steps}",
            integralNegLowerConstExp.steps.any { it.contains("-3") || it.contains("−3") }
        )
        assertValidExplanation(integralNegLowerConstExp, expectedAnswer = 20, minSteps = 2, context = "integral [-3..2] 4")

        // ∫[-2..2] x dx = 0 (fractional antiderivative fallback path with negative lower bound)
        val integralNegLowerFractional = MathProblem(
            id = 1604L,
            level = DifficultyLevel.LEVEL_9_INTEGRALS,
            subTier = 5,
            operation = OperationType.INTEGRAL,
            tokens = listOf(
                MathToken.DefiniteIntegral(
                    lowerBound = -2,
                    upperBound = 2,
                    integrandTokens = listOf(MathToken.Text("x")),
                    variable = "x"
                )
            ),
            plainText = "∫₋₂² x dx",
            answer = 0
        )
        val integralNegLowerFracExp = ProblemExplainer.explain(integralNegLowerFractional)
        assertEquals("integ_ftc_shortcuts", integralNegLowerFracExp.relatedLessonId)
        assertValidExplanation(integralNegLowerFracExp, expectedAnswer = 0, minSteps = 2, context = "integral [-2..2] x")
    }

    private fun assertValidExplanation(
        explanation: ProblemExplanation,
        expectedAnswer: Int,
        minSteps: Int,
        context: String
    ) {
        assertTrue("strategyName must be non-blank ($context)", explanation.strategyName.isNotBlank())
        assertTrue("shortHint must be non-blank ($context)", explanation.shortHint.isNotBlank())
        assertTrue(
            "Expected at least $minSteps step(s), got ${explanation.steps.size} (${explanation.steps}) ($context)",
            explanation.steps.size >= minSteps
        )
        assertTrue(
            "No step string may be blank (${explanation.steps}) ($context)",
            explanation.steps.all { it.isNotBlank() }
        )
        val lessonId = explanation.relatedLessonId
        assertNotNull("relatedLessonId must not be null ($context)", lessonId)
        assertNotNull(
            "relatedLessonId '$lessonId' must exist in MentalMathAcademy ($context)",
            MentalMathAcademy.lessonById(lessonId!!)
        )
        val answerStr = expectedAnswer.toString()
        assertTrue(
            "At least one step must contain '$answerStr', got ${explanation.steps} ($context)",
            explanation.steps.any { it.contains(answerStr) }
        )
    }
}
