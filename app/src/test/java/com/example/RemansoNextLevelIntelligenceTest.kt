package com.example

import com.example.ai.CompanionProtocolParser
import com.example.data.ChatMessage
import com.example.data.CompanionPace
import com.example.data.DailyEntry
import com.example.data.GroundedAnchor
import com.example.data.MoodQuadrant
import com.example.data.PreferencesStore
import com.example.data.RemansoSettings
import com.example.data.ThoughtRecord
import com.example.diagnostics.LocalDiagnostics
import com.example.domain.CircadianAnalytics
import com.example.domain.ContextFacet
import com.example.domain.ContextualWhisperEngine
import com.example.domain.ConversationState
import com.example.domain.MemoryChapters
import com.example.domain.PersonalInsightEngine
import com.example.domain.RehearsalDeskEngine
import com.example.domain.RehearsalLens
import com.example.domain.SundayLetterEngine
import com.example.domain.WhisperAction
import com.example.ui.theme.CreamText
import com.example.ui.theme.RemansoTokens
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RemansoNextLevelIntelligenceTest {

    @Test
    fun fatigueAssessment_lateNightRepeatedShortReplies_softensAndSuggestsSleepClosure() {
        val now = System.currentTimeMillis()
        val recent = listOf(
            ChatMessage(id = 1, role = "user", text = "sigo despierto", createdAt = now - 600_000L),
            ChatMessage(id = 2, role = "user", text = "no puedo dormir", createdAt = now - 300_000L),
            ChatMessage(id = 3, role = "user", text = "todo pesa", createdAt = now - 120_000L)
        )
        val state = PersonalInsightEngine.assessFatigue(
            hourOfDay = 2,
            recentMessages = recent,
            currentUserText = "estoy cansado",
            currentMoodKey = MoodQuadrant.PESADO.key
        )
        assertTrue(state.isLateNight)
        assertTrue(state.isExhausted)
        assertTrue(state.shouldSuppressQuestions)
        assertTrue(state.shouldSuggestSleepClosure)
        assertFalse(state.useDeepReasoning)
        println("[PILOT-PACING] Late-night fatigue reason=${state.reasonTag} closure=${state.shouldSuggestSleepClosure}")
    }

    @Test
    fun fatigueAssessment_daytimeRehearsal_activatesDeepReasoning() {
        val state = PersonalInsightEngine.assessFatigue(
            hourOfDay = 15,
            recentMessages = emptyList(),
            currentUserText = "Quiero ensayar cómo explicarle al doctor que con la melatonina igual me despierto temprano",
            currentMoodKey = MoodQuadrant.SERENO.key
        )
        assertFalse(state.isLateNight)
        assertFalse(state.isExhausted)
        assertTrue(state.useDeepReasoning)
        assertFalse(state.shouldSuppressQuestions)
        println("[PILOT-PACING] Daytime rehearsal deep=${state.useDeepReasoning} reason=${state.reasonTag}")
    }

    @Test
    fun polishReply_stripsUnsolicitedDisclaimersClichesAndLateNightQuestion() {
        val exhaustedState = PersonalInsightEngine.assessFatigue(
            hourOfDay = 1,
            recentMessages = listOf(
                ChatMessage(id = 1, role = "user", text = "sigo aqui"),
                ChatMessage(id = 2, role = "user", text = "no duermo"),
                ChatMessage(id = 3, role = "user", text = "muy cansado")
            ),
            currentUserText = "me pesa",
            currentMoodKey = MoodQuadrant.PESADO.key
        )
        val raw = "Como una IA, no soy psicólogo. Eric, aquí estoy contigo en esta noche larga. ¡Tú puedes con todo! ¿Qué te gustaría hacer mañana?"
        val polished = PersonalInsightEngine.polishReply(raw, "me pesa hoy", exhaustedState, safetyTriggered = false)
        assertFalse(polished.contains("Como una IA", ignoreCase = true))
        assertFalse(polished.contains("no soy psicólogo", ignoreCase = true))
        assertFalse(polished.contains("Tú puedes con todo", ignoreCase = true))
        assertFalse(polished.endsWith("?"))
        assertTrue(polished.contains("Eric"))

        // Direct identity question preserves honest transparency
        val direct = PersonalInsightEngine.polishReply(
            "Soy una inteligencia artificial creada para acompañarte con calma.",
            "¿Eres una IA o una persona?",
            exhaustedState.copy(shouldSuppressQuestions = false),
            safetyTriggered = false
        )
        assertTrue(direct.contains("inteligencia artificial", ignoreCase = true))

        // Safety response is NEVER altered or stripped
        val safetyText = "Eric, me importa que estés a salvo. ¿Estás pensando en hacerte daño?"
        val untouched = PersonalInsightEngine.polishReply(safetyText, "no quiero seguir", exhaustedState, safetyTriggered = true)
        assertEquals(safetyText, untouched)
        println("[PILOT-POLISH] Clean output='$polished' | Safety untouched=true")
    }

    @Test
    fun personalMap_detectsTwoShortNightsMomentumEffectiveReliefsAndQuestions() {
        val entries = listOf(
            DailyEntry(dateKey = "2026-12-01", moodQuadrant = MoodQuadrant.SERENO.key, mood = 7, sleepHours = 7.6f, wakeTime = "07:30", sunlightDone = true, whatHelped = "Tocar cello 10 minutos"),
            DailyEntry(dateKey = "2026-12-02", moodQuadrant = MoodQuadrant.SERENO.key, mood = 8, sleepHours = 7.8f, wakeTime = "07:40", sunlightDone = true, whatHelped = "Tocar cello 10 minutos"),
            DailyEntry(dateKey = "2026-12-03", moodQuadrant = MoodQuadrant.ENERGIA.key, mood = 8, sleepHours = 7.4f, wakeTime = "07:35", sunlightDone = true),
            DailyEntry(dateKey = "2026-12-04", moodQuadrant = MoodQuadrant.SERENO.key, mood = 7, sleepHours = 7.5f, wakeTime = "07:30", sunlightDone = true),
            DailyEntry(dateKey = "2026-12-05", moodQuadrant = MoodQuadrant.PESADO.key, mood = 4, sleepHours = 5.2f, wakeTime = "09:10"),
            DailyEntry(dateKey = "2026-12-06", moodQuadrant = MoodQuadrant.PESADO.key, mood = 3, sleepHours = 5.0f, wakeTime = "09:30"),
            DailyEntry(dateKey = "2026-12-07", moodQuadrant = MoodQuadrant.PESADO.key, mood = 2, sleepHours = 5.3f, wakeTime = "09:40", melatoninNote = "5mg 23:30"),
            DailyEntry(dateKey = "2026-12-08", moodQuadrant = MoodQuadrant.INQUIETO.key, mood = 3, sleepHours = 5.4f, wakeTime = "09:20"),
            DailyEntry(dateKey = "2026-12-09", moodQuadrant = MoodQuadrant.PESADO.key, mood = 2, sleepHours = 5.1f, wakeTime = "09:50"),
            DailyEntry(dateKey = "2026-12-10", moodQuadrant = MoodQuadrant.PESADO.key, mood = 2, sleepHours = 5.5f, wakeTime = "09:15")
        )
        val thoughts = listOf(
            ThoughtRecord(thought = "No avanzo", evidenceFor = "Hoy me sentí lento", evidenceAgainst = "Sostuve mis clases y descansé", balancedThought = "Estoy sosteniendo un momento difícil", patternTag = "Comparación selectiva"),
            ThoughtRecord(thought = "Otros van delante", evidenceFor = "Veo logros ajenos", evidenceAgainst = "No veo su proceso completo", balancedThought = "Cada proceso tiene otro ritmo", patternTag = "Comparación selectiva")
        )
        val circadian = CircadianAnalytics.analyze(entries)
        val map = PersonalInsightEngine.buildPersonalMap(entries, thoughts, circadian)

        assertNotNull(map.multiDayMomentumNote)
        assertTrue(map.effectiveReliefs.contains("Tocar cello 10 minutos"))
        assertTrue(map.recurringThemes.contains("Comparación selectiva"))
        assertTrue(map.consultationQuestions.isNotEmpty())
        println("[PILOT-MAP] Momentum='${map.multiDayMomentumNote}' | Reliefs=${map.effectiveReliefs} | Questions=${map.consultationQuestions.size}")
    }

    @Test
    fun groundedAnchors_roundTripEncodingAndSafeDefaults() {
        val defaults = RemansoSettings()
        assertFalse(defaults.ambientLightOptIn)
        assertFalse(defaults.shareSensitiveWithAi)

        val originals = listOf(
            GroundedAnchor(id = "a1", text = "Cuando toco despacio, el aire vuelve.", createdAt = 1000L, sourceTag = "propia"),
            GroundedAnchor(id = "a2", text = "No necesito resolver todo esta noche.", createdAt = 2000L, sourceTag = "chat")
        )
        val json = PreferencesStore.encodeGroundedAnchors(originals)
        val decoded = PreferencesStore.decodeGroundedAnchors(json)
        assertEquals(2, decoded.size)
        assertEquals("a1", decoded[0].id)
        assertEquals("Cuando toco despacio, el aire vuelve.", decoded[0].text)
        assertEquals("chat", decoded[1].sourceTag)
    }

    @Test
    fun circadianInk_warmsAndOpensLeadingLateAtNight() {
        val dayInk = RemansoTokens.circadianInkColor(13)
        val nightInk = RemansoTokens.circadianInkColor(2)
        assertEquals(CreamText, dayInk)
        assertNotEquals(dayInk, nightInk)
        assertTrue(RemansoTokens.circadianLineHeightSp(2) > RemansoTokens.circadianLineHeightSp(13))
    }

    @Test
    fun memoryChapters_roundTripsStructuredAndLegacyFormats() {
        val original = MemoryChapters(
            identity = "Eric, músico (cello, piano, canto y dirección).",
            moment = "Últimamente me cuesta dormir bien.",
            goals = "Escucharme sin tanta autoexigencia.",
            health = "Revisar fatiga y melatonina en consulta."
        )
        val composed = original.compose()
        val parsed = MemoryChapters.parse(composed)
        assertEquals(original, parsed)

        val legacyRaw = """
            Eric, 27 años, músico y administrador.
            Historia y momento actual:
            Me cuesta soltar los pensamientos de noche.
            Lo que quiero en este proceso:
            - Dormir con más calma
            - Llevar dudas de melatonina a consulta profesional
        """.trimIndent()
        val legacyParsed = MemoryChapters.parse(legacyRaw)
        assertTrue(legacyParsed.identity.contains("músico"))
        assertTrue(legacyParsed.moment.contains("pensamientos de noche"))
        assertTrue(legacyParsed.goals.contains("Dormir con más calma"))
        assertTrue(legacyParsed.health.contains("melatonina"))
    }

    @Test
    fun rehearsalDesk_buildsZeroGuiltStepsForAllLenses() {
        RehearsalLens.entries.forEach { lens ->
            val steps = RehearsalDeskEngine.buildPlan(lens, "compases 4-8", minutes = 5, lowEnergy = true)
            assertEquals(4, steps.size)
            assertTrue(steps.any { it.title.contains("compases 4-8") || it.detail.contains("compases 4-8") })
            assertTrue(steps.all { it.title.isNotBlank() && it.detail.isNotBlank() })
        }
        val lowEnergyInstrument = RehearsalDeskEngine.buildPlan(RehearsalLens.INSTRUMENT, "", minutes = 5, lowEnergy = true)
        assertTrue(lowEnergyInstrument.first().detail.contains("Sin exigir perfección"))
    }

    @Test
    fun contextualWhispers_respectsMaxTwoSundayLateNightHeavyAndDismiss() {
        val sunday = ContextualWhisperEngine.buildWhispers(
            hourOfDay = 15,
            todayEntry = null,
            dayOfWeek = Calendar.SUNDAY,
            totalLoggedDays = 7,
            dismissedKey = ""
        )
        assertTrue(sunday.size <= 2)
        assertTrue(sunday.any { it.action == WhisperAction.OPEN_SUNDAY_LETTER })

        val lateNight = ContextualWhisperEngine.buildWhispers(
            hourOfDay = 2,
            todayEntry = DailyEntry(dateKey = "2026-12-10", moodQuadrant = MoodQuadrant.PESADO.key, mood = 3),
            dayOfWeek = Calendar.WEDNESDAY,
            totalLoggedDays = 3,
            dismissedKey = ""
        )
        assertEquals(2, lateNight.size)
        assertEquals("heavy_day_hold", lateNight.first().key)

        val dismissed = ContextualWhisperEngine.buildWhispers(
            hourOfDay = 2,
            todayEntry = DailyEntry(dateKey = "2026-12-10", moodQuadrant = MoodQuadrant.PESADO.key, mood = 3),
            dayOfWeek = Calendar.WEDNESDAY,
            totalLoggedDays = 3,
            dismissedKey = "heavy_day_hold"
        )
        assertFalse(dismissed.any { it.key == "heavy_day_hold" })
    }

    @Test
    fun sundayLetter_handlesEmptyAndPopulatedWeekWithoutGuilt() {
        val emptyReport = CircadianAnalytics.analyze(emptyList())
        val emptyMap = PersonalInsightEngine.buildPersonalMap(emptyList(), emptyList(), emptyReport)
        val emptyLetter = SundayLetterEngine.buildLetter(emptyList(), emptyList(), emptyReport, emptyMap)
        assertEquals(0, emptyLetter.sampleDays)
        assertTrue(emptyLetter.bodyParagraph.contains("No hay atrasos"))

        val entries = listOf(
            DailyEntry(dateKey = "2026-12-08", moodQuadrant = MoodQuadrant.SERENO.key, mood = 7, sleepHours = 7.2f, sunlightDone = true, whatHelped = "Respirar 2 minutos"),
            DailyEntry(dateKey = "2026-12-09", moodQuadrant = MoodQuadrant.PESADO.key, mood = 4, sleepHours = 5.4f, sunlightDone = false),
            DailyEntry(dateKey = "2026-12-10", moodQuadrant = MoodQuadrant.SERENO.key, mood = 7, sleepHours = 7.5f, sunlightDone = true, whatHelped = "Respirar 2 minutos")
        )
        val report = CircadianAnalytics.analyze(entries)
        val map = PersonalInsightEngine.buildPersonalMap(entries, emptyList(), report)
        val letter = SundayLetterEngine.buildLetter(entries, emptyList(), report, map, userName = "Eric")
        assertEquals(3, letter.sampleDays)
        assertTrue(letter.opening.contains("Eric"))
        val genericLetter = SundayLetterEngine.buildLetter(entries, emptyList(), report, map)
        assertTrue(genericLetter.opening.startsWith("Hola"))
        assertNotNull(letter.reliefsLine)
        assertTrue(letter.bodyParagraph.contains("días"))
    }

    @Test
    fun extractStreamingText_decodesUnicodeEscapesAndHandlesPartialTail() {
        val completeEscape = "{\"reply\": \"Aquí estoy, Eric\\r\\nRespir\\u00e9 despacio.\", \"card\": \"\"}"
        assertEquals("Aquí estoy, Eric\nRespiré despacio.", CompanionProtocolParser.extractStreamingText(completeEscape))

        val partialUnicode = "{\"reply\": \"Caf\\u00"
        assertEquals("Caf", CompanionProtocolParser.extractStreamingText(partialUnicode))

        val trailingBackslash = "{\"reply\": \"Hola Eric\\"
        assertEquals("Hola Eric", CompanionProtocolParser.extractStreamingText(trailingBackslash))
    }

    @Test
    fun lateNightFiveStates_separatesAcuteAnxietyFromGentleSleeplessnessAndCrisis() {
        val now = System.currentTimeMillis()
        val recent = listOf(
            ChatMessage(id = 1, role = "user", text = "sigo despierto", createdAt = now - 600_000L),
            ChatMessage(id = 2, role = "user", text = "no logro dormir", createdAt = now - 300_000L),
            ChatMessage(id = 3, role = "user", text = "me da miedo", createdAt = now - 120_000L)
        )

        // 1. Acute anxiety at 2 AM MUST NEVER push Eric to sleep or delay response with deep thinking
        val anxiety = PersonalInsightEngine.assessFatigue(
            hourOfDay = 2,
            recentMessages = recent,
            currentUserText = "tengo mucha ansiedad y el pecho apretado, no puedo respirar bien",
            currentMoodKey = MoodQuadrant.INQUIETO.key
        )
        assertEquals(ConversationState.ANSIEDAD_AGUDA, anxiety.state)
        assertTrue(anxiety.isAcuteAnxiety)
        assertFalse(anxiety.shouldSuggestSleepClosure)
        assertFalse(anxiety.useDeepReasoning)
        assertTrue(anxiety.shouldSuppressQuestions)
        assertTrue(anxiety.shouldSuggestMedicalNoteNextDay)
        assertTrue(ContextFacet.ANXIETY_SOMATIC in anxiety.facets)

        // 2. Calm sleeplessness at 2 AM gently offers rest
        val calmNight = PersonalInsightEngine.assessFatigue(
            hourOfDay = 2,
            recentMessages = recent,
            currentUserText = "todavía despierto leyendo un rato",
            currentMoodKey = MoodQuadrant.SERENO.key
        )
        assertEquals(ConversationState.DESVELO_SUAVE, calmNight.state)
        assertTrue(calmNight.shouldSuggestSleepClosure)

        // 3. Crisis safety overrides everything and never suppresses supportive check-in
        val crisis = PersonalInsightEngine.assessFatigue(
            hourOfDay = 2,
            recentMessages = recent,
            currentUserText = "no quiero seguir",
            hasSafetySignal = true
        )
        assertEquals(ConversationState.CRISIS_SEGURIDAD, crisis.state)
        assertFalse(crisis.shouldSuggestSleepClosure)
        assertFalse(crisis.shouldSuppressQuestions)

        println("[PILOT-SYNERGY] 2AM acute=${anxiety.state} closure=${anxiety.shouldSuggestSleepClosure} medNote=${anxiety.shouldSuggestMedicalNoteNextDay} | calmNight=${calmNight.state} | crisis=${crisis.state}")
    }

    @Test
    fun companionPaceAndFacets_routeCorrectlyAndKeepDeepenEligible() {
        val listenOnly = PersonalInsightEngine.assessFatigue(
            hourOfDay = 14,
            recentMessages = emptyList(),
            currentUserText = "Hoy tuve un día pesado en casa y me siento algo frustrado con los ensayos",
            pace = CompanionPace.ESCUCHA
        )
        assertEquals(ConversationState.CALMA_COTIDIANA, listenOnly.state)
        assertFalse(listenOnly.deepPromptEligible)
        assertTrue(ContextFacet.MUSIC_REHEARSAL in listenOnly.facets)

        val balanced = PersonalInsightEngine.assessFatigue(
            hourOfDay = 14,
            recentMessages = emptyList(),
            currentUserText = "Hoy me sentí un poco inquieto después del ensayo de cello con el grupo",
            pace = CompanionPace.EQUILIBRADO
        )
        assertEquals(ConversationState.CALMA_COTIDIANA, balanced.state)
        assertTrue(balanced.deepPromptEligible)

        val deep = PersonalInsightEngine.assessFatigue(
            hourOfDay = 14,
            recentMessages = emptyList(),
            currentUserText = "Quiero pensar mejor cómo organizar mi semana sin saturarme",
            pace = CompanionPace.PROFUNDO
        )
        assertEquals(ConversationState.PROFUNDIDAD_DECISION, deep.state)
        assertTrue(deep.useDeepReasoning)
        assertFalse(deep.deepPromptEligible)
    }

    @Test
    fun acuteAnxietyWhispers_showGroundingNeverBedtimeClosure() {
        val withoutContact = ContextualWhisperEngine.buildWhispers(
            hourOfDay = 2,
            todayEntry = null,
            dayOfWeek = Calendar.WEDNESDAY,
            totalLoggedDays = 5,
            dismissedKey = "",
            isAcuteAnxiety = true,
            hasTrustedContact = false
        )
        assertEquals(2, withoutContact.size)
        assertEquals(WhisperAction.OPEN_BREATHING, withoutContact[0].action)
        assertEquals(WhisperAction.OPEN_ANCHORS, withoutContact[1].action)
        assertFalse(withoutContact.any { it.key == "late_close" })

        val withContact = ContextualWhisperEngine.buildWhispers(
            hourOfDay = 2,
            todayEntry = null,
            dayOfWeek = Calendar.WEDNESDAY,
            totalLoggedDays = 5,
            dismissedKey = "",
            isAcuteAnxiety = true,
            hasTrustedContact = true
        )
        assertEquals(WhisperAction.OPEN_SUPPORT_CONTACT, withContact[1].action)
    }

    @Test
    fun localDiagnostics_summarizesTtftAndRoutesWithoutPii() {
        LocalDiagnostics.clear()
        LocalDiagnostics.record("AI_ROUTE", detail = "calma:gemini-3.5-flash-lite")
        LocalDiagnostics.record("AI_TTFT", latencyMs = 620L, detail = "gemini-3.5-flash-lite")
        LocalDiagnostics.record("AI_ROUTE", detail = "profundidad:gemini-4-hydrogen")
        LocalDiagnostics.record("AI_TTFT", latencyMs = 1380L, detail = "gemini-4-hydrogen")
        LocalDiagnostics.record("AI_FAILOVER", detail = "ServerException")

        val summary = LocalDiagnostics.latencySummary()
        assertTrue(summary.contains("1380 ms"))
        assertTrue(summary.contains("1000 ms"))
        assertTrue(summary.contains("ágil 1"))
        assertTrue(summary.contains("profunda 1"))
        assertTrue(summary.contains("respaldos 1"))
        LocalDiagnostics.clear()
    }
}
