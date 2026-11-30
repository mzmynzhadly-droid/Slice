package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PlayerProgress
import com.example.ui.components.SlyceFruitEmblem
import com.example.ui.components.SlyceLogoMark
import com.example.ui.components.SlyceOutlinedButton
import com.example.ui.components.SlycePrimaryButton
import com.example.ui.theme.BladeCyan
import com.example.ui.theme.CitrusGold
import com.example.ui.theme.KiwiGreen
import com.example.ui.theme.LocalSlyceContrast
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TangerineOrange
import com.example.ui.theme.WatermelonRed
import com.example.util.PersianText

@Composable
fun MenuScreen(
    progress: PlayerProgress,
    onPlayClick: () -> Unit,
    onRecordsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contrast = LocalSlyceContrast.current
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val infiniteTransition = rememberInfiniteTransition(label = "menuAmbient")
    val ambientAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ambientAngle",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(contrast.backgroundColor)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        // Vibrant colorful rotating fruit-slice rings in backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.34f
            val r = minOf(size.width, size.height) * 0.42f
            val ringAlpha = if (contrast.highContrast) 0.24f else 0.16f

            rotate(degrees = ambientAngle, pivot = Offset(cx, cy)) {
                drawArc(
                    color = WatermelonRed.copy(alpha = ringAlpha),
                    startAngle = 0f,
                    sweepAngle = 82f,
                    useCenter = false,
                    topLeft = Offset(cx - r, cy - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 3.dp.toPx()),
                )
                drawArc(
                    color = KiwiGreen.copy(alpha = ringAlpha),
                    startAngle = 120f,
                    sweepAngle = 82f,
                    useCenter = false,
                    topLeft = Offset(cx - r, cy - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 3.dp.toPx()),
                )
                drawArc(
                    color = CitrusGold.copy(alpha = ringAlpha),
                    startAngle = 240f,
                    sweepAngle = 82f,
                    useCenter = false,
                    topLeft = Offset(cx - r, cy - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 3.dp.toPx()),
                )
            }

            rotate(degrees = -ambientAngle * 0.65f, pivot = Offset(cx, cy)) {
                val innerR = r * 0.72f
                drawCircle(
                    color = BladeCyan.copy(alpha = ringAlpha * 0.85f),
                    radius = innerR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.4.dp.toPx()),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 440.dp)
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(320)) + slideInVertically(tween(340)) { -it / 6 },
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SlyceFruitEmblem(modifier = Modifier.size(74.dp))
                    SlyceLogoMark()
                    Text(
                        text = stringResource(R.string.subtitle_endless_slicing),
                        style = MaterialTheme.typography.titleMedium,
                        color = contrast.secondaryText,
                    )
                }
            }

            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(380)) + slideInVertically(tween(380)) { it / 5 },
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    SlycePrimaryButton(
                        text = stringResource(R.string.menu_play),
                        testTag = "menu_play_button",
                        onClick = onPlayClick,
                    )

                    SlyceOutlinedButton(
                        text = stringResource(R.string.menu_records),
                        testTag = "menu_records_button",
                        onClick = onRecordsClick,
                        borderColor = if (contrast.highContrast) PureWhite else KiwiGreen.copy(alpha = 0.75f),
                    )

                    SlyceOutlinedButton(
                        text = stringResource(R.string.menu_settings),
                        testTag = "menu_settings_button",
                        onClick = onSettingsClick,
                        borderColor = if (contrast.highContrast) PureWhite else BladeCyan.copy(alpha = 0.75f),
                    )
                }
            }

            if (progress.bestScore > 0) {
                Surface(
                    shape = CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp),
                    color = contrast.cardBackground,
                    border = BorderStroke(1.2.dp, CitrusGold.copy(alpha = 0.65f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.game_over_best_score),
                            style = MaterialTheme.typography.bodyMedium,
                            color = contrast.secondaryText,
                        )
                        Text(
                            text = PersianText.formatScore(progress.bestScore),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = CitrusGold,
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(36.dp))
            }
        }
    }
}
