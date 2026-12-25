package com.mathpulse.app.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mathpulse.app.domain.academy.MentalMathAcademy
import com.mathpulse.app.domain.engine.FeedbackPort
import com.mathpulse.app.domain.engine.GameSessionController
import com.mathpulse.app.domain.engine.LearningPort
import com.mathpulse.app.domain.engine.PreferencesPort
import com.mathpulse.app.domain.engine.StatsPort
import com.mathpulse.app.domain.model.DifficultyLevel
import com.mathpulse.app.domain.model.GameMode
import com.mathpulse.app.ui.screens.AcademyScreen
import com.mathpulse.app.ui.screens.GamePlayScreen
import com.mathpulse.app.ui.screens.HomeScreen
import com.mathpulse.app.ui.screens.LessonDetailScreen
import com.mathpulse.app.ui.screens.LevelSelectScreen
import com.mathpulse.app.ui.screens.MistakeNotebookScreen
import com.mathpulse.app.ui.screens.ResultsScreen
import com.mathpulse.app.ui.screens.SettingsScreen
import com.mathpulse.app.ui.screens.StatsScreen

enum class AppScreen {
    HOME,
    LEVELS,
    ACADEMY,
    LESSON_DETAIL,
    MISTAKES,
    PLAYING,
    RESULTS,
    STATS,
    SETTINGS
}

@Composable
fun MathPulseApp(
    controller: GameSessionController,
    preferencesPort: PreferencesPort,
    statsPort: StatsPort,
    feedbackPort: FeedbackPort,
    learningPort: LearningPort,
    modifier: Modifier = Modifier
) {
    var currentScreen by rememberSaveable { mutableStateOf(AppScreen.HOME) }
    var selectedMode by rememberSaveable { mutableStateOf(GameMode.CHALLENGE_10S) }
    var selectedLevel by rememberSaveable { mutableStateOf(DifficultyLevel.LEVEL_1_ADDITION) }

    var academyLevelFilter by rememberSaveable { mutableStateOf<DifficultyLevel?>(null) }
    var academyReturnScreen by rememberSaveable { mutableStateOf(AppScreen.HOME) }
    var activeLessonId by rememberSaveable { mutableStateOf<String?>(null) }
    var lessonReturnScreen by rememberSaveable { mutableStateOf(AppScreen.ACADEMY) }
    var pausedForLessonFromGame by rememberSaveable { mutableStateOf(false) }

    val gameState by controller.uiState.collectAsStateWithLifecycle()
    val preferences by preferencesPort.preferences.collectAsStateWithLifecycle()
    val stats by statsPort.stats.collectAsStateWithLifecycle()
    val savedMistakes by learningPort.savedMistakes.collectAsStateWithLifecycle()
    val learningProgress by learningPort.progress.collectAsStateWithLifecycle()

    LaunchedEffect(preferences.soundEnabled, preferences.hapticsEnabled) {
        feedbackPort.updateSettings(
            soundEnabled = preferences.soundEnabled,
            hapticsEnabled = preferences.hapticsEnabled
        )
    }

    LaunchedEffect(gameState.isFinished, gameState.summary) {
        if (gameState.isFinished && gameState.summary != null && currentScreen == AppScreen.PLAYING) {
            pausedForLessonFromGame = false
            currentScreen = AppScreen.RESULTS
        }
    }

    fun openAcademy(filter: DifficultyLevel?, returnTo: AppScreen) {
        academyLevelFilter = filter
        academyReturnScreen = returnTo
        currentScreen = AppScreen.ACADEMY
    }

    fun openLesson(lessonId: String, returnTo: AppScreen) {
        if (MentalMathAcademy.lessonById(lessonId) != null) {
            activeLessonId = lessonId
            lessonReturnScreen = returnTo
            currentScreen = AppScreen.LESSON_DETAIL
        } else {
            openAcademy(filter = null, returnTo = returnTo)
        }
    }

    fun navigateBackFromAcademy() {
        currentScreen = if (academyReturnScreen == AppScreen.RESULTS && gameState.summary == null) {
            AppScreen.HOME
        } else {
            academyReturnScreen
        }
    }

    fun navigateBackFromLesson() {
        if (lessonReturnScreen == AppScreen.PLAYING) {
            if (gameState.isActive && !gameState.isFinished) {
                if (pausedForLessonFromGame && gameState.isPaused) {
                    controller.togglePause()
                }
                pausedForLessonFromGame = false
                currentScreen = AppScreen.PLAYING
            } else {
                pausedForLessonFromGame = false
                currentScreen = AppScreen.HOME
            }
        } else if (lessonReturnScreen == AppScreen.RESULTS && gameState.summary == null) {
            pausedForLessonFromGame = false
            currentScreen = AppScreen.HOME
        } else {
            pausedForLessonFromGame = false
            currentScreen = lessonReturnScreen
        }
    }

    fun startGuidedPracticeForLevel(level: DifficultyLevel) {
        pausedForLessonFromGame = false
        selectedLevel = level
        controller.startGame(mode = GameMode.PRACTICE, startLevel = level)
        currentScreen = AppScreen.PLAYING
    }

    BackHandler(enabled = currentScreen != AppScreen.HOME && currentScreen != AppScreen.PLAYING) {
        when (currentScreen) {
            AppScreen.LEVELS,
            AppScreen.MISTAKES,
            AppScreen.STATS,
            AppScreen.SETTINGS -> currentScreen = AppScreen.HOME
            AppScreen.ACADEMY -> navigateBackFromAcademy()
            AppScreen.LESSON_DETAIL -> navigateBackFromLesson()
            AppScreen.RESULTS -> {
                controller.exitToMenu()
                currentScreen = AppScreen.HOME
            }
            AppScreen.HOME,
            AppScreen.PLAYING -> Unit
        }
    }

    Surface(modifier = modifier.fillMaxSize()) {
        when (currentScreen) {
            AppScreen.HOME -> {
                val totalLessons = MentalMathAcademy.allLessons.size
                HomeScreen(
                    selectedMode = selectedMode,
                    selectedLevel = selectedLevel,
                    stats = stats,
                    preferences = preferences,
                    onSelectMode = { mode -> selectedMode = mode },
                    onSelectLevel = { level -> selectedLevel = level },
                    onStartGame = {
                        pausedForLessonFromGame = false
                        controller.startGame(mode = selectedMode, startLevel = selectedLevel)
                        currentScreen = AppScreen.PLAYING
                    },
                    onOpenLevels = { currentScreen = AppScreen.LEVELS },
                    onOpenStats = { currentScreen = AppScreen.STATS },
                    onOpenSettings = { currentScreen = AppScreen.SETTINGS },
                    pendingMistakesCount = savedMistakes.size,
                    completedLessonsCount = learningProgress.completedLessonIds.size.coerceAtMost(totalLessons),
                    totalLessonsCount = totalLessons,
                    onOpenAcademy = { openAcademy(filter = null, returnTo = AppScreen.HOME) },
                    onOpenMistakes = { currentScreen = AppScreen.MISTAKES }
                )
            }

            AppScreen.LEVELS -> {
                LevelSelectScreen(
                    selectedMode = selectedMode,
                    selectedLevel = selectedLevel,
                    stats = stats,
                    onSelectAndPlayLevel = { level ->
                        pausedForLessonFromGame = false
                        selectedLevel = level
                        controller.startGame(mode = selectedMode, startLevel = level)
                        currentScreen = AppScreen.PLAYING
                    },
                    onBack = { currentScreen = AppScreen.HOME },
                    onLearnLevel = { level ->
                        openAcademy(filter = level, returnTo = AppScreen.LEVELS)
                    }
                )
            }

            AppScreen.ACADEMY -> {
                AcademyScreen(
                    initialLevelFilter = academyLevelFilter,
                    completedLessonIds = learningProgress.completedLessonIds,
                    onOpenLesson = { lesson ->
                        openLesson(lessonId = lesson.id, returnTo = AppScreen.ACADEMY)
                    },
                    onPracticeLevel = { level -> startGuidedPracticeForLevel(level) },
                    onBack = { navigateBackFromAcademy() }
                )
            }

            AppScreen.LESSON_DETAIL -> {
                val activeLesson = activeLessonId?.let { MentalMathAcademy.lessonById(it) }
                if (activeLesson != null) {
                    LessonDetailScreen(
                        lesson = activeLesson,
                        isCompleted = activeLesson.id in learningProgress.completedLessonIds,
                        onMarkCompleted = learningPort::markLessonCompleted,
                        onPracticeLevel = { level -> startGuidedPracticeForLevel(level) },
                        onBack = { navigateBackFromLesson() }
                    )
                } else {
                    LaunchedEffect(Unit) {
                        navigateBackFromLesson()
                    }
                }
            }

            AppScreen.MISTAKES -> {
                MistakeNotebookScreen(
                    mistakes = savedMistakes,
                    totalMistakesMastered = learningProgress.totalMistakesMastered,
                    onStartMistakeReview = {
                        if (savedMistakes.isNotEmpty()) {
                            pausedForLessonFromGame = false
                            controller.startMistakeReview()
                            currentScreen = AppScreen.PLAYING
                        }
                    },
                    onPracticeSpecificMistake = { mistake ->
                        pausedForLessonFromGame = false
                        val problem = mistake.toMathProblem(problemId = System.nanoTime())
                        controller.startMistakeReview(customProblems = listOf(problem))
                        currentScreen = AppScreen.PLAYING
                    },
                    onOpenLesson = { lessonId ->
                        openLesson(lessonId = lessonId, returnTo = AppScreen.MISTAKES)
                    },
                    onOpenAcademyForLevel = { level ->
                        openAcademy(filter = level, returnTo = AppScreen.MISTAKES)
                    },
                    onRemoveMistake = learningPort::removeMistake,
                    onClearAll = learningPort::clearMistakes,
                    onBack = { currentScreen = AppScreen.HOME }
                )
            }

            AppScreen.PLAYING -> {
                GamePlayScreen(
                    state = gameState,
                    autoSubmitEnabled = preferences.autoSubmitEnabled,
                    onDigit = controller::onDigitPressed,
                    onToggleSign = controller::onToggleSign,
                    onBackspace = controller::onBackspace,
                    onClear = controller::onClear,
                    onSubmit = controller::onSubmit,
                    onTogglePause = controller::togglePause,
                    onExit = {
                        pausedForLessonFromGame = false
                        val isGuidedSession = gameState.mode == GameMode.PRACTICE ||
                            gameState.mode == GameMode.MISTAKE_REVIEW
                        if (isGuidedSession && gameState.questionCount > 0) {
                            controller.finishGame()
                        } else {
                            controller.exitToMenu()
                            currentScreen = AppScreen.HOME
                        }
                    },
                    onRevealHint = controller::revealHint,
                    onSkipAndLearn = controller::skipAndLearn,
                    onRetryProblem = controller::retryCurrentProblem,
                    onContinueAfterLearning = controller::continueAfterLearning,
                    onOpenLessonFromGame = { lessonId ->
                        if (MentalMathAcademy.lessonById(lessonId) != null) {
                            if (gameState.isActive && !gameState.isPaused && !gameState.isFinished) {
                                controller.togglePause()
                                pausedForLessonFromGame = true
                            } else {
                                pausedForLessonFromGame = false
                            }
                            activeLessonId = lessonId
                            lessonReturnScreen = AppScreen.PLAYING
                            currentScreen = AppScreen.LESSON_DETAIL
                        }
                    }
                )
            }

            AppScreen.RESULTS -> {
                val summary = gameState.summary
                if (summary != null) {
                    ResultsScreen(
                        summary = summary,
                        onPlayAgain = {
                            pausedForLessonFromGame = false
                            if (summary.mode == GameMode.MISTAKE_REVIEW) {
                                if (savedMistakes.isNotEmpty()) {
                                    controller.startMistakeReview()
                                } else {
                                    controller.startGame(
                                        mode = GameMode.PRACTICE,
                                        startLevel = summary.startLevel
                                    )
                                }
                            } else {
                                controller.startGame(
                                    mode = summary.mode,
                                    startLevel = summary.startLevel
                                )
                            }
                            currentScreen = AppScreen.PLAYING
                        },
                        onNextLevel = { nextLevel ->
                            pausedForLessonFromGame = false
                            selectedLevel = nextLevel
                            val targetMode = if (summary.mode == GameMode.MISTAKE_REVIEW) {
                                GameMode.PRACTICE
                            } else {
                                summary.mode
                            }
                            controller.startGame(
                                mode = targetMode,
                                startLevel = nextLevel
                            )
                            currentScreen = AppScreen.PLAYING
                        },
                        onBackHome = {
                            pausedForLessonFromGame = false
                            controller.exitToMenu()
                            currentScreen = AppScreen.HOME
                        },
                        onPracticeSessionMistakes = { problems ->
                            if (problems.isNotEmpty()) {
                                pausedForLessonFromGame = false
                                controller.startMistakeReview(customProblems = problems)
                                currentScreen = AppScreen.PLAYING
                            }
                        },
                        onOpenAcademyForLevel = { level ->
                            openAcademy(filter = level, returnTo = AppScreen.RESULTS)
                        },
                        onOpenLesson = { lessonId ->
                            openLesson(lessonId = lessonId, returnTo = AppScreen.RESULTS)
                        }
                    )
                } else {
                    LaunchedEffect(Unit) {
                        currentScreen = AppScreen.HOME
                    }
                }
            }

            AppScreen.STATS -> {
                StatsScreen(
                    stats = stats,
                    onResetStats = statsPort::resetStats,
                    onBack = { currentScreen = AppScreen.HOME }
                )
            }

            AppScreen.SETTINGS -> {
                SettingsScreen(
                    preferences = preferences,
                    onUpdateTheme = { themeMode ->
                        preferencesPort.updatePreferences { it.copy(themeMode = themeMode) }
                    },
                    onUpdateChallengeTimer = { seconds ->
                        preferencesPort.updatePreferences { it.copy(challengeTimerSeconds = seconds) }
                    },
                    onToggleAutoSubmit = { enabled ->
                        preferencesPort.updatePreferences { it.copy(autoSubmitEnabled = enabled) }
                    },
                    onToggleSound = { enabled ->
                        preferencesPort.updatePreferences { it.copy(soundEnabled = enabled) }
                    },
                    onToggleHaptics = { enabled ->
                        preferencesPort.updatePreferences { it.copy(hapticsEnabled = enabled) }
                    },
                    onBack = { currentScreen = AppScreen.HOME }
                )
            }
        }
    }
}
