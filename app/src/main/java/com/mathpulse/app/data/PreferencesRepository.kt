package com.mathpulse.app.data

import android.content.Context
import android.content.SharedPreferences
import com.mathpulse.app.domain.engine.PreferencesPort
import com.mathpulse.app.domain.model.AppThemeMode
import com.mathpulse.app.domain.model.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight SharedPreferences-backed repository for [UserPreferences].
 *
 * Loads immediately into an in-memory [StateFlow] on initialization and persists
 * updates asynchronously via [SharedPreferences.Editor.apply] for zero UI jank.
 */
class PreferencesRepository(context: Context) : PreferencesPort {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val lock = Any()
    private val _preferences = MutableStateFlow(loadFromDisk())
    override val preferences: StateFlow<UserPreferences> = _preferences.asStateFlow()

    override fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
        synchronized(lock) {
            val current = _preferences.value
            val updated = sanitize(transform(current))
            if (updated == current) return
            _preferences.value = updated
            persist(updated)
        }
    }

    private fun loadFromDisk(): UserPreferences {
        val defaults = UserPreferences()
        val themeName = prefs.getString(KEY_THEME_MODE, defaults.themeMode.name)
        val themeMode = AppThemeMode.entries.firstOrNull { it.name == themeName }
            ?: defaults.themeMode

        val soundEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, defaults.soundEnabled)
        val hapticsEnabled = prefs.getBoolean(KEY_HAPTICS_ENABLED, defaults.hapticsEnabled)
        val autoSubmitEnabled = prefs.getBoolean(KEY_AUTO_SUBMIT_ENABLED, defaults.autoSubmitEnabled)
        val rawTimerSeconds = prefs.getInt(KEY_CHALLENGE_TIMER_SECONDS, DEFAULT_CHALLENGE_TIMER_SECONDS)

        return sanitize(
            UserPreferences(
                themeMode = themeMode,
                soundEnabled = soundEnabled,
                hapticsEnabled = hapticsEnabled,
                autoSubmitEnabled = autoSubmitEnabled,
                challengeTimerSeconds = rawTimerSeconds
            )
        )
    }

    private fun persist(value: UserPreferences) {
        prefs.edit()
            .putString(KEY_THEME_MODE, value.themeMode.name)
            .putBoolean(KEY_SOUND_ENABLED, value.soundEnabled)
            .putBoolean(KEY_HAPTICS_ENABLED, value.hapticsEnabled)
            .putBoolean(KEY_AUTO_SUBMIT_ENABLED, value.autoSubmitEnabled)
            .putInt(KEY_CHALLENGE_TIMER_SECONDS, value.challengeTimerSeconds)
            .apply()
    }

    private fun sanitize(value: UserPreferences): UserPreferences {
        val clampedTimer = value.challengeTimerSeconds.coerceIn(
            MIN_CHALLENGE_TIMER_SECONDS,
            MAX_CHALLENGE_TIMER_SECONDS
        )
        return if (clampedTimer == value.challengeTimerSeconds) {
            value
        } else {
            value.copy(challengeTimerSeconds = clampedTimer)
        }
    }

    companion object {
        private const val PREFS_NAME = "mathpulse_prefs"

        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
        private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
        private const val KEY_AUTO_SUBMIT_ENABLED = "auto_submit_enabled"
        private const val KEY_CHALLENGE_TIMER_SECONDS = "challenge_timer_seconds"

        const val MIN_CHALLENGE_TIMER_SECONDS = 5
        const val MAX_CHALLENGE_TIMER_SECONDS = 30
        const val DEFAULT_CHALLENGE_TIMER_SECONDS = 10
    }
}
