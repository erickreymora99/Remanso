package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.ai.GeminiCompanion
import com.example.data.ProfileImportResult
import com.example.data.ProfilePortableCodec
import com.example.data.RemansoSettings
import com.example.domain.ClinicalCategory
import com.example.domain.ClinicalScenarioCatalog
import com.example.domain.LivingThinkingMap
import com.example.domain.ThinkingHypothesis
import com.example.domain.ThinkingMapCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException
import java.net.SocketTimeoutException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RemansoVisualAndAuditRegressionTest {

    @Test
    fun profileImport_ignoresJsonNullLiteralsAndPreservesDefaults() {
        val current = RemansoSettings(
            userName = "Laura",
            preferredDomains = "naturaleza, cocina",
            memorySummary = "Contexto inicial"
        )
        val rawJson = """
            {
              "userName": null,
              "preferredDomains": null,
              "memorySummary": null,
              "sensitiveBlock": null
            }
        """.trimIndent()

        val result = ProfilePortableCodec.importProfileJson(rawJson, current)
        assertTrue("Expected Success, got $result", result is ProfileImportResult.Success)
        val updated = (result as ProfileImportResult.Success).updatedSettings
        assertFalse(updated.userName.equals("null", ignoreCase = true))
        assertEquals("Laura", updated.userName)
        assertEquals("naturaleza, cocina", updated.preferredDomains)
        assertEquals("Contexto inicial", updated.memorySummary)
        assertFalse(updated.sensitiveBlock.contains("null", ignoreCase = true))
    }

    @Test
    fun thinkingMapFormatForPrompt_containsNoHardcodedPersonalName() {
        val map = LivingThinkingMap(
            hypotheses = listOf(
                ThinkingHypothesis(id = "h1", text = "Cuando duerme menos de 6 h aumenta la autocrítica.")
            )
        )
        val prompt = ThinkingMapCodec.formatForPrompt(map)
        assertTrue(prompt.contains("MAPA VIVO DE PENSAMIENTO"))
        assertTrue(prompt.contains("editables por la persona"))
        assertFalse("Prompt must stay universal and not hardcode Eric", prompt.contains("Eric"))
    }

    @Test
    fun clinicalScenarioCatalog_hasCompleteRigorousEntriesAndAllCategories() {
        val all = ClinicalScenarioCatalog.all
        assertTrue(all.size >= 8)
        assertEquals(all.size, all.map { it.id }.toSet().size)
        ClinicalCategory.entries.forEach { cat ->
            assertTrue("Category ${cat.label} should have entries", ClinicalScenarioCatalog.byCategory(cat).isNotEmpty())
        }
        all.forEach { s ->
            assertTrue(s.frameworks.isNotEmpty())
            assertTrue(s.mechanism.length >= 60)
            assertTrue(s.evidenceSteps.size >= 3)
            assertTrue(s.whatMaintainsIt.isNotBlank())
            assertTrue(s.whenToConsult.isNotBlank())
            assertTrue(s.chatPrompt.isNotBlank())
        }
    }

    @Test
    fun clinicalScenarioCatalog_matchesSpanishSymptomsAndFramesAsHypothesis() {
        val panicMatch = ClinicalScenarioCatalog.suggestForText("Me empezó taquicardia y siento que me falta el aire")
        assertTrue(panicMatch.any { it.id == "activacion_autonomica" })

        val ruminationMatch = ClinicalScenarioCatalog.suggestForText("No puedo parar de pensar y darle vueltas en bucle")
        assertTrue(ruminationMatch.any { it.id == "rumiacion" })

        val insomniaMatch = ClinicalScenarioCatalog.suggestForText("Tengo insomnio y me despierto de madrugada")
        assertTrue(insomniaMatch.any { it.id == "insomnio_circadiano" })

        val anhedoniaMatch = ClinicalScenarioCatalog.suggestForText("Siento anhedonia y vacío, nada me motiva")
        assertTrue(anhedoniaMatch.any { it.id == "anhedonia" })

        val dissociationMatch = ClinicalScenarioCatalog.suggestForText("Siento desrealización y piloto automático")
        assertTrue(dissociationMatch.any { it.id == "disociacion_congelamiento" })

        val promptContext = ClinicalScenarioCatalog.toPromptContext("Tengo ansiedad anticipatoria por la reunión")
        assertTrue(promptContext.contains("Hipótesis orientativa"))
        assertTrue(promptContext.contains("Ansiedad anticipatoria"))
    }

    @Test
    fun geminiCompanion_circuitBreakerAndErrorClassification() {
        val companion = GeminiCompanion(ApplicationProvider.getApplicationContext())
        assertTrue(companion.isTransientAiFailure(IOException("connection reset")))
        assertFalse(companion.isTransientAiFailure(IllegalStateException("App Check rejected 403")))

        val baseTime = 1_000_000L
        assertFalse(companion.isPrimaryInCooldown(baseTime))
        companion.recordPrimaryTransientFailure(baseTime)
        assertFalse("First transient failure should not open circuit", companion.isPrimaryInCooldown(baseTime))
        companion.recordPrimaryTransientFailure(baseTime)
        assertTrue("Second transient failure should open 90s circuit", companion.isPrimaryInCooldown(baseTime + 30_000L))
        assertFalse("Circuit should close after cooldown", companion.isPrimaryInCooldown(baseTime + 95_000L))

        companion.recordPrimaryTransientFailure(baseTime)
        companion.recordPrimarySuccess()
        assertFalse(companion.isPrimaryInCooldown(baseTime + 1_000L))

        val timeoutMsg = companion.describeError(SocketTimeoutException("timeout"))
        assertTrue(timeoutMsg.contains("tardó más de lo normal"))
        val appCheckMsg = companion.describeError(IllegalStateException("403 app check"))
        assertTrue(appCheckMsg.contains("403"))
    }
}
