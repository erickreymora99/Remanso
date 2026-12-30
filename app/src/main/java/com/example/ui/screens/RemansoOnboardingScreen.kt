package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.CancellationException
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CompanionPace
import com.example.data.ReplyLength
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

private val DOMAIN_SUGGESTIONS = listOf(
    "música",
    "naturaleza",
    "lectura",
    "cocina",
    "deporte",
    "cine",
    "arquitectura",
    "agua",
    "viajes",
    "tecnología"
)

private data class EmergencyPreset(
    val country: String,
    val label: String,
    val number: String
)

private val EMERGENCY_PRESETS = listOf(
    EmergencyPreset("México", "Emergencias MX", "911"),
    EmergencyPreset("España", "Línea 024 ES", "024"),
    EmergencyPreset("Colombia", "Línea 106 CO", "106"),
    EmergencyPreset("Argentina", "Línea 135 AR", "135"),
    EmergencyPreset("Chile", "Línea *4141 CL", "*4141"),
    EmergencyPreset("EE.UU.", "Línea 988 US", "988"),
    EmergencyPreset("Otro", "Emergencias", "911")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemansoOnboardingScreen(
    onImportProfile: (String) -> Boolean,
    onComplete: (
        userName: String,
        pace: CompanionPace,
        replyLength: ReplyLength,
        preferredDomains: String,
        emergencyLabel: String,
        emergencyNumber: String
    ) -> Unit
) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(0) }
    var userName by remember { mutableStateOf("") }
    var pace by remember { mutableStateOf(CompanionPace.EQUILIBRADO) }
    var replyLength by remember { mutableStateOf(ReplyLength.BALANCED) }
    var selectedDomains by remember { mutableStateOf(setOf<String>()) }
    var emergencyPreset by remember { mutableStateOf(EMERGENCY_PRESETS.last()) }
    var customEmergency by remember { mutableStateOf("911") }

    val profileImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val raw = context.contentResolver
                    .openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                if (!raw.isNullOrBlank()) {
                    onImportProfile(raw)
                }
            } catch (_: Exception) {
            }
        }
    }

    var backProgress by remember { mutableStateOf(0f) }
    PredictiveBackHandler(enabled = step > 0) { progress ->
        try {
            progress.collect { event ->
                backProgress = event.progress.coerceIn(0f, 1f)
            }
            step = 0
            backProgress = 0f
        } catch (_: CancellationException) {
            backProgress = 0f
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationX = backProgress * 28f
                alpha = 1f - backProgress * 0.14f
            }
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MidnightCanvas.copy(alpha = 0.24f),
                        MidnightDeep.copy(alpha = 0.72f)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Steady progress indicator with fixed left back slot so dashes never jump
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.CenterStart) {
                    if (step > 0) {
                        IconButton(
                            onClick = { step = 0 },
                            modifier = Modifier.testTag("onboarding_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Volver",
                                tint = MistText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    repeat(2) { idx ->
                        val active = idx == step
                        Box(
                            modifier = Modifier
                                .width(if (active) 24.dp else 8.dp)
                                .height(2.5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) AmberAccent else MistText.copy(alpha = 0.24f)
                                )
                        )
                    }
                }
                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.CenterEnd) {
                    Text(
                        text = "${step + 1} / 2",
                        style = MaterialTheme.typography.labelSmall,
                        color = DimMistText
                    )
                }
            }

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally { (it * 0.10f * dir).toInt() } + fadeIn()) togetherWith
                        (slideOutHorizontally { (-it * 0.08f * dir).toInt() } + fadeOut())
                },
                label = "onboarding_step"
            ) { currentStep ->
                if (currentStep == 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "TU CUADERNO TRANQUILO",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
                                color = AmberAccent.copy(alpha = 0.88f)
                            )
                            Text(
                                text = "Remanso",
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = LoraFontFamily,
                                    fontSize = 36.sp,
                                    lineHeight = 42.sp
                                ),
                                color = CreamText
                            )
                        }
                        Text(
                            text = "Un lugar para pensar en voz baja, registrar cómo descansas y conversar sin prisa.",
                            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 25.sp),
                            color = MistText.copy(alpha = 0.92f)
                        )
                        Text(
                            text = "Todo lo que guardas se queda en este teléfono, cifrado en privado. Remanso no sustituye atención médica ni psicológica.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontStyle = FontStyle.Italic,
                                lineHeight = 19.sp
                            ),
                            color = DimMistText
                        )

                        EditorialRule(alpha = 0.12f)

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "¿Cómo te gustaría que te llame? (opcional)",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = LoraFontFamily,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = CreamText
                            )
                            OutlinedTextField(
                                value = userName,
                                onValueChange = { if (it.length <= 60) userName = it },
                                placeholder = {
                                    Text(
                                        "Tu nombre o apodo",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                },
                                singleLine = true,
                                colors = remansoFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_name_input")
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Button(
                            onClick = { step = 1 },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SageContainer,
                                contentColor = CreamText
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("onboarding_continue_btn")
                        ) {
                            Text("Continuar", fontWeight = FontWeight.Medium)
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            TextButton(
                                onClick = {
                                    profileImportLauncher.launch(arrayOf("application/json", "*/*"))
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("onboarding_import_profile_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.UploadFile,
                                    contentDescription = null,
                                    tint = AmberAccent.copy(alpha = 0.88f),
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Cargar un perfil guardado",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontStyle = FontStyle.Italic
                                    ),
                                    color = AmberAccent.copy(alpha = 0.90f)
                                )
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        Text(
                            text = "A tu medida",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = LoraFontFamily,
                                fontSize = 28.sp
                            ),
                            color = CreamText
                        )
                        Text(
                            text = "Puedes cambiar cualquiera de estas preferencias cuando quieras en el panel discreto.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DimMistText
                        )

                        // Companion pace
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Tono de conversación",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = LoraFontFamily,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = CreamText
                            )
                            Text(
                                text = pace.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = DimMistText
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CompanionPace.entries.forEach { option ->
                                    SelectionPill(
                                        label = option.label,
                                        selected = pace == option,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("onboarding_pace_${option.key}"),
                                        onClick = { pace = option }
                                    )
                                }
                            }
                        }

                        // Reply length
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Extensión de las respuestas",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = LoraFontFamily,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = CreamText
                            )
                            Text(
                                text = replyLength.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = DimMistText
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ReplyLength.entries.forEach { option ->
                                    SelectionPill(
                                        label = option.label,
                                        selected = replyLength == option,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("onboarding_length_${option.key}"),
                                        onClick = { replyLength = option }
                                    )
                                }
                            }
                        }

                        // Metaphor / interest domains
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Temas que te sirven para explicar o ejemplificar",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = LoraFontFamily,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = CreamText
                            )
                            Text(
                                text = "Opcional · Si algo no queda claro, Remanso usará analogías cercanas a ti.",
                                style = MaterialTheme.typography.labelSmall,
                                color = DimMistText
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DOMAIN_SUGGESTIONS.forEach { domain ->
                                    val isSelected = domain in selectedDomains
                                    val label = domain.replaceFirstChar { it.uppercase() }
                                    SelectionPill(
                                        label = label,
                                        selected = isSelected,
                                        horizontalPadding = 14,
                                        onClick = {
                                            selectedDomains = if (isSelected) {
                                                selectedDomains - domain
                                            } else {
                                                selectedDomains + domain
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        // Country emergency line
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Línea de apoyo según tu país",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = LoraFontFamily,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = CreamText
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                EMERGENCY_PRESETS.forEach { preset ->
                                    val active = emergencyPreset == preset
                                    SelectionPill(
                                        label = "${preset.country} · ${preset.number}",
                                        selected = active,
                                        horizontalPadding = 12,
                                        onClick = {
                                            emergencyPreset = preset
                                            customEmergency = preset.number
                                        }
                                    )
                                }
                            }
                            if (emergencyPreset.country == "Otro") {
                                OutlinedTextField(
                                    value = customEmergency,
                                    onValueChange = { if (it.length <= 16) customEmergency = it },
                                    label = { Text("Número local de emergencia o crisis") },
                                    singleLine = true,
                                    colors = remansoFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Button(
                            onClick = {
                                val resolvedNumber = if (emergencyPreset.country == "Otro") {
                                    customEmergency.trim().ifBlank { "911" }
                                } else {
                                    emergencyPreset.number
                                }
                                onComplete(
                                    userName.trim(),
                                    pace,
                                    replyLength,
                                    selectedDomains.joinToString(", "),
                                    emergencyPreset.label,
                                    resolvedNumber
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SageContainer,
                                contentColor = CreamText
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("onboarding_finish_btn")
                        ) {
                            Text("Entrar a Remanso", fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionPill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    horizontalPadding: Int = 8,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) AmberAccent.copy(alpha = 0.16f)
                else MidnightSurfaceHigh.copy(alpha = 0.16f)
            )
            .semantics { this.selected = selected }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = horizontalPadding.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (selected) CreamText else MistText.copy(alpha = 0.84f),
            maxLines = 1
        )
        if (selected) {
            Spacer(modifier = Modifier.height(3.dp))
            Box(
                modifier = Modifier
                    .width(18.dp)
                    .height(1.5.dp)
                    .clip(CircleShape)
                    .background(AmberAccent.copy(alpha = 0.80f))
            )
        }
    }
}
