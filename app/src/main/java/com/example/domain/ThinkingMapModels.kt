package com.example.domain

import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import java.util.Locale
import java.util.UUID

enum class HypothesisStatus(val key: String, val label: String) {
    PROVISIONAL("provisional", "En observación"),
    CONFIRMED("confirmada", "Confirmada"),
    DISMISSED("descartada", "Descartada");

    companion object {
        fun fromKey(raw: String?): HypothesisStatus =
            entries.firstOrNull { it.key == raw } ?: PROVISIONAL
    }
}

enum class CalibrationSignal(val key: String, val label: String) {
    CLICKED("clic", "Me hizo clic"),
    OFF_TRACK("no_es_por_ahi", "No es por ahí"),
    SIMPLER_EXAMPLE("ejemplo_simple", "Con ejemplo simple")
}

data class ThinkingHypothesis(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val status: HypothesisStatus = HypothesisStatus.PROVISIONAL,
    val evolutionNote: String = "",
    val timeHorizon: String = "presente",
    val updatedAt: Long = System.currentTimeMillis(),
    val lastMentionedAt: Long = 0L,
    val mentionCount: Int = 0
)

data class ActiveTension(
    val id: String = UUID.randomUUID().toString(),
    val poleA: String,
    val poleB: String,
    val contextNote: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val lastMentionedAt: Long = 0L
)

data class LivingThinkingMap(
    val openThreads: List<String> = emptyList(),
    val hypotheses: List<ThinkingHypothesis> = emptyList(),
    val tensions: List<ActiveTension> = emptyList(),
    val pastRoots: List<String> = emptyList(),
    val futureValues: List<String> = emptyList(),
    val preferredMetaphors: List<String> = emptyList(),
    val communicationNotes: List<String> = emptyList(),
    val weeklyQuestion: String = "",
    val weeklyQuestionUpdatedAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    val isEmpty: Boolean
        get() = openThreads.isEmpty() &&
            hypotheses.isEmpty() &&
            tensions.isEmpty() &&
            pastRoots.isEmpty() &&
            futureValues.isEmpty() &&
            preferredMetaphors.isEmpty() &&
            communicationNotes.isEmpty() &&
            weeklyQuestion.isBlank()
}

data class ThinkingMapDelta(
    val newOpenThread: String = "",
    val newHypothesis: String = "",
    val hypothesisEvolution: String = "",
    val hypothesisHorizon: String = "presente",
    val tensionPoleA: String = "",
    val tensionPoleB: String = "",
    val tensionNote: String = "",
    val pastRoot: String = "",
    val futureValue: String = "",
    val resonanceMetaphor: String = "",
    val weeklyQuestion: String = ""
) {
    val hasSubstance: Boolean
        get() = newOpenThread.isNotBlank() ||
            newHypothesis.isNotBlank() ||
            (tensionPoleA.isNotBlank() && tensionPoleB.isNotBlank()) ||
            pastRoot.isNotBlank() ||
            futureValue.isNotBlank() ||
            resonanceMetaphor.isNotBlank() ||
            weeklyQuestion.isNotBlank()

    fun summaryLine(): String = when {
        newHypothesis.isNotBlank() -> newHypothesis
        tensionPoleA.isNotBlank() && tensionPoleB.isNotBlank() -> "«$tensionPoleA» vs «$tensionPoleB»"
        weeklyQuestion.isNotBlank() -> weeklyQuestion
        newOpenThread.isNotBlank() -> newOpenThread
        futureValue.isNotBlank() -> futureValue
        pastRoot.isNotBlank() -> pastRoot
        resonanceMetaphor.isNotBlank() -> resonanceMetaphor
        else -> ""
    }
}

object ThinkingMapCodec {
    private const val FRESH_COOLDOWN_MS = 18L * 60L * 60L * 1000L // 18 hours
    private const val MAX_HYPOTHESES = 12
    private const val MAX_TENSIONS = 6
    private const val MAX_LIST_ITEMS = 8

    private val STOP_WORDS = setOf(
        "para", "pero", "como", "esta", "este", "esto", "todo", "nada", "solo", "sobre",
        "tengo", "siento", "quiero", "puedo", "mucho", "poco", "cuando", "donde", "porque",
        "estoy", "estaba", "eric", "remanso", "parece", "puede", "hacer", "sentir", "algo",
        "cada", "entre", "desde", "hasta", "sobre", "tiene", "tener", "siempre", "nunca",
        "creo", "saber", "mismo", "misma", "vida", "cosas", "parte", "ahora", "antes", "despues"
    )

    fun decode(rawJson: String): LivingThinkingMap {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty() || trimmed == "{}") return LivingThinkingMap()
        return try {
            val root = JSONObject(trimmed)
            val hypothesesArr = root.optJSONArray("hypotheses")
            val hypotheses = buildList {
                if (hypothesesArr != null) {
                    for (i in 0 until hypothesesArr.length()) {
                        val o = hypothesesArr.optJSONObject(i) ?: continue
                        val text = o.optString("text").trim()
                        if (text.isEmpty()) continue
                        add(
                            ThinkingHypothesis(
                                id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                                text = text.take(260),
                                status = HypothesisStatus.fromKey(o.optString("status")),
                                evolutionNote = o.optString("evolutionNote").trim().take(200),
                                timeHorizon = o.optString("timeHorizon", "presente").ifBlank { "presente" },
                                updatedAt = o.optLong("updatedAt", 0L),
                                lastMentionedAt = o.optLong("lastMentionedAt", 0L),
                                mentionCount = o.optInt("mentionCount", 0).coerceAtLeast(0)
                            )
                        )
                    }
                }
            }
            val tensionsArr = root.optJSONArray("tensions")
            val tensions = buildList {
                if (tensionsArr != null) {
                    for (i in 0 until tensionsArr.length()) {
                        val o = tensionsArr.optJSONObject(i) ?: continue
                        val a = o.optString("poleA").trim()
                        val b = o.optString("poleB").trim()
                        if (a.isEmpty() || b.isEmpty()) continue
                        add(
                            ActiveTension(
                                id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                                poleA = a.take(120),
                                poleB = b.take(120),
                                contextNote = o.optString("contextNote").trim().take(180),
                                updatedAt = o.optLong("updatedAt", 0L),
                                lastMentionedAt = o.optLong("lastMentionedAt", 0L)
                            )
                        )
                    }
                }
            }
            LivingThinkingMap(
                openThreads = decodeStringList(root.optJSONArray("openThreads"), 180),
                hypotheses = hypotheses.take(MAX_HYPOTHESES),
                tensions = tensions.take(MAX_TENSIONS),
                pastRoots = decodeStringList(root.optJSONArray("pastRoots"), 200),
                futureValues = decodeStringList(root.optJSONArray("futureValues"), 180),
                preferredMetaphors = decodeStringList(root.optJSONArray("preferredMetaphors"), 180),
                communicationNotes = decodeStringList(root.optJSONArray("communicationNotes"), 200),
                weeklyQuestion = root.optString("weeklyQuestion").trim().take(220),
                weeklyQuestionUpdatedAt = root.optLong("weeklyQuestionUpdatedAt", 0L),
                updatedAt = root.optLong("updatedAt", 0L)
            )
        } catch (_: Exception) {
            LivingThinkingMap()
        }
    }

    fun encode(map: LivingThinkingMap): String {
        val root = JSONObject().apply {
            put("openThreads", encodeStringList(map.openThreads.take(MAX_LIST_ITEMS)))
            put("hypotheses", JSONArray().apply {
                map.hypotheses.take(MAX_HYPOTHESES).forEach { h ->
                    put(
                        JSONObject().apply {
                            put("id", h.id)
                            put("text", h.text.trim().take(260))
                            put("status", h.status.key)
                            put("evolutionNote", h.evolutionNote.trim().take(200))
                            put("timeHorizon", h.timeHorizon.ifBlank { "presente" })
                            put("updatedAt", h.updatedAt)
                            put("lastMentionedAt", h.lastMentionedAt)
                            put("mentionCount", h.mentionCount)
                        }
                    )
                }
            })
            put("tensions", JSONArray().apply {
                map.tensions.take(MAX_TENSIONS).forEach { t ->
                    put(
                        JSONObject().apply {
                            put("id", t.id)
                            put("poleA", t.poleA.trim().take(120))
                            put("poleB", t.poleB.trim().take(120))
                            put("contextNote", t.contextNote.trim().take(180))
                            put("updatedAt", t.updatedAt)
                            put("lastMentionedAt", t.lastMentionedAt)
                        }
                    )
                }
            })
            put("pastRoots", encodeStringList(map.pastRoots.take(MAX_LIST_ITEMS)))
            put("futureValues", encodeStringList(map.futureValues.take(MAX_LIST_ITEMS)))
            put("preferredMetaphors", encodeStringList(map.preferredMetaphors.take(MAX_LIST_ITEMS)))
            put("communicationNotes", encodeStringList(map.communicationNotes.take(MAX_LIST_ITEMS)))
            put("weeklyQuestion", map.weeklyQuestion.trim().take(220))
            put("weeklyQuestionUpdatedAt", map.weeklyQuestionUpdatedAt)
            put("updatedAt", map.updatedAt)
        }
        return root.toString()
    }

    fun mergeDelta(
        current: LivingThinkingMap,
        delta: ThinkingMapDelta,
        nowMs: Long = System.currentTimeMillis()
    ): LivingThinkingMap {
        if (!delta.hasSubstance) return current

        val nextOpenThreads = mergeUniqueString(current.openThreads, delta.newOpenThread, MAX_LIST_ITEMS, 180)
        val nextPastRoots = mergeUniqueString(current.pastRoots, delta.pastRoot, MAX_LIST_ITEMS, 200)
        val nextFutureValues = mergeUniqueString(current.futureValues, delta.futureValue, MAX_LIST_ITEMS, 180)
        val nextMetaphors = mergeUniqueString(current.preferredMetaphors, delta.resonanceMetaphor, MAX_LIST_ITEMS, 180)

        val cleanHyp = delta.newHypothesis.trim().take(260)
        val nextHypotheses = if (cleanHyp.isNotEmpty()) {
            val matchIdx = current.hypotheses.indexOfFirst { similarText(it.text, cleanHyp) }
            if (matchIdx >= 0) {
                val existing = current.hypotheses[matchIdx]
                // Never resurrect a hypothesis that the user explicitly dismissed
                if (existing.status == HypothesisStatus.DISMISSED) {
                    current.hypotheses
                } else {
                    val evo = delta.hypothesisEvolution.trim().take(200).ifBlank { existing.evolutionNote }
                    val updated = existing.copy(
                        evolutionNote = evo,
                        updatedAt = nowMs
                    )
                    current.hypotheses.toMutableList().apply { set(matchIdx, updated) }
                }
            } else {
                val added = ThinkingHypothesis(
                    text = cleanHyp,
                    status = HypothesisStatus.PROVISIONAL,
                    evolutionNote = delta.hypothesisEvolution.trim().take(200),
                    timeHorizon = delta.hypothesisHorizon.trim().ifBlank { "presente" },
                    updatedAt = nowMs
                )
                (listOf(added) + current.hypotheses).take(MAX_HYPOTHESES)
            }
        } else {
            current.hypotheses
        }

        val poleA = delta.tensionPoleA.trim().take(120)
        val poleB = delta.tensionPoleB.trim().take(120)
        val nextTensions = if (poleA.isNotEmpty() && poleB.isNotEmpty()) {
            val alreadyExists = current.tensions.any {
                (similarText(it.poleA, poleA) && similarText(it.poleB, poleB)) ||
                    (similarText(it.poleA, poleB) && similarText(it.poleB, poleA))
            }
            if (alreadyExists) {
                current.tensions
            } else {
                val added = ActiveTension(
                    poleA = poleA,
                    poleB = poleB,
                    contextNote = delta.tensionNote.trim().take(180),
                    updatedAt = nowMs
                )
                (listOf(added) + current.tensions).take(MAX_TENSIONS)
            }
        } else {
            current.tensions
        }

        val cleanWeekly = delta.weeklyQuestion.trim().take(220)
        val nextWeekly = if (cleanWeekly.isNotEmpty()) cleanWeekly else current.weeklyQuestion
        val nextWeeklyTs = if (cleanWeekly.isNotEmpty()) nowMs else current.weeklyQuestionUpdatedAt

        return current.copy(
            openThreads = nextOpenThreads,
            hypotheses = nextHypotheses,
            tensions = nextTensions,
            pastRoots = nextPastRoots,
            futureValues = nextFutureValues,
            preferredMetaphors = nextMetaphors,
            weeklyQuestion = nextWeekly,
            weeklyQuestionUpdatedAt = nextWeeklyTs,
            updatedAt = nowMs
        )
    }

    /**
     * Records a one-tap calibration cue from Eric so future replies adapt smoothly to how he thinks.
     */
    fun applyCalibration(
        current: LivingThinkingMap,
        signal: CalibrationSignal,
        replySnippet: String,
        nowMs: Long = System.currentTimeMillis()
    ): LivingThinkingMap {
        val compactSnippet = replySnippet.replace(Regex("\\s+"), " ").trim().take(72)
        val note = when (signal) {
            CalibrationSignal.CLICKED ->
                if (compactSnippet.isNotEmpty()) "Resonó este enfoque: «$compactSnippet…»" else "Valora preguntas claras que conectan lo actual."
            CalibrationSignal.OFF_TRACK ->
                if (compactSnippet.isNotEmpty()) "Evitar insistir en: «$compactSnippet…»" else "No le hizo sentido el último enfoque; cambiar de ángulo."
            CalibrationSignal.SIMPLER_EXAMPLE ->
                "Prefiere ejemplos cotidianos simples y directos cuando un concepto se vuelve abstracto."
        }
        val nextNotes = mergeUniqueString(current.communicationNotes, note, MAX_LIST_ITEMS, 200)

        // Update status/freshness ONLY when a single hypothesis clearly matches the calibrated reply
        val nextHypotheses = if (replySnippet.isNotBlank()) {
            val replyTokens = significantTokens(replySnippet)
            val bestMatch = current.hypotheses
                .map { h ->
                    val hypTokens = significantTokens(h.text)
                    val overlap = tokenOverlapCount(hypTokens, replyTokens)
                    val ratio = if (hypTokens.isNotEmpty()) overlap.toFloat() / hypTokens.size.toFloat() else 0f
                    Triple(h.id, overlap, ratio)
                }
                .filter { (_, overlap, ratio) ->
                    overlap >= 4 || (overlap >= 3 && ratio >= 0.55f)
                }
                .maxByOrNull { (_, overlap, ratio) -> ratio * 10f + overlap }
            val targetId = bestMatch?.first
            if (targetId != null) {
                current.hypotheses.map { h ->
                    if (h.id == targetId) {
                        when (signal) {
                            CalibrationSignal.CLICKED -> h.copy(
                                status = if (h.status == HypothesisStatus.PROVISIONAL) HypothesisStatus.CONFIRMED else h.status,
                                lastMentionedAt = nowMs,
                                mentionCount = h.mentionCount + 1,
                                updatedAt = nowMs
                            )
                            CalibrationSignal.OFF_TRACK -> h.copy(
                                status = HypothesisStatus.DISMISSED,
                                lastMentionedAt = nowMs,
                                updatedAt = nowMs
                            )
                            CalibrationSignal.SIMPLER_EXAMPLE -> h.copy(lastMentionedAt = nowMs)
                        }
                    } else h
                }
            } else {
                current.hypotheses
            }
        } else current.hypotheses

        return current.copy(
            communicationNotes = nextNotes,
            hypotheses = nextHypotheses,
            updatedAt = nowMs
        )
    }

    /**
     * Lightweight anti-repetition tracker: marks hypotheses or tensions as recently mentioned
     * when the model actually drew on them in a reply, so future turns favor fresh angles.
     */
    fun markFreshnessIfUsed(
        current: LivingThinkingMap,
        replyText: String,
        nowMs: Long = System.currentTimeMillis()
    ): LivingThinkingMap {
        val replyTokens = significantTokens(replyText)
        if (replyTokens.size < 3) return current
        var changed = false

        val nextHypotheses = current.hypotheses.map { h ->
            if (h.status == HypothesisStatus.DISMISSED) return@map h
            val hypTokens = significantTokens(h.text)
            if (hypTokens.isEmpty()) return@map h
            val overlap = tokenOverlapCount(hypTokens, replyTokens)
            val ratio = overlap.toFloat() / hypTokens.size.toFloat()
            val clearlyReferenced = (overlap >= 4 && ratio >= 0.45f) ||
                (hypTokens.size in 3..4 && overlap >= 3 && ratio >= 0.70f)
            if (clearlyReferenced) {
                changed = true
                h.copy(lastMentionedAt = nowMs, mentionCount = h.mentionCount + 1)
            } else h
        }
        val nextTensions = current.tensions.map { t ->
            val tokensA = significantTokens(t.poleA)
            val tokensB = significantTokens(t.poleB)
            val overlapA = tokenOverlapCount(tokensA, replyTokens)
            val overlapB = tokenOverlapCount(tokensB, replyTokens)
            val ratioA = if (tokensA.isNotEmpty()) overlapA.toFloat() / tokensA.size.toFloat() else 0f
            val ratioB = if (tokensB.isNotEmpty()) overlapB.toFloat() / tokensB.size.toFloat() else 0f
            if (tokensA.size >= 2 && tokensB.size >= 2 &&
                overlapA >= 2 && overlapB >= 2 &&
                ratioA >= 0.50f && ratioB >= 0.50f
            ) {
                changed = true
                t.copy(lastMentionedAt = nowMs)
            } else t
        }
        return if (changed) {
            current.copy(hypotheses = nextHypotheses, tensions = nextTensions)
        } else current
    }

    /**
     * Renders a compact, freshness-aware snapshot of the living map for the AI system context.
     * Dismissed hypotheses are strictly excluded. Recently mentioned items carry a cooldown hint
     * so the model naturally seeks fresh insight instead of repeating itself.
     */
    fun formatForPrompt(
        map: LivingThinkingMap,
        bodyMindSignal: String = "",
        nowMs: Long = System.currentTimeMillis()
    ): String {
        val activeHyp = map.hypotheses.filter { it.status != HypothesisStatus.DISMISSED }
        val hasMapContent = !map.isEmpty && (
            activeHyp.isNotEmpty() ||
                map.openThreads.isNotEmpty() ||
                map.tensions.isNotEmpty() ||
                map.pastRoots.isNotEmpty() ||
                map.futureValues.isNotEmpty() ||
                map.preferredMetaphors.isNotEmpty() ||
                map.communicationNotes.isNotEmpty() ||
                map.weeklyQuestion.isNotBlank()
            )
        if (!hasMapContent && bodyMindSignal.isBlank()) return ""

        return buildString {
            if (bodyMindSignal.isNotBlank()) {
                append("CRUCE CUERPO-MENTE: ").append(bodyMindSignal.trim()).append("\n")
            }
            if (hasMapContent) {
                append("MAPA VIVO DE PENSAMIENTO (hipótesis editables por la persona; NO las recites — úsalas para conectar con tacto y criterio):\n")
                if (map.communicationNotes.isNotEmpty()) {
                    append("- Cómo piensa/entiende mejor: ")
                        .append(map.communicationNotes.take(4).joinToString(" | "))
                        .append("\n")
                }
                if (map.openThreads.isNotEmpty()) {
                    append("- Preguntas abiertas actuales: ")
                        .append(map.openThreads.take(3).joinToString(" | "))
                        .append("\n")
                }
                if (map.tensions.isNotEmpty()) {
                    append("- Tensiones activas: ")
                        .append(
                            map.tensions.take(3).joinToString(" | ") { t ->
                                val tag = if (t.lastMentionedAt > 0L && nowMs - t.lastMentionedAt < FRESH_COOLDOWN_MS) " [reciente]" else ""
                                "«${t.poleA}» vs «${t.poleB}»$tag"
                            }
                        )
                        .append("\n")
                }
                if (activeHyp.isNotEmpty()) {
                    val ordered = activeHyp
                        .sortedWith(
                            compareBy<ThinkingHypothesis> {
                                it.lastMentionedAt > 0L && nowMs - it.lastMentionedAt < FRESH_COOLDOWN_MS
                            }.thenByDescending { it.status == HypothesisStatus.CONFIRMED }
                                .thenByDescending { it.updatedAt }
                        )
                        .take(5)
                    append("- Hipótesis (${ordered.size}): ")
                        .append(
                            ordered.joinToString(" | ") { h ->
                                val statusTag = if (h.status == HypothesisStatus.CONFIRMED) "confirmada" else "tentativa"
                                val freshTag = if (h.lastMentionedAt > 0L && nowMs - h.lastMentionedAt < FRESH_COOLDOWN_MS) ", ya mencionada hace poco: no repetir" else ""
                                val evo = if (h.evolutionNote.isNotBlank()) " (antes->ahora: ${h.evolutionNote})" else ""
                                "[${h.timeHorizon}, $statusTag$freshTag] ${h.text}$evo"
                            }
                        )
                        .append("\n")
                }
                if (map.pastRoots.isNotEmpty()) {
                    append("- Raíces del pasado (solo si aclaran hoy): ")
                        .append(map.pastRoots.take(3).joinToString(" | "))
                        .append("\n")
                }
                if (map.futureValues.isNotEmpty()) {
                    append("- Valores y rumbo futuro: ")
                        .append(map.futureValues.take(3).joinToString(" | "))
                        .append("\n")
                }
                if (map.preferredMetaphors.isNotEmpty()) {
                    append("- Imágenes/metáforas propias que resonaron (úsalas con mesura, no repitas la misma): ")
                        .append(map.preferredMetaphors.take(3).joinToString(" | "))
                        .append("\n")
                }
                if (map.weeklyQuestion.isNotBlank()) {
                    append("- Pregunta viva de esta semana: «").append(map.weeklyQuestion).append("»\n")
                }
            }
        }.trim()
    }

    private fun decodeStringList(arr: JSONArray?, maxLen: Int): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val value = arr.optString(i).trim().take(maxLen)
                if (value.isNotEmpty() && none { similarText(it, value) }) {
                    add(value)
                }
            }
        }.take(MAX_LIST_ITEMS)
    }

    private fun encodeStringList(list: List<String>): JSONArray = JSONArray().apply {
        list.forEach { put(it.trim()) }
    }

    private fun mergeUniqueString(
        existing: List<String>,
        candidate: String,
        maxItems: Int,
        maxLen: Int
    ): List<String> {
        val clean = candidate.trim().take(maxLen)
        if (clean.isEmpty()) return existing
        if (existing.any { similarText(it, clean) }) return existing
        return (listOf(clean) + existing).take(maxItems)
    }

    private fun normalize(raw: String): String =
        Normalizer.normalize(raw.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun significantTokens(raw: String): Set<String> =
        normalize(raw)
            .split(" ")
            .filter { it.length >= 4 && it !in STOP_WORDS }
            .toSet()

    private fun tokenOverlapCount(a: Set<String>, b: Set<String>): Int =
        a.count { it in b }

    internal fun similarText(a: String, b: String): Boolean {
        val na = normalize(a)
        val nb = normalize(b)
        if (na == nb) return true
        val minLen = minOf(na.length, nb.length)
        val maxLen = maxOf(na.length, nb.length)
        if (minLen >= 20 && maxLen > 0 && minLen.toFloat() / maxLen.toFloat() >= 0.72f && (na in nb || nb in na)) {
            return true
        }
        val ta = significantTokens(na)
        val tb = significantTokens(nb)
        if (ta.size < 2 || tb.size < 2) return false
        val overlap = tokenOverlapCount(ta, tb)
        val union = ta.size + tb.size - overlap
        return union > 0 && overlap.toFloat() / union.toFloat() >= 0.65f
    }
}
