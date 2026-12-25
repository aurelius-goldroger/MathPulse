package com.mathpulse.app.domain.engine

import com.mathpulse.app.domain.academy.MentalMathAcademy
import com.mathpulse.app.domain.model.AnswerFeedback
import com.mathpulse.app.domain.model.DifficultyLevel
import com.mathpulse.app.domain.model.GameMode
import com.mathpulse.app.domain.model.GameSessionSummary
import com.mathpulse.app.domain.model.LearningProgress
import com.mathpulse.app.domain.model.MathProblem
import com.mathpulse.app.domain.model.MathToken
import com.mathpulse.app.domain.model.OperationType
import com.mathpulse.app.domain.model.PlayerStats
import com.mathpulse.app.domain.model.SavedMistake
import com.mathpulse.app.domain.model.UserPreferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class GuidedLearningVerificationTest {

    // =========================================================================
    // Lightweight in-memory test fakes
    // =========================================================================

    private class FakeFeedbackPort : FeedbackPort {
        var keyTapCount: Int = 0
            private set
        val correctStreaks: MutableList<Int> = mutableListOf()
        var wrongCount: Int = 0
            private set
        var timeoutCount: Int = 0
            private set
        var levelUpCount: Int = 0
            private set
        var countdownTickCount: Int = 0
            private set
        var lastSoundEnabled: Boolean? = null
            private set
        var lastHapticsEnabled: Boolean? = null
            private set
        var released: Boolean = false
            private set

        override fun onKeyTap() {
            keyTapCount++
        }

        override fun onCorrect(streak: Int) {
            correctStreaks.add(streak)
        }

        override fun onWrong() {
            wrongCount++
        }

        override fun onTimeout() {
            timeoutCount++
        }

        override fun onLevelUp() {
            levelUpCount++
        }

        override fun onCountdownTick() {
            countdownTickCount++
        }

        override fun updateSettings(soundEnabled: Boolean, hapticsEnabled: Boolean) {
            lastSoundEnabled = soundEnabled
            lastHapticsEnabled = hapticsEnabled
        }

        override fun release() {
            released = true
        }
    }

    private class FakePreferencesPort(
        initial: UserPreferences = UserPreferences()
    ) : PreferencesPort {
        private val _preferences = MutableStateFlow(initial)
        override val preferences: StateFlow<UserPreferences> = _preferences.asStateFlow()

        override fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
            _preferences.update(transform)
        }
    }

    private class FakeStatsPort(
        initialStats: PlayerStats = PlayerStats()
    ) : StatsPort {
        private val _stats = MutableStateFlow(initialStats)
        override val stats: StateFlow<PlayerStats> = _stats.asStateFlow()

        val recordedSummaries: MutableList<GameSessionSummary> = mutableListOf()

        override fun recordSession(summary: GameSessionSummary): Boolean {
            recordedSummaries.add(summary)
            val previousBest = _stats.value.highScoreByMode[summary.mode] ?: 0
            val isNewHigh = summary.totalScore > previousBest
            _stats.update { current ->
                val updatedHighScores = if (isNewHigh) {
                    current.highScoreByMode + (summary.mode to summary.totalScore)
                } else {
                    current.highScoreByMode
                }
                current.copy(
                    highScoreByMode = updatedHighScores,
                    totalGamesPlayed = current.totalGamesPlayed + 1,
                    totalProblemsSolved = current.totalProblemsSolved + summary.correctCount,
                    totalProblemsAttempted = current.totalProblemsAttempted + summary.totalAttempted,
                    allTimeBestStreak = maxOf(current.allTimeBestStreak, summary.bestStreak)
                )
            }
            return isNewHigh
        }

        override fun resetStats() {
            recordedSummaries.clear()
            _stats.value = PlayerStats()
        }
    }

    /**
     * In-memory [LearningPort] faithfully mirroring `LearningRepository` semantics:
     * deduplication by trimmed `plainText`, `failCount` escalation, `masteryHits` reset on
     * re-fail, graduation at [SavedMistake.requiredMasteryHits] incrementing
     * `totalMistakesMastered`, priority sorting, 60-item cap, and `completedLessonIds`.
     */
    private class FakeLearningPort(
        private val nowMsProvider: () -> Long = { 0L }
    ) : LearningPort {
        private val _savedMistakes = MutableStateFlow<List<SavedMistake>>(emptyList())
        override val savedMistakes: StateFlow<List<SavedMistake>> = _savedMistakes.asStateFlow()

        private val _progress = MutableStateFlow(LearningProgress())
        override val progress: StateFlow<LearningProgress> = _progress.asStateFlow()

        private var lastTimestampMs: Long = 0L

        private fun nextTimestampMs(): Long {
            val candidate = nowMsProvider()
            lastTimestampMs = maxOf(candidate, lastTimestampMs + 1L)
            return lastTimestampMs
        }

        override fun recordMistake(problem: MathProblem, userInput: String) {
            val key = problem.plainText.trim()
            if (key.isEmpty()) return

            val nowMs = nextTimestampMs()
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

            _savedMistakes.value = if (nextList.size > MAX_SAVED_MISTAKES) {
                ArrayList(nextList.subList(0, MAX_SAVED_MISTAKES))
            } else {
                nextList
            }
        }

        override fun recordMistakeSuccess(plainTextKey: String): Boolean {
            val normalizedKey = plainTextKey.trim()
            if (normalizedKey.isEmpty()) return false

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
                _savedMistakes.value = updatedMistakes
                _progress.update { current ->
                    current.copy(totalMistakesMastered = current.totalMistakesMastered + 1)
                }
                true
            } else {
                val updatedMistakes = ArrayList<SavedMistake>(currentMistakes)
                updatedMistakes[index] = mistake.copy(masteryHits = newHits)
                _savedMistakes.value = updatedMistakes
                false
            }
        }

        override fun removeMistake(mistakeId: String) {
            val normalizedId = mistakeId.trim()
            if (normalizedId.isEmpty() && mistakeId.isEmpty()) return
            _savedMistakes.update { current ->
                current.filterNot { it.id == mistakeId || it.id == normalizedId }
            }
        }

        override fun clearMistakes() {
            _savedMistakes.value = emptyList()
        }

        override fun markLessonCompleted(lessonId: String) {
            val normalizedId = lessonId.trim()
            if (normalizedId.isEmpty()) return
            _progress.update { current ->
                if (normalizedId in current.completedLessonIds) {
                    current
                } else {
                    current.copy(completedLessonIds = current.completedLessonIds + normalizedId)
                }
            }
        }

        override fun resetLearningProgress() {
            _savedMistakes.value = emptyList()
            _progress.value = LearningProgress()
        }

        companion object {
            private const val MAX_SAVED_MISTAKES = 60
            private val MISTAKE_PRIORITY_COMPARATOR = compareByDescending<SavedMistake> { it.failCount }
                .thenByDescending { it.lastSeenEpochMs }
        }
    }

    private data class ControllerHarness(
        val controller: GameSessionController,
        val feedback: FakeFeedbackPort,
        val stats: FakeStatsPort,
        val preferences: FakePreferencesPort,
        val learning: FakeLearningPort
    )

    private fun TestScope.createHarness(
        preferences: UserPreferences = UserPreferences(),
        seed: Int = 2026,
        learningPort: FakeLearningPort = FakeLearningPort(nowMsProvider = { testScheduler.currentTime })
    ): ControllerHarness {
        val fakeFeedback = FakeFeedbackPort()
        val fakeStats = FakeStatsPort()
        val fakePrefs = FakePreferencesPort(preferences)
        val queue = QuestionQueueBuffer(
            registry = MasterGeneratorRegistry,
            random = Random(seed),
            capacity = 4
        )
        val controller = GameSessionController(
            scope = backgroundScope,
            feedback = fakeFeedback,
            statsPort = fakeStats,
            preferencesPort = fakePrefs,
            queueBuffer = queue,
            progressionEngine = DifficultyProgressionEngine(),
            nowMsProvider = { testScheduler.currentTime },
            learningPort = learningPort
        )
        return ControllerHarness(
            controller = controller,
            feedback = fakeFeedback,
            stats = fakeStats,
            preferences = fakePrefs,
            learning = learningPort
        )
    }

    private fun typeAnswer(controller: GameSessionController, answer: Int) {
        if (answer < 0) {
            controller.onToggleSign()
        }
        abs(answer).toString().forEach { digit ->
            controller.onDigitPressed(digit)
        }
    }

    private fun guaranteedWrongAnswer(correctAnswer: Int): Int {
        return if (correctAnswer.toString().startsWith("9")) 88888 else 99999
    }

    private fun concreteProblem(
        id: Long,
        level: DifficultyLevel,
        operation: OperationType,
        tokens: List<MathToken>,
        plainText: String,
        answer: Int,
        subTier: Int = 2,
        hint: String? = null
    ): MathProblem = MathProblem(
        id = id,
        level = level,
        subTier = subTier,
        operation = operation,
        tokens = tokens,
        plainText = plainText,
        answer = answer,
        hint = hint
    )

    // =========================================================================
    // 1. Practice Mode — Guided Learning & Freedom to Err
    // =========================================================================

    @Test
    fun practiceMode_wrongAnswer_opensInlineLearningCardAndRecordsMistake() = runTest(StandardTestDispatcher()) {
        val harness = createHarness(
            preferences = UserPreferences(autoSubmitEnabled = true)
        )
        val controller = harness.controller

        controller.startGame(GameMode.PRACTICE, DifficultyLevel.LEVEL_3_MULTIPLICATION)
        val problem = controller.uiState.value.currentProblem
        assertNotNull(problem)
        problem!!

        assertEquals(GameMode.PRACTICE, controller.uiState.value.mode)
        assertNull(controller.uiState.value.learningCard)
        assertFalse(controller.uiState.value.hintRevealed)
        assertEquals(Int.MAX_VALUE, controller.uiState.value.livesRemaining)
        assertTrue(harness.learning.savedMistakes.value.isEmpty())

        // Submit a guaranteed wrong answer
        val wrongAnswer = guaranteedWrongAnswer(problem.answer)
        typeAnswer(controller, wrongAnswer)
        controller.onSubmit()

        val state = controller.uiState.value
        assertTrue(state.isActive)
        assertFalse(state.isFinished)
        assertEquals(Int.MAX_VALUE, state.livesRemaining)
        assertEquals(AnswerFeedback.WRONG, state.feedback)
        assertEquals(0, state.streak)
        assertEquals("", state.inputText)
        assertEquals(problem, state.currentProblem)
        assertNull("Guided mode must use inline learning card instead of timed toast", state.lastCorrectAnswerToast)
        assertEquals(1, harness.feedback.wrongCount)

        // Verify inline learning card payload and valid Academy lesson link
        val learningCard = state.learningCard
        assertNotNull("Expected inline learning card to open on wrong answer in PRACTICE", learningCard)
        learningCard!!
        assertEquals(problem, learningCard.problem)
        assertEquals(wrongAnswer.toString(), learningCard.userInput)
        assertFalse(learningCard.timedOut)
        assertFalse(learningCard.skippedToLearn)
        assertTrue(
            "Expected non-blank strategyName on learningCard",
            !learningCard.strategyName.isNullOrBlank()
        )
        assertTrue(
            "Expected non-empty explanationSteps on learningCard",
            learningCard.explanationSteps.isNotEmpty()
        )
        assertTrue(
            "Expected all explanationSteps to be non-blank",
            learningCard.explanationSteps.all { it.isNotBlank() }
        )

        val lessonId = learningCard.relatedLessonId
        assertNotNull("Expected non-null relatedLessonId on learningCard", lessonId)
        assertTrue("Expected non-blank relatedLessonId", lessonId!!.isNotBlank())
        assertNotNull(
            "Expected relatedLessonId '$lessonId' to resolve in MentalMathAcademy",
            MentalMathAcademy.lessonById(lessonId)
        )

        // Keypad and guided input controls must remain locked while learningCard != null
        val keyTapsBeforeLockChecks = harness.feedback.keyTapCount
        controller.onDigitPressed('7')
        controller.onToggleSign()
        controller.onBackspace()
        controller.onClear()
        controller.onSubmit()
        controller.revealHint()
        controller.skipAndLearn()

        val afterLockedInputs = controller.uiState.value
        assertEquals("", afterLockedInputs.inputText)
        assertEquals(learningCard, afterLockedInputs.learningCard)
        assertFalse(afterLockedInputs.hintRevealed)
        assertEquals(keyTapsBeforeLockChecks, harness.feedback.keyTapCount)

        // Verify FakeLearningPort recorded the missed problem accurately
        val mistakes = harness.learning.savedMistakes.value
        assertEquals(1, mistakes.size)
        val saved = mistakes.first()
        assertEquals(problem.plainText.trim(), saved.id)
        assertEquals(problem.plainText.trim(), saved.plainText)
        assertEquals(problem.answer, saved.answer)
        assertEquals(problem.level, saved.level)
        assertEquals(problem.operation, saved.operation)
        assertEquals(wrongAnswer.toString(), saved.lastWrongInput)
        assertEquals(1, saved.failCount)
        assertEquals(0, saved.masteryHits)
        assertEquals(1, saved.requiredMasteryHits)
    }

    @Test
    fun practiceMode_retryCurrentProblem_keepsSameProblemRevealsHintAndAcceptsCorrectAnswer() = runTest(StandardTestDispatcher()) {
        val harness = createHarness(
            preferences = UserPreferences(autoSubmitEnabled = true)
        )
        val controller = harness.controller

        controller.startGame(GameMode.PRACTICE, DifficultyLevel.LEVEL_1_ADDITION)
        val firstProblem = controller.uiState.value.currentProblem!!

        // Miss the problem to open the inline learning card
        typeAnswer(controller, guaranteedWrongAnswer(firstProblem.answer))
        controller.onSubmit()
        assertNotNull(controller.uiState.value.learningCard)
        assertFalse(controller.uiState.value.hintRevealed)
        assertEquals(1, harness.learning.savedMistakes.value.size)

        // Spend time reading the explanation, then tap "Tentar de novo"
        advanceTimeBy(1_500L)
        runCurrent()
        controller.retryCurrentProblem()

        val retryState = controller.uiState.value
        assertNull("retryCurrentProblem must dismiss learningCard", retryState.learningCard)
        assertEquals("retryCurrentProblem must preserve exact same problem", firstProblem, retryState.currentProblem)
        assertTrue("retryCurrentProblem must automatically reveal hint", retryState.hintRevealed)
        assertEquals("", retryState.inputText)
        assertEquals(AnswerFeedback.NONE, retryState.feedback)
        assertTrue(retryState.isActive)
        assertFalse(retryState.isFinished)

        // Advance virtual clock after retry and type the exact answer (auto-submits)
        advanceTimeBy(600L)
        runCurrent()
        typeAnswer(controller, firstProblem.answer)

        val afterCorrect = controller.uiState.value
        assertEquals(1, afterCorrect.correctCount)
        assertEquals(1, afterCorrect.streak)
        assertEquals(1, afterCorrect.bestStreak)
        assertTrue(afterCorrect.score > 0)
        assertEquals(AnswerFeedback.CORRECT, afterCorrect.feedback)
        assertEquals(600L, afterCorrect.lastReactionMs)
        assertEquals("", afterCorrect.inputText)
        assertFalse("hintRevealed must reset for the next problem", afterCorrect.hintRevealed)
        assertNull(afterCorrect.learningCard)
        assertNotNull(afterCorrect.currentProblem)
        assertNotEquals(firstProblem.id, afterCorrect.currentProblem!!.id)
        assertEquals(listOf(1), harness.feedback.correctStreaks)

        // Solving on retry also graduates the 1-fail mistake recorded moments earlier
        assertTrue(afterCorrect.mistakeGraduatedToast)
        assertTrue(harness.learning.savedMistakes.value.isEmpty())
        assertEquals(1, harness.learning.progress.value.totalMistakesMastered)
    }

    @Test
    fun practiceMode_revealHintAndSkipAndLearn_zeroPenalty() = runTest(StandardTestDispatcher()) {
        val harness = createHarness(
            preferences = UserPreferences(autoSubmitEnabled = true)
        )
        val controller = harness.controller

        controller.startGame(GameMode.PRACTICE, DifficultyLevel.LEVEL_4_DIVISION)
        val firstProblem = controller.uiState.value.currentProblem!!

        assertFalse(controller.uiState.value.hintRevealed)
        assertEquals(Int.MAX_VALUE, controller.uiState.value.livesRemaining)

        // Reveal hint without penalty
        controller.revealHint()
        assertTrue(controller.uiState.value.hintRevealed)
        assertNull(controller.uiState.value.learningCard)
        assertEquals(Int.MAX_VALUE, controller.uiState.value.livesRemaining)
        assertEquals(1, harness.feedback.keyTapCount)

        // Calling revealHint again is a safe no-op
        controller.revealHint()
        assertEquals(1, harness.feedback.keyTapCount)

        // Skip and learn: opens learningCard with skippedToLearn == true, records mistake, zero penalty
        controller.skipAndLearn()
        val skippedState = controller.uiState.value
        assertTrue(skippedState.isActive)
        assertFalse(skippedState.isFinished)
        assertEquals(Int.MAX_VALUE, skippedState.livesRemaining)
        assertEquals(Int.MAX_VALUE, skippedState.maxLives)
        assertEquals(AnswerFeedback.NONE, skippedState.feedback)
        assertEquals(0, harness.feedback.wrongCount)
        assertEquals(0, skippedState.questionCount)

        val learningCard = skippedState.learningCard
        assertNotNull("skipAndLearn must open inline learningCard", learningCard)
        learningCard!!
        assertTrue("skipAndLearn must flag skippedToLearn = true", learningCard.skippedToLearn)
        assertFalse(learningCard.timedOut)
        assertEquals(firstProblem, learningCard.problem)
        assertTrue(learningCard.explanationSteps.isNotEmpty())
        assertNotNull(learningCard.relatedLessonId)
        assertNotNull(MentalMathAcademy.lessonById(learningCard.relatedLessonId!!))

        // Mistake notebook records the skipped problem for future review
        assertEquals(1, harness.learning.savedMistakes.value.size)
        assertEquals(firstProblem.plainText.trim(), harness.learning.savedMistakes.value.first().plainText)

        // Continue after learning advances cleanly to a brand-new problem
        controller.continueAfterLearning()
        val nextState = controller.uiState.value
        assertTrue(nextState.isActive)
        assertFalse(nextState.isFinished)
        assertNull(nextState.learningCard)
        assertFalse(nextState.hintRevealed)
        assertEquals(AnswerFeedback.NONE, nextState.feedback)
        assertEquals("", nextState.inputText)
        assertEquals(Int.MAX_VALUE, nextState.livesRemaining)
        assertNotNull(nextState.currentProblem)
        assertNotEquals(firstProblem.id, nextState.currentProblem!!.id)

        // Finishing the session confirms zero wrong/timeout penalty in summary
        controller.finishGame()
        val summary = controller.uiState.value.summary
        assertNotNull(summary)
        summary!!
        assertEquals(0, summary.wrongCount)
        assertEquals(0, summary.timeoutCount)
    }

    // =========================================================================
    // 2. Mistake Review Queue, Graduation Toast, and Re-Enqueue
    // =========================================================================

    @Test
    fun mistakeReview_customProblems_tracksRemainingGraduatesAndFinishesAutomatically() = runTest(StandardTestDispatcher()) {
        val learningPort = FakeLearningPort(nowMsProvider = { testScheduler.currentTime })
        val harness = createHarness(
            preferences = UserPreferences(autoSubmitEnabled = true),
            learningPort = learningPort
        )
        val controller = harness.controller

        val problem1 = concreteProblem(
            id = 101L,
            level = DifficultyLevel.LEVEL_3_MULTIPLICATION,
            operation = OperationType.MULTIPLICATION,
            tokens = listOf(MathToken.Text("12"), MathToken.Operator("×"), MathToken.Text("7")),
            plainText = "12 × 7",
            answer = 84
        )
        val problem2 = concreteProblem(
            id = 102L,
            level = DifficultyLevel.LEVEL_5_EXPONENTS,
            operation = OperationType.EXPONENT,
            tokens = listOf(MathToken.Power("9", "2")),
            plainText = "9²",
            answer = 81
        )

        // Pre-save problem1 once (failCount = 1 -> requiredMasteryHits = 1)
        learningPort.recordMistake(problem1, "74")
        assertEquals(1, learningPort.savedMistakes.value.size)
        assertEquals(0, learningPort.progress.value.totalMistakesMastered)

        controller.startMistakeReview(listOf(problem1, problem2))

        val initialState = controller.uiState.value
        assertTrue(initialState.isActive)
        assertFalse(initialState.isFinished)
        assertEquals(GameMode.MISTAKE_REVIEW, initialState.mode)
        assertEquals(2, initialState.mistakeReviewRemaining)
        assertEquals(problem1, initialState.currentProblem)
        assertEquals(DifficultyLevel.LEVEL_3_MULTIPLICATION, initialState.currentLevel)
        assertEquals(Int.MAX_VALUE, initialState.livesRemaining)
        assertEquals(0L, initialState.totalTimeMs)
        assertFalse(initialState.mistakeGraduatedToast)

        // Solve problem1 -> graduates from FakeLearningPort, shows toast, remaining drops to 1
        advanceTimeBy(800L)
        runCurrent()
        typeAnswer(controller, problem1.answer)

        val afterFirst = controller.uiState.value
        assertTrue(afterFirst.isActive)
        assertFalse(afterFirst.isFinished)
        assertEquals(1, afterFirst.correctCount)
        assertEquals(1, afterFirst.streak)
        assertEquals(1, afterFirst.mistakeReviewRemaining)
        assertEquals(problem2, afterFirst.currentProblem)
        assertEquals(DifficultyLevel.LEVEL_5_EXPONENTS, afterFirst.currentLevel)
        assertTrue("Expected mistakeGraduatedToast = true immediately on graduation", afterFirst.mistakeGraduatedToast)
        assertTrue("Graduated mistake must be removed from notebook", learningPort.savedMistakes.value.isEmpty())
        assertEquals(1, learningPort.progress.value.totalMistakesMastered)

        // Graduated toast remains visible until exact 1,600ms, then auto-clears
        advanceTimeBy(1_599L)
        runCurrent()
        assertTrue("Toast must still be visible at 1,599ms", controller.uiState.value.mistakeGraduatedToast)

        advanceTimeBy(1L)
        runCurrent()
        assertFalse("Toast must clear at 1,600ms", controller.uiState.value.mistakeGraduatedToast)

        // Solve problem2 -> review queue empties and session finishes automatically
        advanceTimeBy(700L)
        runCurrent()
        typeAnswer(controller, problem2.answer)

        val finalState = controller.uiState.value
        assertTrue("Mistake review must finish automatically after final problem", finalState.isFinished)
        assertFalse(finalState.isActive)
        assertEquals(0, finalState.mistakeReviewRemaining)
        assertFalse(finalState.mistakeGraduatedToast)

        val summary = finalState.summary
        assertNotNull("Expected GameSessionSummary on automatic completion", summary)
        summary!!
        assertEquals(GameMode.MISTAKE_REVIEW, summary.mode)
        assertEquals(2, summary.correctCount)
        assertEquals(0, summary.wrongCount)
        assertEquals(0, summary.timeoutCount)
        assertEquals(2, summary.totalAttempted)
        assertEquals(100, summary.accuracyPercent)
        assertEquals(2, summary.bestStreak)
        assertEquals(DifficultyLevel.LEVEL_5_EXPONENTS, summary.highestLevelReached)
        assertEquals(2, summary.history.size)
        assertEquals(1, harness.stats.recordedSummaries.size)
    }

    @Test
    fun mistakeReview_wrongAnswerReEnqueuesProblemOnContinue() = runTest(StandardTestDispatcher()) {
        val harness = createHarness(
            preferences = UserPreferences(autoSubmitEnabled = true)
        )
        val controller = harness.controller

        val problem1 = concreteProblem(
            id = 201L,
            level = DifficultyLevel.LEVEL_3_MULTIPLICATION,
            operation = OperationType.MULTIPLICATION,
            tokens = listOf(MathToken.Text("14"), MathToken.Operator("×"), MathToken.Text("6")),
            plainText = "14 × 6",
            answer = 84
        )
        val problem2 = concreteProblem(
            id = 202L,
            level = DifficultyLevel.LEVEL_4_DIVISION,
            operation = OperationType.DIVISION,
            tokens = listOf(MathToken.Text("64"), MathToken.Operator("÷"), MathToken.Text("8")),
            plainText = "64 ÷ 8",
            answer = 8
        )

        controller.startMistakeReview(listOf(problem1, problem2))
        assertEquals(2, controller.uiState.value.mistakeReviewRemaining)
        assertEquals(problem1, controller.uiState.value.currentProblem)

        // Miss problem #1 -> inline learning card opens, remaining stays 2
        typeAnswer(controller, guaranteedWrongAnswer(problem1.answer))
        controller.onSubmit()

        val missedState = controller.uiState.value
        assertNotNull(missedState.learningCard)
        assertEquals(problem1, missedState.learningCard!!.problem)
        assertEquals(2, missedState.mistakeReviewRemaining)
        assertTrue(harness.learning.savedMistakes.value.any { it.plainText == problem1.plainText })

        // Continue after learning -> problem #1 is re-enqueued at tail, problem #2 becomes active, remaining stays 2
        controller.continueAfterLearning()

        val afterContinue = controller.uiState.value
        assertNull(afterContinue.learningCard)
        assertTrue(afterContinue.isActive)
        assertFalse(afterContinue.isFinished)
        assertEquals(
            "Re-enqueued problem #1 must keep mistakeReviewRemaining at 2",
            2,
            afterContinue.mistakeReviewRemaining
        )
        assertEquals(
            "problem #2 must become active immediately after continuing",
            problem2,
            afterContinue.currentProblem
        )
        assertEquals(problem2.level, afterContinue.currentLevel)

        // Solving problem #2 brings the re-enqueued problem #1 back to the front
        typeAnswer(controller, problem2.answer)
        val afterSecond = controller.uiState.value
        assertFalse(afterSecond.isFinished)
        assertEquals(1, afterSecond.mistakeReviewRemaining)
        assertEquals(problem1, afterSecond.currentProblem)

        // Solving the re-enqueued problem #1 finishes the review session cleanly
        typeAnswer(controller, problem1.answer)
        val finishedState = controller.uiState.value
        assertTrue(finishedState.isFinished)
        assertNotNull(finishedState.summary)
        assertEquals(2, finishedState.summary!!.correctCount)
        assertEquals(1, finishedState.summary!!.wrongCount)
        assertEquals(3, finishedState.summary!!.totalAttempted)
    }

    // =========================================================================
    // 3. Timed Mode — Non-Blocking Answer Toast & Mistake Recording
    // =========================================================================

    @Test
    fun timedMode_wrongAndTimeout_recordsMistakeAndShowsNonBlockingAnswerToast() = runTest(StandardTestDispatcher()) {
        val harness = createHarness(
            preferences = UserPreferences(autoSubmitEnabled = true, challengeTimerSeconds = 10)
        )
        val controller = harness.controller

        controller.startGame(GameMode.CHALLENGE_10S, DifficultyLevel.LEVEL_1_ADDITION)
        val firstProblem = controller.uiState.value.currentProblem!!

        // --- Part A: Wrong submit in CHALLENGE_10S ---
        val wrongInput = guaranteedWrongAnswer(firstProblem.answer)
        typeAnswer(controller, wrongInput)
        controller.onSubmit()

        val afterWrong = controller.uiState.value
        assertTrue(afterWrong.isActive)
        assertFalse(afterWrong.isFinished)
        assertEquals(2, afterWrong.livesRemaining)
        assertEquals(AnswerFeedback.WRONG, afterWrong.feedback)
        assertNull("Timed mode must never block with a learningCard", afterWrong.learningCard)
        assertEquals(firstProblem.answer.toString(), afterWrong.lastCorrectAnswerToast)

        // Mistake was recorded in FakeLearningPort
        assertEquals(1, harness.learning.savedMistakes.value.size)
        val wrongMistake = harness.learning.savedMistakes.value.first()
        assertEquals(firstProblem.plainText.trim(), wrongMistake.plainText)
        assertEquals(firstProblem.answer, wrongMistake.answer)
        assertEquals(wrongInput.toString(), wrongMistake.lastWrongInput)
        assertEquals(1, wrongMistake.failCount)

        // Brief 180ms wrong pulse locks input, then unlocks while toast stays visible
        controller.onDigitPressed('1')
        assertEquals("", controller.uiState.value.inputText)

        advanceTimeBy(180L)
        runCurrent()

        val afterPulse = controller.uiState.value
        assertEquals(AnswerFeedback.NONE, afterPulse.feedback)
        assertEquals(firstProblem.answer.toString(), afterPulse.lastCorrectAnswerToast)
        assertNotNull(afterPulse.currentProblem)
        assertNotEquals(firstProblem.id, afterPulse.currentProblem!!.id)
        assertEquals(10_000L, afterPulse.remainingTimeMs)

        // User can answer the next question immediately while the toast is still visible
        val secondProblem = afterPulse.currentProblem!!
        typeAnswer(controller, secondProblem.answer)

        val afterSecondAnswer = controller.uiState.value
        assertEquals(1, afterSecondAnswer.correctCount)
        assertEquals(1, afterSecondAnswer.streak)
        assertNotEquals(secondProblem.id, afterSecondAnswer.currentProblem?.id)
        assertEquals(
            "Toast must remain visible until 1,400ms elapse without blocking input",
            firstProblem.answer.toString(),
            afterSecondAnswer.lastCorrectAnswerToast
        )

        // Toast stays visible at 1,399ms (180 + 1,219) and auto-clears at exact 1,400ms
        advanceTimeBy(1_219L)
        runCurrent()
        assertEquals(firstProblem.answer.toString(), controller.uiState.value.lastCorrectAnswerToast)

        advanceTimeBy(1L)
        runCurrent()
        assertNull("lastCorrectAnswerToast must auto-clear at 1,400ms", controller.uiState.value.lastCorrectAnswerToast)

        // --- Part B: 10s Timeout in CHALLENGE_10S ---
        // Answer current question to start a fresh 10,000ms question timer cleanly
        val thirdProblem = controller.uiState.value.currentProblem!!
        typeAnswer(controller, thirdProblem.answer)

        val timedOutProblem = controller.uiState.value.currentProblem!!
        assertEquals(10_000L, controller.uiState.value.remainingTimeMs)
        assertEquals(2, controller.uiState.value.livesRemaining)
        val expectedFailCount = (
            harness.learning.savedMistakes.value
                .firstOrNull { it.plainText == timedOutProblem.plainText.trim() }
                ?.failCount ?: 0
            ) + 1

        // Just before 10,000ms (624 * 16ms = 9,984ms): no timeout yet
        advanceTimeBy(9_984L)
        runCurrent()
        assertEquals(0, harness.feedback.timeoutCount)
        assertEquals(2, controller.uiState.value.livesRemaining)
        assertEquals(timedOutProblem.id, controller.uiState.value.currentProblem?.id)
        assertNull(controller.uiState.value.lastCorrectAnswerToast)

        // Exact 10,000ms boundary -> timeout fires, records mistake, shows non-blocking toast
        advanceTimeBy(16L)
        runCurrent()

        val afterTimeout = controller.uiState.value
        assertEquals(1, harness.feedback.timeoutCount)
        assertEquals(1, afterTimeout.livesRemaining)
        assertTrue(afterTimeout.isActive)
        assertFalse(afterTimeout.isFinished)
        assertEquals(AnswerFeedback.TIMEOUT, afterTimeout.feedback)
        assertNull(afterTimeout.learningCard)
        assertEquals(timedOutProblem.answer.toString(), afterTimeout.lastCorrectAnswerToast)
        assertNotEquals(timedOutProblem.id, afterTimeout.currentProblem?.id)

        val recordedTimeoutMistake = harness.learning.savedMistakes.value
            .firstOrNull { it.plainText == timedOutProblem.plainText.trim() }
        assertNotNull("Timed-out problem must be recorded in FakeLearningPort", recordedTimeoutMistake)
        recordedTimeoutMistake!!
        assertEquals(expectedFailCount, recordedTimeoutMistake.failCount)
        assertEquals(timedOutProblem.answer, recordedTimeoutMistake.answer)
        assertEquals("", recordedTimeoutMistake.lastWrongInput)

        // Next question after timeout is immediately answerable even while timeout toast is visible
        val postTimeoutProblem = afterTimeout.currentProblem!!
        typeAnswer(controller, postTimeoutProblem.answer)
        assertEquals(3, controller.uiState.value.correctCount)
        assertEquals(timedOutProblem.answer.toString(), controller.uiState.value.lastCorrectAnswerToast)

        // Timeout toast auto-clears at exact 1,400ms
        advanceTimeBy(1_399L)
        runCurrent()
        assertEquals(timedOutProblem.answer.toString(), controller.uiState.value.lastCorrectAnswerToast)

        advanceTimeBy(1L)
        runCurrent()
        assertNull(controller.uiState.value.lastCorrectAnswerToast)
    }

    // =========================================================================
    // 4. Supplementary Verification — FakeLearningPort & Multi-Hit Graduation
    // =========================================================================

    @Test
    fun fakeLearningPort_deduplicationFailCountMasteryGraduationAndLessons() {
        var virtualTime = 1_000L
        val port = FakeLearningPort(nowMsProvider = { virtualTime })

        val problem = concreteProblem(
            id = 301L,
            level = DifficultyLevel.LEVEL_6_SQUARE_ROOTS,
            operation = OperationType.SQUARE_ROOT,
            tokens = listOf(MathToken.SquareRoot("144")),
            plainText = "√144",
            answer = 12
        )

        // First miss -> failCount = 1, requiredMasteryHits = 1
        port.recordMistake(problem, "14")
        assertEquals(1, port.savedMistakes.value.size)
        assertEquals(1, port.savedMistakes.value.first().failCount)
        assertEquals(1, port.savedMistakes.value.first().requiredMasteryHits)
        assertEquals("14", port.savedMistakes.value.first().lastWrongInput)

        // Duplicate miss -> deduplicated, failCount = 2, requiredMasteryHits = 2, masteryHits reset
        virtualTime = 2_000L
        port.recordMistake(problem, "11")
        assertEquals(1, port.savedMistakes.value.size)
        val repeated = port.savedMistakes.value.first()
        assertEquals(2, repeated.failCount)
        assertEquals(2, repeated.requiredMasteryHits)
        assertEquals(0, repeated.masteryHits)
        assertEquals("11", repeated.lastWrongInput)

        // First success -> masteryHits = 1, does NOT graduate yet
        assertFalse(port.recordMistakeSuccess("√144"))
        assertEquals(1, port.savedMistakes.value.size)
        assertEquals(1, port.savedMistakes.value.first().masteryHits)
        assertEquals(0, port.progress.value.totalMistakesMastered)

        // Second success -> reaches requiredMasteryHits (2), graduates & increments totalMistakesMastered
        assertTrue(port.recordMistakeSuccess("√144"))
        assertTrue(port.savedMistakes.value.isEmpty())
        assertEquals(1, port.progress.value.totalMistakesMastered)

        // Subsequent success for unknown key returns false
        assertFalse(port.recordMistakeSuccess("√144"))

        // Lesson completion deduplication & reset
        port.markLessonCompleted("sqrt_landmarks_lastdigit")
        port.markLessonCompleted("sqrt_landmarks_lastdigit")
        port.markLessonCompleted("mul_double_halve")
        assertEquals(
            setOf("sqrt_landmarks_lastdigit", "mul_double_halve"),
            port.progress.value.completedLessonIds
        )

        port.resetLearningProgress()
        assertTrue(port.savedMistakes.value.isEmpty())
        assertEquals(LearningProgress(), port.progress.value)
    }

    @Test
    fun mistakeReview_loadsFromLearningPortAndRespectsTwoHitGraduationAcrossSessions() = runTest(StandardTestDispatcher()) {
        val learningPort = FakeLearningPort(nowMsProvider = { testScheduler.currentTime })
        val harness = createHarness(
            preferences = UserPreferences(autoSubmitEnabled = true),
            learningPort = learningPort
        )
        val controller = harness.controller

        val trickyProblem = concreteProblem(
            id = 401L,
            level = DifficultyLevel.LEVEL_5_EXPONENTS,
            operation = OperationType.EXPONENT,
            tokens = listOf(MathToken.Power("15", "2")),
            plainText = "15²",
            answer = 225
        )

        // Record twice -> failCount = 2 -> requires 2 consecutive review hits to graduate
        learningPort.recordMistake(trickyProblem, "215")
        learningPort.recordMistake(trickyProblem, "235")
        assertEquals(1, learningPort.savedMistakes.value.size)
        assertEquals(2, learningPort.savedMistakes.value.first().requiredMasteryHits)

        // Session 1: startMistakeReview(null) loads directly from learningPort.savedMistakes
        controller.startMistakeReview()
        assertEquals(GameMode.MISTAKE_REVIEW, controller.uiState.value.mode)
        assertEquals(1, controller.uiState.value.mistakeReviewRemaining)
        assertEquals("15²", controller.uiState.value.currentProblem?.plainText)

        typeAnswer(controller, 225)
        assertTrue(controller.uiState.value.isFinished)
        assertEquals(1, controller.uiState.value.summary?.correctCount)
        assertEquals(1, learningPort.savedMistakes.value.size)
        assertEquals(1, learningPort.savedMistakes.value.first().masteryHits)
        assertEquals(0, learningPort.progress.value.totalMistakesMastered)

        // Session 2: second clean hit graduates the problem permanently
        controller.startMistakeReview()
        assertEquals(1, controller.uiState.value.mistakeReviewRemaining)
        assertEquals("15²", controller.uiState.value.currentProblem?.plainText)

        typeAnswer(controller, 225)
        assertTrue(controller.uiState.value.isFinished)
        assertTrue(learningPort.savedMistakes.value.isEmpty())
        assertEquals(1, learningPort.progress.value.totalMistakesMastered)
    }

    @Test
    fun mistakeReview_emptyNotebook_fallsBackToUntimedGuidedPractice() = runTest(StandardTestDispatcher()) {
        val harness = createHarness(
            preferences = UserPreferences(autoSubmitEnabled = true)
        )
        val controller = harness.controller

        assertTrue(harness.learning.savedMistakes.value.isEmpty())

        controller.startGame(GameMode.MISTAKE_REVIEW, DifficultyLevel.LEVEL_2_SUBTRACTION)
        val initial = controller.uiState.value
        assertTrue(initial.isActive)
        assertFalse(initial.isFinished)
        assertEquals(GameMode.MISTAKE_REVIEW, initial.mode)
        assertEquals(0, initial.mistakeReviewRemaining)
        assertEquals(DifficultyLevel.LEVEL_2_SUBTRACTION, initial.currentLevel)
        assertNotNull(initial.currentProblem)

        // Solving a generated fallback problem continues instead of auto-finishing
        val firstProblem = initial.currentProblem!!
        typeAnswer(controller, firstProblem.answer)
        val afterSolve = controller.uiState.value
        assertTrue(afterSolve.isActive)
        assertFalse(afterSolve.isFinished)
        assertEquals(1, afterSolve.correctCount)
        assertNotEquals(firstProblem.id, afterSolve.currentProblem?.id)

        // Missing a problem still opens the guided inline learning card
        val secondProblem = afterSolve.currentProblem!!
        typeAnswer(controller, guaranteedWrongAnswer(secondProblem.answer))
        controller.onSubmit()
        assertNotNull(controller.uiState.value.learningCard)
        assertEquals(1, harness.learning.savedMistakes.value.size)
    }
}
