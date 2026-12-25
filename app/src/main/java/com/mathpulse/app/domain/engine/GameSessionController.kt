package com.mathpulse.app.domain.engine

import com.mathpulse.app.domain.generator.ProblemIdGenerator
import com.mathpulse.app.domain.model.AnswerFeedback
import com.mathpulse.app.domain.model.DifficultyLevel
import com.mathpulse.app.domain.model.GameMode
import com.mathpulse.app.domain.model.GameSessionSummary
import com.mathpulse.app.domain.model.GameUiState
import com.mathpulse.app.domain.model.LearningFeedbackOverlay
import com.mathpulse.app.domain.model.MathProblem
import com.mathpulse.app.domain.model.RoundAnswerRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Orchestrates ultra-low-latency mental math gameplay sessions across all game modes,
 * handling zero-delay auto-submit, monotonic timers, streak scoring, adaptive progression,
 * guided learning explanations, mistake review queues, and end-of-session analytics persistence.
 */
class GameSessionController(
    private val scope: CoroutineScope,
    private val feedback: FeedbackPort,
    private val statsPort: StatsPort,
    private val preferencesPort: PreferencesPort,
    private val queueBuffer: QuestionQueueBuffer = QuestionQueueBuffer(),
    private val progressionEngine: DifficultyProgressionEngine = DifficultyProgressionEngine(),
    private val nowMsProvider: () -> Long = { System.nanoTime() / 1_000_000L },
    private val learningPort: LearningPort? = null
) {
    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val timer = PrecisionTimer(scope = scope, nowMsProvider = nowMsProvider)

    private var feedbackClearJob: Job? = null
    private var levelUpBannerClearJob: Job? = null
    private var wrongAdvanceJob: Job? = null
    private var answerToastClearJob: Job? = null
    private var graduatedToastClearJob: Job? = null

    private val sessionHistory = mutableListOf<RoundAnswerRecord>()
    private val reviewQueue = ArrayDeque<MathProblem>()
    private var isReviewQueueSession: Boolean = false

    private var wrongCount: Int = 0
    private var timeoutCount: Int = 0
    private var highestLevelReached: DifficultyLevel = DifficultyLevel.LEVEL_1_ADDITION

    private var questionStartTimeMs: Long = 0L
    private var pausedAtMs: Long = 0L
    private var pausedAccumulatedQuestionMs: Long = 0L

    private var isAwaitingWrongAdvance: Boolean = false
    private var pendingAdvanceAfterResume: Boolean = false

    fun startGame(mode: GameMode, startLevel: DifficultyLevel) {
        if (mode == GameMode.MISTAKE_REVIEW) {
            startMistakeReviewInternal(customProblems = null, fallbackLevel = startLevel)
            return
        }

        cancelPendingJobs()
        timer.stop()

        sessionHistory.clear()
        reviewQueue.clear()
        isReviewQueueSession = false
        wrongCount = 0
        timeoutCount = 0
        highestLevelReached = startLevel
        isAwaitingWrongAdvance = false
        pendingAdvanceAfterResume = false
        pausedAccumulatedQuestionMs = 0L

        queueBuffer.clear()
        queueBuffer.prime(startLevel, INITIAL_SUB_TIER)
        val firstProblem = queueBuffer.nextProblem(startLevel, INITIAL_SUB_TIER)
        val initialDurationMs = initialTimerDurationMs(mode)

        questionStartTimeMs = nowMsProvider()

        _uiState.value = GameUiState(
            isActive = true,
            isPaused = false,
            isFinished = false,
            mode = mode,
            startLevel = startLevel,
            currentLevel = startLevel,
            currentSubTier = INITIAL_SUB_TIER,
            currentProblem = firstProblem,
            inputText = "",
            score = 0,
            streak = 0,
            bestStreak = 0,
            comboMultiplier = ScoreCalculator.multiplierForStreak(0),
            livesRemaining = mode.maxLives,
            maxLives = mode.maxLives,
            remainingTimeMs = initialDurationMs,
            totalTimeMs = initialDurationMs,
            questionCount = 0,
            correctCount = 0,
            lastReactionMs = 0L,
            lastPointsDelta = 0,
            feedback = AnswerFeedback.NONE,
            levelUpBanner = null,
            summary = null,
            hintRevealed = false,
            learningCard = null,
            lastCorrectAnswerToast = null,
            mistakeReviewRemaining = 0,
            mistakeGraduatedToast = false
        )

        when {
            mode.isTimedPerQuestion -> startQuestionTimer(initialDurationMs)
            mode.hasTotalTimer -> startTotalSprintTimer(initialDurationMs)
        }
    }

    fun startMistakeReview(customProblems: List<MathProblem>? = null) {
        startMistakeReviewInternal(
            customProblems = customProblems,
            fallbackLevel = DifficultyLevel.LEVEL_1_ADDITION
        )
    }

    private fun startMistakeReviewInternal(
        customProblems: List<MathProblem>?,
        fallbackLevel: DifficultyLevel
    ) {
        cancelPendingJobs()
        timer.stop()

        sessionHistory.clear()
        reviewQueue.clear()
        wrongCount = 0
        timeoutCount = 0
        isAwaitingWrongAdvance = false
        pendingAdvanceAfterResume = false
        pausedAccumulatedQuestionMs = 0L
        queueBuffer.clear()

        val sourceProblems = if (!customProblems.isNullOrEmpty()) {
            customProblems
        } else {
            learningPort?.savedMistakes?.value
                ?.map { it.toMathProblem(ProblemIdGenerator.nextId()) }
                .orEmpty()
        }

        val firstProblem: MathProblem
        val initialLevel: DifficultyLevel
        val initialSubTier: Int
        val remainingCount: Int

        if (sourceProblems.isNotEmpty()) {
            reviewQueue.addAll(sourceProblems)
            isReviewQueueSession = true
            firstProblem = reviewQueue.removeFirst()
            initialLevel = firstProblem.level
            initialSubTier = firstProblem.subTier
            remainingCount = reviewQueue.size + 1
        } else {
            isReviewQueueSession = false
            queueBuffer.prime(fallbackLevel, INITIAL_SUB_TIER)
            firstProblem = queueBuffer.nextProblem(fallbackLevel, INITIAL_SUB_TIER)
            initialLevel = fallbackLevel
            initialSubTier = INITIAL_SUB_TIER
            remainingCount = 0
        }

        highestLevelReached = initialLevel
        questionStartTimeMs = nowMsProvider()

        _uiState.value = GameUiState(
            isActive = true,
            isPaused = false,
            isFinished = false,
            mode = GameMode.MISTAKE_REVIEW,
            startLevel = initialLevel,
            currentLevel = initialLevel,
            currentSubTier = initialSubTier,
            currentProblem = firstProblem,
            inputText = "",
            score = 0,
            streak = 0,
            bestStreak = 0,
            comboMultiplier = ScoreCalculator.multiplierForStreak(0),
            livesRemaining = GameMode.MISTAKE_REVIEW.maxLives,
            maxLives = GameMode.MISTAKE_REVIEW.maxLives,
            remainingTimeMs = 0L,
            totalTimeMs = 0L,
            questionCount = 0,
            correctCount = 0,
            lastReactionMs = 0L,
            lastPointsDelta = 0,
            feedback = AnswerFeedback.NONE,
            levelUpBanner = null,
            summary = null,
            hintRevealed = false,
            learningCard = null,
            lastCorrectAnswerToast = null,
            mistakeReviewRemaining = remainingCount,
            mistakeGraduatedToast = false
        )
    }

    fun revealHint() {
        val state = _uiState.value
        if (!canAcceptInput(state) || !state.mode.supportsGuidedLearning || state.currentProblem == null || state.hintRevealed) {
            return
        }
        feedback.onKeyTap()
        _uiState.update { it.copy(hintRevealed = true) }
    }

    fun skipAndLearn() {
        val state = _uiState.value
        if (!canAcceptInput(state) || !state.mode.supportsGuidedLearning) return
        val problem = state.currentProblem ?: return

        feedback.onKeyTap()
        feedbackClearJob?.cancel()
        learningPort?.recordMistake(problem, state.inputText)

        val exp = ProblemExplainer.explain(problem)
        _uiState.update { current ->
            current.copy(
                streak = 0,
                comboMultiplier = ScoreCalculator.multiplierForStreak(0),
                feedback = AnswerFeedback.NONE,
                learningCard = LearningFeedbackOverlay(
                    problem = problem,
                    userInput = current.inputText,
                    timedOut = false,
                    skippedToLearn = true,
                    strategyName = exp.strategyName,
                    explanationSteps = exp.steps,
                    relatedLessonId = exp.relatedLessonId
                )
            )
        }
    }

    fun retryCurrentProblem() {
        val state = _uiState.value
        if (!state.isActive || state.isPaused || state.isFinished || state.learningCard == null) return

        feedback.onKeyTap()
        questionStartTimeMs = nowMsProvider()
        pausedAccumulatedQuestionMs = 0L

        _uiState.update { current ->
            current.copy(
                learningCard = null,
                inputText = "",
                feedback = AnswerFeedback.NONE,
                hintRevealed = true
            )
        }
    }

    fun continueAfterLearning() {
        val state = _uiState.value
        if (!state.isActive || state.isPaused || state.isFinished || state.learningCard == null) return

        feedback.onKeyTap()
        val dismissedProblem = state.learningCard.problem

        val nextProblem: MathProblem
        val nextLevel: DifficultyLevel
        val nextSubTier: Int
        val nextMistakeReviewRemaining: Int

        if (state.mode == GameMode.MISTAKE_REVIEW && isReviewQueueSession) {
            reviewQueue.addLast(dismissedProblem)
            nextProblem = reviewQueue.removeFirst()
            nextLevel = nextProblem.level
            nextSubTier = nextProblem.subTier
            nextMistakeReviewRemaining = reviewQueue.size + 1
            if (nextLevel.number > highestLevelReached.number) {
                highestLevelReached = nextLevel
            }
        } else {
            nextProblem = queueBuffer.nextProblem(state.currentLevel, state.currentSubTier)
            nextLevel = state.currentLevel
            nextSubTier = state.currentSubTier
            nextMistakeReviewRemaining = 0
        }

        questionStartTimeMs = nowMsProvider()
        pausedAccumulatedQuestionMs = 0L

        _uiState.update { current ->
            current.copy(
                currentLevel = nextLevel,
                currentSubTier = nextSubTier,
                currentProblem = nextProblem,
                inputText = "",
                hintRevealed = false,
                learningCard = null,
                feedback = AnswerFeedback.NONE,
                mistakeReviewRemaining = nextMistakeReviewRemaining
            )
        }
    }

    fun onDigitPressed(digit: Char) {
        val state = _uiState.value
        if (!canAcceptInput(state) || digit !in '0'..'9') return

        val currentInput = state.inputText
        val newInput = when {
            currentInput == "0" -> digit.toString()
            currentInput == "-0" -> "-$digit"
            currentInput.length >= MAX_INPUT_LENGTH -> return
            else -> currentInput + digit
        }

        feedback.onKeyTap()
        applyInputUpdate(state, newInput)
    }

    fun onToggleSign() {
        val state = _uiState.value
        if (!canAcceptInput(state)) return

        val currentInput = state.inputText
        val newInput = if (currentInput.startsWith('-')) {
            currentInput.drop(1)
        } else {
            if (currentInput.length >= MAX_INPUT_LENGTH) return
            "-$currentInput"
        }

        feedback.onKeyTap()
        applyInputUpdate(state, newInput)
    }

    fun onBackspace() {
        val state = _uiState.value
        if (!canAcceptInput(state) || state.inputText.isEmpty()) return

        feedback.onKeyTap()
        val newInput = state.inputText.dropLast(1)
        applyInputUpdate(state, newInput)
    }

    fun onClear() {
        val state = _uiState.value
        if (!canAcceptInput(state) || state.inputText.isEmpty()) return

        feedback.onKeyTap()
        _uiState.update { it.copy(inputText = "") }
    }

    fun onSubmit() {
        val state = _uiState.value
        if (!canAcceptInput(state)) return
        val problem = state.currentProblem ?: return
        val parsed = state.inputText.toIntOrNull() ?: return

        feedback.onKeyTap()
        if (parsed == problem.answer) {
            handleCorrectAnswer(problem, state.inputText)
        } else {
            handleWrongAnswer(problem, state.inputText)
        }
    }

    fun togglePause() {
        val state = _uiState.value
        if (!state.isActive || state.isFinished) return

        val shouldControlTimer =
            state.mode.hasTotalTimer || (state.mode.isTimedPerQuestion && !isAwaitingWrongAdvance)

        if (!state.isPaused) {
            pausedAtMs = nowMsProvider()
            if (shouldControlTimer) {
                val remaining = timer.pause()
                _uiState.update { it.copy(isPaused = true, remainingTimeMs = remaining) }
            } else {
                _uiState.update { it.copy(isPaused = true) }
            }
        } else {
            pausedAccumulatedQuestionMs += (nowMsProvider() - pausedAtMs).coerceAtLeast(0L)
            _uiState.update { it.copy(isPaused = false) }
            if (pendingAdvanceAfterResume) {
                pendingAdvanceAfterResume = false
                advanceAfterWrongPulse()
                if (state.mode.hasTotalTimer) {
                    timer.resume()
                }
            } else if (shouldControlTimer) {
                timer.resume()
            }
        }
    }

    fun finishGame() {
        val state = _uiState.value
        if (state.isFinished) return

        cancelPendingJobs()
        timer.stop()
        isAwaitingWrongAdvance = false
        pendingAdvanceAfterResume = false
        reviewQueue.clear()
        isReviewQueueSession = false

        val historySnapshot = sessionHistory.toList()
        val correctRecords = historySnapshot.filter { it.isCorrect }
        val avgReactionMs = if (correctRecords.isNotEmpty()) {
            correctRecords.sumOf { it.reactionTimeMs } / correctRecords.size
        } else {
            0L
        }
        val fastestReactionMs = correctRecords.minOfOrNull { it.reactionTimeMs } ?: 0L

        val rawSummary = GameSessionSummary(
            mode = state.mode,
            startLevel = state.startLevel,
            highestLevelReached = highestLevelReached,
            totalScore = state.score,
            isNewHighScore = false,
            correctCount = state.correctCount,
            wrongCount = wrongCount,
            timeoutCount = timeoutCount,
            bestStreak = state.bestStreak,
            averageReactionMs = avgReactionMs,
            fastestReactionMs = fastestReactionMs,
            history = historySnapshot
        )
        val isNewHighScore = statsPort.recordSession(rawSummary)
        val finalSummary = rawSummary.copy(isNewHighScore = isNewHighScore)

        _uiState.update { current ->
            current.copy(
                isActive = false,
                isPaused = false,
                isFinished = true,
                feedback = AnswerFeedback.NONE,
                levelUpBanner = null,
                hintRevealed = false,
                learningCard = null,
                lastCorrectAnswerToast = null,
                mistakeGraduatedToast = false,
                summary = finalSummary
            )
        }
    }

    fun exitToMenu() {
        cancelPendingJobs()
        timer.stop()
        isAwaitingWrongAdvance = false
        pendingAdvanceAfterResume = false
        queueBuffer.clear()
        reviewQueue.clear()
        isReviewQueueSession = false
        sessionHistory.clear()
        wrongCount = 0
        timeoutCount = 0
        _uiState.value = GameUiState()
    }

    private fun canAcceptInput(state: GameUiState): Boolean =
        state.isActive &&
            !state.isPaused &&
            !state.isFinished &&
            !isAwaitingWrongAdvance &&
            state.learningCard == null

    private fun applyInputUpdate(state: GameUiState, newInput: String) {
        val problem = state.currentProblem
        if (problem != null &&
            preferencesPort.preferences.value.autoSubmitEnabled &&
            newInput == problem.answer.toString()
        ) {
            handleCorrectAnswer(problem, newInput)
        } else {
            _uiState.update { it.copy(inputText = newInput) }
        }
    }

    private fun handleCorrectAnswer(problem: MathProblem, userInput: String) {
        val state = _uiState.value
        val reactionMs = computeCurrentReactionMs()
        val newStreak = state.streak + 1
        val newBestStreak = maxOf(state.bestStreak, newStreak)
        val speedWindowMs = when {
            state.mode.isTimedPerQuestion -> state.totalTimeMs
            state.mode.hasTotalTimer -> SPRINT_SPEED_WINDOW_MS
            else -> 0L
        }
        val points = ScoreCalculator.calculatePoints(
            level = problem.level,
            subTier = problem.subTier,
            streak = newStreak,
            reactionTimeMs = reactionMs,
            maxTimeMs = speedWindowMs
        )

        sessionHistory.add(
            RoundAnswerRecord(
                problem = problem,
                userInput = userInput,
                isCorrect = true,
                timedOut = false,
                reactionTimeMs = reactionMs,
                pointsAwarded = points
            )
        )

        val graduated = learningPort?.recordMistakeSuccess(problem.plainText) == true

        val progression = progressionEngine.computeNext(
            currentLevel = state.currentLevel,
            currentSubTier = state.currentSubTier,
            streak = newStreak,
            reactionMs = reactionMs,
            autoEscalate = state.mode.autoEscalateLevel,
            isCorrect = true
        )
        if (progression.level.number > highestLevelReached.number) {
            highestLevelReached = progression.level
        }

        feedback.onCorrect(newStreak)
        if (progression.leveledUp) {
            feedback.onLevelUp()
        }

        val nextMultiplier = ScoreCalculator.multiplierForStreak(newStreak)

        if (state.mode == GameMode.MISTAKE_REVIEW && isReviewQueueSession && reviewQueue.isEmpty()) {
            _uiState.update { current ->
                current.copy(
                    inputText = "",
                    score = current.score + points,
                    streak = newStreak,
                    bestStreak = newBestStreak,
                    comboMultiplier = nextMultiplier,
                    questionCount = current.questionCount + 1,
                    correctCount = current.correctCount + 1,
                    lastReactionMs = reactionMs,
                    lastPointsDelta = points,
                    feedback = AnswerFeedback.CORRECT,
                    hintRevealed = false,
                    learningCard = null,
                    mistakeReviewRemaining = 0,
                    mistakeGraduatedToast = if (graduated) true else current.mistakeGraduatedToast
                )
            }
            finishGame()
            return
        }

        val nextProblem: MathProblem
        val nextLevel: DifficultyLevel
        val nextSubTier: Int
        val nextMistakeReviewRemaining: Int

        if (state.mode == GameMode.MISTAKE_REVIEW && isReviewQueueSession) {
            nextProblem = reviewQueue.removeFirst()
            nextLevel = nextProblem.level
            nextSubTier = nextProblem.subTier
            nextMistakeReviewRemaining = reviewQueue.size + 1
            if (nextLevel.number > highestLevelReached.number) {
                highestLevelReached = nextLevel
            }
        } else {
            nextProblem = queueBuffer.nextProblem(progression.level, progression.subTier)
            nextLevel = progression.level
            nextSubTier = progression.subTier
            nextMistakeReviewRemaining = 0
        }

        val nextQuestionDurationMs = if (state.mode.isTimedPerQuestion) {
            durationForPerQuestionMode(state.mode, newStreak)
        } else {
            state.totalTimeMs
        }

        questionStartTimeMs = nowMsProvider()
        pausedAccumulatedQuestionMs = 0L

        _uiState.update { current ->
            current.copy(
                currentLevel = nextLevel,
                currentSubTier = nextSubTier,
                currentProblem = nextProblem,
                inputText = "",
                score = current.score + points,
                streak = newStreak,
                bestStreak = newBestStreak,
                comboMultiplier = nextMultiplier,
                remainingTimeMs = if (current.mode.isTimedPerQuestion) nextQuestionDurationMs else current.remainingTimeMs,
                totalTimeMs = if (current.mode.isTimedPerQuestion) nextQuestionDurationMs else current.totalTimeMs,
                questionCount = current.questionCount + 1,
                correctCount = current.correctCount + 1,
                lastReactionMs = reactionMs,
                lastPointsDelta = points,
                feedback = AnswerFeedback.CORRECT,
                levelUpBanner = if (progression.leveledUp) progression.level else current.levelUpBanner,
                hintRevealed = false,
                learningCard = null,
                mistakeReviewRemaining = nextMistakeReviewRemaining,
                mistakeGraduatedToast = if (graduated) true else current.mistakeGraduatedToast
            )
        }

        if (state.mode.isTimedPerQuestion) {
            startQuestionTimer(nextQuestionDurationMs)
        }

        scheduleFeedbackClear(CORRECT_FEEDBACK_DURATION_MS)
        if (progression.leveledUp) {
            scheduleLevelUpBannerClear()
        }
        if (graduated) {
            scheduleGraduatedToastClear()
        }
    }

    private fun handleWrongAnswer(problem: MathProblem, userInput: String) {
        val state = _uiState.value
        val reactionMs = computeCurrentReactionMs()
        wrongCount++

        sessionHistory.add(
            RoundAnswerRecord(
                problem = problem,
                userInput = userInput,
                isCorrect = false,
                timedOut = false,
                reactionTimeMs = reactionMs,
                pointsAwarded = 0
            )
        )

        learningPort?.recordMistake(problem, userInput)
        feedback.onWrong()

        val progression = progressionEngine.computeNext(
            currentLevel = state.currentLevel,
            currentSubTier = state.currentSubTier,
            streak = 0,
            reactionMs = reactionMs,
            autoEscalate = state.mode.autoEscalateLevel,
            isCorrect = false
        )

        if (state.mode.supportsGuidedLearning) {
            val exp = ProblemExplainer.explain(problem)
            feedbackClearJob?.cancel()
            wrongAdvanceJob?.cancel()

            _uiState.update { current ->
                current.copy(
                    currentLevel = if (isReviewQueueSession) current.currentLevel else progression.level,
                    currentSubTier = if (isReviewQueueSession) current.currentSubTier else progression.subTier,
                    inputText = "",
                    streak = 0,
                    comboMultiplier = ScoreCalculator.multiplierForStreak(0),
                    questionCount = current.questionCount + 1,
                    lastReactionMs = reactionMs,
                    lastPointsDelta = 0,
                    feedback = AnswerFeedback.WRONG,
                    learningCard = LearningFeedbackOverlay(
                        problem = problem,
                        userInput = userInput,
                        timedOut = false,
                        skippedToLearn = false,
                        strategyName = exp.strategyName,
                        explanationSteps = exp.steps,
                        relatedLessonId = exp.relatedLessonId
                    )
                )
            }
            return
        }

        val newLives = decrementLivesIfFinite(state.mode, state.livesRemaining)

        _uiState.update { current ->
            current.copy(
                currentLevel = progression.level,
                currentSubTier = progression.subTier,
                inputText = "",
                streak = 0,
                comboMultiplier = ScoreCalculator.multiplierForStreak(0),
                livesRemaining = newLives,
                questionCount = current.questionCount + 1,
                lastReactionMs = reactionMs,
                lastPointsDelta = 0,
                feedback = AnswerFeedback.WRONG,
                lastCorrectAnswerToast = "${problem.answer}"
            )
        }

        if (isOutOfLives(state.mode, newLives)) {
            finishGame()
            return
        }

        scheduleAnswerToastClear()

        if (state.mode.isTimedPerQuestion) {
            timer.stop()
        }

        isAwaitingWrongAdvance = true
        feedbackClearJob?.cancel()
        wrongAdvanceJob?.cancel()
        wrongAdvanceJob = scope.launch {
            delay(WRONG_FEEDBACK_DURATION_MS)
            advanceAfterWrongPulse()
        }
    }

    private fun advanceAfterWrongPulse() {
        val state = _uiState.value
        if (!state.isActive || state.isFinished) {
            isAwaitingWrongAdvance = false
            return
        }
        if (state.isPaused) {
            pendingAdvanceAfterResume = true
            return
        }

        isAwaitingWrongAdvance = false
        val nextProblem = queueBuffer.nextProblem(state.currentLevel, state.currentSubTier)
        val nextQuestionDurationMs = if (state.mode.isTimedPerQuestion) {
            durationForPerQuestionMode(state.mode, streak = 0)
        } else {
            state.totalTimeMs
        }

        questionStartTimeMs = nowMsProvider()
        pausedAccumulatedQuestionMs = 0L

        _uiState.update { current ->
            current.copy(
                currentProblem = nextProblem,
                inputText = "",
                remainingTimeMs = if (current.mode.isTimedPerQuestion) nextQuestionDurationMs else current.remainingTimeMs,
                totalTimeMs = if (current.mode.isTimedPerQuestion) nextQuestionDurationMs else current.totalTimeMs,
                feedback = AnswerFeedback.NONE,
                hintRevealed = false
            )
        }

        if (state.mode.isTimedPerQuestion) {
            startQuestionTimer(nextQuestionDurationMs)
        }
    }

    private fun handleQuestionTimeout() {
        val state = _uiState.value
        if (!state.isActive || state.isPaused || state.isFinished || isAwaitingWrongAdvance) return
        val problem = state.currentProblem ?: return

        val reactionMs = state.totalTimeMs
        timeoutCount++

        sessionHistory.add(
            RoundAnswerRecord(
                problem = problem,
                userInput = state.inputText,
                isCorrect = false,
                timedOut = true,
                reactionTimeMs = reactionMs,
                pointsAwarded = 0
            )
        )

        learningPort?.recordMistake(problem, state.inputText)
        feedback.onTimeout()

        val progression = progressionEngine.computeNext(
            currentLevel = state.currentLevel,
            currentSubTier = state.currentSubTier,
            streak = 0,
            reactionMs = reactionMs,
            autoEscalate = state.mode.autoEscalateLevel,
            isCorrect = false
        )

        val newLives = decrementLivesIfFinite(state.mode, state.livesRemaining)

        if (isOutOfLives(state.mode, newLives)) {
            _uiState.update { current ->
                current.copy(
                    currentLevel = progression.level,
                    currentSubTier = progression.subTier,
                    inputText = "",
                    streak = 0,
                    comboMultiplier = ScoreCalculator.multiplierForStreak(0),
                    livesRemaining = newLives,
                    remainingTimeMs = 0L,
                    questionCount = current.questionCount + 1,
                    lastReactionMs = reactionMs,
                    lastPointsDelta = 0,
                    feedback = AnswerFeedback.TIMEOUT,
                    lastCorrectAnswerToast = "${problem.answer}"
                )
            }
            finishGame()
            return
        }

        val nextProblem = queueBuffer.nextProblem(progression.level, progression.subTier)
        val nextQuestionDurationMs = durationForPerQuestionMode(state.mode, streak = 0)
        questionStartTimeMs = nowMsProvider()
        pausedAccumulatedQuestionMs = 0L

        _uiState.update { current ->
            current.copy(
                currentLevel = progression.level,
                currentSubTier = progression.subTier,
                currentProblem = nextProblem,
                inputText = "",
                streak = 0,
                comboMultiplier = ScoreCalculator.multiplierForStreak(0),
                livesRemaining = newLives,
                remainingTimeMs = nextQuestionDurationMs,
                totalTimeMs = nextQuestionDurationMs,
                questionCount = current.questionCount + 1,
                lastReactionMs = reactionMs,
                lastPointsDelta = 0,
                feedback = AnswerFeedback.TIMEOUT,
                hintRevealed = false,
                lastCorrectAnswerToast = if (!current.mode.supportsGuidedLearning) "${problem.answer}" else current.lastCorrectAnswerToast
            )
        }

        startQuestionTimer(nextQuestionDurationMs)
        scheduleFeedbackClear(CORRECT_FEEDBACK_DURATION_MS)
        if (!state.mode.supportsGuidedLearning) {
            scheduleAnswerToastClear()
        }
    }

    private fun startQuestionTimer(durationMs: Long) {
        timer.start(
            durationMs = durationMs,
            onTick = { remaining ->
                _uiState.update { it.copy(remainingTimeMs = remaining) }
            },
            onCountdownSecond = { _ ->
                feedback.onCountdownTick()
            },
            onFinished = {
                handleQuestionTimeout()
            }
        )
    }

    private fun startTotalSprintTimer(durationMs: Long) {
        timer.start(
            durationMs = durationMs,
            onTick = { remaining ->
                _uiState.update { it.copy(remainingTimeMs = remaining) }
            },
            onCountdownSecond = { _ ->
                feedback.onCountdownTick()
            },
            onFinished = {
                feedback.onTimeout()
                finishGame()
            }
        )
    }

    private fun initialTimerDurationMs(mode: GameMode): Long = when {
        mode.isTimedPerQuestion -> durationForPerQuestionMode(mode, streak = 0)
        mode.hasTotalTimer -> SPRINT_TOTAL_DURATION_MS
        else -> 0L
    }

    private fun durationForPerQuestionMode(mode: GameMode, streak: Int): Long {
        val baseSeconds = preferencesPort.preferences.value.challengeTimerSeconds.coerceAtLeast(MIN_CHALLENGE_SECONDS)
        return when (mode) {
            GameMode.SURVIVAL -> ScoreCalculator.survivalDurationMs(baseSeconds, streak)
            else -> baseSeconds * 1_000L
        }
    }

    private fun decrementLivesIfFinite(mode: GameMode, currentLives: Int): Int =
        if (mode.maxLives < Int.MAX_VALUE) (currentLives - 1).coerceAtLeast(0) else currentLives

    private fun isOutOfLives(mode: GameMode, lives: Int): Boolean =
        mode.maxLives < Int.MAX_VALUE && lives <= 0

    private fun computeCurrentReactionMs(): Long =
        (nowMsProvider() - questionStartTimeMs - pausedAccumulatedQuestionMs).coerceAtLeast(0L)

    private fun scheduleFeedbackClear(delayMs: Long) {
        feedbackClearJob?.cancel()
        feedbackClearJob = scope.launch {
            delay(delayMs)
            _uiState.update { current ->
                if (current.isActive && !current.isFinished) {
                    current.copy(feedback = AnswerFeedback.NONE)
                } else {
                    current
                }
            }
        }
    }

    private fun scheduleLevelUpBannerClear() {
        levelUpBannerClearJob?.cancel()
        levelUpBannerClearJob = scope.launch {
            delay(LEVEL_UP_BANNER_DURATION_MS)
            _uiState.update { it.copy(levelUpBanner = null) }
        }
    }

    private fun scheduleAnswerToastClear() {
        answerToastClearJob?.cancel()
        answerToastClearJob = scope.launch {
            delay(ANSWER_TOAST_DURATION_MS)
            _uiState.update { current ->
                if (current.isActive && !current.isFinished) {
                    current.copy(lastCorrectAnswerToast = null)
                } else {
                    current
                }
            }
        }
    }

    private fun scheduleGraduatedToastClear() {
        graduatedToastClearJob?.cancel()
        graduatedToastClearJob = scope.launch {
            delay(GRADUATED_TOAST_DURATION_MS)
            _uiState.update { current ->
                if (current.isActive && !current.isFinished) {
                    current.copy(mistakeGraduatedToast = false)
                } else {
                    current
                }
            }
        }
    }

    private fun cancelPendingJobs() {
        feedbackClearJob?.cancel()
        feedbackClearJob = null
        levelUpBannerClearJob?.cancel()
        levelUpBannerClearJob = null
        wrongAdvanceJob?.cancel()
        wrongAdvanceJob = null
        answerToastClearJob?.cancel()
        answerToastClearJob = null
        graduatedToastClearJob?.cancel()
        graduatedToastClearJob = null
    }

    companion object {
        private const val INITIAL_SUB_TIER = 1
        private const val MAX_INPUT_LENGTH = 7
        private const val MIN_CHALLENGE_SECONDS = 3
        private const val SPRINT_TOTAL_DURATION_MS = 60_000L
        private const val SPRINT_SPEED_WINDOW_MS = 10_000L
        private const val CORRECT_FEEDBACK_DURATION_MS = 220L
        private const val WRONG_FEEDBACK_DURATION_MS = 180L
        private const val LEVEL_UP_BANNER_DURATION_MS = 1_800L
        private const val ANSWER_TOAST_DURATION_MS = 1_400L
        private const val GRADUATED_TOAST_DURATION_MS = 1_600L
    }
}
