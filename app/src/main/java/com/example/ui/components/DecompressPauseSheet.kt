package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.NoiseBedType
import com.example.audio.NoiseBedUiState
import com.example.domain.DailyRituals
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CreamText
import com.example.ui.theme.DimMistText
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.MidnightCanvas
import com.example.ui.theme.MidnightDeep
import com.example.ui.theme.MidnightSurfaceHigh
import com.example.ui.theme.MistText
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SagePrimary
import kotlinx.coroutines.delay

/**
 * Everyday decompression break (2 / 5 / 10 min) with a calm breathing progress arc
 * and real ambient rain / brown noise playback.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DecompressPauseSheet(
    noiseBedState: NoiseBedUiState,
    hapticsEnabled: Boolean,
    onSelectSoundLayer: (NoiseBedType) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMinutes by remember { mutableIntStateOf(5) }
    val totalSeconds = selectedMinutes * 60
    var remainingSeconds by remember(selectedMinutes) { mutableIntStateOf(selectedMinutes * 60) }
    var isRunning by remember { mutableStateOf(false) }
    var isCompleted by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning, selectedMinutes) {
        if (!isRunning) return@LaunchedEffect
        while (remainingSeconds > 0 && isRunning) {
            delay(1000L)
            remainingSeconds = (remainingSeconds - 1).coerceAtLeast(0)
        }
        if (remainingSeconds == 0 && isRunning) {
            isRunning = false
            isCompleted = true
            RemansoHaptics.compassTick(context, hapticsEnabled)
        }
    }

    val progress = DailyRituals.progressFraction(totalSeconds, remainingSeconds)
    val cueIndex = ((totalSeconds - remainingSeconds) / 25) % DailyRituals.PAUSE_CUES.size

    val breath = rememberInfiniteTransition(label = "decompress_breath")
    val glow by breath.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.52f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "decompress_glow"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MidnightCanvas.copy(alpha = 0.90f),
        contentColor = CreamText,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(MidnightCanvas.copy(alpha = 0.88f), MidnightDeep.copy(alpha = 0.96f))
                    )
                )
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(top = 12.dp, bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(MistText.copy(alpha = 0.24f))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pausa de descompresión",
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = LoraFontFamily),
                        color = CreamText
                    )
                    Text(
                        text = "Suelta pantallas unos minutos sin interrupciones",
                        style = MaterialTheme.typography.bodySmall,
                        color = DimMistText
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("decompress_close_btn")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar pausa", tint = MistText, modifier = Modifier.size(20.dp))
                }
            }

            // Duration selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DailyRituals.PAUSE_DURATIONS_MINUTES.forEach { mins ->
                    val active = selectedMinutes == mins
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) SageContainer.copy(alpha = 0.56f) else MidnightSurfaceHigh.copy(alpha = 0.22f))
                            .border(
                                width = if (active) 1.dp else 0.5.dp,
                                color = if (active) SagePrimary.copy(alpha = 0.7f) else MistText.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .semantics { selected = active }
                            .clickable(role = Role.Tab) {
                                isRunning = false
                                isCompleted = false
                                selectedMinutes = mins
                                remainingSeconds = mins * 60
                            }
                            .testTag("decompress_dur_${mins}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$mins min",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (active) CreamText else MistText
                        )
                    }
                }
            }

            // Calm circular timer & breathing glow
            Box(
                modifier = Modifier
                    .size(196.dp)
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                val ringBg = MistText.copy(alpha = 0.14f)
                val ringActive = if (isCompleted) SagePrimary else AmberAccent
                val haloAlpha = if (isRunning) glow else 0.16f
                Canvas(modifier = Modifier.size(188.dp)) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(ringActive.copy(alpha = haloAlpha * 0.45f), Color.Transparent)
                        ),
                        radius = size.minDimension * 0.5f
                    )
                    drawCircle(
                        color = ringBg,
                        style = Stroke(width = 3.dp.toPx())
                    )
                    drawArc(
                        color = ringActive,
                        startAngle = -90f,
                        sweepAngle = (if (isCompleted) 1f else progress) * 360f,
                        useCenter = false,
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Pausa terminada",
                            tint = SagePrimary,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "Bien hecho",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = LoraFontFamily),
                            color = CreamText
                        )
                    } else {
                        Text(
                            text = DailyRituals.formatMmSs(remainingSeconds),
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = LoraFontFamily,
                                letterSpacing = 1.sp
                            ),
                            color = CreamText
                        )
                        Text(
                            text = if (isRunning) "En pausa tranquila" else "Listo para empezar",
                            style = MaterialTheme.typography.labelSmall,
                            color = DimMistText
                        )
                    }
                }
            }

            Text(
                text = if (isCompleted) "Vuelve a tu día sin prisa." else DailyRituals.PAUSE_CUES[cueIndex],
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = LoraFontFamily,
                    fontStyle = FontStyle.Italic
                ),
                color = MistText.copy(alpha = 0.90f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            // Sound layer picker wired directly to NoiseBedEngine
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SoundChoicePill(
                    label = "Silencio",
                    icon = Icons.Rounded.VolumeOff,
                    active = noiseBedState.type == NoiseBedType.OFF,
                    modifier = Modifier.weight(1f).testTag("decompress_sound_off"),
                    onClick = { onSelectSoundLayer(NoiseBedType.OFF) }
                )
                SoundChoicePill(
                    label = "Lluvia",
                    icon = Icons.Rounded.WaterDrop,
                    active = noiseBedState.type == NoiseBedType.RAIN,
                    modifier = Modifier.weight(1f).testTag("decompress_sound_rain"),
                    onClick = { onSelectSoundLayer(NoiseBedType.RAIN) }
                )
                SoundChoicePill(
                    label = "Marrón",
                    icon = Icons.Rounded.Grain,
                    active = noiseBedState.type == NoiseBedType.BROWN,
                    modifier = Modifier.weight(1f).testTag("decompress_sound_brown"),
                    onClick = { onSelectSoundLayer(NoiseBedType.BROWN) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MidnightSurfaceHigh.copy(alpha = 0.28f))
                        .clickable(role = Role.Button) {
                            isRunning = false
                            isCompleted = false
                            remainingSeconds = selectedMinutes * 60
                        }
                        .testTag("decompress_reset_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reiniciar", tint = MistText, modifier = Modifier.size(20.dp))
                }
                Button(
                    onClick = {
                        RemansoHaptics.compassTick(context, hapticsEnabled)
                        if (isCompleted) {
                            isCompleted = false
                            remainingSeconds = selectedMinutes * 60
                            isRunning = true
                        } else {
                            isRunning = !isRunning
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRunning) MidnightSurfaceHigh else SageContainer,
                        contentColor = CreamText
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("decompress_play_btn")
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            isRunning -> "Pausar"
                            isCompleted -> "Repetir pausa"
                            remainingSeconds < totalSeconds -> "Continuar"
                            else -> "Empezar pausa"
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SoundChoicePill(
    label: String,
    icon: ImageVector,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) AmberAccent.copy(alpha = 0.18f) else MidnightSurfaceHigh.copy(alpha = 0.18f))
            .semantics { selected = active }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) AmberAccent else DimMistText,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (active) CreamText else MistText,
            maxLines = 1
        )
    }
}
