package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

data class SlyceContrastTokens(
    val highContrast: Boolean = false,
    val backgroundColor: Color = MidnightBg,
    val borderColor: Color = BorderLavender,
    val secondaryText: Color = MutedSlate,
    val cardBackground: Color = SurfacePlum,
    val elevatedBackground: Color = ElevatedPlum,
    val accentPrimary: Color = TangerineOrange,
    val accentGold: Color = CitrusGold,
    val accentMint: Color = KiwiGreen,
    val accentCyan: Color = BladeCyan,
    val accentDanger: Color = DangerCrimson,
)

val LocalSlyceContrast = staticCompositionLocalOf { SlyceContrastTokens() }

private val SlyceColorfulScheme = darkColorScheme(
    primary = TangerineOrange,
    onPrimary = PureBlack,
    primaryContainer = ElevatedPlum,
    onPrimaryContainer = PureWhite,
    secondary = KiwiGreen,
    onSecondary = PureBlack,
    secondaryContainer = SurfacePlum,
    onSecondaryContainer = PureWhite,
    tertiary = CitrusGold,
    onTertiary = PureBlack,
    background = MidnightBg,
    onBackground = PureWhite,
    surface = SurfacePlum,
    onSurface = PureWhite,
    surfaceVariant = ElevatedPlum,
    onSurfaceVariant = MutedSlate,
    outline = BorderLavender,
    outlineVariant = BorderLavender,
)

private val SlyceHighContrastColorScheme = darkColorScheme(
    primary = CitrusGold,
    onPrimary = PureBlack,
    primaryContainer = PureBlack,
    onPrimaryContainer = PureWhite,
    secondary = KiwiGreen,
    onSecondary = PureBlack,
    secondaryContainer = PureBlack,
    onSecondaryContainer = PureWhite,
    tertiary = BladeCyan,
    onTertiary = PureBlack,
    background = PureBlack,
    onBackground = PureWhite,
    surface = PureBlack,
    onSurface = PureWhite,
    surfaceVariant = PureBlack,
    onSurfaceVariant = PureWhite,
    outline = PureWhite,
    outlineVariant = PureWhite,
)

@Composable
fun SlyceTheme(
    highContrast: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (highContrast) SlyceHighContrastColorScheme else SlyceColorfulScheme
    val contrastTokens = if (highContrast) {
        SlyceContrastTokens(
            highContrast = true,
            backgroundColor = PureBlack,
            borderColor = PureWhite,
            secondaryText = PureWhite,
            cardBackground = PureBlack,
            elevatedBackground = PureBlack,
            accentPrimary = CitrusGold,
            accentGold = CitrusGold,
            accentMint = KiwiGreen,
            accentCyan = BladeCyan,
            accentDanger = DangerCrimson,
        )
    } else {
        SlyceContrastTokens(
            highContrast = false,
            backgroundColor = MidnightBg,
            borderColor = BorderLavender,
            secondaryText = MutedSlate,
            cardBackground = SurfacePlum,
            elevatedBackground = ElevatedPlum,
            accentPrimary = TangerineOrange,
            accentGold = CitrusGold,
            accentMint = KiwiGreen,
            accentCyan = BladeCyan,
            accentDanger = DangerCrimson,
        )
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalSlyceContrast provides contrastTokens,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SlyceTypography,
            content = content,
        )
    }
}
