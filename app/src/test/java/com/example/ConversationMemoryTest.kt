package com.example

import com.example.domain.ConversationMemory
import com.example.domain.ConversationMove
import com.example.domain.ConversationState
import com.example.domain.ConversationTurnState
import com.example.domain.FatigueState
import com.example.domain.MemoryItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationMemoryTest {

    @Test
    fun extractQuestions_handlesSpanishInvertedMarksCleanly() {
        val reply = "Te entiendo bien. ¿Qué parte del día te pesa más? Tal vez probar una pausa ayude. ¿Dormiste mejor anoche?"
        val questions = ConversationMemory.extractQuestions(reply)
        assertEquals(2, questions.size)
        assertEquals("¿Qué parte del día te pesa más?", questions[0])
        assertEquals("¿Dormiste mejor anoche?", questions[1])
    }

    @Test
    fun similarity_ignoresAccentsAndStopwords() {
        val sim = ConversationMemory.similarity(
            "Me preocupa la discusión en el trabajo sobre el proyecto",
            "Hoy otra vez tengo preocupacion por la discusion del proyecto"
        )
        assertTrue("Expected meaningful overlap, got $sim", sim > 0.25)
    }

    @Test
    fun selectRelevantMemories_ranksConfirmedAndRecentTopicMatchesFirst() {
        val items = listOf(
            MemoryItem("Cuando duermo mal aumenta mi autocrítica en el trabajo", confirmed = true, ageDays = 2),
            MemoryItem("Cuando duermo mal me cuesta responder mensajes del trabajo", confirmed = false, ageDays = 40),
            MemoryItem("Salir a caminar al parque despeja mi tarde", confirmed = true, ageDays = 1)
        )
        val chosen = ConversationMemory.selectRelevantMemories(
            items = items,
            currentUserText = "Dormí mal y hoy siento mucha autocrítica en el trabajo",
            limit = 2
        )
        assertEquals(2, chosen.size)
        assertTrue(chosen.first().text.contains("autocrítica"))
        assertFalse(chosen.any { it.text.contains("parque") })
    }

    private fun makeFatigue(
        state: ConversationState,
        isExplicitListenOnly: Boolean = false,
        isAcuteAnxiety: Boolean = state == ConversationState.ANSIEDAD_AGUDA
    ): FatigueState = FatigueState(
        hourOfDay = 15,
        isLateNight = false,
        isExhausted = false,
        shouldSuppressQuestions = state == ConversationState.CRISIS_SEGURIDAD || isExplicitListenOnly,
        shouldSuggestSleepClosure = false,
        useDeepReasoning = state == ConversationState.PROFUNDIDAD_DECISION,
        reasonTag = "test",
        state = state,
        isAcuteAnxiety = isAcuteAnxiety,
        isExplicitListenOnly = isExplicitListenOnly
    )

    @Test
    fun suggestMove_respectsSafetyListenOnlyAnxietyPatternAndQuestionLimits() {
        val crisis = makeFatigue(state = ConversationState.CRISIS_SEGURIDAD)
        assertEquals(
            ConversationMove.CONTENER,
            ConversationMemory.suggestMove(crisis, ConversationTurnState(), "no puedo más")
        )

        val listenOnly = makeFatigue(state = ConversationState.CALMA_COTIDIANA, isExplicitListenOnly = true)
        assertEquals(
            ConversationMove.ESCUCHAR,
            ConversationMemory.suggestMove(listenOnly, ConversationTurnState(), "solo escúchame hoy")
        )

        val anxiety = makeFatigue(state = ConversationState.ANSIEDAD_AGUDA)
        assertEquals(
            ConversationMove.PASO,
            ConversationMemory.suggestMove(anxiety, ConversationTurnState(), "me late rápido el pecho")
        )

        val depth = makeFatigue(state = ConversationState.PROFUNDIDAD_DECISION)
        assertEquals(
            ConversationMove.CUESTIONAR,
            ConversationMemory.suggestMove(depth, ConversationTurnState(), "siento que nunca voy a poder resolverlo")
        )

        val exhaustedQuestions = ConversationTurnState(
            recentQuestions = listOf("¿Qué pasó?", "¿Cómo dormiste?")
        )
        assertEquals(
            ConversationMove.ESCUCHAR,
            ConversationMemory.suggestMove(depth, exhaustedQuestions, "estoy pensando en el lunes")
        )

        val topMem = MemoryItem("Cuando me exijo perfección en reuniones termino agotado", confirmed = true, ageDays = 3)
        assertEquals(
            ConversationMove.PATRON,
            ConversationMemory.suggestMove(depth, ConversationTurnState(), "hoy me exigí perfección en las reuniones", topMemory = topMem)
        )
    }

    @Test
    fun recordTurn_decaysAlertCapsHistoryAndFormatsPromptGuidance() {
        val s1 = ConversationMemory.recordTurn(
            previous = ConversationTurnState(),
            replyText = "Gracias por contarlo. ¿Qué momento del día te costó más?",
            safetyTriggered = true,
            suggestedMove = ConversationMove.CONTENER
        )
        assertEquals(3, s1.alertDecay)
        assertEquals(1, s1.recentQuestions.size)

        val s2 = ConversationMemory.recordTurn(
            previous = s1,
            replyText = "Te acompaño aquí.",
            safetyTriggered = false,
            suggestedMove = ConversationMove.ESCUCHAR
        )
        assertEquals(2, s2.alertDecay)

        val prompt = ConversationMemory.formatGuidanceForPrompt(
            turnState = s2,
            suggestedMove = ConversationMove.ESCUCHAR,
            relevantMemories = listOf(MemoryItem("Pausa breve al mediodía", confirmed = true, ageDays = 1))
        )
        assertTrue(prompt.contains("JUGADA SUGERIDA"))
        assertTrue(prompt.contains("PREGUNTAS YA HECHAS"))
        assertTrue(prompt.contains("ATENCIÓN SILENCIOSA"))
        assertTrue(prompt.contains("Pausa breve al mediodía"))
    }
}
