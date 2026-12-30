package com.example

import com.example.ai.CompanionProtocolParser
import com.example.ai.InlineCardSpec
import com.example.ai.SafetyGuard
import com.example.data.DailyEntry
import com.example.data.MoodQuadrant
import com.example.domain.CircadianAnalytics
import com.example.security.RemansoCrypto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RemansoEngineeringTest {

    @Test
    fun pinHashingUsesRandomSaltAndConstantTimeVerify() {
        val (h1, s1) = RemansoCrypto.createPinRecord("4829")
        val (h2, s2) = RemansoCrypto.createPinRecord("4829")
        assertNotEquals(s1, s2)
        assertNotEquals(h1, h2)
        assertTrue(RemansoCrypto.verifyPinRecord("4829", h1, s1))
        assertFalse(RemansoCrypto.verifyPinRecord("4820", h1, s1))
    }

    @Test
    fun pinLockoutFollowsExponentialBackoff() {
        assertEquals(0L, RemansoCrypto.computeLockoutMillis(0))
        assertEquals(0L, RemansoCrypto.computeLockoutMillis(4))
        assertEquals(30_000L, RemansoCrypto.computeLockoutMillis(5))
        assertEquals(120_000L, RemansoCrypto.computeLockoutMillis(6))
        assertEquals(300_000L, RemansoCrypto.computeLockoutMillis(7))
        assertEquals(900_000L, RemansoCrypto.computeLockoutMillis(8))
    }

    @Test
    fun encryptedBackupEnvelopeRoundTripsAndRejectsWrongPassphrase() {
        val original = """{"app":"Remanso","note":"dato íntimo"}"""
        val envelope = RemansoCrypto.encryptBackupEnvelope(original, "clave_segura_99")
        assertFalse(envelope.contains("dato íntimo"))
        assertEquals(original, RemansoCrypto.decryptBackupEnvelope(envelope, "clave_segura_99"))

        var threw = false
        try {
            RemansoCrypto.decryptBackupEnvelope(envelope, "otra_clave_mal")
        } catch (_: Exception) {
            threw = true
        }
        assertTrue("Wrong passphrase must fail GCM authentication", threw)
    }

    @Test
    fun safetyGuardHandlesAccentsIndirectPhrasesAndNegations() {
        assertTrue(SafetyGuard.evaluateRisk("A veces siento que ya no quiero seguir así"))
        assertTrue(SafetyGuard.evaluateRisk("Ojalá no despertar mañana"))
        assertTrue(SafetyGuard.evaluateRisk("No pienso en nada más que hacerme daño"))
        // Mixed negation clause MUST NOT suppress another real high-risk clause in the same message
        assertTrue(SafetyGuard.evaluateRisk("No quiero matarme, pero ojalá no despertar mañana"))
        assertTrue(SafetyGuard.evaluateRisk("No estoy pensando en suicidarme, solo quiero desaparecer para siempre"))
        assertTrue(SafetyGuard.evaluateRisk("Siento que soy una carga para todos y ya no doy más"))
        assertFalse(SafetyGuard.evaluateRisk("Hoy dormí mal y estudié piano"))
        assertFalse(SafetyGuard.evaluateRisk("No estoy pensando en suicidarme, solo estoy cansado"))
        assertEquals(InlineCardSpec.BREATHING, SafetyGuard.suggestOfflineCard("Tengo pánico y el pecho apretado"))
        assertEquals(InlineCardSpec.CIRCADIAN, SafetyGuard.suggestOfflineCard("Otra madrugada con insomnio"))
    }

    @Test
    fun companionProtocolSanitizesInvalidCardsAndStreamsCleanText() {
        val ok = CompanionProtocolParser.parseStructuredResponse(
            """{"reply":"Te escucho, Eric.","card":"CIRCADIAN"}""",
            userRiskDetected = false
        )
        assertEquals("Te escucho, Eric.", ok.message)
        assertEquals(InlineCardSpec.CIRCADIAN, ok.card)

        val unknownCard = CompanionProtocolParser.parseStructuredResponse(
            """{"reply":"Aquí estoy.","card":"INVENTED_TOOL"}""",
            userRiskDetected = false
        )
        assertEquals(InlineCardSpec.NONE, unknownCard.card)

        val riskOverride = CompanionProtocolParser.parseStructuredResponse(
            """{"reply":"Quédate un momento conmigo.","card":""}""",
            userRiskDetected = true
        )
        assertEquals(InlineCardSpec.SUPPORT, riskOverride.card)
        assertTrue(riskOverride.safetyTriggered)

        val partial = CompanionProtocolParser.extractStreamingText("""{"reply":"Hola, Eric\n¿Cómo""")
        assertEquals("Hola, Eric\n¿Cómo", partial)
    }

    @Test
    fun circadianAnalyticsComputesRegularityAndSuppressesSmallSamples() {
        val tiny = listOf(
            DailyEntry(dateKey = "2026-12-20", sleepHours = 7f, wakeTime = "07:30", moodQuadrant = MoodQuadrant.SERENO.key, mood = 7),
            DailyEntry(dateKey = "2026-12-21", sleepHours = 6.5f, wakeTime = "07:45", moodQuadrant = MoodQuadrant.PESADO.key, mood = 3)
        )
        val tinyReport = CircadianAnalytics.analyze(tiny)
        assertNull(tinyReport.regularityScore)
        assertFalse(tinyReport.moodInsightReliable)
        assertNull(tinyReport.intraSubjectNote)

        val steady = listOf(
            DailyEntry(dateKey = "2026-12-18", sleepHours = 7.5f, wakeTime = "07:30", sunlightDone = true, moodQuadrant = MoodQuadrant.SERENO.key, mood = 7),
            DailyEntry(dateKey = "2026-12-19", sleepHours = 7.5f, wakeTime = "07:35", sunlightDone = true, moodQuadrant = MoodQuadrant.ENERGIA.key, mood = 8),
            DailyEntry(dateKey = "2026-12-20", sleepHours = 5.0f, wakeTime = "07:40", sunlightDone = false, moodQuadrant = MoodQuadrant.PESADO.key, mood = 2),
            DailyEntry(dateKey = "2026-12-21", sleepHours = 5.2f, wakeTime = "07:30", sunlightDone = false, moodQuadrant = MoodQuadrant.PESADO.key, mood = 2),
            DailyEntry(dateKey = "2026-12-22", sleepHours = 8.0f, wakeTime = "07:35", sunlightDone = true, moodQuadrant = MoodQuadrant.SERENO.key, mood = 7)
        )
        val report = CircadianAnalytics.analyze(steady)
        assertEquals(3, report.sunlightDays)
        assertTrue((report.regularityScore ?: 0) >= 90)
        assertEquals(1.0f, report.quadrantDensities[MoodQuadrant.SERENO])
        assertEquals(1.0f, report.quadrantDensities[MoodQuadrant.PESADO])
    }

    @Test
    fun circularWakeStatsHandleMidnightWrapAround() {
        val inverted = listOf(
            DailyEntry(dateKey = "2026-12-20", sleepHours = 7f, wakeTime = "23:50", moodQuadrant = MoodQuadrant.SERENO.key, mood = 6),
            DailyEntry(dateKey = "2026-12-21", sleepHours = 7f, wakeTime = "00:00", moodQuadrant = MoodQuadrant.SERENO.key, mood = 6),
            DailyEntry(dateKey = "2026-12-22", sleepHours = 7f, wakeTime = "00:10", moodQuadrant = MoodQuadrant.SERENO.key, mood = 6)
        )
        val report = CircadianAnalytics.analyze(inverted)
        assertEquals(20, report.wakeSpreadMinutes)
        assertTrue("Circular SD around midnight should be small (~8 min), got ${report.wakeStdDevMinutes}", (report.wakeStdDevMinutes ?: 999) <= 12)
        assertTrue((report.regularityScore ?: 0) >= 90)
    }
}
