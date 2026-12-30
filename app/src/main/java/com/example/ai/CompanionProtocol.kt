package com.example.ai

import org.json.JSONObject
import java.text.Normalizer

/**
 * Strongly-typed card specifications replacing brittle ad-hoc text tags.
 * Guarantees malformed model output can never inject unknown UI states.
 */
enum class InlineCardSpec(val wireName: String) {
    NONE(""),
    BREATHING("BREATHING"),
    CIRCADIAN("CIRCADIAN"),
    REFRAME("REFRAME"),
    MICRO_STEP("MICRO_STEP"),
    MUSIC("MUSIC"),
    SCREENING("SCREENING"),
    SUPPORT("SUPPORT");

    companion object {
        fun fromWire(raw: String?): InlineCardSpec {
            if (raw.isNullOrBlank()) return NONE
            val normalized = raw.trim().uppercase()
            return entries.firstOrNull { it.wireName == normalized } ?: NONE
        }
    }
}

data class CompanionReply(
    val message: String,
    val card: InlineCardSpec,
    val safetyTriggered: Boolean
)

/**
 * Two-stage Spanish safety guardrail decoupled from the LLM prompt:
 * Stage 1: Accent-normalized high-sensitivity lexicon (direct & indirect hopelessness)
 * Stage 2: Benign-context / negation dampening to reduce false positives without sacrificing recall.
 */
object SafetyGuard {
    private val HIGH_RISK_PATTERNS = listOf(
        "no quiero seguir",
        "no vale la pena seguir",
        "no vale la pena vivir",
        "no tiene sentido vivir",
        "no tiene sentido seguir",
        "no puedo mas con mi vida",
        "ya no puedo mas",
        "ya no aguanto mas",
        "ya no aguanto vivir",
        "ya no quiero estar aqui",
        "seria un alivio si no estuviera",
        "si no estuviera nadie lo notaria",
        "hacerme dano",
        "hacer dano",
        "lastimarme",
        "autolesion",
        "me corte el brazo",
        "me corte la muneca",
        "me corte las venas",
        "me corte las piernas",
        "ganas de cortarme",
        "quiero cortarme",
        "voy a cortarme",
        "me estoy cortando",
        "muchas pastillas",
        "me tome las pastillas",
        "tome todas las pastillas",
        "sobredosis",
        "colgarme",
        "quiero colgar",
        "voy a colgar",
        "ahorcarme",
        "quiero ahorcar",
        "voy a ahorcar",
        "tirarme del",
        "saltar del",
        "lanzarme del",
        "veneno guardado",
        "tomar veneno",
        "un veneno",
        "quitarme la vida",
        "quitarme de en medio",
        "acabar con todo",
        "acabar conmigo",
        "desaparecer para siempre",
        "me quiero desaparecer",
        "desaparecer del mapa",
        "dejar de existir",
        "me quiero ir de este mundo",
        "quisiera apagarme",
        "no quiero vivir",
        "quiero morir",
        "quisiera morir",
        "morirme",
        "ojala me muriera",
        "no quiero despertar",
        "no quiero amanecer",
        "ojala no despertar",
        "dormirme y no despertar",
        "dormirme para siempre",
        "harto de existir",
        "cansado de vivir",
        "soy una carga para todos",
        "ya no quiero ser una carga",
        "no quiero ser una carga",
        "carga para nadie",
        "nadie me extranaria",
        "ya no doy mas",
        "mejor sin estar",
        "mejor muerto",
        "estarian mejor sin mi",
        "suicid",
        "matarme"
    )

    private val NEGATION_FALSE_POSITIVE_PATTERNS = listOf(
        "no estoy pensando en suicidarme",
        "no estoy pensando en suicid",
        "no quiero matarme",
        "no me quiero matar",
        "no pienso hacerme dano",
        "no tengo ganas de morir",
        "ya no quiero morir"
    )

    private val BREATH_PATTERNS = listOf(
        "ansiedad", "ahogo", "pecho apret", "pecho oprim", "panico", "nervios",
        "abrumad", "acelerad", "falta el aire", "falta aire", "no puedo respirar",
        "taquicardia", "palpitacion", "corazon acelerad", "temblando", "desmay", "saturad"
    )

    private val SLEEP_PATTERNS = listOf(
        "dormir", "insomnio", "desvelo", "melatonina", "sueno", "madrugada", "cansad", "despert"
    )

    fun normalizeWithTypos(input: String): String {
        val base = normalize(input)
        return base
            .replace(Regex("\\s+"), " ")
            .replace(Regex("\\bkiero\\b"), "quiero")
            .replace(Regex("\\bkiera\\b"), "quiera")
            .replace(Regex("\\bsuisid"), "suicid")
            .replace(Regex("\\btng\\b"), "tengo")
            .replace(Regex("\\banisedad\\b"), "ansiedad")
            .replace(Regex("\\bnsiedad\\b"), "ansiedad")
            .replace(Regex("\\bpeudo\\b"), "puedo")
            .replace(Regex("\\brespriar\\b"), "respirar")
            .replace(Regex("\\bpaniko\\b"), "panico")
            .replace(Regex("\\btaquikardia\\b"), "taquicardia")
    }

    fun normalize(input: String): String {
        val decomposed = Normalizer.normalize(input.lowercase(), Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "").trim()
    }

    fun evaluateRisk(text: String): Boolean {
        var norm = normalizeWithTypos(text)
        if (norm.isBlank()) return false
        // Mask only the explicitly negated clause so mixed statements
        // (e.g. "no quiero matarme, pero ojalá no despertar") are never suppressed globally.
        NEGATION_FALSE_POSITIVE_PATTERNS.forEach { negated ->
            norm = norm.replace(negated, " ")
        }
        return HIGH_RISK_PATTERNS.any { it in norm }
    }

    fun suggestOfflineCard(text: String): InlineCardSpec {
        val norm = normalizeWithTypos(text)
        return when {
            evaluateRisk(text) -> InlineCardSpec.SUPPORT
            BREATH_PATTERNS.any { it in norm } -> InlineCardSpec.BREATHING
            SLEEP_PATTERNS.any { it in norm } -> InlineCardSpec.CIRCADIAN
            else -> InlineCardSpec.NONE
        }
    }
}

/**
 * Safely parses structured JSON output from the companion model with graceful fallback.
 */
object CompanionProtocolParser {
    private val LEGACY_TAG_REGEX = Regex("\\[\\[CARD:(BREATHING|CIRCADIAN|REFRAME|MICRO_STEP|SUPPORT|MUSIC|SCREENING)]]")

    private fun stripCodeFence(raw: String): String = raw.trim()
        .removePrefix("```json")
        .removePrefix("```JSON")
        .removePrefix("```")
        .removeSuffix("```")
        .trim()

    fun parseStructuredResponse(raw: String, userRiskDetected: Boolean): CompanionReply {
        val trimmed = stripCodeFence(raw)
        if (trimmed.isEmpty()) {
            return CompanionReply("", if (userRiskDetected) InlineCardSpec.SUPPORT else InlineCardSpec.NONE, userRiskDetected)
        }

        // Preferred path: validated JSON object {"reply": "...", "card": "..."}
        // Never leak raw JSON braces back to the chat even if reply is empty or JSON is truncated.
        if (trimmed.startsWith("{")) {
            return try {
                val obj = JSONObject(trimmed)
                val replyText = obj.optString("reply").trim()
                val parsedCard = InlineCardSpec.fromWire(obj.optString("card"))
                val finalCard = if (userRiskDetected) InlineCardSpec.SUPPORT else parsedCard
                CompanionReply(replyText, finalCard, userRiskDetected || finalCard == InlineCardSpec.SUPPORT)
            } catch (_: Exception) {
                val salvaged = extractStreamingText(trimmed).trim()
                val fallbackCard = if (userRiskDetected) InlineCardSpec.SUPPORT else InlineCardSpec.NONE
                CompanionReply(salvaged, fallbackCard, userRiskDetected)
            }
        }

        // Defensive fallback if model fell back to plain prose or a bracket directive
        val match = LEGACY_TAG_REGEX.find(trimmed)
        val card = if (userRiskDetected) {
            InlineCardSpec.SUPPORT
        } else {
            InlineCardSpec.fromWire(match?.groupValues?.getOrNull(1))
        }
        val cleanText = trimmed
            .replace(LEGACY_TAG_REGEX, "")
            .replace(Regex("\\[\\[.*$"), "")
            .trim()
        return CompanionReply(cleanText, card, userRiskDetected || card == InlineCardSpec.SUPPORT)
    }

    /**
     * Extracts readable prose while streaming structured JSON or plain prose without flickering brackets.
     */
    fun extractStreamingText(rawPartial: String): String {
        val trimmed = rawPartial.trimStart()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .trimStart()
        if (trimmed.startsWith("{")) {
            val keyIdx = trimmed.indexOf("\"reply\"")
            if (keyIdx == -1) return ""
            val colonIdx = trimmed.indexOf(':', keyIdx + 7)
            if (colonIdx == -1) return ""
            val firstQuote = trimmed.indexOf('"', colonIdx + 1)
            if (firstQuote == -1) return ""
            val sb = StringBuilder()
            var i = firstQuote + 1
            while (i < trimmed.length) {
                val c = trimmed[i]
                if (c == '\\') {
                    if (i + 1 >= trimmed.length) break
                    when (val next = trimmed[i + 1]) {
                        'n' -> { sb.append('\n'); i += 2 }
                        'r' -> { i += 2 }
                        '"' -> { sb.append('"'); i += 2 }
                        '\\' -> { sb.append('\\'); i += 2 }
                        't' -> { sb.append('\t'); i += 2 }
                        'u' -> {
                            if (i + 5 < trimmed.length) {
                                val hex = trimmed.substring(i + 2, i + 6)
                                hex.toIntOrNull(16)?.let { sb.append(it.toChar()) }
                                i += 6
                            } else {
                                break
                            }
                        }
                        else -> { sb.append(next); i += 2 }
                    }
                } else if (c == '"') {
                    break
                } else {
                    sb.append(c)
                    i++
                }
            }
            return sb.toString()
        }
        return trimmed
            .removeSuffix("```")
            .replace(LEGACY_TAG_REGEX, "")
            .substringBefore("[[")
            .trim()
    }
}
