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
import com.mathpulse.app.domain.engine.FeedbackPort
import com.mathpulse.app.domain.engine.GameSessionController
import com.mathpulse.app.domain.engine.PreferencesPort
import com.mathpulse.app.domain.engine.StatsPort
import com.mathpulse.app.domain.model.DifficultyLevel
import com.mathpulse.app.domain.model.GameMode
import com.mathpulse.app.ui.screens.GamePlayScreen
import com.mathpulse.app.ui.screens.HomeScreen
import com.mathpulse.app.ui.screens.LevelSelectScreen
import com.mathpulse.app.ui.screens.ResultsScreen
import com.mathpulse.app.ui.screens.SettingsScreen
import com.mathpulse.app.ui.screens.StatsScreen

enum class AppScreen {
    HOME,
    LEVELS,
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
    modifier: Modifier = Modifier
) {
    var currentScreen by rememberSaveable { mutableStateOf(AppScreen.HOME) }
    var selectedMode by rememberSaveable { mutableStateOf(GameMode.CHALLENGE_10S) }
    var selectedLevel by rememberSaveable { mutableStateOf(DifficultyLevel.LEVEL_1_ADDITION) }

    val gameState by controller.uiState.collectAsStateWithLifecycle()
    val preferences by preferencesPort.preferences.collectAsStateWithLifecycle()
    val stats by statsPort.stats.collectAsStateWithLifecycle()

    LaunchedEffect(preferences.soundEnabled, preferences.hapticsEnabled) {
        feedbackPort.updateSettings(
            soundEnabled = preferences.soundEnabled,
            hapticsEnabled = preferences.hapticsEnabled
        )
    }

    LaunchedEffect(gameState.isFinished, gameState.summary) {
        if (gameState.isFinished && gameState.summary != null && currentScreen == AppScreen.PLAYING) {
            currentScreen = AppScreen.RESULTS
        }
    }

    BackHandler(enabled = currentScreen != AppScreen.HOME && currentScreen != AppScreen.PLAYING) {
        when (currentScreen) {
            AppScreen.LEVELS,
            AppScreen.STATS,
            AppScreen.SETTINGS -> currentScreen = AppScreen.HOME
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
                HomeScreen(
                    selectedMode = selectedMode,
                    selectedLevel = selectedLevel,
                    stats = stats,
                    preferences = preferences,
                    onSelectMode = { mode -> selectedMode = mode },
                    onSelectLevel = { level -> selectedLevel = level },
                    onStartGame = {
                        controller.startGame(mode = selectedMode, startLevel = selectedLevel)
                        currentScreen = AppScreen.PLAYING
                    },
                    onOpenLevels = { currentScreen = AppScreen.LEVELS },
                    onOpenStats = { currentScreen = AppScreen.STATS },
                    onOpenSettings = { currentScreen = AppScreen.SETTINGS }
                )
            }

            AppScreen.LEVELS -> {
                LevelSelectScreen(
                    selectedMode = selectedMode,
                    selectedLevel = selectedLevel,
                    stats = stats,
                    onSelectAndPlayLevel = { level ->
                        selectedLevel = level
                        controller.startGame(mode = selectedMode, startLevel = level)
                        currentScreen = AppScreen.PLAYING
                    },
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
                        if (gameState.mode == GameMode.PRACTICE && gameState.questionCount > 0) {
                            controller.finishGame()
                        } else {
                            controller.exitToMenu()
                            currentScreen = AppScreen.HOME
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
                            controller.startGame(
                                mode = summary.mode,
                                startLevel = summary.startLevel
                            )
                            currentScreen = AppScreen.PLAYING
                        },
                        onNextLevel = { nextLevel ->
                            selectedLevel = nextLevel
                            controller.startGame(
                                mode = summary.mode,
                                startLevel = nextLevel
                            )
                            currentScreen = AppScreen.PLAYING
                        },
                        onBackHome = {
                            controller.exitToMenu()
                            currentScreen = AppScreen.HOME
                        }
                    )
                } else {
                    currentScreen = AppScreen.HOME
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
