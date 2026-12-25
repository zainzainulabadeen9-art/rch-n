package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorBorderMuted = androidx.compose.ui.graphics.Color(0xFF3A1F69)

private val CasinoDarkColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = DeepObsidian,
    primaryContainer = GoldDim,
    onPrimaryContainer = GoldBright,
    secondary = EmeraldDeposit,
    onSecondary = DeepObsidian,
    secondaryContainer = EmeraldDark,
    onSecondaryContainer = TextPrimary,
    tertiary = AmethystRibbon,
    onTertiary = TextPrimary,
    tertiaryContainer = AmethystDark,
    onTertiaryContainer = TextPrimary,
    background = MidnightPurple,
    onBackground = TextPrimary,
    surface = RoyalPlum,
    onSurface = TextPrimary,
    surfaceVariant = CardViolet,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = DeepObsidian,
    surfaceContainerLow = MidnightPurple,
    surfaceContainer = RoyalPlum,
    surfaceContainerHigh = CardViolet,
    surfaceContainerHighest = ElevatedPlum,
    outline = SurfaceBorder,
    outlineVariant = ColorBorderMuted,
    error = CrimsonCrash,
    onError = TextPrimary,
    errorContainer = CrimsonRibbonDark,
    onErrorContainer = TextPrimary
)

val CasinoShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RealCasinoHubTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CasinoDarkColorScheme,
        typography = AppTypography,
        shapes = CasinoShapes,
        content = content
    )
}
