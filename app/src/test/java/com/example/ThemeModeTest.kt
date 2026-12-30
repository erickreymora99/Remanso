package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.data.ThemeMode
import com.example.ui.theme.NightPalette
import com.example.ui.theme.RemansoTokens
import com.example.ui.theme.WarmPaperPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min

class ThemeModeTest {

    private fun contrastRatio(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    @Test
    fun resolveIsLightTheme_respectsModeHourAndBatterySaver() {
        assertFalse(RemansoTokens.resolveIsLightTheme(ThemeMode.DARK, hourOfDay = 12, batterySaver = false))
        assertTrue(RemansoTokens.resolveIsLightTheme(ThemeMode.LIGHT, hourOfDay = 23, batterySaver = false))
        assertFalse(RemansoTokens.resolveIsLightTheme(ThemeMode.LIGHT, hourOfDay = 12, batterySaver = true))
        assertTrue(RemansoTokens.resolveIsLightTheme(ThemeMode.AUTO, hourOfDay = 9, batterySaver = false))
        assertTrue(RemansoTokens.resolveIsLightTheme(ThemeMode.AUTO, hourOfDay = 18, batterySaver = false))
        assertFalse(RemansoTokens.resolveIsLightTheme(ThemeMode.AUTO, hourOfDay = 19, batterySaver = false))
        assertFalse(RemansoTokens.resolveIsLightTheme(ThemeMode.AUTO, hourOfDay = 4, batterySaver = false))
        assertFalse(RemansoTokens.resolveIsLightTheme(ThemeMode.AUTO, hourOfDay = 12, batterySaver = false, ambientLightLux = 8f))
        assertTrue(RemansoTokens.resolveIsLightTheme(ThemeMode.AUTO, hourOfDay = 12, batterySaver = false, ambientLightLux = 65f))
        assertTrue(RemansoTokens.resolveIsLightTheme(ThemeMode.AUTO, hourOfDay = 12, batterySaver = false, ambientLightLux = -1f))
        assertEquals(ThemeMode.DARK, ThemeMode.fromKey("unknown"))
    }

    @Test
    fun warmPaperPalette_meetsWcagReadabilityContrast() {
        val primaryOnPaper = contrastRatio(WarmPaperPalette.creamText, WarmPaperPalette.midnightDeep)
        val mistOnPaper = contrastRatio(WarmPaperPalette.mistText, WarmPaperPalette.midnightDeep)
        val dimOnPaper = contrastRatio(WarmPaperPalette.dimMistText, WarmPaperPalette.midnightCanvas)
        val sageOnPaper = contrastRatio(WarmPaperPalette.sagePrimary, WarmPaperPalette.midnightCanvas)
        val amberOnPaper = contrastRatio(WarmPaperPalette.amberAccent, WarmPaperPalette.midnightCanvas)

        assertTrue("Primary text contrast too low on paper: $primaryOnPaper", primaryOnPaper >= 10.0)
        assertTrue("Secondary text contrast too low on paper: $mistOnPaper", mistOnPaper >= 6.0)
        assertTrue("Caption text contrast too low on paper: $dimOnPaper", dimOnPaper >= 4.5)
        assertTrue("Sage accent contrast too low on paper: $sageOnPaper", sageOnPaper >= 4.5)
        assertTrue("Amber accent contrast too low on paper: $amberOnPaper", amberOnPaper >= 4.5)
    }

    @Test
    fun nightPalette_maintainsHighContrast() {
        val primaryOnNight = contrastRatio(NightPalette.creamText, NightPalette.midnightDeep)
        val mistOnNight = contrastRatio(NightPalette.mistText, NightPalette.midnightDeep)
        assertTrue("Primary text contrast too low on night: $primaryOnNight", primaryOnNight >= 12.0)
        assertTrue("Secondary text contrast too low on night: $mistOnNight", mistOnNight >= 7.0)
    }
}
