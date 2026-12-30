package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.GeminiCompanion
import com.example.audio.AdaptiveSoundMode
import com.example.audio.AmbientAudioEngine
import com.example.audio.AudioCacheManager
import com.example.audio.AudioCacheState
import com.example.audio.AudioUiState
import com.example.audio.NoiseBedType
import com.example.audio.NoiseBedUiState
import com.example.audio.SleepTimerHelper
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CreamText
import com.example.ui.theme.DimMistText
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.MidnightSurfaceHigh
import com.example.ui.theme.MistText
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SagePrimary
import com.example.ui.theme.WarmCare

/**
 * Unified, clutter-free audio studio combining:
 * - Smart adaptive legal internet streams (curated HTTPS stations + background Radio Browser API)
 * - Automatic offline-only fallback to bundled Gymnopédie No. 1 when there is no internet or streams fail
 * - User local audio files
 * - Real-time offline regulating noise layers (rain & brown noise)
 * - Local feedback loop ("Me calma" / "Siguiente" / "Evitar")
 * - Collapsible YouTube Music commercial-song finder
 */
@Composable
fun AdaptiveAudioStudio(
    audioState: AudioUiState,
    noiseBedState: NoiseBedUiState,
    audioCacheState: AudioCacheState = AudioCacheState(),
    autoAtmosphereEnabled: Boolean = true,
    onToggleAutoAtmosphere: (Boolean) -> Unit = {},
    selectedSoundMode: AdaptiveSoundMode,
    isDiscoveringAudio: Boolean,
    likedUrls: Set<String>,
    aiMusicSuggestions: List<GeminiCompanion.MusicSuggestion>,
    isLoadingMusicAi: Boolean,
    onSelectSoundMode: (AdaptiveSoundMode) -> Unit,
    onPlayAdaptiveRadio: () -> Unit,
    onSkipNextTrack: () -> Unit,
    onLikeCurrentTrack: () -> Unit,
    onDislikeCurrentTrack: () -> Unit,
    onToggleCacheCurrentTrack: () -> Unit = {},
    onClearAudioCache: () -> Unit = {},
    onToggleNoiseBed: (NoiseBedType) -> Unit,
    onSetNoiseBedVolume: (Float) -> Unit,
    onPickAudio: () -> Unit,
    onToggleAudioPlayPause: () -> Unit,
    onSetAudioVolume: (Float) -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    onClearCustomAudio: () -> Unit,
    onRequestMusicSuggestions: (String) -> Unit
) {
    var showYtMusic by remember { mutableStateOf(aiMusicSuggestions.isNotEmpty()) }
    val isGymnopedie = audioState.customUri == AmbientAudioEngine.BUILTIN_GYMNOPEDIE_KEY
    val isLiked = audioState.customUri in likedUrls
    val isCached = audioCacheState.isCached(audioState.customUri)
    val isDownloading = audioCacheState.isDownloading(audioState.customUri)
    val canCacheCurrent = audioState.hasTrack && audioState.isAdaptiveStream && !isGymnopedie && !audioState.isOfflineFallback

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Primary playback hero row (clean, editorial, single focus)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                audioState.isPlaying -> AmberContainer
                                audioState.isBuffering || isDiscoveringAudio -> MidnightSurfaceHigh.copy(alpha = 0.72f)
                                else -> MidnightSurfaceHigh.copy(alpha = 0.48f)
                            }
                        )
                        .clickable(role = Role.Button) {
                            if (audioState.hasTrack) onToggleAudioPlayPause() else onPlayAdaptiveRadio()
                        }
                        .testTag("studio_play_pause_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    if (audioState.isBuffering || isDiscoveringAudio) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = AmberAccent
                        )
                    } else {
                        Icon(
                            imageVector = if (audioState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (audioState.isPlaying) "Pausar" else "Reproducir",
                            tint = if (audioState.hasTrack) AmberAccent else SagePrimary,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = when {
                            audioState.hasTrack -> audioState.customTitle
                            else -> "Pieza ideal para este momento"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = LoraFontFamily,
                            fontWeight = FontWeight.Medium
                        ),
                        color = CreamText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitleText = when {
                        audioState.isBuffering -> "Preparando pieza instrumental…"
                        isDiscoveringAudio && !audioState.isPlaying -> "Buscando más piezas…"
                        audioState.isOfflineFallback && audioState.isPlaying ->
                            "Respaldo local sin red · ${(audioState.volume * 100).toInt()}%"
                        audioState.hasTrack && audioState.isPlaying ->
                            listOf(
                                audioState.sourceLabel.ifBlank { "En curso" },
                                "${(audioState.volume * 100).toInt()}%"
                            ).joinToString(" · ")
                        audioState.hasTrack ->
                            audioState.sourceLabel.ifBlank { "En pausa" } + " · en pausa"
                        else -> "Piano y cuerdas sin anuncios ni locución"
                    }
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.labelSmall,
                        color = DimMistText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onSkipNextTrack,
                    modifier = Modifier.testTag("studio_skip_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Siguiente pieza",
                        tint = if (audioState.hasTrack) CreamText.copy(alpha = 0.88f) else MistText.copy(alpha = 0.7f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            if (audioState.pieceReason.isNotBlank()) {
                Text(
                    text = if (audioState.isOfflineFallback) {
                        "Respaldo automático: ${audioState.pieceReason}"
                    } else {
                        "Por qué ahora: ${audioState.pieceReason}"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = LoraFontFamily,
                        fontStyle = FontStyle.Italic,
                        lineHeight = 16.sp
                    ),
                    color = DimMistText
                )
            }

            if (audioState.hasTrack) {
                // Lightweight local feedback strip (learns what calms you & saves favorites offline)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (audioState.isOfflineFallback) {
                            FeedbackTextPill(
                                label = "Reintentar en línea",
                                icon = Icons.Rounded.Refresh,
                                highlighted = true,
                                modifier = Modifier.testTag("studio_retry_radio_btn"),
                                onClick = onPlayAdaptiveRadio
                            )
                        } else {
                            FeedbackTextPill(
                                label = if (isLiked) "Te calma" else "Me calma",
                                icon = Icons.Rounded.FavoriteBorder,
                                highlighted = isLiked,
                                modifier = Modifier.testTag("studio_like_btn"),
                                onClick = onLikeCurrentTrack
                            )
                            if (canCacheCurrent) {
                                FeedbackTextPill(
                                    label = when {
                                        isDownloading -> "Guardando…"
                                        isCached -> "Offline"
                                        else -> "Guardar"
                                    },
                                    icon = if (isCached) Icons.Rounded.CloudDone else Icons.Rounded.CloudDownload,
                                    highlighted = isCached,
                                    modifier = Modifier.testTag("studio_cache_btn"),
                                    onClick = onToggleCacheCurrentTrack
                                )
                            }
                            if (!isGymnopedie) {
                                FeedbackTextPill(
                                    label = "Evitar",
                                    icon = Icons.Rounded.Block,
                                    highlighted = false,
                                    modifier = Modifier.testTag("studio_dislike_btn"),
                                    onClick = onDislikeCurrentTrack
                                )
                            }
                        }
                    }
                    TextButton(
                        onClick = onClearCustomAudio,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Quitar", color = DimMistText, style = MaterialTheme.typography.labelSmall)
                    }
                }

                Slider(
                    value = audioState.volume,
                    onValueChange = onSetAudioVolume,
                    colors = SliderDefaults.colors(
                        thumbColor = AmberAccent,
                        activeTrackColor = SagePrimary.copy(alpha = 0.85f),
                        inactiveTrackColor = MistText.copy(alpha = 0.16f)
                    )
                )

            }

            if (audioState.hasTrack || noiseBedState.isActive) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (audioState.remainingSeconds > 0) {
                            val label = SleepTimerHelper.formatCountdown(audioState.remainingSeconds)
                            if (audioState.remainingSeconds <= SleepTimerHelper.FADE_WINDOW_SECONDS) {
                                "Atenuando · $label"
                            } else {
                                "Apagar · $label"
                            }
                        } else {
                            "Apagar en:"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (audioState.remainingSeconds > 0) AmberAccent else DimMistText,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    SleepTimerHelper.OPTIONS_MINUTES.forEach { mins ->
                        val label = when (mins) {
                            null -> "∞"
                            else -> "${mins}m"
                        }
                        val active = audioState.sleepTimerMinutes == mins
                        Column(
                            modifier = Modifier
                                .height(48.dp)
                                .semantics { selected = active }
                                .clickable(role = Role.Button) { onSetSleepTimer(mins) }
                                .padding(horizontal = 4.dp)
                                .testTag("sleep_timer_${mins ?: "off"}"),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) CreamText else DimMistText
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Box(
                                modifier = Modifier
                                    .width(if (active) 16.dp else 0.dp)
                                    .height(1.5.dp)
                                    .clip(CircleShape)
                                    .background(AmberAccent.copy(alpha = 0.85f))
                            )
                        }
                    }
                }
            }

            if (audioCacheState.cachedUrls.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Sin red: ${audioCacheState.cachedUrls.size} ${if (audioCacheState.cachedUrls.size == 1) "pieza" else "piezas"} · ${AudioCacheManager.formatBytes(audioCacheState.totalBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = DimMistText
                    )
                    TextButton(
                        onClick = onClearAudioCache,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("studio_clear_cache_btn")
                    ) {
                        Text("Limpiar", color = DimMistText, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            audioState.lastError?.let { err ->
                Text(err, style = MaterialTheme.typography.labelSmall, color = WarmCare)
            }
        }

        // Iso-principle mood selector (borderless underline tabs — zero wireframe chips)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Clima sonoro",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = CreamText.copy(alpha = 0.92f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                AdaptiveSoundMode.entries.forEach { mode ->
                    val active = selectedSoundMode == mode
                    Column(
                        modifier = Modifier
                            .height(48.dp)
                            .semantics { selected = active }
                            .clickable(role = Role.Tab) { onSelectSoundMode(mode) }
                            .testTag("sound_mode_${mode.key}"),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = if (active) LoraFontFamily else MaterialTheme.typography.labelMedium.fontFamily,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (active) CreamText else DimMistText,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .width(if (active) 20.dp else 0.dp)
                                .height(1.6.dp)
                                .clip(CircleShape)
                                .background(AmberAccent.copy(alpha = 0.85f))
                        )
                    }
                }
            }
            Text(
                text = selectedSoundMode.isoNote,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = LoraFontFamily,
                    fontStyle = FontStyle.Italic,
                    lineHeight = 16.sp
                ),
                color = DimMistText
            )
        }

        // 100% offline regulating sound bed mixer
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Capa reguladora sin internet",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = CreamText.copy(alpha = 0.92f)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NoiseToggleTile(
                    label = "Lluvia suave",
                    icon = Icons.Rounded.WaterDrop,
                    active = noiseBedState.type == NoiseBedType.RAIN,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("noise_rain_btn"),
                    onClick = { onToggleNoiseBed(NoiseBedType.RAIN) }
                )
                NoiseToggleTile(
                    label = "Ruido marrón",
                    icon = Icons.Rounded.Grain,
                    active = noiseBedState.type == NoiseBedType.BROWN,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("noise_brown_btn"),
                    onClick = { onToggleNoiseBed(NoiseBedType.BROWN) }
                )
            }
            AnimatedVisibility(visible = noiseBedState.isActive) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Mezcla",
                        style = MaterialTheme.typography.labelSmall,
                        color = DimMistText
                    )
                    Slider(
                        value = noiseBedState.volume,
                        onValueChange = onSetNoiseBedVolume,
                        valueRange = 0.05f..0.80f,
                        colors = SliderDefaults.colors(
                            thumbColor = SagePrimary,
                            activeTrackColor = SagePrimary.copy(alpha = 0.78f),
                            inactiveTrackColor = MistText.copy(alpha = 0.14f)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clickable(role = Role.Switch) { onToggleAutoAtmosphere(!autoAtmosphereEnabled) }
                    .testTag("toggle_auto_atmosphere"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ambiente sutil automático",
                        style = MaterialTheme.typography.labelMedium,
                        color = CreamText.copy(alpha = 0.90f)
                    )
                    Text(
                        text = "Acompaña en volumen muy bajo según tu estado o la noche",
                        style = MaterialTheme.typography.labelSmall,
                        color = DimMistText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                androidx.compose.material3.Switch(
                    checked = autoAtmosphereEnabled,
                    onCheckedChange = onToggleAutoAtmosphere
                )
            }
        }

        // Clean single-row source switcher (main play/skip controls already manage instrumental streaming above)
        Column(modifier = Modifier.fillMaxWidth()) {
            EditorialActionRow(
                label = "Audio de tu teléfono",
                detail = if (!audioState.isAdaptiveStream && !isGymnopedie && audioState.hasTrack) "Cargado" else "Elegir archivo",
                icon = Icons.Rounded.FolderOpen,
                accent = MistText,
                showBottomRule = false,
                modifier = Modifier.testTag("panel_pick_audio_btn"),
                onClick = onPickAudio
            )
        }

        // Collapsible commercial search section (keeps Refuge calm and uncluttered by default)
        EditorialRule(alpha = 0.10f)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clickable(role = Role.Button) { showYtMusic = !showYtMusic }
                    .testTag("toggle_yt_music_finder"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Canciones exactas en YouTube Music",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = LoraFontFamily),
                        color = CreamText
                    )
                    Text(
                        text = "Recomendaciones comerciales según tu momento",
                        style = MaterialTheme.typography.labelSmall,
                        color = DimMistText
                    )
                }
                Icon(
                    imageVector = if (showYtMusic) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (showYtMusic) "Ocultar buscador" else "Mostrar buscador",
                    tint = MistText.copy(alpha = 0.72f),
                    modifier = Modifier.size(20.dp)
                )
            }
            AnimatedVisibility(
                visible = showYtMusic,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                PersonalMusicCard(
                    aiSuggestions = aiMusicSuggestions,
                    isLoadingSuggestions = isLoadingMusicAi,
                    onRequestSuggestions = onRequestMusicSuggestions
                )
            }
        }
    }
}

@Composable
private fun NoiseToggleTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (active) Brush.horizontalGradient(listOf(SageContainer.copy(alpha = 0.72f), MidnightSurfaceHigh.copy(alpha = 0.28f)))
                else Brush.horizontalGradient(listOf(MidnightSurfaceHigh.copy(alpha = 0.26f), MidnightSurfaceHigh.copy(alpha = 0.14f)))
            )
            .semantics { selected = active }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) SagePrimary else DimMistText,
            modifier = Modifier.size(17.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (active) CreamText else MistText.copy(alpha = 0.80f),
            maxLines = 1
        )
    }
}

@Composable
private fun FeedbackTextPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (highlighted) AmberAccent else MistText.copy(alpha = 0.74f),
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (highlighted) AmberAccent else MistText.copy(alpha = 0.80f)
        )
    }
}
