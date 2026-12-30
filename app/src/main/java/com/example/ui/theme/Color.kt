package com.example.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

data class RemansoPalette(
    val isLight: Boolean,
    val midnightDeep: Color,
    val midnightCanvas: Color,
    val midnightSurface: Color,
    val midnightSurfaceHigh: Color,
    val midnightGlass: Color,
    val midnightGlassStrong: Color,
    val midnightBorder: Color,
    val subtleOutline: Color,
    val sagePrimary: Color,
    val sageBright: Color,
    val sageContainer: Color,
    val sageOnContainer: Color,
    val amberAccent: Color,
    val amberSoft: Color,
    val amberContainer: Color,
    val amberOnContainer: Color,
    val warmCare: Color,
    val warmCareContainer: Color,
    val creamText: Color,
    val mistText: Color,
    val dimMistText: Color,
    val quadrantInquieto: Color,
    val quadrantPesado: Color,
    val rimDawn: Color,
    val rimDusk: Color,
    val rimLateNight: Color
)

// Core night palette: midnight blue, soft sage, warm amber — zero alarm reds
val NightPalette = RemansoPalette(
    isLight = false,
    midnightDeep = Color(0xFF0B1524),
    midnightCanvas = Color(0xFF0E1A2B),
    midnightSurface = Color(0xFF132238),
    midnightSurfaceHigh = Color(0xFF1B2F4B),
    midnightGlass = Color(0xCC111F33),
    midnightGlassStrong = Color(0xE80F1D30),
    midnightBorder = Color(0x338AB8A0),
    subtleOutline = Color(0x2E9BAEC4),
    sagePrimary = Color(0xFF8AB8A0),
    sageBright = Color(0xFFA8D0BB),
    sageContainer = Color(0xFF1D3A34),
    sageOnContainer = Color(0xFFD8EDE2),
    amberAccent = Color(0xFFE2B06B),
    amberSoft = Color(0xFFF0C98E),
    amberContainer = Color(0xFF3C2D1A),
    amberOnContainer = Color(0xFFF9E8CD),
    warmCare = Color(0xFFC9947A),
    warmCareContainer = Color(0xFF362421),
    creamText = Color(0xFFEEF2F6),
    mistText = Color(0xFFA5B6C9),
    dimMistText = Color(0xFF75879C),
    quadrantInquieto = Color(0xFFD2A27A),
    quadrantPesado = Color(0xFF7B95B2),
    rimDawn = Color(0xFFD5A978),
    rimDusk = Color(0xFFC5939B),
    rimLateNight = Color(0xFFB38F65)
)

// Warm editorial daylight paper palette: soft linen, deep warm ink, forest sage & burnished amber
val WarmPaperPalette = RemansoPalette(
    isLight = true,
    midnightDeep = Color(0xFFF2ECE0),
    midnightCanvas = Color(0xFFF7F2E8),
    midnightSurface = Color(0xFFECE5D6),
    midnightSurfaceHigh = Color(0xFFE1D8C6),
    midnightGlass = Color(0xDCF7F2E8),
    midnightGlassStrong = Color(0xF2F2ECE0),
    midnightBorder = Color(0x40346B56),
    subtleOutline = Color(0x333C423D),
    sagePrimary = Color(0xFF2F6550),
    sageBright = Color(0xFF224D3C),
    sageContainer = Color(0xFFD3E3D9),
    sageOnContainer = Color(0xFF153428),
    amberAccent = Color(0xFF945D1E),
    amberSoft = Color(0xFFAC702A),
    amberContainer = Color(0xFFEDDEC3),
    amberOnContainer = Color(0xFF3E2408),
    warmCare = Color(0xFF9B533D),
    warmCareContainer = Color(0xFFEEDAD1),
    creamText = Color(0xFF1F2421),
    mistText = Color(0xFF47504A),
    dimMistText = Color(0xFF626B64),
    quadrantInquieto = Color(0xFF9A5C30),
    quadrantPesado = Color(0xFF426280),
    rimDawn = Color(0xFFB07A45),
    rimDusk = Color(0xFF9E6671),
    rimLateNight = Color(0xFF8C6842)
)

/**
 * Reactive Compose-backed palette holder so switching between Night and Warm Paper
 * smoothly updates all screens, charts, sheets, and dialogs immediately.
 */
object RemansoPaletteState {
    var current by mutableStateOf(NightPalette)
        private set

    val isLight: Boolean get() = current.isLight

    fun setLight(light: Boolean) {
        val next = if (light) WarmPaperPalette else NightPalette
        if (current !== next) {
            current = next
        }
    }
}

val MidnightDeep: Color get() = RemansoPaletteState.current.midnightDeep
val MidnightCanvas: Color get() = RemansoPaletteState.current.midnightCanvas
val MidnightSurface: Color get() = RemansoPaletteState.current.midnightSurface
val MidnightSurfaceHigh: Color get() = RemansoPaletteState.current.midnightSurfaceHigh
val MidnightGlass: Color get() = RemansoPaletteState.current.midnightGlass
val MidnightGlassStrong: Color get() = RemansoPaletteState.current.midnightGlassStrong
val MidnightBorder: Color get() = RemansoPaletteState.current.midnightBorder
val SubtleOutline: Color get() = RemansoPaletteState.current.subtleOutline

val SagePrimary: Color get() = RemansoPaletteState.current.sagePrimary
val SageBright: Color get() = RemansoPaletteState.current.sageBright
val SageContainer: Color get() = RemansoPaletteState.current.sageContainer
val SageOnContainer: Color get() = RemansoPaletteState.current.sageOnContainer

val AmberAccent: Color get() = RemansoPaletteState.current.amberAccent
val AmberSoft: Color get() = RemansoPaletteState.current.amberSoft
val AmberContainer: Color get() = RemansoPaletteState.current.amberContainer
val AmberOnContainer: Color get() = RemansoPaletteState.current.amberOnContainer

// Gentle warm terracotta for subtle care/safety accents (never harsh red)
val WarmCare: Color get() = RemansoPaletteState.current.warmCare
val WarmCareContainer: Color get() = RemansoPaletteState.current.warmCareContainer

val CreamText: Color get() = RemansoPaletteState.current.creamText
val MistText: Color get() = RemansoPaletteState.current.mistText
val DimMistText: Color get() = RemansoPaletteState.current.dimMistText

val OledBlackNight = Color(0xFF050A12)

// Semantic mood compass accents (muted watercolor tones)
val QuadrantInquieto: Color get() = RemansoPaletteState.current.quadrantInquieto
val QuadrantPesado: Color get() = RemansoPaletteState.current.quadrantPesado

// Subtle composer rim accents synchronized with the circadian horizon
val RimDawn: Color get() = RemansoPaletteState.current.rimDawn
val RimDusk: Color get() = RemansoPaletteState.current.rimDusk
val RimLateNight: Color get() = RemansoPaletteState.current.rimLateNight

// Candlelit penumbra overlay tokens (always dark, zero harsh blue light)
val PenumbraBase = Color(0xF5070504)
val PenumbraOuterCore = Color(0xFF8B5D2E)
val PenumbraOuterEdge = Color(0xFF3A2411)
val PenumbraInnerEdge = Color(0xFF5A3B1B)
val CandleInkPrimary = Color(0xFFEDE2D1)
val CandleInkMuted = Color(0xFFCBBBA4)
