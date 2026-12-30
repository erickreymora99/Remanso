package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private fun nightColorScheme() = darkColorScheme(
    primary = NightPalette.sagePrimary,
    onPrimary = NightPalette.midnightDeep,
    primaryContainer = NightPalette.sageContainer,
    onPrimaryContainer = NightPalette.sageOnContainer,
    secondary = NightPalette.amberAccent,
    onSecondary = NightPalette.midnightDeep,
    secondaryContainer = NightPalette.amberContainer,
    onSecondaryContainer = NightPalette.amberOnContainer,
    tertiary = NightPalette.warmCare,
    onTertiary = NightPalette.midnightDeep,
    tertiaryContainer = NightPalette.warmCareContainer,
    onTertiaryContainer = NightPalette.creamText,
    background = NightPalette.midnightDeep,
    onBackground = NightPalette.creamText,
    surface = NightPalette.midnightSurface,
    onSurface = NightPalette.creamText,
    surfaceVariant = NightPalette.midnightSurfaceHigh,
    onSurfaceVariant = NightPalette.mistText,
    outline = NightPalette.subtleOutline,
    outlineVariant = NightPalette.midnightBorder,
    error = NightPalette.warmCare,
    onError = NightPalette.midnightDeep,
    errorContainer = NightPalette.warmCareContainer,
    onErrorContainer = NightPalette.creamText
)

private fun warmPaperColorScheme() = lightColorScheme(
    primary = WarmPaperPalette.sagePrimary,
    onPrimary = WarmPaperPalette.midnightCanvas,
    primaryContainer = WarmPaperPalette.sageContainer,
    onPrimaryContainer = WarmPaperPalette.sageOnContainer,
    secondary = WarmPaperPalette.amberAccent,
    onSecondary = WarmPaperPalette.midnightCanvas,
    secondaryContainer = WarmPaperPalette.amberContainer,
    onSecondaryContainer = WarmPaperPalette.amberOnContainer,
    tertiary = WarmPaperPalette.warmCare,
    onTertiary = WarmPaperPalette.midnightCanvas,
    tertiaryContainer = WarmPaperPalette.warmCareContainer,
    onTertiaryContainer = WarmPaperPalette.creamText,
    background = WarmPaperPalette.midnightDeep,
    onBackground = WarmPaperPalette.creamText,
    surface = WarmPaperPalette.midnightSurface,
    onSurface = WarmPaperPalette.creamText,
    surfaceVariant = WarmPaperPalette.midnightSurfaceHigh,
    onSurfaceVariant = WarmPaperPalette.mistText,
    outline = WarmPaperPalette.subtleOutline,
    outlineVariant = WarmPaperPalette.midnightBorder,
    error = WarmPaperPalette.warmCare,
    onError = WarmPaperPalette.midnightCanvas,
    errorContainer = WarmPaperPalette.warmCareContainer,
    onErrorContainer = WarmPaperPalette.creamText
)

val RemansoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun RemansoTheme(
    lightTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    RemansoPaletteState.setLight(lightTheme)
    MaterialTheme(
        colorScheme = if (lightTheme) warmPaperColorScheme() else nightColorScheme(),
        typography = RemansoTypography,
        shapes = RemansoShapes,
        content = content
    )
}
