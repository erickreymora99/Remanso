package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Local, zero-cost Spanish voice reply engine powered by Android TextToSpeech.
 * Prefers the highest-quality Spanish voice installed on-device (offline when available),
 * uses AudioFocus + ducking callback so ambient audio gently yields while speaking,
 * and tracks the exact active utterance ID so interrupted speech never resets the wrong button.
 */
class VoiceReplyEngine(
    private val context: Context,
    private val onSpeakingStateChanged: (Boolean) -> Unit = {}
) : TextToSpeech.OnInitListener {

    private val audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var pendingSpeak: Pair<Long, String>? = null
    private var activeUtteranceId: String? = null

    private val _speakingMessageId = MutableStateFlow<Long?>(null)
    val speakingMessageId: StateFlow<Long?> = _speakingMessageId.asStateFlow()

    private val _isAvailable = MutableStateFlow(true)
    val isAvailable: StateFlow<Boolean> = _isAvailable.asStateFlow()

    private fun ensureEngine() {
        if (tts != null) return
        try {
            tts = TextToSpeech(context.applicationContext, this)
        } catch (_: Exception) {
            _isAvailable.value = false
            clearSpeakingState()
        }
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            _isAvailable.value = false
            pendingSpeak = null
            clearSpeakingState()
            return
        }
        val engine = tts ?: return
        val chosenLocale = pickBestSpanishLocale(engine)
        val res = engine.setLanguage(chosenLocale)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            _isAvailable.value = false
            pendingSpeak = null
            clearSpeakingState()
            return
        }
        pickWarmSpanishVoice(engine, chosenLocale)?.let { engine.voice = it }
        engine.setSpeechRate(0.95f)
        engine.setPitch(0.98f)
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                if (utteranceId == null || utteranceId == activeUtteranceId) {
                    clearSpeakingState()
                }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                if (utteranceId == null || utteranceId == activeUtteranceId) {
                    clearSpeakingState()
                }
            }
            override fun onError(utteranceId: String?, errorCode: Int) {
                if (utteranceId == null || utteranceId == activeUtteranceId) {
                    clearSpeakingState()
                }
            }
            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                if (utteranceId == null || utteranceId == activeUtteranceId) {
                    clearSpeakingState()
                }
            }
        })
        isInitialized = true
        pendingSpeak?.let { (id, text) ->
            pendingSpeak = null
            speakNow(id, text)
        }
    }

    fun toggleSpeak(messageId: Long, rawText: String) {
        if (_speakingMessageId.value == messageId) {
            stop()
            return
        }
        speak(messageId, rawText)
    }

    fun speak(messageId: Long, rawText: String) {
        val clean = sanitizeForSpeech(rawText)
        if (clean.isBlank()) return
        ensureEngine()
        if (!isInitialized) {
            if (!_isAvailable.value) {
                clearSpeakingState()
                return
            }
            pendingSpeak = messageId to clean
            activeUtteranceId = "remanso_$messageId"
            _speakingMessageId.value = messageId
            onSpeakingStateChanged(true)
            return
        }
        speakNow(messageId, clean)
    }

    private fun speakNow(messageId: Long, cleanText: String) {
        val engine = tts ?: return
        requestSpeechFocus()
        val uttId = "remanso_$messageId"
        activeUtteranceId = uttId
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, uttId)
        }
        _speakingMessageId.value = messageId
        onSpeakingStateChanged(true)
        val result = engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, uttId)
        if (result == TextToSpeech.ERROR) {
            clearSpeakingState()
        }
    }

    fun stop() {
        pendingSpeak = null
        activeUtteranceId = null
        tts?.stop()
        clearSpeakingState()
    }

    fun shutdown() {
        pendingSpeak = null
        activeUtteranceId = null
        tts?.stop()
        tts?.shutdown()
        tts = null
        isInitialized = false
        clearSpeakingState()
    }

    private fun clearSpeakingState() {
        activeUtteranceId = null
        _speakingMessageId.value = null
        abandonSpeechFocus()
        onSpeakingStateChanged(false)
    }

    private fun requestSpeechFocus() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .build()
                focusRequest = req
                audioManager.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                audioManager.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            }
        } catch (_: Exception) {
        }
    }

    private fun abandonSpeechFocus() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
                focusRequest = null
            } else {
                @Suppress("DEPRECATION")
                audioManager.abandonAudioFocus(null)
            }
        } catch (_: Exception) {
        }
    }

    private fun pickBestSpanishLocale(engine: TextToSpeech): Locale {
        val candidates = listOf(
            Locale.forLanguageTag("es-MX"),
            Locale.forLanguageTag("es-US"),
            Locale.forLanguageTag("es-ES"),
            Locale.forLanguageTag("es")
        )
        for (loc in candidates) {
            val status = engine.isLanguageAvailable(loc)
            if (status >= TextToSpeech.LANG_AVAILABLE) return loc
        }
        return Locale.forLanguageTag("es")
    }

    private fun pickWarmSpanishVoice(engine: TextToSpeech, target: Locale) = try {
        val voices = engine.voices?.filter { it.locale.language == "es" }.orEmpty()
        voices.sortedWith(
            compareByDescending<android.speech.tts.Voice> { it.locale.country == target.country }
                .thenByDescending { it.quality }
                .thenByDescending { !it.isNetworkConnectionRequired }
        ).firstOrNull()
    } catch (_: Exception) {
        null
    }

    private fun sanitizeForSpeech(raw: String): String = raw
        // Unwrap markdown links [Label](url) -> Label before stripping URLs
        .replace(Regex("\\[([^\\]]+)]\\([^)]*\\)"), "$1")
        // Strip full and bare URLs so TTS never reads raw links aloud
        .replace(Regex("https?://\\S+"), "")
        .replace(Regex("\\b(?:music\\.)?youtube\\.com/\\S*"), "")
        .replace(Regex("\\bwww\\.\\S+"), "")
        // Drop orphan labels like "— escucha aquí:" left dangling after URL removal
        .replace(Regex("(?i)(?:[—–-]\\s*)?(?:escucha(?:lo|la)?\\s+aqu[ií]|aqu[ií]|enlace|link)\\s*:\\s*(?=([.!?\\n]|$))"), "")
        // Remove list bullets and markdown tokens
        .replace(Regex("(?m)^\\s*[-•*]\\s+"), "")
        .replace(Regex("[*_`#]+"), "")
        // Strip emojis / pictographs / variation selectors so speech stays warm & natural
        .replace(Regex("[\\p{So}\\p{Cs}\\p{Cf}\\uFE0F\\u200D]+"), "")
        .replace("→", ", ")
        .replace("·", ", ")
        .replace(Regex("\\n{2,}"), ". ")
        .replace("\n", ". ")
        .replace(Regex("\\s+([.,!?;:])"), "$1")
        .replace(Regex("\\s+"), " ")
        .replace(Regex("[—–-]\\s*$"), "")
        .trim()
}
