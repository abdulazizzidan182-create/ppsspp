package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalPpssppTheme = staticCompositionLocalOf { PpssppThemePreset.CLASSIC_BLUE }

val PpssppShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun PpssppHubTheme(
    preset: PpssppThemePreset = PpssppThemePreset.CLASSIC_BLUE,
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = preset.accent,
        onPrimary = Color(0xFF06162A),
        primaryContainer = preset.accentContainer,
        onPrimaryContainer = TextPrimary,
        secondary = preset.goldHighlight,
        onSecondary = Color(0xFF1F1600),
        secondaryContainer = Color(0x33FFFFFF),
        onSecondaryContainer = TextPrimary,
        tertiary = preset.wavePrimary,
        background = preset.bgTop,
        onBackground = TextPrimary,
        surface = preset.bgMid,
        onSurface = TextPrimary,
        surfaceVariant = Color(0x24FFFFFF),
        onSurfaceVariant = TextSecondary,
        outline = GlassBorder,
        outlineVariant = Color(0x1FFFFFFF),
        error = StatusBad,
        onError = Color.White
    )

    CompositionLocalProvider(LocalPpssppTheme provides preset) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PpssppTypography,
            shapes = PpssppShapes,
            content = content
        )
    }
}
