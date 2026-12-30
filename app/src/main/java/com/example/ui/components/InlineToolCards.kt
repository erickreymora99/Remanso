package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DailyEntry
import com.example.data.MicroGoal
import com.example.data.RemansoSettings
import com.example.ui.screens.remansoFieldColors
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CreamText
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.MidnightBorder
import com.example.ui.theme.MidnightGlass
import com.example.ui.theme.MidnightSurfaceHigh
import com.example.ui.theme.MistText
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SagePrimary
import com.example.ui.theme.SubtleOutline
import com.example.ui.theme.WarmCare
import com.example.ui.theme.WarmCareContainer

/**
 * AI-orchestrated progressive-disclosure cards rendered calmly inside the editorial chat flow
 * only when contextually helpful.
 */
@Composable
fun InlineToolCard(
    cardType: String,
    todayEntry: DailyEntry?,
    activeGoal: MicroGoal?,
    settings: RemansoSettings,
    onOpenSigh: () -> Unit,
    onSaveCircadian: (String, Boolean, String, Float?) -> Unit,
    onSaveThought: (String, String, String, String, String) -> Unit,
    onToggleGoalDone: (MicroGoal) -> Unit,
    onShrinkGoal: (MicroGoal) -> Unit,
    onOpenMusicPanel: () -> Unit,
    onStartScreening: (String) -> Unit
) {
    when (cardType) {
        "BREATHING" -> InlineBreathingCard(onOpenSigh)
        "CIRCADIAN" -> InlineCircadianCard(todayEntry, onSaveCircadian)
        "REFRAME" -> InlineReframeCard(onSaveThought)
        "MICRO_STEP" -> if (activeGoal != null) {
            InlineMicroStepCard(activeGoal, onToggleGoalDone, onShrinkGoal)
        }
        "MUSIC" -> InlineMusicCard(onOpenMusicPanel)
        "SCREENING" -> InlineScreeningCard(onStartScreening)
        "SUPPORT" -> InlineSupportCard(settings, onOpenSigh)
    }
}

@Composable
private fun editorialCardTitleStyle() = MaterialTheme.typography.titleSmall.copy(
    fontFamily = LoraFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 14.5.sp,
    lineHeight = 20.sp
)

/**
 * Shared frosted matte editorial shell with a whisper-thin hairline border and delicate left
 * accent rail matching the open-canvas serif prose above it.
 */
@Composable
private fun EditorialInlineShell(
    accentStart: Color,
    accentEnd: Color,
    modifier: Modifier = Modifier,
    containerColor: Color = MidnightGlass.copy(alpha = 0.28f),
    borderColor: Color = Color.Transparent,
    content: @Composable ColumnScope.() -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val enterAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 360),
        label = "inline_shell_alpha"
    )
    val risePx = with(LocalDensity.current) { 10.dp.toPx() }
    val enterOffsetY by animateFloatAsState(
        targetValue = if (visible) 0f else risePx,
        animationSpec = tween(durationMillis = 400),
        label = "inline_shell_rise"
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = enterAlpha
                translationY = enterOffsetY
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .clip(RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(containerColor, Color.Transparent)
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(accentStart.copy(alpha = 0.85f), accentEnd.copy(alpha = 0.22f))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.6.dp)
                .background(
                    if (borderColor != Color.Transparent) borderColor.copy(alpha = 0.4f)
                    else MistText.copy(alpha = 0.12f)
                )
        )
    }
}

@Composable
private fun InlineBreathingCard(onOpenSigh: () -> Unit) {
    EditorialInlineShell(
        accentStart = SagePrimary,
        accentEnd = AmberAccent,
        containerColor = SageContainer.copy(alpha = 0.42f),
        borderColor = SagePrimary.copy(alpha = 0.32f),
        modifier = Modifier
            .clickable { onOpenSigh() }
            .testTag("inline_breathing_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Rounded.Air, contentDescription = null, tint = SagePrimary, modifier = Modifier.size(21.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Suspiro fisiológico (1 min)", style = editorialCardTitleStyle(), color = CreamText)
                Text("Doble inhalación suave + exhalación larga, sin retener el aire.", style = MaterialTheme.typography.bodySmall, color = MistText)
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Abrir respiración", tint = SagePrimary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun InlineCircadianCard(
    todayEntry: DailyEntry?,
    onSaveCircadian: (String, Boolean, String, Float?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var wakeTime by remember(todayEntry?.wakeTime) { mutableStateOf(todayEntry?.wakeTime.orEmpty()) }
    var sunlightDone by remember(todayEntry?.sunlightDone) { mutableStateOf(todayEntry?.sunlightDone ?: false) }
    var melatoninNote by remember(todayEntry?.melatoninNote) { mutableStateOf(todayEntry?.melatoninNote.orEmpty()) }
    var sleepText by remember(todayEntry?.sleepHours) {
        mutableStateOf(todayEntry?.sleepHours?.let { if (it > 0f) it.toString().removeSuffix(".0") else "" } ?: "")
    }
    var savedOnce by remember { mutableStateOf(false) }

    EditorialInlineShell(
        accentStart = AmberAccent,
        accentEnd = SagePrimary
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Tu reloj de sueño de hoy", style = editorialCardTitleStyle(), color = CreamText)
                Text(
                    "Marca si saliste a la luz natural (10–15 min) y, si quieres, tu hora al despertar. Eso le avisa a tu cuerpo cuándo dormir de noche.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MistText
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val lightBg = if (sunlightDone) AmberContainer.copy(alpha = 0.78f) else MidnightSurfaceHigh.copy(alpha = 0.36f)
            val lightBorder = if (sunlightDone) AmberAccent.copy(alpha = 0.7f) else SubtleOutline.copy(alpha = 0.7f)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(lightBg)
                    .border(0.8.dp, lightBorder, RoundedCornerShape(14.dp))
                    .clickable {
                        sunlightDone = !sunlightDone
                        onSaveCircadian(wakeTime, sunlightDone, melatoninNote, sleepText.toFloatOrNull())
                        savedOnce = true
                    }
                    .padding(horizontal = 12.dp)
                    .testTag("inline_sunlight_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (sunlightDone) Icons.Rounded.Check else Icons.Rounded.LightMode,
                    contentDescription = null,
                    tint = if (sunlightDone) AmberAccent else MistText,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (sunlightDone) "Salí a la luz" else "Salí a la luz hoy",
                    style = MaterialTheme.typography.labelMedium,
                    color = CreamText,
                    maxLines = 1
                )
            }

            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MidnightSurfaceHigh.copy(alpha = 0.25f))
                    .border(0.6.dp, MistText.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (expanded) "Ocultar" else "Anotar horas",
                    style = MaterialTheme.typography.labelMedium,
                    color = SagePrimary,
                    maxLines = 1
                )
            }
        }

        if (expanded) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = wakeTime,
                    onValueChange = { wakeTime = it },
                    label = { Text("Desperté (ej. 07:30)") },
                    singleLine = true,
                    colors = remansoFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = sleepText,
                    onValueChange = { sleepText = it },
                    label = { Text("Horas sueño") },
                    singleLine = true,
                    colors = remansoFieldColors(),
                    modifier = Modifier.weight(0.75f)
                )
            }
            OutlinedTextField(
                value = melatoninNote,
                onValueChange = { melatoninNote = it },
                label = { Text("Melatonina (opcional: dosis y hora para tu médico)") },
                singleLine = true,
                colors = remansoFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onSaveCircadian(wakeTime, sunlightDone, melatoninNote, sleepText.toFloatOrNull())
                    savedOnce = true
                    expanded = false
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SageContainer, contentColor = CreamText),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("inline_circadian_save_btn")
            ) {
                Text(if (savedOnce) "Actualizar registro" else "Guardar en mi registro")
            }
        }
    }
}

@Composable
private fun InlineReframeCard(
    onSaveThought: (String, String, String, String, String) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    var thought by remember { mutableStateOf("") }
    var evidenceAgainst by remember { mutableStateOf("") }
    var balanced by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(false) }

    EditorialInlineShell(
        accentStart = SagePrimary,
        accentEnd = SagePrimary.copy(alpha = 0.25f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(enabled = !saved) { open = !open },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.EditNote, contentDescription = null, tint = SagePrimary, modifier = Modifier.size(21.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (saved) "Pensamiento revisado" else "Mirar este pensamiento con calma",
                    style = editorialCardTitleStyle(),
                    color = CreamText
                )
                Text(
                    text = if (saved) "Quedó guardado en tus notas locales." else "3 pasos breves cuando la autocrítica se repite.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MistText
                )
            }
            if (!saved) {
                Text(if (open) "Cerrar" else "Abrir", style = MaterialTheme.typography.labelMedium, color = AmberAccent)
            }
        }

        if (open && !saved) {
            Text(
                text = "Ejemplo opcional: si no sabes qué escribir, puedes dejarlo simple.",
                style = MaterialTheme.typography.labelSmall,
                color = MistText.copy(alpha = 0.78f)
            )
            OutlinedTextField(
                value = thought,
                onValueChange = { thought = it },
                label = { Text("1. ¿Qué frase se repite?") },
                placeholder = { Text("Ej: No avanzo / no soy suficiente", style = MaterialTheme.typography.bodySmall) },
                colors = remansoFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = evidenceAgainst,
                onValueChange = { evidenceAgainst = it },
                label = { Text("2. ¿Qué hecho concreto la contradice?") },
                placeholder = { Text("Ej: Sostuve una conversación difícil o di un paso hoy", style = MaterialTheme.typography.bodySmall) },
                colors = remansoFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = balanced,
                onValueChange = { balanced = it },
                label = { Text("3. Una frase más justa y real") },
                placeholder = { Text("Ej: Hoy me siento lento, pero sí sigo avanzando", style = MaterialTheme.typography.bodySmall) },
                colors = remansoFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    if (thought.isNotBlank()) {
                        onSaveThought(thought, "", evidenceAgainst, balanced, "Autocrítica / comparación")
                        saved = true
                        open = false
                    }
                },
                enabled = thought.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SageContainer, contentColor = CreamText),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Guardar revisión")
            }
        }
    }
}

@Composable
private fun InlineMicroStepCard(
    goal: MicroGoal,
    onToggleGoalDone: (MicroGoal) -> Unit,
    onShrinkGoal: (MicroGoal) -> Unit
) {
    EditorialInlineShell(
        accentStart = if (goal.isDone) SagePrimary else AmberAccent,
        accentEnd = SagePrimary
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { onToggleGoalDone(goal) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (goal.isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (goal.isDone) "Completado" else "Marcar paso",
                tint = if (goal.isDone) SagePrimary else AmberAccent,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = goal.title,
                    style = editorialCardTitleStyle().copy(
                        textDecoration = if (goal.isDone) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = CreamText,
                    maxLines = 2
                )
                Text("Un paso pequeño, a tu ritmo.", style = MaterialTheme.typography.bodySmall, color = MistText)
            }
        }
        if (!goal.isDone) {
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onShrinkGoal(goal) }
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = "Hacerlo más pequeño",
                    style = MaterialTheme.typography.labelMedium,
                    color = SagePrimary
                )
            }
        }
    }
}

@Composable
private fun InlineMusicCard(onOpenMusicPanel: () -> Unit) {
    EditorialInlineShell(
        accentStart = AmberAccent,
        accentEnd = AmberAccent.copy(alpha = 0.28f),
        borderColor = AmberAccent.copy(alpha = 0.28f),
        modifier = Modifier.clickable { onOpenMusicPanel() }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(21.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Musicoterapia y YouTube Music", style = editorialCardTitleStyle(), color = CreamText)
                Text("Recomendaciones según cómo estás o el estilo que pidas.", style = MaterialTheme.typography.bodySmall, color = MistText)
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Abrir música", tint = AmberAccent, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun InlineScreeningCard(onStartScreening: (String) -> Unit) {
    EditorialInlineShell(
        accentStart = SagePrimary,
        accentEnd = AmberAccent.copy(alpha = 0.4f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Spa, contentDescription = null, tint = SagePrimary, modifier = Modifier.size(19.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Repaso breve de estas dos semanas", style = editorialCardTitleStyle(), color = CreamText)
        }
        Text(
            text = "Solo si te sirve tener una referencia tranquila para llevar a consulta.",
            style = MaterialTheme.typography.bodySmall,
            color = MistText
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("PHQ9" to "PHQ-9", "GAD7" to "GAD-7").forEach { (type, label) ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MidnightSurfaceHigh.copy(alpha = 0.25f))
                        .border(0.6.dp, MistText.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
                        .clickable { onStartScreening(type) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, style = MaterialTheme.typography.labelLarge, color = CreamText)
                }
            }
        }
    }
}

@Composable
private fun InlineSupportCard(
    settings: RemansoSettings,
    onOpenSigh: () -> Unit
) {
    val context = LocalContext.current
    EditorialInlineShell(
        accentStart = WarmCare,
        accentEnd = WarmCare.copy(alpha = 0.35f),
        containerColor = WarmCareContainer.copy(alpha = 0.56f),
        borderColor = WarmCare.copy(alpha = 0.36f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.FavoriteBorder, contentDescription = null, tint = WarmCare, modifier = Modifier.size(19.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("No tienes que cargar esto solo", style = editorialCardTitleStyle(), color = CreamText)
        }
        Text(
            text = "Sigo aquí contigo. Si la angustia sube, puedes respirar un momento o hablar con alguien real cerca de ti.",
            style = MaterialTheme.typography.bodySmall,
            color = MistText
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MidnightSurfaceHigh.copy(alpha = 0.28f))
                    .border(0.7.dp, SagePrimary.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
                    .clickable { onOpenSigh() },
                contentAlignment = Alignment.Center
            ) {
                Text("Respirar", style = MaterialTheme.typography.labelLarge, color = SagePrimary)
            }

            if (settings.trustedContactPhone.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MidnightSurfaceHigh.copy(alpha = 0.28f))
                        .border(0.7.dp, MistText.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
                        .clickable { dialNumber(context, settings.trustedContactPhone) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(settings.trustedContactName.ifBlank { "Llamar" }, style = MaterialTheme.typography.labelLarge, color = CreamText, maxLines = 1)
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MidnightSurfaceHigh.copy(alpha = 0.28f))
                        .border(0.7.dp, MistText.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
                        .clickable { dialNumber(context, settings.emergencyNumber.ifBlank { "911" }) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Línea ${settings.emergencyNumber.ifBlank { "911" }}", style = MaterialTheme.typography.labelLarge, color = CreamText, maxLines = 1)
                }
            }
        }
    }
}
