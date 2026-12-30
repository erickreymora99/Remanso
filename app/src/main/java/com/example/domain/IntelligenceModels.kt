package com.example.domain

import com.example.data.DailyEntry
import com.example.data.MoodQuadrant
import com.example.data.ThoughtRecord
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Editable, human-readable chapters replacing a single giant wall of memory text.
 * Round-trips cleanly into `RemansoSettings.memorySummary` so existing encrypted storage
 * and backup files remain 100% compatible.
 */
data class MemoryChapters(
    val identity: String,
    val moment: String,
    val goals: String,
    val health: String
) {
    fun compose(): String = buildString {
        if (identity.isNotBlank()) {
            append(HEADER_IDENTITY).append("\n").append(identity.trim()).append("\n\n")
        }
        if (moment.isNotBlank()) {
            append(HEADER_MOMENT).append("\n").append(moment.trim()).append("\n\n")
        }
        if (goals.isNotBlank()) {
            append(HEADER_GOALS).append("\n").append(goals.trim()).append("\n\n")
        }
        if (health.isNotBlank()) {
            append(HEADER_HEALTH).append("\n").append(health.trim())
        }
    }.trim()

    companion object {
        const val HEADER_IDENTITY = "Identidad y música:"
        const val HEADER_MOMENT = "Historia y momento actual:"
        const val HEADER_GOALS = "Lo que quiero en este proceso:"
        const val HEADER_HEALTH = "Notas para consulta médica:"

        fun parse(raw: String): MemoryChapters {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) {
                return MemoryChapters("", "", "", "")
            }
            val markers = listOf(
                HEADER_IDENTITY to "identity",
                HEADER_MOMENT to "moment",
                HEADER_GOALS to "goals",
                HEADER_HEALTH to "health"
            )
            // Support both structured chapter headers and the original default memory format
            val hasExplicitHeaders = markers.any { (h, _) -> trimmed.contains(h, ignoreCase = true) }
            if (hasExplicitHeaders) {
                val buckets = mutableMapOf(
                    "identity" to StringBuilder(),
                    "moment" to StringBuilder(),
                    "goals" to StringBuilder(),
                    "health" to StringBuilder()
                )
                var current = "identity"
                trimmed.lines().forEach { line ->
                    val matched = markers.firstOrNull { (h, _) ->
                        line.trim().equals(h, ignoreCase = true)
                    }
                    if (matched != null) {
                        current = matched.second
                    } else {
                        val b = buckets.getValue(current)
                        if (b.isNotEmpty() || line.isNotBlank()) {
                            b.appendLine(line)
                        }
                    }
                }
                var healthText = buckets.getValue("health").toString().trim()
                var goalsText = buckets.getValue("goals").toString().trim()
                val hasExplicitHealthHeader = trimmed.contains(HEADER_HEALTH, ignoreCase = true)
                if (!hasExplicitHealthHeader && healthText.isEmpty() && goalsText.isNotEmpty()) {
                    val healthLine = goalsText.lines().firstOrNull {
                        it.contains("profesional", ignoreCase = true) ||
                            it.contains("melatonina", ignoreCase = true)
                    }.orEmpty()
                    if (healthLine.isNotEmpty()) {
                        healthText = healthLine.removePrefix("-").trim()
                        goalsText = goalsText.lines().filterNot { it == healthLine }.joinToString("\n").trim()
                    }
                }
                return MemoryChapters(
                    identity = buckets.getValue("identity").toString().trim(),
                    moment = buckets.getValue("moment").toString().trim(),
                    goals = goalsText,
                    health = healthText
                )
            }
            // Legacy free-form summary: split nicely into Momento vs Proceso if keyword exists
            val splitKey = "Lo que quiero en este proceso:"
            return if (trimmed.contains(splitKey)) {
                val before = trimmed.substringBefore(splitKey).trim()
                val after = trimmed.substringAfter(splitKey).trim()
                val healthLine = after.lines().firstOrNull { it.contains("profesional", ignoreCase = true) || it.contains("melatonina", ignoreCase = true) }.orEmpty()
                val goalLines = after.lines().filterNot { it == healthLine }.joinToString("\n").trim()
                MemoryChapters(
                    identity = before.substringBefore("Historia y momento actual:").trim(),
                    moment = before.substringAfter("Historia y momento actual:", "").trim(),
                    goals = goalLines,
                    health = healthLine.removePrefix("-").trim()
                )
            } else {
                MemoryChapters(
                    identity = trimmed,
                    moment = "",
                    goals = "",
                    health = ""
                )
            }
        }
    }
}

enum class RehearsalLens(
    val key: String,
    val label: String,
    val subtitle: String,
    val defaultPromptHint: String
) {
    INSTRUMENT(
        key = "instrumento",
        label = "Cello / Piano",
        subtitle = "Pasajes, arco y calma",
        defaultPromptHint = "Ej. compases 12-16 de Burgmüller, mano izquierda…"
    ),
    VOICE(
        key = "canto",
        label = "Canto",
        subtitle = "Aire, resonancia y soltura",
        defaultPromptHint = "Ej. entrada aguda sin apretar mandíbula…"
    ),
    CONDUCTING(
        key = "direccion",
        label = "Dirección",
        subtitle = "Gestos claros y partitura",
        defaultPromptHint = "Ej. cambio de compás y entrada de cuerdas…"
    ),
    CONVERSATION(
        key = "conversacion",
        label = "Conversación",
        subtitle = "Poner límites con serenidad",
        defaultPromptHint = "Ej. cómo explicarle al médico el cansancio…"
    )
}

data class RehearsalStep(
    val id: Int,
    val title: String,
    val detail: String,
    val isDone: Boolean = false
)

object RehearsalDeskEngine {
    fun buildPlan(
        lens: RehearsalLens,
        focus: String,
        minutes: Int,
        lowEnergy: Boolean
    ): List<RehearsalStep> {
        val cleanFocus = focus.trim().ifEmpty {
            when (lens) {
                RehearsalLens.INSTRUMENT -> "una frase corta"
                RehearsalLens.VOICE -> "dos compases cómodos"
                RehearsalLens.CONDUCTING -> "el arranque y la respiración previa"
                RehearsalLens.CONVERSATION -> "lo esencial que quieres decir"
            }
        }
        val slowSuffix = if (lowEnergy) " Sin exigir perfección hoy." else ""
        return when (lens) {
            RehearsalLens.INSTRUMENT -> listOf(
                RehearsalStep(1, "Soltar hombros y manos", "Dos exhalaciones largas antes de tocar la primera nota.$slowSuffix"),
                RehearsalStep(2, "Mirar solo «$cleanFocus»", "Léele en silencio 20 segundos antes de sonar; elige un tempo realmente cómodo."),
                RehearsalStep(3, "Pasar despacio una vez", if (minutes <= 5) "Una sola pasada lenta sin detenerte a juzgar cada nota." else "Tres pasadas lentas: primero ritmo, luego timbre, luego calma."),
                RehearsalStep(4, "Cerrar con una nota limpia", "Termina dejando que vibre el último sonido. Eso ya contó como ensayo.")
            )
            RehearsalLens.VOICE -> listOf(
                RehearsalStep(1, "Aflojar mandíbula y cuello", "Exhala largo como un suspiro suave; deja caer el peso de la lengua."),
                RehearsalStep(2, "Respirar el fraseo de «$cleanFocus»", "Habla o susurra el texto sin cantar para encontrar el acento natural."),
                RehearsalStep(3, "Probar con poco volumen", if (lowEnergy) "Canta a media voz un solo fragmento sin buscar potencia." else "Sube despacio buscando espacio y resonancia, nunca fuerza."),
                RehearsalStep(4, "Soltar la garganta", "Agua, silencio breve y reconocer el avance real de hoy.")
            )
            RehearsalLens.CONDUCTING -> listOf(
                RehearsalStep(1, "Anclar pies y respiración", "Visualiza el pulso antes de levantar las manos; el silencio previo dirige."),
                RehearsalStep(2, "Marcar «$cleanFocus» sin partitura", "Traza solo los puntos de apoyo y la mirada que da calma al grupo."),
                RehearsalStep(3, "Limpiar una sola indicación", if (minutes <= 5) "Simplifica el gesto más cargado para que se entienda con menos esfuerzo." else "Repasa el inicio, la transición difícil y el cierre respirando con el fraseo."),
                RehearsalStep(4, "Anotar una idea clara", "Escribe en una línea qué se sintió fluido para recordarlo después.")
            )
            RehearsalLens.CONVERSATION -> listOf(
                RehearsalStep(1, "Bajar revoluciones del cuerpo", "Una respiración larga: no necesitas responder ni convencer de inmediato."),
                RehearsalStep(2, "Elegir una frase sincera", "Sobre «$cleanFocus», resume tu necesidad en una sola oración respetuosa."),
                RehearsalStep(3, "Ensayar un límite tranquilo", if (lowEnergy) "Quédate con lo mínimo claro y corto; no te sobre-expliques." else "Prueba decirlo en voz baja dos veces hasta que suene genuino para ti."),
                RehearsalStep(4, "Recordar tu derecho a pausar", "Siempre puedes decir «déjame pensarlo y te respondo mañana».")
            )
        }
    }
}

enum class WhisperAction {
    OPEN_REHEARSAL,
    OPEN_SUNLIGHT,
    OPEN_BREATHING,
    OPEN_SUNDAY_LETTER,
    OPEN_ANCHORS,
    OPEN_SUPPORT_CONTACT,
    SEND_PROMPT
}

data class ContextualWhisper(
    val key: String,
    val label: String,
    val action: WhisperAction,
    val promptText: String = ""
)

/**
 * Generates at most 2 quiet, zero-guilt contextual taps for the silent rail above the composer.
 * During acute anxiety (day or middle of the night), strictly prioritizes somatic grounding & anchors.
 */
object ContextualWhisperEngine {
    fun buildWhispers(
        hourOfDay: Int,
        todayEntry: DailyEntry?,
        dayOfWeek: Int,
        totalLoggedDays: Int,
        dismissedKey: String,
        isAcuteAnxiety: Boolean = false,
        hasTrustedContact: Boolean = false
    ): List<ContextualWhisper> {
        if (isAcuteAnxiety) {
            return buildList {
                add(
                    ContextualWhisper(
                        key = "acute_breath",
                        label = "Respirar despacio",
                        action = WhisperAction.OPEN_BREATHING
                    )
                )
                if (hasTrustedContact) {
                    add(
                        ContextualWhisper(
                            key = "acute_contact",
                            label = "Contacto cercano",
                            action = WhisperAction.OPEN_SUPPORT_CONTACT
                        )
                    )
                } else {
                    add(
                        ContextualWhisper(
                            key = "acute_anchors",
                            label = "Mis anclas",
                            action = WhisperAction.OPEN_ANCHORS
                        )
                    )
                }
            }.filterNot { it.key == dismissedKey }.take(2)
        }

        val candidates = mutableListOf<ContextualWhisper>()
        val mood = MoodQuadrant.fromKey(todayEntry?.moodQuadrant.orEmpty())

        if (dayOfWeek == Calendar.SUNDAY) {
            candidates.add(
                ContextualWhisper(
                    key = "sunday_letter",
                    label = "Nota del domingo",
                    action = WhisperAction.OPEN_SUNDAY_LETTER
                )
            )
        }

        when {
            hourOfDay in 23..23 || hourOfDay in 0..4 -> {
                candidates.add(
                    ContextualWhisper(
                        key = "late_breath",
                        label = "Bajar el pulso",
                        action = WhisperAction.OPEN_BREATHING
                    )
                )
                candidates.add(
                    ContextualWhisper(
                        key = "late_close",
                        label = "Cerrar el día despacio",
                        action = WhisperAction.SEND_PROMPT,
                        promptText = "Es tarde y me cuesta soltar el día; ayúdame a cerrarlo con calma."
                    )
                )
            }
            hourOfDay in 6..11 && todayEntry?.sunlightDone != true -> {
                candidates.add(
                    ContextualWhisper(
                        key = "morning_light",
                        label = "Marcar luz de hoy",
                        action = WhisperAction.OPEN_SUNLIGHT
                    )
                )
            }
            hourOfDay in 12..19 -> {
                candidates.add(
                    ContextualWhisper(
                        key = "rehearsal_desk",
                        label = "Mesa de ensayo",
                        action = WhisperAction.OPEN_REHEARSAL
                    )
                )
            }
            hourOfDay in 20..22 -> {
                candidates.add(
                    ContextualWhisper(
                        key = "evening_wind_down",
                        label = "Preparar descanso",
                        action = WhisperAction.SEND_PROMPT,
                        promptText = "Ayúdame a bajar revoluciones esta noche sin presionarme."
                    )
                )
            }
        }

        if (mood == MoodQuadrant.INQUIETO || mood == MoodQuadrant.PESADO) {
            candidates.add(
                0,
                ContextualWhisper(
                    key = "heavy_day_hold",
                    label = "Solo escucharme",
                    action = WhisperAction.SEND_PROMPT,
                    promptText = "Hoy siento el día pesado; solo quiero contártelo despacio sin que me des tareas."
                )
            )
        } else if (candidates.none { it.action == WhisperAction.OPEN_REHEARSAL }) {
            candidates.add(
                ContextualWhisper(
                    key = "rehearsal_alt",
                    label = "Mesa de ensayo",
                    action = WhisperAction.OPEN_REHEARSAL
                )
            )
        }

        return candidates
            .distinctBy { it.key }
            .filterNot { it.key == dismissedKey }
            .take(2)
    }
}

data class SundayLetter(
    val dateLabel: String,
    val title: String,
    val opening: String,
    val bodyParagraph: String,
    val reliefsLine: String?,
    val softIntention: String,
    val sampleDays: Int
)

/**
 * Pure local synthesis for Eric's weekly editorial "Nota del domingo".
 * Zero grades, zero streak guilt — only warm observation and continuity.
 */
object SundayLetterEngine {
    fun buildLetter(
        entries: List<DailyEntry>,
        thoughts: List<ThoughtRecord>,
        report: CircadianReport,
        personalMap: PersonalMapReport,
        nowMillis: Long = System.currentTimeMillis(),
        userName: String = ""
    ): SundayLetter {
        val esLocale = Locale.forLanguageTag("es")
        val df = SimpleDateFormat("d 'de' MMMM", esLocale)
        val dateLabel = "Nota del domingo · ${df.format(Date(nowMillis))}"
        val week = entries.sortedBy { it.dateKey }.takeLast(7)
        val opening = userName.trim().takeIf { it.isNotBlank() }?.let { "$it," } ?: "Hola,"

        if (week.isEmpty()) {
            return SundayLetter(
                dateLabel = dateLabel,
                title = "Una semana que todavía cabe en silencio",
                opening = opening,
                bodyParagraph = "Aún no hay suficientes días guardados para trazar tu semana, y está bien. No hay atrasos ni cuentas pendientes aquí: cuando quieras dejar una sola línea o marcar cómo se siente el cuerpo, esta página irá tomando tu forma.",
                reliefsLine = null,
                softIntention = "Si algo te nace esta semana: basta elegir un solo momento tranquilo para ti.",
                sampleDays = 0
            )
        }

        val moods = week.mapNotNull { MoodQuadrant.fromKey(it.moodQuadrant) }
        val calmDays = moods.count { it == MoodQuadrant.SERENO || it == MoodQuadrant.ENERGIA }
        val heavyDays = moods.count { it == MoodQuadrant.PESADO || it == MoodQuadrant.INQUIETO }
        val sleepVals = week.map { it.sleepHours }.filter { it > 0f }
        val avgSleep = if (sleepVals.isNotEmpty()) sleepVals.average().toFloat() else report.avgSleepHours
        val sunCount = week.count { it.sunlightDone }

        val title = when {
            heavyDays > calmDays && avgSleep in 0.5f..6.2f -> "Una semana cuesta arriba con sueño corto"
            calmDays >= heavyDays && sunCount >= 3 -> "Pequeños claros en medio de la rutina"
            thoughts.isNotEmpty() -> "Poner en pausa el ruido de la mente"
            else -> "El ritmo real de estos últimos días"
        }

        val bodyParts = buildList {
            add("En los últimos ${week.size} ${if (week.size == 1) "día" else "días"} que decidiste anotar")
            if (avgSleep > 0f) {
                add("tu descanso rondó las ${String.format(esLocale, "%.1f", avgSleep)} h por noche")
            }
            if (sunCount > 0) {
                add("y saliste a buscar luz natural $sunCount ${if (sunCount == 1) "vez" else "veces"}")
            }
        }
        val weatherSentence = when {
            heavyDays > 0 && calmDays > 0 -> "Hubo días con peso ($heavyDays) y también momentos más despejados ($calmDays); sostener ese vaivén sin exigirse perfección ya dice mucho."
            heavyDays > 0 -> "Fueron días pesados, así que cualquier gesto pequeño —respirar, escuchar música o venir a escribir— contó más de lo que parece."
            calmDays > 0 -> "Se sintió un clima un poco más amable estos días; merece guardarse como referencia para cuando vuelva la niebla."
            else -> "Esta semana dejaste anotado tu descanso sin marcar el ánimo; cuando te nazca añadir cómo se sintió el cuerpo, el retrato será más fiel."
        }
        val momentum = personalMap.multiDayMomentumNote?.let { " $it" }.orEmpty()

        val reliefsLine = personalMap.effectiveReliefs.takeIf { it.isNotEmpty() }
            ?.joinToString(" · ")
            ?.let { "Lo que te dio aire: $it." }

        val intention = when {
            avgSleep in 0.5f..6.3f -> "Para la semana que empieza: proteger un poco antes el cierre de la noche, aunque no salga perfecto."
            sunCount <= 1 -> "Para la semana que empieza: asomarte unos minutos a la luz de la mañana sin prisas ni obligaciones."
            thoughts.isNotEmpty() -> "Para la semana que empieza: notar con suavidad cuando vuelva la autocrítica, como quien oye pasar una nota larga."
            else -> "Para la semana que empieza: guardar una sola hora sin pantallas ni exigencias para ti."
        }

        return SundayLetter(
            dateLabel = dateLabel,
            title = title,
            opening = opening,
            bodyParagraph = "${bodyParts.joinToString(", ")}. $weatherSentence$momentum",
            reliefsLine = reliefsLine,
            softIntention = intention,
            sampleDays = week.size
        )
    }
}
