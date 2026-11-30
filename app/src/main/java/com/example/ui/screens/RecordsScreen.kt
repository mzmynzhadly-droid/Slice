package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PlayerProgress
import com.example.ui.components.SlyceOutlinedButton
import com.example.ui.theme.LocalSlyceContrast
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.util.PersianText

@Composable
fun RecordsScreen(
    progress: PlayerProgress,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contrast = LocalSlyceContrast.current
    BackHandler(onBack = onBack)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(contrast.backgroundColor)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 500.dp)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .testTag("records_top_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back_button),
                        tint = PureWhite,
                    )
                }
                Text(
                    text = stringResource(R.string.records_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhite,
                )
                Spacer(modifier = Modifier.size(48.dp))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (progress.gamesPlayed == 0) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = contrast.cardBackground,
                        shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
                        border = BorderStroke(1.dp, contrast.borderColor),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EmojiEvents,
                                contentDescription = null,
                                tint = contrast.accentGold,
                                modifier = Modifier.size(42.dp),
                            )
                            Text(
                                text = stringResource(R.string.records_empty),
                                style = MaterialTheme.typography.bodyLarge,
                                color = contrast.secondaryText,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else {
                    RecordMetricCard(
                        title = stringResource(R.string.records_best_score),
                        value = PersianText.formatScore(progress.bestScore),
                        accentColor = contrast.accentGold,
                        featured = true,
                    )
                    RecordMetricCard(
                        title = stringResource(R.string.records_max_combo),
                        value = "×${PersianText.toPersianDigits(progress.maxCombo)}",
                        accentColor = contrast.accentCyan,
                        featured = false,
                    )
                    RecordMetricCard(
                        title = stringResource(R.string.records_total_slices),
                        value = PersianText.formatScore(progress.totalSlices),
                        accentColor = contrast.accentMint,
                        featured = false,
                    )
                    RecordMetricCard(
                        title = stringResource(R.string.records_perfect_slices),
                        value = PersianText.formatScore(progress.perfectSlices),
                        accentColor = contrast.accentPrimary,
                        featured = false,
                    )
                    RecordMetricCard(
                        title = stringResource(R.string.records_games_played),
                        value = PersianText.formatScore(progress.gamesPlayed),
                        accentColor = PureWhite,
                        featured = false,
                    )
                }
            }

            SlyceOutlinedButton(
                text = stringResource(R.string.action_back),
                testTag = "records_back_button",
                onClick = onBack,
            )
        }
    }
}

@Composable
private fun RecordMetricCard(
    title: String,
    value: String,
    accentColor: Color,
    featured: Boolean,
) {
    val contrast = LocalSlyceContrast.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (featured) accentColor else contrast.cardBackground,
        shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
        border = BorderStroke(if (featured) 2.dp else 1.dp, if (featured) accentColor else contrast.borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = if (featured) 22.dp else 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = if (featured) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (featured) PureBlack else contrast.secondaryText,
            )
            Text(
                text = value,
                style = if (featured) {
                    MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold)
                } else {
                    MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                },
                color = if (featured) PureBlack else accentColor,
            )
        }
    }
}
