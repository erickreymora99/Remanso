package com.example.domain

import com.example.data.ChatMessage
import com.example.data.DailyEntry
import com.example.data.MoodQuadrant
import com.example.data.ThoughtRecord
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

import com.example.data.CompanionPace

/**
 * Five coordinated clinical/conversational states shared across routing, selective memory,
 * whisper rail, visual atmosphere, and somatic tools.
 */
enum class ConversationState(val key: String, val label: String) {
    CALMA_COTIDIANA("calma", "Calma cotidiana"),
    PROFUNDIDAD_DECISION("profundidad", "Profundidad"),
    DESVELO_SUAVE("desvelo", "Desvelo suave"),
    ANSIEDAD_AGUDA("ansiedad_aguda", "Ansiedad aguda"),
    CRISIS_SEGURIDAD("crisis", "Seguridad")
}

/**
 * Topic facets used strictly on-device for selective memory retrieval (less noise, faster TTFT).
 */
enum class ContextFacet {
    SLEEP_CIRCADIAN,
    ANXIETY_SOMATIC,
    MUSIC_REHEARSAL,
    SELF_CRITICISM,
    DECISION_LIMITS,
    MEDICAL_CONSULT
}

/**
 * Pure local cognitive-fatigue & emotional-state assessment derived strictly on-device.
 * Steers response pacing, depth, selective memory, and nocturnal care — never exposes creepy counts.
 */
data class FatigueState(
    val hourOfDay: Int,
    val isLateNight: Boolean,
    val isExhausted: Boolean,
    val shouldSuppressQuestions: Boolean,
    val shouldSuggestSleepClosure: Boolean,
    val useDeepReasoning: Boolean,
    val reasonTag: String,
    val state: ConversationState = ConversationState.CALMA_COTIDIANA,
    val isAcuteAnxiety: Boolean = false,
    val facets: Set<ContextFacet> = emptySet(),
    val deepPromptEligible: Boolean = false,
    val shouldSuggestMedicalNoteNextDay: Boolean = false,
    val isPragmaticRequest: Boolean = false,
    val isExplicitListenOnly: Boolean = false
)

/**
 * Connected longitudinal insights discovered exclusively from Eric's own local records.
 */
data class PersonalMapReport(
    val multiDayMomentumNote: String?,
    val heaviestWeekday: String?,
    val calmestWeekday: String?,
    val effectiveReliefs: List<String>,
    val recurringThemes: List<String>,
    val consultationQuestions: List<String>,
    val totalDaysAnalyzed: Int
)

object PersonalInsightEngine {

    private val WEEKDAYS_ES = arrayOf(
        "domingo", "lunes", "martes", "miércoles", "jueves", "viernes", "sábado"
    )

    private val REHEARSAL_PATTERNS = listOf(
        "ensay", "practicar", "como le digo", "que le digo", "poner un limite",
        "explicar al doctor", "explicarle", "consulta medica", "conversacion dificil",
        "decidir", "opciones", "pros y contras", "no se si aceptar", "que camino"
    )

    private val DIRECT_AI_QUESTION_PATTERNS = listOf(
        "eres humano", "eres una persona", "eres real", "eres ia", "eres una ia",
        "eres inteligencia artificial", "eres psicologo", "eres medico", "eres doctor",
        "quien eres", "que eres", "eres un robot", "hablo con un robot",
        "robot o con un humano", "eres un humano", "eres maquina", "eres bot"
    )

    private val UNSOLICITED_DISCLAIMERS = listOf(
        Regex("(?i)\\bcomo (?:una )?(?:ia|inteligencia artificial|modelo de lenguaje)\\b[^.!?]*[.!?]?\\s*"),
        Regex("(?i)\\bno soy (?:un )?(?:psic[oó]logo|terapeuta|m[eé]dico|profesional de la salud)\\b[^.!?]*[.!?]?\\s*"),
        Regex("(?i)\\bno sustituy[oe] (?:la |una )?(?:terapia|atenci[oó]n m[eé]dica|ayuda profesional)\\b[^.!?]*[.!?]?\\s*"),
        Regex("(?i)\\brecuerda que soy (?:una )?(?:ia|inteligencia artificial)\\b[^.!?]*[.!?]?\\s*")
    )

    private val EMPTY_CLICHES = listOf(
        Regex("(?i)¡?t[uú] puedes con todo!?[.!]?\\s*"),
        Regex("(?i)todo pasa por algo[.!]?\\s*"),
        Regex("(?i)solo tienes que echarle ganas[.!]?\\s*"),
        Regex("(?i)estoy muy orgullos[oa] de ti[.!]?\\s*")
    )

    private val ACUTE_ANXIETY_PATTERNS = listOf(
        "ansiedad", "ataque de panico", "panico", "ahogo", "me falta el aire", "no puedo respirar",
        "falta aire", "pecho apret", "pecho oprim", "corazon acelerad", "taquicardia", "palpitacion",
        "temblando", "temblor", "miedo intenso", "mucho miedo", "terror", "me siento muy mal",
        "no me dejes sol", "muy asustad", "no se me pasa", "me acelera el corazon", "angustia fuerte",
        "me voy a desmayar", "desmay", "mareo fuerte", "no aguanto la ansiedad"
    )

    private val SLEEP_FACET_PATTERNS = listOf(
        "dormir", "sueno", "insomnio", "desvelo", "melatonina", "madrugada", "despert", "pesadilla", "cama"
    )

    private val MUSIC_FACET_PATTERNS = listOf(
        "cello", "piano", "canto", "cantar", "coro", "orquesta", "direccion", "dirigir",
        "ensay", "partitura", "burgmuller", "suzuki", "musica", "musicoterapia", "concierto", "obra", "compas", "arco",
        "cancion", "canciones", "recomiend", "escuchar", "playlist", "pieza", "piezas", "youtube",
        "album", "artista", "tema", "sonido", "melodia", "disco", "compositor", "estilo", "repertorio", "banda"
    )

    private val PRAGMATIC_HELP_PATTERNS = listOf(
        "como ", "como?", "que pongo", "que debo poner", "que hago", "explica", "no entiendo",
        "recomiend", "dame ", "opciones", "paso a paso", "ejemplo", "sugier", "cual ", "cuales ",
        "por que ", "para no vivirlo", "aprendo", "ayudame a entender", "tres campos", "tengo guardad",
        "me ayudas", "puedes decirme", "dime ", "que musica", "que cancion", "para escuchar",
        "ponme ", "pon ", "youtube music", "quiero escuchar", "musica para ", "canciones para ",
        "buscame ", "busca "
    )

    private val EXPLICIT_LISTEN_ONLY_PATTERNS = listOf(
        "solo escucha", "solo escuchame", "sin darme consejos", "sin consejos", "no me des consejos",
        "no quiero soluciones", "sin tareas", "no me des tareas", "solo desahogarme", "solo quiero contartelo"
    )

    private val SELF_CRITICISM_PATTERNS = listOf(
        "no sirvo", "no avanzo", "fracas", "comparo", "comparacion", "suerte", "inutil",
        "culpa", "verguenza", "autocr", "no soy suficiente", "todos van delante", "me odio"
    )

    private val MEDICAL_FACET_PATTERNS = listOf(
        "doctor", "medic", "consulta", "desmay", "taquicardia", "melatonina", "tiroides",
        "hierro", "vitamina", "analisis", "sintoma", "dosis", "pastilla", "psiquiatr", "terapia"
    )

    private val NOCTURNAL_SOMATIC_PATTERNS = listOf(
        "taquicardia", "palpitacion", "no puedo respirar", "me falta el aire", "desmay", "pecho apret", "ahogo"
    )

    private fun normalize(input: String): String {
        val decomposed = Normalizer.normalize(input.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace(Regex("\\s+"), " ")
            .replace(Regex("\\btng\\b"), "tengo")
            .replace(Regex("\\banisedad\\b"), "ansiedad")
            .replace(Regex("\\bnsiedad\\b"), "ansiedad")
            .replace(Regex("\\bpeudo\\b"), "puedo")
            .replace(Regex("\\brespriar\\b"), "respirar")
            .replace(Regex("\\bpaniko\\b"), "panico")
            .replace(Regex("\\btaquikardia\\b"), "taquicardia")
            .trim()
    }

    private val MUSICAL_REHEARSAL_PHRASES = listOf(
        "ensayo de", "ensayo con", "del ensayo", "en el ensayo", "al ensayo", "mi ensayo",
        "ensayo general", "ensayo musical", "ensayo del coro", "ensayo de orquesta", "ensayo de cello", "ensayo de piano"
    )

    fun isRehearsalOrDecisionIntent(userText: String): Boolean {
        val norm = normalize(userText)
        val isMusicalEvent = MUSICAL_REHEARSAL_PHRASES.any { it in norm }
        return REHEARSAL_PATTERNS.any { pattern ->
            if (pattern == "ensay" && isMusicalEvent) false else pattern in norm
        }
    }

    fun isAcuteAnxietySignal(userText: String): Boolean {
        val norm = normalize(userText)
        return ACUTE_ANXIETY_PATTERNS.any { it in norm }
    }

    fun isPragmaticHelpIntent(userText: String): Boolean {
        val norm = normalize(userText)
        if (norm.isBlank() || isExplicitListenOnly(userText)) return false
        return PRAGMATIC_HELP_PATTERNS.any { it in norm }
    }

    fun isExplicitListenOnly(userText: String): Boolean {
        val norm = normalize(userText)
        return EXPLICIT_LISTEN_ONLY_PATTERNS.any { it in norm }
    }

    /**
     * Returns only the messages belonging to the active conversation (after the latest "divider"),
     * keeping all previous conversations safely persisted in local history.
     */
    fun sliceActiveThread(messages: List<ChatMessage>, upToId: Long? = null): List<ChatMessage> {
        val scoped = if (upToId != null) messages.filter { it.id < upToId } else messages
        val lastDividerIdx = scoped.indexOfLast { it.role == "divider" }
        return if (lastDividerIdx >= 0) scoped.drop(lastDividerIdx + 1) else scoped
    }

    fun detectFacets(
        userText: String,
        recentMessages: List<ChatMessage>,
        isAcuteAnxiety: Boolean
    ): Set<ContextFacet> {
        val norm = normalize(userText)
        val recentNorm = normalize(recentMessages.takeLast(2).joinToString(" ") { it.text })
        val combined = "$norm $recentNorm"
        return buildSet {
            if (isAcuteAnxiety) add(ContextFacet.ANXIETY_SOMATIC)
            if (SLEEP_FACET_PATTERNS.any { it in combined }) add(ContextFacet.SLEEP_CIRCADIAN)
            // Keep music facet active across short follow-ups (e.g. "y la que tengo guardada?")
            if (MUSIC_FACET_PATTERNS.any { it in combined }) add(ContextFacet.MUSIC_REHEARSAL)
            if (SELF_CRITICISM_PATTERNS.any { it in norm }) add(ContextFacet.SELF_CRITICISM)
            if (REHEARSAL_PATTERNS.any { it in norm }) add(ContextFacet.DECISION_LIMITS)
            if (MEDICAL_FACET_PATTERNS.any { it in norm }) add(ContextFacet.MEDICAL_CONSULT)
        }
    }

    fun isAskingDirectlyAboutIdentity(userText: String): Boolean {
        val norm = normalize(userText)
        return DIRECT_AI_QUESTION_PATTERNS.any { it in norm }
    }

    /**
     * Evaluates local pacing & emotional state across 5 coordinated states:
     * CRISIS_SEGURIDAD > ANSIEDAD_AGUDA (never rushed to sleep!) > DESVELO_SUAVE > PROFUNDIDAD_DECISION > CALMA_COTIDIANA.
     */
    fun assessFatigue(
        hourOfDay: Int,
        recentMessages: List<ChatMessage>,
        currentUserText: String,
        currentMoodKey: String = "",
        hasSafetySignal: Boolean = false,
        pace: CompanionPace = CompanionPace.EQUILIBRADO
    ): FatigueState {
        val isLateNight = hourOfDay >= 23 || hourOfDay <= 4
        val nowMs = System.currentTimeMillis()
        val lastTwoHoursMs = 2L * 60L * 60L * 1000L
        val recentUserMsgs = recentMessages
            .filter { it.role == "user" && nowMs - it.createdAt <= lastTwoHoursMs }
            .takeLast(6)

        val currentLen = currentUserText.trim().length
        val avgLen = if (recentUserMsgs.isNotEmpty()) {
            (recentUserMsgs.map { it.text.trim().length }.sum() + currentLen) / (recentUserMsgs.size + 1)
        } else currentLen

        val veryShortReplies = avgLen in 1..48 && recentUserMsgs.size >= 2
        val heavyMood = currentMoodKey == MoodQuadrant.PESADO.key || currentMoodKey == MoodQuadrant.INQUIETO.key
        val acuteAnxiety = !hasSafetySignal && isAcuteAnxietySignal(currentUserText)
        val explicitListenOnly = !hasSafetySignal && isExplicitListenOnly(currentUserText)
        val pragmaticRequest = !hasSafetySignal && !acuteAnxiety && !explicitListenOnly && isPragmaticHelpIntent(currentUserText)
        val facets = detectFacets(currentUserText, recentMessages, acuteAnxiety)
        val hasNocturnalSomatic = isLateNight && NOCTURNAL_SOMATIC_PATTERNS.any { it in normalize(currentUserText) }

        val loopCount = detectWordLoop(recentUserMsgs.map { it.text } + currentUserText)
        val isLooping = loopCount >= 3

        val isExhausted = !acuteAnxiety && !hasSafetySignal && !pragmaticRequest && (
            (isLateNight && (veryShortReplies || heavyMood || recentUserMsgs.size >= 2)) ||
                (veryShortReplies && heavyMood)
            )

        val wantsDepth = isRehearsalOrDecisionIntent(currentUserText) || (currentLen >= 180 && !isLateNight)

        val state = when {
            hasSafetySignal -> ConversationState.CRISIS_SEGURIDAD
            acuteAnxiety -> ConversationState.ANSIEDAD_AGUDA
            explicitListenOnly -> ConversationState.CALMA_COTIDIANA
            // DBT balance: explicit pragmatic questions ALWAYS get direct help rather than silent closure;
            // honor explicit PROFUNDO pace during daytime.
            pragmaticRequest -> if (wantsDepth || (pace == CompanionPace.PROFUNDO && !isLateNight)) {
                ConversationState.PROFUNDIDAD_DECISION
            } else {
                ConversationState.CALMA_COTIDIANA
            }
            isLateNight && recentUserMsgs.size >= 3 -> ConversationState.DESVELO_SUAVE
            pace == CompanionPace.PROFUNDO && !isLateNight -> ConversationState.PROFUNDIDAD_DECISION
            pace != CompanionPace.ESCUCHA && wantsDepth && !isExhausted -> ConversationState.PROFUNDIDAD_DECISION
            else -> ConversationState.CALMA_COTIDIANA
        }

        // Clinical rules: NEVER push acute anxiety, crisis, or direct questions to sleep/silence.
        // Repeating a theme while rested & clear-headed often signals an unresolved topic worth exploring
        // with one gentle Socratic question — only suppress questions on exhausted/late-night/heavy loops.
        val exhaustedLoop = isLooping && (isLateNight || isExhausted || heavyMood)
        val shouldSuggestSleepClosure = state == ConversationState.DESVELO_SUAVE
        val shouldSuppressQuestions = when {
            state == ConversationState.CRISIS_SEGURIDAD -> false
            pragmaticRequest -> false
            state == ConversationState.ANSIEDAD_AGUDA -> true
            explicitListenOnly -> true
            else -> isExhausted || exhaustedLoop || shouldSuggestSleepClosure
        }
        val useDeepReasoning = state == ConversationState.PROFUNDIDAD_DECISION && !isExhausted
        val deepPromptEligible = state == ConversationState.CALMA_COTIDIANA &&
            pace != CompanionPace.ESCUCHA &&
            !explicitListenOnly &&
            !isLateNight &&
            !isExhausted &&
            currentLen >= 28

        val reason = when (state) {
            ConversationState.CRISIS_SEGURIDAD -> "seguridad"
            ConversationState.ANSIEDAD_AGUDA -> "ansiedad_aguda"
            ConversationState.DESVELO_SUAVE -> "cierre_nocturno"
            ConversationState.PROFUNDIDAD_DECISION -> "profundo"
            ConversationState.CALMA_COTIDIANA -> when {
                explicitListenOnly -> "solo_escucha"
                pragmaticRequest -> "ayuda_directa"
                isExhausted -> "fatiga_suave"
                isLooping -> "bucle_suave"
                else -> "calmo"
            }
        }

        return FatigueState(
            hourOfDay = hourOfDay,
            isLateNight = isLateNight,
            isExhausted = isExhausted,
            shouldSuppressQuestions = shouldSuppressQuestions,
            shouldSuggestSleepClosure = shouldSuggestSleepClosure,
            useDeepReasoning = useDeepReasoning,
            reasonTag = reason,
            state = state,
            isAcuteAnxiety = acuteAnxiety,
            facets = facets,
            deepPromptEligible = deepPromptEligible,
            shouldSuggestMedicalNoteNextDay = hasNocturnalSomatic,
            isPragmaticRequest = pragmaticRequest,
            isExplicitListenOnly = explicitListenOnly
        )
    }

    private fun detectWordLoop(texts: List<String>): Int {
        if (texts.size < 3) return 0
        val stopWords = setOf(
            "para", "pero", "como", "esta", "este", "esto", "todo", "nada", "solo", "sobre",
            "tengo", "siento", "quiero", "puedo", "mucho", "poco", "hoy", "ayer", "aqui", "hola",
            "eric", "estoy", "estaba", "porque", "cuando", "donde", "que", "con", "sin", "una", "unos"
        )
        val docFreq = mutableMapOf<String, Int>()
        texts.forEach { raw ->
            val words = normalize(raw)
                .split(Regex("[^a-z]+"))
                .filter { it.length >= 5 && it !in stopWords }
                .toSet()
            words.forEach { w -> docFreq[w] = (docFreq[w] ?: 0) + 1 }
        }
        return docFreq.values.maxOrNull() ?: 0
    }

    /**
     * Silent second-layer quality filter executed before showing any reply.
     * NEVER modifies or censors safety/crisis responses.
     */
    fun polishReply(
        replyText: String,
        userText: String,
        fatigue: FatigueState,
        safetyTriggered: Boolean
    ): String {
        if (replyText.isBlank() || safetyTriggered) return replyText.trim()

        var out = replyText
            .replace("```json", "")
            .replace("```", "")
            .trim()

        if (!isAskingDirectlyAboutIdentity(userText)) {
            UNSOLICITED_DISCLAIMERS.forEach { rx ->
                out = out.replace(rx, "")
            }
        }
        EMPTY_CLICHES.forEach { rx ->
            out = out.replace(rx, "")
        }

        out = out.replace(Regex("\\n{3,}"), "\n\n").trim()

        // When Eric is exhausted or explicitly asked to listen, avoid leaving nagging trailing questions (even before emojis or stacked)
        if (fatigue.shouldSuppressQuestions) {
            val trailingQuestionRx = Regex("(?s)¿[^¿?]{1,180}\\?[\\s.!\\p{So}\\p{Cs}\\p{Cf}\\uFE0F\\u200D]*$")
            repeat(3) {
                val match = trailingQuestionRx.find(out) ?: return@repeat
                if (match.range.first > 12) {
                    val candidate = out.substring(0, match.range.first).trimEnd(' ', '\n', '—', '-')
                    if (candidate.length >= 12) {
                        out = candidate
                    }
                }
            }
        }

        return out.ifBlank { replyText.trim() }
    }

    /**
     * Builds Eric's private longitudinal relationship map and personalized consultation questions.
     */
    fun buildPersonalMap(
        entries: List<DailyEntry>,
        thoughts: List<ThoughtRecord>,
        circadianReport: CircadianReport
    ): PersonalMapReport {
        val sorted = entries.sortedBy { it.dateKey }.takeLast(30)
        if (sorted.isEmpty()) {
            return PersonalMapReport(
                multiDayMomentumNote = null,
                heaviestWeekday = null,
                calmestWeekday = null,
                effectiveReliefs = emptyList(),
                recurringThemes = emptyList(),
                consultationQuestions = defaultCalmQuestions(circadianReport),
                totalDaysAnalyzed = 0
            )
        }

        // 1. Two-consecutive-short-nights momentum check (strict calendar adjacency)
        val moodAfterTwoShort = mutableListOf<Int>()
        val moodAfterRested = mutableListOf<Int>()
        for (i in 2 until sorted.size) {
            val d0 = sorted[i - 2]
            val d1 = sorted[i - 1]
            val d2 = sorted[i]
            if (areConsecutive(d0.dateKey, d1.dateKey) && areConsecutive(d1.dateKey, d2.dateKey)) {
                if (d0.sleepHours in 0.5f..6.4f && d1.sleepHours in 0.5f..6.4f) {
                    moodAfterTwoShort.add(d2.mood)
                } else if (d0.sleepHours >= 7.0f && d1.sleepHours >= 7.0f) {
                    moodAfterRested.add(d2.mood)
                }
            }
        }
        val momentumNote = if (moodAfterTwoShort.size >= 2 && moodAfterRested.size >= 2) {
            val shortAvg = moodAfterTwoShort.average()
            val restedAvg = moodAfterRested.average()
            if (restedAvg - shortAvg >= 1.1) {
                "Cuando se juntan dos noches cortas seguidas, el tercer día tiende a sentirse más pesado que después de dos noches de descanso."
            } else null
        } else null

        // 2. Weekday rhythm (only surface when sample spans enough days)
        val byWeekday = sorted
            .mapNotNull { entry ->
                weekdayName(entry.dateKey)?.let { day -> day to entry.mood }
            }
            .groupBy({ it.first }, { it.second })
            .filter { it.value.size >= 2 }

        var heaviestDay: String? = null
        var calmestDay: String? = null
        if (byWeekday.size >= 3) {
            val averages = byWeekday.mapValues { it.value.average() }
            val min = averages.minByOrNull { it.value }
            val max = averages.maxByOrNull { it.value }
            if (min != null && max != null && max.value - min.value >= 1.2) {
                heaviestDay = min.key.replaceFirstChar { it.uppercase() }
                calmestDay = max.key.replaceFirstChar { it.uppercase() }
            }
        }

        // 3. "Lo que sí te dio aire" ranked from real user notes + morning light
        val reliefScores = mutableMapOf<String, MutableList<Int>>()
        sorted.forEach { e ->
            if (e.whatHelped.isNotBlank()) {
                val label = e.whatHelped.trim()
                reliefScores.getOrPut(label) { mutableListOf() }.add(e.mood)
            }
            if (e.sunlightDone) {
                reliefScores.getOrPut("Luz natural en la mañana") { mutableListOf() }.add(e.mood)
            }
            if (e.dominoAction) {
                reliefScores.getOrPut("Dar un paso pequeño sin exigirme") { mutableListOf() }.add(e.mood)
            }
        }
        val effectiveReliefs = reliefScores.entries
            .filter { it.value.size >= 2 || (it.key != "Luz natural en la mañana" && it.key != "Dar un paso pequeño sin exigirme") }
            .sortedWith(compareByDescending<Map.Entry<String, MutableList<Int>>> { it.value.average() }.thenByDescending { it.value.size })
            .take(4)
            .map { it.key }

        // 4. Recurring themes (triggers + thought pattern tags)
        val themes = mutableListOf<String>()
        thoughts.map { it.patternTag.trim() }
            .filter { it.isNotBlank() }
            .groupingBy { it }
            .eachCount()
            .entries.sortedByDescending { it.value }
            .take(2)
            .forEach { themes.add(it.key) }

        sorted.map { it.trigger.trim() }
            .filter { it.isNotBlank() }
            .groupingBy { it }
            .eachCount()
            .entries.sortedByDescending { it.value }
            .take(2)
            .forEach { if (it.key !in themes) themes.add(it.key) }

        // 5. Personalized consultation questions synthesized from actual month
        val questions = mutableListOf<String>()
        if (circadianReport.avgSleepHours in 0.5f..6.4f) {
            questions.add("Dormí en promedio ${String.format(Locale.US, "%.1f", circadianReport.avgSleepHours)} h este mes: ¿qué ajuste sencillo me ayudaría a descansar mejor?")
        }
        if ((circadianReport.wakeStdDevMinutes ?: 0) >= 60) {
            questions.add("Mi hora de despertar varió alrededor de ±${circadianReport.wakeStdDevMinutes} min; ¿me conviene empezar fijando una sola hora suave al despertar?")
        }
        val heavyCount = sorted.takeLast(14).count { it.moodQuadrant == MoodQuadrant.PESADO.key || it.mood <= 3 }
        if (heavyCount >= 5) {
            questions.add("En las últimas dos semanas hubo $heavyCount días pesados: ¿conviene descartar causas físicas de cansancio además de revisar mi ánimo?")
        }
        if (momentumNote != null) {
            questions.add("Noté que al encadenar dos noches cortas me cuesta mucho más el día siguiente; ¿qué señal temprana me ayudaría a frenar antes?")
        }
        if (themes.isNotEmpty()) {
            questions.add("Últimamente vuelve seguido «${themes.first()}» cuando estoy cansado; ¿qué práctica breve me recomienda probar en esos momentos?")
        }
        val melNote = sorted.lastOrNull { it.melatoninNote.isNotBlank() }?.melatoninNote
        if (!melNote.isNullOrBlank()) {
            questions.add("Sobre mi nota de melatonina («${melNote.take(60)}»): ¿sigue siendo adecuada la dosis y la hora?")
        }
        if (questions.isEmpty()) {
            questions.addAll(defaultCalmQuestions(circadianReport))
        }

        return PersonalMapReport(
            multiDayMomentumNote = momentumNote,
            heaviestWeekday = heaviestDay,
            calmestWeekday = calmestDay,
            effectiveReliefs = effectiveReliefs,
            recurringThemes = themes.take(4),
            consultationQuestions = questions.take(4),
            totalDaysAnalyzed = sorted.size
        )
    }

    private fun defaultCalmQuestions(report: CircadianReport): List<String> = buildList {
        if (report.sunlightDays > 0) {
            add("¿Cómo sostener la luz natural por la mañana incluso en días nublados o pesados?")
        }
        add("¿Vale la pena revisar factores físicos básicos de cansancio junto con mi ritmo de sueño?")
    }

    private fun parseUtcDayMillis(dateKey: String): Long? = try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
            isLenient = false
        }
        sdf.parse(dateKey)?.time
    } catch (_: Exception) {
        null
    }

    private fun areConsecutive(a: String, b: String): Boolean {
        val ta = parseUtcDayMillis(a) ?: return false
        val tb = parseUtcDayMillis(b) ?: return false
        return kotlin.math.abs(tb - ta) in 80_000_000L..92_000_000L
    }

    private fun weekdayName(dateKey: String): String? = try {
        val millis = parseUtcDayMillis(dateKey) ?: return null
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }
        WEEKDAYS_ES.getOrNull(cal.get(Calendar.DAY_OF_WEEK) - 1)
    } catch (_: Exception) {
        null
    }
}
