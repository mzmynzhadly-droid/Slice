package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.game.engine.GameEngine
import com.example.game.model.GamePhase
import com.example.game.model.HudSnapshot
import com.example.game.view.SlyceGameView
import com.example.ui.components.SlyceOutlinedButton
import com.example.ui.components.SlycePrimaryButton
import com.example.ui.theme.LocalSlyceContrast
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.util.PersianText

@Composable
fun GameScreen(
    engine: GameEngine,
    hud: HudSnapshot,
    highContrastEnabled: Boolean,
    onPauseClick: () -> Unit,
    onResumeClick: () -> Unit,
    onInstantRestartClick: () -> Unit,
    onExitToMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val contrast = LocalSlyceContrast.current

    val gameView = remember {
        SlyceGameView(context, engine)
    }

    gameView.setHighContrast(highContrastEnabled)

    DisposableEffect(lifecycleOwner, gameView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    engine.pauseGame()
                    gameView.stopLoop()
                }
                Lifecycle.Event.ON_RESUME -> {
                    gameView.startLoop()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            gameView.stopLoop()
        }
    }

    BackHandler {
        when (hud.phase) {
            GamePhase.PLAYING -> onPauseClick()
            GamePhase.PAUSED -> onResumeClick()
            GamePhase.DYING, GamePhase.GAME_OVER -> onExitToMenuClick()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(contrast.backgroundColor),
    ) {
        AndroidView(
            factory = { gameView },
            modifier = Modifier.fillMaxSize(),
        )

        // Minimal Persian RTL Gameplay HUD
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            // Top Right in RTL: امتیاز
            Column(
                horizontalAlignment = Alignment.Start,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = stringResource(R.string.hud_score),
                    style = MaterialTheme.typography.labelSmall,
                    color = contrast.secondaryText,
                )
                Text(
                    text = PersianText.formatScore(hud.score),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = PureWhite,
                    modifier = Modifier.testTag("hud_score_value"),
                )
            }

            // Top Center: کمبو + vibrant gold/cyan decay bar
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 4.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                val comboScale by animateFloatAsState(
                    targetValue = if (hud.combo >= 2) 1.08f else 0.9f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                    label = "comboScale",
                )
                if (hud.combo >= 2) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.scale(comboScale),
                    ) {
                        Text(
                            text = PersianText.comboLabel(hud.combo),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = contrast.accentGold,
                            modifier = Modifier.testTag("hud_combo_value"),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(72.dp)
                                .height(3.dp)
                                .background(Color(0xFF2D2940)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(hud.comboProgress.coerceIn(0f, 1f))
                                    .background(if (hud.combo >= 3) contrast.accentGold else contrast.accentCyan),
                            )
                        }
                    }
                }
            }

            // Top Left in RTL: رکورد + Pause button
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(R.string.hud_best),
                        style = MaterialTheme.typography.labelSmall,
                        color = contrast.secondaryText,
                    )
                    Text(
                        text = PersianText.formatScore(hud.bestScore),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = contrast.accentGold,
                        modifier = Modifier.testTag("hud_best_value"),
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                if (hud.phase == GamePhase.PLAYING) {
                    IconButton(
                        onClick = onPauseClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .testTag("pause_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = stringResource(R.string.cd_pause_button),
                            tint = PureWhite,
                        )
                    }
                }
            }
        }

        // First-5-second onboarding hint
        AnimatedVisibility(
            visible = hud.showHint && hud.phase == GamePhase.PLAYING,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 28.dp),
        ) {
            Surface(
                color = contrast.cardBackground.copy(alpha = 0.92f),
                shape = CutCornerShape(8.dp),
                border = BorderStroke(1.dp, contrast.accentCyan.copy(alpha = 0.65f)),
            ) {
                Text(
                    text = stringResource(R.string.hud_hint_first_slice),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = PureWhite,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }

        AnimatedVisibility(
            visible = hud.phase == GamePhase.PAUSED,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            PauseOverlay(
                onResume = onResumeClick,
                onRestart = {
                    gameView.resetTouchState()
                    onInstantRestartClick()
                },
                onExit = onExitToMenuClick,
            )
        }

        AnimatedVisibility(
            visible = hud.phase == GamePhase.GAME_OVER,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut(),
        ) {
            GameOverOverlay(
                hud = hud,
                onRetry = {
                    gameView.resetTouchState()
                    onInstantRestartClick()
                },
                onBackToMenu = onExitToMenuClick,
            )
        }
    }
}

@Composable
private fun PauseOverlay(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onExit: () -> Unit,
) {
    val contrast = LocalSlyceContrast.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD90D0C14))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 380.dp),
            color = contrast.cardBackground,
            shape = CutCornerShape(topStart = 16.dp, bottomEnd = 16.dp),
            border = BorderStroke(1.5.dp, contrast.accentPrimary),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = stringResource(R.string.pause_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = PureWhite,
                )
                HorizontalDivider(color = contrast.borderColor)
                Spacer(modifier = Modifier.height(2.dp))
                SlycePrimaryButton(
                    text = stringResource(R.string.pause_resume),
                    testTag = "resume_button",
                    onClick = onResume,
                )
                SlyceOutlinedButton(
                    text = stringResource(R.string.pause_restart),
                    testTag = "pause_restart_button",
                    onClick = onRestart,
                    borderColor = contrast.accentMint,
                )
                SlyceOutlinedButton(
                    text = stringResource(R.string.pause_exit),
                    testTag = "pause_exit_button",
                    onClick = onExit,
                    borderColor = contrast.borderColor,
                )
            }
        }
    }
}

@Composable
private fun GameOverOverlay(
    hud: HudSnapshot,
    onRetry: () -> Unit,
    onBackToMenu: () -> Unit,
) {
    val contrast = LocalSlyceContrast.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE60D0C14))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(
                text = stringResource(R.string.game_over_title),
                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = contrast.accentDanger,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("game_over_title"),
            )

            if (hud.isNewRecord) {
                Surface(
                    color = contrast.accentGold,
                    shape = CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.game_over_new_record),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = PureBlack,
                        modifier = Modifier
                            .padding(horizontal = 18.dp, vertical = 6.dp)
                            .testTag("new_record_badge"),
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = contrast.cardBackground,
                shape = CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp),
                border = BorderStroke(1.5.dp, contrast.accentGold.copy(alpha = 0.75f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    StatRow(
                        label = stringResource(R.string.game_over_score),
                        value = PersianText.formatScore(hud.score),
                        valueColor = PureWhite,
                        highlight = true,
                    )
                    HorizontalDivider(color = contrast.borderColor)
                    StatRow(
                        label = stringResource(R.string.game_over_best_score),
                        value = PersianText.formatScore(hud.bestScore),
                        valueColor = contrast.accentGold,
                        highlight = false,
                    )
                    HorizontalDivider(color = contrast.borderColor)
                    StatRow(
                        label = stringResource(R.string.game_over_max_combo),
                        value = "×${PersianText.toPersianDigits(hud.maxCombo)}",
                        valueColor = contrast.accentCyan,
                        highlight = false,
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            SlycePrimaryButton(
                text = stringResource(R.string.game_over_retry),
                testTag = "retry_button",
                onClick = onRetry,
            )

            SlyceOutlinedButton(
                text = stringResource(R.string.game_over_menu),
                testTag = "game_over_menu_button",
                onClick = onBackToMenu,
                borderColor = contrast.borderColor,
            )
        }
    }
}

@Composable
private fun StatRow(
    label: String,
    value: String,
    valueColor: Color,
    highlight: Boolean,
) {
    val contrast = LocalSlyceContrast.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = if (highlight) PureWhite else contrast.secondaryText,
        )
        Text(
            text = value,
            style = if (highlight) {
                MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold)
            } else {
                MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            },
            color = valueColor,
        )
    }
}
