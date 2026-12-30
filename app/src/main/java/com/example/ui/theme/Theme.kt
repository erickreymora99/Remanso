package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val RemansoColorScheme = darkColorScheme(
    primary = SagePrimary,
    onPrimary = MidnightDeep,
    primaryContainer = SageContainer,
    onPrimaryContainer = SageOnContainer,
    secondary = AmberAccent,
    onSecondary = MidnightDeep,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = AmberOnContainer,
    tertiary = WarmCare,
    onTertiary = MidnightDeep,
    tertiaryContainer = WarmCareContainer,
    onTertiaryContainer = CreamText,
    background = MidnightDeep,
    onBackground = CreamText,
    surface = MidnightSurface,
    onSurface = CreamText,
    surfaceVariant = MidnightSurfaceHigh,
    onSurfaceVariant = MistText,
    outline = SubtleOutline,
    outlineVariant = MidnightBorder,
    error = WarmCare,
    onError = MidnightDeep,
    errorContainer = WarmCareContainer,
    onErrorContainer = CreamText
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
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RemansoColorScheme,
        typography = RemansoTypography,
        shapes = RemansoShapes,
        content = content
    )
}
