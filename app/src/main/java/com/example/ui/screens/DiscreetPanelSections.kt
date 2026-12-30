package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AutoBackupStatus
import com.example.data.BackdropStyle
import com.example.data.CompanionPace
import com.example.data.RemansoSettings
import com.example.data.ReplyLength
import com.example.data.ThemeMode
import com.example.security.BiometricHelper
import com.example.domain.MemoryChapters
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CreamText
import com.example.ui.theme.DimMistText
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.MidnightCanvas
import com.example.ui.theme.MidnightDeep
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MidnightSurfaceHigh
import com.example.ui.theme.MistText
import com.example.ui.theme.OledBlackNight
import com.example.ui.theme.RemansoTokens
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SagePrimary
import com.example.ui.theme.WarmCare
import java.util.Calendar

@Composable
fun MemoryEditorContent(
    settings: RemansoSettings,
    onUpdateUserName: (String) -> Unit = {},
    onUpdateCompanionPace: (CompanionPace) -> Unit = {},
    onUpdateReplyLength: (ReplyLength) -> Unit = {},
    onUpdatePreferredDomains: (String) -> Unit = {},
    onUpdateAutoSpeakReplies: (Boolean) -> Unit = {},
    onStartNewConversation: () -> Unit = {},
    onUpdateShareSummary: (Boolean) -> Unit,
    onUpdateShareSensitive: (Boolean) -> Unit,
    onSaveMemory: (String, String) -> Unit
) {
    val parsed = remember(settings.memorySummary) { MemoryChapters.parse(settings.memorySummary) }
    var userNameDraft by remember(settings.userName) { mutableStateOf(settings.userName) }
    var domainsDraft by remember(settings.preferredDomains) { mutableStateOf(settings.preferredDomains) }
    var identity by remember(parsed.identity) { mutableStateOf(parsed.identity) }
    var moment by remember(parsed.moment) { mutableStateOf(parsed.moment) }
    var goals by remember(parsed.goals) { mutableStateOf(parsed.goals) }
    var health by remember(parsed.health) { mutableStateOf(parsed.health) }
    var sensitive by remember(settings.sensitiveBlock) { mutableStateOf(settings.sensitiveBlock) }
    var expandedChapter by remember { mutableStateOf("moment") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Cómo llamarte",
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = LoraFontFamily,
                fontWeight = FontWeight.Medium
            ),
            color = CreamText
        )
        OutlinedTextField(
            value = userNameDraft,
            onValueChange = {
                val clean = it.take(60)
                userNameDraft = clean
                onUpdateUserName(clean)
            },
            placeholder = { Text("Opcional · tu nombre o apodo") },
            singleLine = true,
            colors = remansoFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_user_name_input")
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Ritmo de conversación",
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = LoraFontFamily,
                fontWeight = FontWeight.Medium
            ),
            color = CreamText
        )
        Text(
            text = settings.companionPace.subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = DimMistText
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompanionPace.entries.forEach { option ->
                val isSelected = settings.companionPace == option
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) AmberAccent.copy(alpha = 0.16f)
                            else MidnightSurfaceHigh.copy(alpha = 0.22f)
                        )
                        .semantics { selected = isSelected }
                        .clickable(role = Role.Button) { onUpdateCompanionPace(option) }
                        .testTag("companion_pace_${option.key}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (isSelected) CreamText else MistText.copy(alpha = 0.78f),
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .width(if (isSelected) 18.dp else 0.dp)
                                .height(1.5.dp)
                                .clip(CircleShape)
                                .background(AmberAccent.copy(alpha = 0.85f))
                        )
                    }
                }
            }
        }
    }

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
            text = settings.replyLength.subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = DimMistText
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReplyLength.entries.forEach { option ->
                val isSelected = settings.replyLength == option
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) AmberAccent.copy(alpha = 0.16f)
                            else MidnightSurfaceHigh.copy(alpha = 0.22f)
                        )
                        .semantics { selected = isSelected }
                        .clickable(role = Role.Button) { onUpdateReplyLength(option) }
                        .testTag("reply_length_${option.key}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (isSelected) CreamText else MistText.copy(alpha = 0.78f),
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .width(if (isSelected) 18.dp else 0.dp)
                                .height(1.5.dp)
                                .clip(CircleShape)
                                .background(AmberAccent.copy(alpha = 0.85f))
                        )
                    }
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Analogías y temas cercanos",
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = LoraFontFamily,
                fontWeight = FontWeight.Medium
            ),
            color = CreamText
        )
        Text(
            text = "Separados por comas (ej. naturaleza, cocina, deporte, música)",
            style = MaterialTheme.typography.labelSmall,
            color = DimMistText
        )
        OutlinedTextField(
            value = domainsDraft,
            onValueChange = {
                domainsDraft = it.take(180)
                onUpdatePreferredDomains(domainsDraft)
            },
            placeholder = { Text("Opcional · para ejemplos más claros") },
            singleLine = true,
            colors = remansoFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_preferred_domains_input")
        )
    }

    SwitchRow(
        label = "Leer respuestas en voz alta",
        sub = "Además de responder con voz cuando usas el micrófono",
        checked = settings.autoSpeakReplies,
        onCheckedChange = onUpdateAutoSpeakReplies
    )

    TextButton(
        onClick = onStartNewConversation,
        modifier = Modifier
            .height(48.dp)
            .testTag("settings_new_conversation_btn")
    ) {
        Text("Empezar nueva conversación (sin borrar el historial)", color = AmberAccent)
    }

    EditorialRule(alpha = 0.10f)

    SwitchRow(
        label = "Usar mi contexto al conversar",
        sub = "Puedes apagarlo cuando prefieras empezar una charla desde cero",
        checked = settings.shareSummaryWithAi,
        onCheckedChange = onUpdateShareSummary
    )

    ChapterFieldRow(
        key = "identity",
        title = "Sobre mí y mis intereses",
        subtitle = "Quién eres, a qué te dedicas y lo que disfrutas hacer",
        value = identity,
        onValueChange = { identity = it },
        expanded = expandedChapter == "identity",
        onToggle = { expandedChapter = if (expandedChapter == "identity") "" else "identity" }
    )
    ChapterFieldRow(
        key = "moment",
        title = "Momento actual",
        subtitle = "Cómo vienes ahora, ritmo de vida y lo que pesa",
        value = moment,
        onValueChange = { moment = it },
        expanded = expandedChapter == "moment",
        onToggle = { expandedChapter = if (expandedChapter == "moment") "" else "moment" }
    )
    ChapterFieldRow(
        key = "goals",
        title = "Cómo prefiero que me acompañen",
        subtitle = "Qué te da aire y qué tono prefieres evitar",
        value = goals,
        onValueChange = { goals = it },
        expanded = expandedChapter == "goals",
        onToggle = { expandedChapter = if (expandedChapter == "goals") "" else "goals" }
    )
    ChapterFieldRow(
        key = "health",
        title = "Notas para consulta médica",
        subtitle = "Descanso y preguntas para tu médico",
        value = health,
        onValueChange = { health = it },
        expanded = expandedChapter == "health",
        onToggle = { expandedChapter = if (expandedChapter == "health") "" else "health" }
    )

    EditorialRule(alpha = 0.10f)

    ChapterFieldRow(
        key = "sensitive",
        title = "Notas íntimas (solo en tu teléfono)",
        subtitle = if (settings.shareSensitiveWithAi) "Compartiéndose al conversar" else "Guardadas únicamente aquí",
        value = sensitive,
        onValueChange = { sensitive = it },
        expanded = expandedChapter == "sensitive",
        onToggle = { expandedChapter = if (expandedChapter == "sensitive") "" else "sensitive" },
        accentColor = WarmCare
    )

    SwitchRow(
        label = "Incluir notas íntimas en la charla",
        sub = "Apagado por defecto: se quedan únicamente guardadas en este teléfono",
        checked = settings.shareSensitiveWithAi,
        onCheckedChange = onUpdateShareSensitive
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(
            onClick = {
                sensitive = ""
                val composed = MemoryChapters(identity, moment, goals, health).compose()
                onSaveMemory(composed, "")
            },
            modifier = Modifier.height(48.dp)
        ) {
            Text("Borrar sensible", color = WarmCare)
        }
        Button(
            onClick = {
                val composed = MemoryChapters(identity, moment, goals, health).compose()
                onSaveMemory(composed, sensitive)
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SageContainer, contentColor = CreamText),
            modifier = Modifier.height(48.dp).testTag("save_memory_chapters_btn")
        ) {
            Text("Guardar capítulos")
        }
    }
}

@Composable
private fun ChapterFieldRow(
    key: String,
    title: String,
    subtitle: String,
    value: String,
    onValueChange: (String) -> Unit,
    expanded: Boolean,
    onToggle: () -> Unit,
    accentColor: Color = AmberAccent
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (expanded) MidnightSurfaceHigh.copy(alpha = 0.30f) else MidnightSurfaceHigh.copy(alpha = 0.14f))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clickable { onToggle() }
                .testTag("memory_chapter_$key"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = LoraFontFamily,
                        fontWeight = FontWeight.Medium
                    ),
                    color = CreamText,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = DimMistText,
                    maxLines = 1
                )
            }
            Text(
                text = if (expanded) "Cerrar" else "Editar",
                style = MaterialTheme.typography.labelSmall,
                color = accentColor.copy(alpha = 0.90f)
            )
        }
        AnimatedVisibility(visible = expanded) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                minLines = 3,
                maxLines = 7,
                colors = remansoFieldColors(),
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
            )
        }
    }
}

@Composable
fun EnvironmentAndAnchorsContent(
    settings: RemansoSettings,
    ambientLightLux: Float = -1f,
    onUpdateThemeMode: (ThemeMode) -> Unit = {},
    onUpdateBackdrop: (BackdropStyle) -> Unit,
    onUpdateAmbientMotion: (Boolean) -> Unit,
    onUpdateBatterySaver: (Boolean) -> Unit,
    onUpdateAmbientLightOptIn: (Boolean) -> Unit = {},
    onToggleMorningLight: (Boolean) -> Unit,
    onToggleSleepDim: (Boolean) -> Unit
) {
    val currentHour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val resolvedNow = RemansoTokens.resolveBackdropForHour(settings.backdrop, currentHour)
    val phaseLabel = RemansoTokens.circadianPhaseLabel(currentHour)

    // Sleek editorial appearance selector (Night / Warm daylight paper / Auto by hour)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Apariencia",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = CreamText.copy(alpha = 0.92f)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            ThemeMode.entries.forEach { mode ->
                val active = settings.themeMode == mode
                Column(
                    modifier = Modifier
                        .height(48.dp)
                        .semantics { selected = active }
                        .clickable(role = Role.Tab) { onUpdateThemeMode(mode) }
                        .testTag("theme_mode_${mode.key}"),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = if (active) LoraFontFamily else MaterialTheme.typography.labelMedium.fontFamily,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (active) CreamText else DimMistText,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(if (active) 22.dp else 0.dp)
                            .height(1.8.dp)
                            .clip(CircleShape)
                            .background(AmberAccent.copy(alpha = 0.90f))
                    )
                }
            }
        }
    }

    Text(
        text = if (settings.batterySaver) {
            "Ahorro OLED activo (pantalla negra pura)."
        } else {
            "Ahora se muestra: ${resolvedNow.label} · $phaseLabel"
        },
        style = MaterialTheme.typography.labelSmall,
        color = AmberAccent.copy(alpha = 0.88f)
    )

    // Featured AUTO row with painted dawn-to-midnight gradient swatch
    val autoSelected = settings.backdrop == BackdropStyle.AUTO
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (autoSelected) SageContainer.copy(alpha = 0.45f)
                else MidnightSurfaceHigh.copy(alpha = 0.25f)
            )
            .border(
                width = if (autoSelected) 1.dp else 0.6.dp,
                color = if (autoSelected) SagePrimary.copy(alpha = 0.72f) else MistText.copy(alpha = 0.14f),
                shape = RoundedCornerShape(16.dp)
            )
            .semantics { selected = autoSelected }
            .clickable(role = Role.Button) { onUpdateBackdrop(BackdropStyle.AUTO) }
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("backdrop_auto_btn"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFC89B6E),
                            Color(0xFF3E615B),
                            Color(0xFF9C727E),
                            MidnightDeep,
                            Color(0xFF0A0D18)
                        )
                    )
                )
                .border(0.6.dp, CreamText.copy(alpha = 0.22f), RoundedCornerShape(10.dp))
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Según la hora del día",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = CreamText,
                maxLines = 1
            )
            Text(
                text = "Amanecer, lluvia, atardecer, noche y madrugada",
                style = MaterialTheme.typography.labelSmall,
                color = DimMistText,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (autoSelected) AmberAccent else Color.Transparent)
        )
    }

    // 3×2 painted mini swatches for manual scenes (real artwork thumbnails)
    val manualStyles = listOf(
        BackdropStyle.AMANECER,
        BackdropStyle.CALMA,
        BackdropStyle.ATARDECER,
        BackdropStyle.NOCTURNO,
        BackdropStyle.MADRUGADA,
        BackdropStyle.SOLIDO
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        manualStyles.chunked(2).forEach { rowItems ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                rowItems.forEach { bg ->
                    val isSelected = settings.backdrop == bg
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) SageContainer.copy(alpha = 0.45f)
                                else MidnightSurfaceHigh.copy(alpha = 0.22f)
                            )
                            .border(
                                width = if (isSelected) 1.dp else 0.6.dp,
                                color = if (isSelected) SagePrimary.copy(alpha = 0.72f) else MistText.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .semantics { selected = isSelected }
                            .clickable(role = Role.Button) { onUpdateBackdrop(bg) }
                            .padding(horizontal = 10.dp)
                            .testTag("backdrop_${bg.key}_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BackdropSwatch(style = bg)
                        Text(
                            text = bg.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isSelected) CreamText else MistText,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(2.dp))
    EditorialRule(alpha = 0.10f)

    SwitchRow(
        label = "Movimiento sutil del fondo",
        sub = "Se desacelera solo de noche o si marcas cansancio o tensión; respeta la opción del sistema",
        checked = settings.ambientMotionEnabled,
        onCheckedChange = onUpdateAmbientMotion
    )
    SwitchRow(
        label = "Modo apagón / ahorro OLED",
        sub = "Fondo oscuro puro sin imágenes para ahorrar batería",
        checked = settings.batterySaver,
        onCheckedChange = onUpdateBatterySaver
    )
    SwitchRow(
        label = "Aviso suave: luz natural (08:00)",
        sub = "Recordatorio silencioso local para iniciar la mañana",
        checked = settings.checkinReminderEnabled,
        onCheckedChange = onToggleMorningLight
    )
    SwitchRow(
        label = "Aviso suave: bajar la luz (21:30)",
        sub = "Te acompaña a preparar el descanso sin pantallas intensas",
        checked = settings.sleepReminderEnabled,
        onCheckedChange = onToggleSleepDim
    )
    val lightSub = when {
        !settings.ambientLightOptIn -> "Apagado por defecto. Si lo enciendes, el tema Automático baja a oscuro en cuartos tenues"
        ambientLightLux < 0f -> "Activo · esperando lectura del sensor"
        ambientLightLux < 15f -> "Cuarto tenue · manteniendo modo noche"
        ambientLightLux < 120f -> "Interior suave · siguiendo la hora"
        else -> "Luz natural o clara · siguiendo la hora"
    }
    SwitchRow(
        label = "Ajustar tema con luz ambiente",
        sub = lightSub,
        checked = settings.ambientLightOptIn,
        onCheckedChange = onUpdateAmbientLightOptIn
    )
}

@Composable
private fun BackdropSwatch(style: BackdropStyle) {
    val drawableRes = when (style) {
        BackdropStyle.AMANECER -> R.drawable.img_bg_amanecer
        BackdropStyle.CALMA -> R.drawable.img_bg_calma
        BackdropStyle.ATARDECER -> R.drawable.img_bg_atardecer
        BackdropStyle.NOCTURNO -> R.drawable.img_bg_nocturno
        BackdropStyle.MADRUGADA -> R.drawable.img_bg_madrugada
        else -> null
    }
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .border(0.6.dp, CreamText.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
    ) {
        if (drawableRes != null) {
            Image(
                painter = painterResource(drawableRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(listOf(MidnightCanvas, OledBlackNight))
                    )
            )
        }
    }
}

@Composable
fun PrivacyAndSupportContent(
    settings: RemansoSettings,
    autoBackupStatus: AutoBackupStatus = AutoBackupStatus(),
    onUpdateFlagSecure: (Boolean) -> Unit,
    onUpdateBiometricEnabled: (Boolean) -> Unit = {},
    onUpdateAutoBackupEnabled: (Boolean) -> Unit = {},
    onRunAutoBackupNow: () -> Unit = {},
    onRestoreLatestAutoBackup: () -> Unit = {},
    onSaveContact: (String, String, String) -> Unit,
    onOpenPinDialog: () -> Unit,
    onImportProfile: () -> Unit = {},
    onExportProfile: () -> Unit = {},
    onExportJson: () -> Unit,
    onExportEncrypted: () -> Unit,
    onRestoreBackup: () -> Unit,
    onShowDiagnostics: () -> Unit,
    onRequestWipe: () -> Unit
) {
    val context = LocalContext.current
    val biometricAvailable = remember(context) { BiometricHelper.canAuthenticateBiometric(context) }
    var confirmAutoRestore by remember { mutableStateOf(false) }
    var name by remember(settings.trustedContactName) { mutableStateOf(settings.trustedContactName) }
    var phone by remember(settings.trustedContactPhone) { mutableStateOf(settings.trustedContactPhone) }
    var emergency by remember(settings.emergencyNumber) { mutableStateOf(settings.emergencyNumber) }

    SwitchRow(
        label = "Bloquear capturas y vista previa",
        sub = "Opcional en tu teléfono (pone en negro grabaciones y visores)",
        checked = settings.flagSecureEnabled,
        onCheckedChange = onUpdateFlagSecure
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Nombre de confianza") },
            colors = remansoFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Teléfono") },
                colors = remansoFieldColors(),
                modifier = Modifier.weight(1.2f)
            )
            OutlinedTextField(
                value = emergency,
                onValueChange = { emergency = it },
                label = { Text("Línea crisis") },
                colors = remansoFieldColors(),
                modifier = Modifier.weight(0.8f)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(
                onClick = { onSaveContact(name, phone, emergency) },
                modifier = Modifier.height(48.dp)
            ) {
                Text("Guardar contacto de apoyo", color = SagePrimary)
            }
        }
    }

    EditorialRule(alpha = 0.12f)

    // Clean single-line editorial hairline rows in plain human Spanish
    Column(modifier = Modifier.fillMaxWidth()) {
        EditorialActionRow(
            label = if (settings.isPinEnabled) "Cambiar llave de entrada" else "Activar llave de entrada",
            detail = if (settings.isPinEnabled) "Activa · 4 dígitos" else "4 dígitos",
            icon = Icons.Rounded.Lock,
            onClick = onOpenPinDialog
        )
        if (settings.isPinEnabled && biometricAvailable) {
            SwitchRow(
                label = "Abrir con huella o rostro",
                sub = "Desbloqueo rápido junto a tu PIN de 4 dígitos",
                checked = settings.biometricEnabled,
                onCheckedChange = onUpdateBiometricEnabled,
                modifier = Modifier.testTag("toggle_biometric_unlock")
            )
        }
        SwitchRow(
            label = "Copia automática cifrada",
            sub = "En este teléfono · ${autoBackupStatus.formattedDate()}",
            checked = settings.autoBackupEnabled,
            onCheckedChange = onUpdateAutoBackupEnabled,
            modifier = Modifier.testTag("toggle_auto_backup")
        )
        EditorialActionRow(
            label = "Respaldar ahora",
            detail = if (autoBackupStatus.hasBackup) "${autoBackupStatus.snapshotCount} guardadas" else "Crear",
            icon = Icons.Rounded.Restore,
            accent = SagePrimary,
            modifier = Modifier.testTag("auto_backup_now_btn"),
            onClick = onRunAutoBackupNow
        )
        if (autoBackupStatus.hasBackup) {
            EditorialActionRow(
                label = "Restaurar última copia automática",
                detail = autoBackupStatus.formattedDate(),
                icon = Icons.Rounded.History,
                accent = AmberAccent,
                modifier = Modifier.testTag("auto_backup_restore_btn"),
                onClick = { confirmAutoRestore = true }
            )
        }
        if (confirmAutoRestore) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { confirmAutoRestore = false },
                containerColor = MidnightSurfaceHigh,
                title = { Text("¿Restaurar última copia?", color = CreamText) },
                text = {
                    Text(
                        "Se recuperará tu historia guardada el ${autoBackupStatus.formattedDate()}.",
                        color = MistText
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            confirmAutoRestore = false
                            onRestoreLatestAutoBackup()
                        }
                    ) {
                        Text("Restaurar", color = SagePrimary)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmAutoRestore = false }) {
                        Text("Cancelar", color = DimMistText)
                    }
                }
            )
        }
        EditorialActionRow(
            label = "Exportar copia protegida",
            detail = "Con contraseña",
            icon = Icons.Rounded.Key,
            accent = AmberAccent,
            onClick = onExportEncrypted
        )
        EditorialActionRow(
            label = "Recuperar desde archivo",
            detail = "Copia guardada",
            icon = Icons.Rounded.Restore,
            accent = SagePrimary,
            modifier = Modifier.testTag("panel_restore_backup_btn"),
            onClick = onRestoreBackup
        )
        Spacer(modifier = Modifier.height(6.dp))
        EditorialActionRow(
            label = "Borrar todo de este teléfono",
            icon = Icons.Rounded.DeleteOutline,
            accent = WarmCare,
            showBottomRule = false,
            onClick = onRequestWipe
        )
    }
}

@Composable
private fun SwitchRow(
    label: String,
    sub: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = CreamText)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = DimMistText)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CreamText,
                checkedTrackColor = SagePrimary.copy(alpha = 0.58f),
                uncheckedThumbColor = MistText.copy(alpha = 0.72f),
                uncheckedTrackColor = MidnightSurfaceHigh.copy(alpha = 0.55f),
                uncheckedBorderColor = MistText.copy(alpha = 0.22f)
            )
        )
    }
}

@Composable
fun PinSetupDialog(
    isEnabled: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurface,
        title = {
            Text(
                text = if (isEnabled) "PIN local" else "Crear PIN local",
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = LoraFontFamily),
                color = CreamText
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Protege la entrada en este teléfono con 4 dígitos.", style = MaterialTheme.typography.bodySmall, color = MistText)
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pin = it },
                    label = { Text("Nuevo PIN (4 dígitos)") },
                    visualTransformation = PasswordVisualTransformation(),
                    colors = remansoFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(pin) },
                enabled = pin.length == 4
            ) { Text("Guardar PIN", color = SagePrimary) }
        },
        dismissButton = {
            Row {
                if (isEnabled) {
                    TextButton(onClick = { onSave("") }) { Text("Quitar PIN", color = WarmCare) }
                }
                TextButton(onClick = onDismiss) { Text("Cancelar", color = MistText) }
            }
        }
    )
}
