package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class NoiseBedType(val key: String, val label: String) {
    OFF("off", "Apagado"),
    RAIN("rain", "Lluvia suave"),
    BROWN("brown", "Ruido marrón")
}

data class NoiseBedUiState(
    val type: NoiseBedType = NoiseBedType.OFF,
    val volume: Float = 0.28f
) {
    val isActive: Boolean get() = type != NoiseBedType.OFF
}

/**
 * 100% offline real-time regulating sound bed synthesizer (pink rain & warm Brownian noise)
 * using AudioTrack MODE_STREAM at 22.05 kHz mono — zero bundled audio bloat, mixes cleanly
 * alongside Gymnopédie No. 1 or live internet streams, and ducks softly when TTS speaks.
 */
class NoiseBedEngine {
    private val sampleRate = 22_050
    private val bufferSamples = 2_048
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var renderJob: Job? = null
    private var audioTrack: AudioTrack? = null
    @Volatile private var currentVolume = 0.28f
    @Volatile private var currentType = NoiseBedType.OFF
    @Volatile private var ducked = false
    @Volatile private var sleepFadeScale = 1f

    private val _state = MutableStateFlow(NoiseBedUiState())
    val state: StateFlow<NoiseBedUiState> = _state.asStateFlow()

    fun setExternalDuck(isDucked: Boolean) {
        ducked = isDucked
    }

    fun setSleepFadeScale(scale: Float) {
        sleepFadeScale = scale.coerceIn(0f, 1f)
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0.02f, 0.85f)
        currentVolume = clamped
        _state.value = _state.value.copy(volume = clamped)
    }

    fun toggle(type: NoiseBedType) {
        val next = if (_state.value.type == type) NoiseBedType.OFF else type
        setType(next)
    }

    fun setType(type: NoiseBedType) {
        currentType = type
        _state.value = _state.value.copy(type = type)
        if (type == NoiseBedType.OFF) {
            stop()
        } else if (renderJob == null || renderJob?.isActive != true) {
            startLoop()
        }
    }

    private fun startLoop() {
        stopTrackOnly()
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(bufferSamples * 2)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Exception) {
            return
        }
        audioTrack = track
        renderJob = scope.launch {
            val pcm = ShortArray(bufferSamples)
            var brown = 0.0
            var b0 = 0.0; var b1 = 0.0; var b2 = 0.0; var b3 = 0.0; var b4 = 0.0; var b5 = 0.0; var b6 = 0.0
            var phase = 0.0
            var smoothGain = 0.0
            try {
                track.play()
                while (isActive && currentType != NoiseBedType.OFF) {
                    val activeType = currentType
                    val targetGain = currentVolume * sleepFadeScale * if (ducked) 0.25f else 1.0f
                    for (i in pcm.indices) {
                        // Gentle smoothing prevents clicks when changing volume/type/duck
                        smoothGain += (targetGain - smoothGain) * 0.002
                        val white = Random.nextDouble(-1.0, 1.0)
                        val sample = when (activeType) {
                            NoiseBedType.BROWN -> {
                                brown = (brown + 0.022 * white) / 1.022
                                (brown * 2.8).coerceIn(-1.0, 1.0)
                            }
                            NoiseBedType.RAIN -> {
                                // Paul Kellet pink noise filter + soft breathing gust modulation
                                b0 = 0.99886 * b0 + white * 0.0555179
                                b1 = 0.99332 * b1 + white * 0.0750759
                                b2 = 0.96900 * b2 + white * 0.1538520
                                b3 = 0.86650 * b3 + white * 0.3104856
                                b4 = 0.55000 * b4 + white * 0.5329522
                                b5 = -0.7616 * b5 - white * 0.0168980
                                val pink = (b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362) * 0.055
                                b6 = white * 0.115926
                                phase += (2.0 * PI) / (sampleRate * 9.5)
                                val gust = 0.78 + 0.22 * sin(phase)
                                (pink * gust).coerceIn(-1.0, 1.0)
                            }
                            NoiseBedType.OFF -> 0.0
                        }
                        pcm[i] = (sample * smoothGain * 14_000.0).toInt().coerceIn(-32767, 32767).toShort()
                    }
                    track.write(pcm, 0, pcm.size)
                }
            } catch (_: Exception) {
            } finally {
                try { track.stop() } catch (_: Exception) {}
                try { track.release() } catch (_: Exception) {}
                if (audioTrack === track) audioTrack = null
            }
        }
    }

    fun stop() {
        currentType = NoiseBedType.OFF
        _state.value = _state.value.copy(type = NoiseBedType.OFF)
        renderJob?.cancel()
        renderJob = null
        stopTrackOnly()
    }

    private fun stopTrackOnly() {
        try { audioTrack?.pause() } catch (_: Exception) {}
        try { audioTrack?.flush() } catch (_: Exception) {}
        try { audioTrack?.release() } catch (_: Exception) {}
        audioTrack = null
    }
}
