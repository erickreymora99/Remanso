package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MoodQuadrant
import com.example.domain.ContextualWhisperEngine
import com.example.domain.WhisperAction
import com.example.ui.components.BackdropSurface
import com.example.ui.components.DecompressPauseSheet
import com.example.ui.components.EmotionalAtmosphere
import com.example.ui.components.EveningClosureSheet
import com.example.ui.components.RehearsalDeskSheet
import com.example.ui.components.rememberAmbientLightLux
import com.example.ui.components.rememberSystemReducedMotion
import com.example.ui.components.PhysiologicalSighSheet
import com.example.ui.components.HistorySearchSheet
import com.example.ui.components.PinLockScreen
import com.example.ui.layout.AdaptiveWindowLayout
import com.example.ui.layout.RailDestination
import com.example.ui.layout.RemansoNavigationRail
import com.example.ui.screens.ClinicalGuideSheet
import com.example.ui.screens.DiscreetPanelSheet
import com.example.ui.screens.RemansoOnboardingScreen
import com.example.ui.screens.SanctuaryScreen
import com.example.ui.screens.ScreeningDialog
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CreamText
import com.example.ui.theme.MidnightGlassStrong
import com.example.ui.theme.RemansoTokens
import com.example.viewmodel.RemansoViewModel
import java.util.Calendar
import kotlinx.coroutines.delay

@Composable
fun RemansoApp(vm: RemansoViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val audioState by vm.audioState.collectAsStateWithLifecycle()
    val noiseBedState by vm.noiseBedState.collectAsStateWithLifecycle()
    val audioCacheState by vm.audioCacheState.collectAsStateWithLifecycle()
    val autoBackupStatus by vm.autoBackupStatus.collectAsStateWithLifecycle()
    val showHistorySearch by vm.showHistorySearch.collectAsStateWithLifecycle()
    val thoughts by vm.thoughts.collectAsStateWithLifecycle()
    val voiceInputState by vm.voiceInputState.collectAsStateWithLifecycle()
    val pendingVoiceShortcut by vm.pendingVoiceShortcut.collectAsStateWithLifecycle()
    val isDiscoveringAudio by vm.isDiscoveringAudio.collectAsStateWithLifecycle()
    val circadianReport by vm.circadianReport.collectAsStateWithLifecycle()
    val dailyEntries by vm.dailyEntries.collectAsStateWithLifecycle()
    val personalMap by vm.personalMap.collectAsStateWithLifecycle()
    val sundayLetter by vm.sundayLetter.collectAsStateWithLifecycle()
    val sundayPolishOverride by vm.sundayPolishOverride.collectAsStateWithLifecycle()
    val isPolishingSunday by vm.isPolishingSunday.collectAsStateWithLifecycle()
    val groundedAnchors by vm.groundedAnchors.collectAsStateWithLifecycle()
    val thinkingMap by vm.thinkingMap.collectAsStateWithLifecycle()
    val pendingThinkingDelta by vm.pendingThinkingDelta.collectAsStateWithLifecycle()
    val calibratableMessageId by vm.calibratableMessageId.collectAsStateWithLifecycle()
    val messages by vm.messages.collectAsStateWithLifecycle()
    val streamState by vm.streamState.collectAsStateWithLifecycle()
    val isAcuteAnxietyMode by vm.isAcuteAnxietyMode.collectAsStateWithLifecycle()
    val eligibleDeepenMessageId by vm.eligibleDeepenMessageId.collectAsStateWithLifecycle()
    val speakingMessageId by vm.speakingMessageId.collectAsStateWithLifecycle()
    val todayEntry by vm.todayEntry.collectAsStateWithLifecycle()
    val goals by vm.goals.collectAsStateWithLifecycle()
    val screenings by vm.screenings.collectAsStateWithLifecycle()
    val aiMusicSuggestions by vm.aiMusicSuggestions.collectAsStateWithLifecycle()
    val isLoadingMusicAi by vm.isLoadingMusicAi.collectAsStateWithLifecycle()
    val books by vm.books.collectAsStateWithLifecycle()
    val isLoadingBookAi by vm.isLoadingBookAi.collectAsStateWithLifecycle()
    val currentQuote by vm.currentQuote.collectAsStateWithLifecycle()
    val isLocked by vm.isLocked.collectAsStateWithLifecycle()
    val pinStatusMessage by vm.pinStatusMessage.collectAsStateWithLifecycle()
    val statusBanner by vm.statusBanner.collectAsStateWithLifecycle()

    val showSighSheet by vm.showSighSheet.collectAsStateWithLifecycle()
    val showDiscreetPanel by vm.showDiscreetPanel.collectAsStateWithLifecycle()
    val showRehearsalDesk by vm.showRehearsalDesk.collectAsStateWithLifecycle()
    val showClinicalGuide by vm.showClinicalGuide.collectAsStateWithLifecycle()
    val showDecompressPause by vm.showDecompressPause.collectAsStateWithLifecycle()
    val showEveningClosure by vm.showEveningClosure.collectAsStateWithLifecycle()
    val rehearsalAiTip by vm.rehearsalAiTip.collectAsStateWithLifecycle()
    val isLoadingRehearsalTip by vm.isLoadingRehearsalTip.collectAsStateWithLifecycle()
    val panelFocusSection by vm.panelFocusSection.collectAsStateWithLifecycle()
    val activeScreeningType by vm.activeScreeningType.collectAsStateWithLifecycle()

    val activeGoal = goals.firstOrNull { !it.isDone && it.isShownOnWidget } ?: goals.firstOrNull { !it.isDone }

    LaunchedEffect(statusBanner) {
        if (statusBanner != null) {
            delay(3200L)
            vm.clearStatusBanner()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var hourOfDay by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            hourOfDay = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        }
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hourOfDay = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val systemReducedMotion = rememberSystemReducedMotion()
    val ambientLightLux by rememberAmbientLightLux(enabled = settings.ambientLightOptIn)
    val baseMotionScale = RemansoTokens.adaptiveMotionScale(
        moodQuadrant = todayEntry?.moodQuadrant.orEmpty(),
        hourOfDay = hourOfDay,
        batterySaver = settings.batterySaver,
        ambientMotionEnabled = settings.ambientMotionEnabled,
        systemReducedMotion = systemReducedMotion
    )
    // Slow ambient drift softly during acute anxiety so the canvas breathes gently with the user
    val motionScale = if (isAcuteAnxietyMode) baseMotionScale * 0.55f else baseMotionScale

    val dayOfWeek = remember(hourOfDay) { Calendar.getInstance().get(Calendar.DAY_OF_WEEK) }
    val hasTrustedContact = settings.trustedContactPhone.isNotBlank()
    val whispers = remember(hourOfDay, todayEntry, dayOfWeek, dailyEntries.size, settings.dismissedSuggestionKey, settings.adaptiveSuggestionsEnabled, isAcuteAnxietyMode, hasTrustedContact) {
        if (!settings.adaptiveSuggestionsEnabled && !isAcuteAnxietyMode) emptyList()
        else ContextualWhisperEngine.buildWhispers(
            hourOfDay = hourOfDay,
            todayEntry = todayEntry,
            dayOfWeek = dayOfWeek,
            totalLoggedDays = dailyEntries.size,
            dismissedKey = settings.dismissedSuggestionKey,
            isAcuteAnxiety = isAcuteAnxietyMode,
            hasTrustedContact = hasTrustedContact
        )
    }
    val showDaytimeMedicalNote = hourOfDay in 8..20 && settings.pendingNocturnalNote.isNotBlank()

    val emotionalTone = remember(isAcuteAnxietyMode, todayEntry?.moodQuadrant, hourOfDay) {
        when {
            isAcuteAnxietyMode || todayEntry?.moodQuadrant == MoodQuadrant.INQUIETO.key -> EmotionalAtmosphere.ANXIETY
            hourOfDay >= 23 || hourOfDay <= 4 -> EmotionalAtmosphere.NIGHT_REST
            todayEntry?.moodQuadrant == MoodQuadrant.PESADO.key -> EmotionalAtmosphere.LOW_MOOD
            todayEntry?.moodQuadrant == MoodQuadrant.ENERGIA.key -> EmotionalAtmosphere.FOCUS
            else -> EmotionalAtmosphere.NEUTRAL
        }
    }

    BackdropSurface(
        style = settings.backdrop,
        batterySaver = settings.batterySaver,
        motionScale = motionScale,
        hourOverride = hourOfDay,
        emotionalTone = emotionalTone,
        isOverlayOpen = showDiscreetPanel || showSighSheet || showRehearsalDesk || showClinicalGuide || showDecompressPause || showEveningClosure || activeScreeningType != null
    ) {
        if (isLocked) {
            PinLockScreen(
                statusMessage = pinStatusMessage,
                biometricEnabled = settings.biometricEnabled,
                onBiometricUnlock = { vm.unlockWithBiometric() },
                onVerifyPin = { vm.unlockWithPin(it) }
            )
        } else if (!settings.onboardingCompleted) {
            RemansoOnboardingScreen(
                onImportProfile = { raw -> vm.importProfileJson(raw) },
                onComplete = { name, pace, replyLength, domains, emergencyLabel, emergencyNumber ->
                    vm.completeOnboarding(
                        userName = name,
                        pace = pace,
                        replyLength = replyLength,
                        preferredDomains = domains,
                        emergencyLabel = emergencyLabel,
                        emergencyNumber = emergencyNumber
                    )
                }
            )
            EditorialStatusBanner(
                message = statusBanner,
                onDismiss = { vm.clearStatusBanner() }
            )
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val widthDp = maxWidth.value
                val widthClass = AdaptiveWindowLayout.classifyWidth(widthDp)
                val showRail = AdaptiveWindowLayout.usesNavigationRail(widthClass)
                val useSidePane = AdaptiveWindowLayout.usesSupportingPane(widthClass)
                val paneWidthDp = AdaptiveWindowLayout.supportingPaneWidthDp(widthDp).dp

                val activeRailDest = when {
                    !showDiscreetPanel -> RailDestination.CHAT
                    panelFocusSection in listOf("audio", "music", "library") -> RailDestination.REFUGE
                    panelFocusSection in listOf("memory", "environment", "privacy", "support") -> RailDestination.SETTINGS
                    else -> RailDestination.NOTEBOOK
                }

                @Composable
                fun RenderPanel(asSidePane: Boolean) {
                    DiscreetPanelSheet(
                        initialSection = panelFocusSection,
                        asSidePane = asSidePane,
                        sidePaneWidth = paneWidthDp,
                        settings = settings,
                        audioState = audioState,
                        noiseBedState = noiseBedState,
                        audioCacheState = audioCacheState,
                        autoBackupStatus = autoBackupStatus,
                        isDiscoveringAudio = isDiscoveringAudio,
                        circadianReport = circadianReport,
                        dailyEntries = dailyEntries,
                        personalMap = personalMap,
                        sundayLetter = sundayLetter,
                        sundayPolishOverride = sundayPolishOverride,
                        isPolishingSunday = isPolishingSunday,
                        groundedAnchors = groundedAnchors,
                        ambientLightLux = ambientLightLux,
                        screenings = screenings,
                        aiMusicSuggestions = aiMusicSuggestions,
                        isLoadingMusicAi = isLoadingMusicAi,
                        quote = currentQuote,
                        books = books,
                        isLoadingBookAi = isLoadingBookAi,
                        statusBanner = statusBanner,
                        onDismissBanner = { vm.clearStatusBanner() },
                        onStatusNotice = { vm.showStatusNotice(it) },
                        onDismiss = { vm.dismissDiscreetPanel() },
                        onBuildClinicalSummary = { vm.buildClinicalSummaryText() },
                        onBuildClinicalPdfFile = { vm.buildClinicalPdfCacheFile() },
                        onWriteClinicalPdfToStream = { out -> vm.writeClinicalPdfToStream(out) },
                        onBuildExportJson = { vm.buildExportJson() },
                        onBuildEncryptedBackup = { pass -> vm.buildEncryptedBackup(pass) },
                        onRestoreBackup = { content, pass -> vm.restoreBackup(content, pass) },
                        onStartScreening = { vm.startScreening(it) },
                        onPolishSundayLetter = { vm.polishSundayLetter() },
                        onReflectSundayLetter = { vm.reflectSundayLetterInChat(it) },
                        onOpenRehearsalDesk = { vm.openRehearsalDesk() },
                        onOpenClinicalGuide = { vm.openClinicalGuide() },
                        onOpenDecompressPause = { vm.openDecompressPause() },
                        onOpenEveningClosure = { vm.openEveningClosure() },
                        onSaveAnchor = { vm.saveGroundedAnchor(it, "panel") },
                        onDeleteAnchor = { vm.deleteGroundedAnchor(it) },
                        onSetCustomAudio = { uri, title -> vm.setCustomAudio(uri, title) },
                        onSelectSoundMode = { vm.selectAdaptiveSoundMode(it) },
                        onPlayAdaptiveRadio = { vm.playAdaptiveRadioNow(forceSkip = false, isUserRetry = true) },
                        onSkipNextTrack = { vm.playAdaptiveRadioNow(forceSkip = true, isUserRetry = true) },
                        onLikeCurrentTrack = { vm.likeCurrentTrack() },
                        onDislikeCurrentTrack = { vm.dislikeCurrentTrack() },
                        onToggleCacheCurrentTrack = { vm.toggleCacheCurrentTrack() },
                        onClearAudioCache = { vm.clearAudioCache() },
                        onToggleNoiseBed = { vm.toggleNoiseBed(it) },
                        onSetNoiseBedVolume = { vm.setNoiseBedVolume(it) },
                        onToggleAutoAtmosphere = { vm.updateAutoAtmosphereEnabled(it) },
                        onClearCustomAudio = { vm.clearCustomAudio() },
                        onToggleAudioPlayPause = { vm.toggleAudioPlayPause() },
                        onSetAudioVolume = { vm.setAudioVolume(it) },
                        onSetSleepTimer = { vm.setSleepTimer(it) },
                        onRequestMusicSuggestions = { style -> vm.requestMusicSuggestions(style) },
                        onNextQuote = { vm.nextQuote() },
                        onReflectQuote = { vm.reflectOnQuote(it) },
                        onRequestBookSuggestion = { vm.requestBookSuggestion() },
                        onAddBook = { title, author, reason -> vm.addBookItem(title, author, reason) },
                        onCycleBookStatus = { vm.cycleBookStatus(it) },
                        onDeleteBook = { vm.deleteBookItem(it) },
                        onUpdateMemory = { sum, sens -> vm.updateMemory(sum, sens) },
                        onUpdateUserName = { vm.updateUserName(it) },
                        onUpdateCompanionPace = { vm.updateCompanionPace(it) },
                        onUpdateReplyLength = { vm.updateReplyLength(it) },
                        onUpdatePreferredDomains = { vm.updatePreferredDomains(it) },
                        onUpdateAutoSpeakReplies = { vm.updateAutoSpeakReplies(it) },
                        onStartNewConversation = {
                            vm.dismissDiscreetPanel()
                            vm.startNewConversation()
                        },
                        onUpdateShareSummary = { vm.updateShareSummary(it) },
                        onUpdateShareSensitive = { vm.updateShareSensitive(it) },
                        onExportProfileJson = { vm.exportProfileJson() },
                        onImportProfileJson = { vm.importProfileJson(it) },
                        thinkingMap = thinkingMap,
                        onToggleAutoUpdateThinkingMap = { vm.setAutoUpdateThinkingMap(it) },
                        onUpdateHypothesisStatus = { id, status -> vm.updateHypothesisStatus(id, status) },
                        onEditHypothesis = { id, text, evo -> vm.editHypothesis(id, text, evo) },
                        onDeleteHypothesis = { vm.deleteHypothesis(it) },
                        onAddHypothesis = { vm.addManualHypothesis(it) },
                        onAddTension = { a, b -> vm.addManualTension(a, b) },
                        onDeleteTension = { vm.deleteTension(it) },
                        onUpdateWeeklyQuestion = { vm.updateWeeklyQuestion(it) },
                        onClearWeeklyQuestion = { vm.updateWeeklyQuestion("") },
                        onRemoveThinkingListItem = { key, value -> vm.removeThinkingListItem(key, value) },
                        onLockNow = { vm.lockNow() },
                        onUpdateBackdrop = { vm.updateBackdrop(it) },
                        onUpdateThemeMode = { vm.updateThemeMode(it) },
                        onUpdateAmbientMotion = { vm.updateAmbientMotion(it) },
                        onUpdateBatterySaver = { vm.updateBatterySaver(it) },
                        onUpdateAmbientLightOptIn = { vm.updateAmbientLightOptIn(it) },
                        onUpdateFlagSecure = { vm.updateFlagSecure(it) },
                        onUpdateBiometricEnabled = { vm.updateBiometricEnabled(it) },
                        onOpenHistorySearch = { vm.openHistorySearch() },
                        onUpdateAutoBackupEnabled = { vm.updateAutoBackupEnabled(it) },
                        onRunAutoBackupNow = { vm.runAutoBackupNow() },
                        onRestoreLatestAutoBackup = { vm.restoreLatestAutoBackup() },
                        onUpdateSleepReminder = { on, h, m -> vm.updateSleepReminder(on, h, m) },
                        onUpdateMorningLightReminder = { on, h, m -> vm.updateMorningLightReminder(on, h, m) },
                        onUpdateSupportContact = { n, p, e -> vm.updateSupportContact(n, p, e) },
                        onSetPin = { vm.setPin(it) },
                        onWipeAllData = { vm.wipeAllData() }
                    )
                }

                Row(modifier = Modifier.fillMaxSize()) {
                    if (showRail) {
                        RemansoNavigationRail(
                            activeDestination = activeRailDest,
                            isPinEnabled = settings.isPinEnabled,
                            isAudioPlaying = audioState.isPlaying || noiseBedState.isActive,
                            onSelectChat = { vm.dismissDiscreetPanel() },
                            onOpenNotebook = { vm.openDiscreetPanel("anchors") },
                            onOpenRefuge = { vm.openDiscreetPanel("audio") },
                            onOpenSettings = { vm.openDiscreetPanel("privacy") },
                            onOpenSigh = { vm.openSighSheet() },
                            onOpenSearch = { vm.openHistorySearch() },
                            onLockNow = { vm.lockNow() }
                        )
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        SanctuaryScreen(
                            messages = messages,
                            streamState = streamState,
                            todayEntry = todayEntry,
                            activeGoal = activeGoal,
                            quote = currentQuote,
                            settings = settings,
                            audioState = audioState,
                            noiseBedState = noiseBedState,
                            whispers = whispers,
                            onWhisperAction = { whisper ->
                                when (whisper.action) {
                                    WhisperAction.OPEN_REHEARSAL -> vm.openRehearsalDesk()
                                    WhisperAction.OPEN_SUNLIGHT -> vm.toggleSunlightToday()
                                    WhisperAction.OPEN_BREATHING -> vm.openSighSheet()
                                    WhisperAction.OPEN_SUNDAY_LETTER -> vm.openDiscreetPanel(null)
                                    WhisperAction.OPEN_ANCHORS -> vm.openDiscreetPanel("anchors")
                                    WhisperAction.OPEN_SUPPORT_CONTACT -> vm.openDiscreetPanel("support")
                                    WhisperAction.SEND_PROMPT -> if (whisper.promptText.isNotBlank()) vm.sendChatMessage(whisper.promptText)
                                }
                            },
                            onSendMessage = { vm.sendChatMessage(it) },
                            onRetryOffline = { vm.retryOfflineMessage(it) },
                            onLogQuadrant = { vm.logMoodQuadrant(it) },
                            onOpenSigh = { vm.openSighSheet() },
                            onToggleAudio = { vm.toggleAudioPlayPause() },
                            onSkipNextTrack = { vm.playAdaptiveRadioNow(forceSkip = true, isUserRetry = true) },
                            onOpenDiscreetPanel = { section -> vm.openDiscreetPanel(section) },
                            onSaveCircadian = { wake, sun, mel, sleep -> vm.saveCircadianAnchor(wake, sun, mel, sleep) },
                            onSaveThought = { t, ef, ea, bal, tag -> vm.addThoughtRecord(t, ef, ea, bal, tag) },
                            onToggleGoalDone = { vm.toggleGoalDone(it) },
                            onShrinkGoal = { vm.shrinkGoal(it) },
                            onStartScreening = { vm.startScreening(it) },
                            onSaveAnchor = { vm.saveGroundedAnchor(it, "chat") },
                            eligibleDeepenMessageId = eligibleDeepenMessageId,
                            onDeepenReply = { vm.deepenLastReply() },
                            showDaytimeMedicalNote = showDaytimeMedicalNote,
                            onAcceptMedicalNote = { vm.acceptNocturnalMedicalNote() },
                            onDismissMedicalNote = { vm.dismissNocturnalMedicalNote() },
                            hourOfDay = hourOfDay,
                            speakingMessageId = speakingMessageId,
                            onToggleSpeak = { vm.toggleSpeakMessage(it) },
                            voiceInputState = voiceInputState,
                            autoStartVoice = pendingVoiceShortcut && !isLocked && settings.onboardingCompleted,
                            onConsumeAutoStartVoice = { vm.consumePendingVoiceShortcut() },
                            onStartVoiceListening = { vm.startVoiceListening() },
                            onStopVoiceListening = { submit -> vm.stopOrCancelVoiceListening(submit) },
                            onClearVoiceError = { vm.clearVoiceInputError() },
                            onSendVoiceMessage = { vm.sendVoiceMessage(it) },
                            onStartNewConversation = { vm.startNewConversation() },
                            calibratableMessageId = calibratableMessageId,
                            onCalibrateReply = { msg, signal -> vm.calibrateReply(msg, signal) },
                            pendingThinkingDelta = pendingThinkingDelta,
                            onAcceptThinkingDelta = { vm.acceptPendingThinkingDelta() },
                            onDismissThinkingDelta = { vm.dismissPendingThinkingDelta() }
                        )

                        EditorialStatusBanner(
                            message = if (showDiscreetPanel) null else statusBanner,
                            onDismiss = { vm.clearStatusBanner() }
                        )
                    }

                    if (useSidePane) {
                        AnimatedVisibility(
                            visible = showDiscreetPanel,
                            enter = slideInHorizontally { it / 2 } + fadeIn(),
                            exit = slideOutHorizontally { it / 2 } + fadeOut()
                        ) {
                            RenderPanel(asSidePane = true)
                        }
                    }
                }

                if (showDiscreetPanel && !useSidePane) {
                    RenderPanel(asSidePane = false)
                }
            }

            if (showSighSheet) {
                PhysiologicalSighSheet(
                    settings = settings,
                    onToggleHaptics = { vm.updateHapticBreathing(it) },
                    onDismiss = { vm.dismissSighSheet() }
                )
            }

            if (showRehearsalDesk) {
                val isHeavyToday = todayEntry?.moodQuadrant == MoodQuadrant.PESADO.key ||
                    todayEntry?.moodQuadrant == MoodQuadrant.INQUIETO.key
                RehearsalDeskSheet(
                    aiTip = rehearsalAiTip,
                    isLoadingTip = isLoadingRehearsalTip,
                    lowEnergyDefault = isHeavyToday || hourOfDay >= 21 || hourOfDay <= 5,
                    onRequestAiTip = { lens, focus, low -> vm.requestRehearsalTip(lens, focus, low) },
                    onBringToChat = { vm.bringRehearsalToChat(it) },
                    onDismiss = { vm.dismissRehearsalDesk() }
                )
            }

            if (showClinicalGuide) {
                ClinicalGuideSheet(
                    onExploreInChat = { vm.exploreClinicalScenario(it) },
                    onDismiss = { vm.dismissClinicalGuide() }
                )
            }

            activeScreeningType?.let { type ->
                ScreeningDialog(
                    type = type,
                    onDismiss = { vm.dismissScreening() },
                    onComplete = { answers -> vm.saveScreening(type, answers) }
                )
            }

            if (showHistorySearch) {
                HistorySearchSheet(
                    messages = messages,
                    anchors = groundedAnchors,
                    thoughts = thoughts,
                    dailyEntries = dailyEntries,
                    onReflectInChat = { prompt -> vm.reflectHistoryHit(prompt) },
                    onDismiss = { vm.dismissHistorySearch() }
                )
            }

            if (showDecompressPause) {
                DecompressPauseSheet(
                    noiseBedState = noiseBedState,
                    hapticsEnabled = settings.hapticBreathing,
                    onSelectSoundLayer = { vm.selectNoiseBedForRitual(it) },
                    onDismiss = { vm.dismissDecompressPause() }
                )
            }

            if (showEveningClosure) {
                EveningClosureSheet(
                    onSave = { weighed, helped, tomorrow, sendToChat ->
                        vm.saveEveningClosure(weighed, helped, tomorrow, sendToChat)
                    },
                    onDismiss = { vm.dismissEveningClosure() }
                )
            }
        }
    }
}

@Composable
private fun EditorialStatusBanner(
    message: String?,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 68.dp, start = 20.dp, end = 20.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        androidx.compose.animation.AnimatedVisibility(
            visible = !message.isNullOrBlank(),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MidnightGlassStrong,
                                MidnightGlassStrong.copy(alpha = 0.88f)
                            )
                        )
                    )
                    .clickable { onDismiss() }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(16.dp)
                        .clip(CircleShape)
                        .background(AmberAccent.copy(alpha = 0.85f))
                )
                Text(
                    text = message.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = CreamText
                )
            }
        }
    }
}
