package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.ai.GeminiCompanion
import com.example.audio.AdaptiveMusicCatalog
import com.example.audio.AdaptiveSoundMode
import com.example.audio.AdaptiveTrack
import com.example.audio.AmbientAudioEngine
import com.example.audio.AudioUiState
import com.example.audio.NoiseBedEngine
import com.example.audio.NoiseBedType
import com.example.audio.NoiseBedUiState
import com.example.audio.VoiceReplyEngine
import com.example.data.BackdropStyle
import com.example.data.BookItem
import com.example.data.ChatMessage
import com.example.data.CompanionPace
import com.example.data.DailyEntry
import com.example.data.GroundedAnchor
import com.example.data.LibraryContent
import com.example.data.MicroGoal
import com.example.data.MoodQuadrant
import com.example.data.PatternObservation
import com.example.data.PreferencesStore
import com.example.data.ProfileImportResult
import com.example.data.ProfilePortableCodec
import com.example.data.PublicDomainQuote
import com.example.data.RemansoDatabase
import com.example.data.RemansoRepository
import com.example.data.RemansoSettings
import com.example.data.ReplyLength
import com.example.data.SavedMusicItem
import com.example.data.ScreeningResult
import com.example.data.ThoughtRecord
import com.example.diagnostics.LocalDiagnostics
import com.example.domain.CircadianAnalytics
import com.example.domain.CircadianReport
import com.example.domain.ClinicalScenario
import com.example.domain.ConversationState
import com.example.domain.MemoryChapters
import com.example.domain.PersonalInsightEngine
import com.example.domain.PersonalMapReport
import com.example.domain.RehearsalLens
import com.example.domain.SundayLetter
import com.example.domain.SundayLetterEngine
import com.example.domain.ActiveTension
import com.example.domain.CalibrationSignal
import com.example.domain.HypothesisStatus
import com.example.domain.LivingThinkingMap
import com.example.domain.ThinkingHypothesis
import com.example.domain.ThinkingMapCodec
import com.example.domain.ThinkingMapDelta
import com.example.export.ClinicalPdfExporter
import com.example.notifications.ReminderScheduler
import com.example.security.RemansoCrypto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val TAG = "RemansoViewModel"

sealed interface ChatStreamState {
    data object Idle : ChatStreamState
    data class Thinking(val label: String = "Leyéndote…") : ChatStreamState
    data class Streaming(val text: String) : ChatStreamState
    data class Notice(val text: String) : ChatStreamState
}

class RemansoViewModel(application: Application) : AndroidViewModel(application) {
    private val db = RemansoDatabase.getInstance(application)
    val prefs = PreferencesStore(application)
    private val repo = RemansoRepository(
        context = application,
        dao = db.dao(),
        prefs = prefs,
        runInTransaction = { block -> db.withTransaction { block() } }
    )
    private val companion = GeminiCompanion(application)
    val audio = AmbientAudioEngine(application)
    val noiseBed = NoiseBedEngine()
    private val voiceReply = VoiceReplyEngine(
        context = application,
        onSpeakingStateChanged = { speaking ->
            audio.setExternalDuck(speaking)
            noiseBed.setExternalDuck(speaking)
        }
    )

    val settings: StateFlow<RemansoSettings> = prefs.settings
    val audioState: StateFlow<AudioUiState> = audio.state
    val noiseBedState: StateFlow<NoiseBedUiState> = noiseBed.state
    val speakingMessageId: StateFlow<Long?> = voiceReply.speakingMessageId

    private var adaptiveTrackSeed = 0
    private val cachedOnlineStations = mutableMapOf<AdaptiveSoundMode, List<AdaptiveTrack>>()
    private val failedRadioUrls = mutableSetOf<String>()
    private val _isDiscoveringAudio = MutableStateFlow(false)
    val isDiscoveringAudio: StateFlow<Boolean> = _isDiscoveringAudio.asStateFlow()

    val dailyEntries: StateFlow<List<DailyEntry>> = repo.dailyEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val circadianReport: StateFlow<CircadianReport> = dailyEntries
        .map { CircadianAnalytics.analyze(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CircadianAnalytics.analyze(emptyList()))

    val todayEntry: StateFlow<DailyEntry?> = repo.observeTodayEntry()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val messages: StateFlow<List<ChatMessage>> = repo.messages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val thoughts: StateFlow<List<ThoughtRecord>> = repo.thoughts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val goals: StateFlow<List<MicroGoal>> = repo.goals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val screenings: StateFlow<List<ScreeningResult>> = repo.screenings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val books: StateFlow<List<BookItem>> = repo.books
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val observations: StateFlow<List<PatternObservation>> = dailyEntries
        .combine(thoughts) { entries, thoughtList ->
            RemansoRepository.buildObservations(entries, thoughtList)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val personalMap: StateFlow<PersonalMapReport> = combine(dailyEntries, thoughts, circadianReport) { entries, thoughtList, report ->
        PersonalInsightEngine.buildPersonalMap(entries, thoughtList, report)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        PersonalInsightEngine.buildPersonalMap(emptyList(), emptyList(), CircadianAnalytics.analyze(emptyList()))
    )

    val sundayLetter: StateFlow<SundayLetter> = combine(dailyEntries, thoughts, circadianReport, personalMap, settings) { entries, thoughtList, report, map, curSettings ->
        SundayLetterEngine.buildLetter(entries, thoughtList, report, map, userName = curSettings.userName)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        SundayLetterEngine.buildLetter(
            emptyList(),
            emptyList(),
            CircadianAnalytics.analyze(emptyList()),
            PersonalInsightEngine.buildPersonalMap(emptyList(), emptyList(), CircadianAnalytics.analyze(emptyList())),
            userName = prefs.settings.value.userName
        )
    )

    val groundedAnchors: StateFlow<List<GroundedAnchor>> = settings
        .map { PreferencesStore.decodeGroundedAnchors(it.groundedAnchorsJson) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val thinkingMap: StateFlow<LivingThinkingMap> = settings
        .map { ThinkingMapCodec.decode(it.thinkingMapJson) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LivingThinkingMap())

    private val _pendingThinkingDelta = MutableStateFlow<ThinkingMapDelta?>(null)
    val pendingThinkingDelta: StateFlow<ThinkingMapDelta?> = _pendingThinkingDelta.asStateFlow()

    private val _calibratableMessageId = MutableStateFlow<Long?>(null)
    val calibratableMessageId: StateFlow<Long?> = _calibratableMessageId.asStateFlow()

    // Single-screen sanctuary UI overlays (progressive disclosure)
    private val _showSighSheet = MutableStateFlow(false)
    val showSighSheet: StateFlow<Boolean> = _showSighSheet.asStateFlow()

    private val _showDiscreetPanel = MutableStateFlow(false)
    val showDiscreetPanel: StateFlow<Boolean> = _showDiscreetPanel.asStateFlow()

    private val _showRehearsalDesk = MutableStateFlow(false)
    val showRehearsalDesk: StateFlow<Boolean> = _showRehearsalDesk.asStateFlow()

    private val _showClinicalGuide = MutableStateFlow(false)
    val showClinicalGuide: StateFlow<Boolean> = _showClinicalGuide.asStateFlow()

    private val _rehearsalAiTip = MutableStateFlow<String?>(null)
    val rehearsalAiTip: StateFlow<String?> = _rehearsalAiTip.asStateFlow()

    private val _isLoadingRehearsalTip = MutableStateFlow(false)
    val isLoadingRehearsalTip: StateFlow<Boolean> = _isLoadingRehearsalTip.asStateFlow()

    private val _sundayPolishOverride = MutableStateFlow<String?>(null)
    val sundayPolishOverride: StateFlow<String?> = _sundayPolishOverride.asStateFlow()

    private val _isPolishingSunday = MutableStateFlow(false)
    val isPolishingSunday: StateFlow<Boolean> = _isPolishingSunday.asStateFlow()

    private val _panelFocusSection = MutableStateFlow<String?>(null)
    val panelFocusSection: StateFlow<String?> = _panelFocusSection.asStateFlow()

    private val _activeScreeningType = MutableStateFlow<String?>(null)
    val activeScreeningType: StateFlow<String?> = _activeScreeningType.asStateFlow()

    private val _streamState = MutableStateFlow<ChatStreamState>(ChatStreamState.Idle)
    val streamState: StateFlow<ChatStreamState> = _streamState.asStateFlow()

    private val _isAcuteAnxietyMode = MutableStateFlow(false)
    val isAcuteAnxietyMode: StateFlow<Boolean> = _isAcuteAnxietyMode.asStateFlow()

    private val _eligibleDeepenMessageId = MutableStateFlow<Long?>(null)
    val eligibleDeepenMessageId: StateFlow<Long?> = _eligibleDeepenMessageId.asStateFlow()

    private var lastDeepenUserText: String = ""
    private var lastDeepenModelText: String = ""
    private var lastDeepenContext: String = ""
    private var liveThreadSummary: String = ""
    private var lastSummarizedCount: Int = 0
    private var lastThinkingMapCount: Int = 0
    private var speakNextReply: Boolean = false
    private var backgroundMaintenanceJob: kotlinx.coroutines.Job? = null

    private val _isLocked = MutableStateFlow(prefs.settings.value.isPinEnabled)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _pinStatusMessage = MutableStateFlow<String?>(null)
    val pinStatusMessage: StateFlow<String?> = _pinStatusMessage.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _aiMusicSuggestions = MutableStateFlow<List<GeminiCompanion.MusicSuggestion>>(emptyList())
    val aiMusicSuggestions: StateFlow<List<GeminiCompanion.MusicSuggestion>> = _aiMusicSuggestions.asStateFlow()

    private val _isLoadingMusicAi = MutableStateFlow(false)
    val isLoadingMusicAi: StateFlow<Boolean> = _isLoadingMusicAi.asStateFlow()

    private val _isLoadingBookAi = MutableStateFlow(false)
    val isLoadingBookAi: StateFlow<Boolean> = _isLoadingBookAi.asStateFlow()

    private val _quoteIndex = MutableStateFlow(Calendar.getInstance().get(Calendar.DAY_OF_YEAR))
    val currentQuote: StateFlow<PublicDomainQuote> = _quoteIndex
        .combine(MutableStateFlow(Unit)) { idx, _ -> LibraryContent.dailyQuote(idx) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LibraryContent.publicDomainQuotes.first())

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
            val s = prefs.settings.value
            audio.setVolume(s.soundVolume)
            if (s.soundMuted) audio.toggleMute()
            if (s.hasCustomAudio && s.customAudioUri != AmbientAudioEngine.BUILTIN_GYMNOPEDIE_KEY) {
                audio.configureCustomTrack(s.customAudioUri, s.customAudioTitle)
            }
            if (s.hasDecryptWarning) {
                _statusBanner.value = "No se pudieron leer algunos textos cifrados del teléfono; el resto de tu diario sigue intacto."
            }
            LocalDiagnostics.record("APP_READY")
        }
    }

    fun openTabFromKey(tabKey: String?) {
        when (tabKey) {
            "calm" -> {
                _showDiscreetPanel.value = false
                _showSighSheet.value = true
            }
            "chat" -> {
                _showDiscreetPanel.value = false
                _showSighSheet.value = false
            }
        }
    }

    fun openSighSheet() { _showSighSheet.value = true }
    fun dismissSighSheet() { _showSighSheet.value = false }

    fun openRehearsalDesk() {
        _showDiscreetPanel.value = false
        _showRehearsalDesk.value = true
    }

    fun dismissRehearsalDesk() { _showRehearsalDesk.value = false }

    fun openClinicalGuide() {
        _showDiscreetPanel.value = false
        _showClinicalGuide.value = true
    }

    fun dismissClinicalGuide() { _showClinicalGuide.value = false }

    fun exploreClinicalScenario(scenario: ClinicalScenario) {
        _showClinicalGuide.value = false
        sendChatMessage(scenario.chatPrompt)
    }

    fun requestRehearsalTip(lens: RehearsalLens, focus: String, lowEnergy: Boolean) {
        if (_isLoadingRehearsalTip.value) return
        if (!companion.isOnline()) {
            _statusBanner.value = "Sin conexión. El plan paso a paso funciona igual sin internet."
            return
        }
        _isLoadingRehearsalTip.value = true
        viewModelScope.launch {
            try {
                val tip = companion.rehearsalTip(lens.label, focus, lowEnergy, userName = settings.value.userName)
                if (tip.isNotBlank()) _rehearsalAiTip.value = tip
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Rehearsal tip error", e)
                _statusBanner.value = companion.describeError(e)
            } finally {
                _isLoadingRehearsalTip.value = false
            }
        }
    }

    fun bringRehearsalToChat(prompt: String) {
        _showRehearsalDesk.value = false
        sendChatMessage(prompt)
    }

    fun polishSundayLetter() {
        if (_isPolishingSunday.value) return
        if (!companion.isOnline()) {
            _statusBanner.value = "Sin conexión. Tu Nota del domingo local sigue lista aquí."
            return
        }
        _isPolishingSunday.value = true
        viewModelScope.launch {
            try {
                val letter = sundayLetter.value
                val refined = companion.polishSundayLetter(letter.bodyParagraph, settings.value.memorySummary, userName = settings.value.userName)
                if (refined.isNotBlank()) _sundayPolishOverride.value = refined
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Sunday letter polish error", e)
                _statusBanner.value = companion.describeError(e)
            } finally {
                _isPolishingSunday.value = false
            }
        }
    }

    fun reflectSundayLetterInChat(prompt: String) {
        _showDiscreetPanel.value = false
        sendChatMessage(prompt)
    }

    fun openDiscreetPanel(focusSection: String? = null) {
        _panelFocusSection.value = focusSection
        _showDiscreetPanel.value = true
    }

    fun dismissDiscreetPanel() {
        _showDiscreetPanel.value = false
        _panelFocusSection.value = null
    }

    fun startScreening(type: String) { _activeScreeningType.value = type }
    fun dismissScreening() { _activeScreeningType.value = null }
    fun clearStatusBanner() { _statusBanner.value = null }
    fun showStatusNotice(message: String) {
        if (message.isNotBlank()) _statusBanner.value = message
    }

    fun sendVoiceMessage(spokenText: String) {
        val text = spokenText.trim()
        if (text.isEmpty() || _streamState.value is ChatStreamState.Thinking || _streamState.value is ChatStreamState.Streaming) {
            return
        }
        speakNextReply = true
        sendChatMessage(text)
    }

    fun toggleSpeakMessage(message: ChatMessage) {
        if (message.role == "divider" || message.text.isBlank()) return
        voiceReply.toggleSpeak(message.id, message.text)
    }

    fun stopSpeaking() {
        voiceReply.stop()
    }

    fun updateAutoSpeakReplies(enabled: Boolean) {
        prefs.update { it.copy(autoSpeakReplies = enabled) }
        if (!enabled) voiceReply.stop()
        _statusBanner.value = if (enabled) "Leeré las respuestas en voz alta." else "Lectura automática desactivada."
    }

    fun startNewConversation() {
        if (_streamState.value is ChatStreamState.Thinking || _streamState.value is ChatStreamState.Streaming) return
        val last = messages.value.lastOrNull()
        if (last?.role == "divider") {
            _statusBanner.value = "Ya estás en una conversación nueva."
            return
        }
        voiceReply.stop()
        liveThreadSummary = ""
        lastSummarizedCount = 0
        lastThinkingMapCount = 0
        _eligibleDeepenMessageId.value = null
        _calibratableMessageId.value = null
        _isAcuteAnxietyMode.value = false
        val dateLabel = SimpleDateFormat("d MMM · HH:mm", Locale.forLanguageTag("es")).format(Date())
        viewModelScope.launch {
            repo.insertMessage(
                ChatMessage(
                    role = "divider",
                    text = "Nueva conversación · $dateLabel",
                    mode = "divider",
                    savedOffline = false,
                    showCalmLink = false
                )
            )
            _statusBanner.value = "Nueva conversación lista. Lo anterior sigue guardado arriba."
        }
    }

    fun sendChatMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty() || _streamState.value is ChatStreamState.Thinking || _streamState.value is ChatStreamState.Streaming) {
            return
        }
        viewModelScope.launch {
            val userMsgId = repo.insertMessage(
                ChatMessage(
                    role = "user",
                    text = text,
                    mode = "escuchar",
                    savedOffline = false,
                    showCalmLink = false
                )
            )
            val prior = PersonalInsightEngine.sliceActiveThread(messages.value.filter { it.id != userMsgId })
            dispatchMessageToCompanion(userMsgId, text, prior)
        }
    }

    fun retryOfflineMessage(message: ChatMessage) {
        if (message.role != "user" || _streamState.value is ChatStreamState.Thinking || _streamState.value is ChatStreamState.Streaming) {
            return
        }
        viewModelScope.launch {
            val prior = PersonalInsightEngine.sliceActiveThread(messages.value, upToId = message.id)
            dispatchMessageToCompanion(message.id, message.text, prior)
        }
    }

    private fun salutePrefix(): String =
        settings.value.userName.trim().takeIf { it.isNotBlank() }?.let { "$it, " } ?: ""

    private suspend fun dispatchMessageToCompanion(
        userMsgId: Long,
        text: String,
        priorMessages: List<ChatMessage>
    ) {
        val hasSafetySignal = companion.detectSafetySignal(text)
        val offlineCard = companion.detectOfflineCard(text)
        val salute = salutePrefix()

        // Pause any silent background AI work immediately so the foreground turn gets 100% quota & socket bandwidth
        if (backgroundMaintenanceJob?.isActive == true) {
            backgroundMaintenanceJob?.cancel()
            LocalDiagnostics.record("AI_BG_DEFERRED", detail = "foreground_turn")
        }

        if (!companion.isOnline()) {
            repo.updateMessage(userMsgId, text, savedOffline = true, showCalmLink = hasSafetySignal, inlineCardType = "")
            val offlineReply = when (offlineCard) {
                "SUPPORT" -> "${salute}leí lo que escribiste y me importa que estés a salvo. Ahora mismo no hay conexión, así que dejé tu nota aquí. ¿Estás pensando en hacerte daño? Si el peso sube, no te quedes solo: puedes abrir el apoyo cercano aquí abajo."
                "BREATHING" -> "Ahora mismo no hay conexión, pero guardé tu nota. Si sientes el pecho apretado o la mente acelerada, aquí te dejo el suspiro fisiológico — funciona sin internet."
                "CIRCADIAN" -> "Guardé tu nota en tu teléfono mientras vuelve la conexión. Si quieres, puedes anotar tus horas de sueño o si saliste a la luz natural."
                else -> ""
            }
            if (offlineReply.isNotBlank()) {
                repo.insertMessage(
                    ChatMessage(
                        role = "model",
                        text = offlineReply,
                        mode = "escuchar",
                        savedOffline = true,
                        showCalmLink = hasSafetySignal,
                        inlineCardType = offlineCard
                    )
                )
            }
            _streamState.value = ChatStreamState.Notice(
                "Sin conexión ahora. Tu nota quedó guardada aquí contigo."
            )
            return
        }

        _streamState.value = ChatStreamState.Thinking()
        _eligibleDeepenMessageId.value = null
        _calibratableMessageId.value = null
        try {
            val hourNow = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val pace = settings.value.companionPace
            val fatigue = PersonalInsightEngine.assessFatigue(
                hourOfDay = hourNow,
                recentMessages = priorMessages,
                currentUserText = text,
                currentMoodKey = todayEntry.value?.moodQuadrant.orEmpty(),
                hasSafetySignal = hasSafetySignal,
                pace = pace
            )
            _isAcuteAnxietyMode.value = fatigue.isAcuteAnxiety || hasSafetySignal

            if (fatigue.shouldSuggestMedicalNoteNextDay) {
                prefs.update { s ->
                    if (s.pendingNocturnalNote.isBlank()) {
                        s.copy(pendingNocturnalNote = "Hubo un episodio nocturno con malestar físico (${text.take(80)}). Vale la pena comentarlo con calma en consulta médica.")
                    } else s
                }
            }

            val contextSnapshot = repo.recentContextForAi(state = fatigue.state, facets = fatigue.facets)
            val curSettings = settings.value
            val reply = companion.streamReply(
                historyMessages = priorMessages,
                userText = text,
                contextSnapshot = contextSnapshot,
                fatigue = fatigue,
                pace = pace,
                liveThreadSummary = liveThreadSummary,
                userName = curSettings.userName,
                replyLength = curSettings.replyLength,
                preferredDomains = curSettings.preferredDomains,
                onFailover = {
                    if (_streamState.value !is ChatStreamState.Streaming) {
                        _streamState.value = ChatStreamState.Thinking("Buscando respuesta más rápida…")
                    }
                },
                onChunk = { partial ->
                    _streamState.value = ChatStreamState.Streaming(partial)
                }
            )
            // Clear offline flag on retry success
            repo.updateMessage(userMsgId, text, savedOffline = false, showCalmLink = false, inlineCardType = "")
            if (reply.message.isNotBlank()) {
                val modelMsgId = repo.insertMessage(
                    ChatMessage(
                        role = "model",
                        text = reply.message,
                        mode = "escuchar",
                        savedOffline = false,
                        showCalmLink = reply.safetyTriggered,
                        inlineCardType = reply.card.wireName
                    )
                )
                if (fatigue.deepPromptEligible) {
                    _eligibleDeepenMessageId.value = modelMsgId
                    lastDeepenUserText = text
                    lastDeepenModelText = reply.message
                    lastDeepenContext = contextSnapshot
                }
                val isReflectiveReply = fatigue.state == ConversationState.PROFUNDIDAD_DECISION ||
                    fatigue.deepPromptEligible
                if (!fatigue.isAcuteAnxiety && !hasSafetySignal && !reply.safetyTriggered && reply.message.isNotBlank()) {
                    if (isReflectiveReply) {
                        _calibratableMessageId.value = modelMsgId
                    }
                    updateThinkingMapInternal { cur -> ThinkingMapCodec.markFreshnessIfUsed(cur, reply.message) }
                }
                val shouldSpeak = speakNextReply || settings.value.autoSpeakReplies
                speakNextReply = false
                if (shouldSpeak) {
                    voiceReply.speak(modelMsgId, reply.message)
                }
                _streamState.value = ChatStreamState.Idle
                scheduleBackgroundMaintenance(
                    runThinkingMap = !fatigue.isAcuteAnxiety && !hasSafetySignal && !reply.safetyTriggered,
                    extraMessages = listOf(
                        ChatMessage(id = userMsgId, role = "user", text = text, mode = "escuchar"),
                        ChatMessage(
                            id = modelMsgId,
                            role = "model",
                            text = reply.message,
                            mode = "escuchar",
                            inlineCardType = reply.card.wireName
                        )
                    )
                )
            } else {
                speakNextReply = false
                if (hasSafetySignal || reply.safetyTriggered) {
                    val supportMsg = "${salute}leí lo que escribiste y me importa que estés a salvo. Si el peso sube, no te quedes solo: puedes abrir el apoyo cercano aquí abajo o hablar con alguien de confianza."
                    repo.insertMessage(
                        ChatMessage(
                            role = "model",
                            text = supportMsg,
                            mode = "escuchar",
                            savedOffline = false,
                            showCalmLink = true,
                            inlineCardType = "SUPPORT"
                        )
                    )
                    _streamState.value = ChatStreamState.Idle
                } else {
                    _streamState.value = ChatStreamState.Notice(
                        "Ahora mismo no llegó la respuesta. Tu mensaje quedó guardado aquí."
                    )
                }
            }
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "Chat timed out", e)
            repo.updateMessage(userMsgId, text, savedOffline = true, showCalmLink = hasSafetySignal, inlineCardType = offlineCard)
            if (hasSafetySignal) {
                repo.insertMessage(
                    ChatMessage(
                        role = "model",
                        text = "${salute}leí lo que escribiste y me importa que estés a salvo. La conexión tardó demasiado, así que dejé tu nota guardada aquí. ¿Estás pensando en hacerte daño? Si el peso sube, no te quedes solo: puedes abrir el apoyo cercano aquí abajo.",
                        mode = "escuchar",
                        savedOffline = true,
                        showCalmLink = true,
                        inlineCardType = "SUPPORT"
                    )
                )
            }
            _streamState.value = ChatStreamState.Notice(companion.describeError(e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini chat error", e)
            repo.updateMessage(userMsgId, text, savedOffline = true, showCalmLink = hasSafetySignal, inlineCardType = offlineCard)
            if (hasSafetySignal) {
                repo.insertMessage(
                    ChatMessage(
                        role = "model",
                        text = "${salute}leí lo que escribiste y me importa que estés a salvo. Hubo un corte de respuesta, así que guardé tu nota aquí. ¿Estás pensando en hacerte daño? Si el peso sube, no te quedes solo: puedes abrir el apoyo cercano aquí abajo.",
                        mode = "escuchar",
                        savedOffline = true,
                        showCalmLink = true,
                        inlineCardType = "SUPPORT"
                    )
                )
            }
            speakNextReply = false
            _streamState.value = ChatStreamState.Notice(companion.describeError(e))
        }
    }

    fun deepenLastReply() {
        if (_streamState.value is ChatStreamState.Thinking || _streamState.value is ChatStreamState.Streaming) return
        val origUser = lastDeepenUserText
        val origModel = lastDeepenModelText
        if (origUser.isBlank() || origModel.isBlank()) return
        if (!companion.isOnline()) {
            _statusBanner.value = "Sin conexión ahora para profundizar."
            return
        }
        _eligibleDeepenMessageId.value = null
        viewModelScope.launch {
            _streamState.value = ChatStreamState.Thinking("Mirando con más calma…")
            try {
                val deepened = companion.deepenReply(
                    originalUserText = origUser,
                    initialReply = origModel,
                    contextSnapshot = lastDeepenContext,
                    userName = settings.value.userName,
                    onChunk = { partial -> _streamState.value = ChatStreamState.Streaming(partial) }
                )
                if (deepened.isNotBlank()) {
                    val deepenedId = repo.insertMessage(
                        ChatMessage(
                            role = "model",
                            text = deepened,
                            mode = "profundo",
                            savedOffline = false,
                            showCalmLink = false,
                            inlineCardType = ""
                        )
                    )
                    _calibratableMessageId.value = deepenedId
                    updateThinkingMapInternal { cur -> ThinkingMapCodec.markFreshnessIfUsed(cur, deepened) }
                    scheduleBackgroundMaintenance(
                        runThinkingMap = true,
                        forceThinkingMapAfterDeepen = true,
                        extraMessages = listOf(
                            ChatMessage(id = deepenedId, role = "model", text = deepened, mode = "profundo")
                        )
                    )
                }
                _streamState.value = ChatStreamState.Idle
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Deepen reply error", e)
                _streamState.value = ChatStreamState.Notice(companion.describeError(e))
            }
        }
    }

    /**
     * Runs silent background compression ("Hilo vivo") and ThinkingMap synthesis SEQUENTIALLY
     * after a calm 5-second idle window, and cancels instantly if the user sends a new message.
     * Prevents concurrent background requests from triggering 429/503 or socket contention.
     */
    private fun scheduleBackgroundMaintenance(
        runThinkingMap: Boolean,
        forceThinkingMapAfterDeepen: Boolean = false,
        extraMessages: List<ChatMessage> = emptyList()
    ) {
        backgroundMaintenanceJob?.cancel()
        if (!companion.isOnline()) return

        val baseMessages = PersonalInsightEngine.sliceActiveThread(messages.value)
            .filter { !it.savedOffline && it.role != "divider" && it.text.isNotBlank() }
        val existingIds = baseMessages.map { it.id }.toSet()
        val currentMessages = baseMessages + extraMessages.filter { it.id !in existingIds && it.text.isNotBlank() }

        val shouldSummarize = currentMessages.size >= 10 && currentMessages.size - lastSummarizedCount >= 8
        val userTurns = currentMessages.count { it.role == "user" }
        val shouldSynthesizeMap = runThinkingMap && if (forceThinkingMapAfterDeepen) {
            userTurns >= 1
        } else {
            currentMessages.size >= 8 && currentMessages.size - lastThinkingMapCount >= 8
        }
        if (!shouldSummarize && !shouldSynthesizeMap) return

        val targetCount = currentMessages.size
        val mapSnapshot = ThinkingMapCodec.decode(settings.value.thinkingMapJson)
        val userNameSnapshot = settings.value.userName

        backgroundMaintenanceJob = viewModelScope.launch(Dispatchers.IO) {
            kotlinx.coroutines.delay(5_000L)
            if (_streamState.value is ChatStreamState.Thinking || _streamState.value is ChatStreamState.Streaming) {
                return@launch
            }
            if (shouldSummarize) {
                try {
                    val next = companion.summarizeConversationThread(currentMessages, liveThreadSummary, userName = userNameSnapshot)
                    if (next.isNotBlank()) {
                        liveThreadSummary = next
                        lastSummarizedCount = maxOf(lastSummarizedCount, targetCount)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Silent background optimization; never disrupt the conversation
                }
            }
            if (shouldSynthesizeMap && thinkingMapInFlight.compareAndSet(false, true)) {
                try {
                    kotlinx.coroutines.delay(1_500L)
                    if (_streamState.value is ChatStreamState.Thinking || _streamState.value is ChatStreamState.Streaming) {
                        return@launch
                    }
                    val delta = companion.synthesizeThinkingMapDelta(currentMessages, mapSnapshot, userName = userNameSnapshot)
                    lastThinkingMapCount = maxOf(lastThinkingMapCount, targetCount)
                    if (delta == null) return@launch
                    if (settings.value.autoUpdateThinkingMap) {
                        updateThinkingMapInternal { cur -> ThinkingMapCodec.mergeDelta(cur, delta) }
                    } else {
                        _pendingThinkingDelta.value = delta
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Silent background evolution; next turn retries safely
                } finally {
                    thinkingMapInFlight.set(false)
                }
            }
        }
    }

    private fun updateThinkingMapInternal(transform: (LivingThinkingMap) -> LivingThinkingMap) {
        prefs.update { cur ->
            val currentMap = ThinkingMapCodec.decode(cur.thinkingMapJson)
            val nextMap = transform(currentMap)
            cur.copy(thinkingMapJson = ThinkingMapCodec.encode(nextMap))
        }
    }

    private val thinkingMapInFlight = java.util.concurrent.atomic.AtomicBoolean(false)

    fun setAutoUpdateThinkingMap(enabled: Boolean) {
        prefs.update { it.copy(autoUpdateThinkingMap = enabled) }
        if (enabled) _pendingThinkingDelta.value = null
        _statusBanner.value = if (enabled) {
            "El mapa vivo se irá afinando en silencio."
        } else {
            "Te pediré confirmación antes de guardar en tu mapa."
        }
    }

    fun acceptPendingThinkingDelta() {
        val delta = _pendingThinkingDelta.value ?: return
        _pendingThinkingDelta.value = null
        updateThinkingMapInternal { cur -> ThinkingMapCodec.mergeDelta(cur, delta) }
        _statusBanner.value = "Guardado en tu mapa vivo."
    }

    fun dismissPendingThinkingDelta() {
        _pendingThinkingDelta.value = null
    }

    fun calibrateReply(message: ChatMessage, signal: CalibrationSignal) {
        updateThinkingMapInternal { cur ->
            ThinkingMapCodec.applyCalibration(cur, signal, message.text)
        }
        _calibratableMessageId.value = null
        _statusBanner.value = when (signal) {
            CalibrationSignal.CLICKED -> "Anotado: ese ángulo te hizo sentido."
            CalibrationSignal.OFF_TRACK -> "Gracias — ajusto el enfoque."
            CalibrationSignal.SIMPLER_EXAMPLE -> "Anotado: ejemplos más simples y cotidianos."
        }
    }

    fun updateHypothesisStatus(id: String, status: HypothesisStatus) {
        updateThinkingMapInternal { cur ->
            cur.copy(
                hypotheses = cur.hypotheses.map {
                    if (it.id == id) it.copy(status = status, updatedAt = System.currentTimeMillis()) else it
                },
                updatedAt = System.currentTimeMillis()
            )
        }
    }

    fun editHypothesis(id: String, text: String, evolutionNote: String) {
        updateThinkingMapInternal { cur ->
            cur.copy(
                hypotheses = cur.hypotheses.map {
                    if (it.id == id) it.copy(text = text.take(260), evolutionNote = evolutionNote.take(200), updatedAt = System.currentTimeMillis()) else it
                },
                updatedAt = System.currentTimeMillis()
            )
        }
    }

    fun deleteHypothesis(id: String) {
        updateThinkingMapInternal { cur ->
            cur.copy(
                hypotheses = cur.hypotheses.filterNot { it.id == id },
                updatedAt = System.currentTimeMillis()
            )
        }
    }

    fun addManualHypothesis(text: String) {
        val clean = text.trim().take(260)
        if (clean.isEmpty()) return
        updateThinkingMapInternal { cur ->
            cur.copy(
                hypotheses = (listOf(ThinkingHypothesis(text = clean, status = HypothesisStatus.CONFIRMED)) + cur.hypotheses).take(12),
                updatedAt = System.currentTimeMillis()
            )
        }
    }

    fun addManualTension(poleA: String, poleB: String) {
        val a = poleA.trim().take(120)
        val b = poleB.trim().take(120)
        if (a.isEmpty() || b.isEmpty()) return
        updateThinkingMapInternal { cur ->
            cur.copy(
                tensions = (listOf(ActiveTension(poleA = a, poleB = b)) + cur.tensions).take(6),
                updatedAt = System.currentTimeMillis()
            )
        }
    }

    fun deleteTension(id: String) {
        updateThinkingMapInternal { cur ->
            cur.copy(
                tensions = cur.tensions.filterNot { it.id == id },
                updatedAt = System.currentTimeMillis()
            )
        }
    }

    fun updateWeeklyQuestion(question: String) {
        val now = System.currentTimeMillis()
        updateThinkingMapInternal { cur ->
            cur.copy(
                weeklyQuestion = question.trim().take(220),
                weeklyQuestionUpdatedAt = if (question.isNotBlank()) now else 0L,
                updatedAt = now
            )
        }
    }

    fun removeThinkingListItem(sectionKey: String, value: String) {
        updateThinkingMapInternal { cur ->
            when (sectionKey) {
                "openThreads" -> cur.copy(openThreads = cur.openThreads.filterNot { it == value })
                "pastRoots" -> cur.copy(pastRoots = cur.pastRoots.filterNot { it == value })
                "futureValues" -> cur.copy(futureValues = cur.futureValues.filterNot { it == value })
                "preferredMetaphors" -> cur.copy(preferredMetaphors = cur.preferredMetaphors.filterNot { it == value })
                "communicationNotes" -> cur.copy(communicationNotes = cur.communicationNotes.filterNot { it == value })
                else -> cur
            }.copy(updatedAt = System.currentTimeMillis())
        }
    }

    fun updateCompanionPace(pace: CompanionPace) {
        prefs.update { it.copy(companionPace = pace) }
        _statusBanner.value = "Ritmo: ${pace.label}."
    }

    fun acceptNocturnalMedicalNote() {
        val note = settings.value.pendingNocturnalNote.trim()
        if (note.isBlank()) return
        val chapters = MemoryChapters.parse(settings.value.memorySummary)
        val mergedHealth = if (chapters.health.isBlank()) note else "${chapters.health}\n- $note"
        val updatedSummary = chapters.copy(health = mergedHealth).compose()
        prefs.update { it.copy(memorySummary = updatedSummary, pendingNocturnalNote = "") }
        _statusBanner.value = "Guardado en Notas para consulta médica."
    }

    fun dismissNocturnalMedicalNote() {
        prefs.update { it.copy(pendingNocturnalNote = "") }
    }

    fun logMoodQuadrant(quadrant: MoodQuadrant) {
        viewModelScope.launch {
            repo.logMoodQuadrant(quadrant)
            _statusBanner.value = "Anotado: ${quadrant.label}."
        }
    }

    fun saveCircadianAnchor(wakeTime: String, sunlightDone: Boolean, melatoninNote: String, sleepHours: Float? = null) {
        viewModelScope.launch {
            repo.saveCircadianAnchor(wakeTime, sunlightDone, melatoninNote, sleepHours)
            _statusBanner.value = "Descanso guardado."
        }
    }

    fun toggleSunlightToday() {
        viewModelScope.launch { repo.toggleSunlightToday() }
    }

    fun addGoal(title: String, smallerStep: String, category: String) {
        if (title.isBlank()) return
        viewModelScope.launch { repo.addGoal(title, smallerStep, category) }
    }

    fun toggleGoalDone(goal: MicroGoal) {
        viewModelScope.launch { repo.toggleGoalDone(goal) }
    }

    fun shrinkGoal(goal: MicroGoal) {
        viewModelScope.launch {
            repo.shrinkGoal(goal)
            _statusBanner.value = "Paso ajustado a una versión más liviana."
        }
    }

    fun deleteGoal(id: Long) {
        viewModelScope.launch { repo.deleteGoal(id) }
    }

    fun addThoughtRecord(thought: String, evidenceFor: String, evidenceAgainst: String, balancedThought: String, patternTag: String) {
        if (thought.isBlank()) return
        viewModelScope.launch {
            repo.insertThought(
                ThoughtRecord(
                    thought = thought.trim(),
                    evidenceFor = evidenceFor.trim(),
                    evidenceAgainst = evidenceAgainst.trim(),
                    balancedThought = balancedThought.trim(),
                    patternTag = patternTag.trim()
                )
            )
            _statusBanner.value = "Revisión guardada en tu teléfono."
        }
    }

    fun deleteThought(id: Long) {
        viewModelScope.launch { repo.deleteThought(id) }
    }

    fun saveScreening(type: String, answers: List<Int>) {
        val total = answers.sum()
        val selfHarm = type == "PHQ9" && answers.size >= 9 && answers[8] > 0
        viewModelScope.launch {
            repo.saveScreening(
                ScreeningResult(
                    type = type,
                    score = total,
                    answersCsv = answers.joinToString(","),
                    selfHarmPositive = selfHarm
                )
            )
            _activeScreeningType.value = null
            if (selfHarm) {
                repo.insertMessage(
                    ChatMessage(
                        role = "model",
                        text = "${salutePrefix()}gracias por responder con honestidad. No tienes que atravesar esto en silencio ni solo. Aquí dejo un momento de respiración y opciones de apoyo cercano cuando tú decidas.",
                        mode = "escuchar",
                        showCalmLink = true,
                        inlineCardType = "SUPPORT"
                    )
                )
                _statusBanner.value = "Gracias por tu honestidad. Estoy aquí contigo."
            } else {
                _statusBanner.value = "Guardado en tus notas."
            }
        }
    }

    fun updateBackdrop(style: BackdropStyle) { prefs.update { it.copy(backdrop = style) } }
    fun updateAmbientMotion(enabled: Boolean) { prefs.update { it.copy(ambientMotionEnabled = enabled) } }
    fun updateBatterySaver(enabled: Boolean) { prefs.update { it.copy(batterySaver = enabled) } }
    fun updateFlagSecure(enabled: Boolean) {
        prefs.update { it.copy(flagSecureEnabled = enabled) }
        _statusBanner.value = if (enabled) "Capturas bloqueadas." else "Vista previa permitida."
    }
    fun updateShareSummary(enabled: Boolean) { prefs.update { it.copy(shareSummaryWithAi = enabled) } }
    fun updateShareSensitive(enabled: Boolean) {
        prefs.update { it.copy(shareSensitiveWithAi = enabled) }
        _statusBanner.value = if (enabled) "Tu bloque íntimo puede acompañarte al conversar." else "Tu bloque íntimo queda solo en este teléfono."
    }
    fun lockNow() {
        if (settings.value.isPinEnabled) {
            voiceReply.stop()
            _showDiscreetPanel.value = false
            _showSighSheet.value = false
            _pinStatusMessage.value = null
            _isLocked.value = true
        }
    }
    fun updateHapticBreathing(enabled: Boolean) { prefs.update { it.copy(hapticBreathing = enabled) } }
    fun updateAmbientLightOptIn(enabled: Boolean) {
        prefs.update { it.copy(ambientLightOptIn = enabled) }
        _statusBanner.value = if (enabled) "Luz ambiente local activada." else "Sensor de luz apagado."
    }
    fun saveGroundedAnchor(text: String, sourceTag: String = "propia") {
        val clean = text.trim()
        if (clean.isEmpty()) return
        repo.saveGroundedAnchor(clean, sourceTag)
        _statusBanner.value = "Guardado en tus palabras de calma."
    }
    fun deleteGroundedAnchor(id: String) {
        repo.deleteGroundedAnchor(id)
    }
    fun nextQuote() { _quoteIndex.value += 1 }

    fun reflectOnQuote(quote: PublicDomainQuote) {
        _showDiscreetPanel.value = false
        sendChatMessage("Leí esta cita: «${quote.text}» (${quote.author}). ¿Me ayudas a pensarla desde cómo estoy hoy?")
    }

    fun requestMusicSuggestions(requestedStyle: String = "") {
        if (_isLoadingMusicAi.value) return
        if (!companion.isOnline()) {
            _statusBanner.value = "Sin conexión. Cuando vuelva, busco recomendaciones en YouTube Music."
            return
        }
        _isLoadingMusicAi.value = true
        viewModelScope.launch {
            try {
                val today = todayEntry.value
                val moodLabel = MoodQuadrant.fromKey(today?.moodQuadrant.orEmpty())?.label ?: "Sin marcar"
                val results = companion.suggestMusic(moodLabel, today?.sleepHours ?: 7f, requestedStyle, settings.value.memorySummary)
                _aiMusicSuggestions.value = results
                if (results.isEmpty()) _statusBanner.value = "No aparecieron recomendaciones ahora; puedes probar en un rato."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Music suggestions error", e)
                _statusBanner.value = "Ahora no pude buscar recomendaciones musicales."
            } finally {
                _isLoadingMusicAi.value = false
            }
        }
    }

    fun addBookItem(title: String, author: String, reason: String = "", isPublicDomain: Boolean = false) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repo.addBook(BookItem(title = title.trim(), author = author.trim(), reason = reason.trim(), status = "por_leer", isPublicDomain = isPublicDomain))
            _statusBanner.value = "Libro añadido a tu estante."
        }
    }

    fun cycleBookStatus(book: BookItem) {
        val next = when (book.status) {
            "por_leer" -> "leyendo"
            "leyendo" -> "leido"
            else -> "por_leer"
        }
        viewModelScope.launch { repo.updateBook(book.copy(status = next)) }
    }

    fun deleteBookItem(id: Long) { viewModelScope.launch { repo.deleteBook(id) } }

    fun requestBookSuggestion() {
        if (_isLoadingBookAi.value) return
        if (!companion.isOnline()) {
            _statusBanner.value = "Sin conexión. Tus libros y citas libres de derechos siguen aquí."
            return
        }
        _isLoadingBookAi.value = true
        viewModelScope.launch {
            try {
                val existing = books.value.map { it.title }
                val moodLabel = MoodQuadrant.fromKey(todayEntry.value?.moodQuadrant.orEmpty())?.label ?: "Sin marcar"
                val suggestion = companion.suggestBook(moodLabel, existing, settings.value.memorySummary)
                if (suggestion != null) {
                    repo.addBook(BookItem(title = suggestion.title, author = suggestion.author, reason = suggestion.reason, status = "por_leer", isPublicDomain = suggestion.isPublicDomain))
                    _statusBanner.value = "Se añadió «${suggestion.title}» a tus libros por leer."
                } else {
                    _statusBanner.value = "Hoy no apareció un libro nuevo; intenta en otro momento."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Book suggestion error", e)
                _statusBanner.value = "Ahora no pude buscar un libro."
            } finally {
                _isLoadingBookAi.value = false
            }
        }
    }

    fun updateMemory(summary: String, sensitive: String) {
        prefs.update { it.copy(memorySummary = summary, sensitiveBlock = sensitive) }
        _statusBanner.value = "Guardado en tu teléfono."
    }

    fun updateSupportContact(name: String, phone: String, emergency: String) {
        prefs.update {
            it.copy(
                trustedContactName = name.trim(),
                trustedContactPhone = phone.trim(),
                emergencyNumber = emergency.trim().ifEmpty { "911" }
            )
        }
        _statusBanner.value = "Contacto de apoyo guardado."
    }

    fun updateSleepReminder(enabled: Boolean, hour: Int, minute: Int) {
        prefs.update { it.copy(sleepReminderEnabled = enabled, sleepReminderHour = hour, sleepReminderMinute = minute) }
        ReminderScheduler.scheduleDaily(getApplication(), ReminderScheduler.TYPE_SLEEP, hour, minute, enabled)
    }

    fun updateMorningLightReminder(enabled: Boolean, hour: Int, minute: Int) {
        prefs.update { it.copy(checkinReminderEnabled = enabled, checkinReminderHour = hour, checkinReminderMinute = minute) }
        ReminderScheduler.scheduleDaily(getApplication(), ReminderScheduler.TYPE_CHECKIN, hour, minute, enabled)
    }

    fun setCustomAudio(uri: String, title: String) {
        val cleanTitle = title.trim().ifEmpty { "Audio propio" }
        prefs.update { it.copy(customAudioUri = uri, customAudioTitle = cleanTitle, soundMuted = false) }
        audio.playCustomUri(uri, cleanTitle)
        _statusBanner.value = "Reproduciendo «$cleanTitle»."
    }

    private fun latestUserConversationText(): String =
        messages.value.lastOrNull { it.role == "user" }?.text.orEmpty()

    private fun playOfflineGymnopedie(reason: String) {
        val selected = AdaptiveSoundMode.fromKey(settings.value.soundModeKey)
        audio.playAdaptiveTrack(
            track = AdaptiveMusicCatalog.builtInGymnopedie,
            selectedMode = selected,
            effectiveMode = currentEffectiveSoundMode(selected),
            isOfflineFallback = true
        )
        _statusBanner.value = reason
    }

    fun useBuiltInGymnopedie() {
        playOfflineGymnopedie("Sin conexión: suena Gymnopédie No. 1 como respaldo local.")
    }

    private fun currentEffectiveSoundMode(selected: AdaptiveSoundMode): AdaptiveSoundMode {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val convState = when {
            _isAcuteAnxietyMode.value -> ConversationState.ANSIEDAD_AGUDA
            hour >= 23 || hour <= 4 -> ConversationState.DESVELO_SUAVE
            else -> ConversationState.CALMA_COTIDIANA
        }
        return AdaptiveMusicCatalog.resolveEffectiveMode(
            selectedMode = selected,
            conversationState = convState,
            moodQuadrantKey = todayEntry.value?.moodQuadrant.orEmpty(),
            hourOfDay = hour
        )
    }

    fun selectAdaptiveSoundMode(mode: AdaptiveSoundMode) {
        prefs.update { it.copy(soundModeKey = mode.key) }
        val effective = currentEffectiveSoundMode(mode)
        audio.setModeMetadata(mode, effective)
        if (audioState.value.isPlaying || audioState.value.isBuffering || audioState.value.isAdaptiveStream) {
            playAdaptiveRadioNow(forceSkip = true, isUserRetry = true)
        } else {
            _statusBanner.value = "Clima sonoro: ${mode.label}."
        }
    }

    private fun warmOnlineStationsInBackground(effectiveMode: AdaptiveSoundMode) {
        if (cachedOnlineStations.containsKey(effectiveMode) || _isDiscoveringAudio.value) return
        viewModelScope.launch {
            _isDiscoveringAudio.value = true
            try {
                val live = AdaptiveMusicCatalog.discoverAdditionalPieces(effectiveMode, limit = 6)
                if (live.isNotEmpty()) cachedOnlineStations[effectiveMode] = live
            } finally {
                _isDiscoveringAudio.value = false
            }
        }
    }

    fun playAdaptiveRadioNow(
        forceSkip: Boolean = false,
        attemptsLeft: Int = 4,
        isUserRetry: Boolean = false
    ) {
        val selectedMode = AdaptiveSoundMode.fromKey(settings.value.soundModeKey)
        val effectiveMode = currentEffectiveSoundMode(selectedMode)
        val liked = PreferencesStore.decodeStringSet(settings.value.likedAudioUrlsJson)
        val disliked = PreferencesStore.decodeStringSet(settings.value.dislikedAudioUrlsJson)
        val currentUrl = if (forceSkip) audioState.value.customUri else ""

        if (isUserRetry) {
            failedRadioUrls.clear()
        }

        if (!companion.isOnline()) {
            playOfflineGymnopedie("Sin internet: suena Gymnopédie No. 1 como respaldo local.")
            return
        }

        val onlinePool = (AdaptiveMusicCatalog.curatedPieces + cachedOnlineStations[effectiveMode].orEmpty())
            .filterNot { it.isLocal }
        warmOnlineStationsInBackground(effectiveMode)

        val chosen = AdaptiveMusicCatalog.selectBestPieceForMoment(
            mode = effectiveMode,
            conversationText = latestUserConversationText(),
            pool = onlinePool,
            currentUrl = currentUrl,
            likedUrls = liked,
            dislikedUrls = disliked,
            excludedUrls = failedRadioUrls,
            randomSeed = adaptiveTrackSeed++
        )

        if (chosen == null) {
            playOfflineGymnopedie("Las piezas en línea no respondieron en esta red; suena Gymnopédie No. 1 como respaldo local.")
            return
        }

        _statusBanner.value = "Preparando «${chosen.title}» (${effectiveMode.label})…"
        viewModelScope.launch {
            val resolvedUrl = AdaptiveMusicCatalog.resolveDirectStreamUrl(chosen.url)
            if (resolvedUrl.isNullOrBlank()) {
                failedRadioUrls.add(chosen.url)
                if (attemptsLeft > 0) {
                    playAdaptiveRadioNow(forceSkip = true, attemptsLeft = attemptsLeft - 1, isUserRetry = false)
                } else {
                    playOfflineGymnopedie("Las piezas en línea no respondieron en esta red; suena Gymnopédie No. 1 como respaldo local.")
                }
                return@launch
            }
            prefs.update { it.copy(customAudioUri = chosen.url, customAudioTitle = chosen.title, soundMuted = false) }
            audio.playAdaptiveTrack(
                track = chosen,
                selectedMode = selectedMode,
                effectiveMode = effectiveMode,
                resolvedPlaybackUrl = resolvedUrl,
                isOfflineFallback = false,
                onStreamFailed = {
                    failedRadioUrls.add(chosen.url)
                    if (attemptsLeft > 0) {
                        playAdaptiveRadioNow(forceSkip = true, attemptsLeft = attemptsLeft - 1, isUserRetry = false)
                    } else {
                        playOfflineGymnopedie("Las piezas en línea no respondieron en esta red; suena Gymnopédie No. 1 como respaldo local.")
                    }
                },
                onTrackCompleted = {
                    playAdaptiveRadioNow(forceSkip = true, attemptsLeft = 3, isUserRetry = false)
                }
            )
        }
    }

    fun likeCurrentTrack() {
        val url = audioState.value.customUri
        if (url.isBlank()) return
        val liked = PreferencesStore.decodeStringSet(settings.value.likedAudioUrlsJson) + url
        val disliked = PreferencesStore.decodeStringSet(settings.value.dislikedAudioUrlsJson) - url
        prefs.update {
            it.copy(
                likedAudioUrlsJson = PreferencesStore.encodeStringSet(liked),
                dislikedAudioUrlsJson = PreferencesStore.encodeStringSet(disliked)
            )
        }
        _statusBanner.value = "Guardada como una opción que te calma."
    }

    fun dislikeCurrentTrack() {
        val url = audioState.value.customUri
        if (url.isBlank()) return
        val liked = PreferencesStore.decodeStringSet(settings.value.likedAudioUrlsJson) - url
        val disliked = PreferencesStore.decodeStringSet(settings.value.dislikedAudioUrlsJson) + url
        prefs.update {
            it.copy(
                likedAudioUrlsJson = PreferencesStore.encodeStringSet(liked),
                dislikedAudioUrlsJson = PreferencesStore.encodeStringSet(disliked)
            )
        }
        _statusBanner.value = "No volverá a sonar primero; cambiando…"
        playAdaptiveRadioNow(forceSkip = true)
    }

    fun toggleNoiseBed(type: NoiseBedType) {
        noiseBed.toggle(type)
        val active = noiseBed.state.value
        _statusBanner.value = if (active.isActive) "${active.type.label} activo." else "Capa de fondo apagada."
    }

    fun setNoiseBedVolume(volume: Float) {
        noiseBed.setVolume(volume)
    }

    fun completeOnboarding(
        userName: String,
        pace: CompanionPace,
        replyLength: ReplyLength,
        preferredDomains: String,
        emergencyLabel: String,
        emergencyNumber: String
    ) {
        val cleanName = userName.trim().take(60)
        prefs.update {
            it.copy(
                userName = cleanName,
                companionPace = pace,
                replyLength = replyLength,
                preferredDomains = preferredDomains.trim(),
                countryEmergencyLabel = emergencyLabel.trim().ifBlank { "Emergencias" },
                emergencyNumber = emergencyNumber.trim().ifBlank { "911" },
                onboardingCompleted = true
            )
        }
        viewModelScope.launch {
            val all = messages.value
            if (all.size == 1 && all.first().role == "model" && cleanName.isNotBlank()) {
                repo.updateMessage(
                    all.first().id,
                    "Hola, $cleanName.\nAquí puedes dejar lo que traes hoy, sin tener que ordenarlo ni explicarlo bien. Cuando quieras, te leo.",
                    savedOffline = false,
                    showCalmLink = false,
                    inlineCardType = ""
                )
            }
        }
        _statusBanner.value = if (cleanName.isNotBlank()) "Bienvenido, $cleanName." else "Todo listo cuando quieras escribir."
    }

    fun updateUserName(name: String) {
        prefs.update { it.copy(userName = name.trim().take(60)) }
    }

    fun updateReplyLength(length: ReplyLength) {
        prefs.update { it.copy(replyLength = length) }
    }

    fun updatePreferredDomains(domains: String) {
        prefs.update { it.copy(preferredDomains = domains.trim()) }
    }

    fun exportProfileJson(): String = ProfilePortableCodec.exportProfileJson(settings.value)

    fun importProfileJson(rawJson: String): Boolean {
        return when (val result = ProfilePortableCodec.importProfileJson(rawJson, settings.value)) {
            is ProfileImportResult.Success -> {
                prefs.update { result.updatedSettings }
                // Keep smart online radio as primary even when importing legacy profiles;
                // Gymnopédie activates automatically whenever offline.
                viewModelScope.launch {
                    val all = messages.value
                    if (all.size == 1 && all.first().role == "model" && result.updatedSettings.userName.isNotBlank()) {
                        repo.updateMessage(
                            all.first().id,
                            "Hola, ${result.updatedSettings.userName}.\nTu perfil quedó cargado aquí en privado. Aquí puedes dejar lo que traes hoy, cuando quieras te leo.",
                            savedOffline = false,
                            showCalmLink = false,
                            inlineCardType = ""
                        )
                    }
                }
                LocalDiagnostics.record("PROFILE_IMPORTED")
                _statusBanner.value = "Perfil «${result.displayName}» cargado en tu teléfono."
                true
            }
            is ProfileImportResult.Error -> {
                _statusBanner.value = result.reason
                false
            }
        }
    }

    fun clearCustomAudio() {
        audio.release()
        audio.configureCustomTrack("", "")
        prefs.update { it.copy(customAudioUri = "", customAudioTitle = "") }
        _statusBanner.value = "Audio quitado (silencio por defecto)."
    }

    fun toggleAudioPlayPause() {
        val current = audioState.value
        if (!current.hasTrack || (current.isOfflineFallback && !current.isPlaying && companion.isOnline())) {
            playAdaptiveRadioNow(forceSkip = false, isUserRetry = true)
            return
        }
        audio.togglePlayPause()
    }

    fun toggleAudioMute() {
        audio.toggleMute()
        prefs.update { it.copy(soundMuted = audio.state.value.isMuted) }
    }

    fun setAudioVolume(vol: Float) {
        audio.setVolume(vol)
        prefs.update { it.copy(soundVolume = vol, soundMuted = vol <= 0.01f) }
    }

    fun setSleepTimer(minutes: Int?) { audio.setSleepTimer(minutes) }

    fun setPin(pin: String) {
        viewModelScope.launch {
            withContext(Dispatchers.Default) {
                prefs.setPin(pin)
            }
            _isLocked.value = false
            _pinStatusMessage.value = null
            _statusBanner.value = if (pin.isEmpty()) "Llave desactivada." else "Llave activada."
        }
    }

    suspend fun unlockWithPin(pin: String): Boolean {
        val result = withContext(Dispatchers.Default) {
            prefs.verifyPinWithBackoff(pin)
        }
        return when (result) {
            PreferencesStore.PinVerifyResult.Success -> {
                _isLocked.value = false
                _pinStatusMessage.value = null
                true
            }
            is PreferencesStore.PinVerifyResult.Invalid -> {
                _pinStatusMessage.value = "No coincidió. Intenta despacio (${result.attemptsRemainingBeforeWait} más antes de una pausa)."
                false
            }
            is PreferencesStore.PinVerifyResult.LockedOut -> {
                LocalDiagnostics.record("PIN_LOCKOUT", result.remainingSeconds * 1000L)
                _pinStatusMessage.value = "Hagamos una breve pausa de ${result.remainingSeconds} s antes de reintentar."
                false
            }
        }
    }

    suspend fun buildClinicalSummaryText(): String = repo.buildClinicalSummaryText()

    suspend fun buildClinicalPdfCacheFile(): File = withContext(Dispatchers.IO) {
        val file = ClinicalPdfExporter.generateToCacheFile(
            context = getApplication(),
            settings = settings.value,
            entries = dailyEntries.value,
            screenings = screenings.value,
            thoughts = thoughts.value
        )
        LocalDiagnostics.record("PDF_EXPORTED")
        file
    }

    suspend fun writeClinicalPdfToStream(output: java.io.OutputStream) = withContext(Dispatchers.IO) {
        ClinicalPdfExporter.writePdf(output, settings.value, dailyEntries.value, screenings.value, thoughts.value)
        LocalDiagnostics.record("PDF_SAVED_SAF")
    }

    suspend fun buildExportJson(): String = repo.buildExportJson()

    suspend fun buildEncryptedBackup(passphrase: String): String = withContext(Dispatchers.Default) {
        val json = repo.buildExportJson()
        val encrypted = RemansoCrypto.encryptBackupEnvelope(json, passphrase)
        LocalDiagnostics.record("BACKUP_ENCRYPTED")
        encrypted
    }

    suspend fun restoreBackup(rawFileContent: String, passphrase: String?): Boolean {
        return try {
            val payloadJson = withContext(Dispatchers.Default) {
                val trimmed = rawFileContent.trim()
                val obj = org.json.JSONObject(trimmed)
                if (obj.optString("format") == "remanso_encrypted_backup") {
                    if (passphrase.isNullOrEmpty()) {
                        throw IllegalArgumentException("Se requiere la contraseña para abrir esta copia cifrada.")
                    }
                    RemansoCrypto.decryptBackupEnvelope(trimmed, passphrase)
                } else {
                    trimmed
                }
            }
            val count = repo.importFromJson(payloadJson)
            LocalDiagnostics.record("BACKUP_RESTORED")
            _statusBanner.value = "Copia restaurada ($count registros recuperados)."
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Backup restore failed", e)
            LocalDiagnostics.record("BACKUP_RESTORE_FAIL", detail = e.javaClass.simpleName)
            _statusBanner.value = "No se pudo restaurar: clave incorrecta o archivo no válido."
            false
        }
    }

    fun wipeAllData() {
        viewModelScope.launch {
            voiceReply.stop()
            audio.release()
            audio.configureCustomTrack("", "")
            liveThreadSummary = ""
            lastSummarizedCount = 0
            lastThinkingMapCount = 0
            _pendingThinkingDelta.value = null
            _calibratableMessageId.value = null
            lastDeepenUserText = ""
            lastDeepenModelText = ""
            lastDeepenContext = ""
            speakNextReply = false
            _eligibleDeepenMessageId.value = null
            _aiMusicSuggestions.value = emptyList()
            _sundayPolishOverride.value = null
            _isPolishingSunday.value = false
            _rehearsalAiTip.value = null
            _isLoadingRehearsalTip.value = false
            _panelFocusSection.value = null
            _activeScreeningType.value = null
            _streamState.value = ChatStreamState.Idle
            _isAcuteAnxietyMode.value = false
            ReminderScheduler.scheduleDaily(getApplication(), ReminderScheduler.TYPE_SLEEP, 21, 30, false)
            ReminderScheduler.scheduleDaily(getApplication(), ReminderScheduler.TYPE_CHECKIN, 8, 0, false)
            repo.wipeAllData()
            repo.ensureSeeded()
            LocalDiagnostics.clear()
            _isLocked.value = false
            _pinStatusMessage.value = null
            _showDiscreetPanel.value = false
            _showSighSheet.value = false
            _showRehearsalDesk.value = false
            _showClinicalGuide.value = false
            noiseBed.stop()
            cachedOnlineStations.clear()
            failedRadioUrls.clear()
            _statusBanner.value = "Todos tus datos locales fueron borrados."
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceReply.shutdown()
        noiseBed.stop()
        audio.release()
    }
}
