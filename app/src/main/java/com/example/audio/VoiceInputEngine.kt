package com.example.audio

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class VoiceInputState(
    val isListening: Boolean = false,
    val partialText: String = "",
    val rmsLevel: Float = 0f,
    val errorMessage: String? = null
)

/**
 * In-app calm Spanish speech-to-text engine built on Android SpeechRecognizer.
 * Eliminates the jarring full-screen system popup so speaking feels like part of
 * the sanctuary, exposes live partial transcription and smooth RMS level for
 * breathing visual feedback, and reports clean Spanish error states.
 */
class VoiceInputEngine(
    private val context: Context,
    private val onListeningChanged: (Boolean) -> Unit = {},
    private val onFinalTranscript: (String) -> Unit
) {
    private val appContext = context.applicationContext
    private var recognizer: SpeechRecognizer? = null

    private val _state = MutableStateFlow(VoiceInputState())
    val state: StateFlow<VoiceInputState> = _state.asStateFlow()

    val isAvailable: Boolean
        get() = try {
            SpeechRecognizer.isRecognitionAvailable(appContext)
        } catch (_: Exception) {
            false
        }

    fun startListening(): Boolean {
        if (!isAvailable) {
            _state.value = VoiceInputState(
                isListening = false,
                errorMessage = "El dictado integrado no está disponible en este teléfono."
            )
            return false
        }
        stopQuietly()
        val instance = try {
            SpeechRecognizer.createSpeechRecognizer(appContext)
        } catch (_: Exception) {
            _state.value = VoiceInputState(errorMessage = "No se pudo abrir el micrófono ahora.")
            return false
        }
        recognizer = instance
        instance.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _state.value = VoiceInputState(isListening = true, partialText = "", rmsLevel = 0.08f)
                onListeningChanged(true)
            }

            override fun onBeginningOfSpeech() {
                _state.value = _state.value.copy(isListening = true, errorMessage = null)
            }

            override fun onRmsChanged(rmsdB: Float) {
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                _state.value = _state.value.copy(rmsLevel = normalized)
            }

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                _state.value = _state.value.copy(rmsLevel = 0.05f)
            }

            override fun onError(error: Int) {
                val currentPartial = _state.value.partialText.trim()
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                        if (currentPartial.isNotEmpty()) {
                            finishWithTranscript(currentPartial)
                            return
                        }
                        "No alcancé a escucharte. Toca el micrófono cuando quieras intentar."
                    }
                    SpeechRecognizer.ERROR_AUDIO -> "No se pudo captar audio del micrófono."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Necesito permiso de micrófono para escucharte."
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Sin red para transcribir ahora. Puedes escribir tu nota."
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "El micrófono está ocupado un instante."
                    SpeechRecognizer.ERROR_CLIENT -> null
                    else -> "No se pudo completar el dictado esta vez."
                }
                destroyRecognizer()
                _state.value = VoiceInputState(isListening = false, partialText = "", rmsLevel = 0f, errorMessage = msg)
                onListeningChanged(false)
            }

            override fun onResults(results: Bundle?) {
                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                    .ifBlank { _state.value.partialText.trim() }
                if (spoken.isNotEmpty()) {
                    finishWithTranscript(spoken)
                } else {
                    destroyRecognizer()
                    _state.value = VoiceInputState(isListening = false)
                    onListeningChanged(false)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotEmpty()) {
                    _state.value = _state.value.copy(partialText = partial, errorMessage = null)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val lang = pickSpanishTag()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, lang)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1600L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1300L)
        }
        return try {
            instance.startListening(intent)
            _state.value = VoiceInputState(isListening = true, rmsLevel = 0.08f)
            onListeningChanged(true)
            true
        } catch (_: Exception) {
            destroyRecognizer()
            _state.value = VoiceInputState(errorMessage = "No se pudo iniciar el dictado en este momento.")
            onListeningChanged(false)
            false
        }
    }

    fun stopAndSubmit() {
        val rec = recognizer
        if (rec == null) {
            val partial = _state.value.partialText.trim()
            if (partial.isNotEmpty()) finishWithTranscript(partial)
            return
        }
        try {
            rec.stopListening()
        } catch (_: Exception) {
            val partial = _state.value.partialText.trim()
            if (partial.isNotEmpty()) finishWithTranscript(partial) else cancel()
        }
    }

    fun cancel() {
        stopQuietly()
        _state.value = VoiceInputState(isListening = false, partialText = "", rmsLevel = 0f, errorMessage = null)
        onListeningChanged(false)
    }

    fun clearError() {
        if (_state.value.errorMessage != null) {
            _state.value = _state.value.copy(errorMessage = null)
        }
    }

    fun shutdown() {
        stopQuietly()
        _state.value = VoiceInputState()
    }

    private fun finishWithTranscript(text: String) {
        destroyRecognizer()
        _state.value = VoiceInputState(isListening = false, partialText = "", rmsLevel = 0f, errorMessage = null)
        onListeningChanged(false)
        onFinalTranscript(text)
    }

    private fun stopQuietly() {
        try { recognizer?.cancel() } catch (_: Exception) {}
        destroyRecognizer()
    }

    private fun destroyRecognizer() {
        try { recognizer?.destroy() } catch (_: Exception) {}
        recognizer = null
    }

    private fun pickSpanishTag(): String {
        val loc = Locale.getDefault()
        return if (loc.language.equals("es", ignoreCase = true)) {
            loc.toLanguageTag()
        } else {
            "es-MX"
        }
    }
}
