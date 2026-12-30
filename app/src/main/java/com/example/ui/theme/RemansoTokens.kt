package com.example.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.ThemeMode

/**
 * 3-tier executable design tokens for Remanso:
 * Primitives -> Semantic -> Component rhythm & physics.
 * Enforces zero-alarm-red, low-blue night protection, and damped harmonic springs.
 */
object RemansoTokens {
    // Spacing grid (8dp rhythm with subtle 4dp micro-steps)
    object Space {
        val xxs: Dp = 4.dp
        val xs: Dp = 8.dp
        val sm: Dp = 12.dp
        val md: Dp = 16.dp
        val lg: Dp = 20.dp
        val xl: Dp = 24.dp
        val xxl: Dp = 32.dp
    }

    // Corner radii
    object Radius {
        val sm: Dp = 12.dp
        val md: Dp = 16.dp
        val lg: Dp = 20.dp
        val xl: Dp = 24.dp
        val pill: Dp = 999.dp
    }

    // Component sizing & optical strokes
    object Size {
        val minTouch: Dp = 48.dp
        val maxContentWidth: Dp = 680.dp
        val iconStroke: Dp = 1.6.dp
        val chartHeight: Dp = 168.dp
    }

    // Damped harmonic springs (replaces abrupt linear transitions)
    fun <T> calmSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessLow
    )

    fun <T> spatialSpring() = spring<T>(
        dampingRatio = 0.82f,
        stiffness = 280f
    )

    /**
     * Resolves BackdropStyle.AUTO cleanly according to the phone's local hour
     * without bright blue daytime glare or clock-watching pressure.
     */
    fun resolveBackdropForHour(
        style: com.example.data.BackdropStyle,
        hourOfDay: Int
    ): com.example.data.BackdropStyle {
        if (style != com.example.data.BackdropStyle.AUTO) return style
        return when (hourOfDay) {
            in 6..10 -> com.example.data.BackdropStyle.AMANECER
            in 11..16 -> com.example.data.BackdropStyle.CALMA
            in 17..18 -> com.example.data.BackdropStyle.ATARDECER
            in 19..22 -> com.example.data.BackdropStyle.NOCTURNO
            else -> com.example.data.BackdropStyle.MADRUGADA
        }
    }

    /**
     * Calm, human-readable atmospheric phase label for the discreet panel.
     */
    fun circadianPhaseLabel(hourOfDay: Int): String = when (hourOfDay) {
        in 6..10 -> "Mañana serena · luz suave"
        in 11..16 -> "Tarde en calma · interior"
        in 17..18 -> "Atardecer ámbar · transición"
        in 19..22 -> "Anochecer · filtro suave"
        else -> "Madrugada · vela tenue"
    }

    /**
     * Mesopic circadian tint overlay protecting endogenous melatonin (DLMO) after dusk.
     * Increases warm low-blue veil softly between 17:00 (golden dusk) and 05:59.
     */
    fun circadianOverlayColor(hourOfDay: Int, batterySaver: Boolean): Color {
        if (batterySaver) return Color.Transparent
        return when (hourOfDay) {
            in 22..23, in 0..4 -> Color(0x261A0E06) // warm low-blue night attenuation
            21, 5 -> Color(0x181C1108)
            19, 20 -> Color(0x121B1209)
            17, 18 -> Color(0x142A1809) // gentle golden-hour dusk transition
            in 6..8 -> Color(0x0E221A10) // soft dawn warmth without glare
            else -> Color.Transparent
        }
    }

    /**
     * Adaptive visual entropy scalar: respects OS reduced-motion & user toggle,
     * and softens drift gently when feeling heavy, tense, or late at night.
     */
    fun adaptiveMotionScale(
        moodQuadrant: String,
        hourOfDay: Int,
        batterySaver: Boolean,
        ambientMotionEnabled: Boolean = true,
        systemReducedMotion: Boolean = false
    ): Float {
        if (batterySaver || !ambientMotionEnabled || systemReducedMotion) return 0f
        val isLateNight = hourOfDay >= 23 || hourOfDay <= 4
        val isHighNeedCalm = moodQuadrant == "pesado" || moodQuadrant == "inquieto"
        return when {
            isLateNight && isHighNeedCalm -> 0.42f
            isLateNight || isHighNeedCalm -> 0.58f
            else -> 0.92f
        }
    }

    /**
     * Resolves whether the app should render the warm daylight paper theme.
     * Battery saver (OLED black) always stays dark to conserve screen power.
     * When [ambientLightLux] is enabled and reports a dim room (< 15 lx), AUTO stays dark.
     */
    fun resolveIsLightTheme(
        themeMode: ThemeMode,
        hourOfDay: Int,
        batterySaver: Boolean,
        ambientLightLux: Float = -1f
    ): Boolean {
        if (batterySaver) return false
        return when (themeMode) {
            ThemeMode.DARK -> false
            ThemeMode.LIGHT -> true
            ThemeMode.AUTO -> {
                if (ambientLightLux in 0f..14.99f) false
                else hourOfDay in 7..18
            }
        }
    }

    /**
     * Gentle candlelit typography temperature: shifts cream ink slightly warmer after 21:00
     * in dark mode, or keeps deep warm espresso ink in daylight paper mode.
     */
    fun circadianInkColor(hourOfDay: Int, isLight: Boolean = RemansoPaletteState.isLight): Color {
        if (isLight) return WarmPaperPalette.creamText
        return when (hourOfDay) {
            in 22..23, in 0..4 -> Color(0xFFEDE2D1)
            21, 5 -> Color(0xFFEFE8DD)
            else -> NightPalette.creamText
        }
    }

    fun circadianLineHeightSp(hourOfDay: Int): Float = when (hourOfDay) {
        in 22..23, in 0..4 -> 27.0f
        else -> 25.5f
    }
}

/**
 * Centralized zero-shame microcopy contract.
 * Prohibits guilt counters, failure labels, or alarmist clinical jargon.
 */
object RemansoCopy {
    val forbiddenTerms = listOf("racha perdida", "atrasado", "fallaste", "0 días", "fracaso", "el depresivo")

    const val APP_TITLE = "Remanso"
    const val INPUT_PLACEHOLDER = "Escribe sin prisa…"
    const val QUADRANT_PROMPT = "¿Cómo se siente el cuerpo hoy? (sin números)"
    const val WIDGET_DEFAULT = "Un gesto pequeño basta por hoy."
    const val OFFLINE_SAVED_LABEL = "Guardado en tu teléfono (sin conexión)"
    const val CLINICAL_DISCLAIMER = "Herramienta orientativa personal. No constituye un diagnóstico médico."
    const val AUDIO_SILENCE_NOTE = "Silencio por defecto · puedes elegir un audio real o abrir YouTube Music."
}
