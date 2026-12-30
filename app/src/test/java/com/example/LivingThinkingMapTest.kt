package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.optCleanString
import com.example.data.ChatMessage
import com.example.data.CompanionPace
import com.example.data.DailyEntry
import com.example.data.MoodQuadrant
import com.example.data.PreferencesStore
import com.example.data.RemansoDatabase
import com.example.data.RemansoRepository
import com.example.domain.CalibrationSignal
import com.example.domain.ContextFacet
import com.example.domain.ConversationState
import com.example.domain.HypothesisStatus
import com.example.domain.LivingThinkingMap
import com.example.domain.PersonalInsightEngine
import com.example.domain.ThinkingHypothesis
import com.example.domain.ThinkingMapCodec
import com.example.domain.ThinkingMapDelta
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LivingThinkingMapTest {

    private lateinit var context: Context
    private lateinit var db: RemansoDatabase
    private lateinit var prefs: PreferencesStore
    private lateinit var repo: RemansoRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(PreferencesStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        db = Room.inMemoryDatabaseBuilder(context, RemansoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = PreferencesStore(context)
        repo = RemansoRepository(context, db.dao(), prefs)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun encodeDecode_roundTripsAndHandlesMalformedJson() {
        val original = LivingThinkingMap(
            openThreads = listOf("Cómo equilibrar descanso y ambición sin culpa"),
            hypotheses = listOf(
                ThinkingHypothesis(
                    id = "h1",
                    text = "Tiende a exigirse más cuando siente incertidumbre laboral",
                    status = HypothesisStatus.CONFIRMED,
                    evolutionNote = "Antes lo veía como pereza; ahora lo nota como cansancio",
                    timeHorizon = "presente",
                    updatedAt = 1000L,
                    lastMentionedAt = 900L,
                    mentionCount = 2
                )
            ),
            tensions = emptyList(),
            pastRoots = listOf("Aprendió a sostener todo sin pedir ayuda"),
            futureValues = listOf("Tranquilidad real y decisiones con criterio propio"),
            preferredMetaphors = listOf("Demasiadas pestañas abiertas en la cabeza"),
            communicationNotes = listOf("Prefiere ejemplos cotidianos antes que teoría"),
            weeklyQuestion = "¿Qué decisión hoy me daría más aire real?",
            weeklyQuestionUpdatedAt = 1234L,
            updatedAt = 1234L
        )

        val decoded = ThinkingMapCodec.decode(ThinkingMapCodec.encode(original))
        assertEquals(original.openThreads, decoded.openThreads)
        assertEquals(1, decoded.hypotheses.size)
        assertEquals(HypothesisStatus.CONFIRMED, decoded.hypotheses.first().status)
        assertEquals(original.weeklyQuestion, decoded.weeklyQuestion)
        assertEquals(original.preferredMetaphors, decoded.preferredMetaphors)
        assertTrue(ThinkingMapCodec.decode("{corrupt json").isEmpty)
    }

    @Test
    fun mergeDelta_dedupesAndNeverResurrectsDismissedHypothesis() {
        val dismissed = ThinkingHypothesis(
            id = "d1",
            text = "Siente que debe demostrar valor todo el tiempo con logros",
            status = HypothesisStatus.DISMISSED,
            updatedAt = 100L
        )
        val initial = LivingThinkingMap(hypotheses = listOf(dismissed))
        val delta = ThinkingMapDelta(
            newHypothesis = "Siente que debe demostrar valor todo el tiempo con logros",
            tensionPoleA = "Quiero descansar sin culpa",
            tensionPoleB = "Siento que si paro me quedo atrás",
            weeklyQuestion = "¿Dónde confundo valor propio con ritmo de productividad?"
        )

        val merged = ThinkingMapCodec.mergeDelta(initial, delta, nowMs = 5000L)
        assertEquals(HypothesisStatus.DISMISSED, merged.hypotheses.single().status)
        assertEquals(1, merged.tensions.size)
        assertEquals(delta.weeklyQuestion, merged.weeklyQuestion)
    }

    @Test
    fun freshnessTracking_marksUsedHypothesisAndLabelsRecentInPrompt() {
        val now = 1_000_000_000L
        val hyp = ThinkingHypothesis(
            id = "h1",
            text = "Cuando duerme poco interpreta la incertidumbre laboral como fracaso personal",
            status = HypothesisStatus.PROVISIONAL,
            timeHorizon = "presente",
            updatedAt = now - 10_000L
        )
        val map = LivingThinkingMap(hypotheses = listOf(hyp))
        val reply = "Me pregunto si el cansancio tras dormir poco está empujando esa lectura de fracaso personal frente a la incertidumbre laboral."

        val updated = ThinkingMapCodec.markFreshnessIfUsed(map, reply, nowMs = now)
        assertEquals(1, updated.hypotheses.single().mentionCount)
        assertEquals(now, updated.hypotheses.single().lastMentionedAt)

        val prompt = ThinkingMapCodec.formatForPrompt(updated, bodyMindSignal = "", nowMs = now + 60_000L)
        assertTrue(prompt.contains("ya mencionada hace poco: no repetir"))
    }

    @Test
    fun calibrationSignals_confirmDismissAndSaveStylePreference() {
        val hyp = ThinkingHypothesis(
            id = "h1",
            text = "Confunde pausa necesaria con quedarse atrás frente a otros",
            status = HypothesisStatus.PROVISIONAL
        )
        val map = LivingThinkingMap(hypotheses = listOf(hyp))
        val reply = "Parece que a veces confundes una pausa necesaria con quedarte atrás frente a otros."

        val clicked = ThinkingMapCodec.applyCalibration(map, CalibrationSignal.CLICKED, reply)
        assertEquals(HypothesisStatus.CONFIRMED, clicked.hypotheses.single().status)
        assertTrue(clicked.communicationNotes.isNotEmpty())

        val dismissed = ThinkingMapCodec.applyCalibration(map, CalibrationSignal.OFF_TRACK, reply)
        assertEquals(HypothesisStatus.DISMISSED, dismissed.hypotheses.single().status)

        val simpler = ThinkingMapCodec.applyCalibration(map, CalibrationSignal.SIMPLER_EXAMPLE, reply)
        assertTrue(simpler.communicationNotes.any { it.contains("ejemplos cotidianos simples") })
    }

    @Test
    fun socraticFilter_allowsQuestionsOnClearHeadedDaytimeLoop_suppressesWhenExhaustedOrLate() {
        val now = System.currentTimeMillis()
        val repeatedMsgs = listOf(
            ChatMessage(id = 1, role = "user", text = "Sigo pensando en la decisión laboral de esta semana", createdAt = now - 15 * 60_000L),
            ChatMessage(id = 2, role = "user", text = "La decisión laboral me tiene dando vueltas todavía", createdAt = now - 10 * 60_000L),
            ChatMessage(id = 3, role = "user", text = "No termino de aclarar esa decisión laboral", createdAt = now - 5 * 60_000L)
        )

        val daytimeClear = PersonalInsightEngine.assessFatigue(
            hourOfDay = 14,
            recentMessages = repeatedMsgs,
            currentUserText = "Quiero entender bien esta decisión laboral con calma y perspectiva",
            currentMoodKey = MoodQuadrant.SERENO.key,
            pace = CompanionPace.EQUILIBRADO
        )
        assertFalse("Daytime clear-headed topic repetition should allow Socratic questions", daytimeClear.shouldSuppressQuestions)

        val lateNightHeavy = PersonalInsightEngine.assessFatigue(
            hourOfDay = 2,
            recentMessages = repeatedMsgs,
            currentUserText = "otra vez la decisión laboral",
            currentMoodKey = MoodQuadrant.PESADO.key,
            pace = CompanionPace.EQUILIBRADO
        )
        assertTrue("Late-night heavy loop must suppress trailing questions", lateNightHeavy.shouldSuppressQuestions)
    }

    @Test
    fun repository_contextOmitsThinkingMapInAcuteAnxiety_includesBodyMindSignalInDepth() = runBlocking {
        val map = LivingThinkingMap(
            openThreads = listOf("Cómo tomar distancia sana de la autoexigencia"),
            weeklyQuestion = "¿Qué valor quiero priorizar este mes?"
        )
        prefs.update {
            it.copy(
                shareSummaryWithAi = true,
                thinkingMapJson = ThinkingMapCodec.encode(map)
            )
        }
        db.dao().upsertEntry(DailyEntry(dateKey = "2026-12-27", moodQuadrant = MoodQuadrant.PESADO.key, mood = 3, sleepHours = 5.0f))
        db.dao().upsertEntry(DailyEntry(dateKey = "2026-12-26", moodQuadrant = MoodQuadrant.PESADO.key, mood = 3, sleepHours = 5.2f))

        val acuteContext = repo.recentContextForAi(
            state = ConversationState.ANSIEDAD_AGUDA,
            facets = setOf(ContextFacet.ANXIETY_SOMATIC)
        )
        assertFalse("Acute anxiety context must exclude LivingThinkingMap", acuteContext.contains("MAPA VIVO"))
        assertFalse("Acute anxiety context must exclude weekly question", acuteContext.contains("Pregunta viva"))

        val deepContext = repo.recentContextForAi(
            state = ConversationState.PROFUNDIDAD_DECISION,
            facets = setOf(ContextFacet.SELF_CRITICISM)
        )
        assertTrue(deepContext.contains("MAPA VIVO DE PENSAMIENTO"))
        assertTrue(deepContext.contains("CRUCE CUERPO-MENTE"))
        assertTrue(deepContext.contains("¿Qué valor quiero priorizar este mes?"))
    }

    @Test
    fun backupExportImport_roundTripsThinkingMap_andLegacyImportPreservesCurrent() = runBlocking {
        val map = LivingThinkingMap(
            openThreads = listOf("Claridad sobre próximos proyectos"),
            weeklyQuestion = "¿Qué sí depende de mí hoy?"
        )
        prefs.update {
            it.copy(
                thinkingMapJson = ThinkingMapCodec.encode(map),
                autoUpdateThinkingMap = false
            )
        }
        val exported = repo.buildExportJson()
        assertTrue(exported.contains("thinkingMapJson"))
        assertTrue(exported.contains("autoUpdateThinkingMap"))

        prefs.resetAllKeepingDefaults()
        assertTrue(ThinkingMapCodec.decode(prefs.settings.value.thinkingMapJson).isEmpty)
        assertTrue(prefs.settings.value.autoUpdateThinkingMap)

        repo.importFromJson(exported)
        val restored = ThinkingMapCodec.decode(prefs.settings.value.thinkingMapJson)
        assertEquals("¿Qué sí depende de mí hoy?", restored.weeklyQuestion)
        assertFalse(prefs.settings.value.autoUpdateThinkingMap)

        // Legacy backup without thinkingMapJson must not wipe existing map
        val legacyJson = JSONObject().apply {
            put("app", "Remanso")
            put("dailyEntries", org.json.JSONArray())
        }.toString()
        repo.importFromJson(legacyJson)
        val afterLegacy = ThinkingMapCodec.decode(prefs.settings.value.thinkingMapJson)
        assertEquals("¿Qué sí depende de mí hoy?", afterLegacy.weeklyQuestion)
    }

    @Test
    fun similarText_doesNotMergeShortPhraseIntoLongDistinctHypothesis() {
        assertFalse(
            ThinkingMapCodec.similarText(
                "descanso culpa",
                "Cuando siente descanso aparecen dudas sobre culpa familiar y proyectos del futuro"
            )
        )
        assertTrue(
            ThinkingMapCodec.similarText(
                "Siente que debe demostrar valor todo el tiempo con logros",
                "Siente que debe demostrar valor todo el tiempo con logros"
            )
        )
    }

    @Test
    fun applyCalibration_doesNotMutateUnrelatedHypothesisSharingOnlyTwoWords() {
        val unrelated = ThinkingHypothesis(
            id = "u1",
            text = "Siente culpa al elegir descanso frente a expectativas laborales exigentes",
            status = HypothesisStatus.PROVISIONAL
        )
        val map = LivingThinkingMap(hypotheses = listOf(unrelated))
        val unrelatedReply = "El descanso con menos culpa ayuda a recuperar claridad física mañana por la mañana."

        val afterOffTrack = ThinkingMapCodec.applyCalibration(map, CalibrationSignal.OFF_TRACK, unrelatedReply)
        assertEquals(HypothesisStatus.PROVISIONAL, afterOffTrack.hypotheses.single().status)
        assertTrue(afterOffTrack.communicationNotes.isNotEmpty())
    }

    @Test
    fun markFreshnessIfUsed_doesNotTriggerFalseCooldownOnPartialOverlap() {
        val hyp = ThinkingHypothesis(
            id = "h1",
            text = "Cuando duerme poco interpreta reuniones difíciles trabajo proyecto semana como señal personal",
            status = HypothesisStatus.PROVISIONAL
        )
        val map = LivingThinkingMap(hypotheses = listOf(hyp))
        val reply = "Esta semana el trabajo y el proyecto fueron intensos, vale la pena respirar un poco."

        val updated = ThinkingMapCodec.markFreshnessIfUsed(map, reply, nowMs = 999_999L)
        assertEquals(0, updated.hypotheses.single().mentionCount)
        assertEquals(0L, updated.hypotheses.single().lastMentionedAt)
    }

    @Test
    fun optCleanString_ignoresJsonNullValues() {
        val obj = JSONObject("""{"a": null, "b": "  hola  ", "c": ""}""")
        assertEquals("", obj.optCleanString("a"))
        assertEquals("hola", obj.optCleanString("b"))
        assertEquals("", obj.optCleanString("c"))
        assertEquals("", obj.optCleanString("missing"))
    }

    @Test
    fun repository_shareSummaryOff_returnsEmptyContextOnNonCrisisTurns() = runBlocking {
        prefs.update {
            it.copy(
                shareSummaryWithAi = false,
                memorySummary = "Capítulo privado",
                groundedAnchorsJson = PreferencesStore.encodeGroundedAnchors(
                    listOf(com.example.data.GroundedAnchor(text = "Salir al aire un minuto"))
                ),
                thinkingMapJson = ThinkingMapCodec.encode(
                    LivingThinkingMap(weeklyQuestion = "¿Qué valor priorizar?")
                )
            )
        }
        db.dao().upsertEntry(DailyEntry(dateKey = "2026-12-27", moodQuadrant = MoodQuadrant.PESADO.key, mood = 3, sleepHours = 5.0f))

        val context = repo.recentContextForAi(
            state = ConversationState.CALMA_COTIDIANA,
            facets = setOf(ContextFacet.SLEEP_CIRCADIAN)
        )
        assertEquals("", context)
    }

    @Test
    fun consultationSummary_andQuestions_omitMelatoninWhenNotLogged() = runBlocking {
        db.dao().upsertEntry(DailyEntry(dateKey = "2026-12-27", moodQuadrant = MoodQuadrant.PESADO.key, mood = 3, sleepHours = 5.5f))
        db.dao().upsertEntry(DailyEntry(dateKey = "2026-12-26", moodQuadrant = MoodQuadrant.PESADO.key, mood = 3, sleepHours = 5.2f))

        val summary = repo.buildClinicalSummaryText()
        assertFalse("Summary must not assume melatonin when not logged", summary.contains("melatonina", ignoreCase = true))

        val entries = db.dao().getAllEntriesOnce()
        val report = com.example.domain.CircadianAnalytics.analyze(entries)
        val personalMap = PersonalInsightEngine.buildPersonalMap(entries, emptyList(), report)
        assertTrue(personalMap.consultationQuestions.none { it.contains("melatonina", ignoreCase = true) })

        // Once the user logs a melatonin note, it should be surfaced cleanly
        db.dao().upsertEntry(
            DailyEntry(
                dateKey = "2026-12-25",
                moodQuadrant = MoodQuadrant.PESADO.key,
                mood = 3,
                sleepHours = 5.5f,
                melatoninNote = "3mg a las 23:00"
            )
        )
        val summaryWithMel = repo.buildClinicalSummaryText()
        assertTrue(summaryWithMel.contains("melatonina", ignoreCase = true))
    }
}
