package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val GlyphPulseColorScheme = darkColorScheme(
    primary = PhosphorGreen,
    onPrimary = OnPhosphorGreen,
    primaryContainer = PhosphorGreenContainer,
    onPrimaryContainer = OnPhosphorContainer,
    secondary = TerminalCyan,
    onSecondary = OnTerminalCyan,
    secondaryContainer = TerminalCyanContainer,
    onSecondaryContainer = OnTerminalCyanContainer,
    tertiary = CrtAmber,
    onTertiary = OnCrtAmber,
    tertiaryContainer = CrtAmberContainer,
    onTertiaryContainer = OnCrtAmberContainer,
    background = ObsidianVoid,
    onBackground = TerminalTextPrimary,
    surface = TerminalSurface,
    onSurface = TerminalTextPrimary,
    surfaceVariant = TerminalSurfaceHigh,
    onSurfaceVariant = TerminalTextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = TerminalSurface,
    surfaceContainer = TerminalSurfaceHigh,
    surfaceContainerHigh = TerminalSurfaceHighest,
    surfaceContainerHighest = TerminalSurfaceHighest,
    outline = TerminalOutline,
    outlineVariant = TerminalOutlineSubtle,
    error = TerminalError,
    onError = OnTerminalError,
    errorContainer = TerminalErrorContainer,
    onErrorContainer = TerminalTextPrimary
)

private val GlyphPulseShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun GlyphPulseTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GlyphPulseColorScheme,
        typography = Typography,
        shapes = GlyphPulseShapes,
        content = content
    )
}

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    GlyphPulseTheme(content = content)
}
