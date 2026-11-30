package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppScreen
import com.example.ui.SlyceViewModel
import com.example.ui.screens.GameScreen
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.RecordsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.SlyceTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val midnight = Color.rgb(17, 16, 24)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(midnight),
            navigationBarStyle = SystemBarStyle.dark(midnight),
        )
        setContent {
            val viewModel: SlyceViewModel = viewModel()
            val progress by viewModel.progress.collectAsStateWithLifecycle()
            val screen by viewModel.screen.collectAsStateWithLifecycle()
            val hud by viewModel.hud.collectAsStateWithLifecycle()

            SlyceTheme(highContrast = progress.highContrastEnabled) {
                Crossfade(
                    targetState = screen,
                    animationSpec = tween(durationMillis = 180),
                    modifier = Modifier.fillMaxSize(),
                    label = "screenCrossfade",
                ) { currentScreen ->
                    when (currentScreen) {
                        AppScreen.MENU -> MenuScreen(
                            progress = progress,
                            onPlayClick = viewModel::startNewGame,
                            onRecordsClick = viewModel::openRecords,
                            onSettingsClick = viewModel::openSettings,
                        )
                        AppScreen.GAME -> GameScreen(
                            engine = viewModel.gameEngine,
                            hud = hud,
                            highContrastEnabled = progress.highContrastEnabled,
                            onPauseClick = viewModel::pauseGame,
                            onResumeClick = viewModel::resumeGame,
                            onInstantRestartClick = viewModel::restartGameInstant,
                            onExitToMenuClick = viewModel::navigateToMenu,
                        )
                        AppScreen.RECORDS -> RecordsScreen(
                            progress = progress,
                            onBack = viewModel::navigateToMenu,
                        )
                        AppScreen.SETTINGS -> SettingsScreen(
                            progress = progress,
                            onSoundChanged = viewModel::setSoundEnabled,
                            onHapticsChanged = viewModel::setHapticsEnabled,
                            onHighContrastChanged = viewModel::setHighContrastEnabled,
                            onBack = viewModel::navigateToMenu,
                        )
                    }
                }
            }
        }
    }
}
