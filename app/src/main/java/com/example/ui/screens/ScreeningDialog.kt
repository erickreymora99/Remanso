package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CreamText
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MidnightSurfaceHigh
import com.example.ui.theme.MistText
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SagePrimary
import com.example.ui.theme.SubtleOutline

private val PHQ9_QUESTIONS = listOf(
    "Poco interés o placer en hacer cosas",
    "Sentirme desanimado, deprimido o sin esperanza",
    "Problemas para dormirme, mantener el sueño o dormir demasiado",
    "Sentirme cansado o con poca energía",
    "Falta de apetito o comer en exceso",
    "Sentirme mal conmigo mismo o como un fracaso",
    "Dificultad para concentrarme en cosas cotidianas",
    "Moverme o hablar más lento de lo habitual, o muy inquieto",
    "Pensamientos de que estaría mejor sin estar o de hacerme daño"
)

private val GAD7_QUESTIONS = listOf(
    "Sentirme nervioso, ansioso o con los nervios de punta",
    "No poder parar o controlar la preocupación",
    "Preocuparme demasiado por distintas cosas",
    "Dificultad para relajarme",
    "Estar tan inquieto que cuesta permanecer tranquilo",
    "Molestarme o irritarme con facilidad",
    "Sentir miedo como si algo malo pudiera pasar"
)

private val SCALE_OPTIONS = listOf(
    0 to "Nunca",
    1 to "Varios días",
    2 to "Más de la mitad",
    3 to "Casi diario"
)

@Composable
fun ScreeningDialog(
    type: String,
    onDismiss: () -> Unit,
    onComplete: (List<Int>) -> Unit
) {
    val questions = if (type == "PHQ9") PHQ9_QUESTIONS else GAD7_QUESTIONS
    val answers = remember(type) { mutableStateListOf(*Array<Int?>(questions.size) { null }) }
    val answeredCount = answers.count { it != null }
    val allAnswered = answeredCount == questions.size

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurface,
        titleContentColor = CreamText,
        textContentColor = MistText,
        title = {
            Column {
                Text(
                    text = if (type == "PHQ9") "Cómo vengo de ánimo" else "Cómo vengo de tensión",
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = LoraFontFamily)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Un repaso tranquilo de las últimas dos semanas, solo para ti.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AmberAccent.copy(alpha = 0.88f)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                questions.forEachIndexed { idx, q ->
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "${idx + 1}. $q",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CreamText
                        )
                        if (type == "PHQ9" && idx == 8) {
                            Text(
                                text = "Si esta pregunta se siente pesada, puedes pausar un momento; no estás solo con esto.",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberAccent.copy(alpha = 0.85f)
                            )
                        }
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp)
                                    .height(0.8.dp)
                                    .background(MistText.copy(alpha = 0.22f))
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                SCALE_OPTIONS.forEach { (score, label) ->
                                    val isSelected = answers[idx] == score
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .semantics {
                                                contentDescription = "Pregunta ${idx + 1}, $score: $label"
                                                selected = isSelected
                                            }
                                            .clickable { answers[idx] = score },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(if (isSelected) 34.dp else 28.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isSelected) SageContainer else MidnightSurface
                                                )
                                                .border(
                                                    if (isSelected) 1.2.dp else 0.7.dp,
                                                    if (isSelected) AmberAccent.copy(alpha = 0.85f) else MistText.copy(alpha = 0.28f),
                                                    CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$score",
                                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = LoraFontFamily),
                                                color = if (isSelected) CreamText else MistText.copy(alpha = 0.74f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        EditorialRule(alpha = 0.10f)
                    }
                }
                Text(
                    text = "0 · Nunca   ·   1 · Varios días   ·   2 · Más de la mitad   ·   3 · Casi diario",
                    style = MaterialTheme.typography.labelSmall,
                    color = MistText.copy(alpha = 0.78f)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onComplete(answers.map { it ?: 0 }) },
                enabled = allAnswered
            ) {
                Text(
                    text = if (allAnswered) {
                        "Guardar (${answers.sumOf { it ?: 0 }})"
                    } else {
                        "Faltan ${questions.size - answeredCount}"
                    },
                    color = if (allAnswered) SagePrimary else MistText.copy(alpha = 0.5f)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = MistText)
            }
        }
    )
}
