package com.mathpulse.app.domain.engine

import com.mathpulse.app.domain.model.AnswerFeedback
import com.mathpulse.app.domain.model.DifficultyLevel
import com.mathpulse.app.domain.model.GameMode
import com.mathpulse.app.domain.model.GameSessionSummary
import com.mathpulse.app.domain.model.MathProblem
import com.mathpulse.app.domain.model.MathToken
import com.mathpulse.app.domain.model.MentalMathTips
import com.mathpulse.app.domain.model.OperationType
import com.mathpulse.app.domain.model.PlayerStats
import com.mathpulse.app.domain.model.RoundAnswerRecord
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
class EngineVerificationTest {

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

    private data class ControllerHarness(
        val controller: GameSessionController,
        val feedback: FakeFeedbackPort,
        val stats: FakeStatsPort,
        val preferences: FakePreferencesPort
    )

    private fun TestScope.createHarness(
        preferences: UserPreferences = UserPreferences(),
        seed: Int = 2025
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
            nowMsProvider = { testScheduler.currentTime }
        )
        return ControllerHarness(
            controller = controller,
            feedback = fakeFeedback,
            stats = fakeStats,
            preferences = fakePrefs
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

    private fun sampleProblem(
        id: Long,
        operation: OperationType,
        level: DifficultyLevel = DifficultyLevel.LEVEL_1_ADDITION,
        subTier: Int = 1,
        answer: Int = 10
    ): MathProblem = MathProblem(
        id = id,
        level = level,
        subTier = subTier,
        operation = operation,
        tokens = listOf(MathToken.Text("5"), MathToken.Operator("+"), MathToken.Text("5")),
        plainText = "5 + 5",
        answer = answer
    )

    // =========================================================================
    // 1. ScoreCalculator tests
    // =========================================================================

    @Test
    fun scoreCalculator_multiplierForStreak_matchesAllProgressionTiers() {
        assertEquals(1.0f, ScoreCalculator.multiplierForStreak(-5), 0.0001f)
        assertEquals(1.0f, ScoreCalculator.multiplierForStreak(0), 0.0001f)
        assertEquals(1.0f, ScoreCalculator.multiplierForStreak(2), 0.0001f)

        assertEquals(1.25f, ScoreCalculator.multiplierForStreak(3), 0.0001f)
        assertEquals(1.25f, ScoreCalculator.multiplierForStreak(5), 0.0001f)

        assertEquals(1.5f, ScoreCalculator.multiplierForStreak(6), 0.0001f)
        assertEquals(1.5f, ScoreCalculator.multiplierForStreak(9), 0.0001f)

        assertEquals(2.0f, ScoreCalculator.multiplierForStreak(10), 0.0001f)
        assertEquals(2.0f, ScoreCalculator.multiplierForStreak(14), 0.0001f)

        assertEquals(2.5f, ScoreCalculator.multiplierForStreak(15), 0.0001f)
        assertEquals(2.5f, ScoreCalculator.multiplierForStreak(24), 0.0001f)

        assertEquals(3.0f, ScoreCalculator.multiplierForStreak(25), 0.0001f)
        assertEquals(3.0f, ScoreCalculator.multiplierForStreak(80), 0.0001f)
    }

    @Test
    fun scoreCalculator_calculatePoints_speedBonusIncreasesForFasterAnswers() {
        val level = DifficultyLevel.LEVEL_3_MULTIPLICATION
        val maxTimeMs = 10_000L

        val instant = ScoreCalculator.calculatePoints(level, subTier = 2, streak = 3, reactionTimeMs = 0L, maxTimeMs = maxTimeMs)
        val fast = ScoreCalculator.calculatePoints(level, subTier = 2, streak = 3, reactionTimeMs = 1_500L, maxTimeMs = maxTimeMs)
        val medium = ScoreCalculator.calculatePoints(level, subTier = 2, streak = 3, reactionTimeMs = 5_000L, maxTimeMs = maxTimeMs)
        val slow = ScoreCalculator.calculatePoints(level, subTier = 2, streak = 3, reactionTimeMs = 9_500L, maxTimeMs = maxTimeMs)
        val atLimit = ScoreCalculator.calculatePoints(level, subTier = 2, streak = 3, reactionTimeMs = 10_000L, maxTimeMs = maxTimeMs)
        val overLimit = ScoreCalculator.calculatePoints(level, subTier = 2, streak = 3, reactionTimeMs = 15_000L, maxTimeMs = maxTimeMs)

        assertTrue(instant > fast)
        assertTrue(fast > medium)
        assertTrue(medium > slow)
        assertTrue(slow > atLimit)
        assertEquals(atLimit, overLimit)

        // Exact formula check: L1 (100 base) + subTier 3 (+40) + 0 speed bonus (untimed) * 2.0 (streak 10) = 280
        val untimed = ScoreCalculator.calculatePoints(
            level = DifficultyLevel.LEVEL_1_ADDITION,
            subTier = 3,
            streak = 10,
            reactionTimeMs = 500L,
            maxTimeMs = 0L
        )
        assertEquals(280, untimed)

        // Exact speed bonus check: L1 (100 base) + 0 subTier + 50 max speed bonus * 1.0 = 150
        val maxSpeed = ScoreCalculator.calculatePoints(
            level = DifficultyLevel.LEVEL_1_ADDITION,
            subTier = 1,
            streak = 1,
            reactionTimeMs = 0L,
            maxTimeMs = 10_000L
        )
        assertEquals(150, maxSpeed)
    }

    @Test
    fun scoreCalculator_survivalDurationMs_decreasesWithStreakAndClampsAtFloor() {
        assertEquals(10_000L, ScoreCalculator.survivalDurationMs(baseSeconds = 10, streak = -2))
        assertEquals(10_000L, ScoreCalculator.survivalDurationMs(baseSeconds = 10, streak = 0))
        assertEquals(10_000L, ScoreCalculator.survivalDurationMs(baseSeconds = 10, streak = 2))
        assertEquals(9_650L, ScoreCalculator.survivalDurationMs(baseSeconds = 10, streak = 3))
        assertEquals(9_300L, ScoreCalculator.survivalDurationMs(baseSeconds = 10, streak = 6))
        assertEquals(8_250L, ScoreCalculator.survivalDurationMs(baseSeconds = 10, streak = 15))

        // 16 steps * 350ms = 5,600ms reduction -> 10,000 - 5,600 = 4,400 -> clamped to 4,500ms floor
        assertEquals(4_500L, ScoreCalculator.survivalDurationMs(baseSeconds = 10, streak = 48))
        assertEquals(4_500L, ScoreCalculator.survivalDurationMs(baseSeconds = 10, streak = 200))
        assertEquals(4_500L, ScoreCalculator.survivalDurationMs(baseSeconds = 3, streak = 0))
    }

    // =========================================================================
    // 2. DifficultyProgressionEngine tests
    // =========================================================================

    @Test
    fun progressionEngine_escalatesSubTierOnFastAndNormalStreaks() {
        val engine = DifficultyProgressionEngine()

        // Fast streak (<= 3,500ms): escalates every 2 consecutive correct answers
        val fast1 = engine.computeNext(
            currentLevel = DifficultyLevel.LEVEL_1_ADDITION,
            currentSubTier = 1,
            streak = 1,
            reactionMs = 2_000L,
            autoEscalate = true,
            isCorrect = true
        )
        assertEquals(ProgressionSnapshot(DifficultyLevel.LEVEL_1_ADDITION, 1, leveledUp = false), fast1)

        val fast2 = engine.computeNext(
            currentLevel = DifficultyLevel.LEVEL_1_ADDITION,
            currentSubTier = 1,
            streak = 2,
            reactionMs = 3_500L, // exact boundary still counts as fast
            autoEscalate = true,
            isCorrect = true
        )
        assertEquals(ProgressionSnapshot(DifficultyLevel.LEVEL_1_ADDITION, 2, leveledUp = false), fast2)

        // Normal streak (> 3,500ms): does NOT escalate on streak 2, escalates on streak 3
        val normal2 = engine.computeNext(
            currentLevel = DifficultyLevel.LEVEL_1_ADDITION,
            currentSubTier = 1,
            streak = 2,
            reactionMs = 3_501L,
            autoEscalate = true,
            isCorrect = true
        )
        assertEquals(ProgressionSnapshot(DifficultyLevel.LEVEL_1_ADDITION, 1, leveledUp = false), normal2)

        val normal3 = engine.computeNext(
            currentLevel = DifficultyLevel.LEVEL_1_ADDITION,
            currentSubTier = 1,
            streak = 3,
            reactionMs = 5_000L,
            autoEscalate = true,
            isCorrect = true
        )
        assertEquals(ProgressionSnapshot(DifficultyLevel.LEVEL_1_ADDITION, 2, leveledUp = false), normal3)
    }

    @Test
    fun progressionEngine_levelsUpFromSubTier5WhenAutoEscalateTrue() {
        val engine = DifficultyProgressionEngine()

        val promoted = engine.computeNext(
            currentLevel = DifficultyLevel.LEVEL_2_SUBTRACTION,
            currentSubTier = 5,
            streak = 2,
            reactionMs = 1_800L,
            autoEscalate = true,
            isCorrect = true
        )
        assertEquals(DifficultyLevel.LEVEL_3_MULTIPLICATION, promoted.level)
        assertEquals(1, promoted.subTier)
        assertTrue(promoted.leveledUp)

        val promotedToMaster = engine.computeNext(
            currentLevel = DifficultyLevel.LEVEL_9_INTEGRALS,
            currentSubTier = 5,
            streak = 3,
            reactionMs = 4_200L,
            autoEscalate = true,
            isCorrect = true
        )
        assertEquals(DifficultyLevel.LEVEL_10_MASTER, promotedToMaster.level)
        assertEquals(1, promotedToMaster.subTier)
        assertTrue(promotedToMaster.leveledUp)
    }

    @Test
    fun progressionEngine_doesNotLevelUpWhenAutoEscalateFalse_practiceMode() {
        val engine = DifficultyProgressionEngine()

        val stayedAtSubTier5 = engine.computeNext(
            currentLevel = DifficultyLevel.LEVEL_4_DIVISION,
            currentSubTier = 5,
            streak = 2,
            reactionMs = 1_200L,
            autoEscalate = false,
            isCorrect = true
        )
        assertEquals(DifficultyLevel.LEVEL_4_DIVISION, stayedAtSubTier5.level)
        assertEquals(5, stayedAtSubTier5.subTier)
        assertFalse(stayedAtSubTier5.leveledUp)
    }

    @Test
    fun progressionEngine_dropsSubTierOnWrongAnswerWithoutDemotingLevel() {
        val engine = DifficultyProgressionEngine()

        val dropped = engine.computeNext(
            currentLevel = DifficultyLevel.LEVEL_5_EXPONENTS,
            currentSubTier = 4,
            streak = 0,
            reactionMs = 4_000L,
            autoEscalate = true,
            isCorrect = false
        )
        assertEquals(DifficultyLevel.LEVEL_5_EXPONENTS, dropped.level)
        assertEquals(3, dropped.subTier)
        assertFalse(dropped.leveledUp)

        val flooredAtSubTier1 = engine.computeNext(
            currentLevel = DifficultyLevel.LEVEL_5_EXPONENTS,
            currentSubTier = 1,
            streak = 0,
            reactionMs = 4_000L,
            autoEscalate = true,
            isCorrect = false
        )
        assertEquals(DifficultyLevel.LEVEL_5_EXPONENTS, flooredAtSubTier1.level)
        assertEquals(1, flooredAtSubTier1.subTier)
        assertFalse(flooredAtSubTier1.leveledUp)
    }

    @Test
    fun progressionEngine_clampsAtLevel10Master() {
        val engine = DifficultyProgressionEngine()

        val clamped = engine.computeNext(
            currentLevel = DifficultyLevel.LEVEL_10_MASTER,
            currentSubTier = 5,
            streak = 6,
            reactionMs = 900L,
            autoEscalate = true,
            isCorrect = true
        )
        assertEquals(DifficultyLevel.LEVEL_10_MASTER, clamped.level)
        assertEquals(5, clamped.subTier)
        assertFalse(clamped.leveledUp)
    }

    // =========================================================================
    // 3. QuestionQueueBuffer tests
    // =========================================================================

    @Test
    fun queueBuffer_primingKeepsBufferWarm() {
        val buffer = QuestionQueueBuffer(
            registry = MasterGeneratorRegistry,
            random = Random(77),
            capacity = 4
        )
        assertEquals(0, buffer.bufferedCount)

        buffer.prime(DifficultyLevel.LEVEL_1_ADDITION, subTier = 2)
        assertEquals(4, buffer.bufferedCount)

        repeat(10) {
            val problem = buffer.nextProblem(DifficultyLevel.LEVEL_1_ADDITION, subTier = 2)
            assertEquals(DifficultyLevel.LEVEL_1_ADDITION, problem.level)
            assertEquals(2, problem.subTier)
            assertEquals(4, buffer.bufferedCount)
        }
    }

    @Test
    fun queueBuffer_deduplicatesConsecutiveProblems() {
        val buffer = QuestionQueueBuffer(
            registry = MasterGeneratorRegistry,
            random = Random(1234),
            capacity = 4
        )
        val levelsToCheck = listOf(
            DifficultyLevel.LEVEL_1_ADDITION to 1,
            DifficultyLevel.LEVEL_3_MULTIPLICATION to 2,
            DifficultyLevel.LEVEL_5_EXPONENTS to 2,
            DifficultyLevel.LEVEL_6_SQUARE_ROOTS to 3
        )

        for ((level, subTier) in levelsToCheck) {
            buffer.clear()
            buffer.prime(level, subTier)
            var previousText: String? = null
            repeat(25) {
                val problem = buffer.nextProblem(level, subTier)
                assertNotEquals(
                    "Consecutive duplicate expression found for $level tier $subTier: ${problem.plainText}",
                    previousText,
                    problem.plainText
                )
                previousText = problem.plainText
            }
        }
    }

    @Test
    fun queueBuffer_switchesCleanlyOnLevelAndSubTierChange() {
        val buffer = QuestionQueueBuffer(
            registry = MasterGeneratorRegistry,
            random = Random(303),
            capacity = 4
        )
        buffer.prime(DifficultyLevel.LEVEL_1_ADDITION, subTier = 1)
        assertEquals(4, buffer.bufferedCount)

        // Sub-tier change within the same level
        val tier4Problem = buffer.nextProblem(DifficultyLevel.LEVEL_1_ADDITION, subTier = 4)
        assertEquals(DifficultyLevel.LEVEL_1_ADDITION, tier4Problem.level)
        assertEquals(4, tier4Problem.subTier)
        assertEquals(4, buffer.bufferedCount)

        // Level change
        val derivativeProblem = buffer.nextProblem(DifficultyLevel.LEVEL_8_DERIVATIVES, subTier = 2)
        assertEquals(DifficultyLevel.LEVEL_8_DERIVATIVES, derivativeProblem.level)
        assertEquals(2, derivativeProblem.subTier)
        assertEquals(4, buffer.bufferedCount)

        // Re-priming to a different level discards stale lookahead items
        buffer.prime(DifficultyLevel.LEVEL_9_INTEGRALS, subTier = 3)
        assertEquals(4, buffer.bufferedCount)
        val integralProblem = buffer.nextProblem(DifficultyLevel.LEVEL_9_INTEGRALS, subTier = 3)
        assertEquals(DifficultyLevel.LEVEL_9_INTEGRALS, integralProblem.level)
        assertEquals(3, integralProblem.subTier)
    }

    @Test
    fun queueBuffer_clearEmptiesBuffer() {
        val buffer = QuestionQueueBuffer(
            registry = MasterGeneratorRegistry,
            random = Random(55),
            capacity = 4
        )
        buffer.prime(DifficultyLevel.LEVEL_3_MULTIPLICATION, subTier = 1)
        assertEquals(4, buffer.bufferedCount)

        buffer.clear()
        assertEquals(0, buffer.bufferedCount)

        // Refills cleanly on subsequent request
        val problem = buffer.nextProblem(DifficultyLevel.LEVEL_3_MULTIPLICATION, subTier = 1)
        assertEquals(DifficultyLevel.LEVEL_3_MULTIPLICATION, problem.level)
        assertEquals(4, buffer.bufferedCount)
    }

    // =========================================================================
    // 4. PrecisionTimer direct verification
    // =========================================================================

    @Test
    fun precisionTimer_emitsCountdownSecondsAndCompletesDeterministically() = runTest(StandardTestDispatcher()) {
        val timer = PrecisionTimer(
            scope = backgroundScope,
            nowMsProvider = { testScheduler.currentTime }
        )
        val ticks = mutableListOf<Long>()
        val countdownSeconds = mutableListOf<Int>()
        var finishedCount = 0

        timer.start(
            durationMs = 4_000L,
            onTick = { ticks.add(it) },
            onCountdownSecond = { countdownSeconds.add(it) },
            onFinished = { finishedCount++ }
        )

        assertEquals(4_000L, ticks.first())

        advanceTimeBy(3_904L)
        runCurrent()
        assertEquals(0, finishedCount)
        assertEquals(listOf(3, 2, 1), countdownSeconds)

        advanceTimeBy(96L)
        runCurrent()
        assertEquals(1, finishedCount)
        assertEquals(0L, ticks.last())
    }

    @Test
    fun precisionTimer_pauseAndResumePreserveExactRemainingTime() = runTest(StandardTestDispatcher()) {
        val timer = PrecisionTimer(
            scope = backgroundScope,
            nowMsProvider = { testScheduler.currentTime }
        )
        var finishedCount = 0
        var lastTick = -1L

        timer.start(
            durationMs = 10_000L,
            onTick = { lastTick = it },
            onCountdownSecond = {},
            onFinished = { finishedCount++ }
        )

        advanceTimeBy(2_400L)
        runCurrent()
        val pausedRemaining = timer.pause()
        assertEquals(7_600L, pausedRemaining)
        assertEquals(7_600L, lastTick)

        advanceTimeBy(20_000L)
        runCurrent()
        assertEquals(0, finishedCount)
        assertEquals(7_600L, lastTick)

        timer.resume()
        advanceTimeBy(7_504L)
        runCurrent()
        assertEquals(0, finishedCount)

        advanceTimeBy(96L)
        runCurrent()
        assertEquals(1, finishedCount)
        assertEquals(0L, lastTick)
    }

    // =========================================================================
    // 5. GameSessionController tests (deterministic virtual clock & runTest)
    // =========================================================================

    @Test
    fun controller_zeroDelayAutoSubmit_immediatelyScoresAdvancesAndNotifiesFeedback() = runTest(StandardTestDispatcher()) {
        val harness = createHarness(
            preferences = UserPreferences(autoSubmitEnabled = true, challengeTimerSeconds = 10)
        )
        val controller = harness.controller

        controller.startGame(GameMode.CHALLENGE_10S, DifficultyLevel.LEVEL_1_ADDITION)
        val firstProblem = controller.uiState.value.currentProblem
        assertNotNull(firstProblem)
        firstProblem!!

        // Simulate 1,200ms reaction time before typing
        advanceTimeBy(1_200L)
        runCurrent()

        typeAnswer(controller, firstProblem.answer)

        // Zero-delay: state must update immediately without calling onSubmit() or advancing time
        val state = controller.uiState.value
        val expectedPoints = ScoreCalculator.calculatePoints(
            level = firstProblem.level,
            subTier = firstProblem.subTier,
            streak = 1,
            reactionTimeMs = 1_200L,
            maxTimeMs = 10_000L
        )
        assertEquals(1, state.correctCount)
        assertEquals(1, state.questionCount)
        assertEquals(expectedPoints, state.score)
        assertEquals(expectedPoints, state.lastPointsDelta)
        assertEquals(1, state.streak)
        assertEquals(1, state.bestStreak)
        assertEquals(1_200L, state.lastReactionMs)
        assertEquals("", state.inputText)
        assertEquals(AnswerFeedback.CORRECT, state.feedback)
        assertNotNull(state.currentProblem)
        assertNotEquals(firstProblem.id, state.currentProblem!!.id)
        assertEquals(10_000L, state.remainingTimeMs)
        assertEquals(listOf(1), harness.feedback.correctStreaks)
    }

    @Test
    fun controller_manualSubmitMode_doesNotAutoSubmitUntilOnSubmitCalled() = runTest(StandardTestDispatcher()) {
        val harness = createHarness(
            preferences = UserPreferences(autoSubmitEnabled = false, challengeTimerSeconds = 10)
        )
        val controller = harness.controller

        controller.startGame(GameMode.CHALLENGE_10S, DifficultyLevel.LEVEL_1_ADDITION)
        val firstProblem = controller.uiState.value.currentProblem!!

        advanceTimeBy(900L)
        runCurrent()

        typeAnswer(controller, firstProblem.answer)

        // Must NOT auto-submit yet
        val beforeSubmit = controller.uiState.value
        assertEquals(firstProblem.id, beforeSubmit.currentProblem?.id)
        assertEquals(firstProblem.answer.toString(), beforeSubmit.inputText)
        assertEquals(0, beforeSubmit.correctCount)
        assertEquals(0, beforeSubmit.score)
        assertEquals(0, beforeSubmit.streak)
        assertTrue(harness.feedback.correctStreaks.isEmpty())

        // Now explicitly submit
        controller.onSubmit()

        val afterSubmit = controller.uiState.value
        assertEquals(1, afterSubmit.correctCount)
        assertTrue(afterSubmit.score > 0)
        assertEquals(1, afterSubmit.streak)
        assertEquals("", afterSubmit.inputText)
        assertNotEquals(firstProblem.id, afterSubmit.currentProblem?.id)
        assertEquals(listOf(1), harness.feedback.correctStreaks)
    }

    @Test
    fun controller_negativeAnswerInputViaToggleSign_worksAndAutoSubmits() = runTest(StandardTestDispatcher()) {
        val harness = createHarness(
            preferences = UserPreferences(autoSubmitEnabled = true),
            seed = 2025
        )
        val controller = harness.controller

        // LEVEL_2_SUBTRACTION produces negative answers from subTier 3 onward
        controller.startGame(GameMode.PRACTICE, DifficultyLevel.LEVEL_2_SUBTRACTION)

        var testedSignFirst = false
        var testedDigitsFirst = false
        var guard = 0

        while ((!testedSignFirst || !testedDigitsFirst) && guard < 80) {
            guard++
            val problem = controller.uiState.value.currentProblem!!
            val beforeCorrect = controller.uiState.value.correctCount
            val beforeStreak = controller.uiState.value.streak

            advanceTimeBy(400L)
            runCurrent()

            if (problem.answer < 0 && !testedSignFirst) {
                // Flow 1: toggle '-' first, then enter magnitude digits -> auto-submits on final digit
                controller.onToggleSign()
                assertEquals("-", controller.uiState.value.inputText)

                // Toggle off and back on to verify reversibility
                controller.onToggleSign()
                assertEquals("", controller.uiState.value.inputText)
                controller.onToggleSign()
                assertEquals("-", controller.uiState.value.inputText)

                abs(problem.answer).toString().forEach { digit ->
                    controller.onDigitPressed(digit)
                }

                val after = controller.uiState.value
                assertEquals(beforeCorrect + 1, after.correctCount)
                assertEquals(beforeStreak + 1, after.streak)
                assertEquals("", after.inputText)
                assertNotEquals(problem.id, after.currentProblem?.id)
                testedSignFirst = true
            } else if (problem.answer < 0 && !testedDigitsFirst) {
                // Flow 2: enter magnitude digits first (must NOT submit), then toggle '-' -> auto-submits
                val digits = abs(problem.answer).toString()
                digits.forEach { digit ->
                    controller.onDigitPressed(digit)
                }
                assertEquals(digits, controller.uiState.value.inputText)
                assertEquals(beforeCorrect, controller.uiState.value.correctCount)

                controller.onToggleSign()

                val after = controller.uiState.value
                assertEquals(beforeCorrect + 1, after.correctCount)
                assertEquals(beforeStreak + 1, after.streak)
                assertEquals("", after.inputText)
                assertNotEquals(problem.id, after.currentProblem?.id)
                testedDigitsFirst = true
            } else {
                typeAnswer(controller, problem.answer)
            }
        }

        assertTrue("Expected to test sign-first negative auto-submit", testedSignFirst)
        assertTrue("Expected to test digits-first negative auto-submit", testedDigitsFirst)
    }

    @Test
    fun controller_wrongAnswer_decrementsLivesAndFinishesGameAtZeroLives() = runTest(StandardTestDispatcher()) {
        val harness = createHarness(
            preferences = UserPreferences(autoSubmitEnabled = true, challengeTimerSeconds = 10)
        )
        val controller = harness.controller

        controller.startGame(GameMode.CHALLENGE_10S, DifficultyLevel.LEVEL_1_ADDITION)
        assertEquals(3, controller.uiState.value.livesRemaining)

        // Wrong #1 -> 2 lives left
        val p1 = controller.uiState.value.currentProblem!!
        typeAnswer(controller, guaranteedWrongAnswer(p1.answer))
        controller.onSubmit()

        assertEquals(2, controller.uiState.value.livesRemaining)
        assertFalse(controller.uiState.value.isFinished)
        assertEquals(AnswerFeedback.WRONG, controller.uiState.value.feedback)
        assertEquals(1, harness.feedback.wrongCount)

        // Input is locked during 180ms wrong feedback pulse
        controller.onDigitPressed('1')
        assertEquals("", controller.uiState.value.inputText)

        advanceTimeBy(180L)
        runCurrent()
        assertEquals(AnswerFeedback.NONE, controller.uiState.value.feedback)

        // Wrong #2 -> 1 life left
        val p2 = controller.uiState.value.currentProblem!!
        typeAnswer(controller, guaranteedWrongAnswer(p2.answer))
        controller.onSubmit()

        assertEquals(1, controller.uiState.value.livesRemaining)
        assertFalse(controller.uiState.value.isFinished)
        assertEquals(2, harness.feedback.wrongCount)

        advanceTimeBy(180L)
        runCurrent()

        // Wrong #3 -> 0 lives left -> game finishes immediately with GameSessionSummary
        val p3 = controller.uiState.value.currentProblem!!
        typeAnswer(controller, guaranteedWrongAnswer(p3.answer))
        controller.onSubmit()

        val finalState = controller.uiState.value
        assertEquals(0, finalState.livesRemaining)
        assertFalse(finalState.isActive)
        assertTrue(finalState.isFinished)
        assertEquals(3, harness.feedback.wrongCount)

        val summary = finalState.summary
        assertNotNull(summary)
        summary!!
        assertEquals(GameMode.CHALLENGE_10S, summary.mode)
        assertEquals(0, summary.correctCount)
        assertEquals(3, summary.wrongCount)
        assertEquals(0, summary.timeoutCount)
        assertEquals(3, summary.totalAttempted)
        assertEquals(0, summary.accuracyPercent)
        assertEquals(1, harness.stats.recordedSummaries.size)
    }

    @Test
    fun controller_challenge10sTimeout_firesAfter10000msAndEndsGameAfter3Timeouts() = runTest(StandardTestDispatcher()) {
        val harness = createHarness(
            preferences = UserPreferences(autoSubmitEnabled = true, challengeTimerSeconds = 10)
        )
        val controller = harness.controller

        controller.startGame(GameMode.CHALLENGE_10S, DifficultyLevel.LEVEL_1_ADDITION)
        val firstProblem = controller.uiState.value.currentProblem!!

        // Just before 10s: countdown ticks fired (3, 2, 1), still no timeout
        advanceTimeBy(9_904L)
        runCurrent()
        assertEquals(3, controller.uiState.value.livesRemaining)
        assertEquals(0, harness.feedback.timeoutCount)
        assertEquals(3, harness.feedback.countdownTickCount)

        // Cross exact 10,000ms -> Timeout #1
        advanceTimeBy(96L)
        runCurrent()
        assertEquals(1, harness.feedback.timeoutCount)
        assertEquals(2, controller.uiState.value.livesRemaining)
        assertFalse(controller.uiState.value.isFinished)
        assertEquals(10_000L, controller.uiState.value.remainingTimeMs)
        assertNotEquals(firstProblem.id, controller.uiState.value.currentProblem?.id)

        // Timeout #2 at 20,000ms
        advanceTimeBy(10_000L)
        runCurrent()
        assertEquals(2, harness.feedback.timeoutCount)
        assertEquals(1, controller.uiState.value.livesRemaining)
        assertFalse(controller.uiState.value.isFinished)

        // Timeout #3 at 30,000ms -> Game Over with summary
        advanceTimeBy(10_000L)
        runCurrent()
        val finalState = controller.uiState.value
        assertEquals(3, harness.feedback.timeoutCount)
        assertEquals(0, finalState.livesRemaining)
        assertFalse(finalState.isActive)
        assertTrue(finalState.isFinished)

        val summary = finalState.summary
        assertNotNull(summary)
        summary!!
        assertEquals(3, summary.timeoutCount)
        assertEquals(0, summary.correctCount)
        assertEquals(0, summary.wrongCount)
        assertEquals(3, summary.totalAttempted)
        assertEquals(1, harness.stats.recordedSummaries.size)
    }

    @Test
    fun controller_practiceMode_isUntimedAndAllowsFinishingWithSummary() = runTest(StandardTestDispatcher()) {
        val harness = createHarness(
            preferences = UserPreferences(autoSubmitEnabled = true)
        )
        val controller = harness.controller

        controller.startGame(GameMode.PRACTICE, DifficultyLevel.LEVEL_3_MULTIPLICATION)
        assertEquals(0L, controller.uiState.value.totalTimeMs)
        assertEquals(0L, controller.uiState.value.remainingTimeMs)
        assertEquals(Int.MAX_VALUE, controller.uiState.value.livesRemaining)

        // Advance 2 full minutes with no timeouts
        advanceTimeBy(120_000L)
        runCurrent()
        assertTrue(controller.uiState.value.isActive)
        assertFalse(controller.uiState.value.isFinished)
        assertEquals(0, harness.feedback.timeoutCount)

        // Answer 2 problems cleanly
        val p1 = controller.uiState.value.currentProblem!!
        typeAnswer(controller, p1.answer)
        advanceTimeBy(1_500L)
        runCurrent()
        val p2 = controller.uiState.value.currentProblem!!
        typeAnswer(controller, p2.answer)

        controller.finishGame()

        val finalState = controller.uiState.value
        assertFalse(finalState.isActive)
        assertTrue(finalState.isFinished)

        val summary = finalState.summary
        assertNotNull(summary)
        summary!!
        assertEquals(GameMode.PRACTICE, summary.mode)
        assertEquals(DifficultyLevel.LEVEL_3_MULTIPLICATION, summary.startLevel)
        assertEquals(DifficultyLevel.LEVEL_3_MULTIPLICATION, summary.highestLevelReached)
        assertEquals(2, summary.correctCount)
        assertEquals(0, summary.wrongCount)
        assertEquals(0, summary.timeoutCount)
        assertEquals(2, summary.bestStreak)
        assertTrue(summary.totalScore > 0)
        assertTrue(summary.isNewHighScore)
        assertEquals(2, summary.history.size)
        assertEquals(1, harness.stats.recordedSummaries.size)
    }

    @Test
    fun controller_togglePause_pausesAndResumesWithoutLosingRemainingTime() = runTest(StandardTestDispatcher()) {
        val harness = createHarness(
            preferences = UserPreferences(autoSubmitEnabled = true, challengeTimerSeconds = 10)
        )
        val controller = harness.controller

        controller.startGame(GameMode.CHALLENGE_10S, DifficultyLevel.LEVEL_1_ADDITION)

        // Burn 3,200ms -> 6,800ms left
        advanceTimeBy(3_200L)
        runCurrent()
        assertEquals(6_800L, controller.uiState.value.remainingTimeMs)

        // Pause
        controller.togglePause()
        assertTrue(controller.uiState.value.isPaused)
        assertEquals(6_800L, controller.uiState.value.remainingTimeMs)

        // Advance 30s while paused: time must not drain, timeout must not fire, input ignored
        advanceTimeBy(30_000L)
        runCurrent()
        controller.onDigitPressed('7')
        assertEquals("", controller.uiState.value.inputText)
        assertTrue(controller.uiState.value.isPaused)
        assertEquals(6_800L, controller.uiState.value.remainingTimeMs)
        assertEquals(0, harness.feedback.timeoutCount)

        // Resume and verify paused duration is excluded from reaction time
        controller.togglePause()
        assertFalse(controller.uiState.value.isPaused)
        assertEquals(6_800L, controller.uiState.value.remainingTimeMs)

        advanceTimeBy(800L)
        runCurrent()
        assertEquals(6_000L, controller.uiState.value.remainingTimeMs)

        val p1 = controller.uiState.value.currentProblem!!
        typeAnswer(controller, p1.answer)
        assertEquals(4_000L, controller.uiState.value.lastReactionMs)

        // On question 2, verify remaining time after pause/resume expires at exact 10,000ms active time
        advanceTimeBy(4_000L)
        runCurrent()
        controller.togglePause()
        assertEquals(6_000L, controller.uiState.value.remainingTimeMs)

        advanceTimeBy(15_000L)
        runCurrent()
        assertEquals(0, harness.feedback.timeoutCount)

        controller.togglePause()
        advanceTimeBy(5_904L)
        runCurrent()
        assertEquals(0, harness.feedback.timeoutCount)
        assertEquals(96L, controller.uiState.value.remainingTimeMs)

        advanceTimeBy(96L)
        runCurrent()
        assertEquals(1, harness.feedback.timeoutCount)
        assertEquals(2, controller.uiState.value.livesRemaining)
    }

    @Test
    fun controller_sprint60s_finishesWhenTotalTimerExpires() = runTest(StandardTestDispatcher()) {
        val harness = createHarness(
            preferences = UserPreferences(autoSubmitEnabled = true)
        )
        val controller = harness.controller

        controller.startGame(GameMode.SPRINT_60S, DifficultyLevel.LEVEL_1_ADDITION)
        assertEquals(60_000L, controller.uiState.value.totalTimeMs)

        advanceTimeBy(2_000L)
        runCurrent()
        val p1 = controller.uiState.value.currentProblem!!
        typeAnswer(controller, p1.answer)
        assertEquals(1, controller.uiState.value.correctCount)

        // Total timer continues from remaining 58,000ms
        advanceTimeBy(58_000L)
        runCurrent()

        val finalState = controller.uiState.value
        assertTrue(finalState.isFinished)
        assertFalse(finalState.isActive)
        assertEquals(1, harness.feedback.timeoutCount)
        assertEquals(1, finalState.summary?.correctCount)
    }

    // =========================================================================
    // 6. PerformanceAnalyzer tests
    // =========================================================================

    @Test
    fun performanceAnalyzer_speedRanks_coverAllTiersAndBoundaries() {
        fun makeSummary(correct: Int, wrong: Int, avgMs: Long): GameSessionSummary = GameSessionSummary(
            mode = GameMode.CHALLENGE_10S,
            startLevel = DifficultyLevel.LEVEL_1_ADDITION,
            highestLevelReached = DifficultyLevel.LEVEL_1_ADDITION,
            totalScore = correct * 150,
            isNewHighScore = false,
            correctCount = correct,
            wrongCount = wrong,
            timeoutCount = 0,
            bestStreak = correct,
            averageReactionMs = avgMs,
            fastestReactionMs = avgMs,
            history = emptyList()
        )

        // Relâmpago: < 1800ms && >= 90%
        assertEquals("Relâmpago ⚡", PerformanceAnalyzer.analyze(makeSummary(9, 1, 1_500L)).speedRank)
        // Exact boundary 1800ms falls to Velocista
        assertEquals("Velocista 🚀", PerformanceAnalyzer.analyze(makeSummary(9, 1, 1_800L)).speedRank)
        // Velocista: < 3000ms && >= 85%
        assertEquals("Velocista 🚀", PerformanceAnalyzer.analyze(makeSummary(17, 3, 2_500L)).speedRank)
        // Preciso: >= 90% even if slower (>= 3000ms)
        assertEquals("Preciso 🎯", PerformanceAnalyzer.analyze(makeSummary(9, 1, 4_200L)).speedRank)
        // Em Evolução: >= 70%
        assertEquals("Em Evolução 📈", PerformanceAnalyzer.analyze(makeSummary(7, 3, 4_200L)).speedRank)
        // Aquecendo: < 70% or empty or 0 correct
        assertEquals("Aquecendo 🔥", PerformanceAnalyzer.analyze(makeSummary(6, 4, 1_200L)).speedRank)
        assertEquals("Aquecendo 🔥", PerformanceAnalyzer.analyze(makeSummary(0, 0, 0L)).speedRank)
        assertEquals("Aquecendo 🔥", PerformanceAnalyzer.analyze(makeSummary(0, 3, 0L)).speedRank)
    }

    @Test
    fun performanceAnalyzer_detectsStrongestAndWeakestOperations() {
        val history = listOf(
            // ADDITION: 3/3 (100%), avg 1000ms -> strongest
            RoundAnswerRecord(sampleProblem(1, OperationType.ADDITION), "10", true, false, 900L, 140),
            RoundAnswerRecord(sampleProblem(2, OperationType.ADDITION), "10", true, false, 1_000L, 140),
            RoundAnswerRecord(sampleProblem(3, OperationType.ADDITION), "10", true, false, 1_100L, 140),
            // MULTIPLICATION: 2/3 (66%), avg 1800ms -> middle
            RoundAnswerRecord(sampleProblem(4, OperationType.MULTIPLICATION), "10", true, false, 1_600L, 180),
            RoundAnswerRecord(sampleProblem(5, OperationType.MULTIPLICATION), "10", true, false, 2_000L, 180),
            RoundAnswerRecord(sampleProblem(6, OperationType.MULTIPLICATION), "99", false, false, 1_800L, 0),
            // DIVISION: 1/3 (33%), avg 3000ms -> weakest
            RoundAnswerRecord(sampleProblem(7, OperationType.DIVISION), "10", true, false, 2_400L, 180),
            RoundAnswerRecord(sampleProblem(8, OperationType.DIVISION), "99", false, false, 3_300L, 0),
            RoundAnswerRecord(sampleProblem(9, OperationType.DIVISION), "", false, true, 3_300L, 0)
        )

        val summary = GameSessionSummary(
            mode = GameMode.CHALLENGE_10S,
            startLevel = DifficultyLevel.LEVEL_1_ADDITION,
            highestLevelReached = DifficultyLevel.LEVEL_4_DIVISION,
            totalScore = 960,
            isNewHighScore = true,
            correctCount = 6,
            wrongCount = 2,
            timeoutCount = 1,
            bestStreak = 3,
            averageReactionMs = 1_500L,
            fastestReactionMs = 900L,
            history = history
        )

        val insight = PerformanceAnalyzer.analyze(summary)
        assertEquals(OperationType.ADDITION, insight.strongestOperation)
        assertEquals(OperationType.DIVISION, insight.weakestOperation)
        assertEquals(3, insight.operationBreakdown.size)
        assertTrue(insight.summaryMessage.isNotBlank())

        // Single operation type -> strongest & weakest remain null
        val singleOpSummary = summary.copy(history = history.take(3), correctCount = 3, wrongCount = 0, timeoutCount = 0)
        val singleOpInsight = PerformanceAnalyzer.analyze(singleOpSummary)
        assertNull(singleOpInsight.strongestOperation)
        assertNull(singleOpInsight.weakestOperation)
        assertEquals(1, singleOpInsight.operationBreakdown.size)

        // Equal accuracy tie-breaker: faster avgReactionMs wins
        val tieHistory = listOf(
            RoundAnswerRecord(sampleProblem(10, OperationType.ADDITION), "10", true, false, 900L, 150),
            RoundAnswerRecord(sampleProblem(11, OperationType.ADDITION), "10", true, false, 1_100L, 150),
            RoundAnswerRecord(sampleProblem(12, OperationType.SUBTRACTION), "10", true, false, 2_400L, 130),
            RoundAnswerRecord(sampleProblem(13, OperationType.SUBTRACTION), "10", true, false, 2_600L, 130)
        )
        val tieInsight = PerformanceAnalyzer.analyze(
            summary.copy(history = tieHistory, correctCount = 4, wrongCount = 0, timeoutCount = 0)
        )
        assertEquals(OperationType.ADDITION, tieInsight.strongestOperation)
        assertEquals(OperationType.SUBTRACTION, tieInsight.weakestOperation)
    }

    @Test
    fun performanceAnalyzer_recommendedNextLevel_respectsThresholdsAndMaxLevel() {
        fun summaryFor(level: DifficultyLevel, correct: Int, wrong: Int): GameSessionSummary = GameSessionSummary(
            mode = GameMode.CHALLENGE_10S,
            startLevel = level,
            highestLevelReached = level,
            totalScore = correct * 200,
            isNewHighScore = false,
            correctCount = correct,
            wrongCount = wrong,
            timeoutCount = 0,
            bestStreak = correct,
            averageReactionMs = 2_000L,
            fastestReactionMs = 1_200L,
            history = emptyList()
        )

        // >= 80% accuracy AND >= 5 correct -> advances
        assertEquals(
            DifficultyLevel.LEVEL_4_DIVISION,
            PerformanceAnalyzer.analyze(summaryFor(DifficultyLevel.LEVEL_3_MULTIPLICATION, correct = 5, wrong = 1)).recommendedNextLevel
        )

        // >= 80% accuracy but < 5 correct -> stays
        assertEquals(
            DifficultyLevel.LEVEL_3_MULTIPLICATION,
            PerformanceAnalyzer.analyze(summaryFor(DifficultyLevel.LEVEL_3_MULTIPLICATION, correct = 4, wrong = 0)).recommendedNextLevel
        )

        // >= 5 correct but < 80% accuracy (6/8 = 75%) -> stays
        assertEquals(
            DifficultyLevel.LEVEL_3_MULTIPLICATION,
            PerformanceAnalyzer.analyze(summaryFor(DifficultyLevel.LEVEL_3_MULTIPLICATION, correct = 6, wrong = 2)).recommendedNextLevel
        )

        // Clamped at LEVEL_10_MASTER
        assertEquals(
            DifficultyLevel.LEVEL_10_MASTER,
            PerformanceAnalyzer.analyze(summaryFor(DifficultyLevel.LEVEL_10_MASTER, correct = 10, wrong = 0)).recommendedNextLevel
        )
    }

    @Test
    fun performanceAnalyzer_formatReactionTime_handlesEdgeCases() {
        assertEquals("—", PerformanceAnalyzer.formatReactionTime(-100L))
        assertEquals("—", PerformanceAnalyzer.formatReactionTime(0L))
        assertEquals("0.01s", PerformanceAnalyzer.formatReactionTime(1L))
        assertEquals("0.05s", PerformanceAnalyzer.formatReactionTime(50L))
        assertEquals("0.85s", PerformanceAnalyzer.formatReactionTime(850L))
        assertEquals("0.99s", PerformanceAnalyzer.formatReactionTime(994L))
        assertEquals("1.0s", PerformanceAnalyzer.formatReactionTime(995L))
        assertEquals("1.0s", PerformanceAnalyzer.formatReactionTime(1_000L))
        assertEquals("2.3s", PerformanceAnalyzer.formatReactionTime(2_340L))
        assertEquals("2.4s", PerformanceAnalyzer.formatReactionTime(2_350L))
    }

    // =========================================================================
    // 7. MentalMathTips tests
    // =========================================================================

    @Test
    fun mentalMathTips_providesNonEmptyCuratedTipsForAll10Levels() {
        assertEquals(10, DifficultyLevel.entries.size)

        for (level in DifficultyLevel.entries) {
            val tips = MentalMathTips.tipsFor(level)
            assertTrue("Expected non-empty tips for $level", tips.isNotEmpty())
            assertTrue("Expected at least 3 tips for $level", tips.size >= 3)
            for (tip in tips) {
                assertTrue("Tip must not be blank for $level", tip.isNotBlank())
            }
            assertEquals("Tips for $level should be unique", tips.size, tips.distinct().size)
        }
    }

    @Test
    fun mentalMathTips_randomTip_isSafeForNegativeAndIntMinValueSeeds() {
        val seeds = listOf(0, 1, 2, 3, 4, 42, -1, -2, -3, -4, -999, Int.MIN_VALUE, Int.MAX_VALUE)

        for (level in DifficultyLevel.entries) {
            val validTips = MentalMathTips.tipsFor(level).toSet()
            for (seed in seeds) {
                val tip = MentalMathTips.randomTip(level, seed)
                assertTrue("Expected non-blank tip for $level seed=$seed", tip.isNotBlank())
                assertTrue("Tip for $level seed=$seed must come from tipsFor(level)", tip in validTips)
                assertEquals(tip, MentalMathTips.randomTip(level, seed))
            }
        }
    }
}
