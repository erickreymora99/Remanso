package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.domain.ThinkingHypothesis
import com.example.ui.screens.remansoFieldColors
import com.example.ui.theme.CreamText
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.MidnightGlassStrong
import com.example.ui.theme.MistText
import com.example.ui.theme.SagePrimary

@Composable
internal fun EditHypothesisDialog(
    target: ThinkingHypothesis,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var textDraft by remember(target.id) { mutableStateOf(target.text) }
    var evoDraft by remember(target.id) { mutableStateOf(target.evolutionNote) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightGlassStrong,
        title = {
            Text(
                "Editar idea",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = LoraFontFamily),
                color = CreamText
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = textDraft,
                    onValueChange = { textDraft = it },
                    label = { Text("Qué notaste") },
                    colors = remansoFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = evoDraft,
                    onValueChange = { evoDraft = it },
                    label = { Text("Cómo cambió antes → ahora (opcional)") },
                    colors = remansoFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (textDraft.isNotBlank()) onSave(textDraft.trim(), evoDraft.trim())
                    onDismiss()
                },
                modifier = Modifier.height(48.dp)
            ) { Text("Guardar", color = SagePrimary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("Cancelar", color = MistText)
            }
        }
    )
}

@Composable
internal fun AddHypothesisDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightGlassStrong,
        title = {
            Text(
                "Añadir idea",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = LoraFontFamily),
                color = CreamText
            )
        },
        text = {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                label = { Text("Algo que notas sobre cómo piensas") },
                colors = remansoFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (draft.isNotBlank()) onSave(draft.trim())
                    onDismiss()
                },
                modifier = Modifier.height(48.dp)
            ) { Text("Guardar", color = SagePrimary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("Cancelar", color = MistText)
            }
        }
    )
}

@Composable
internal fun AddTensionDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var poleA by remember { mutableStateOf("") }
    var poleB by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightGlassStrong,
        title = {
            Text(
                "Añadir tensión",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = LoraFontFamily),
                color = CreamText
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = poleA,
                    onValueChange = { poleA = it },
                    label = { Text("Un lado (ej. quiero parar)") },
                    colors = remansoFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = poleB,
                    onValueChange = { poleB = it },
                    label = { Text("El otro lado (ej. temo quedarme atrás)") },
                    colors = remansoFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (poleA.isNotBlank() && poleB.isNotBlank()) onSave(poleA.trim(), poleB.trim())
                    onDismiss()
                },
                modifier = Modifier.height(48.dp)
            ) { Text("Guardar", color = SagePrimary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("Cancelar", color = MistText)
            }
        }
    )
}

@Composable
internal fun EditWeeklyQuestionDialog(
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var draft by remember(initial) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightGlassStrong,
        title = {
            Text(
                "Pregunta semanal",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = LoraFontFamily),
                color = CreamText
            )
        },
        text = {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                label = { Text("Una pregunta para observar con calma") },
                colors = remansoFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(draft.trim())
                    onDismiss()
                },
                modifier = Modifier.height(48.dp)
            ) { Text("Guardar", color = SagePrimary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("Cancelar", color = MistText)
            }
        }
    )
}
