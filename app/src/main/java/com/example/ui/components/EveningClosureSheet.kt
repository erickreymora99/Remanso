package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.DailyRituals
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
 * 15-second, zero-guilt 3-tap evening wrap-up persisted directly into today's DailyEntry:
 * 1. What weighed on me today (trigger)
 * 2. What gave me air today (whatHelped)
 * 3. One small intention for tomorrow (didToday)
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EveningClosureSheet(
    onSave: (weighed: String, helped: String, tomorrowStep: String, sendToChat: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var step by remember { mutableIntStateOf(0) }

    val selectedWeights = remember { mutableStateListOf<String>() }
    var weightNote by remember { mutableStateOf("") }

    val selectedReliefs = remember { mutableStateListOf<String>() }
    var reliefNote by remember { mutableStateOf("") }

    var tomorrowNote by remember { mutableStateOf("") }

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
                .imePadding()
                .padding(horizontal = 24.dp)
                .padding(top = 12.dp, bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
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
                        text = "Cierre del día",
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = LoraFontFamily),
                        color = CreamText
                    )
                    Text(
                        text = "Paso ${step + 1} de 3 · solo toca lo que resuene",
                        style = MaterialTheme.typography.bodySmall,
                        color = DimMistText
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("closure_close_btn")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = MistText, modifier = Modifier.size(20.dp))
                }
            }

            // Quiet 3-dot progress indicator
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                repeat(3) { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(if (idx <= step) AmberAccent.copy(alpha = 0.85f) else MistText.copy(alpha = 0.16f))
                    )
                }
            }

            AnimatedContent(targetState = step, label = "evening_closure_step") { currentStep ->
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    when (currentStep) {
                        0 -> {
                            Text(
                                text = "¿Qué te pesó más hoy?",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = LoraFontFamily),
                                color = CreamText
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DailyRituals.WEIGHT_CHIPS.forEach { chip ->
                                    val active = chip in selectedWeights
                                    RitualChip(
                                        label = chip,
                                        active = active,
                                        accentIsSage = false,
                                        onClick = {
                                            if (active) selectedWeights.remove(chip) else selectedWeights.add(chip)
                                        }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = weightNote,
                                onValueChange = { weightNote = it },
                                placeholder = { Text("Algo breve (opcional)…", style = MaterialTheme.typography.bodySmall) },
                                singleLine = true,
                                colors = remansoFieldColors(),
                                modifier = Modifier.fillMaxWidth().testTag("closure_weight_input")
                            )
                        }
                        1 -> {
                            Text(
                                text = "¿Qué sí te dio un poco de aire?",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = LoraFontFamily),
                                color = CreamText
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DailyRituals.RELIEF_CHIPS.forEach { chip ->
                                    val active = chip in selectedReliefs
                                    RitualChip(
                                        label = chip,
                                        active = active,
                                        accentIsSage = true,
                                        onClick = {
                                            if (active) selectedReliefs.remove(chip) else selectedReliefs.add(chip)
                                        }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = reliefNote,
                                onValueChange = { reliefNote = it },
                                placeholder = { Text("Algo breve (opcional)…", style = MaterialTheme.typography.bodySmall) },
                                singleLine = true,
                                colors = remansoFieldColors(),
                                modifier = Modifier.fillMaxWidth().testTag("closure_relief_input")
                            )
                        }
                        else -> {
                            Text(
                                text = "Un paso pequeño para mañana",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = LoraFontFamily),
                                color = CreamText
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DailyRituals.TOMORROW_SUGGESTIONS.forEach { idea ->
                                    val active = tomorrowNote == idea
                                    RitualChip(
                                        label = idea,
                                        active = active,
                                        accentIsSage = true,
                                        onClick = { tomorrowNote = if (active) "" else idea }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = tomorrowNote,
                                onValueChange = { tomorrowNote = it },
                                placeholder = { Text("O escribe tu propia nota…", style = MaterialTheme.typography.bodySmall) },
                                singleLine = true,
                                colors = remansoFieldColors(),
                                modifier = Modifier.fillMaxWidth().testTag("closure_tomorrow_input")
                            )
                        }
                    }
                }
            }

            if (step < 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step > 0) {
                        TextButton(onClick = { step -= 1 }, modifier = Modifier.height(48.dp)) {
                            Text("Anterior", color = MistText)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                    Button(
                        onClick = { step += 1 },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SageContainer, contentColor = CreamText),
                        modifier = Modifier.height(48.dp).testTag("closure_next_btn")
                    ) {
                        Text("Siguiente")
                    }
                }
            } else {
                val weighed = DailyRituals.mergeSelectionAndNote(selectedWeights, weightNote)
                val helped = DailyRituals.mergeSelectionAndNote(selectedReliefs, reliefNote)
                val tomorrow = tomorrowNote.trim()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MidnightSurfaceHigh.copy(alpha = 0.28f))
                            .clickable(role = Role.Button) {
                                onSave(weighed, helped, tomorrow, true)
                            }
                            .testTag("closure_send_chat_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Traer al chat", style = MaterialTheme.typography.labelLarge, color = CreamText)
                    }
                    Button(
                        onClick = { onSave(weighed, helped, tomorrow, false) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SageContainer, contentColor = CreamText),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("closure_save_btn")
                    ) {
                        Text("Guardar cierre")
                    }
                }
            }
        }
    }
}

@Composable
private fun RitualChip(
    label: String,
    active: Boolean,
    accentIsSage: Boolean,
    onClick: () -> Unit
) {
    val bg = when {
        active && accentIsSage -> SageContainer.copy(alpha = 0.58f)
        active -> AmberAccent.copy(alpha = 0.22f)
        else -> MidnightSurfaceHigh.copy(alpha = 0.20f)
    }
    val border = when {
        active && accentIsSage -> SagePrimary.copy(alpha = 0.72f)
        active -> AmberAccent.copy(alpha = 0.72f)
        else -> MistText.copy(alpha = 0.14f)
    }
    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(if (active) 1.dp else 0.5.dp, border, RoundedCornerShape(14.dp))
            .semantics { selected = active }
            .clickable(role = Role.Checkbox, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (active) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = if (accentIsSage) SagePrimary else AmberAccent,
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (active) CreamText else MistText
        )
    }
}
