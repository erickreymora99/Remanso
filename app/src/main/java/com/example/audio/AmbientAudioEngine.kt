package com.example.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.R
import com.example.diagnostics.LocalDiagnostics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "AmbientAudioEngine"

data class AudioUiState(
    val customUri: String = "",
    val customTitle: String = "",
    val sourceLabel: String = "",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isMuted: Boolean = false,
    val isAdaptiveStream: Boolean = false,
    val isOfflineFallback: Boolean = false,
    val isCachedPlayback: Boolean = false,
    val activeModeKey: String = AdaptiveSoundMode.AUTO.key,
    val effectiveModeLabel: String = "",
    val pieceReason: String = "",
    val volume: Float = 0.65f,
    val sleepTimerMinutes: Int? = null,
    val remainingSeconds: Int = 0,
    val lastError: String? = null
) {
    val hasTrack: Boolean get() = customUri.isNotBlank()
}

/**
 * Honest real-audio engine (zero synthesized WAV loops) with production-grade Android audio hygiene:
 * - AudioFocus request/duck/pause handling (calls & other media apps)
 * - ACTION_AUDIO_BECOMING_NOISY pause (headphone unplug protection)
 * - Smooth fade-in/out & sleep timer
 */
class AmbientAudioEngine(private val context: Context) {
    companion object {
        const val BUILTIN_GYMNOPEDIE_KEY = "builtin:satie_gymnopedie_no1"
        const val BUILTIN_GYMNOPEDIE_TITLE = "Erik Satie — Gymnopédie No. 1"
    }

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var mediaPlayer: MediaPlayer? = null
    private var fadeJob: Job? = null
    private var timerJob: Job? = null
    private var prepareWatchdogJob: Job? = null
    private var focusRequest: AudioFocusRequest? = null
    private var noisyRegistered = false
    private var resumeAfterTransientLoss = false
    private var playWhenReady = false
    private var externalDucked = false
    private var sleepFadeScale = 1f
    private var currentOnStreamFailed: (() -> Unit)? = null
    private var currentOnTrackCompleted: (() -> Unit)? = null
    private var currentPlaybackUri: String = ""

    private val _state = MutableStateFlow(AudioUiState())
    val state: StateFlow<AudioUiState> = _state.asStateFlow()

    private val becomingNoisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY && _state.value.isPlaying) {
                LocalDiagnostics.record("AUDIO_NOISY_PAUSE")
                fadeOutAndPause()
            }
        }
    }

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                resumeAfterTransientLoss = false
                if (_state.value.isPlaying) fadeOutAndPause()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                resumeAfterTransientLoss = _state.value.isPlaying
                if (_state.value.isPlaying) pauseForTransientLoss()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                applyEffectiveVolume(ducked = true)
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                applyEffectiveVolume(ducked = false)
                if (resumeAfterTransientLoss && _state.value.hasTrack) {
                    resumeAfterTransientLoss = false
                    resumeOrStartPlayback()
                }
            }
        }
    }

    fun setExternalDuck(ducked: Boolean) {
        externalDucked = ducked
        applyEffectiveVolume(ducked = ducked)
    }

    fun setSleepFadeScale(scale: Float) {
        sleepFadeScale = scale.coerceIn(0f, 1f)
        applyEffectiveVolume()
    }

    fun updateSleepTimerDisplay(minutes: Int?, remainingSeconds: Int) {
        _state.value = _state.value.copy(
            sleepTimerMinutes = minutes,
            remainingSeconds = remainingSeconds.coerceAtLeast(0)
        )
    }

    fun pauseIfPlaying() {
        if (_state.value.isPlaying) {
            fadeOutAndPause()
        } else if (_state.value.isBuffering) {
            playWhenReady = false
            prepareWatchdogJob?.cancel()
            releasePlayer()
            abandonAudioFocus()
            unregisterNoisyReceiver()
            _state.value = _state.value.copy(isPlaying = false, isBuffering = false)
        }
    }

    private fun effectiveVolume(ducked: Boolean = externalDucked): Float {
        if (_state.value.isMuted) return 0f
        val base = if (ducked) _state.value.volume * 0.22f else _state.value.volume
        return base * sleepFadeScale
    }

    private fun applyEffectiveVolume(ducked: Boolean = externalDucked) {
        val level = effectiveVolume(ducked)
        try { mediaPlayer?.setVolume(level, level) } catch (_: Exception) {}
    }

    fun configureCustomTrack(uri: String, title: String) {
        val cleanUri = uri.trim()
        val cleanTitle = title.trim()
        if (cleanUri == _state.value.customUri && cleanTitle == _state.value.customTitle) return
        if (cleanUri.isEmpty()) {
            release()
            _state.value = _state.value.copy(
                customUri = "",
                customTitle = "",
                sourceLabel = "",
                isAdaptiveStream = false,
                isOfflineFallback = false,
                pieceReason = "",
                isBuffering = false,
                lastError = null
            )
        } else {
            val isRemote = cleanUri.startsWith("https://", ignoreCase = true) || cleanUri.startsWith("http://", ignoreCase = true)
            _state.value = _state.value.copy(
                customUri = cleanUri,
                customTitle = cleanTitle.ifEmpty { "Audio propio" },
                sourceLabel = if (cleanUri == BUILTIN_GYMNOPEDIE_KEY) "Respaldo local · Sin red" else if (isRemote) "Pieza instrumental" else "Archivo propio",
                isAdaptiveStream = isRemote,
                isOfflineFallback = cleanUri == BUILTIN_GYMNOPEDIE_KEY,
                pieceReason = "",
                lastError = null
            )
        }
    }

    fun playCustomUri(uri: String, title: String) {
        currentOnStreamFailed = null
        currentOnTrackCompleted = null
        currentPlaybackUri = uri
        configureCustomTrack(uri, title)
        if (_state.value.hasTrack) startPlayback(_state.value.customUri)
    }

    fun playAdaptiveTrack(
        track: AdaptiveTrack,
        selectedMode: AdaptiveSoundMode,
        effectiveMode: AdaptiveSoundMode,
        resolvedPlaybackUrl: String = track.url,
        isOfflineFallback: Boolean = false,
        isCachedPlayback: Boolean = false,
        onStreamFailed: (() -> Unit)? = null,
        onTrackCompleted: (() -> Unit)? = null
    ) {
        currentOnStreamFailed = if (track.isLocal || isCachedPlayback) null else onStreamFailed
        currentOnTrackCompleted = if (track.isLocal) null else onTrackCompleted
        currentPlaybackUri = resolvedPlaybackUrl
        _state.value = _state.value.copy(
            customUri = track.url,
            customTitle = track.title,
            sourceLabel = if (isCachedPlayback) "En caché · Sin red" else track.sourceLabel,
            isAdaptiveStream = !track.isLocal,
            isOfflineFallback = isOfflineFallback,
            isCachedPlayback = isCachedPlayback,
            activeModeKey = selectedMode.key,
            effectiveModeLabel = effectiveMode.label,
            pieceReason = track.whyNow,
            isBuffering = !track.isLocal && !isCachedPlayback,
            lastError = null
        )
        startPlayback(resolvedPlaybackUrl)
    }

    fun setModeMetadata(selectedMode: AdaptiveSoundMode, effectiveMode: AdaptiveSoundMode) {
        _state.value = _state.value.copy(
            activeModeKey = selectedMode.key,
            effectiveModeLabel = effectiveMode.label
        )
    }

    fun togglePlayPause() {
        val current = _state.value
        if (!current.hasTrack) return
        if (current.isPlaying) fadeOutAndPause() else resumeOrStartPlayback()
    }

    fun toggleMute() {
        val nextMuted = !_state.value.isMuted
        _state.value = _state.value.copy(isMuted = nextMuted)
        applyEffectiveVolume()
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _state.value = _state.value.copy(volume = clamped, isMuted = clamped <= 0.01f)
        applyEffectiveVolume()
    }

    fun setSleepTimer(minutes: Int?) {
        timerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            setSleepFadeScale(1f)
            _state.value = _state.value.copy(sleepTimerMinutes = null, remainingSeconds = 0)
            return
        }
        _state.value = _state.value.copy(sleepTimerMinutes = minutes, remainingSeconds = minutes * 60)
        timerJob = scope.launch {
            var secs = minutes * 60
            while (secs > 0) {
                delay(1000L)
                secs--
                setSleepFadeScale(SleepTimerHelper.fadeMultiplier(secs))
                _state.value = _state.value.copy(remainingSeconds = secs)
            }
            fadeOutAndPause()
            setSleepFadeScale(1f)
            _state.value = _state.value.copy(sleepTimerMinutes = null, remainingSeconds = 0)
        }
    }

    private fun requestAudioFocus(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
            focusRequest = req
            audioManager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                focusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private fun abandonAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            focusRequest = null
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(focusChangeListener)
        }
    }

    private fun registerNoisyReceiver() {
        if (noisyRegistered) return
        try {
            ContextCompat.registerReceiver(
                appContext,
                becomingNoisyReceiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            noisyRegistered = true
        } catch (_: Exception) {
        }
    }

    private fun unregisterNoisyReceiver() {
        if (!noisyRegistered) return
        try {
            appContext.unregisterReceiver(becomingNoisyReceiver)
        } catch (_: Exception) {
        }
        noisyRegistered = false
    }

    private fun startPlayback(uriString: String) {
        playWhenReady = true
        fadeJob?.cancel()
        prepareWatchdogJob?.cancel()
        releasePlayer(resetWantPlay = false)
        if (!requestAudioFocus()) {
            playWhenReady = false
            _state.value = _state.value.copy(isBuffering = false, lastError = "Otra app está usando el audio en este momento.")
            return
        }
        val isRemote = uriString.startsWith("https://", ignoreCase = true) || uriString.startsWith("http://", ignoreCase = true)
        _state.value = _state.value.copy(isBuffering = isRemote, lastError = null)
        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                when {
                    uriString == BUILTIN_GYMNOPEDIE_KEY -> {
                        val parsed = Uri.parse("android.resource://${appContext.packageName}/${R.raw.satie_gymnopedie_no1}")
                        setDataSource(appContext, parsed)
                        isLooping = true
                    }
                    isRemote -> {
                        val headers = mapOf(
                            "User-Agent" to AdaptiveMusicCatalog.USER_AGENT,
                            "Accept" to "*/*"
                        )
                        setDataSource(appContext, Uri.parse(uriString), headers)
                        isLooping = false
                    }
                    uriString.startsWith("file://", ignoreCase = true) -> {
                        setDataSource(appContext, Uri.parse(uriString))
                        isLooping = false
                    }
                    else -> {
                        setDataSource(appContext, Uri.parse(uriString))
                        isLooping = true
                    }
                }
                setVolume(0f, 0f)
                setOnErrorListener { failedPlayer, what, extra ->
                    if (mediaPlayer !== failedPlayer) return@setOnErrorListener true
                    prepareWatchdogJob?.cancel()
                    Log.w(TAG, "MediaPlayer error: what=$what extra=$extra")
                    LocalDiagnostics.record("AUDIO_ERROR", detail = "what=$what")
                    val fallback = currentOnStreamFailed
                    currentOnStreamFailed = null
                    releasePlayer()
                    abandonAudioFocus()
                    unregisterNoisyReceiver()
                    if (fallback != null) {
                        _state.value = _state.value.copy(isPlaying = false, isBuffering = false)
                        fallback()
                    } else {
                        _state.value = _state.value.copy(
                            isPlaying = false,
                            isBuffering = false,
                            lastError = "No se pudo reproducir ese audio. Prueba cambiar de pista."
                        )
                    }
                    true
                }
                setOnCompletionListener { completedPlayer ->
                    if (mediaPlayer !== completedPlayer) return@setOnCompletionListener
                    val nextCallback = currentOnTrackCompleted
                    if (nextCallback != null && playWhenReady) {
                        nextCallback()
                    }
                }
                setOnPreparedListener { preparedPlayer ->
                    if (mediaPlayer !== preparedPlayer || !playWhenReady) return@setOnPreparedListener
                    prepareWatchdogJob?.cancel()
                    preparedPlayer.start()
                    registerNoisyReceiver()
                    _state.value = _state.value.copy(isPlaying = true, isBuffering = false, lastError = null)
                    LocalDiagnostics.record(if (isRemote) "AUDIO_STREAM_PLAY" else "AUDIO_PLAY")
                    fadeIn()
                }
                prepareAsync()
            }
            mediaPlayer = player
            if (isRemote) {
                prepareWatchdogJob = scope.launch {
                    delay(7_500L)
                    if (mediaPlayer === player && _state.value.isBuffering && playWhenReady) {
                        Log.w(TAG, "Stream prepare timeout for $uriString")
                        LocalDiagnostics.record("AUDIO_STREAM_TIMEOUT")
                        val fallback = currentOnStreamFailed
                        currentOnStreamFailed = null
                        releasePlayer()
                        abandonAudioFocus()
                        unregisterNoisyReceiver()
                        _state.value = _state.value.copy(isPlaying = false, isBuffering = false)
                        if (fallback != null) {
                            fallback()
                        } else {
                            _state.value = _state.value.copy(lastError = "La radio tardó demasiado en responder.")
                        }
                    }
                }
            }
        } catch (e: Exception) {
            prepareWatchdogJob?.cancel()
            Log.w(TAG, "Unable to play audio URI", e)
            LocalDiagnostics.record("AUDIO_OPEN_FAIL", detail = e.javaClass.simpleName)
            val fallback = currentOnStreamFailed
            currentOnStreamFailed = null
            releasePlayer()
            abandonAudioFocus()
            unregisterNoisyReceiver()
            if (fallback != null) {
                _state.value = _state.value.copy(isPlaying = false, isBuffering = false)
                fallback()
            } else {
                _state.value = _state.value.copy(
                    isPlaying = false,
                    isBuffering = false,
                    lastError = "El audio ya no está accesible. Puedes elegir otro desde Refugio."
                )
            }
        }
    }

    private fun pauseForTransientLoss() {
        playWhenReady = false
        fadeJob?.cancel()
        _state.value = _state.value.copy(isPlaying = false)
        try { mediaPlayer?.pause() } catch (_: Exception) {}
    }

    private fun resumeOrStartPlayback() {
        val player = mediaPlayer
        if (player != null && _state.value.hasTrack) {
            if (!requestAudioFocus()) return
            try {
                playWhenReady = true
                player.start()
                registerNoisyReceiver()
                _state.value = _state.value.copy(isPlaying = true, lastError = null)
                fadeIn()
                return
            } catch (_: Exception) {
                // Fall through to recreate MediaPlayer cleanly if state became invalid
            }
        }
        startPlayback(currentPlaybackUri.ifBlank { _state.value.customUri })
    }

    private fun fadeIn() {
        fadeJob = scope.launch {
            val steps = 16
            for (i in 1..steps) {
                val target = effectiveVolume()
                val level = target * (i.toFloat() / steps)
                try { mediaPlayer?.setVolume(level, level) } catch (_: Exception) { break }
                delay(40L)
            }
        }
    }

    private fun fadeOutAndPause() {
        playWhenReady = false
        fadeJob?.cancel()
        val startVol = effectiveVolume()
        _state.value = _state.value.copy(isPlaying = false)
        fadeJob = scope.launch {
            val steps = 12
            for (i in steps downTo 0) {
                val level = startVol * (i.toFloat() / steps)
                try { mediaPlayer?.setVolume(level, level) } catch (_: Exception) { break }
                delay(35L)
            }
            try { mediaPlayer?.pause() } catch (_: Exception) {}
            unregisterNoisyReceiver()
            abandonAudioFocus()
        }
    }

    fun release() {
        fadeJob?.cancel()
        timerJob?.cancel()
        prepareWatchdogJob?.cancel()
        sleepFadeScale = 1f
        currentOnStreamFailed = null
        currentOnTrackCompleted = null
        currentPlaybackUri = ""
        unregisterNoisyReceiver()
        abandonAudioFocus()
        releasePlayer()
        _state.value = _state.value.copy(isPlaying = false, isBuffering = false, isCachedPlayback = false)
    }

    private fun releasePlayer(resetWantPlay: Boolean = true) {
        if (resetWantPlay) playWhenReady = false
        try { mediaPlayer?.stop() } catch (_: Exception) {}
        try { mediaPlayer?.release() } catch (_: Exception) {}
        mediaPlayer = null
    }
}
