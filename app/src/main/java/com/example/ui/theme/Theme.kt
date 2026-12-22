package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val StudioDarkColorScheme = darkColorScheme(
    primary = DarkStudioPalette.acc,
    secondary = DarkStudioPalette.acc2,
    tertiary = CinAccent,
    background = DarkStudioPalette.bg,
    surface = DarkStudioPalette.cardSolid,
    surfaceVariant = DarkStudioPalette.panel,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = DarkStudioPalette.txt,
    onSurface = DarkStudioPalette.txt,
    onSurfaceVariant = DarkStudioPalette.mut,
    outline = DarkStudioPalette.line,
    outlineVariant = DarkStudioPalette.line2,
    error = DarkStudioPalette.danger,
)

private val StudioLightColorScheme = lightColorScheme(
    primary = LightStudioPalette.acc,
    secondary = LightStudioPalette.acc2,
    tertiary = Color(0xFF0EA5E9),
    background = LightStudioPalette.bg,
    surface = LightStudioPalette.cardSolid,
    surfaceVariant = LightStudioPalette.hmDeep,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = LightStudioPalette.txt,
    onSurface = LightStudioPalette.txt,
    onSurfaceVariant = LightStudioPalette.mut,
    outline = LightStudioPalette.line,
    outlineVariant = LightStudioPalette.line2,
    error = LightStudioPalette.danger,
)

@Composable
fun CineAiStudioTheme(
    isLight: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = if (isLight) LightStudioPalette else DarkStudioPalette
    val colorScheme = if (isLight) StudioLightColorScheme else StudioDarkColorScheme

    CompositionLocalProvider(LocalStudioPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
