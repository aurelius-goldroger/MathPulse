package com.mathpulse.app.data

import android.content.Context
import android.content.SharedPreferences
import com.mathpulse.app.domain.engine.StatsPort
import com.mathpulse.app.domain.model.DifficultyLevel
import com.mathpulse.app.domain.model.GameMode
import com.mathpulse.app.domain.model.GameSessionSummary
import com.mathpulse.app.domain.model.LevelStats
import com.mathpulse.app.domain.model.PlayerStats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/**
 * Lightweight SharedPreferences + org.json repository for [PlayerStats].
 *
 * Avoids reflection/heavy serialization frameworks for instant startup (<2ms)
 * and persists updates asynchronously via [SharedPreferences.Editor.apply].
 */
class StatsRepository(context: Context) : StatsPort {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val lock = Any()
    private val _stats = MutableStateFlow(loadFromDisk())
    override val stats: StateFlow<PlayerStats> = _stats.asStateFlow()

    override fun recordSession(summary: GameSessionSummary): Boolean {
        synchronized(lock) {
            val current = _stats.value

            val previousModeHighScore = current.highScoreByMode[summary.mode] ?: 0
            val isNewHighScore = summary.totalScore > previousModeHighScore && summary.totalScore > 0

            val updatedHighScores = current.highScoreByMode.toMutableMap()
            if (isNewHighScore) {
                updatedHighScores[summary.mode] = summary.totalScore
            }

            val sessionSolved = summary.correctCount.coerceAtLeast(0)
            val sessionAttempted = summary.totalAttempted.coerceAtLeast(0)

            val updatedTotalGames = current.totalGamesPlayed + 1
            val updatedTotalSolved = current.totalProblemsSolved + sessionSolved
            val updatedTotalAttempted = current.totalProblemsAttempted + sessionAttempted
            val updatedBestStreak = maxOf(current.allTimeBestStreak, summary.bestStreak)

            val updatedOverallAvgReactionMs = computeWeightedAverageReactionMs(
                previousAvgMs = current.overallAverageReactionMs,
                previousSolved = current.totalProblemsSolved,
                previousAttempted = current.totalProblemsAttempted,
                sessionAvgMs = summary.averageReactionMs,
                sessionSolved = sessionSolved,
                sessionAttempted = sessionAttempted
            )

            val updatedHighestLevel =
                if (summary.highestLevelReached.number > current.highestLevelReached.number) {
                    summary.highestLevelReached
                } else {
                    current.highestLevelReached
                }

            val updatedLevelStats = current.levelStats.toMutableMap()
            val recordsByLevel = summary.history.groupBy { it.problem.level }

            for ((level, records) in recordsByLevel) {
                val existing = updatedLevelStats[level] ?: LevelStats(level = level)

                var levelSolved = 0
                var levelScore = 0
                var currentRun = 0
                var sessionLevelBestStreak = 0
                var reactionSumMs = 0L
                var reactionCount = 0

                for (record in records) {
                    levelScore += record.pointsAwarded
                    if (record.isCorrect) {
                        levelSolved++
                        currentRun++
                        if (currentRun > sessionLevelBestStreak) {
                            sessionLevelBestStreak = currentRun
                        }
                        if (record.reactionTimeMs > 0L) {
                            reactionSumMs += record.reactionTimeMs
                            reactionCount++
                        }
                    } else {
                        currentRun = 0
                    }
                }

                val sessionLevelAvgReactionMs = if (reactionCount > 0) {
                    reactionSumMs / reactionCount
                } else {
                    0L
                }

                val updatedBestAvgReactionMs = when {
                    sessionLevelAvgReactionMs <= 0L -> existing.bestAvgReactionMs
                    existing.bestAvgReactionMs <= 0L -> sessionLevelAvgReactionMs
                    else -> minOf(existing.bestAvgReactionMs, sessionLevelAvgReactionMs)
                }

                updatedLevelStats[level] = LevelStats(
                    level = level,
                    bestScore = maxOf(existing.bestScore, levelScore),
                    totalSolved = existing.totalSolved + levelSolved,
                    totalAttempted = existing.totalAttempted + records.size,
                    bestStreak = maxOf(existing.bestStreak, sessionLevelBestStreak),
                    bestAvgReactionMs = updatedBestAvgReactionMs
                )
            }

            val updatedStats = PlayerStats(
                highScoreByMode = updatedHighScores.toMap(),
                totalGamesPlayed = updatedTotalGames,
                totalProblemsSolved = updatedTotalSolved,
                totalProblemsAttempted = updatedTotalAttempted,
                allTimeBestStreak = updatedBestStreak,
                overallAverageReactionMs = updatedOverallAvgReactionMs,
                highestLevelReached = updatedHighestLevel,
                levelStats = updatedLevelStats.toMap()
            )

            _stats.value = updatedStats
            persist(updatedStats)
            return isNewHighScore
        }
    }

    override fun resetStats() {
        synchronized(lock) {
            prefs.edit().clear().apply()
            _stats.value = PlayerStats()
        }
    }

    private fun computeWeightedAverageReactionMs(
        previousAvgMs: Long,
        previousSolved: Int,
        previousAttempted: Int,
        sessionAvgMs: Long,
        sessionSolved: Int,
        sessionAttempted: Int
    ): Long {
        if (sessionAvgMs <= 0L) return previousAvgMs

        val sessionWeight = when {
            sessionSolved > 0 -> sessionSolved.toLong()
            sessionAttempted > 0 -> sessionAttempted.toLong()
            else -> 1L
        }

        val previousWeight = when {
            previousAvgMs <= 0L -> 0L
            previousSolved > 0 -> previousSolved.toLong()
            previousAttempted > 0 -> previousAttempted.toLong()
            else -> 0L
        }

        return if (previousWeight <= 0L) {
            sessionAvgMs
        } else {
            ((previousAvgMs * previousWeight) + (sessionAvgMs * sessionWeight)) /
                (previousWeight + sessionWeight)
        }
    }

    private fun loadFromDisk(): PlayerStats {
        val rawJson = prefs.getString(KEY_STATS_JSON, null) ?: return PlayerStats()
        return runCatching { decodeStats(rawJson) }.getOrElse { PlayerStats() }
    }

    private fun persist(value: PlayerStats) {
        val encoded = encodeStats(value)
        prefs.edit()
            .putString(KEY_STATS_JSON, encoded)
            .apply()
    }

    private fun encodeStats(value: PlayerStats): String {
        val root = JSONObject()
        root.put(FIELD_TOTAL_GAMES_PLAYED, value.totalGamesPlayed)
        root.put(FIELD_TOTAL_PROBLEMS_SOLVED, value.totalProblemsSolved)
        root.put(FIELD_TOTAL_PROBLEMS_ATTEMPTED, value.totalProblemsAttempted)
        root.put(FIELD_ALL_TIME_BEST_STREAK, value.allTimeBestStreak)
        root.put(FIELD_OVERALL_AVG_REACTION_MS, value.overallAverageReactionMs)
        root.put(FIELD_HIGHEST_LEVEL_REACHED, value.highestLevelReached.number)

        val highScoresJson = JSONObject()
        for ((mode, score) in value.highScoreByMode) {
            highScoresJson.put(mode.name, score)
        }
        root.put(FIELD_HIGH_SCORE_BY_MODE, highScoresJson)

        val levelStatsJson = JSONObject()
        for ((level, stats) in value.levelStats) {
            val item = JSONObject()
            item.put(FIELD_LEVEL_BEST_SCORE, stats.bestScore)
            item.put(FIELD_LEVEL_TOTAL_SOLVED, stats.totalSolved)
            item.put(FIELD_LEVEL_TOTAL_ATTEMPTED, stats.totalAttempted)
            item.put(FIELD_LEVEL_BEST_STREAK, stats.bestStreak)
            item.put(FIELD_LEVEL_BEST_AVG_REACTION_MS, stats.bestAvgReactionMs)
            levelStatsJson.put(level.number.toString(), item)
        }
        root.put(FIELD_LEVEL_STATS, levelStatsJson)

        return root.toString()
    }

    private fun decodeStats(rawJson: String): PlayerStats {
        val root = JSONObject(rawJson)

        val highScoreByMode = mutableMapOf<GameMode, Int>()
        val highScoresJson = root.optJSONObject(FIELD_HIGH_SCORE_BY_MODE)
        if (highScoresJson != null) {
            val keys = highScoresJson.keys()
            while (keys.hasNext()) {
                val modeName = keys.next()
                val mode = GameMode.entries.firstOrNull { it.name == modeName } ?: continue
                val score = highScoresJson.optInt(modeName, 0).coerceAtLeast(0)
                if (score > 0) {
                    highScoreByMode[mode] = score
                }
            }
        }

        val levelStats = mutableMapOf<DifficultyLevel, LevelStats>()
        val levelStatsJson = root.optJSONObject(FIELD_LEVEL_STATS)
        if (levelStatsJson != null) {
            val keys = levelStatsJson.keys()
            while (keys.hasNext()) {
                val levelKey = keys.next()
                val levelNum = levelKey.toIntOrNull() ?: continue
                val level = DifficultyLevel.entries.firstOrNull { it.number == levelNum } ?: continue
                val item = levelStatsJson.optJSONObject(levelKey) ?: continue
                levelStats[level] = LevelStats(
                    level = level,
                    bestScore = item.optInt(FIELD_LEVEL_BEST_SCORE, 0).coerceAtLeast(0),
                    totalSolved = item.optInt(FIELD_LEVEL_TOTAL_SOLVED, 0).coerceAtLeast(0),
                    totalAttempted = item.optInt(FIELD_LEVEL_TOTAL_ATTEMPTED, 0).coerceAtLeast(0),
                    bestStreak = item.optInt(FIELD_LEVEL_BEST_STREAK, 0).coerceAtLeast(0),
                    bestAvgReactionMs = item.optLong(FIELD_LEVEL_BEST_AVG_REACTION_MS, 0L).coerceAtLeast(0L)
                )
            }
        }

        val highestLevelNumber = root.optInt(
            FIELD_HIGHEST_LEVEL_REACHED,
            DifficultyLevel.LEVEL_1_ADDITION.number
        )

        return PlayerStats(
            highScoreByMode = highScoreByMode.toMap(),
            totalGamesPlayed = root.optInt(FIELD_TOTAL_GAMES_PLAYED, 0).coerceAtLeast(0),
            totalProblemsSolved = root.optInt(FIELD_TOTAL_PROBLEMS_SOLVED, 0).coerceAtLeast(0),
            totalProblemsAttempted = root.optInt(FIELD_TOTAL_PROBLEMS_ATTEMPTED, 0).coerceAtLeast(0),
            allTimeBestStreak = root.optInt(FIELD_ALL_TIME_BEST_STREAK, 0).coerceAtLeast(0),
            overallAverageReactionMs = root.optLong(FIELD_OVERALL_AVG_REACTION_MS, 0L).coerceAtLeast(0L),
            highestLevelReached = DifficultyLevel.fromNumber(highestLevelNumber),
            levelStats = levelStats.toMap()
        )
    }

    companion object {
        private const val PREFS_NAME = "mathpulse_stats"
        private const val KEY_STATS_JSON = "player_stats_json"

        private const val FIELD_TOTAL_GAMES_PLAYED = "totalGamesPlayed"
        private const val FIELD_TOTAL_PROBLEMS_SOLVED = "totalProblemsSolved"
        private const val FIELD_TOTAL_PROBLEMS_ATTEMPTED = "totalProblemsAttempted"
        private const val FIELD_ALL_TIME_BEST_STREAK = "allTimeBestStreak"
        private const val FIELD_OVERALL_AVG_REACTION_MS = "overallAverageReactionMs"
        private const val FIELD_HIGHEST_LEVEL_REACHED = "highestLevelReached"
        private const val FIELD_HIGH_SCORE_BY_MODE = "highScoreByMode"
        private const val FIELD_LEVEL_STATS = "levelStats"

        private const val FIELD_LEVEL_BEST_SCORE = "bestScore"
        private const val FIELD_LEVEL_TOTAL_SOLVED = "totalSolved"
        private const val FIELD_LEVEL_TOTAL_ATTEMPTED = "totalAttempted"
        private const val FIELD_LEVEL_BEST_STREAK = "bestStreak"
        private const val FIELD_LEVEL_BEST_AVG_REACTION_MS = "bestAvgReactionMs"
    }
}
