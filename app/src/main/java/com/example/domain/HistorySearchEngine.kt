package com.example.domain

import com.example.data.ChatMessage
import com.example.data.DailyEntry
import com.example.data.GroundedAnchor
import com.example.data.MoodQuadrant
import com.example.data.ThoughtRecord
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class HistoryFilter(val label: String) {
    ALL("Todo"),
    CHAT("Chat"),
    ANCHOR("Anclas"),
    THOUGHT("Notas"),
    DAY("Días")
}

data class HistorySearchHit(
    val id: String,
    val category: HistoryFilter,
    val title: String,
    val snippet: String,
    val dateLabel: String,
    val timestampMs: Long,
    val reflectPrompt: String
)

/**
 * Pure, accent-insensitive on-device search across the user's private journal history:
 * conversations, grounded anchors, thought records, and daily mood entries.
 */
object HistorySearchEngine {

    private fun dateLabelFromMs(ms: Long): String {
        if (ms <= 0L) return ""
        return SimpleDateFormat("d MMM", Locale.forLanguageTag("es")).format(Date(ms))
    }

    private fun buildSnippet(text: String, query: String, maxLen: Int = 132): String {
        val clean = text.replace('\n', ' ').replace(Regex("\\s+"), " ").trim()
        if (clean.length <= maxLen || query.isBlank()) {
            return if (clean.length <= maxLen) clean else clean.take(maxLen - 1).trimEnd() + "…"
        }
        val normClean = ConversationMemory.normalize(clean)
        val normQuery = ConversationMemory.normalize(query)
        val idx = normClean.indexOf(normQuery)
        if (idx < 0) return clean.take(maxLen - 1).trimEnd() + "…"

        val half = (maxLen - normQuery.length) / 2
        val start = (idx - half).coerceAtLeast(0)
        val end = (start + maxLen).coerceAtMost(clean.length)
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < clean.length) "…" else ""
        return prefix + clean.substring(start, end).trim() + suffix
    }

    fun search(
        query: String,
        filter: HistoryFilter = HistoryFilter.ALL,
        messages: List<ChatMessage>,
        anchors: List<GroundedAnchor>,
        thoughts: List<ThoughtRecord>,
        dailyEntries: List<DailyEntry>,
        limit: Int = 40
    ): List<HistorySearchHit> {
        val rawQuery = query.trim()
        val normQuery = ConversationMemory.normalize(rawQuery)
        val queryTokens = normQuery.split(' ').filter { it.length >= 2 }

        fun matches(haystack: String): Boolean {
            if (normQuery.isBlank()) return true
            val normHaystack = ConversationMemory.normalize(haystack)
            if (normHaystack.contains(normQuery)) return true
            return queryTokens.isNotEmpty() && queryTokens.all { normHaystack.contains(it) }
        }

        val hits = mutableListOf<HistorySearchHit>()

        if (filter == HistoryFilter.ALL || filter == HistoryFilter.CHAT) {
            messages.filter { it.role != "divider" && it.text.isNotBlank() }.forEach { msg ->
                if (matches(msg.text)) {
                    val isUser = msg.role == "user"
                    val snippet = buildSnippet(msg.text, rawQuery)
                    hits += HistorySearchHit(
                        id = "chat_${msg.id}",
                        category = HistoryFilter.CHAT,
                        title = if (isUser) "Lo que escribiste" else "Respuesta en Remanso",
                        snippet = snippet,
                        dateLabel = dateLabelFromMs(msg.createdAt),
                        timestampMs = msg.createdAt,
                        reflectPrompt = "Estaba recordando esto del ${dateLabelFromMs(msg.createdAt)}: «${snippet.take(120)}». Ayúdame a mirarlo desde hoy."
                    )
                }
            }
        }

        if (filter == HistoryFilter.ALL || filter == HistoryFilter.ANCHOR) {
            anchors.forEach { anchor ->
                if (matches("${anchor.text} ${anchor.sourceTag}")) {
                    val snippet = buildSnippet(anchor.text, rawQuery)
                    hits += HistorySearchHit(
                        id = "anchor_${anchor.id}",
                        category = HistoryFilter.ANCHOR,
                        title = "Ancla personal",
                        snippet = snippet,
                        dateLabel = dateLabelFromMs(anchor.createdAt),
                        timestampMs = anchor.createdAt,
                        reflectPrompt = "Quiero retomar esta ancla que guardé: «${snippet.take(120)}»."
                    )
                }
            }
        }

        if (filter == HistoryFilter.ALL || filter == HistoryFilter.THOUGHT) {
            thoughts.forEach { tr ->
                val combined = "${tr.thought} ${tr.evidenceFor} ${tr.evidenceAgainst} ${tr.balancedThought} ${tr.patternTag}"
                if (matches(combined)) {
                    val summary = tr.balancedThought.ifBlank { tr.thought }
                    hits += HistorySearchHit(
                        id = "thought_${tr.id}",
                        category = HistoryFilter.THOUGHT,
                        title = tr.patternTag.ifBlank { "Nota de pensamiento" },
                        snippet = buildSnippet(summary, rawQuery),
                        dateLabel = dateLabelFromMs(tr.createdAt),
                        timestampMs = tr.createdAt,
                        reflectPrompt = "Revisé una nota sobre «${tr.thought.take(80)}». ¿Cómo se siente ahora?"
                    )
                }
            }
        }

        if (filter == HistoryFilter.ALL || filter == HistoryFilter.DAY) {
            dailyEntries.forEach { entry ->
                val quadrantLabel = MoodQuadrant.fromKey(entry.moodQuadrant)?.label.orEmpty()
                val wakeLabel = entry.wakeTime
                val combined = "${entry.dateKey} $quadrantLabel $wakeLabel ${entry.didToday} ${entry.trigger} ${entry.whatHelped} ${if (entry.sunlightDone) "luz natural sol" else ""}"
                if (matches(combined)) {
                    val details = buildList {
                        if (quadrantLabel.isNotBlank()) add(quadrantLabel)
                        if (entry.sleepHours > 0f) add("Sueño ${entry.sleepHours}h")
                        if (entry.sunlightDone) add("Luz natural")
                        if (wakeLabel.isNotBlank()) add("Despertar $wakeLabel")
                    }.joinToString(" · ").ifBlank { "Registro diario" }

                    val dayMs = try {
                        SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).parse(entry.dateKey)?.time ?: 0L
                    } catch (_: Exception) {
                        0L
                    }
                    hits += HistorySearchHit(
                        id = "day_${entry.dateKey}",
                        category = HistoryFilter.DAY,
                        title = entry.dateKey,
                        snippet = details,
                        dateLabel = entry.dateKey,
                        timestampMs = dayMs,
                        reflectPrompt = "Sobre mi día ${entry.dateKey} ($details), ¿qué notas si lo comparamos con cómo estoy hoy?"
                    )
                }
            }
        }

        return hits
            .sortedByDescending { it.timestampMs }
            .take(limit)
    }
}
