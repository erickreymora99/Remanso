package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MoodQuadrant
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CandleInkMuted
import com.example.ui.theme.CandleInkPrimary
import com.example.ui.theme.CreamText
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.MistText
import com.example.ui.theme.PenumbraBase
import com.example.ui.theme.PenumbraInnerEdge
import com.example.ui.theme.PenumbraOuterCore
import com.example.ui.theme.PenumbraOuterEdge
import com.example.ui.theme.QuadrantInquieto
import com.example.ui.theme.QuadrantPesado
import com.example.ui.theme.SagePrimary
import kotlinx.coroutines.launch
import kotlin.math.sin

/**
 * Borderless watercolor mood compass floating directly on the painted canvas —
 * only whisper-thin architectural crosshairs and soft radial pigment blooms.
 */
@Composable
internal fun TactileMoodCompass(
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
                    CompassCell(
                        quadrant = MoodQuadrant.INQUIETO,
                        isSelected = activeQuadrant == MoodQuadrant.INQUIETO,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) { onSelect(MoodQuadrant.INQUIETO) }
                    CompassCell(
                        quadrant = MoodQuadrant.ENERGIA,
                        isSelected = activeQuadrant == MoodQuadrant.ENERGIA,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) { onSelect(MoodQuadrant.ENERGIA) }
                }
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    CompassCell(
                        quadrant = MoodQuadrant.PESADO,
                        isSelected = activeQuadrant == MoodQuadrant.PESADO,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) { onSelect(MoodQuadrant.PESADO) }
                    CompassCell(
                        quadrant = MoodQuadrant.SERENO,
                        isSelected = activeQuadrant == MoodQuadrant.SERENO,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) { onSelect(MoodQuadrant.SERENO) }
                }
            }
        }
    }
}

@Composable
private fun CompassCell(
    quadrant: MoodQuadrant,
    isSelected: Boolean,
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
            if (interaction is PressInteraction.Press) {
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
                        accent.copy(alpha = if (isSelected) 0.36f else 0.14f),
                        Color.Transparent
                    )
                )
            )
            .semantics(mergeDescendants = true) {
                selected = isSelected
                role = Role.RadioButton
                contentDescription = "${quadrant.label}: ${quadrant.subtitle}"
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.RadioButton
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
                    style = Stroke(width = 1.1.dp.toPx())
                )
            }
        }
        val labelColor by animateColorAsState(
            targetValue = if (isSelected) CreamText else CreamText.copy(alpha = 0.86f),
            animationSpec = tween(durationMillis = 260),
            label = "compass_label_color"
        )
        Column(modifier = Modifier.padding(horizontal = 14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isSelected) {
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
internal fun ConversationDividerRow(label: String) {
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
internal fun BreathingPresenceDot() {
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
internal fun PenumbraOverlay(
    backProgress: Float = 0f,
    onDismiss: () -> Unit
) {
    val penumbraTitle = stringResource(R.string.penumbra_title)
    val penumbraHint = stringResource(R.string.penumbra_hint)
    val breath = rememberInfiniteTransition(label = "penumbra_breath")
    val phase by breath.animateFloat(
        initialValue = 0f,
        targetValue = 62.8318f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 48_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "penumbra_phase"
    )
    val flicker = (
        sin(phase * 1.1f) * 0.5f +
            sin(phase * 2.7f) * 0.3f +
            sin(phase * 4.3f) * 0.2f
        ) * 0.28f
    val pulse = (0.30f + flicker * 0.45f).coerceIn(0.16f, 0.46f)
    val clampedBack = backProgress.coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = 1f - clampedBack * 0.42f
                val scale = 1f - clampedBack * 0.05f
                scaleX = scale
                scaleY = scale
            }
            .background(PenumbraBase)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = "$penumbraTitle. $penumbraHint"
            }
            .clickable(role = Role.Button) { onDismiss() }
            .testTag("penumbra_overlay"),
        contentAlignment = Alignment.Center
    ) {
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
                text = penumbraTitle,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = LoraFontFamily,
                    fontStyle = FontStyle.Italic
                ),
                color = CandleInkPrimary.copy(alpha = 0.72f),
                textAlign = TextAlign.Center
            )
            Text(
                text = penumbraHint,
                style = MaterialTheme.typography.labelSmall,
                color = CandleInkMuted.copy(alpha = 0.48f),
                textAlign = TextAlign.Center
            )
        }
    }
}

internal fun quadrantAccent(quadrant: MoodQuadrant): Color = when (quadrant) {
    MoodQuadrant.INQUIETO -> QuadrantInquieto
    MoodQuadrant.ENERGIA -> AmberAccent
    MoodQuadrant.PESADO -> QuadrantPesado
    MoodQuadrant.SERENO -> SagePrimary
}
