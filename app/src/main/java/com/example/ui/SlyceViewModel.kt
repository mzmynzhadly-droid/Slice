package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.data.GamePreferencesRepository
import com.example.data.PlayerProgress
import com.example.feedback.HapticEngine
import com.example.feedback.SoundEngine
import com.example.game.engine.GameEngine
import com.example.game.model.GamePhase
import com.example.game.model.HudSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppScreen {
    MENU,
    GAME,
    RECORDS,
    SETTINGS,
}

class SlyceViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GamePreferencesRepository(application)
    val soundEngine = SoundEngine(application)
    val hapticEngine = HapticEngine(application)

    val progress: StateFlow<PlayerProgress> = repository.progress

    private val _screen = MutableStateFlow(AppScreen.MENU)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _hud = MutableStateFlow(
        HudSnapshot(bestScore = repository.progress.value.bestScore)
    )
    val hud: StateFlow<HudSnapshot> = _hud.asStateFlow()

    val gameEngine: GameEngine = GameEngine(
        soundEngine = soundEngine,
        hapticEngine = hapticEngine,
        onGameFinished = { score, maxCombo, totalSlices, perfectSlices ->
            repository.recordGameResult(
                score = score,
                sessionMaxCombo = maxCombo,
                sessionSlices = totalSlices,
                sessionPerfectSlices = perfectSlices,
            )
        },
        onHudChanged = { snapshot ->
            _hud.value = snapshot
        },
    )

    init {
        val initial = repository.progress.value
        soundEngine.isEnabled = initial.soundEnabled
        hapticEngine.isEnabled = initial.hapticsEnabled
        gameEngine.setBestScore(initial.bestScore)
    }

    fun startNewGame() {
        playUiFeedback()
        gameEngine.startNewGame(progress.value.bestScore)
        _screen.value = AppScreen.GAME
    }

    fun restartGameInstant() {
        playUiFeedback()
        gameEngine.startNewGame(progress.value.bestScore)
    }

    fun pauseGame() {
        if (gameEngine.phase == GamePhase.PLAYING) {
            playUiFeedback()
            gameEngine.pauseGame()
        }
    }

    fun resumeGame() {
        if (gameEngine.phase == GamePhase.PAUSED) {
            playUiFeedback()
            gameEngine.resumeGame()
        }
    }

    fun navigateToMenu() {
        playUiFeedback()
        gameEngine.pauseGame()
        _screen.value = AppScreen.MENU
    }

    fun openRecords() {
        playUiFeedback()
        _screen.value = AppScreen.RECORDS
    }

    fun openSettings() {
        playUiFeedback()
        _screen.value = AppScreen.SETTINGS
    }

    fun setSoundEnabled(enabled: Boolean) {
        soundEngine.isEnabled = enabled
        repository.setSoundEnabled(enabled)
        if (enabled) soundEngine.playButtonClick()
        hapticEngine.subtleTap()
    }

    fun setHapticsEnabled(enabled: Boolean) {
        hapticEngine.isEnabled = enabled
        repository.setHapticsEnabled(enabled)
        soundEngine.playButtonClick()
        if (enabled) hapticEngine.subtleTap()
    }

    fun setHighContrastEnabled(enabled: Boolean) {
        repository.setHighContrastEnabled(enabled)
        playUiFeedback()
    }

    private fun playUiFeedback() {
        soundEngine.playButtonClick()
        hapticEngine.subtleTap()
    }

    override fun onCleared() {
        soundEngine.release()
        super.onCleared()
    }
}
