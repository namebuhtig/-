package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TerminalDarkColorScheme = darkColorScheme(
    primary = LiquidityEmerald,
    onPrimary = TerminalObsidian,
    primaryContainer = LiquidityEmeraldDim,
    onPrimaryContainer = LiquidityEmerald,
    secondary = GlacierCyan,
    onSecondary = TerminalObsidian,
    secondaryContainer = GlacierCyanDim,
    onSecondaryContainer = GlacierCyan,
    tertiary = MacroViolet,
    onTertiary = TerminalObsidian,
    tertiaryContainer = MacroVioletDim,
    onTertiaryContainer = MacroViolet,
    background = TerminalObsidian,
    onBackground = TextPrimary,
    surface = TerminalSurface,
    onSurface = TextPrimary,
    surfaceVariant = TerminalSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = TerminalBorder,
    outlineVariant = TerminalSurfaceBright,
    error = CoralStress,
    onError = TerminalObsidian,
    errorContainer = CoralStressDim,
    onErrorContainer = CoralStress
)

private val TerminalShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun LiquidityPulseTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TerminalDarkColorScheme,
        typography = Typography,
        shapes = TerminalShapes,
        content = content
    )
}
