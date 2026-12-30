package com.example.data

import android.content.Context
import com.example.widget.RemansoWidgetProvider
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

enum class MoodQuadrant(
    val key: String,
    val label: String,
    val subtitle: String,
    val internalMood: Int
) {
    INQUIETO("inquieto", "Inquieto", "Cuesta soltar", 4),
    ENERGIA("energia", "Con energía", "Mente despejada", 8),
    PESADO("pesado", "Pesado", "Pesa el día", 2),
    SERENO("sereno", "Sereno", "En calma", 7);

    companion object {
        fun fromKey(key: String): MoodQuadrant? = entries.firstOrNull { it.key == key }
    }
}

data class PatternObservation(
    val title: String,
    val question: String
)

class RemansoRepository(
    private val context: Context,
    private val dao: RemansoDao,
    val prefs: PreferencesStore,
    private val runInTransaction: suspend (suspend () -> Unit) -> Unit = { block -> block() }
) {
    val dailyEntries: Flow<List<DailyEntry>> = dao.observeDailyEntries()
    val messages: Flow<List<ChatMessage>> = dao.observeMessages()
    val thoughts: Flow<List<ThoughtRecord>> = dao.observeThoughts()
    val goals: Flow<List<MicroGoal>> = dao.observeGoals()
    val screenings: Flow<List<ScreeningResult>> = dao.observeScreenings()
    val musicItems: Flow<List<SavedMusicItem>> = dao.observeMusic()
    val books: Flow<List<BookItem>> = dao.observeBooks()

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun observeTodayEntry(): Flow<DailyEntry?> = dao.observeEntryByDate(todayKey())

    suspend fun ensureSeeded() {
        if (dao.getAllBooksOnce().isEmpty()) {
            LibraryContent.starterBooks.forEach { dao.insertBook(it) }
        }

        val current = prefs.settings.value
        if (current.onboardingSeeded) return

        val existingGoals = dao.getAllGoalsOnce()
        if (existingGoals.isEmpty()) {
            dao.insertGoal(
                MicroGoal(
                    title = "Unos minutos de luz natural cerca de la ventana al despertar",
                    smallerStep = "Abrir la cortina y mirar la luz 2 minutos",
                    category = "sueno",
                    isShownOnWidget = true
                )
            )
            dao.insertGoal(
                MicroGoal(
                    title = "Un rato breve de música, lectura o una caminata corta sin exigirme",
                    smallerStep = "Respirar frente a la ventana o caminar 3 minutos",
                    category = "accion",
                    isShownOnWidget = true
                )
            )
        }

        val existingMessages = dao.getAllMessagesOnce()
        if (existingMessages.isEmpty()) {
            val greetingName = current.userName.trim()
            val hello = if (greetingName.isNotBlank()) "Hola, $greetingName." else "Hola."
            dao.insertMessage(
                ChatMessage(
                    role = "model",
                    text = "$hello\nAquí puedes dejar lo que traes hoy, sin tener que ordenarlo ni explicarlo bien. Cuando quieras, te leo.",
                    mode = "escuchar"
                )
            )
        }

        prefs.update { it.copy(onboardingSeeded = true) }
        syncWidgetNow()
    }

    suspend fun logMoodQuadrant(quadrant: MoodQuadrant) {
        val key = todayKey()
        val current = dao.getEntryByDate(key) ?: DailyEntry(dateKey = key)
        val updated = current.copy(
            moodQuadrant = quadrant.key,
            mood = quadrant.internalMood,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertEntry(updated)
        syncWidgetNow()
    }

    suspend fun saveCircadianAnchor(
        wakeTime: String,
        sunlightDone: Boolean,
        melatoninNote: String,
        sleepHours: Float? = null
    ) {
        val key = todayKey()
        val current = dao.getEntryByDate(key) ?: DailyEntry(dateKey = key)
        val updated = current.copy(
            wakeTime = wakeTime.trim(),
            sunlightDone = sunlightDone,
            melatoninNote = melatoninNote.trim(),
            sleepHours = (sleepHours ?: current.sleepHours).coerceIn(0f, 16f),
            dominoSleep = sunlightDone || wakeTime.isNotBlank() || current.dominoSleep,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertEntry(updated)
        syncWidgetNow()
    }

    suspend fun toggleSunlightToday() {
        val key = todayKey()
        val current = dao.getEntryByDate(key) ?: DailyEntry(dateKey = key)
        val next = !current.sunlightDone
        dao.upsertEntry(
            current.copy(
                sunlightDone = next,
                dominoSleep = next || current.dominoSleep,
                updatedAt = System.currentTimeMillis()
            )
        )
        syncWidgetNow()
    }

    suspend fun saveEveningClosure(
        weighed: String,
        helped: String,
        tomorrowStep: String
    ) {
        val key = todayKey()
        val current = dao.getEntryByDate(key) ?: DailyEntry(dateKey = key)
        val cleanWeighed = weighed.trim()
        val cleanHelped = helped.trim()
        val cleanTomorrow = tomorrowStep.trim()
        dao.upsertEntry(
            current.copy(
                trigger = if (cleanWeighed.isNotBlank()) cleanWeighed else current.trigger,
                whatHelped = if (cleanHelped.isNotBlank()) cleanHelped else current.whatHelped,
                didToday = if (cleanTomorrow.isNotBlank()) cleanTomorrow else current.didToday,
                dominoAction = current.dominoAction || cleanTomorrow.isNotBlank() || cleanHelped.isNotBlank(),
                updatedAt = System.currentTimeMillis()
            )
        )
        syncWidgetNow()
    }

    suspend fun insertMessage(message: ChatMessage): Long = dao.insertMessage(message)

    suspend fun updateMessage(
        id: Long,
        text: String,
        savedOffline: Boolean,
        showCalmLink: Boolean,
        inlineCardType: String = ""
    ) = dao.updateMessage(id, text, savedOffline, showCalmLink, inlineCardType)

    suspend fun insertThought(record: ThoughtRecord) {
        dao.insertThought(record)
        val key = todayKey()
        val current = dao.getEntryByDate(key) ?: DailyEntry(dateKey = key)
        if (!current.dominoThought) {
            dao.upsertEntry(current.copy(dominoThought = true, updatedAt = System.currentTimeMillis()))
        }
        syncWidgetNow()
    }

    suspend fun deleteThought(id: Long) = dao.deleteThoughtById(id)

    suspend fun addGoal(title: String, smallerStep: String, category: String) {
        dao.insertGoal(
            MicroGoal(
                title = title.trim(),
                smallerStep = smallerStep.trim().ifEmpty { "Solo los primeros 2 minutos" },
                category = category,
                isShownOnWidget = true
            )
        )
        syncWidgetNow()
    }

    suspend fun toggleGoalDone(goal: MicroGoal) {
        val nextDone = !goal.isDone
        dao.updateGoal(goal.copy(isDone = nextDone))
        if (nextDone) {
            val key = todayKey()
            val current = dao.getEntryByDate(key) ?: DailyEntry(dateKey = key)
            val updated = when (goal.category) {
                "sueno" -> current.copy(dominoSleep = true)
                "mente" -> current.copy(dominoThought = true)
                else -> current.copy(dominoAction = true)
            }.copy(updatedAt = System.currentTimeMillis())
            dao.upsertEntry(updated)
        }
        syncWidgetNow()
    }

    suspend fun shrinkGoal(goal: MicroGoal) {
        if (goal.smallerStep.isNotBlank()) {
            dao.updateGoal(
                goal.copy(
                    title = goal.smallerStep,
                    smallerStep = "Respirar un momento y dar solo el primer gesto"
                )
            )
            syncWidgetNow()
        }
    }

    suspend fun deleteGoal(id: Long) {
        dao.deleteGoalById(id)
        syncWidgetNow()
    }

    suspend fun addMusic(item: SavedMusicItem) = dao.insertMusic(item)
    suspend fun deleteMusic(id: Long) = dao.deleteMusicById(id)

    suspend fun addBook(item: BookItem) = dao.insertBook(item)
    suspend fun updateBook(item: BookItem) = dao.updateBook(item)
    suspend fun deleteBook(id: Long) = dao.deleteBookById(id)

    suspend fun saveScreening(result: ScreeningResult) = dao.insertScreening(result)

    fun saveGroundedAnchor(rawText: String, sourceTag: String = "propia") {
        val clean = rawText.trim().take(280)
        if (clean.isEmpty()) return
        val existing = PreferencesStore.decodeGroundedAnchors(prefs.settings.value.groundedAnchorsJson)
        if (existing.any { it.text.equals(clean, ignoreCase = true) }) return
        val updated = listOf(GroundedAnchor(text = clean, sourceTag = sourceTag)) + existing
        prefs.update { it.copy(groundedAnchorsJson = PreferencesStore.encodeGroundedAnchors(updated)) }
    }

    fun deleteGroundedAnchor(id: String) {
        val existing = PreferencesStore.decodeGroundedAnchors(prefs.settings.value.groundedAnchorsJson)
        val updated = existing.filterNot { it.id == id }
        prefs.update { it.copy(groundedAnchorsJson = PreferencesStore.encodeGroundedAnchors(updated)) }
    }

    suspend fun shouldOfferBiweeklyScreening(): Boolean {
        val last = dao.getAllScreeningsOnce().firstOrNull() ?: return true
        val elapsedDays = (System.currentTimeMillis() - last.createdAt) / (1000L * 60 * 60 * 24)
        return elapsedDays >= 14
    }

    suspend fun wipeAllData() {
        dao.clearDailyEntries()
        dao.clearMessages()
        dao.clearThoughts()
        dao.clearGoals()
        dao.clearScreenings()
        dao.clearMusic()
        dao.clearBooks()
        prefs.resetAllKeepingDefaults()
        syncWidgetNow()
    }

    suspend fun syncWidgetNow() {
        val goals = dao.getAllGoalsOnce()
        val activeGoal = goals.firstOrNull { !it.isDone && it.isShownOnWidget }?.title
            ?: goals.firstOrNull { !it.isDone }?.title
            ?: "Un gesto pequeño basta por hoy."
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val cue = when (hour) {
            in 6..11 -> "Luz suave"
            in 12..18 -> "A tu ritmo"
            in 19..21 -> "Bajar revoluciones"
            else -> "Hora de descanso"
        }

        prefs.update {
            it.copy(
                lastWidgetGoal = activeGoal,
                lastWidgetCue = cue
            )
        }
        RemansoWidgetProvider.requestUpdate(context)
    }

    /**
     * Sober, 1-page printable/shareable Spanish clinical summary designed for a doctor or psychiatrist.
     * Contains NO diagnoses — only structured observations and medical differentials to rule out.
     */
    suspend fun buildClinicalSummaryText(): String {
        val settings = prefs.settings.value
        val entries = dao.getAllEntriesOnce().take(30)
        val screenings = dao.getAllScreeningsOnce().take(6)
        val thoughts = dao.getAllThoughtsOnce().take(5)
        val df = SimpleDateFormat("dd/MM/yyyy", Locale.US)

        val sb = StringBuilder()
        sb.append("RESUMEN CLÍNICO PERSONAL — REMANSO (1 página)\n")
        sb.append("Fecha de generación: ${df.format(Date())}\n")
        sb.append("Persona: ${settings.userName.ifBlank { "Usuario" }} · Notas locales, sin diagnósticos automáticos.\n")
        sb.append("------------------------------------------------------------\n\n")

        sb.append("1. RITMO CIRCADIANO Y SUEÑO (últimos ${entries.size} registros)\n")
        if (entries.isEmpty()) {
            sb.append("- Sin registros suficientes todavía.\n")
        } else {
            val report = com.example.domain.CircadianAnalytics.analyze(entries, maxDays = 30)
            val wakeSpread = when {
                report.wakeStdDevMinutes != null -> "±${report.wakeStdDevMinutes} min (variación ${report.wakeSpreadMinutes ?: 0} min)"
                report.wakeSpreadMinutes != null -> "variación aprox. de ${report.wakeSpreadMinutes} min"
                else -> "sin suficientes horarios registrados"
            }
            val melatoninNotes = entries.map { it.melatoninNote.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(4)

            sb.append(String.format(Locale.US, "- Sueño promedio: %.1f h/noche\n", report.avgSleepHours))
            sb.append("- Consistencia al despertar: $wakeSpread\n")
            sb.append("- Días con luz natural matutina registrada: ${report.sunlightDays} de ${entries.size}\n")
            if (melatoninNotes.isNotEmpty()) {
                sb.append("- Notas de melatonina (revisar dosis/horario con médico): ${melatoninNotes.joinToString(" | ")}\n")
            }
        }
        sb.append("\n")

        sb.append("2. CLIMA EMOCIONAL (cuadrantes sin puntaje rígido)\n")
        val quadrantCounts = entries.mapNotNull { MoodQuadrant.fromKey(it.moodQuadrant) }
            .groupingBy { it.label }
            .eachCount()
        if (quadrantCounts.isEmpty()) {
            sb.append("- Aún sin registros por cuadrante.\n")
        } else {
            quadrantCounts.entries.sortedByDescending { it.value }.forEach { (label, count) ->
                sb.append("- $label: $count días\n")
            }
        }
        sb.append("\n")

        sb.append("3. CRIBADOS ORIENTATIVOS (no sustituyen evaluación profesional)\n")
        if (screenings.isEmpty()) {
            sb.append("- No hay cuestionarios PHQ-9 ni GAD-7 guardados aún.\n")
        } else {
            screenings.forEach { s ->
                val dateLabel = df.format(Date(s.createdAt))
                val flag = if (s.selfHarmPositive) " [Ítem 9 positivo — explorar seguridad con calma]" else ""
                sb.append("- ${s.type} ($dateLabel): ${s.score} pts$flag\n")
            }
        }
        sb.append("\n")

        sb.append("4. PATRONES DE PENSAMIENTO / DISPARADORES FRECUENTES\n")
        val triggers = entries.map { it.trigger.trim() }.filter { it.isNotEmpty() }.distinct().take(4)
        val helped = entries.map { it.whatHelped.trim() }.filter { it.isNotEmpty() }.distinct().take(4)
        if (triggers.isNotEmpty()) sb.append("- Disparadores anotados: ${triggers.joinToString(" · ")}\n")
        if (helped.isNotEmpty()) sb.append("- Qué ayudó: ${helped.joinToString(" · ")}\n")
        if (thoughts.isNotEmpty()) {
            val tags = thoughts.map { it.patternTag.trim() }.filter { it.isNotEmpty() }.distinct().take(4)
            if (tags.isNotEmpty()) sb.append("- Sesgos observados: ${tags.joinToString(" · ")}\n")
        }
        if (triggers.isEmpty() && helped.isEmpty() && thoughts.isEmpty()) {
            sb.append("- Pendiente ir completando con el uso cotidiano.\n")
        }
        sb.append("\n")

        val hasMelatoninLogs = entries.any { it.melatoninNote.isNotBlank() }
        sb.append("5. PUNTOS PARA COMENTAR EN CONSULTA MÉDICA\n")
        sb.append("[ ] Evaluar causas físicas de cansancio que el médico considere (ej. tiroides, biometría hemática o vitaminas)\n")
        sb.append("[ ] Calidad del sueño / despertares nocturnos o ronquidos\n")
        if (hasMelatoninLogs) {
            sb.append("[ ] Revisar dosis y horario de la melatonina registrada en tus notas\n")
        }
        sb.append("[ ] Duración del ánimo bajo y cambios recientes de energía\n")

        return sb.toString()
    }

    suspend fun buildExportJson(): String {
        val settings = prefs.settings.value
        val entries = dao.getAllEntriesOnce()
        val msgs = dao.getAllMessagesOnce()
        val thoughtsList = dao.getAllThoughtsOnce()
        val goalsList = dao.getAllGoalsOnce()
        val screeningList = dao.getAllScreeningsOnce()
        val musicList = dao.getAllMusicOnce()
        val bookList = dao.getAllBooksOnce()

        val root = JSONObject().apply {
            put("app", "Remanso")
            put("schemaVersion", 3)
            put("exportedAt", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()))
            put("memorySummary", settings.memorySummary)
            put("sensitiveBlock", settings.sensitiveBlock)
            put("trustedContactName", settings.trustedContactName)
            put("trustedContactPhone", settings.trustedContactPhone)
            put("emergencyNumber", settings.emergencyNumber)
            put("groundedAnchorsJson", settings.groundedAnchorsJson)
            put("thinkingMapJson", settings.thinkingMapJson)
            put("autoUpdateThinkingMap", settings.autoUpdateThinkingMap)

            put("dailyEntries", JSONArray().apply {
                entries.forEach { e ->
                    put(JSONObject().apply {
                        put("dateKey", e.dateKey)
                        put("moodQuadrant", e.moodQuadrant)
                        put("mood", e.mood)
                        put("sleepHours", e.sleepHours.toDouble())
                        put("wakeTime", e.wakeTime)
                        put("sunlightDone", e.sunlightDone)
                        put("melatoninNote", e.melatoninNote)
                        put("didToday", e.didToday)
                        put("trigger", e.trigger)
                        put("whatHelped", e.whatHelped)
                        put("dominoSleep", e.dominoSleep)
                        put("dominoAction", e.dominoAction)
                        put("dominoThought", e.dominoThought)
                        put("updatedAt", e.updatedAt)
                    })
                }
            })

            put("goals", JSONArray().apply {
                goalsList.forEach { g ->
                    put(JSONObject().apply {
                        put("title", g.title)
                        put("smallerStep", g.smallerStep)
                        put("category", g.category)
                        put("isDone", g.isDone)
                        put("isShownOnWidget", g.isShownOnWidget)
                        put("createdAt", g.createdAt)
                    })
                }
            })

            put("thoughtRecords", JSONArray().apply {
                thoughtsList.forEach { t ->
                    put(JSONObject().apply {
                        put("thought", t.thought)
                        put("evidenceFor", t.evidenceFor)
                        put("evidenceAgainst", t.evidenceAgainst)
                        put("balancedThought", t.balancedThought)
                        put("patternTag", t.patternTag)
                        put("createdAt", t.createdAt)
                    })
                }
            })

            put("savedMusic", JSONArray().apply {
                musicList.forEach { m ->
                    put(JSONObject().apply {
                        put("title", m.title)
                        put("artist", m.artist)
                        put("moodTag", m.moodTag)
                        put("note", m.note)
                        put("youtubeUrl", m.youtubeUrl)
                        put("isSuggested", m.isSuggested)
                        put("createdAt", m.createdAt)
                    })
                }
            })

            put("books", JSONArray().apply {
                bookList.forEach { b ->
                    put(JSONObject().apply {
                        put("title", b.title)
                        put("author", b.author)
                        put("status", b.status)
                        put("reason", b.reason)
                        put("personalNote", b.personalNote)
                        put("isPublicDomain", b.isPublicDomain)
                        put("createdAt", b.createdAt)
                    })
                }
            })

            put("chatMessages", JSONArray().apply {
                msgs.forEach { m ->
                    put(JSONObject().apply {
                        put("role", m.role)
                        put("text", m.text)
                        put("mode", m.mode)
                        put("inlineCardType", m.inlineCardType)
                        put("showCalmLink", m.showCalmLink)
                        put("savedOffline", m.savedOffline)
                        put("createdAt", m.createdAt)
                    })
                }
            })

            put("screenings", JSONArray().apply {
                screeningList.forEach { s ->
                    put(JSONObject().apply {
                        put("type", s.type)
                        put("score", s.score)
                        put("answersCsv", s.answersCsv)
                        put("selfHarmPositive", s.selfHarmPositive)
                        put("createdAt", s.createdAt)
                    })
                }
            })
        }
        return root.toString(2)
    }

    /**
     * Parses and validates a Remanso backup JSON completely BEFORE replacing local tables,
     * ensuring a malformed or wrong file can never wipe existing user records.
     */
    suspend fun importFromJson(rawJson: String): Int {
        val root = JSONObject(rawJson)
        if (root.optString("app") != "Remanso") {
            throw IllegalArgumentException("El archivo no corresponde a una copia de Remanso.")
        }

        val dateKeyRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")
        val allowedRoles = setOf("user", "model", "divider")

        val parsedEntries = mutableListOf<DailyEntry>()
        root.optJSONArray("dailyEntries")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val dateKey = o.optString("dateKey").trim()
                if (!dateKeyRegex.matches(dateKey)) continue
                val rawSleep = o.optDouble("sleepHours", 0.0)
                val safeSleep = if (rawSleep.isFinite()) rawSleep.toFloat().coerceIn(0f, 16f) else 0f
                parsedEntries.add(
                    DailyEntry(
                        dateKey = dateKey,
                        moodQuadrant = o.optString("moodQuadrant"),
                        mood = o.optInt("mood", 5).coerceIn(1, 9),
                        sleepHours = safeSleep,
                        wakeTime = o.optString("wakeTime"),
                        sunlightDone = o.optBoolean("sunlightDone", false),
                        melatoninNote = o.optString("melatoninNote"),
                        didToday = o.optString("didToday"),
                        trigger = o.optString("trigger"),
                        whatHelped = o.optString("whatHelped"),
                        dominoSleep = o.optBoolean("dominoSleep", false),
                        dominoAction = o.optBoolean("dominoAction", false),
                        dominoThought = o.optBoolean("dominoThought", false),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val parsedGoals = mutableListOf<MicroGoal>()
        root.optJSONArray("goals")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val title = o.optString("title").trim()
                if (title.isEmpty()) continue
                parsedGoals.add(
                    MicroGoal(
                        title = title,
                        smallerStep = o.optString("smallerStep"),
                        category = o.optString("category", "calma"),
                        isDone = o.optBoolean("isDone", false),
                        isShownOnWidget = o.optBoolean("isShownOnWidget", true),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val parsedThoughts = mutableListOf<ThoughtRecord>()
        root.optJSONArray("thoughtRecords")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val t = o.optString("thought").trim()
                if (t.isEmpty()) continue
                parsedThoughts.add(
                    ThoughtRecord(
                        thought = t,
                        evidenceFor = o.optString("evidenceFor"),
                        evidenceAgainst = o.optString("evidenceAgainst"),
                        balancedThought = o.optString("balancedThought"),
                        patternTag = o.optString("patternTag"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val parsedMusic = mutableListOf<SavedMusicItem>()
        root.optJSONArray("savedMusic")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val title = o.optString("title").trim()
                if (title.isEmpty()) continue
                parsedMusic.add(
                    SavedMusicItem(
                        title = title,
                        artist = o.optString("artist"),
                        moodTag = o.optString("moodTag", "Calma"),
                        note = o.optString("note"),
                        youtubeUrl = o.optString("youtubeUrl"),
                        isSuggested = o.optBoolean("isSuggested", false),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val parsedBooks = mutableListOf<BookItem>()
        root.optJSONArray("books")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val title = o.optString("title").trim()
                if (title.isEmpty()) continue
                parsedBooks.add(
                    BookItem(
                        title = title,
                        author = o.optString("author"),
                        status = o.optString("status", "por_leer"),
                        reason = o.optString("reason"),
                        personalNote = o.optString("personalNote"),
                        isPublicDomain = o.optBoolean("isPublicDomain", false),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val parsedMessages = mutableListOf<ChatMessage>()
        root.optJSONArray("chatMessages")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val text = o.optString("text")
                if (text.isEmpty()) continue
                val role = o.optString("role", "model").takeIf { it in allowedRoles } ?: "model"
                parsedMessages.add(
                    ChatMessage(
                        role = role,
                        text = text,
                        mode = o.optString("mode", "escuchar"),
                        inlineCardType = o.optString("inlineCardType"),
                        showCalmLink = o.optBoolean("showCalmLink", false),
                        savedOffline = o.optBoolean("savedOffline", false),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val parsedScreenings = mutableListOf<ScreeningResult>()
        root.optJSONArray("screenings")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val type = o.optString("type").trim()
                if (type.isEmpty()) continue
                parsedScreenings.add(
                    ScreeningResult(
                        type = type,
                        score = o.optInt("score", 0).coerceIn(0, 27),
                        answersCsv = o.optString("answersCsv"),
                        selfHarmPositive = o.optBoolean("selfHarmPositive", false),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        // Replace local records atomically inside a database transaction
        runInTransaction {
            dao.clearDailyEntries()
            dao.clearGoals()
            dao.clearThoughts()
            dao.clearMusic()
            dao.clearBooks()
            dao.clearMessages()
            dao.clearScreenings()

            parsedEntries.forEach { dao.upsertEntry(it) }
            parsedGoals.forEach { dao.insertGoal(it) }
            parsedThoughts.forEach { dao.insertThought(it) }
            parsedMusic.forEach { dao.insertMusic(it) }
            parsedBooks.forEach { dao.insertBook(it) }
            parsedMessages.forEach { dao.insertMessage(it) }
            parsedScreenings.forEach { dao.insertScreening(it) }
        }

        prefs.update { cur ->
            cur.copy(
                memorySummary = root.optString("memorySummary", cur.memorySummary),
                sensitiveBlock = root.optString("sensitiveBlock", cur.sensitiveBlock),
                trustedContactName = root.optString("trustedContactName", cur.trustedContactName),
                trustedContactPhone = root.optString("trustedContactPhone", cur.trustedContactPhone),
                emergencyNumber = root.optString("emergencyNumber", cur.emergencyNumber).ifBlank { "911" },
                groundedAnchorsJson = root.optString("groundedAnchorsJson", cur.groundedAnchorsJson).ifBlank { "[]" },
                thinkingMapJson = if (root.has("thinkingMapJson")) {
                    com.example.domain.ThinkingMapCodec.encode(
                        com.example.domain.ThinkingMapCodec.decode(root.optString("thinkingMapJson", "{}"))
                    )
                } else cur.thinkingMapJson,
                autoUpdateThinkingMap = if (root.has("autoUpdateThinkingMap")) {
                    root.optBoolean("autoUpdateThinkingMap", cur.autoUpdateThinkingMap)
                } else cur.autoUpdateThinkingMap
            )
        }
        syncWidgetNow()

        return parsedEntries.size + parsedMessages.size + parsedThoughts.size +
            parsedGoals.size + parsedMusic.size + parsedBooks.size + parsedScreenings.size
    }

    suspend fun recentContextForAi(
        state: com.example.domain.ConversationState = com.example.domain.ConversationState.CALMA_COTIDIANA,
        facets: Set<com.example.domain.ContextFacet> = emptySet()
    ): String {
        val settings = prefs.settings.value
        val allEntries = dao.getAllEntriesOnce().take(21)
        val report = com.example.domain.CircadianAnalytics.analyze(allEntries)
        val latestThoughts = dao.getAllThoughtsOnce().take(3)
        val personalMap = com.example.domain.PersonalInsightEngine.buildPersonalMap(allEntries, latestThoughts, report)
        val groundedAnchors = PreferencesStore.decodeGroundedAnchors(settings.groundedAnchorsJson).take(3)
        val chapters = com.example.domain.MemoryChapters.parse(settings.memorySummary)

        val sb = StringBuilder()
        // Selective memory: during acute anxiety or crisis, send ONLY grounding essentials (zero clutter)
        if (state == com.example.domain.ConversationState.ANSIEDAD_AGUDA ||
            state == com.example.domain.ConversationState.CRISIS_SEGURIDAD
        ) {
            if (groundedAnchors.isNotEmpty()) {
                sb.append("ANCLAS PROPIAS DE CALMA:\n")
                groundedAnchors.forEach { sb.append("- «${it.text}»\n") }
            }
            if (personalMap.effectiveReliefs.isNotEmpty()) {
                sb.append("LO QUE LE HA DADO AIRE: ${personalMap.effectiveReliefs.joinToString(" · ")}\n")
            }
            if (com.example.domain.ContextFacet.SLEEP_CIRCADIAN in facets && allEntries.isNotEmpty()) {
                allEntries.take(2).forEach { e ->
                    sb.append("NOCHE ${e.dateKey}: ${e.sleepHours}h\n")
                }
            }
            if (settings.shareSummaryWithAi && settings.shareSensitiveWithAi && settings.sensitiveBlock.isNotBlank()) {
                sb.append(settings.sensitiveBlock.trim().take(360)).append("\n")
            }
            return sb.toString().trim()
        }

        // Respect "Usar mi contexto al conversar" strictly on non-crisis turns:
        // when turned off, start every conversation from scratch with zero stored history.
        if (!settings.shareSummaryWithAi) {
            return ""
        }

        if (settings.shareSummaryWithAi) {
            val selectedChapters = buildList {
                if (facets.isEmpty()) {
                    // Keep casual chats grounded in the present: share forward-looking intent only,
                    // without pushing past biography into every everyday message.
                    if (chapters.goals.isNotBlank()) add(chapters.goals.take(260))
                } else {
                    if (com.example.domain.ContextFacet.MUSIC_REHEARSAL in facets && chapters.identity.isNotBlank()) {
                        add(chapters.identity.take(420))
                    }
                    if ((com.example.domain.ContextFacet.DECISION_LIMITS in facets ||
                            com.example.domain.ContextFacet.SELF_CRITICISM in facets ||
                            state == com.example.domain.ConversationState.PROFUNDIDAD_DECISION) &&
                        chapters.moment.isNotBlank()
                    ) {
                        add(chapters.moment.take(420))
                    }
                    if ((com.example.domain.ContextFacet.MEDICAL_CONSULT in facets ||
                            com.example.domain.ContextFacet.SLEEP_CIRCADIAN in facets) &&
                        chapters.health.isNotBlank()
                    ) {
                        add("CONSULTA/SALUD: ${chapters.health.take(360)}")
                    }
                    if (chapters.goals.isNotBlank()) add(chapters.goals.take(260))
                }
            }
            if (selectedChapters.isNotEmpty()) {
                sb.append("CONTEXTO DE FONDO (solo si ilumina lo actual; no lo recites ni lo repitas si el tema es otro):\n")
                    .append(selectedChapters.joinToString("\n"))
                    .append("\n")
            }
            if (settings.shareSensitiveWithAi && settings.sensitiveBlock.isNotBlank()) {
                sb.append(settings.sensitiveBlock.trim().take(420)).append("\n")
            }
        }

        if (groundedAnchors.isNotEmpty() &&
            (facets.isEmpty() || com.example.domain.ContextFacet.SELF_CRITICISM in facets || state == com.example.domain.ConversationState.DESVELO_SUAVE)
        ) {
            sb.append("ANCLAS PROPIAS:\n")
            groundedAnchors.forEach { sb.append("- «${it.text}»\n") }
        }

        val wantsSleep = facets.isEmpty() ||
            com.example.domain.ContextFacet.SLEEP_CIRCADIAN in facets ||
            com.example.domain.ContextFacet.MEDICAL_CONSULT in facets ||
            state == com.example.domain.ConversationState.DESVELO_SUAVE
        if (allEntries.isNotEmpty() && wantsSleep) {
            sb.append("RITMO (${allEntries.size} d):")
            if (report.avgSleepHours > 0f) sb.append(" sueño=${String.format(java.util.Locale.US, "%.1f", report.avgSleepHours)}h")
            report.regularityScore?.let { sb.append(" reg=$it") }
            report.wakeStdDevMinutes?.let { sb.append(" sd=±${it}m") }
            sb.append(" luz=${report.sunlightDays}/${allEntries.size}\n")
            personalMap.multiDayMomentumNote?.let { sb.append("- $it\n") }
            val daysToSend = if (com.example.domain.ContextFacet.SLEEP_CIRCADIAN in facets || com.example.domain.ContextFacet.MEDICAL_CONSULT in facets) 5 else 3
            allEntries.take(daysToSend).forEach { e ->
                val quad = MoodQuadrant.fromKey(e.moodQuadrant)?.label ?: "-"
                sb.append("${e.dateKey}:$quad ${e.sleepHours}h")
                if (e.sunlightDone) sb.append(" luz")
                if (e.melatoninNote.isNotBlank() && com.example.domain.ContextFacet.SLEEP_CIRCADIAN in facets) {
                    sb.append(" mel=${e.melatoninNote.take(28)}")
                }
                if (e.whatHelped.isNotBlank()) sb.append(" ayudó=${e.whatHelped.take(36)}")
                sb.append("\n")
            }
        } else if (personalMap.effectiveReliefs.isNotEmpty()) {
            sb.append("DIO AIRE: ${personalMap.effectiveReliefs.joinToString(" · ")}\n")
        }

        if (com.example.domain.ContextFacet.SELF_CRITICISM in facets || state == com.example.domain.ConversationState.PROFUNDIDAD_DECISION) {
            if (latestThoughts.isNotEmpty()) {
                sb.append("REVISIONES TCC: ${latestThoughts.joinToString(" | ") { "\"${it.thought.take(36)}\"->\"${it.balancedThought.take(36)}\"" }}\n")
            }
        }

        if (com.example.domain.ContextFacet.DECISION_LIMITS in facets || facets.isEmpty()) {
            val goalsList = dao.getAllGoalsOnce().filter { !it.isDone }.take(2)
            if (goalsList.isNotEmpty()) {
                sb.append("PASOS ACTIVOS: ${goalsList.joinToString(" | ") { it.title.take(48) }}\n")
            }
        }

        if (com.example.domain.ContextFacet.MEDICAL_CONSULT in facets) {
            val latestScreenings = dao.getAllScreeningsOnce().take(2)
            if (latestScreenings.isNotEmpty()) {
                sb.append("CRIBADOS: ${latestScreenings.joinToString(", ") { "${it.type}=${it.score}" }}\n")
            }
        } else if (facets.isEmpty() && shouldOfferBiweeklyScreening()) {
            sb.append("CRIBADO QUINCENAL DISPONIBLE: sí (sin presionar)\n")
        }

        // Cross-check real body-mind sleep signal with emotional heaviness / self-criticism / depth
        val recentShortNights = allEntries.take(3).count { it.sleepHours in 0.5f..6.2f }
        val heavyRecentDay = allEntries.firstOrNull()?.let {
            it.moodQuadrant == MoodQuadrant.PESADO.key || it.moodQuadrant == MoodQuadrant.INQUIETO.key || it.mood <= 4
        } == true
        val reflectiveOrCritical = com.example.domain.ContextFacet.SELF_CRITICISM in facets ||
            com.example.domain.ContextFacet.DECISION_LIMITS in facets ||
            state == com.example.domain.ConversationState.PROFUNDIDAD_DECISION ||
            heavyRecentDay
        val bodyMindSignal = when {
            recentShortNights >= 2 && reflectiveOrCritical ->
                "Lleva $recentShortNights noches recientes cortas (<6.2h) mientras procesa un momento exigente o pesado; si viene al caso, pregunta con tacto si el cansancio puede estar tiñendo la lente antes de sacar conclusiones grandes."
            report.avgSleepHours in 0.5f..6.0f && allEntries.size >= 4 && reflectiveOrCritical ->
                "Promedio reciente de sueño bajo (${String.format(java.util.Locale.US, "%.1f", report.avgSleepHours)}h en ${allEntries.size} días); tenlo presente como posible amplificador del malestar."
            else -> ""
        }

        val thinkingMap = com.example.domain.ThinkingMapCodec.decode(settings.thinkingMapJson)
        val mapBlock = com.example.domain.ThinkingMapCodec.formatForPrompt(
            map = thinkingMap,
            bodyMindSignal = bodyMindSignal
        )
        if (mapBlock.isNotBlank()) {
            sb.append(mapBlock).append("\n")
        }

        return sb.toString().trim()
    }

    companion object {
        fun buildObservations(entries: List<DailyEntry>, thoughts: List<ThoughtRecord>): List<PatternObservation> {
            val list = mutableListOf<PatternObservation>()
            if (entries.size < 3) {
                list.add(
                    PatternObservation(
                        title = "Aún se dibuja el ritmo",
                        question = "Con unos días de check-in suave y horario al despertar, podremos notar si la luz natural y el sueño te dan más aire."
                    )
                )
                return list
            }

            val wellSlept = entries.filter { it.sleepHours >= 7f }
            val shortSlept = entries.filter { it.sleepHours < 6.5f }
            if (wellSlept.isNotEmpty() && shortSlept.isNotEmpty()) {
                val avgWell = wellSlept.map { it.mood }.average()
                val avgShort = shortSlept.map { it.mood }.average()
                if (abs(avgWell - avgShort) >= 0.7) {
                    list.add(
                        PatternObservation(
                            title = "Sueño y claridad",
                            question = "En tus días con 7h o más de sueño tiendes a sentirte distinto que cuando duermes poco. ¿Notas más rumiación al trasnochar?"
                        )
                    )
                }
            }

            val sunDays = entries.count { it.sunlightDone }
            if (sunDays >= 2) {
                list.add(
                    PatternObservation(
                        title = "Ancla matutina",
                        question = "Marcaste luz natural $sunDays veces recientemente. ¿Cambió algo en tu energía o en la hora en que te dio sueño por la noche?"
                    )
                )
            }

            val heavyDays = entries.take(7).count { it.moodQuadrant == MoodQuadrant.PESADO.key || it.mood <= 3 }
            if (heavyDays >= 4) {
                list.add(
                    PatternObservation(
                        title = "Días seguidos con mucho peso",
                        question = "Has marcado varios días pesados seguidos. Si tienes oportunidad, valdría la pena llevar tu expediente de 1 página a consulta médica o de salud mental."
                    )
                )
            }

            if (thoughts.isNotEmpty()) {
                val topPattern = thoughts.map { it.patternTag.trim() }
                    .filter { it.isNotEmpty() }
                    .groupingBy { it }
                    .eachCount()
                    .maxByOrNull { it.value }
                if (topPattern != null) {
                    list.add(
                        PatternObservation(
                            title = "Lo que vuelve seguido",
                            question = "Últimamente ha aparecido bastante «${topPattern.key}». ¿Notas si suele volver cuando el día se siente más pesado?"
                        )
                    )
                }
            }

            return list
        }
    }
}
