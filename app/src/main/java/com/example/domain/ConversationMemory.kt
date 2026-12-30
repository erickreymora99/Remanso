package com.example.domain

import java.text.Normalizer
import java.util.Locale

enum class ConversationMove(val label: String, val guidance: String) {
    ESCUCHAR(
        label = "Escuchar",
        guidance = "Refleja con precisión lo esencial que siente sin dar consejos ni hacer preguntas."
    ),
    PREGUNTAR(
        label = "Explorar",
        guidance = "Si aporta claridad real, cierra con una sola pregunta abierta sobre lo que aún falta saber."
    ),
    PATRON(
        label = "Hipótesis",
        guidance = "Nombra el patrón recurrente como hipótesis tentativa con sus propias palabras y verifica si le resuena."
    ),
    CUESTIONAR(
        label = "Contrastar",
        guidance = "Con tacto, distingue el hecho observable de la interpretación automática e invita a revisar evidencia en contra."
    ),
    PASO(
        label = "Paso concreto",
        guidance = "Propón o acuerda un único paso pequeño, concreto y realista para hoy."
    ),
    CONTENER(
        label = "Contener",
        guidance = "Presencia firme, breve y cálida; verifica con suavidad si está a salvo sin sonar alarmista."
    )
}

data class MemoryItem(
    val text: String,
    val confirmed: Boolean,
    val ageDays: Long
)

data class ConversationTurnState(
    val alertDecay: Int = 0,
    val activeHypothesis: String = "",
    val recentQuestions: List<String> = emptyList(),
    val recentReplies: List<String> = emptyList(),
    val lastMove: ConversationMove? = null
)

/**
 * Zero-extra-latency conversational memory and strategy helper inspired by the
 * core turn-orchestration pattern: tracks asked questions/replies per conversation,
 * ranks relevant anchors & hypotheses by lexical overlap + confirmation + recency,
 * and suggests a single conversational move inside the existing streaming prompt.
 */
object ConversationMemory {

    private val DIACRITICS = Regex("\\p{Mn}+")
    private val NON_LETTERS = Regex("[^a-z]+")
    private val SPANISH_STOPWORDS = setOf(
        "como", "para", "pero", "este", "esta", "esto", "todo", "toda", "algo",
        "nada", "muy", "mas", "solo", "sobre", "cuando", "donde", "porque",
        "aunque", "desde", "hasta", "entre", "puede", "puedo", "tengo", "estoy",
        "siento", "quiero", "hacer", "cada", "poco", "mucho", "mismo", "misma",
        "bien", "aqui", "ahora", "hace", "unos", "unas", "ellos", "ellas", "nosotros"
    )
    private val QUESTION_REGEX = Regex("¿[^?]+\\?|[^.!\\n]+\\?")
    private val INTERPRETATION_HINTS = Regex(
        "\\b(siempre|nunca|nadie|fracaso|inutil|culpa|arruino|no sirvo|me odian|va a salir mal|todo mal|imposible)\\b"
    )

    fun normalize(input: String): String =
        DIACRITICS.replace(Normalizer.normalize(input.lowercase(Locale.ROOT), Normalizer.Form.NFD), "")

    fun contentWords(input: String): Set<String> =
        normalize(input)
            .split(NON_LETTERS)
            .filter { it.length >= 4 && it !in SPANISH_STOPWORDS }
            .toSet()

    fun similarity(a: String, b: String): Double {
        val x = contentWords(a)
        val y = contentWords(b)
        if (x.isEmpty() || y.isEmpty()) return 0.0
        val overlap = (x intersect y).size.toDouble()
        val union = (x union y).size.toDouble()
        return overlap / union
    }

    fun extractQuestions(replyText: String): List<String> =
        QUESTION_REGEX.findAll(replyText)
            .map { it.value.replace(Regex("\\s+"), " ").trim() }
            .filter { it.length >= 6 }
            .take(3)
            .toList()

    fun selectRelevantMemories(
        items: List<MemoryItem>,
        currentUserText: String,
        limit: Int = 3
    ): List<MemoryItem> {
        if (items.isEmpty() || currentUserText.isBlank()) return emptyList()
        return items.mapNotNull { item ->
            val clean = item.text.trim()
            if (clean.isEmpty()) return@mapNotNull null
            val topicScore = similarity(clean, currentUserText)
            if (topicScore <= 0.0) return@mapNotNull null
            val confirmBonus = if (item.confirmed) 0.45 else 0.0
            val recencyBonus = 1.0 / (1.0 + (item.ageDays.coerceAtLeast(0L) / 14.0))
            item.copy(text = clean) to (topicScore * 3.0 + confirmBonus + recencyBonus)
        }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }

    fun suggestMove(
        fatigue: FatigueState,
        turnState: ConversationTurnState,
        currentUserText: String,
        topMemory: MemoryItem? = null
    ): ConversationMove {
        val norm = normalize(currentUserText)
        return when {
            fatigue.state == ConversationState.CRISIS_SEGURIDAD || turnState.alertDecay >= 3 ->
                ConversationMove.CONTENER
            fatigue.isExplicitListenOnly || fatigue.state == ConversationState.DESVELO_SUAVE || fatigue.isExhausted ->
                ConversationMove.ESCUCHAR
            fatigue.state == ConversationState.ANSIEDAD_AGUDA ->
                ConversationMove.PASO
            fatigue.isPragmaticRequest ->
                ConversationMove.PASO
            topMemory != null &&
                similarity(topMemory.text, turnState.activeHypothesis) < 0.55 &&
                similarity(topMemory.text, currentUserText) >= 0.14 ->
                ConversationMove.PATRON
            INTERPRETATION_HINTS.containsMatchIn(norm) ->
                ConversationMove.CUESTIONAR
            turnState.recentQuestions.size < 2 && fatigue.state == ConversationState.PROFUNDIDAD_DECISION ->
                ConversationMove.PREGUNTAR
            turnState.lastMove == ConversationMove.PREGUNTAR ->
                ConversationMove.ESCUCHAR
            else ->
                ConversationMove.ESCUCHAR
        }
    }

    fun recordTurn(
        previous: ConversationTurnState,
        replyText: String,
        safetyTriggered: Boolean,
        suggestedMove: ConversationMove,
        hypothesisCandidate: String = ""
    ): ConversationTurnState {
        val cleanReply = replyText.trim()
        val newQuestions = extractQuestions(cleanReply)
        val nextHypothesis = if (suggestedMove == ConversationMove.PATRON && hypothesisCandidate.isNotBlank()) {
            hypothesisCandidate.trim()
        } else {
            previous.activeHypothesis
        }
        return ConversationTurnState(
            alertDecay = if (safetyTriggered) 3 else maxOf(0, previous.alertDecay - 1),
            activeHypothesis = nextHypothesis,
            recentQuestions = (previous.recentQuestions + newQuestions).takeLast(4),
            recentReplies = if (cleanReply.isNotBlank()) {
                (previous.recentReplies + cleanReply.take(220)).takeLast(4)
            } else {
                previous.recentReplies
            },
            lastMove = suggestedMove
        )
    }

    fun formatGuidanceForPrompt(
        turnState: ConversationTurnState,
        suggestedMove: ConversationMove,
        relevantMemories: List<MemoryItem>
    ): String = buildString {
        appendLine("JUGADA SUGERIDA PARA ESTE TURNO — ${suggestedMove.label.uppercase(Locale.ROOT)}: ${suggestedMove.guidance}")
        if (turnState.alertDecay > 0 && suggestedMove != ConversationMove.CONTENER) {
            appendLine("ATENCIÓN SILENCIOSA: hubo señales de malestar alto hace poco; mantén cercanía firme sin alarmar.")
        }
        if (turnState.recentQuestions.isNotEmpty()) {
            appendLine("PREGUNTAS YA HECHAS EN ESTA CHARLA (no las repitas ni reformules igual):")
            turnState.recentQuestions.takeLast(3).forEach { q ->
                appendLine("- $q")
            }
        }
        if (turnState.activeHypothesis.isNotBlank()) {
            appendLine("HIPÓTESIS YA PLANTEADA RECIENTEMENTE: «${turnState.activeHypothesis.take(140)}» (avanza desde ahí o descártala si no encaja).")
        }
        if (relevantMemories.isNotEmpty()) {
            appendLine("RECUERDOS E HIPÓTESIS PERTINENTES A ESTE MENSAJE (úsalos con naturalidad, sin recitarlos):")
            relevantMemories.forEach { m ->
                val tag = if (m.confirmed) "confirmado" else "tentativo"
                appendLine("- [$tag] ${m.text.take(180)}")
            }
        }
    }.trimEnd()
}
