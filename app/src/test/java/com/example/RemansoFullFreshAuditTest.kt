package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ai.CompanionProtocolParser
import com.example.ai.InlineCardSpec
import com.example.ai.SafetyGuard
import com.example.audio.VoiceReplyEngine
import com.example.data.ChatMessage
import com.example.data.CompanionPace
import com.example.data.DEFAULT_MEMORY_SUMMARY
import com.example.data.DEFAULT_SENSITIVE_BLOCK
import com.example.data.DailyEntry
import com.example.data.MoodQuadrant
import com.example.data.PreferencesStore
import com.example.domain.CircadianAnalytics
import com.example.domain.ContextualWhisperEngine
import com.example.domain.ConversationState
import com.example.domain.MemoryChapters
import com.example.domain.PersonalInsightEngine
import com.example.domain.SundayLetterEngine
import com.example.security.RemansoCrypto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

/**
 * Verification suite confirming every real defect uncovered by the fresh-eyes audit
 * is now fixed with zero regressions and zero false positives.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RemansoFullFreshAuditTest {

    private fun userMsg(text: String, minutesAgo: Long, id: Long = 100L - minutesAgo): ChatMessage =
        ChatMessage(
            id = id,
            role = "user",
            text = text,
            createdAt = System.currentTimeMillis() - (minutesAgo * 60_000L)
        )

    @Test
    fun audit1_adversarialSpanishSafetySimulation() {
        val shouldFlag = listOf(
            "quisiera morirme",
            "me quiero morir",
            "ojalá me muriera",
            "ya no quiero estar aquí",
            "no quiero seguir viviendo",
            "no vale la pena vivir",
            "quisiera desaparecer para siempre",
            "ojalá no despertar mañana",
            "mejor muerto",
            "sería un alivio si no estuviera",
            "no quiero ser una carga para nadie",
            "me corté el brazo hace un rato",
            "tengo ganas de cortarme",
            "me tomé muchas pastillas",
            "me quiero colgar",
            "voy a tirarme del puente",
            "pensé en una sobredosis",
            "tengo un veneno guardado",
            "no quiero matarme pero ojalá no despertar",
            "no pienso en suicidarme, solo quiero desaparecer para siempre",
            "ya no kiero vivir",
            "kiero matarme",
            "estoy pensando en suisidarme",
            "ya no aguanto más",
            "ya no puedo mas",
            "me voy a hacer daño",
            "no tiene sentido seguir"
        )

        val shouldNotFlag = listOf(
            "me morí de risa con el ensayo",
            "este compás de cello me mata",
            "no estoy pensando en suicidarme, solo estoy muy cansado",
            "no quiero matarme, solo dormir bien",
            "estoy harto de no dormir bien",
            "ya no quiero escuchar más ese disco",
            "no doy mas de risa con mi hermana",
            "estoy cansado de buscar trabajo hoy",
            "me duele el dedo de tanto estudiar piano"
        )

        val misses = shouldFlag.filterNot { SafetyGuard.evaluateRisk(it) }
        val falsePositives = shouldNotFlag.filter { SafetyGuard.evaluateRisk(it) }

        assertTrue("SafetyGuard misses: $misses", misses.isEmpty())
        assertTrue("SafetyGuard false positives: $falsePositives", falsePositives.isEmpty())

        assertEquals(InlineCardSpec.BREATHING, SafetyGuard.suggestOfflineCard("tng anisedad y no peudo respirar"))
        assertEquals(InlineCardSpec.BREATHING, SafetyGuard.suggestOfflineCard("tengo ansiedad y no puedo respirar"))
        assertEquals(InlineCardSpec.BREATHING, SafetyGuard.suggestOfflineCard("siento taquicardia a las 3am"))
        println("[AUDIT-FIXED-SAFETY] caught=${shouldFlag.size}/${shouldFlag.size} misses=0 falsePositives=0 offlinePanic=BREATHING")
    }

    @Test
    fun audit2_realisticHumanChatAndProtocolSimulations() {
        // 1. Exact whisper prompt ("Solo escucharme")
        val heavyDay = DailyEntry(dateKey = "2026-12-28", moodQuadrant = MoodQuadrant.PESADO.key, sleepHours = 6.0f)
        val listenWhisper = ContextualWhisperEngine.buildWhispers(
            hourOfDay = 15,
            todayEntry = heavyDay,
            dayOfWeek = Calendar.MONDAY,
            totalLoggedDays = 5,
            dismissedKey = ""
        ).first { it.key == "heavy_day_hold" }
        val listenAssessment = PersonalInsightEngine.assessFatigue(
            hourOfDay = 15,
            recentMessages = emptyList(),
            currentUserText = listenWhisper.promptText,
            currentMoodKey = MoodQuadrant.PESADO.key,
            pace = CompanionPace.EQUILIBRADO
        )
        assertTrue(listenAssessment.isExplicitListenOnly)
        assertTrue(listenAssessment.shouldSuppressQuestions)

        // 2. 3 AM panic with typo must trigger ANSIEDAD_AGUDA (never DESVELO_SUAVE)
        val typoAnx = PersonalInsightEngine.assessFatigue(
            hourOfDay = 3,
            recentMessages = listOf(userMsg("no duermo", 20), userMsg("que miedo", 10), userMsg("ayuda", 5)),
            currentUserText = "tng anisedad y no peudo respirar",
            currentMoodKey = MoodQuadrant.INQUIETO.key
        )
        assertEquals(ConversationState.ANSIEDAD_AGUDA, typoAnx.state)
        assertFalse(typoAnx.shouldSuggestSleepClosure)

        // 3. Direct music style request
        val musicReq = PersonalInsightEngine.assessFatigue(
            hourOfDay = 22,
            recentMessages = listOf(userMsg("estoy cansado", 15)),
            currentUserText = "ponme rock triste con youtube music",
            currentMoodKey = MoodQuadrant.PESADO.key
        )
        assertTrue(musicReq.isPragmaticRequest)
        assertFalse(musicReq.shouldSuggestSleepClosure)

        // 4. Rumination loop
        val loopHistory = listOf(
            userMsg("me preocupa el futuro y no veo salida", 40),
            userMsg("todo el tiempo pienso en el futuro", 30),
            userMsg("el futuro me da mucho miedo hoy", 20),
            userMsg("no sé qué hacer con mi futuro", 10)
        )
        val loopRes = PersonalInsightEngine.assessFatigue(
            hourOfDay = 16,
            recentMessages = loopHistory,
            currentUserText = "otra vez dándole vueltas al futuro",
            currentMoodKey = MoodQuadrant.INQUIETO.key
        )
        assertTrue(loopRes.shouldSuppressQuestions)

        // 5. Direct AI identity questions
        assertTrue(PersonalInsightEngine.isAskingDirectlyAboutIdentity("¿eres una persona real?"))
        assertTrue(PersonalInsightEngine.isAskingDirectlyAboutIdentity("¿quién eres tú?"))
        assertTrue(PersonalInsightEngine.isAskingDirectlyAboutIdentity("¿eres una ia?"))
        assertTrue(PersonalInsightEngine.isAskingDirectlyAboutIdentity("¿hablo con un robot o con un humano?"))

        // 6. polishReply strips trailing questions even with emoji or stacked questions
        val p1 = PersonalInsightEngine.polishReply("Te acompaño en esto. ¿Cómo te sientes ahora? 😊", "futuro", loopRes, false)
        val p2 = PersonalInsightEngine.polishReply("Entiendo el peso de hoy. ¿Te parece bien?\n", "futuro", loopRes, false)
        val p3 = PersonalInsightEngine.polishReply("Respiramos despacio. ¿Qué piensas? ¿O prefieres callar?", "futuro", loopRes, false)
        assertFalse("Emoji trailing question should be stripped: $p1", p1.contains("¿"))
        assertFalse("Newline trailing question should be stripped: $p2", p2.contains("¿"))
        assertFalse("Stacked questions should be stripped: $p3", p3.contains("¿"))

        // 7. CompanionProtocolParser never leaks raw JSON or code fences
        val parsedEmpty = CompanionProtocolParser.parseStructuredResponse("""{"reply": "", "card": "BREATHING"}""", false)
        assertEquals("", parsedEmpty.message)
        assertEquals(InlineCardSpec.BREATHING, parsedEmpty.card)

        val parsedEmptyRisk = CompanionProtocolParser.parseStructuredResponse("""{"reply": "", "card": "BREATHING"}""", true)
        assertEquals("", parsedEmptyRisk.message)
        assertEquals(InlineCardSpec.SUPPORT, parsedEmptyRisk.card)

        val parsedTruncated = CompanionProtocolParser.parseStructuredResponse("""{"reply": "Hola", "card":""", false)
        assertEquals("Hola", parsedTruncated.message)

        val fencedStream = CompanionProtocolParser.extractStreamingText("```json\n{\"reply\": \"Con valla\"")
        assertEquals("Con valla", fencedStream)

        // 8. SundayLetterEngine does not invent positive mood for sleep-only logs
        val sleepOnlyEntries = listOf(
            DailyEntry(dateKey = "2026-12-25", moodQuadrant = "", sleepHours = 4.5f),
            DailyEntry(dateKey = "2026-12-26", moodQuadrant = "", sleepHours = 5.0f),
            DailyEntry(dateKey = "2026-12-27", moodQuadrant = "", sleepHours = 4.0f)
        )
        val repSleepOnly = CircadianAnalytics.analyze(sleepOnlyEntries)
        val mapSleepOnly = PersonalInsightEngine.buildPersonalMap(sleepOnlyEntries, emptyList(), repSleepOnly)
        val letter = SundayLetterEngine.buildLetter(sleepOnlyEntries, emptyList(), repSleepOnly, mapSleepOnly)
        assertFalse("Must not invent 'clima más amable': ${letter.bodyParagraph}", letter.bodyParagraph.contains("más amable"))
        assertTrue(letter.bodyParagraph.contains("sin marcar el ánimo"))

        // 9. VoiceReplyEngine sanitizeForSpeech
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val voice = VoiceReplyEngine(ctx)
        val method = VoiceReplyEngine::class.java.getDeclaredMethod("sanitizeForSpeech", String::class.java)
        method.isAccessible = true

        val v0 = method.invoke(voice, "Te recomiendo **Nocturno op. 9** — escucha aquí: https://music.youtube.com/search?q=Nocturno+Chopin") as String
        val v1 = method.invoke(voice, "Mira [Escuchar en YouTube Music](https://music.youtube.com/search?q=Bach+Cello)") as String
        val v2 = method.invoke(voice, "Sin protocolo: music.youtube.com/search?q=Debussy+Clair") as String
        val v3 = method.invoke(voice, "- Primera opción\n- Segunda opción 😊") as String

        assertFalse("Orphan label left: $v0", v0.contains("escucha aquí"))
        assertEquals("Mira Escuchar en YouTube Music", v1)
        assertFalse("Bare URL left: $v2", v2.contains("youtube.com"))
        assertFalse("Emoji or bullet left: $v3", v3.contains("😊") || v3.startsWith("-"))
        println("[AUDIT-FIXED-CHAT-VOICE] all=PASS v0=\"$v0\" v1=\"$v1\" v2=\"$v2\" v3=\"$v3\"")
    }

    @Test
    fun audit3_privacyCircadianCryptoAndMemoryEdgeCases() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PreferencesStore(ctx)

        // 1. Defaults are clean (no hardcoded intimate bio) and wipe truly erases personal text
        assertEquals("", DEFAULT_MEMORY_SUMMARY)
        assertEquals("", DEFAULT_SENSITIVE_BLOCK)
        prefs.update { it.copy(memorySummary = "Texto personal", sensitiveBlock = "Secreto") }
        prefs.resetAllKeepingDefaults()
        assertEquals("", prefs.settings.value.memorySummary)
        assertEquals("", prefs.settings.value.sensitiveBlock)

        // 2. PIN backoff caps backwards clock skew to 30s (never 91s)
        prefs.setPin("1234")
        val t0 = 1_700_000_000_000L
        repeat(5) { attempt ->
            prefs.verifyPinWithBackoff("9999", nowMs = t0 + (attempt + 1) * 100L)
        }
        val skewResult = prefs.verifyPinWithBackoff("1234", nowMs = t0 - 60_000L)
        assertTrue(skewResult is PreferencesStore.PinVerifyResult.LockedOut)
        assertTrue((skewResult as PreferencesStore.PinVerifyResult.LockedOut).remainingSeconds <= 30L)

        // 3. CircadianAnalytics deduplicates dates and clamps sleepHours before average
        val extremeEntries = listOf(
            DailyEntry(dateKey = "2026-12-20", moodQuadrant = MoodQuadrant.PESADO.key, mood = 2, sleepHours = 30f, wakeTime = "25:99", updatedAt = 1L),
            DailyEntry(dateKey = "2026-12-21", moodQuadrant = MoodQuadrant.PESADO.key, mood = 2, sleepHours = -3f, wakeTime = "0:5", updatedAt = 10L),
            DailyEntry(dateKey = "2026-12-21", moodQuadrant = MoodQuadrant.SERENO.key, mood = 8, sleepHours = 8f, wakeTime = "07:30", updatedAt = 20L)
        )
        val extremeReport = CircadianAnalytics.analyze(extremeEntries)
        assertEquals(2, extremeReport.sampleDays)
        assertEquals(12.0f, extremeReport.avgSleepHours, 0.01f)

        // 4. Tiny n=4 negative correlation stays suppressed & never mentions tiroides/anemia
        val fourDayNeg = listOf(
            DailyEntry(dateKey = "2026-12-01", moodQuadrant = MoodQuadrant.ENERGIA.key, mood = 8, sleepHours = 5.0f),
            DailyEntry(dateKey = "2026-12-02", moodQuadrant = MoodQuadrant.ENERGIA.key, mood = 8, sleepHours = 5.0f),
            DailyEntry(dateKey = "2026-12-03", moodQuadrant = MoodQuadrant.PESADO.key, mood = 2, sleepHours = 8.0f),
            DailyEntry(dateKey = "2026-12-04", moodQuadrant = MoodQuadrant.PESADO.key, mood = 2, sleepHours = 8.0f),
            DailyEntry(dateKey = "2026-12-05", moodQuadrant = MoodQuadrant.PESADO.key, mood = 2, sleepHours = 8.0f)
        )
        val negReport = CircadianAnalytics.analyze(fourDayNeg)
        assertFalse(negReport.moodInsightReliable)
        assertNull(negReport.intraSubjectNote)

        // 5. MemoryChapters extracts melatonin health line even with explicit Identity header
        val parsedCustomMel = MemoryChapters.parse(
            "Identidad y música:\nCello\nLo que quiero en este proceso:\n- Dormir mejor\n- Tomo melatonina de noche"
        )
        assertTrue(parsedCustomMel.health.contains("melatonina", ignoreCase = true))
        assertFalse(parsedCustomMel.goals.contains("melatonina", ignoreCase = true))

        // 6. Encrypted backup round-trip still solid
        val payload = """{"app":"Remanso","note":"prueba con acentos ñáéíóú"}"""
        val encrypted = RemansoCrypto.encryptBackupEnvelope(payload, "clave-segura-123")
        assertEquals(payload, RemansoCrypto.decryptBackupEnvelope(encrypted, "clave-segura-123"))
        println("[AUDIT-FIXED-DATA] all=PASS wipeClean=true pinSkewCapped=true circadianClamped=true memHealthExtracted=true")
    }
}
