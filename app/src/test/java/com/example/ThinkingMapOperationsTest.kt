package com.example

import com.example.domain.HypothesisStatus
import com.example.domain.LivingThinkingMap
import com.example.viewmodel.ThinkingMapOperations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThinkingMapOperationsTest {

    @Test
    fun `add edit status and delete hypothesis round-trip cleanly`() {
        val base = LivingThinkingMap()
        assertNull(ThinkingMapOperations.addManualHypothesis(base, "   "))

        val added = ThinkingMapOperations.addManualHypothesis(base, "  Dormir mejor baja la tensión  ", nowMillis = 100L)
        assertNotNull(added)
        assertEquals(1, added!!.hypotheses.size)
        val hyp = added.hypotheses.first()
        assertEquals(HypothesisStatus.CONFIRMED, hyp.status)

        val edited = ThinkingMapOperations.editHypothesis(
            added,
            hyp.id,
            text = "Descansar 7h me ayuda",
            evolutionNote = "Confirmado dos semanas",
            nowMillis = 200L
        )
        assertEquals("Descansar 7h me ayuda", edited.hypotheses.first().text)
        assertEquals("Confirmado dos semanas", edited.hypotheses.first().evolutionNote)

        val statusChanged = ThinkingMapOperations.updateHypothesisStatus(edited, hyp.id, HypothesisStatus.DISMISSED, nowMillis = 300L)
        assertEquals(HypothesisStatus.DISMISSED, statusChanged.hypotheses.first().status)

        val deleted = ThinkingMapOperations.deleteHypothesis(statusChanged, hyp.id, nowMillis = 400L)
        assertTrue(deleted.hypotheses.isEmpty())
    }

    @Test
    fun `tensions weekly question and list removals work as expected`() {
        val base = LivingThinkingMap(openThreads = listOf("Proyecto", "Descanso"))
        assertNull(ThinkingMapOperations.addManualTension(base, "Descansar", "  "))

        val withTension = ThinkingMapOperations.addManualTension(base, "Descansar", "Cumplir", nowMillis = 10L)!!
        assertEquals(1, withTension.tensions.size)

        val withQuestion = ThinkingMapOperations.updateWeeklyQuestion(withTension, "  ¿Qué necesito soltar hoy?  ", nowMillis = 20L)
        assertEquals("¿Qué necesito soltar hoy?", withQuestion.weeklyQuestion)
        assertEquals(20L, withQuestion.weeklyQuestionUpdatedAt)

        val clearedQuestion = ThinkingMapOperations.updateWeeklyQuestion(withQuestion, "   ", nowMillis = 30L)
        assertEquals("", clearedQuestion.weeklyQuestion)
        assertEquals(0L, clearedQuestion.weeklyQuestionUpdatedAt)

        val removedItem = ThinkingMapOperations.removeListItem(clearedQuestion, "openThreads", "Proyecto", nowMillis = 40L)
        assertEquals(listOf("Descanso"), removedItem.openThreads)

        val tensionDeleted = ThinkingMapOperations.deleteTension(removedItem, withTension.tensions.first().id, nowMillis = 50L)
        assertTrue(tensionDeleted.tensions.isEmpty())
    }

    @Test
    fun `mergeNocturnalMedicalNote skips blanks and appends cleanly`() {
        assertNull(ThinkingMapOperations.mergeNocturnalMedicalNote("Resumen", "   "))
        val first = ThinkingMapOperations.mergeNocturnalMedicalNote("", "Desperté a las 3am con palpitaciones")
        assertNotNull(first)
        assertTrue(first!!.contains("Desperté a las 3am con palpitaciones"))

        val second = ThinkingMapOperations.mergeNocturnalMedicalNote(first, "Respiración ayudó en 5 min")
        assertNotNull(second)
        assertTrue(second!!.contains("Desperté a las 3am con palpitaciones"))
        assertTrue(second.contains("Respiración ayudó en 5 min"))
    }
}
