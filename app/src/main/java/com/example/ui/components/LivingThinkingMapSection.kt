package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.ActiveTension
import com.example.domain.HypothesisStatus
import com.example.domain.LivingThinkingMap
import com.example.domain.ThinkingHypothesis
import com.example.ui.screens.EditorialRule
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CreamText
import com.example.ui.theme.DimMistText
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.MistText
import com.example.ui.theme.SagePrimary

/**
 * Collapsible, editorial view of Eric's editable Living Thinking Map.
 * Starts collapsed to keep Settings calm and uncluttered, with open hairline dividers instead of nested cards.
 */
@Composable
fun LivingThinkingMapSection(
    map: LivingThinkingMap,
    autoUpdateEnabled: Boolean,
    onToggleAutoUpdate: (Boolean) -> Unit,
    onUpdateHypothesisStatus: (String, HypothesisStatus) -> Unit,
    onEditHypothesis: (String, String, String) -> Unit,
    onDeleteHypothesis: (String) -> Unit,
    onAddHypothesis: (String) -> Unit,
    onAddTension: (String, String) -> Unit,
    onDeleteTension: (String) -> Unit,
    onUpdateWeeklyQuestion: (String) -> Unit,
    onClearWeeklyQuestion: () -> Unit,
    onRemoveListItem: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    var editingHypothesis by remember { mutableStateOf<ThinkingHypothesis?>(null) }
    var showAddHypothesis by remember { mutableStateOf(false) }
    var showAddTension by remember { mutableStateOf(false) }
    var showEditWeekly by remember { mutableStateOf(false) }

    val summaryLine = remember(map) {
        val parts = buildList {
            val activeHyp = map.hypotheses.count { it.status != HypothesisStatus.DISMISSED }
            if (activeHyp > 0) add(if (activeHyp == 1) "1 hipótesis" else "$activeHyp hipótesis")
            if (map.tensions.isNotEmpty()) add(if (map.tensions.size == 1) "1 tensión" else "${map.tensions.size} tensiones")
            if (map.weeklyQuestion.isNotBlank()) add("pregunta semanal")
            val extras = map.openThreads.size + map.pastRoots.size + map.futureValues.size + map.preferredMetaphors.size
            if (isEmpty() && extras > 0) add("$extras notas")
        }
        if (parts.isEmpty()) "Aún vacío · puedes verlo y editarlo aquí" else parts.joinToString(" · ")
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable { expanded = !expanded }
                .padding(vertical = 6.dp)
                .testTag("thinking_map_toggle_btn"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Mapa de pensamiento",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = LoraFontFamily,
                        fontWeight = FontWeight.Medium
                    ),
                    color = CreamText
                )
                Text(
                    text = summaryLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = MistText.copy(alpha = 0.78f)
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = if (expanded) "Contraer mapa de pensamiento" else "Abrir mapa de pensamiento",
                tint = MistText.copy(alpha = 0.78f)
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (autoUpdateEnabled) "Anotar ideas automáticamente" else "Preguntarme antes de anotar",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = CreamText.copy(alpha = 0.92f)
                        )
                        Text(
                            text = if (autoUpdateEnabled) {
                                "Se actualiza solo y aquí puedes corregirlo"
                            } else {
                                "Te preguntaré antes de guardar algo nuevo"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = DimMistText
                        )
                    }
                    Switch(
                        checked = autoUpdateEnabled,
                        onCheckedChange = onToggleAutoUpdate,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CreamText,
                            checkedTrackColor = SagePrimary.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier.testTag("thinking_map_auto_switch")
                    )
                }

                EditorialRule(alpha = 0.12f)

                // Weekly question
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Pregunta semanal",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = AmberAccent.copy(alpha = 0.90f),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { showEditWeekly = true },
                            modifier = Modifier.testTag("thinking_map_edit_weekly_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Editar pregunta semanal",
                                tint = AmberAccent.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (map.weeklyQuestion.isNotBlank()) {
                            IconButton(
                                onClick = onClearWeeklyQuestion,
                                modifier = Modifier.testTag("thinking_map_clear_weekly_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Quitar pregunta semanal",
                                    tint = MistText.copy(alpha = 0.70f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = map.weeklyQuestion.ifBlank { "Aún no hay nada aquí." },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = LoraFontFamily,
                            fontStyle = FontStyle.Italic,
                            lineHeight = 19.sp
                        ),
                        color = if (map.weeklyQuestion.isNotBlank()) CreamText.copy(alpha = 0.90f) else DimMistText
                    )
                }

                EditorialRule(alpha = 0.12f)

                // Active tensions
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SectionTitleWithAdd(
                        title = "Tensiones activas",
                        addContentDescription = "Agregar tensión",
                        onAdd = { showAddTension = true }
                    )
                    if (map.tensions.isEmpty()) {
                        Text(
                            text = "Aún no hay nada aquí.",
                            style = MaterialTheme.typography.labelSmall,
                            color = DimMistText
                        )
                    } else {
                        map.tensions.forEach { tension ->
                            TensionRow(tension = tension, onDelete = { onDeleteTension(tension.id) })
                        }
                    }
                }

                EditorialRule(alpha = 0.12f)

                // Hypotheses (with reversible status cycling even from CONFIRMED)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionTitleWithAdd(
                        title = "Hipótesis en observación",
                        addContentDescription = "Agregar hipótesis",
                        onAdd = { showAddHypothesis = true }
                    )
                    if (map.hypotheses.isEmpty()) {
                        Text(
                            text = "Aún no hay nada aquí.",
                            style = MaterialTheme.typography.labelSmall,
                            color = DimMistText
                        )
                    } else {
                        map.hypotheses.forEachIndexed { idx, hyp ->
                            HypothesisRow(
                                hypothesis = hyp,
                                onUpdateStatus = { next -> onUpdateHypothesisStatus(hyp.id, next) },
                                onEdit = { editingHypothesis = hyp },
                                onDelete = { onDeleteHypothesis(hyp.id) }
                            )
                            if (idx < map.hypotheses.lastIndex) {
                                EditorialRule(alpha = 0.08f)
                            }
                        }
                    }
                }

                CompactMapList(
                    title = "Temas abiertos",
                    items = map.openThreads,
                    sectionKey = "openThreads",
                    onRemove = onRemoveListItem
                )
                CompactMapList(
                    title = "Raíces del pasado",
                    items = map.pastRoots,
                    sectionKey = "pastRoots",
                    onRemove = onRemoveListItem
                )
                CompactMapList(
                    title = "Valores y rumbo futuro",
                    items = map.futureValues,
                    sectionKey = "futureValues",
                    onRemove = onRemoveListItem
                )
                CompactMapList(
                    title = "Metáforas que ayudaron",
                    items = map.preferredMetaphors,
                    sectionKey = "preferredMetaphors",
                    onRemove = onRemoveListItem
                )
                CompactMapList(
                    title = "Cómo entiendes mejor",
                    items = map.communicationNotes,
                    sectionKey = "communicationNotes",
                    onRemove = onRemoveListItem
                )
            }
        }
    }

    editingHypothesis?.let { target ->
        EditHypothesisDialog(
            target = target,
            onDismiss = { editingHypothesis = null },
            onSave = { text, evo -> onEditHypothesis(target.id, text, evo) }
        )
    }

    if (showAddHypothesis) {
        AddHypothesisDialog(
            onDismiss = { showAddHypothesis = false },
            onSave = onAddHypothesis
        )
    }

    if (showAddTension) {
        AddTensionDialog(
            onDismiss = { showAddTension = false },
            onSave = onAddTension
        )
    }

    if (showEditWeekly) {
        EditWeeklyQuestionDialog(
            initial = map.weeklyQuestion,
            onDismiss = { showEditWeekly = false },
            onSave = onUpdateWeeklyQuestion
        )
    }
}

@Composable
private fun SectionTitleWithAdd(
    title: String,
    addContentDescription: String,
    onAdd: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = SagePrimary,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onAdd) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = addContentDescription,
                tint = SagePrimary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun TensionRow(tension: ActiveTension, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "«${tension.poleA}»  ↔  «${tension.poleB}»",
                style = MaterialTheme.typography.bodySmall,
                color = CreamText.copy(alpha = 0.90f)
            )
            if (tension.contextNote.isNotBlank()) {
                Text(
                    text = tension.contextNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = DimMistText
                )
            }
        }
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Borrar tensión",
                tint = MistText.copy(alpha = 0.65f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun HypothesisRow(
    hypothesis: ThinkingHypothesis,
    onUpdateStatus: (HypothesisStatus) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val badgeColor = when (hypothesis.status) {
        HypothesisStatus.CONFIRMED -> SagePrimary
        HypothesisStatus.PROVISIONAL -> AmberAccent.copy(alpha = 0.88f)
        HypothesisStatus.DISMISSED -> DimMistText
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "${hypothesis.timeHorizon.replaceFirstChar { it.uppercase() }} · ${hypothesis.status.label}",
                style = MaterialTheme.typography.labelSmall,
                color = badgeColor,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Editar hipótesis",
                    tint = MistText.copy(alpha = 0.72f),
                    modifier = Modifier.size(16.dp)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Borrar hipótesis",
                    tint = MistText.copy(alpha = 0.62f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Text(
            text = hypothesis.text,
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
            color = CreamText.copy(alpha = if (hypothesis.status == HypothesisStatus.DISMISSED) 0.50f else 0.90f)
        )
        if (hypothesis.evolutionNote.isNotBlank()) {
            Text(
                text = "Antes → ahora: ${hypothesis.evolutionNote}",
                style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                color = MistText.copy(alpha = 0.78f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            when (hypothesis.status) {
                HypothesisStatus.PROVISIONAL -> {
                    StatusTextAction("Sí va por ahí", SagePrimary, showCheck = true) {
                        onUpdateStatus(HypothesisStatus.CONFIRMED)
                    }
                    StatusTextAction("Descartar", MistText.copy(alpha = 0.72f)) {
                        onUpdateStatus(HypothesisStatus.DISMISSED)
                    }
                }
                HypothesisStatus.CONFIRMED -> {
                    StatusTextAction("Revisar", MistText.copy(alpha = 0.78f)) {
                        onUpdateStatus(HypothesisStatus.PROVISIONAL)
                    }
                    StatusTextAction("Descartar", MistText.copy(alpha = 0.66f)) {
                        onUpdateStatus(HypothesisStatus.DISMISSED)
                    }
                }
                HypothesisStatus.DISMISSED -> {
                    StatusTextAction("Retomar", AmberAccent.copy(alpha = 0.85f)) {
                        onUpdateStatus(HypothesisStatus.PROVISIONAL)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusTextAction(
    label: String,
    color: androidx.compose.ui.graphics.Color,
    showCheck: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .padding(end = 6.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (showCheck) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
            }
            Text(label, style = MaterialTheme.typography.labelSmall, color = color)
        }
    }
}

@Composable
private fun CompactMapList(
    title: String,
    items: List<String>,
    sectionKey: String,
    onRemove: (String, String) -> Unit
) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        EditorialRule(alpha = 0.12f)
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = MistText.copy(alpha = 0.90f),
            modifier = Modifier.padding(top = 6.dp)
        )
        items.forEach { item ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "· $item",
                    style = MaterialTheme.typography.bodySmall,
                    color = CreamText.copy(alpha = 0.85f),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onRemove(sectionKey, item) }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Quitar elemento",
                        tint = MistText.copy(alpha = 0.58f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
