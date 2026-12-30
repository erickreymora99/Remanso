package com.example.domain

/**
 * Pure helpers and calm, zero-guilt copy for Remanso's two everyday rituals:
 * 1. Pausa de descompresión (2 / 5 / 10 min break with optional rain/brown noise)
 * 2. Cierre del día en 3 toques (what weighed on me / what gave me air / 1 small step tomorrow)
 */
object DailyRituals {

    val PAUSE_DURATIONS_MINUTES = listOf(2, 5, 10)

    val PAUSE_CUES = listOf(
        "Suelta la mandíbula y deja caer los hombros.",
        "No necesitas resolver ningún pendiente durante estos minutos.",
        "Inhala suave por la nariz y alarga un poco la exhalación.",
        "Deja las pantallas en paz un momento; nada urgente pide prisa ahora.",
        "Observa el sonido de fondo sin juzgar lo que piensas."
    )

    val WEIGHT_CHIPS = listOf(
        "Pantallas",
        "Trabajo",
        "Cansancio",
        "Gente",
        "Prisa",
        "Nada puntual"
    )

    val RELIEF_CHIPS = listOf(
        "Luz / paseo",
        "Pausa breve",
        "Música",
        "Buena charla",
        "Comer tranquilo",
        "Descansar"
    )

    val TOMORROW_SUGGESTIONS = listOf(
        "Empezar por una sola cosa",
        "Soltar pantallas 30 min antes",
        "Salir 10 min a la luz natural"
    )

    fun formatMmSs(remainingSeconds: Int): String {
        val safe = remainingSeconds.coerceAtLeast(0)
        val minutes = safe / 60
        val seconds = safe % 60
        return "%d:%02d".format(minutes, seconds)
    }

    fun progressFraction(totalSeconds: Int, remainingSeconds: Int): Float {
        if (totalSeconds <= 0) return 0f
        val elapsed = (totalSeconds - remainingSeconds).coerceIn(0, totalSeconds)
        return elapsed.toFloat() / totalSeconds.toFloat()
    }

    /**
     * Merges quick-tap chips and an optional free-text note cleanly without duplicate tokens.
     */
    fun mergeSelectionAndNote(selectedChips: Collection<String>, note: String): String {
        val cleanChips = selectedChips.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        val cleanNote = note.trim()
        return buildList {
            addAll(cleanChips)
            if (cleanNote.isNotBlank() && cleanChips.none { it.equals(cleanNote, ignoreCase = true) }) {
                add(cleanNote)
            }
        }.joinToString(", ")
    }

    fun buildClosureChatPrompt(weighed: String, helped: String, tomorrow: String): String {
        val parts = buildList {
            if (weighed.isNotBlank()) add("hoy me pesó: $weighed")
            if (helped.isNotBlank()) add("me dio aire: $helped")
            if (tomorrow.isNotBlank()) add("para mañana me gustaría: $tomorrow")
        }
        return if (parts.isEmpty()) {
            "Quiero cerrar el día con calma un momento."
        } else {
            "Acabo de hacer mi cierre del día (${parts.joinToString("; ")}). Ayúdame a soltarlo con calma para descansar."
        }
    }
}
