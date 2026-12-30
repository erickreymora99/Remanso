package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.audio.AudioUiState
import com.example.audio.NoiseBedUiState
import com.example.audio.VoiceInputState
import com.example.data.ChatMessage
import com.example.data.DailyEntry
import com.example.data.MicroGoal
import com.example.data.MoodQuadrant
import com.example.data.PublicDomainQuote
import com.example.data.RemansoSettings
import com.example.domain.CalibrationSignal
import com.example.domain.ContextualWhisper
import com.example.domain.ThinkingMapDelta
import com.example.ui.components.CircadianHorizonArc
import com.example.ui.components.ContextualWhisperRail
import com.example.ui.components.DiscreetMenuGlyph
import com.example.ui.components.PenumbraMoonGlyph
import com.example.ui.components.RemansoHaptics
import com.example.ui.components.ResonanceWaveGlyph
import com.example.ui.components.SanctuaryEditorialBanner
import com.example.ui.components.SendArrowGlyph
import com.example.ui.components.SighArcsGlyph
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CreamText
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.MidnightGlass
import com.example.ui.theme.MidnightGlassStrong
import com.example.ui.theme.MidnightSurfaceHigh
import com.example.ui.theme.MistText
import com.example.ui.theme.RemansoTokens
import com.example.ui.theme.RimDawn
import com.example.ui.theme.RimDusk
import com.example.ui.theme.RimLateNight
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SagePrimary
import com.example.ui.theme.SubtleOutline
import com.example.viewmodel.ChatStreamState
import kotlinx.coroutines.CancellationException
import java.util.Calendar

/**
 * Editorial acoustic-chamber sanctuary screen:
 * - Bespoke monoline top chrome + subtle 24h circadian horizon arc
 * - Hand-painted refuge masthead with public-domain epigraph
 * - Tactile 2x2 watercolor mood compass (collapses to a quiet horizon chip once tapped)
 * - Model prose rendered directly on the canvas in Lora serif with a whisper-thin vertical hairline (no boxy AI bubbles!)
 * - Floating matte pill composer with slender upward send arrow
 */
@Composable
fun SanctuaryScreen(
    messages: List<ChatMessage>,
    streamState: ChatStreamState,
    todayEntry: DailyEntry?,
    activeGoal: MicroGoal?,
    quote: PublicDomainQuote?,
    settings: RemansoSettings,
    audioState: AudioUiState,
    noiseBedState: NoiseBedUiState = NoiseBedUiState(),
    whispers: List<ContextualWhisper> = emptyList(),
    onWhisperAction: (ContextualWhisper) -> Unit = {},
    onSendMessage: (String) -> Unit,
    onRetryOffline: (ChatMessage) -> Unit = {},
    onLogQuadrant: (MoodQuadrant) -> Unit,
    onOpenSigh: () -> Unit,
    onToggleAudio: () -> Unit,
    onSkipNextTrack: () -> Unit = {},
    onOpenDiscreetPanel: (String?) -> Unit,
    onSaveCircadian: (String, Boolean, String, Float?) -> Unit,
    onSaveThought: (String, String, String, String, String) -> Unit,
    onToggleGoalDone: (MicroGoal) -> Unit,
    onShrinkGoal: (MicroGoal) -> Unit,
    onStartScreening: (String) -> Unit,
    onSaveAnchor: (String) -> Unit = {},
    eligibleDeepenMessageId: Long? = null,
    onDeepenReply: () -> Unit = {},
    showDaytimeMedicalNote: Boolean = false,
    onAcceptMedicalNote: () -> Unit = {},
    onDismissMedicalNote: () -> Unit = {},
    hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
    speakingMessageId: Long? = null,
    onToggleSpeak: (ChatMessage) -> Unit = {},
    voiceInputState: VoiceInputState = VoiceInputState(),
    autoStartVoice: Boolean = false,
    onConsumeAutoStartVoice: () -> Unit = {},
    onStartVoiceListening: () -> Boolean = { false },
    onStopVoiceListening: (Boolean) -> Unit = {},
    onClearVoiceError: () -> Unit = {},
    onSendVoiceMessage: (String) -> Unit = { onSendMessage(it) },
    onStartNewConversation: () -> Unit = {},
    calibratableMessageId: Long? = null,
    onCalibrateReply: (ChatMessage, CalibrationSignal) -> Unit = { _, _ -> },
    pendingThinkingDelta: ThinkingMapDelta? = null,
    onAcceptThinkingDelta: () -> Unit = {},
    onDismissThinkingDelta: () -> Unit = {}
) {
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }
    var penumbraActive by remember { mutableStateOf(false) }
    var penumbraBackProgress by remember { mutableStateOf(0f) }
    var showQuadrants by remember(todayEntry?.moodQuadrant) {
        mutableStateOf(todayEntry?.moodQuadrant.isNullOrBlank())
    }
    val listState = rememberLazyListState()
    val isBusy = streamState is ChatStreamState.Thinking || streamState is ChatStreamState.Streaming
    val isLightPalette = com.example.ui.theme.RemansoPaletteState.isLight
    val inkColor = remember(hourOfDay, isLightPalette) { RemansoTokens.circadianInkColor(hourOfDay, isLightPalette) }
    val proseLineHeight = remember(hourOfDay) { RemansoTokens.circadianLineHeightSp(hourOfDay).sp }
    val lastChatMsgId = remember(messages) { messages.lastOrNull { it.role != "divider" }?.id }

    val voiceFallbackLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrEmpty()) {
                val combined = if (draft.isBlank()) spoken else "$draft $spoken"
                draft = ""
                onSendVoiceMessage(combined)
            }
        }
    }

    val launchVoiceFallback = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Habla sin prisa…")
        }
        try {
            voiceFallbackLauncher.launch(intent)
        } catch (_: Exception) {
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (!onStartVoiceListening()) {
                launchVoiceFallback()
            }
        } else {
            launchVoiceFallback()
        }
    }

    LaunchedEffect(autoStartVoice) {
        if (autoStartVoice) {
            onConsumeAutoStartVoice()
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                if (!onStartVoiceListening()) launchVoiceFallback()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    PredictiveBackHandler(enabled = penumbraActive || voiceInputState.isListening) { progress ->
        try {
            progress.collect { event ->
                if (penumbraActive && !voiceInputState.isListening) {
                    penumbraBackProgress = event.progress.coerceIn(0f, 1f)
                }
            }
            if (voiceInputState.isListening) {
                onStopVoiceListening(false)
            } else {
                RemansoHaptics.penumbraToggle(context, settings.hapticBreathing)
                penumbraActive = false
            }
            penumbraBackProgress = 0f
        } catch (_: CancellationException) {
            penumbraBackProgress = 0f
        }
    }

    val streamPhase = when (streamState) {
        ChatStreamState.Idle -> 0
        is ChatStreamState.Thinking -> 1
        is ChatStreamState.Streaming -> 2
        is ChatStreamState.Notice -> 3
    }
    LaunchedEffect(messages.size, streamPhase) {
        val total = 1 + messages.size + if (streamPhase == 0) 0 else 1
        if (messages.size > 1 || streamPhase != 0) {
            listState.animateScrollToItem(total - 1)
        }
    }
    val streamingBucket = if (streamState is ChatStreamState.Streaming) streamState.text.length / 180 else -1
    LaunchedEffect(streamingBucket) {
        if (streamingBucket > 0) {
            val total = 1 + messages.size + 1
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            if (lastVisible >= total - 2) {
                listState.scrollToItem(total - 1)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = RemansoTokens.Size.maxContentWidth)
        ) {
            // Minimalist editorial masthead bar with custom monoline chamber glyphs
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 22.dp, end = 12.dp, top = 12.dp, bottom = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 0.2.sp),
                            color = CreamText
                        )
                        CircadianHorizonArc(
                            hourOfDay = hourOfDay,
                            modifier = Modifier
                                .padding(top = 2.dp, end = 24.dp)
                                .widthIn(max = 148.dp)
                        )
                    }

                    val motionEnabled = !settings.batterySaver && settings.ambientMotionEnabled
                    val penumbraCd = stringResource(R.string.cd_penumbra_mode)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                RemansoHaptics.penumbraToggle(context, settings.hapticBreathing)
                                penumbraActive = true
                            },
                            modifier = Modifier.testTag("top_penumbra_btn")
                        ) {
                            PenumbraMoonGlyph(
                                color = MistText.copy(alpha = 0.84f),
                                accent = AmberAccent,
                                modifier = Modifier.semantics {
                                    contentDescription = penumbraCd
                                }
                            )
                        }
                        IconButton(
                            onClick = onToggleAudio,
                            modifier = Modifier.testTag("top_audio_btn")
                        ) {
                            ResonanceWaveGlyph(
                                color = if (audioState.isPlaying || audioState.isBuffering) AmberAccent else MistText.copy(alpha = 0.85f),
                                isActive = audioState.isPlaying || audioState.isBuffering,
                                animateMotion = motionEnabled,
                                modifier = Modifier.semantics {
                                    contentDescription = if (audioState.isPlaying || audioState.isBuffering) {
                                        "Pausar sonido ambiente"
                                    } else {
                                        "Reproducir sonido ambiente"
                                    }
                                }
                            )
                        }
                        IconButton(
                            onClick = onOpenSigh,
                            modifier = Modifier.testTag("top_sigh_btn")
                        ) {
                            SighArcsGlyph(
                                color = SagePrimary,
                                animateBreath = motionEnabled,
                                modifier = Modifier.semantics {
                                    contentDescription = "Abrir respiración guiada"
                                }
                            )
                        }
                        IconButton(
                            onClick = { onOpenDiscreetPanel(null) },
                            modifier = Modifier.testTag("top_discreet_panel_btn")
                        ) {
                            DiscreetMenuGlyph(
                                color = CreamText.copy(alpha = 0.88f),
                                accent = AmberAccent,
                                modifier = Modifier.semantics {
                                    contentDescription = "Abrir panel de Remanso"
                                }
                            )
                        }
                    }
                }
            }
            val topScrolled by remember {
                derivedStateOf {
                    listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8
                }
            }
            val topRuleAlpha by animateFloatAsState(
                targetValue = if (topScrolled) 0.34f else 0f,
                animationSpec = tween(durationMillis = 260),
                label = "top_rule_alpha"
            )
            EditorialRule(alpha = topRuleAlpha)

            // Whisper-quiet live audio strip (visible ONLY while playing/buffering or noise bed active)
            val showAudioStrip = audioState.isPlaying || audioState.isBuffering || noiseBedState.isActive
            AnimatedVisibility(
                visible = showAudioStrip,
                enter = fadeIn(tween(220)) + expandVertically(),
                exit = fadeOut(tween(180)) + shrinkVertically()
            ) {
                val choosingLabel = stringResource(R.string.strip_choosing_track)
                val fallbackLabel = stringResource(R.string.strip_offline_fallback)
                val stripLabel = buildList {
                    when {
                        audioState.isBuffering -> add(choosingLabel)
                        audioState.isPlaying && audioState.isOfflineFallback -> add(fallbackLabel)
                        audioState.isPlaying && audioState.customTitle.isNotBlank() -> add(audioState.customTitle)
                    }
                    if (noiseBedState.isActive) add(noiseBedState.type.label)
                }.joinToString(" · ")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    AmberAccent.copy(alpha = 0.08f),
                                    MidnightSurfaceHigh.copy(alpha = 0.04f)
                                )
                            )
                        )
                        .clickable(role = Role.Button) { onOpenDiscreetPanel("audio") }
                        .padding(start = 22.dp, end = 6.dp)
                        .height(48.dp)
                        .testTag("now_playing_strip"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = AmberAccent.copy(alpha = 0.86f),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = stripLabel.ifBlank { "Ambiente activo" },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = LoraFontFamily),
                        color = CreamText.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onSkipNextTrack,
                        modifier = Modifier.testTag("now_playing_skip_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Siguiente pieza",
                            tint = MistText.copy(alpha = 0.82f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Editorial stream with hand-painted refuge banner + tactile mood compass + open-canvas prose
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Header visual showcase: blended gouache refuge painting + compact tactile mood compass
                item(key = "editorial_masthead") {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        if (messages.size <= 3) {
                            SanctuaryEditorialBanner(
                                quote = quote,
                                cue = settings.lastWidgetCue,
                                batterySaver = settings.batterySaver,
                                hourOfDay = hourOfDay
                            )
                        }

                        val activeQuadrant = MoodQuadrant.fromKey(todayEntry?.moodQuadrant.orEmpty())
                        AnimatedVisibility(
                            visible = showQuadrants,
                            enter = fadeIn(RemansoTokens.calmSpring()) + expandVertically(RemansoTokens.calmSpring()),
                            exit = fadeOut(tween(260)) + shrinkVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow))
                        ) {
                            TactileMoodCompass(
                                activeQuadrant = activeQuadrant,
                                onSelect = {
                                    RemansoHaptics.compassTick(context, settings.hapticBreathing)
                                    onLogQuadrant(it)
                                    showQuadrants = false
                                }
                            )
                        }

                        if ((!showQuadrants && activeQuadrant != null) || messages.size > 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (!showQuadrants && activeQuadrant != null) {
                                    Row(
                                        modifier = Modifier
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable(role = Role.Button) { showQuadrants = true }
                                            .padding(horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.5.dp)
                                                .clip(CircleShape)
                                                .background(quadrantAccent(activeQuadrant))
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Hoy: ${activeQuadrant.label}  ·  ajustar",
                                            style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                                            color = MistText.copy(alpha = 0.86f)
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.width(1.dp))
                                }

                                if (messages.size > 2 && !isBusy) {
                                    Row(
                                        modifier = Modifier
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable(role = Role.Button) { onStartNewConversation() }
                                            .padding(horizontal = 10.dp)
                                            .testTag("new_conversation_btn"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AddComment,
                                            contentDescription = "Empezar nueva conversación",
                                            tint = AmberAccent.copy(alpha = 0.80f),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Nueva charla",
                                            style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                                            color = AmberAccent.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    if (msg.role == "divider") {
                        ConversationDividerRow(label = msg.text)
                    } else {
                        EditorialMessageEntry(
                            message = msg,
                            todayEntry = todayEntry,
                            activeGoal = activeGoal,
                            settings = settings,
                            inkColor = inkColor,
                            proseLineHeight = proseLineHeight,
                            onOpenSigh = onOpenSigh,
                            onSaveCircadian = onSaveCircadian,
                            onSaveThought = onSaveThought,
                            onToggleGoalDone = onToggleGoalDone,
                            onShrinkGoal = onShrinkGoal,
                            onOpenMusicPanel = { onOpenDiscreetPanel("music") },
                            onStartScreening = onStartScreening,
                            onRetryOffline = onRetryOffline,
                            onSaveAnchor = {
                                RemansoHaptics.anchorSaved(context, settings.hapticBreathing)
                                onSaveAnchor(it)
                            },
                            showDeepenAction = !isBusy && msg.id == eligibleDeepenMessageId,
                            onDeepenReply = onDeepenReply,
                            isOrphanUserMessage = !isBusy && msg.role == "user" && msg.id == lastChatMsgId,
                            isSpeaking = speakingMessageId == msg.id,
                            onToggleSpeak = { onToggleSpeak(msg) },
                            showCalibrationChips = !isBusy && msg.id == calibratableMessageId,
                            onCalibrate = { signal -> onCalibrateReply(msg, signal) }
                        )
                    }
                }

                when (streamState) {
                    is ChatStreamState.Thinking -> item(key = "stream_thinking") {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BreathingPresenceDot()
                            Text(
                                text = streamState.label,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = LoraFontFamily,
                                    fontStyle = FontStyle.Italic
                                ),
                                color = MistText.copy(alpha = 0.88f)
                            )
                        }
                    }

                    is ChatStreamState.Streaming -> item(key = "stream_partial") {
                        EditorialModelProse(
                            text = streamState.text,
                            savedOffline = false,
                            inkColor = inkColor,
                            proseLineHeight = proseLineHeight,
                            isStreaming = true
                        )
                    }

                    is ChatStreamState.Notice -> item(key = "stream_notice") {
                        Text(
                            text = streamState.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberAccent.copy(alpha = 0.92f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(AmberContainer.copy(alpha = 0.30f))
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }

                    ChatStreamState.Idle -> Unit
                }
            }

            // Show at most ONE calm contextual strip above the composer, prioritized cleanly
            if (!isBusy) {
                when {
                    showDaytimeMedicalNote -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 4.dp)
                                .height(IntrinsicSize.Min)
                                .clip(RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(MidnightGlass.copy(alpha = 0.68f), Color.Transparent)
                                    )
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .fillMaxHeight()
                                    .background(AmberAccent.copy(alpha = 0.72f))
                            )
                            Text(
                                text = "¿Anotar el episodio de anoche en tus notas médicas?",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = LoraFontFamily),
                                color = CreamText.copy(alpha = 0.90f),
                                modifier = Modifier.weight(1f).padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
                            )
                            TextButton(
                                onClick = onDismissMedicalNote,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("No", style = MaterialTheme.typography.labelSmall, color = MistText.copy(alpha = 0.70f))
                            }
                            TextButton(
                                onClick = onAcceptMedicalNote,
                                modifier = Modifier.height(48.dp).testTag("accept_nocturnal_note_btn")
                            ) {
                                Text("Guardar", style = MaterialTheme.typography.labelSmall, color = AmberAccent)
                            }
                        }
                    }

                    pendingThinkingDelta != null -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 4.dp)
                                .height(IntrinsicSize.Min)
                                .clip(RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(MidnightGlass.copy(alpha = 0.68f), Color.Transparent)
                                    )
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .fillMaxHeight()
                                    .background(SagePrimary.copy(alpha = 0.74f))
                            )
                            Text(
                                text = "¿Anoto esta idea? ${pendingThinkingDelta.summaryLine().take(72)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = LoraFontFamily),
                                color = CreamText.copy(alpha = 0.90f),
                                modifier = Modifier.weight(1f).padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
                            )
                            TextButton(
                                onClick = onDismissThinkingDelta,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("No", style = MaterialTheme.typography.labelSmall, color = MistText.copy(alpha = 0.72f))
                            }
                            TextButton(
                                onClick = onAcceptThinkingDelta,
                                modifier = Modifier.height(48.dp).testTag("accept_thinking_delta_btn")
                            ) {
                                Text("Guardar", style = MaterialTheme.typography.labelSmall, color = SagePrimary)
                            }
                        }
                    }

                    whispers.isNotEmpty() -> {
                        ContextualWhisperRail(
                            whispers = whispers,
                            onTrigger = onWhisperAction
                        )
                    }
                }
            }

            // Floating frosted pill composer (replaces heavy full-width toolbar)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .navigationBarsPadding()
            ) {
                val hourRim = when (hourOfDay) {
                    in 6..10 -> RimDawn
                    in 11..16 -> SagePrimary
                    in 17..18 -> RimDusk
                    in 19..22 -> AmberAccent
                    else -> RimLateNight
                }
                val rimStart by animateColorAsState(
                    targetValue = when {
                        voiceInputState.isListening -> AmberAccent.copy(alpha = 0.72f)
                        draft.isNotBlank() -> hourRim.copy(alpha = 0.78f)
                        else -> hourRim.copy(alpha = 0.42f)
                    },
                    animationSpec = tween(durationMillis = 260),
                    label = "composer_rim_start"
                )
                val rimEnd by animateColorAsState(
                    targetValue = when {
                        voiceInputState.isListening -> SagePrimary.copy(alpha = 0.56f)
                        draft.isNotBlank() -> hourRim.copy(alpha = 0.46f)
                        else -> hourRim.copy(alpha = 0.24f)
                    },
                    animationSpec = tween(durationMillis = 260),
                    label = "composer_rim_end"
                )
                androidx.compose.animation.AnimatedVisibility(
                    visible = !voiceInputState.errorMessage.isNullOrBlank(),
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.padding(start = 16.dp, bottom = 6.dp)
                ) {
                    Text(
                        text = voiceInputState.errorMessage.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberAccent.copy(alpha = 0.88f),
                        modifier = Modifier.clickable { onClearVoiceError() }
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(MidnightGlassStrong.copy(alpha = 0.68f))
                        .border(
                            0.75.dp,
                            Brush.horizontalGradient(
                                colors = listOf(rimStart, rimEnd)
                            ),
                            RoundedCornerShape(28.dp)
                        )
                        .padding(start = 20.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (voiceInputState.isListening) {
                            Text(
                                text = voiceInputState.partialText.ifBlank { "Te escucho sin prisa…" },
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = LoraFontFamily,
                                    fontStyle = if (voiceInputState.partialText.isBlank()) FontStyle.Italic else FontStyle.Normal
                                ),
                                color = if (voiceInputState.partialText.isBlank()) AmberAccent.copy(alpha = 0.88f) else CreamText,
                                maxLines = 3
                            )
                        } else {
                            if (draft.isEmpty()) {
                                Text(
                                    text = "Escribe sin prisa…",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = LoraFontFamily,
                                        fontStyle = FontStyle.Italic
                                    ),
                                    color = MistText.copy(alpha = 0.65f)
                                )
                            }
                            BasicTextField(
                                value = draft,
                                onValueChange = {
                                    draft = it
                                    if (voiceInputState.errorMessage != null) onClearVoiceError()
                                },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = CreamText),
                                cursorBrush = SolidColor(AmberAccent),
                                maxLines = 4,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                    imeAction = ImeAction.Send
                                ),
                                keyboardActions = KeyboardActions(
                                    onSend = {
                                        if (draft.isNotBlank() && !isBusy) {
                                            onSendMessage(draft)
                                            draft = ""
                                        }
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sanctuary_input")
                            )
                        }
                    }

                    if (voiceInputState.isListening) {
                        IconButton(
                            onClick = { onStopVoiceListening(false) },
                            modifier = Modifier.testTag("sanctuary_mic_cancel_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Cancelar dictado",
                                tint = MistText.copy(alpha = 0.78f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    val micScale by animateFloatAsState(
                        targetValue = if (voiceInputState.isListening) 1f + (voiceInputState.rmsLevel * 0.28f) else 1f,
                        animationSpec = tween(durationMillis = 120),
                        label = "mic_rms_scale"
                    )
                    IconButton(
                        onClick = {
                            if (voiceInputState.isListening) {
                                onStopVoiceListening(true)
                            } else {
                                onClearVoiceError()
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    if (!onStartVoiceListening()) launchVoiceFallback()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = micScale
                                scaleY = micScale
                            }
                            .clip(CircleShape)
                            .background(
                                if (voiceInputState.isListening) AmberAccent.copy(alpha = 0.22f)
                                else Color.Transparent
                            )
                            .testTag("sanctuary_mic_btn")
                    ) {
                        Icon(
                            imageVector = if (voiceInputState.isListening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                            contentDescription = if (voiceInputState.isListening) "Terminar y enviar dictado" else "Hablar con tu voz",
                            tint = if (voiceInputState.isListening) AmberAccent else MistText.copy(alpha = 0.76f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    val canSend = draft.isNotBlank() && !isBusy
                    val sendInteraction = remember { MutableInteractionSource() }
                    val sendPressed by sendInteraction.collectIsPressedAsState()
                    val sendScale by animateFloatAsState(
                        targetValue = when {
                            sendPressed && canSend -> 0.88f
                            canSend -> 1f
                            else -> 0.92f
                        },
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                        label = "send_btn_scale"
                    )
                    val sendBg by animateColorAsState(
                        targetValue = if (canSend) SageContainer else Color.Transparent,
                        animationSpec = tween(durationMillis = 220),
                        label = "send_btn_bg"
                    )
                    val sendBorder by animateColorAsState(
                        targetValue = if (canSend) SagePrimary.copy(alpha = 0.72f) else SubtleOutline,
                        animationSpec = tween(durationMillis = 220),
                        label = "send_btn_border"
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .graphicsLayer {
                                scaleX = sendScale
                                scaleY = sendScale
                            }
                            .clip(CircleShape)
                            .background(sendBg)
                            .border(0.9.dp, sendBorder, CircleShape)
                            .semantics {
                                role = Role.Button
                                contentDescription = "Enviar mensaje"
                            }
                            .clickable(
                                enabled = canSend,
                                interactionSource = sendInteraction,
                                indication = null,
                                role = Role.Button
                            ) {
                                onSendMessage(draft)
                                draft = ""
                            }
                            .testTag("sanctuary_send_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        SendArrowGlyph(
                            color = if (canSend) CreamText else MistText.copy(alpha = 0.45f)
                        )
                    }
                }
            }
        }

        // Instant Penumbra overlay: zero stats, warm candlelit darkness, single tap to return
        AnimatedVisibility(
            visible = penumbraActive,
            enter = fadeIn(tween(520)),
            exit = fadeOut(tween(420))
        ) {
            PenumbraOverlay(
                backProgress = penumbraBackProgress,
                onDismiss = {
                    RemansoHaptics.penumbraToggle(context, settings.hapticBreathing)
                    penumbraBackProgress = 0f
                    penumbraActive = false
                }
            )
        }
    }
}

