package com.mathpulse.app.domain.academy

import com.mathpulse.app.domain.model.DifficultyLevel
import com.mathpulse.app.domain.model.MentalMathLesson
import com.mathpulse.app.domain.model.OperationType

/**
 * Unified registry of all Mental Math Academy lessons across Levels 1 through 10.
 *
 * All lookup indexes are pre-built once into immutable maps for zero-allocation,
 * O(1) resolution during gameplay and guided feedback overlays.
 */
object MentalMathAcademy {

    /**
     * Complete ordered catalog of Mental Math Academy lessons (Levels 1–10).
     */
    val allLessons: List<MentalMathLesson> =
        AcademyCatalogBasic.lessons + AcademyCatalogAdvanced.lessons

    private val lessonsById: Map<String, MentalMathLesson> =
        allLessons.associateBy { it.id }

    private val lessonsByLevelMap: Map<DifficultyLevel, List<MentalMathLesson>> =
        allLessons.groupBy { it.level }

    private val lessonsByOperationMap: Map<OperationType, List<MentalMathLesson>> =
        allLessons.groupBy { it.operation }

    private val primaryByLevelAndOperation: Map<DifficultyLevel, Map<OperationType, MentalMathLesson>> =
        lessonsByLevelMap.mapValues { (_, levelLessons) ->
            buildMap {
                for (lesson in levelLessons) {
                    if (lesson.operation !in this) {
                        put(lesson.operation, lesson)
                    }
                }
            }
        }

    private val primaryByOperation: Map<OperationType, MentalMathLesson> =
        buildMap {
            for (lesson in allLessons) {
                if (lesson.operation !in this) {
                    put(lesson.operation, lesson)
                }
            }
        }

    /**
     * Returns all lessons curated for the specified [level], in pedagogical order.
     */
    fun lessonsForLevel(level: DifficultyLevel): List<MentalMathLesson> =
        lessonsByLevelMap[level].orEmpty()

    /**
     * Returns all lessons teaching the specified [operation], in pedagogical order.
     */
    fun lessonsForOperation(operation: OperationType): List<MentalMathLesson> =
        lessonsByOperationMap[operation].orEmpty()

    /**
     * Looks up a specific lesson by its stable [id], or `null` if unknown.
     */
    fun lessonById(id: String): MentalMathLesson? =
        lessonsById[id]

    /**
     * Resolves the single most relevant foundational lesson for an [operation] and [level].
     *
     * Resolution priority:
     * 1. First lesson matching both [level] and [operation] (e.g., `COMBINED` at `LEVEL_10_MASTER`
     *    resolves to `master_visual_triage`, while `COMBINED` at `LEVEL_7_COMBINED` resolves to
     *    `comb_pemdas_scan`).
     * 2. First foundational lesson matching [operation] across the catalog (ensures mixed levels
     *    like Level 2, Level 4, or Level 10 always link directly to the missed operation's technique).
     * 3. First lesson matching [level].
     * 4. First lesson in [allLessons] as a non-null safety fallback.
     */
    fun primaryLessonFor(
        operation: OperationType,
        level: DifficultyLevel = DifficultyLevel.LEVEL_1_ADDITION
    ): MentalMathLesson =
        primaryByLevelAndOperation[level]?.get(operation)
            ?: primaryByOperation[operation]
            ?: lessonsByLevelMap[level]?.firstOrNull()
            ?: allLessons.first()
}
