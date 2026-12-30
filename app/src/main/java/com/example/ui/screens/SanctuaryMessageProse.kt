package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatMessage
import com.example.data.DailyEntry
import com.example.data.MicroGoal
import com.example.data.RemansoSettings
import com.example.domain.CalibrationSignal
import com.example.ui.components.InlineToolCard
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.MidnightSurfaceHigh
import com.example.ui.theme.MistText
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SagePrimary

@Composable
internal fun EditorialMessageEntry(
    message: ChatMessage,
    todayEntry: DailyEntry?,
    activeGoal: MicroGoal?,
    settings: RemansoSettings,
    inkColor: Color,
    proseLineHeight: TextUnit,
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
                            .clickable(role = Role.Button) { onRetryOffline(message) }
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
                            .clickable(role = Role.Button) { onToggleSpeak() }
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
                            .clickable(role = Role.Button) { onDeepenReply() }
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
                                .minimumInteractiveComponentSize()
                                .height(48.dp)
                                .clickable(role = Role.Button) { onCalibrate(signal) }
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
internal fun EditorialModelProse(
    text: String,
    savedOffline: Boolean,
    inkColor: Color,
    proseLineHeight: TextUnit,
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
                                .clickable(role = Role.Button) {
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
                                contentDescription = null,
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
