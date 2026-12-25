package com.mathpulse.app.domain.generator

import com.mathpulse.app.domain.model.DifficultyLevel
import com.mathpulse.app.domain.model.MathProblem
import kotlin.random.Random

/**
 * Contract for generating human-solvable mental math problems for a specific difficulty level
 * and micro-difficulty sub-tier (1..5).
 */
fun interface ProblemGenerator {
    fun generate(level: DifficultyLevel, subTier: Int, random: Random): MathProblem
}

/**
 * Thread-safe atomic ID helper for generated math problems.
 */
object ProblemIdGenerator {
    private val counter = java.util.concurrent.atomic.AtomicLong(1L)
    fun nextId(): Long = counter.getAndIncrement()
}
