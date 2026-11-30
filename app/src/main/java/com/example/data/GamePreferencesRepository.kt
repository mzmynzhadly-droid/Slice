package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Persists high scores, combo records, lifetime stats, and user settings locally
 * using SharedPreferences with immediate synchronous reads on startup.
 */
class GamePreferencesRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _progress = MutableStateFlow(readProgress())
    val progress: StateFlow<PlayerProgress> = _progress.asStateFlow()

    private fun readProgress(): PlayerProgress {
        return PlayerProgress(
            bestScore = prefs.getInt(KEY_BEST_SCORE, 0),
            maxCombo = prefs.getInt(KEY_MAX_COMBO, 0),
            totalSlices = prefs.getInt(KEY_TOTAL_SLICES, 0),
            perfectSlices = prefs.getInt(KEY_PERFECT_SLICES, 0),
            gamesPlayed = prefs.getInt(KEY_GAMES_PLAYED, 0),
            soundEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, true),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS_ENABLED, true),
            highContrastEnabled = prefs.getBoolean(KEY_HIGH_CONTRAST_ENABLED, false),
        )
    }

    fun recordGameResult(
        score: Int,
        sessionMaxCombo: Int,
        sessionSlices: Int,
        sessionPerfectSlices: Int,
    ): Boolean {
        val current = _progress.value
        val isNewBest = score > current.bestScore
        val updated = current.copy(
            bestScore = maxOf(current.bestScore, score),
            maxCombo = maxOf(current.maxCombo, sessionMaxCombo),
            totalSlices = current.totalSlices + sessionSlices,
            perfectSlices = current.perfectSlices + sessionPerfectSlices,
            gamesPlayed = current.gamesPlayed + 1,
        )
        _progress.value = updated
        prefs.edit()
            .putInt(KEY_BEST_SCORE, updated.bestScore)
            .putInt(KEY_MAX_COMBO, updated.maxCombo)
            .putInt(KEY_TOTAL_SLICES, updated.totalSlices)
            .putInt(KEY_PERFECT_SLICES, updated.perfectSlices)
            .putInt(KEY_GAMES_PLAYED, updated.gamesPlayed)
            .apply()
        return isNewBest
    }

    fun setSoundEnabled(enabled: Boolean) {
        _progress.update { it.copy(soundEnabled = enabled) }
        prefs.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply()
    }

    fun setHapticsEnabled(enabled: Boolean) {
        _progress.update { it.copy(hapticsEnabled = enabled) }
        prefs.edit().putBoolean(KEY_HAPTICS_ENABLED, enabled).apply()
    }

    fun setHighContrastEnabled(enabled: Boolean) {
        _progress.update { it.copy(highContrastEnabled = enabled) }
        prefs.edit().putBoolean(KEY_HIGH_CONTRAST_ENABLED, enabled).apply()
    }

    companion object {
        private const val PREFS_NAME = "slyce_local_prefs"
        private const val KEY_BEST_SCORE = "best_score"
        private const val KEY_MAX_COMBO = "max_combo"
        private const val KEY_TOTAL_SLICES = "total_slices"
        private const val KEY_PERFECT_SLICES = "perfect_slices"
        private const val KEY_GAMES_PLAYED = "games_played"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
        private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
        private const val KEY_HIGH_CONTRAST_ENABLED = "high_contrast_enabled"
    }
}
