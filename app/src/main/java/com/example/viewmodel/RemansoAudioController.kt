package com.example.viewmodel

import android.net.Uri
import com.example.audio.AdaptiveMusicCatalog
import com.example.audio.AdaptiveSoundMode
import com.example.audio.AdaptiveTrack
import com.example.audio.AmbientAudioEngine
import com.example.audio.AudioCacheManager
import com.example.audio.NoiseBedEngine
import com.example.audio.NoiseBedType
import com.example.audio.SleepTimerHelper
import com.example.data.ChatMessage
import com.example.data.DailyEntry
import com.example.data.PreferencesStore
import com.example.data.RemansoSettings
import com.example.domain.ConversationState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Coordinates adaptive radio playback, local offline cache, ambient noise layers,
 * and the sleep fade timer without bloating [RemansoViewModel].
 */
internal class RemansoAudioController(
    private val scope: CoroutineScope,
    private val prefs: PreferencesStore,
    private val audio: AmbientAudioEngine,
    private val noiseBed: NoiseBedEngine,
    private val audioCache: AudioCacheManager,
    private val isOnline: () -> Boolean,
    private val settingsProvider: () -> RemansoSettings,
    private val todayEntryProvider: () -> DailyEntry?,
    private val messagesProvider: () -> List<ChatMessage>,
    private val isAcuteAnxietyProvider: () -> Boolean,
    private val onStatusMessage: (String) -> Unit
) {
    private var sleepTimerJob: Job? = null
    private var adaptiveTrackSeed = 0
    private val cachedOnlineStations = mutableMapOf<AdaptiveSoundMode, List<AdaptiveTrack>>()
    private val failedRadioUrls = mutableSetOf<String>()

    var atmospherePausedByUser: Boolean = false
        private set

    private val _isDiscoveringAudio = MutableStateFlow(false)
    val isDiscoveringAudio: StateFlow<Boolean> = _isDiscoveringAudio.asStateFlow()

    fun setCustomAudio(uri: String, title: String) {
        val cleanTitle = title.trim().ifEmpty { "Audio propio" }
        prefs.update { it.copy(customAudioUri = uri, customAudioTitle = cleanTitle, soundMuted = false) }
        audio.playCustomUri(uri, cleanTitle)
        onStatusMessage("Reproduciendo «$cleanTitle».")
    }

    private fun latestUserConversationText(): String =
        messagesProvider().lastOrNull { it.role == "user" }?.text.orEmpty()

    private fun playOfflineGymnopedie(reason: String) {
        val selected = AdaptiveSoundMode.fromKey(settingsProvider().soundModeKey)
        audio.playAdaptiveTrack(
            track = AdaptiveMusicCatalog.builtInGymnopedie,
            selectedMode = selected,
            effectiveMode = currentEffectiveSoundMode(selected),
            isOfflineFallback = true
        )
        onStatusMessage(reason)
    }

    fun useBuiltInGymnopedie() {
        playOfflineGymnopedie("Sin conexión: suena Gymnopédie No. 1 como respaldo local.")
    }

    fun currentEffectiveSoundMode(selected: AdaptiveSoundMode): AdaptiveSoundMode {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val convState = when {
            isAcuteAnxietyProvider() -> ConversationState.ANSIEDAD_AGUDA
            hour >= 23 || hour <= 4 -> ConversationState.DESVELO_SUAVE
            else -> ConversationState.CALMA_COTIDIANA
        }
        return AdaptiveMusicCatalog.resolveEffectiveMode(
            selectedMode = selected,
            conversationState = convState,
            moodQuadrantKey = todayEntryProvider()?.moodQuadrant.orEmpty(),
            hourOfDay = hour
        )
    }

    fun selectAdaptiveSoundMode(mode: AdaptiveSoundMode) {
        prefs.update { it.copy(soundModeKey = mode.key) }
        val effective = currentEffectiveSoundMode(mode)
        audio.setModeMetadata(mode, effective)
        val cur = audio.state.value
        if (cur.isPlaying || cur.isBuffering || cur.isAdaptiveStream) {
            playAdaptiveRadioNow(forceSkip = true, isUserRetry = true)
        } else {
            onStatusMessage("Clima sonoro: ${mode.label}.")
        }
    }

    private fun warmOnlineStationsInBackground(effectiveMode: AdaptiveSoundMode) {
        if (cachedOnlineStations.containsKey(effectiveMode) || _isDiscoveringAudio.value) return
        scope.launch {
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
        val settings = settingsProvider()
        val selectedMode = AdaptiveSoundMode.fromKey(settings.soundModeKey)
        val effectiveMode = currentEffectiveSoundMode(selectedMode)
        val liked = PreferencesStore.decodeStringSet(settings.likedAudioUrlsJson)
        val disliked = PreferencesStore.decodeStringSet(settings.dislikedAudioUrlsJson)
        val currentUrl = if (forceSkip) audio.state.value.customUri else ""

        if (isUserRetry) {
            failedRadioUrls.clear()
        }

        val onlinePool = (AdaptiveMusicCatalog.curatedPieces + cachedOnlineStations[effectiveMode].orEmpty())
            .filterNot { it.isLocal }
        val cachedUrls = audioCache.state.value.cachedUrls

        if (!isOnline()) {
            val cachedPool = onlinePool.filter { it.url in cachedUrls }
            val offlinePick = AdaptiveMusicCatalog.selectBestPieceForMoment(
                mode = effectiveMode,
                conversationText = latestUserConversationText(),
                pool = cachedPool,
                currentUrl = currentUrl,
                likedUrls = liked,
                dislikedUrls = disliked,
                excludedUrls = failedRadioUrls,
                randomSeed = adaptiveTrackSeed++
            )
            val cachedFile = offlinePick?.let { audioCache.cachedFileFor(it.url) }
            if (offlinePick != null && cachedFile != null) {
                audio.playAdaptiveTrack(
                    track = offlinePick,
                    selectedMode = selectedMode,
                    effectiveMode = effectiveMode,
                    resolvedPlaybackUrl = Uri.fromFile(cachedFile).toString(),
                    isOfflineFallback = false,
                    isCachedPlayback = true,
                    onTrackCompleted = {
                        playAdaptiveRadioNow(forceSkip = true, attemptsLeft = 3, isUserRetry = false)
                    }
                )
                onStatusMessage("Sin internet: suena «${offlinePick.title}» desde tu caché.")
            } else {
                playOfflineGymnopedie("Sin internet: suena Gymnopédie No. 1 como respaldo local.")
            }
            return
        }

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

        val cachedFile = audioCache.cachedFileFor(chosen.url)
        if (cachedFile != null) {
            prefs.update { it.copy(customAudioUri = chosen.url, customAudioTitle = chosen.title, soundMuted = false) }
            audio.playAdaptiveTrack(
                track = chosen,
                selectedMode = selectedMode,
                effectiveMode = effectiveMode,
                resolvedPlaybackUrl = Uri.fromFile(cachedFile).toString(),
                isOfflineFallback = false,
                isCachedPlayback = true,
                onTrackCompleted = {
                    playAdaptiveRadioNow(forceSkip = true, attemptsLeft = 3, isUserRetry = false)
                }
            )
            onStatusMessage("Reproduciendo «${chosen.title}» desde tu caché.")
            return
        }

        onStatusMessage("Preparando «${chosen.title}» (${effectiveMode.label})…")
        scope.launch {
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
                isCachedPlayback = false,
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
        val url = audio.state.value.customUri
        if (url.isBlank()) return
        val settings = settingsProvider()
        val liked = PreferencesStore.decodeStringSet(settings.likedAudioUrlsJson) + url
        val disliked = PreferencesStore.decodeStringSet(settings.dislikedAudioUrlsJson) - url
        prefs.update {
            it.copy(
                likedAudioUrlsJson = PreferencesStore.encodeStringSet(liked),
                dislikedAudioUrlsJson = PreferencesStore.encodeStringSet(disliked)
            )
        }
        onStatusMessage("Guardada como una opción que te calma.")
    }

    fun dislikeCurrentTrack() {
        val url = audio.state.value.customUri
        if (url.isBlank()) return
        val settings = settingsProvider()
        val liked = PreferencesStore.decodeStringSet(settings.likedAudioUrlsJson) - url
        val disliked = PreferencesStore.decodeStringSet(settings.dislikedAudioUrlsJson) + url
        prefs.update {
            it.copy(
                likedAudioUrlsJson = PreferencesStore.encodeStringSet(liked),
                dislikedAudioUrlsJson = PreferencesStore.encodeStringSet(disliked)
            )
        }
        onStatusMessage("No volverá a sonar primero; cambiando…")
        playAdaptiveRadioNow(forceSkip = true)
    }

    fun toggleNoiseBed(type: NoiseBedType) {
        noiseBed.toggle(type)
        val active = noiseBed.state.value
        atmospherePausedByUser = !active.isActive
        onStatusMessage(if (active.isActive) "${active.type.label} activo." else "Capa de fondo apagada.")
    }

    fun selectNoiseBedForRitual(type: NoiseBedType) {
        if (type == NoiseBedType.OFF) {
            noiseBed.stop()
            atmospherePausedByUser = true
        } else if (noiseBed.state.value.type != type) {
            noiseBed.toggle(type)
            atmospherePausedByUser = false
        }
    }

    fun setAtmospherePausedByUser(paused: Boolean) {
        atmospherePausedByUser = paused
    }

    fun setNoiseBedVolume(volume: Float) {
        noiseBed.setVolume(volume)
    }

    fun clearCustomAudio() {
        atmospherePausedByUser = true
        audio.release()
        audio.configureCustomTrack("", "")
        prefs.update { it.copy(customAudioUri = "", customAudioTitle = "") }
        onStatusMessage("Audio quitado (silencio por defecto).")
    }

    fun toggleAudioPlayPause() {
        val current = audio.state.value
        if (!current.hasTrack || (current.isOfflineFallback && !current.isPlaying && isOnline())) {
            atmospherePausedByUser = false
            playAdaptiveRadioNow(forceSkip = false, isUserRetry = true)
            return
        }
        atmospherePausedByUser = current.isPlaying
        audio.togglePlayPause()
    }

    fun toggleAudioMute() {
        audio.toggleMute()
        val muted = audio.state.value.isMuted
        atmospherePausedByUser = muted
        prefs.update { it.copy(soundMuted = muted) }
    }

    fun setAudioVolume(vol: Float) {
        audio.setVolume(vol)
        prefs.update { it.copy(soundVolume = vol, soundMuted = vol <= 0.01f) }
    }

    fun setSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        audio.setSleepTimer(null)
        if (minutes == null || minutes <= 0) {
            audio.setSleepFadeScale(1f)
            noiseBed.setSleepFadeScale(1f)
            audio.updateSleepTimerDisplay(null, 0)
            return
        }
        val totalSeconds = minutes * 60
        audio.setSleepFadeScale(1f)
        noiseBed.setSleepFadeScale(1f)
        audio.updateSleepTimerDisplay(minutes, totalSeconds)
        onStatusMessage("Se apagará suavemente en $minutes min.")
        sleepTimerJob = scope.launch {
            var remaining = totalSeconds
            while (remaining > 0) {
                delay(1000L)
                remaining--
                val fadeScale = SleepTimerHelper.fadeMultiplier(remaining)
                audio.setSleepFadeScale(fadeScale)
                noiseBed.setSleepFadeScale(fadeScale)
                audio.updateSleepTimerDisplay(minutes, remaining)
            }
            audio.pauseIfPlaying()
            noiseBed.stop()
            audio.setSleepFadeScale(1f)
            noiseBed.setSleepFadeScale(1f)
            audio.updateSleepTimerDisplay(null, 0)
            atmospherePausedByUser = true
            onStatusMessage("Temporizador completado. Descansa.")
        }
    }

    fun toggleCacheCurrentTrack() {
        val current = audio.state.value
        val url = current.customUri
        if (url.isBlank() || !current.isAdaptiveStream || url == AmbientAudioEngine.BUILTIN_GYMNOPEDIE_KEY) return
        if (audioCache.isCached(url)) {
            audioCache.remove(url)
            onStatusMessage("Pieza eliminada del caché offline.")
            return
        }
        if (audioCache.state.value.isDownloading(url)) return
        onStatusMessage("Guardando «${current.customTitle}» para escuchar sin internet…")
        scope.launch {
            val result = audioCache.download(url)
            if (result.isSuccess) {
                onStatusMessage("«${current.customTitle}» guardada sin conexión.")
            } else {
                onStatusMessage(result.exceptionOrNull()?.message ?: "No se pudo guardar sin conexión.")
            }
        }
    }

    fun clearAudioCache() {
        audioCache.clearAll()
        onStatusMessage("Caché offline limpiado.")
    }

    fun togglePlaybackFromSystem() {
        if (audio.state.value.isPlaying) {
            atmospherePausedByUser = true
            audio.pauseIfPlaying()
        } else if (audio.state.value.hasTrack) {
            atmospherePausedByUser = false
            audio.togglePlayPause()
        } else if (noiseBed.state.value.isActive) {
            atmospherePausedByUser = true
            noiseBed.stop()
        } else {
            atmospherePausedByUser = false
            playAdaptiveRadioNow(forceSkip = false, isUserRetry = true)
        }
    }

    fun stopAllAudioPlayback() {
        sleepTimerJob?.cancel()
        audio.setSleepFadeScale(1f)
        noiseBed.setSleepFadeScale(1f)
        audio.updateSleepTimerDisplay(null, 0)
        atmospherePausedByUser = true
        audio.pauseIfPlaying()
        noiseBed.stop()
    }

    fun resetOnWipe() {
        sleepTimerJob?.cancel()
        audio.setSleepFadeScale(1f)
        noiseBed.setSleepFadeScale(1f)
        audio.updateSleepTimerDisplay(null, 0)
        audioCache.clearAll()
        noiseBed.stop()
        atmospherePausedByUser = false
        cachedOnlineStations.clear()
        failedRadioUrls.clear()
    }

    fun shutdown() {
        sleepTimerJob?.cancel()
        noiseBed.stop()
        audio.release()
    }
}
