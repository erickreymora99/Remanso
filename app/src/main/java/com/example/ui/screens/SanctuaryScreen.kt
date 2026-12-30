package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import com.example.audio.NoiseBedUiState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioUiState
import com.example.data.ChatMessage
import com.example.data.DailyEntry
import com.example.data.MicroGoal
import com.example.data.MoodQuadrant
import com.example.data.PublicDomainQuote
import com.example.data.RemansoSettings
import com.example.domain.ContextualWhisper
import com.example.ui.components.CircadianHorizonArc
import com.example.domain.CalibrationSignal
import com.example.domain.ThinkingMapDelta
import com.example.ui.components.ContextualWhisperRail
import com.example.ui.components.DiscreetMenuGlyph
import com.example.ui.components.InlineToolCard
import com.example.ui.components.PenumbraMoonGlyph
import com.example.ui.components.RemansoHaptics
import com.example.ui.components.ResonanceWaveGlyph
import com.example.ui.components.SanctuaryEditorialBanner
import com.example.ui.components.SendArrowGlyph
import com.example.ui.components.SighArcsGlyph
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CandleInkMuted
import com.example.ui.theme.CandleInkPrimary
import com.example.ui.theme.CreamText
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.MidnightBorder
import com.example.ui.theme.MidnightGlass
import com.example.ui.theme.MidnightGlassStrong
import com.example.ui.theme.MidnightSurfaceHigh
import com.example.ui.theme.MistText
import com.example.ui.theme.PenumbraBase
import com.example.ui.theme.PenumbraInnerEdge
import com.example.ui.theme.PenumbraOuterCore
import com.example.ui.theme.PenumbraOuterEdge
import com.example.ui.theme.QuadrantInquieto
import com.example.ui.theme.QuadrantPesado
import com.example.ui.theme.RemansoTokens
import com.example.ui.theme.RimDawn
import com.example.ui.theme.RimDusk
import com.example.ui.theme.RimLateNight
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SagePrimary
import com.example.ui.theme.SubtleOutline
import com.example.viewmodel.ChatStreamState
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
    var showQuadrants by remember(todayEntry?.moodQuadrant) {
        mutableStateOf(todayEntry?.moodQuadrant.isNullOrBlank())
    }
    val listState = rememberLazyListState()
    val isBusy = streamState is ChatStreamState.Thinking || streamState is ChatStreamState.Streaming
    val inkColor = remember(hourOfDay) { RemansoTokens.circadianInkColor(hourOfDay) }
    val proseLineHeight = remember(hourOfDay) { RemansoTokens.circadianLineHeightSp(hourOfDay).sp }
    val lastChatMsgId = remember(messages) { messages.lastOrNull { it.role != "divider" }?.id }

    val voiceLauncher = rememberLauncherForActivityResult(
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

    BackHandler(enabled = penumbraActive) {
        RemansoHaptics.penumbraToggle(context, settings.hapticBreathing)
        penumbraActive = false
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
                            text = "Remanso",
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
                                    contentDescription = "Modo penumbra"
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
                                animateMotion = motionEnabled
                            )
                        }
                        IconButton(
                            onClick = onOpenSigh,
                            modifier = Modifier.testTag("top_sigh_btn")
                        ) {
                            SighArcsGlyph(
                                color = SagePrimary,
                                animateBreath = motionEnabled
                            )
                        }
                        IconButton(
                            onClick = { onOpenDiscreetPanel(null) },
                            modifier = Modifier.testTag("top_discreet_panel_btn")
                        ) {
                            DiscreetMenuGlyph(
                                color = CreamText.copy(alpha = 0.88f),
                                accent = AmberAccent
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
                val stripLabel = buildList {
                    when {
                        audioState.isBuffering -> add("Eligiendo pieza…")
                        audioState.isPlaying && audioState.isOfflineFallback -> add("Gymnopédie No. 1 (sin red)")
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
                        .clickable { onOpenDiscreetPanel("audio") }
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
                                            .clickable { showQuadrants = true }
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
                                            .clickable { onStartNewConversation() }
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
            Box(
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
                    targetValue = if (draft.isNotBlank()) SagePrimary.copy(alpha = 0.56f) else MistText.copy(alpha = 0.16f),
                    animationSpec = tween(durationMillis = 260),
                    label = "composer_rim_start"
                )
                val rimEnd by animateColorAsState(
                    targetValue = if (draft.isNotBlank()) hourRim.copy(alpha = 0.46f) else hourRim.copy(alpha = 0.24f),
                    animationSpec = tween(durationMillis = 260),
                    label = "composer_rim_end"
                )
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
                            onValueChange = { draft = it },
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

                    IconButton(
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Habla sin prisa…")
                            }
                            try {
                                voiceLauncher.launch(intent)
                            } catch (_: Exception) {
                            }
                        },
                        modifier = Modifier.testTag("sanctuary_mic_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Dictar una nota con tu voz",
                            tint = MistText.copy(alpha = 0.72f),
                            modifier = Modifier.size(19.dp)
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
                            .clickable(
                                enabled = canSend,
                                interactionSource = sendInteraction,
                                indication = null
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
                onDismiss = {
                    RemansoHaptics.penumbraToggle(context, settings.hapticBreathing)
                    penumbraActive = false
                }
            )
        }
    }
}

/**
 * Borderless watercolor mood compass floating directly on the painted canvas —
 * only whisper-thin architectural crosshairs and soft radial pigment blooms.
 */
@Composable
private fun TactileMoodCompass(
    activeQuadrant: MoodQuadrant?,
    onSelect: (MoodQuadrant) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "¿Cómo se siente el cuerpo hoy?",
            style = MaterialTheme.typography.labelMedium.copy(fontStyle = FontStyle.Italic),
            color = MistText.copy(alpha = 0.88f),
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(114.dp)
                .clip(RoundedCornerShape(18.dp))
        ) {
            // Feather-thin crosshairs fading gently toward edges (zero outer box rectangle)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val crossColor = MistText.copy(alpha = 0.24f)
                val vStart = size.height * 0.06f
                val vEnd = size.height * 0.94f
                drawLine(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, crossColor, crossColor, Color.Transparent),
                        startY = vStart,
                        endY = vEnd
                    ),
                    start = Offset(size.width / 2f, vStart),
                    end = Offset(size.width / 2f, vEnd),
                    strokeWidth = 0.75.dp.toPx()
                )
                val hStart = size.width * 0.03f
                val hEnd = size.width * 0.97f
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, crossColor, crossColor, Color.Transparent),
                        startX = hStart,
                        endX = hEnd
                    ),
                    start = Offset(hStart, size.height / 2f),
                    end = Offset(hEnd, size.height / 2f),
                    strokeWidth = 0.75.dp.toPx()
                )
            }
            Column(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    CompassCell(MoodQuadrant.INQUIETO, activeQuadrant == MoodQuadrant.INQUIETO, Modifier.weight(1f).fillMaxHeight()) { onSelect(MoodQuadrant.INQUIETO) }
                    CompassCell(MoodQuadrant.ENERGIA, activeQuadrant == MoodQuadrant.ENERGIA, Modifier.weight(1f).fillMaxHeight()) { onSelect(MoodQuadrant.ENERGIA) }
                }
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    CompassCell(MoodQuadrant.PESADO, activeQuadrant == MoodQuadrant.PESADO, Modifier.weight(1f).fillMaxHeight()) { onSelect(MoodQuadrant.PESADO) }
                    CompassCell(MoodQuadrant.SERENO, activeQuadrant == MoodQuadrant.SERENO, Modifier.weight(1f).fillMaxHeight()) { onSelect(MoodQuadrant.SERENO) }
                }
            }
        }
    }
}

@Composable
private fun CompassCell(
    quadrant: MoodQuadrant,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val accent = quadrantAccent(quadrant)
    val scope = rememberCoroutineScope()
    val bloomRadius = remember { Animatable(0f) }
    val bloomAlpha = remember { Animatable(0f) }
    var tapOrigin by remember { mutableStateOf(Offset.Zero) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.965f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "compass_press_scale"
    )

    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            if (interaction is androidx.compose.foundation.interaction.PressInteraction.Press) {
                tapOrigin = interaction.pressPosition
            }
        }
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = if (selected) 0.36f else 0.14f),
                        Color.Transparent
                    )
                )
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                scope.launch {
                    bloomRadius.snapTo(0.05f)
                    bloomAlpha.snapTo(0.45f)
                    launch { bloomRadius.animateTo(1.35f, tween(340)) }
                    bloomAlpha.animateTo(0f, tween(380))
                }
                onClick()
            }
            .testTag("quadrant_${quadrant.key}"),
        contentAlignment = Alignment.CenterStart
    ) {
        // Watercolor ink bloom + delicate concentric ripple ring expanding from exact tap point
        Canvas(modifier = Modifier.fillMaxSize()) {
            val a = bloomAlpha.value
            if (a > 0.01f) {
                val origin = if (tapOrigin == Offset.Zero) Offset(size.width / 2f, size.height / 2f) else tapOrigin
                val r = size.maxDimension * bloomRadius.value
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = a), Color.Transparent),
                        center = origin,
                        radius = r.coerceAtLeast(1f)
                    ),
                    radius = r.coerceAtLeast(1f),
                    center = origin
                )
                drawCircle(
                    color = CreamText.copy(alpha = (a * 0.38f).coerceIn(0f, 0.25f)),
                    radius = (r * 0.72f).coerceAtLeast(2f),
                    center = origin,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.1.dp.toPx())
                )
            }
        }
        val labelColor by animateColorAsState(
            targetValue = if (selected) CreamText else CreamText.copy(alpha = 0.86f),
            animationSpec = tween(durationMillis = 260),
            label = "compass_label_color"
        )
        Column(modifier = Modifier.padding(horizontal = 14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(5.5.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                }
                Text(
                    text = quadrant.label,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = LoraFontFamily),
                    color = labelColor,
                    maxLines = 1
                )
            }
            Text(
                text = quadrant.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MistText.copy(alpha = 0.78f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ConversationDividerRow(label: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("conversation_divider_row"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(0.6.dp)
                .background(MistText.copy(alpha = 0.20f))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = LoraFontFamily,
                fontStyle = FontStyle.Italic
            ),
            color = MistText.copy(alpha = 0.72f)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(0.6.dp)
                .background(MistText.copy(alpha = 0.20f))
        )
    }
}

@Composable
private fun EditorialMessageEntry(
    message: ChatMessage,
    todayEntry: DailyEntry?,
    activeGoal: MicroGoal?,
    settings: RemansoSettings,
    inkColor: Color,
    proseLineHeight: androidx.compose.ui.unit.TextUnit,
    onOpenSigh: () -> Unit,
    onSaveCircadian: (String, Boolean, String, Float?) -> Unit,
    onSaveThought: (String, String, String, String, String) -> Unit,
    onToggleGoalDone: (MicroGoal) -> Unit,
    onShrinkGoal: (MicroGoal) -> Unit,
    onOpenMusicPanel: () -> Unit,
    onStartScreening: (String) -> Unit,
    onRetryOffline: (ChatMessage) -> Unit,
    onSaveAnchor: (String) -> Unit,
    showDeepenAction: Boolean = false,
    onDeepenReply: () -> Unit = {},
    isOrphanUserMessage: Boolean = false,
    isSpeaking: Boolean = false,
    onToggleSpeak: () -> Unit = {},
    showCalibrationChips: Boolean = false,
    onCalibrate: (CalibrationSignal) -> Unit = {}
) {
    val isUser = message.role == "user"
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isUser) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 310.dp)
                        .height(IntrinsicSize.Min)
                        .clip(RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp, topEnd = 3.dp, bottomEnd = 3.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, MidnightSurfaceHigh.copy(alpha = 0.30f))
                            )
                        )
                        .padding(start = 10.dp, top = 2.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (message.text.length >= 16) {
                        IconButton(
                            onClick = { onSaveAnchor(message.text) },
                            modifier = Modifier.testTag("save_anchor_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkBorder,
                                contentDescription = "Guardar como palabra de calma",
                                tint = MistText.copy(alpha = 0.42f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            lineHeight = 23.5.sp
                        ),
                        color = inkColor.copy(alpha = 0.90f),
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(vertical = 4.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .padding(vertical = 3.dp)
                            .width(1.6.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(2.dp))
                            .background(SagePrimary.copy(alpha = 0.62f))
                    )
                }
                if (message.savedOffline || isOrphanUserMessage) {
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onRetryOffline(message) }
                            .padding(horizontal = 10.dp)
                            .testTag(if (message.savedOffline) "retry_offline_msg_btn" else "retry_orphan_msg_btn"),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Text(
                            text = "Sin respuesta aún · Tocar para reintentar",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberAccent.copy(alpha = 0.92f)
                        )
                    }
                }
            }
        } else {
            EditorialModelProse(
                text = message.text,
                savedOffline = message.savedOffline,
                inkColor = inkColor,
                proseLineHeight = proseLineHeight
            )
            Row(
                modifier = Modifier.padding(start = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (message.text.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onToggleSpeak() }
                            .padding(horizontal = 10.dp)
                            .testTag("speak_reply_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = if (isSpeaking) "Detener voz" else "Escuchar respuesta en voz",
                            tint = if (isSpeaking) AmberAccent else MistText.copy(alpha = 0.72f),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isSpeaking) "Detener" else "Escuchar",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSpeaking) AmberAccent else MistText.copy(alpha = 0.72f)
                        )
                    }
                }
                if (showDeepenAction) {
                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onDeepenReply() }
                            .padding(horizontal = 10.dp)
                            .testTag("deepen_reply_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "Profundizar un poco",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = LoraFontFamily,
                                fontStyle = FontStyle.Italic
                            ),
                            color = AmberAccent.copy(alpha = 0.88f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = AmberAccent.copy(alpha = 0.80f),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
            if (showCalibrationChips) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = 18.dp, end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CalibrationSignal.entries.forEach { signal ->
                        val chipColor = when (signal) {
                            CalibrationSignal.CLICKED -> SagePrimary.copy(alpha = 0.82f)
                            CalibrationSignal.OFF_TRACK -> MistText.copy(alpha = 0.66f)
                            CalibrationSignal.SIMPLER_EXAMPLE -> AmberAccent.copy(alpha = 0.78f)
                        }
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .clickable { onCalibrate(signal) }
                                .padding(horizontal = 2.dp)
                                .testTag("calibrate_${signal.key}_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = signal.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = LoraFontFamily,
                                    fontStyle = FontStyle.Italic
                                ),
                                color = chipColor
                            )
                        }
                    }
                }
            }
            if (message.inlineCardType.isNotBlank()) {
                Box(modifier = Modifier.padding(start = 14.dp)) {
                    InlineToolCard(
                        cardType = message.inlineCardType,
                        todayEntry = todayEntry,
                        activeGoal = activeGoal,
                        settings = settings,
                        onOpenSigh = onOpenSigh,
                        onSaveCircadian = onSaveCircadian,
                        onSaveThought = onSaveThought,
                        onToggleGoalDone = onToggleGoalDone,
                        onShrinkGoal = onShrinkGoal,
                        onOpenMusicPanel = onOpenMusicPanel,
                        onStartScreening = onStartScreening
                    )
                }
            }
        }
    }
}

/**
 * Remanso responses rendered directly as calm editorial Lora prose on the atmospheric canvas,
 * anchored by a delicate full-height vertical hairline — zero generic dark AI chat boxes.
 */
private val YOUTUBE_MUSIC_URL_REGEX = Regex("https://music\\.youtube\\.com/[^\\s)>\\]\"']+")
private val PROSE_TOKEN_REGEX = Regex(
    "\\[([^\\]]+)\\]\\((https://music\\.youtube\\.com/[^\\s)]+)\\)" +
        "|(https://music\\.youtube\\.com/[^\\s)>\\]\"']+)" +
        "|\\*\\*([^*\\n]+)\\*\\*" +
        "|\\*([^*\\n]+)\\*"
)
private val HEADING_PREFIX_REGEX = Regex("(?m)^#{1,4}\\s+")

private fun friendlyMusicLabel(url: String): String =
    Uri.parse(url).getQueryParameter("q")?.replace('+', ' ')?.trim()
        ?.takeIf { it.isNotBlank() }
        ?: "Abrir en YouTube Music"

@Composable
private fun EditorialModelProse(
    text: String,
    savedOffline: Boolean,
    inkColor: Color,
    proseLineHeight: androidx.compose.ui.unit.TextUnit,
    isStreaming: Boolean = false
) {
    val context = LocalContext.current
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }
    val inkAlpha by animateFloatAsState(
        targetValue = if (revealed || isStreaming) 1f else 0.35f,
        animationSpec = tween(durationMillis = if (isStreaming) 120 else 420),
        label = "ink_settle"
    )
    val risePx = with(LocalDensity.current) { 8.dp.toPx() }
    val inkOffsetY by animateFloatAsState(
        targetValue = if (revealed || isStreaming) 0f else risePx,
        animationSpec = tween(durationMillis = if (isStreaming) 120 else 440),
        label = "ink_rise"
    )
    val musicUrls = remember(text) {
        YOUTUBE_MUSIC_URL_REGEX.findAll(text)
            .map { it.value.trimEnd('.', ',', ';') }
            .distinct()
            .toList()
    }
    val annotated = remember(text) {
        val cleaned = HEADING_PREFIX_REGEX.replace(text, "")
        buildAnnotatedString {
            var cursor = 0
            for (match in PROSE_TOKEN_REGEX.findAll(cleaned)) {
                if (match.range.first > cursor) {
                    append(cleaned.substring(cursor, match.range.first))
                }
                val mdLabel = match.groups[1]?.value
                val mdUrl = match.groups[2]?.value?.trimEnd('.', ',', ';')
                val rawUrl = match.groups[3]?.value?.trimEnd('.', ',', ';')
                val boldText = match.groups[4]?.value
                val italicText = match.groups[5]?.value

                when {
                    mdLabel != null && mdUrl != null -> {
                        withLink(
                            LinkAnnotation.Url(
                                url = mdUrl,
                                styles = TextLinkStyles(
                                    style = SpanStyle(
                                        color = AmberAccent,
                                        textDecoration = TextDecoration.Underline
                                    )
                                )
                            )
                        ) { append(mdLabel) }
                        cursor = match.range.last + 1
                    }
                    rawUrl != null -> {
                        withLink(
                            LinkAnnotation.Url(
                                url = rawUrl,
                                styles = TextLinkStyles(
                                    style = SpanStyle(
                                        color = AmberAccent,
                                        textDecoration = TextDecoration.Underline
                                    )
                                )
                            )
                        ) { append(friendlyMusicLabel(rawUrl)) }
                        cursor = match.range.first + rawUrl.length
                    }
                    boldText != null -> {
                        pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold))
                        append(boldText)
                        pop()
                        cursor = match.range.last + 1
                    }
                    italicText != null -> {
                        pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                        append(italicText)
                        pop()
                        cursor = match.range.last + 1
                    }
                    else -> {
                        append(match.value)
                        cursor = match.range.last + 1
                    }
                }
            }
            if (cursor < cleaned.length) append(cleaned.substring(cursor))
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(end = 18.dp)
            .graphicsLayer {
                alpha = inkAlpha
                translationY = inkOffsetY
            },
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 5.dp, bottom = 5.dp)
                .width(1.4.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(2.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(AmberAccent.copy(alpha = 0.80f), SagePrimary.copy(alpha = 0.25f))
                    )
                )
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val bodyStyle = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = LoraFontFamily,
                fontSize = 15.8.sp,
                lineHeight = proseLineHeight,
                letterSpacing = 0.12.sp
            )
            Text(
                text = annotated,
                style = bodyStyle,
                color = inkColor.copy(alpha = 0.96f)
            )
            if (!isStreaming && musicUrls.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    musicUrls.forEachIndexed { idx, url ->
                        val decodedLabel = remember(url) {
                            val title = friendlyMusicLabel(url)
                            if (title == "Abrir en YouTube Music") title else "Escuchar «$title»"
                        }
                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(SageContainer.copy(alpha = 0.34f))
                                .clickable {
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    } catch (_: Exception) {
                                    }
                                }
                                .padding(horizontal = 12.dp)
                                .testTag("yt_music_link_$idx"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "Abrir en YouTube Music",
                                tint = SagePrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = decodedLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = SagePrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            if (isStreaming) {
                BreathingPresenceDot()
            } else if (savedOffline) {
                Text(
                    text = "Sin respuesta aún · guardada aquí",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberAccent.copy(alpha = 0.88f)
                )
            }
        }
    }
}

@Composable
private fun BreathingPresenceDot() {
    val transition = rememberInfiniteTransition(label = "presence_breath")
    val glow by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "presence_glow"
    )
    Box(
        modifier = Modifier.size(14.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size((8f + glow * 5f).dp)
                .clip(CircleShape)
                .background(AmberAccent.copy(alpha = glow * 0.28f))
        )
        Box(
            modifier = Modifier
                .size(5.5.dp)
                .clip(CircleShape)
                .background(AmberAccent.copy(alpha = 0.55f + glow * 0.4f))
        )
    }
}

@Composable
private fun PenumbraOverlay(onDismiss: () -> Unit) {
    val breath = rememberInfiniteTransition(label = "penumbra_breath")
    val phase by breath.animateFloat(
        initialValue = 0f,
        targetValue = 62.8318f, // ~10 full cycles for seamless multi-frequency sum
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 48_000, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "penumbra_phase"
    )
    // Multi-frequency softly damped organic candle flicker
    val flicker = (
        kotlin.math.sin(phase * 1.1f) * 0.5f +
            kotlin.math.sin(phase * 2.7f) * 0.3f +
            kotlin.math.sin(phase * 4.3f) * 0.2f
        ) * 0.28f
    val pulse = (0.30f + flicker * 0.45f).coerceIn(0.16f, 0.46f)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PenumbraBase)
            .clickable { onDismiss() }
            .testTag("penumbra_overlay"),
        contentAlignment = Alignment.Center
    ) {
        // Concentric slow-breathing candlelit warmth halos
        Box(
            modifier = Modifier
                .size((240f + pulse * 130f).dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            PenumbraOuterCore.copy(alpha = pulse * 0.14f),
                            PenumbraOuterEdge.copy(alpha = pulse * 0.06f),
                            Color.Transparent
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .size((135f + pulse * 78f).dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            AmberAccent.copy(alpha = pulse * 0.32f),
                            PenumbraInnerEdge.copy(alpha = pulse * 0.14f),
                            Color.Transparent
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .size((4.5f + pulse * 2.2f).dp)
                .clip(CircleShape)
                .background(AmberSoft.copy(alpha = 0.28f + pulse * 0.45f))
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 36.dp)
        ) {
            Text(
                text = "Sin prisa",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = LoraFontFamily,
                    fontStyle = FontStyle.Italic
                ),
                color = CandleInkPrimary.copy(alpha = 0.72f),
                textAlign = TextAlign.Center
            )
            Text(
                text = "Descansa cuando quieras · toca para volver",
                style = MaterialTheme.typography.labelSmall,
                color = CandleInkMuted.copy(alpha = 0.48f),
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun quadrantAccent(quadrant: MoodQuadrant): Color = when (quadrant) {
    MoodQuadrant.INQUIETO -> QuadrantInquieto
    MoodQuadrant.ENERGIA -> AmberAccent
    MoodQuadrant.PESADO -> QuadrantPesado
    MoodQuadrant.SERENO -> SagePrimary
}
