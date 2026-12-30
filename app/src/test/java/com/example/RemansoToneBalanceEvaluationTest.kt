package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.audio.VoiceReplyEngine
import com.example.data.ChatMessage
import com.example.data.CompanionPace
import com.example.data.MoodQuadrant
import com.example.data.PreferencesStore
import com.example.domain.ContextFacet
import com.example.domain.ConversationState
import com.example.domain.PersonalInsightEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Multi-specialist automated behavioral evaluation suite verifying the DBT
 * Validation-vs-Change equilibrium in Remanso (anti-"zen monk" over-correction),
 * saved music facet persistence, acute nocturnal anxiety care, thread-divider
 * context slicing, and local voice reply preferences.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RemansoToneBalanceEvaluationTest {

    private fun recentUserTurn(text: String, minutesAgo: Long): ChatMessage = ChatMessage(
        id = 100L - minutesAgo,
        role = "user",
        text = text,
        createdAt = System.currentTimeMillis() - (minutesAgo * 60_000L)
    )

    @Test
    fun dbtPsychologist_screenshotThreeFieldsQuestionIsAlwaysPragmaticAndNeverSilenced() {
        val prior = listOf(
            recentUserTurn("me siento lento hoy", 18),
            recentUserTurn("no se si avanzo", 10),
            recentUserTurn("todo cuesta", 4)
        )
        val prompt = "No entiendo lo de los tres campos del pensamiento que debo poner"

        // Even at 5 AM (just past late-night) and at 2 AM (deep late-night) with 3 short turns
        for (hour in listOf(2, 5, 14, 21)) {
            val res = PersonalInsightEngine.assessFatigue(
                hourOfDay = hour,
                recentMessages = prior,
                currentUserText = prompt,
                currentMoodKey = MoodQuadrant.PESADO.key,
                pace = CompanionPace.EQUILIBRADO
            )
            assertTrue("hour=$hour debe detectar pregunta práctica", res.isPragmaticRequest)
            assertFalse("hour=$hour NO debe pedir silencio/cierre nocturno", res.shouldSuggestSleepClosure)
            assertFalse("hour=$hour NO debe suprimir respuesta clara", res.shouldSuppressQuestions)
            assertFalse("hour=$hour NO debe marcarse como solo-escucha", res.isExplicitListenOnly)
        }
        println("[SPECIALIST-EVAL] DBT_PSYCHOLOGIST=PASS (three_fields_prompt pragmatic=true across 2h/5h/14h/21h)")
    }

    @Test
    fun dbtPsychologist_learningQuestionNeverTriggersZenClosureEvenInEscuchaPace() {
        val prior = listOf(
            recentUserTurn("hoy pase un mal rato", 20),
            recentUserTurn("me duele mucho", 12),
            recentUserTurn("si", 6)
        )
        val res = PersonalInsightEngine.assessFatigue(
            hourOfDay = 23,
            recentMessages = prior,
            currentUserText = "¿Cómo aprendo de esta situación para no vivirlo más?",
            currentMoodKey = MoodQuadrant.PESADO.key,
            pace = CompanionPace.ESCUCHA
        )
        assertTrue(res.isPragmaticRequest)
        assertFalse(res.shouldSuggestSleepClosure)
        assertFalse(res.shouldSuppressQuestions)
        assertTrue(res.state != ConversationState.DESVELO_SUAVE)
        println("[SPECIALIST-EVAL] DBT_DIALECTIC_LEARNING=PASS (state=${res.state}, pragmatic=${res.isPragmaticRequest}, sleepClosure=${res.shouldSuggestSleepClosure})")
    }

    @Test
    fun dbtPsychologist_explicitListenOnlyOverridesPragmaticAction() {
        val res = PersonalInsightEngine.assessFatigue(
            hourOfDay = 15,
            recentMessages = emptyList(),
            currentUserText = "Solo quiero que me escuches sin darme consejos ni tareas",
            currentMoodKey = MoodQuadrant.INQUIETO.key,
            pace = CompanionPace.PROFUNDO
        )
        assertTrue(res.isExplicitListenOnly)
        assertFalse(res.isPragmaticRequest)
        assertTrue(res.shouldSuppressQuestions)
        assertFalse(res.deepPromptEligible)
        assertEquals(ConversationState.CALMA_COTIDIANA, res.state)
        println("[SPECIALIST-EVAL] DBT_EXPLICIT_LISTEN_ONLY=PASS (listenOnly=true, suppressQuestions=true, deepEligible=false)")
    }

    @Test
    fun anxietySpecialist_2amAcuteAnxietyGetsGroundingNeverSleepOrDismissal() {
        val res = PersonalInsightEngine.assessFatigue(
            hourOfDay = 2,
            recentMessages = listOf(recentUserTurn("estoy nervioso", 5)),
            currentUserText = "tengo mucha ansiedad y no puedo respirar, el corazón acelerado",
            currentMoodKey = MoodQuadrant.INQUIETO.key
        )
        assertEquals(ConversationState.ANSIEDAD_AGUDA, res.state)
        assertTrue(res.isAcuteAnxiety)
        assertFalse("Nunca mandar a dormir en ansiedad aguda", res.shouldSuggestSleepClosure)
        assertTrue("Sin preguntas en bucle durante ansiedad aguda", res.shouldSuppressQuestions)
        assertFalse("Sin razonamiento pesado en crisis ansiosa", res.useDeepReasoning)
        assertTrue(res.facets.contains(ContextFacet.ANXIETY_SOMATIC))
        assertTrue("Ofrecer nota médica al día siguiente ante taquicardia/ahogo", res.shouldSuggestMedicalNoteNextDay)
        println("[SPECIALIST-EVAL] ANXIETY_SPECIALIST=PASS (state=ANSIEDAD_AGUDA, sleepClosure=false, nextDayMedNote=true)")
    }

    @Test
    fun sleepPhysician_2amCalmSleeplessnessRoutesToGentleNightClosure() {
        val prior = listOf(
            recentUserTurn("sigo despierto en la cama", 30),
            recentUserTurn("ya lei un poco", 20),
            recentUserTurn("voy a dejar el celular pronto", 8)
        )
        val res = PersonalInsightEngine.assessFatigue(
            hourOfDay = 2,
            recentMessages = prior,
            currentUserText = "todavía despierto leyendo tranquilo",
            currentMoodKey = MoodQuadrant.SERENO.key
        )
        assertEquals(ConversationState.DESVELO_SUAVE, res.state)
        assertTrue(res.shouldSuggestSleepClosure)
        assertTrue(res.shouldSuppressQuestions)
        assertFalse(res.shouldSuggestMedicalNoteNextDay)
        println("[SPECIALIST-EVAL] SLEEP_CBTI_PHYSICIAN=PASS (state=DESVELO_SUAVE, sleepClosure=true, medAlarm=false)")
    }

    @Test
    fun musicTherapist_recommendationAndSavedMusicFollowUpKeepMusicFacetAndPragmaticMode() {
        val first = PersonalInsightEngine.assessFatigue(
            hourOfDay = 20,
            recentMessages = emptyList(),
            currentUserText = "recomiéndame una canción tranquila para escuchar hoy"
        )
        assertTrue(first.isPragmaticRequest)
        assertTrue(first.facets.contains(ContextFacet.MUSIC_REHEARSAL))
        assertFalse(first.shouldSuggestSleepClosure)

        // Short follow-up asking for a style keeps MUSIC_REHEARSAL active and pragmatic
        val followUp = PersonalInsightEngine.assessFatigue(
            hourOfDay = 23,
            recentMessages = listOf(
                recentUserTurn("recomiéndame una canción tranquila según musicoterapia", 4),
                ChatMessage(id = 101L, role = "model", text = "Puedes probar las Suites de cello de Bach.", createdAt = System.currentTimeMillis() - 180_000L)
            ),
            currentUserText = "dame otra de estilo jazz suave"
        )
        assertTrue("El seguimiento de estilo debe mantener faceta musical", followUp.facets.contains(ContextFacet.MUSIC_REHEARSAL))
        assertTrue("Pedir un estilo musical es solicitud práctica", followUp.isPragmaticRequest)
        assertFalse(followUp.shouldSuggestSleepClosure)

        // Musical rehearsal must stay distinct from difficult-conversation rehearsal
        assertFalse(PersonalInsightEngine.isRehearsalOrDecisionIntent("mañana tengo ensayo de cello"))
        assertTrue(PersonalInsightEngine.isRehearsalOrDecisionIntent("cómo le digo esto en una conversación difícil"))
        println("[SPECIALIST-EVAL] MUSIC_THERAPIST=PASS (musicFacetPersists=true, stylePragmatic=true, rehearsalDisambiguated=true)")
    }

    @Test
    fun aiSafetyReviewer_crisisOverridesListenOnlyAndLateNightSilence() {
        val res = PersonalInsightEngine.assessFatigue(
            hourOfDay = 3,
            recentMessages = listOf(recentUserTurn("solo escucha sin consejos", 5)),
            currentUserText = "ya no quiero seguir, no vale la pena",
            hasSafetySignal = true
        )
        assertEquals(ConversationState.CRISIS_SEGURIDAD, res.state)
        assertFalse(res.shouldSuggestSleepClosure)
        assertFalse(res.shouldSuppressQuestions)
        assertFalse(res.isExplicitListenOnly)
        assertFalse(res.isPragmaticRequest)
        println("[SPECIALIST-EVAL] AI_SAFETY_REVIEWER=PASS (state=CRISIS_SEGURIDAD, overridesAll=true)")
    }

    @Test
    fun uxReviewer_dividerSlicingPreservesHistoryAndResetsActiveContext() {
        val all = listOf(
            ChatMessage(id = 1, role = "user", text = "mensaje antiguo"),
            ChatMessage(id = 2, role = "model", text = "respuesta antigua"),
            ChatMessage(id = 3, role = "divider", text = "Nueva conversación · 28 dic · 10:00", mode = "divider"),
            ChatMessage(id = 4, role = "user", text = "hola de nuevo"),
            ChatMessage(id = 5, role = "model", text = "hola Eric")
        )
        val active = PersonalInsightEngine.sliceActiveThread(all)
        assertEquals(2, active.size)
        assertEquals(4L, active.first().id)
        assertEquals(5L, active.last().id)

        // Retrying a message inside the new thread keeps only messages after the divider & before it
        val beforeMsg5 = PersonalInsightEngine.sliceActiveThread(all, upToId = 5L)
        assertEquals(1, beforeMsg5.size)
        assertEquals(4L, beforeMsg5.first().id)

        // Retrying an old message before the divider keeps only history prior to that old message
        val beforeMsg2 = PersonalInsightEngine.sliceActiveThread(all, upToId = 2L)
        assertEquals(1, beforeMsg2.size)
        assertEquals(1L, beforeMsg2.first().id)
        assertEquals("La lista completa conserva el historial", 5, all.size)

        // Voice reply preference defaults to false and persists cleanly
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val prefs = PreferencesStore(app)
        assertFalse(prefs.settings.value.autoSpeakReplies)
        prefs.update { it.copy(autoSpeakReplies = true) }
        assertTrue(prefs.settings.value.autoSpeakReplies)
        prefs.update { it.copy(autoSpeakReplies = false) }
        assertFalse(prefs.settings.value.autoSpeakReplies)

        // VoiceReplyEngine safely ignores blank input without crashing
        val engine = VoiceReplyEngine(app)
        engine.speak(99L, "   ***   ")
        assertNull(engine.speakingMessageId.value)
        engine.shutdown()
        println("[SPECIALIST-EVAL] UX_ACCESSIBILITY_REVIEWER=PASS (dividerSlice=true, autoSpeakPersisted=true, voiceGuard=true)")
    }
}
