package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BladeCyan
import com.example.ui.theme.CitrusGold
import com.example.ui.theme.LocalSlyceContrast
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WatermelonRed

/**
 * Colorful SLYCE wordmark with luminous katana slash motif.
 */
@Composable
fun SlyceLogoMark(
    modifier: Modifier = Modifier,
) {
    val contrast = LocalSlyceContrast.current
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "SLYCE",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 54.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 10.sp,
                    ),
                    color = PureWhite,
                    textAlign = TextAlign.Center,
                )
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(horizontal = 4.dp),
                ) {
                    val start = Offset(size.width * 0.03f, size.height * 0.65f)
                    val end = Offset(size.width * 0.97f, size.height * 0.35f)
                    drawLine(
                        color = contrast.backgroundColor,
                        start = start,
                        end = end,
                        strokeWidth = 5.5.dp.toPx(),
                        cap = StrokeCap.Butt,
                    )
                    drawLine(
                        color = BladeCyan,
                        start = Offset(0f, size.height * 0.67f),
                        end = Offset(size.width, size.height * 0.33f),
                        strokeWidth = 3.2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = PureWhite,
                        start = Offset(size.width * 0.04f, size.height * 0.66f),
                        end = Offset(size.width * 0.96f, size.height * 0.34f),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}

/**
 * Stylized sliced watermelon & citrus emblem for the menu hero.
 */
@Composable
fun SlyceFruitEmblem(
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val r = minOf(w, h) * 0.40f
        val cx = w * 0.5f
        val cy = h * 0.5f

        // Upper-left watermelon half
        drawArc(
            color = Color(0xFF168A3E),
            startAngle = 140f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(cx - r * 1.06f, cy - r * 1.06f),
            size = Size(r * 2f, r * 2f),
        )
        drawArc(
            color = WatermelonRed,
            startAngle = 140f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(cx - r * 0.88f, cy - r * 0.88f),
            size = Size(r * 1.64f, r * 1.64f),
        )

        // Lower-right citrus orange half
        drawArc(
            color = CitrusGold,
            startAngle = -40f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(cx - r * 0.92f, cy - r * 0.92f),
            size = Size(r * 2f, r * 2f),
        )
        drawArc(
            color = Color(0xFFFF7A2F),
            startAngle = -40f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(cx - r * 0.78f, cy - r * 0.78f),
            size = Size(r * 1.72f, r * 1.72f),
        )

        // Gleaming diagonal katana slash
        drawLine(
            color = PureWhite,
            start = Offset(cx - r * 1.05f, cy + r * 0.90f),
            end = Offset(cx + r * 1.05f, cy - r * 0.90f),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = BladeCyan,
            radius = 3.5.dp.toPx(),
            center = Offset(cx + r * 0.92f, cy - r * 0.78f),
            style = Stroke(width = 1.5.dp.toPx()),
        )
    }
}

@Composable
fun SlycePrimaryButton(
    text: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contrast = LocalSlyceContrast.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "primaryBtnScale",
    )

    Button(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = contrast.accentPrimary,
            contentColor = PureBlack,
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
        modifier = modifier
            .scale(scale)
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .height(58.dp)
            .testTag(testTag),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            maxLines = 1,
        )
    }
}

@Composable
fun SlyceOutlinedButton(
    text: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
) {
    val contrast = LocalSlyceContrast.current
    val resolvedBorder = borderColor ?: contrast.borderColor
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "outlinedBtnScale",
    )

    OutlinedButton(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
        border = BorderStroke(1.5.dp, resolvedBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = contrast.cardBackground,
            contentColor = PureWhite,
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
        modifier = modifier
            .scale(scale)
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .height(54.dp)
            .testTag(testTag),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
    }
}
