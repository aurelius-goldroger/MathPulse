package com.mathpulse.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.mathpulse.app.data.LearningRepository
import com.mathpulse.app.data.PreferencesRepository
import com.mathpulse.app.data.StatsRepository
import com.mathpulse.app.domain.engine.GameSessionController
import com.mathpulse.app.platform.LowLatencyFeedback
import com.mathpulse.app.ui.navigation.MathPulseApp
import com.mathpulse.app.ui.theme.MathPulseTheme

class MainActivity : ComponentActivity() {

    private lateinit var preferencesRepository: PreferencesRepository
    private lateinit var statsRepository: StatsRepository
    private lateinit var learningRepository: LearningRepository
    private lateinit var feedbackEngine: LowLatencyFeedback
    private lateinit var gameController: GameSessionController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        preferencesRepository = PreferencesRepository(applicationContext)
        statsRepository = StatsRepository(applicationContext)
        learningRepository = LearningRepository(applicationContext)
        feedbackEngine = LowLatencyFeedback(applicationContext).apply {
            val initialPrefs = preferencesRepository.preferences.value
            updateSettings(
                soundEnabled = initialPrefs.soundEnabled,
                hapticsEnabled = initialPrefs.hapticsEnabled
            )
        }
        gameController = GameSessionController(
            scope = lifecycleScope,
            feedback = feedbackEngine,
            statsPort = statsRepository,
            preferencesPort = preferencesRepository,
            learningPort = learningRepository
        )

        setContent {
            val prefs by preferencesRepository.preferences.collectAsStateWithLifecycle()
            MathPulseTheme(themeMode = prefs.themeMode) {
                MathPulseApp(
                    controller = gameController,
                    preferencesPort = preferencesRepository,
                    statsPort = statsRepository,
                    feedbackPort = feedbackEngine,
                    learningPort = learningRepository
                )
            }
        }
    }

    override fun onPause() {
        super.onPause()
        if (::gameController.isInitialized) {
            val state = gameController.uiState.value
            if (state.isActive && !state.isPaused && !state.isFinished) {
                gameController.togglePause()
            }
        }
    }

    override fun onDestroy() {
        if (::feedbackEngine.isInitialized) {
            feedbackEngine.release()
        }
        super.onDestroy()
    }
}
