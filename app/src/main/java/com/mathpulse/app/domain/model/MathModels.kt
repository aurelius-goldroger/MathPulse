package com.mathpulse.app.domain.model

import androidx.compose.runtime.Immutable

/**
 * Mathematical operation category used for progression, analytics, and badge styling.
 */
enum class OperationType(val displayName: String, val symbol: String) {
    ADDITION("Adição", "+"),
    SUBTRACTION("Subtração", "−"),
    MULTIPLICATION("Multiplicação", "×"),
    DIVISION("Divisão", "÷"),
    EXPONENT("Potenciação", "xⁿ"),
    SQUARE_ROOT("Raiz Quadrada", "√"),
    COMBINED("Expressão", "( )"),
    DERIVATIVE("Derivação", "d/dx"),
    INTEGRAL("Integração", "∫")
}

/**
 * 10 progressive difficulty levels, escalating smoothly from integer addition
 * to human-solvable derivatives and exact definite integrals.
 */
enum class DifficultyLevel(
    val number: Int,
    val title: String,
    val subtitle: String,
    val badge: String,
    val basePoints: Int,
    val primaryOperations: Set<OperationType>
) {
    LEVEL_1_ADDITION(
        number = 1,
        title = "Adição Rápida",
        subtitle = "Somas mentais com inteiros",
        badge = "+",
        basePoints = 100,
        primaryOperations = setOf(OperationType.ADDITION)
    ),
    LEVEL_2_SUBTRACTION(
        number = 2,
        title = "Soma & Subtração",
        subtitle = "Inteiros positivos e negativos",
        badge = "±",
        basePoints = 120,
        primaryOperations = setOf(OperationType.ADDITION, OperationType.SUBTRACTION)
    ),
    LEVEL_3_MULTIPLICATION(
        number = 3,
        title = "Multiplicação",
        subtitle = "Tabuada veloz e produtos ágeis",
        badge = "×",
        basePoints = 150,
        primaryOperations = setOf(OperationType.MULTIPLICATION)
    ),
    LEVEL_4_DIVISION(
        number = 4,
        title = "Divisão Exata",
        subtitle = "Quocientes inteiros e 4 operações",
        badge = "÷",
        basePoints = 180,
        primaryOperations = setOf(OperationType.DIVISION, OperationType.MULTIPLICATION)
    ),
    LEVEL_5_EXPONENTS(
        number = 5,
        title = "Potenciação",
        subtitle = "Quadrados, cubos e potências",
        badge = "xⁿ",
        basePoints = 220,
        primaryOperations = setOf(OperationType.EXPONENT)
    ),
    LEVEL_6_SQUARE_ROOTS(
        number = 6,
        title = "Raiz Quadrada",
        subtitle = "Raízes exatas e combinações",
        badge = "√x",
        basePoints = 250,
        primaryOperations = setOf(OperationType.SQUARE_ROOT)
    ),
    LEVEL_7_COMBINED(
        number = 7,
        title = "Expressões",
        subtitle = "Ordem das operações em alta velocidade",
        badge = "( )",
        basePoints = 300,
        primaryOperations = setOf(OperationType.COMBINED)
    ),
    LEVEL_8_DERIVATIVES(
        number = 8,
        title = "Derivação Simples",
        subtitle = "Derivadas de polinômios em pontos",
        badge = "d/dx",
        basePoints = 360,
        primaryOperations = setOf(OperationType.DERIVATIVE)
    ),
    LEVEL_9_INTEGRALS(
        number = 9,
        title = "Integração Simples",
        subtitle = "Integrais definidas com resposta exata",
        badge = "∫",
        basePoints = 420,
        primaryOperations = setOf(OperationType.INTEGRAL)
    ),
    LEVEL_10_MASTER(
        number = 10,
        title = "Mestre Supremo",
        subtitle = "Mix adaptativo de todos os desafios",
        badge = "∞",
        basePoints = 500,
        primaryOperations = OperationType.entries.toSet()
    );

    fun nextOrNull(): DifficultyLevel? = entries.getOrNull(ordinal + 1)

    companion object {
        fun fromNumber(number: Int): DifficultyLevel =
            entries.firstOrNull { it.number == number } ?: LEVEL_1_ADDITION
    }
}

/**
 * Structured tokens for high-clarity native Jetpack Compose mathematical typography.
 */
@Immutable
sealed interface MathToken {
    @Immutable
    data class Text(val value: String) : MathToken

    @Immutable
    data class Operator(val symbol: String) : MathToken

    @Immutable
    data class Power(val base: String, val exponent: String) : MathToken

    @Immutable
    data class SquareRoot(val radicand: String) : MathToken

    @Immutable
    data class Derivative(
        val expressionTokens: List<MathToken>,
        val evaluateAt: Int? = null
    ) : MathToken

    @Immutable
    data class DefiniteIntegral(
        val lowerBound: Int,
        val upperBound: Int,
        val integrandTokens: List<MathToken>,
        val variable: String = "x"
    ) : MathToken
}

/**
 * A single human-solvable mental math problem with an exact integer answer.
 */
@Immutable
data class MathProblem(
    val id: Long,
    val level: DifficultyLevel,
    val subTier: Int,
    val operation: OperationType,
    val tokens: List<MathToken>,
    val plainText: String,
    val answer: Int,
    val hint: String? = null,
    val allowsNegativeAnswer: Boolean = answer < 0,
    val strategyName: String? = null,
    val solutionSteps: List<String> = emptyList()
)
