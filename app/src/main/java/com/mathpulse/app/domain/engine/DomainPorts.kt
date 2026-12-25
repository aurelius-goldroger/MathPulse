package com.mathpulse.app.domain.engine

import com.mathpulse.app.domain.model.GameSessionSummary
import com.mathpulse.app.domain.model.LearningProgress
import com.mathpulse.app.domain.model.MathProblem
import com.mathpulse.app.domain.model.PlayerStats
import com.mathpulse.app.domain.model.SavedMistake
import com.mathpulse.app.domain.model.UserPreferences
import kotlinx.coroutines.flow.StateFlow

/**
 * Low-latency tactile and audio feedback abstraction for gameplay events.
 */
interface FeedbackPort {
    fun onKeyTap()
    fun onCorrect(streak: Int)
    fun onWrong()
    fun onTimeout()
    fun onLevelUp()
    fun onCountdownTick()
    fun updateSettings(soundEnabled: Boolean, hapticsEnabled: Boolean)
    fun release()
}

/**
 * Preferences persistence contract.
 */
interface PreferencesPort {
    val preferences: StateFlow<UserPreferences>
    fun updatePreferences(transform: (UserPreferences) -> UserPreferences)
}

/**
 * Player statistics and progression persistence contract.
 */
interface StatsPort {
    val stats: StateFlow<PlayerStats>
    fun recordSession(summary: GameSessionSummary): Boolean
    fun resetStats()
}

/**
 * Persistent mistake notebook and Mental Math Academy mastery tracking contract.
 */
interface LearningPort {
    val savedMistakes: StateFlow<List<SavedMistake>>
    val progress: StateFlow<LearningProgress>
    fun recordMistake(problem: MathProblem, userInput: String)
    fun recordMistakeSuccess(plainTextKey: String): Boolean
    fun removeMistake(mistakeId: String)
    fun clearMistakes()
    fun markLessonCompleted(lessonId: String)
    fun resetLearningProgress()
}
