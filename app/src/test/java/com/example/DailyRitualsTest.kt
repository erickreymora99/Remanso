package com.example

import com.example.domain.DailyRituals
import com.example.ui.theme.RemansoCopy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyRitualsTest {

    @Test
    fun formatMmSs_formatsBoundariesCleanly() {
        assertEquals("0:00", DailyRituals.formatMmSs(0))
        assertEquals("0:00", DailyRituals.formatMmSs(-5))
        assertEquals("0:09", DailyRituals.formatMmSs(9))
        assertEquals("2:00", DailyRituals.formatMmSs(120))
        assertEquals("5:30", DailyRituals.formatMmSs(330))
        assertEquals("10:00", DailyRituals.formatMmSs(600))
    }

    @Test
    fun progressFraction_clampsSafely() {
        assertEquals(0f, DailyRituals.progressFraction(0, 0), 0.001f)
        assertEquals(0f, DailyRituals.progressFraction(300, 300), 0.001f)
        assertEquals(0.5f, DailyRituals.progressFraction(300, 150), 0.001f)
        assertEquals(1f, DailyRituals.progressFraction(300, 0), 0.001f)
    }

    @Test
    fun mergeSelectionAndNote_deduplicatesAndTrims() {
        assertEquals(
            "Pantallas, Trabajo, Junta larga",
            DailyRituals.mergeSelectionAndNote(listOf("Pantallas", "Trabajo", "pantallas".replaceFirstChar { it.uppercase() }), "  Junta larga  ")
        )
        assertEquals(
            "Pantallas",
            DailyRituals.mergeSelectionAndNote(listOf("Pantallas"), "pantallas")
        )
        assertEquals("", DailyRituals.mergeSelectionAndNote(emptyList(), "   "))
    }

    @Test
    fun buildClosureChatPrompt_handlesFullAndEmptyInputs() {
        val empty = DailyRituals.buildClosureChatPrompt("", "", "")
        assertTrue(empty.contains("calma"))

        val full = DailyRituals.buildClosureChatPrompt("Trabajo", "Música", "Dormir temprano")
        assertTrue(full.contains("Trabajo"))
        assertTrue(full.contains("Música"))
        assertTrue(full.contains("Dormir temprano"))
    }

    @Test
    fun ritualCopy_containsNoForbiddenShameTerms() {
        val allText = DailyRituals.PAUSE_CUES +
            DailyRituals.WEIGHT_CHIPS +
            DailyRituals.RELIEF_CHIPS +
            DailyRituals.TOMORROW_SUGGESTIONS

        allText.forEach { text ->
            val lower = text.lowercase()
            RemansoCopy.forbiddenTerms.forEach { forbidden ->
                assertFalse("Ritual copy '$text' contains '$forbidden'", lower.contains(forbidden))
            }
        }
    }
}
