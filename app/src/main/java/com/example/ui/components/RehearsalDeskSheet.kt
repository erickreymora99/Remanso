package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.RehearsalDeskEngine
import com.example.domain.RehearsalLens
import com.example.ui.screens.EditorialRule
import com.example.ui.screens.remansoFieldColors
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

/**
 * Interactive rehearsal desk tailored for Eric's craft (cello, piano, singing, conducting)
 * and difficult everyday conversations — zero pressure, zero stopwatch guilt.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RehearsalDeskSheet(
    aiTip: String?,
    isLoadingTip: Boolean,
    lowEnergyDefault: Boolean,
    onRequestAiTip: (RehearsalLens, String, Boolean) -> Unit,
    onBringToChat: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedLens by remember { mutableStateOf(RehearsalLens.INSTRUMENT) }
    var focusText by remember { mutableStateOf("") }
    var durationMinutes by remember { mutableIntStateOf(5) }
    var lowEnergy by remember(lowEnergyDefault) { mutableStateOf(lowEnergyDefault) }

    val plan = remember(selectedLens, focusText, durationMinutes, lowEnergy) {
        RehearsalDeskEngine.buildPlan(selectedLens, focusText, durationMinutes, lowEnergy)
    }
    val completedIds = remember(selectedLens, durationMinutes, lowEnergy) {
        mutableStateListOf<Int>()
    }

    val pulseTransition = rememberInfiniteTransition(label = "rehearsal_pulse")
    val breathGlow by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rehearsal_breath_glow"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MidnightCanvas.copy(alpha = 0.88f),
        contentColor = CreamText,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(MidnightCanvas.copy(alpha = 0.86f), MidnightDeep.copy(alpha = 0.95f))
                    )
                )
                .navigationBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(MistText.copy(alpha = 0.24f))
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Mesa de ensayo",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = LoraFontFamily,
                            fontSize = 25.sp
                        ),
                        color = CreamText
                    )
                    Text(
                        text = "Dividir en pequeño lo que hoy se siente grande",
                        style = MaterialTheme.typography.bodySmall,
                        color = DimMistText
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("rehearsal_close_btn")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar mesa de ensayo", tint = MistText, modifier = Modifier.size(20.dp))
                }
            }

            EditorialRule(alpha = 0.14f)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 2×2 practice lens selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RehearsalLens.entries.chunked(2).forEach { rowItems ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowItems.forEach { lens ->
                                val active = selectedLens == lens
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 56.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (active) SageContainer.copy(alpha = 0.48f)
                                            else MidnightSurfaceHigh.copy(alpha = 0.16f)
                                        )
                                        .clickable { selectedLens = lens }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .testTag("rehearsal_lens_${lens.key}"),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = lens.label,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = if (active) LoraFontFamily else MaterialTheme.typography.titleSmall.fontFamily,
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = if (active) CreamText else MistText,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = lens.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DimMistText,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = focusText,
                    onValueChange = { focusText = it },
                    label = { Text("¿Qué fragmento o frase quieres mirar?") },
                    placeholder = { Text(selectedLens.defaultPromptHint, style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    colors = remansoFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("rehearsal_focus_input")
                )

                // Duration + calm low-energy toggle row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(5, 10, 15).forEach { mins ->
                        val active = durationMinutes == mins
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) AmberAccent.copy(alpha = 0.22f) else MidnightSurfaceHigh.copy(alpha = 0.16f))
                                .clickable { durationMinutes = mins }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("$mins min", style = MaterialTheme.typography.labelMedium, color = if (active) CreamText else MistText)
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (lowEnergy) SageContainer.copy(alpha = 0.52f) else MidnightSurfaceHigh.copy(alpha = 0.14f))
                            .clickable { lowEnergy = !lowEnergy }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (lowEnergy) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = SagePrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = "Modo suave",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (lowEnergy) CreamText else MistText,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Soft visual breathing cue (silent tempo, zero ticking pressure)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(AmberAccent.copy(alpha = breathGlow))
                    )
                    Text(
                        text = "Marca tu propio pulso al inhalar y exhalar — sin metrónomo rígido hoy.",
                        style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                        color = MistText.copy(alpha = 0.80f)
                    )
                }

                EditorialRule(alpha = 0.10f)

                // Checkable zero-guilt rehearsal steps
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    plan.forEach { step ->
                        val done = step.id in completedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (done) completedIds.remove(step.id) else completedIds.add(step.id)
                                }
                                .padding(vertical = 6.dp, horizontal = 2.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = if (done) "Paso hecho" else "Marcar paso",
                                tint = if (done) SagePrimary else AmberAccent.copy(alpha = 0.82f),
                                modifier = Modifier.padding(top = 2.dp).size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = step.title,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = LoraFontFamily,
                                        textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (done) MistText.copy(alpha = 0.65f) else CreamText
                                )
                                Text(
                                    text = step.detail,
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                    color = DimMistText
                                )
                            }
                        }
                    }
                }

                // Optional live Gemini tip inside the desk
                AnimatedVisibility(visible = !aiTip.isNullOrBlank(), enter = fadeIn(), exit = fadeOut()) {
                    aiTip?.let { tip ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(SageContainer.copy(alpha = 0.28f), Color.Transparent)
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(34.dp)
                                    .clip(CircleShape)
                                    .background(AmberAccent.copy(alpha = 0.78f))
                            )
                            Text(
                                text = tip,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = LoraFontFamily,
                                    fontStyle = FontStyle.Italic,
                                    lineHeight = 19.sp
                                ),
                                color = CreamText.copy(alpha = 0.92f)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MidnightSurfaceHigh.copy(alpha = 0.26f))
                            .clickable(enabled = !isLoadingTip) {
                                onRequestAiTip(selectedLens, focusText, lowEnergy)
                            }
                            .testTag("rehearsal_ai_tip_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.EditNote, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (isLoadingTip) "Escribiendo…" else "Sugerencia breve",
                                style = MaterialTheme.typography.labelLarge,
                                color = CreamText,
                                maxLines = 1
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val cleanFocus = focusText.trim().ifEmpty { selectedLens.label }
                            onBringToChat("Estoy en la mesa de ensayo (${selectedLens.label}) trabajando «$cleanFocus» por $durationMinutes min. ¿Me acompañas a mirarlo con calma?")
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SageContainer, contentColor = CreamText),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("rehearsal_send_chat_btn")
                    ) {
                        Text("Traer al chat", maxLines = 1)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}
