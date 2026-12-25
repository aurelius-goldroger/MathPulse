package com.mathpulse.app.data

import android.content.Context
import android.content.SharedPreferences
import com.mathpulse.app.domain.engine.LearningPort
import com.mathpulse.app.domain.model.DifficultyLevel
import com.mathpulse.app.domain.model.LearningProgress
import com.mathpulse.app.domain.model.MathProblem
import com.mathpulse.app.domain.model.MathToken
import com.mathpulse.app.domain.model.OperationType
import com.mathpulse.app.domain.model.SavedMistake
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight SharedPreferences + org.json repository for [SavedMistake] items
 * and [LearningProgress] across the Mental Math Academy and Mistake Notebook.
 *
 * Uses explicit recursive JSON serialization for all [MathToken] variants so
 * derivatives, definite integrals, roots, and powers preserve full native
 * typography across restarts without reflection overhead, and persists updates
 * asynchronously via [SharedPreferences.Editor.apply].
 */
class LearningRepository(context: Context) : LearningPort {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val lock = Any()

    private val _savedMistakes = MutableStateFlow(loadMistakesFromDisk())
    override val savedMistakes: StateFlow<List<SavedMistake>> = _savedMistakes.asStateFlow()

    private val _progress = MutableStateFlow(loadProgressFromDisk())
    override val progress: StateFlow<LearningProgress> = _progress.asStateFlow()

    override fun recordMistake(problem: MathProblem, userInput: String) {
        val key = problem.plainText.trim()
        if (key.isEmpty()) return

        synchronized(lock) {
            val nowMs = System.currentTimeMillis()
            val current = _savedMistakes.value
            val existingIndex = current.indexOfFirst {
                it.id == key || it.plainText.trim() == key
            }

            val updatedMistake = if (existingIndex >= 0) {
                val existing = current[existingIndex]
                existing.copy(
                    plainText = key,
                    tokens = if (problem.tokens.isNotEmpty()) problem.tokens.toList() else existing.tokens,
                    answer = problem.answer,
                    level = problem.level,
                    subTier = problem.subTier.coerceAtLeast(1),
                    operation = problem.operation,
                    hint = problem.hint?.takeIf { it.isNotBlank() } ?: existing.hint,
                    strategyName = problem.strategyName?.takeIf { it.isNotBlank() } ?: existing.strategyName,
                    solutionSteps = if (problem.solutionSteps.isNotEmpty()) {
                        problem.solutionSteps.toList()
                    } else {
                        existing.solutionSteps
                    },
                    lastWrongInput = userInput,
                    failCount = existing.failCount + 1,
                    masteryHits = 0,
                    lastSeenEpochMs = nowMs
                )
            } else {
                SavedMistake(
                    id = key,
                    plainText = key,
                    tokens = problem.tokens.toList(),
                    answer = problem.answer,
                    level = problem.level,
                    subTier = problem.subTier.coerceAtLeast(1),
                    operation = problem.operation,
                    hint = problem.hint?.takeIf { it.isNotBlank() },
                    strategyName = problem.strategyName?.takeIf { it.isNotBlank() },
                    solutionSteps = problem.solutionSteps.toList(),
                    lastWrongInput = userInput,
                    failCount = 1,
                    masteryHits = 0,
                    lastSeenEpochMs = nowMs
                )
            }

            val nextList = ArrayList<SavedMistake>(current.size + 1)
            nextList.add(updatedMistake)
            for (i in current.indices) {
                if (i != existingIndex) {
                    nextList.add(current[i])
                }
            }
            nextList.sortWith(MISTAKE_PRIORITY_COMPARATOR)

            val capped: List<SavedMistake> = if (nextList.size > MAX_SAVED_MISTAKES) {
                ArrayList(nextList.subList(0, MAX_SAVED_MISTAKES))
            } else {
                nextList
            }

            _savedMistakes.value = capped
            persistMistakes(capped)
        }
    }

    override fun recordMistakeSuccess(plainTextKey: String): Boolean {
        val normalizedKey = plainTextKey.trim()
        if (normalizedKey.isEmpty()) return false

        synchronized(lock) {
            val currentMistakes = _savedMistakes.value
            val index = currentMistakes.indexOfFirst {
                it.id == normalizedKey ||
                    it.plainText == normalizedKey ||
                    it.plainText.trim() == normalizedKey
            }
            if (index < 0) return false

            val mistake = currentMistakes[index]
            val newHits = mistake.masteryHits + 1

            return if (newHits >= mistake.requiredMasteryHits) {
                val updatedMistakes = ArrayList<SavedMistake>((currentMistakes.size - 1).coerceAtLeast(0))
                for (i in currentMistakes.indices) {
                    if (i != index) {
                        updatedMistakes.add(currentMistakes[i])
                    }
                }
                val updatedProgress = _progress.value.copy(
                    totalMistakesMastered = _progress.value.totalMistakesMastered + 1
                )
                _savedMistakes.value = updatedMistakes
                _progress.value = updatedProgress
                persistAll(updatedMistakes, updatedProgress)
                true
            } else {
                val updatedMistakes = ArrayList<SavedMistake>(currentMistakes)
                updatedMistakes[index] = mistake.copy(masteryHits = newHits)
                _savedMistakes.value = updatedMistakes
                persistMistakes(updatedMistakes)
                false
            }
        }
    }

    override fun removeMistake(mistakeId: String) {
        val normalizedId = mistakeId.trim()
        if (normalizedId.isEmpty() && mistakeId.isEmpty()) return

        synchronized(lock) {
            val current = _savedMistakes.value
            val updated = current.filterNot { it.id == mistakeId || it.id == normalizedId }
            if (updated.size == current.size) return

            _savedMistakes.value = updated
            persistMistakes(updated)
        }
    }

    override fun clearMistakes() {
        synchronized(lock) {
            _savedMistakes.value = emptyList()
            persistMistakes(emptyList())
        }
    }

    override fun markLessonCompleted(lessonId: String) {
        val normalizedId = lessonId.trim()
        if (normalizedId.isEmpty()) return

        synchronized(lock) {
            val current = _progress.value
            if (normalizedId in current.completedLessonIds) return

            val updated = current.copy(
                completedLessonIds = current.completedLessonIds + normalizedId
            )
            _progress.value = updated
            persistProgress(updated)
        }
    }

    override fun resetLearningProgress() {
        synchronized(lock) {
            prefs.edit().clear().apply()
            _savedMistakes.value = emptyList()
            _progress.value = LearningProgress()
        }
    }

    private fun loadMistakesFromDisk(): List<SavedMistake> {
        val rawJson = prefs.getString(KEY_MISTAKES_JSON, null) ?: return emptyList()
        return runCatching { decodeMistakes(rawJson) }.getOrElse { emptyList() }
    }

    private fun loadProgressFromDisk(): LearningProgress {
        val rawJson = prefs.getString(KEY_PROGRESS_JSON, null) ?: return LearningProgress()
        return runCatching { decodeProgress(rawJson) }.getOrElse { LearningProgress() }
    }

    private fun persistMistakes(mistakes: List<SavedMistake>) {
        prefs.edit()
            .putString(KEY_MISTAKES_JSON, encodeMistakes(mistakes))
            .apply()
    }

    private fun persistProgress(progress: LearningProgress) {
        prefs.edit()
            .putString(KEY_PROGRESS_JSON, encodeProgress(progress))
            .apply()
    }

    private fun persistAll(mistakes: List<SavedMistake>, progress: LearningProgress) {
        prefs.edit()
            .putString(KEY_MISTAKES_JSON, encodeMistakes(mistakes))
            .putString(KEY_PROGRESS_JSON, encodeProgress(progress))
            .apply()
    }

    private fun encodeMistakes(mistakes: List<SavedMistake>): String {
        val array = JSONArray()
        for (mistake in mistakes) {
            array.put(encodeMistake(mistake))
        }
        return array.toString()
    }

    private fun encodeMistake(mistake: SavedMistake): JSONObject {
        val obj = JSONObject()
        obj.put(FIELD_ID, mistake.id)
        obj.put(FIELD_PLAIN_TEXT, mistake.plainText)
        obj.put(FIELD_TOKENS, encodeTokens(mistake.tokens))
        obj.put(FIELD_ANSWER, mistake.answer)
        obj.put(FIELD_LEVEL, mistake.level.number)
        obj.put(FIELD_SUB_TIER, mistake.subTier)
        obj.put(FIELD_OPERATION, mistake.operation.name)
        if (mistake.hint != null) {
            obj.put(FIELD_HINT, mistake.hint)
        }
        if (mistake.strategyName != null) {
            obj.put(FIELD_STRATEGY_NAME, mistake.strategyName)
        }
        obj.put(FIELD_SOLUTION_STEPS, encodeStringCollection(mistake.solutionSteps))
        obj.put(FIELD_LAST_WRONG_INPUT, mistake.lastWrongInput)
        obj.put(FIELD_FAIL_COUNT, mistake.failCount)
        obj.put(FIELD_MASTERY_HITS, mistake.masteryHits)
        obj.put(FIELD_LAST_SEEN_EPOCH_MS, mistake.lastSeenEpochMs)
        return obj
    }

    private fun decodeMistakes(rawJson: String): List<SavedMistake> {
        val array = JSONArray(rawJson)
        if (array.length() == 0) return emptyList()

        val decoded = ArrayList<SavedMistake>(array.length())
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val mistake = runCatching { decodeMistake(item) }.getOrNull() ?: continue
            decoded.add(mistake)
        }

        if (decoded.isEmpty()) return emptyList()

        decoded.sortWith(MISTAKE_PRIORITY_COMPARATOR)
        val deduplicated = ArrayList<SavedMistake>(minOf(decoded.size, MAX_SAVED_MISTAKES))
        val seenIds = HashSet<String>(decoded.size)
        for (mistake in decoded) {
            if (seenIds.add(mistake.id)) {
                deduplicated.add(mistake)
                if (deduplicated.size >= MAX_SAVED_MISTAKES) break
            }
        }
        return deduplicated
    }

    private fun decodeMistake(obj: JSONObject): SavedMistake? {
        val plainText = obj.optSafeString(FIELD_PLAIN_TEXT).trim()
        if (plainText.isEmpty()) return null

        if (!obj.has(FIELD_ANSWER) || obj.isNull(FIELD_ANSWER)) return null
        val answer = obj.getInt(FIELD_ANSWER)

        val id = obj.optSafeString(FIELD_ID).trim().ifEmpty { plainText }
        val level = DifficultyLevel.fromNumber(
            obj.optInt(FIELD_LEVEL, DifficultyLevel.LEVEL_1_ADDITION.number)
        )
        val subTier = obj.optInt(FIELD_SUB_TIER, 1).coerceAtLeast(1)

        val opName = obj.optSafeString(FIELD_OPERATION)
        val operation = OperationType.entries.firstOrNull { it.name == opName }
            ?: level.primaryOperations.firstOrNull()
            ?: OperationType.ADDITION

        val tokensArray = obj.optJSONArray(FIELD_TOKENS)
        val decodedTokens = decodeTokens(tokensArray)
        val tokens = if (tokensArray == null || (tokensArray.length() > 0 && decodedTokens.isEmpty())) {
            listOf(MathToken.Text(plainText))
        } else {
            decodedTokens
        }

        return SavedMistake(
            id = id,
            plainText = plainText,
            tokens = tokens,
            answer = answer,
            level = level,
            subTier = subTier,
            operation = operation,
            hint = obj.optNullableString(FIELD_HINT),
            strategyName = obj.optNullableString(FIELD_STRATEGY_NAME),
            solutionSteps = decodeStringList(obj.optJSONArray(FIELD_SOLUTION_STEPS)),
            lastWrongInput = obj.optSafeString(FIELD_LAST_WRONG_INPUT),
            failCount = obj.optInt(FIELD_FAIL_COUNT, 1).coerceAtLeast(1),
            masteryHits = obj.optInt(FIELD_MASTERY_HITS, 0).coerceAtLeast(0),
            lastSeenEpochMs = obj.optLong(FIELD_LAST_SEEN_EPOCH_MS, 0L).coerceAtLeast(0L)
        )
    }

    private fun encodeTokens(tokens: List<MathToken>, depth: Int = 0): JSONArray {
        val array = JSONArray()
        if (depth >= MAX_TOKEN_DEPTH) return array
        for (token in tokens) {
            array.put(encodeToken(token, depth))
        }
        return array
    }

    private fun encodeToken(token: MathToken, depth: Int): JSONObject {
        val obj = JSONObject()
        when (token) {
            is MathToken.Text -> {
                obj.put(FIELD_TOKEN_TYPE, TOKEN_TYPE_TEXT)
                obj.put(FIELD_TOKEN_VALUE, token.value)
            }
            is MathToken.Operator -> {
                obj.put(FIELD_TOKEN_TYPE, TOKEN_TYPE_OPERATOR)
                obj.put(FIELD_TOKEN_SYMBOL, token.symbol)
            }
            is MathToken.Power -> {
                obj.put(FIELD_TOKEN_TYPE, TOKEN_TYPE_POWER)
                obj.put(FIELD_TOKEN_BASE, token.base)
                obj.put(FIELD_TOKEN_EXPONENT, token.exponent)
            }
            is MathToken.SquareRoot -> {
                obj.put(FIELD_TOKEN_TYPE, TOKEN_TYPE_SQUARE_ROOT)
                obj.put(FIELD_TOKEN_RADICAND, token.radicand)
            }
            is MathToken.Derivative -> {
                obj.put(FIELD_TOKEN_TYPE, TOKEN_TYPE_DERIVATIVE)
                obj.put(FIELD_TOKEN_EXPRESSION, encodeTokens(token.expressionTokens, depth + 1))
                if (token.evaluateAt != null) {
                    obj.put(FIELD_TOKEN_EVALUATE_AT, token.evaluateAt)
                }
            }
            is MathToken.DefiniteIntegral -> {
                obj.put(FIELD_TOKEN_TYPE, TOKEN_TYPE_DEFINITE_INTEGRAL)
                obj.put(FIELD_TOKEN_LOWER_BOUND, token.lowerBound)
                obj.put(FIELD_TOKEN_UPPER_BOUND, token.upperBound)
                obj.put(FIELD_TOKEN_INTEGRAND, encodeTokens(token.integrandTokens, depth + 1))
                obj.put(FIELD_TOKEN_VARIABLE, token.variable)
            }
        }
        return obj
    }

    private fun decodeTokens(array: JSONArray?, depth: Int = 0): List<MathToken> {
        if (array == null || array.length() == 0 || depth >= MAX_TOKEN_DEPTH) return emptyList()
        val result = ArrayList<MathToken>(array.length())
        for (i in 0 until array.length()) {
            val tokenObj = array.optJSONObject(i) ?: continue
            val token = runCatching { decodeToken(tokenObj, depth) }.getOrNull() ?: continue
            result.add(token)
        }
        return result
    }

    private fun decodeToken(obj: JSONObject, depth: Int): MathToken? {
        return when (obj.optSafeString(FIELD_TOKEN_TYPE)) {
            TOKEN_TYPE_TEXT -> {
                if (!obj.has(FIELD_TOKEN_VALUE) || obj.isNull(FIELD_TOKEN_VALUE)) return null
                MathToken.Text(value = obj.optString(FIELD_TOKEN_VALUE, ""))
            }
            TOKEN_TYPE_OPERATOR -> {
                if (!obj.has(FIELD_TOKEN_SYMBOL) || obj.isNull(FIELD_TOKEN_SYMBOL)) return null
                MathToken.Operator(symbol = obj.optString(FIELD_TOKEN_SYMBOL, ""))
            }
            TOKEN_TYPE_POWER -> {
                if (!obj.has(FIELD_TOKEN_BASE) || obj.isNull(FIELD_TOKEN_BASE)) return null
                if (!obj.has(FIELD_TOKEN_EXPONENT) || obj.isNull(FIELD_TOKEN_EXPONENT)) return null
                MathToken.Power(
                    base = obj.optString(FIELD_TOKEN_BASE, ""),
                    exponent = obj.optString(FIELD_TOKEN_EXPONENT, "")
                )
            }
            TOKEN_TYPE_SQUARE_ROOT -> {
                if (!obj.has(FIELD_TOKEN_RADICAND) || obj.isNull(FIELD_TOKEN_RADICAND)) return null
                MathToken.SquareRoot(radicand = obj.optString(FIELD_TOKEN_RADICAND, ""))
            }
            TOKEN_TYPE_DERIVATIVE -> {
                val expressionTokens = decodeTokens(obj.optJSONArray(FIELD_TOKEN_EXPRESSION), depth + 1)
                val evaluateAt = if (obj.has(FIELD_TOKEN_EVALUATE_AT) && !obj.isNull(FIELD_TOKEN_EVALUATE_AT)) {
                    runCatching { obj.getInt(FIELD_TOKEN_EVALUATE_AT) }.getOrNull()
                } else {
                    null
                }
                MathToken.Derivative(
                    expressionTokens = expressionTokens,
                    evaluateAt = evaluateAt
                )
            }
            TOKEN_TYPE_DEFINITE_INTEGRAL -> {
                if (!obj.has(FIELD_TOKEN_LOWER_BOUND) || obj.isNull(FIELD_TOKEN_LOWER_BOUND)) return null
                if (!obj.has(FIELD_TOKEN_UPPER_BOUND) || obj.isNull(FIELD_TOKEN_UPPER_BOUND)) return null
                val lowerBound = obj.getInt(FIELD_TOKEN_LOWER_BOUND)
                val upperBound = obj.getInt(FIELD_TOKEN_UPPER_BOUND)
                val integrandTokens = decodeTokens(obj.optJSONArray(FIELD_TOKEN_INTEGRAND), depth + 1)
                val variable = obj.optSafeString(FIELD_TOKEN_VARIABLE, "x").ifBlank { "x" }
                MathToken.DefiniteIntegral(
                    lowerBound = lowerBound,
                    upperBound = upperBound,
                    integrandTokens = integrandTokens,
                    variable = variable
                )
            }
            else -> null
        }
    }

    private fun encodeProgress(progress: LearningProgress): String {
        val root = JSONObject()
        root.put(FIELD_COMPLETED_LESSON_IDS, encodeStringCollection(progress.completedLessonIds))
        root.put(FIELD_TOTAL_MISTAKES_MASTERED, progress.totalMistakesMastered)
        return root.toString()
    }

    private fun decodeProgress(rawJson: String): LearningProgress {
        val root = JSONObject(rawJson)
        val completedIds = LinkedHashSet<String>()
        val lessonsArray = root.optJSONArray(FIELD_COMPLETED_LESSON_IDS)
        if (lessonsArray != null) {
            for (i in 0 until lessonsArray.length()) {
                if (lessonsArray.isNull(i)) continue
                val id = lessonsArray.optString(i, "").trim()
                if (id.isNotEmpty()) {
                    completedIds.add(id)
                }
            }
        }
        val mastered = root.optInt(FIELD_TOTAL_MISTAKES_MASTERED, 0).coerceAtLeast(0)
        return LearningProgress(
            completedLessonIds = completedIds.toSet(),
            totalMistakesMastered = mastered
        )
    }

    private fun encodeStringCollection(values: Collection<String>): JSONArray {
        val array = JSONArray()
        for (value in values) {
            array.put(value)
        }
        return array
    }

    private fun decodeStringList(array: JSONArray?): List<String> {
        if (array == null || array.length() == 0) return emptyList()
        val result = ArrayList<String>(array.length())
        for (i in 0 until array.length()) {
            if (array.isNull(i)) continue
            val value = array.optString(i, "")
            if (value.isNotEmpty()) {
                result.add(value)
            }
        }
        return result
    }

    private fun JSONObject.optSafeString(key: String, fallback: String = ""): String {
        if (!has(key) || isNull(key)) return fallback
        return optString(key, fallback)
    }

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key, "").takeIf { it.isNotEmpty() }
    }

    companion object {
        const val MAX_SAVED_MISTAKES = 60

        private const val PREFS_NAME = "mathpulse_learning"
        private const val KEY_MISTAKES_JSON = "saved_mistakes_json"
        private const val KEY_PROGRESS_JSON = "learning_progress_json"

        private const val MAX_TOKEN_DEPTH = 16

        private const val FIELD_ID = "id"
        private const val FIELD_PLAIN_TEXT = "plainText"
        private const val FIELD_TOKENS = "tokens"
        private const val FIELD_ANSWER = "answer"
        private const val FIELD_LEVEL = "level"
        private const val FIELD_SUB_TIER = "subTier"
        private const val FIELD_OPERATION = "operation"
        private const val FIELD_HINT = "hint"
        private const val FIELD_STRATEGY_NAME = "strategyName"
        private const val FIELD_SOLUTION_STEPS = "solutionSteps"
        private const val FIELD_LAST_WRONG_INPUT = "lastWrongInput"
        private const val FIELD_FAIL_COUNT = "failCount"
        private const val FIELD_MASTERY_HITS = "masteryHits"
        private const val FIELD_LAST_SEEN_EPOCH_MS = "lastSeenEpochMs"

        private const val FIELD_TOKEN_TYPE = "type"
        private const val FIELD_TOKEN_VALUE = "value"
        private const val FIELD_TOKEN_SYMBOL = "symbol"
        private const val FIELD_TOKEN_BASE = "base"
        private const val FIELD_TOKEN_EXPONENT = "exponent"
        private const val FIELD_TOKEN_RADICAND = "radicand"
        private const val FIELD_TOKEN_EXPRESSION = "expressionTokens"
        private const val FIELD_TOKEN_EVALUATE_AT = "evaluateAt"
        private const val FIELD_TOKEN_LOWER_BOUND = "lowerBound"
        private const val FIELD_TOKEN_UPPER_BOUND = "upperBound"
        private const val FIELD_TOKEN_INTEGRAND = "integrandTokens"
        private const val FIELD_TOKEN_VARIABLE = "variable"

        private const val TOKEN_TYPE_TEXT = "text"
        private const val TOKEN_TYPE_OPERATOR = "operator"
        private const val TOKEN_TYPE_POWER = "power"
        private const val TOKEN_TYPE_SQUARE_ROOT = "sqrt"
        private const val TOKEN_TYPE_DERIVATIVE = "derivative"
        private const val TOKEN_TYPE_DEFINITE_INTEGRAL = "integral"

        private const val FIELD_COMPLETED_LESSON_IDS = "completedLessonIds"
        private const val FIELD_TOTAL_MISTAKES_MASTERED = "totalMistakesMastered"

        private val MISTAKE_PRIORITY_COMPARATOR = compareByDescending<SavedMistake> { it.failCount }
            .thenByDescending { it.lastSeenEpochMs }
    }
}
