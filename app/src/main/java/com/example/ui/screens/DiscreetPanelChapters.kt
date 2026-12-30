package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.GeminiCompanion
import com.example.audio.AdaptiveSoundMode
import com.example.audio.AudioCacheState
import com.example.audio.AudioUiState
import com.example.audio.NoiseBedType
import com.example.audio.NoiseBedUiState
import com.example.data.AutoBackupStatus
import com.example.data.BackdropStyle
import com.example.data.BookItem
import com.example.data.CompanionPace
import com.example.data.DailyEntry
import com.example.data.GroundedAnchor
import com.example.data.PublicDomainQuote
import com.example.data.RemansoSettings
import com.example.data.ReplyLength
import com.example.data.ScreeningResult
import com.example.data.ThemeMode
import com.example.domain.CircadianReport
import com.example.domain.HypothesisStatus
import com.example.domain.LivingThinkingMap
import com.example.domain.PersonalMapReport
import com.example.domain.SundayLetter
import com.example.ui.components.ActogramChart
import com.example.ui.components.EmotionalDensityMap
import com.example.ui.components.LivingThinkingMapSection
import com.example.ui.components.MonthlyScoreChart
import com.example.ui.components.SundayLetterSection
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CreamText
import com.example.ui.theme.DimMistText
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.MistText
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SagePrimary
import java.util.Locale

@Composable
internal fun NotebookChapterContent(
    rehearsalSubtitle: String = "Práctica, música o charla",
    circadianReport: CircadianReport,
    dailyEntries: List<DailyEntry>,
    personalMap: PersonalMapReport?,
    sundayLetter: SundayLetter?,
    sundayPolishOverride: String?,
    isPolishingSunday: Boolean,
    weeklyQuestion: String = "",
    groundedAnchors: List<GroundedAnchor>,
    screenings: List<ScreeningResult>,
    onPolishSundayLetter: () -> Unit,
    onReflectSundayLetter: (String) -> Unit,
    onOpenRehearsalDesk: () -> Unit,
    onOpenClinicalGuide: () -> Unit,
    onOpenDecompressPause: () -> Unit = {},
    onOpenEveningClosure: () -> Unit = {},
    onSaveAnchor: (String) -> Unit,
    onDeleteAnchor: (String) -> Unit,
    onStartScreening: (String) -> Unit,
    onSavePdf: () -> Unit,
    onSharePdf: () -> Unit,
    onPreviewSummary: () -> Unit
) {
    var anchorDraft by remember { mutableStateOf("") }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        sundayLetter?.let { letter ->
            SundayLetterSection(
                letter = letter,
                polishedOverride = sundayPolishOverride,
                isPolishing = isPolishingSunday,
                weeklyQuestion = weeklyQuestion,
                onPolish = onPolishSundayLetter,
                onReflectInChat = onReflectSundayLetter
            )
        }

        EditorialActionRow(
            label = "Preparar un momento",
            detail = rehearsalSubtitle,
            icon = Icons.Rounded.GraphicEq,
            accent = AmberAccent,
            modifier = Modifier.testTag("panel_open_rehearsal_btn"),
            onClick = onOpenRehearsalDesk
        )
        EditorialActionRow(
            label = "Pausa de descompresión",
            detail = "2, 5 o 10 min con sonido suave",
            icon = Icons.Rounded.Timer,
            accent = SagePrimary,
            modifier = Modifier.testTag("panel_open_decompress_btn"),
            onClick = onOpenDecompressPause
        )
        EditorialActionRow(
            label = "Cierre del día",
            detail = "3 toques · soltar el ruido y descansar",
            icon = Icons.Rounded.NightlightRound,
            accent = AmberAccent,
            modifier = Modifier.testTag("panel_open_closure_btn"),
            onClick = onOpenEveningClosure
        )
        EditorialActionRow(
            label = "Guía de situaciones",
            detail = "Ansiedad, insomnio, saturación y más",
            icon = Icons.Rounded.MedicalServices,
            accent = SagePrimary,
            showBottomRule = false,
            modifier = Modifier.testTag("panel_open_clinical_guide_btn"),
            onClick = onOpenClinicalGuide
        )

        val avgLabel = if (circadianReport.avgSleepHours > 0f) {
            String.format(Locale.US, "%.1f h", circadianReport.avgSleepHours)
        } else {
            "—"
        }
        val regLabel = circadianReport.regularityScore?.let { "$it" } ?: "—"
        val sdLabel = circadianReport.wakeStdDevMinutes?.let { "±$it m" } ?: "≥3 d"

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            MonographStat(
                label = "Sueño medio",
                value = avgLabel,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .width(0.6.dp)
                    .height(42.dp)
                    .background(MistText.copy(alpha = 0.16f))
            )
            MonographStat(
                label = "Regularidad",
                value = regLabel,
                unit = if (circadianReport.regularityScore != null) "/100" else null,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp)
            )
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .width(0.6.dp)
                    .height(42.dp)
                    .background(MistText.copy(alpha = 0.16f))
            )
            MonographStat(
                label = "Despertar",
                value = sdLabel,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp)
            )
        }

        EditorialRule(alpha = 0.12f)

        var selectedChartTab by remember { mutableIntStateOf(0) }
        val chartTabs = listOf("Actograma", "Ritmo", "Atlas")
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                chartTabs.forEachIndexed { idx, label ->
                    val active = selectedChartTab == idx
                    Column(
                        modifier = Modifier
                            .widthIn(min = 48.dp)
                            .height(48.dp)
                            .semantics { selected = active }
                            .clickable(role = Role.Tab) { selectedChartTab = idx }
                            .testTag("chart_tab_$idx"),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = if (active) LoraFontFamily else MaterialTheme.typography.labelLarge.fontFamily,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (active) CreamText else DimMistText,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .width(if (active) 20.dp else 0.dp)
                                .height(1.8.dp)
                                .clip(CircleShape)
                                .background(AmberAccent.copy(alpha = 0.85f))
                        )
                    }
                }
            }
            AnimatedContent(
                targetState = selectedChartTab,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                label = "notebook_chart_switch"
            ) { tab ->
                when (tab) {
                    0 -> ActogramChart(report = circadianReport, entries = dailyEntries)
                    1 -> MonthlyScoreChart(entries = dailyEntries)
                    else -> EmotionalDensityMap(report = circadianReport)
                }
            }
        }

        circadianReport.intraSubjectNote?.let { note ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(AmberAccent.copy(alpha = 0.65f))
                )
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = LoraFontFamily,
                        fontStyle = FontStyle.Italic,
                        lineHeight = 19.sp
                    ),
                    color = CreamText.copy(alpha = 0.90f),
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }

        if (personalMap != null && (personalMap.multiDayMomentumNote != null ||
                personalMap.effectiveReliefs.isNotEmpty() ||
                personalMap.heaviestWeekday != null ||
                personalMap.consultationQuestions.isNotEmpty())
        ) {
            EditorialRule(alpha = 0.12f)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                EditorialChapterHeader(
                    title = "Mapa de lo que observamos",
                    subtitle = "Conexiones tranquilas sacadas solo de tus notas"
                )
                personalMap.multiDayMomentumNote?.let { momentum ->
                    Text(
                        text = momentum,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = LoraFontFamily,
                            fontStyle = FontStyle.Italic,
                            lineHeight = 19.sp
                        ),
                        color = CreamText.copy(alpha = 0.88f)
                    )
                }
                if (personalMap.heaviestWeekday != null && personalMap.calmestWeekday != null) {
                    Text(
                        text = "Días más calmos cerca de ${personalMap.calmestWeekday}; días con más peso cerca de ${personalMap.heaviestWeekday}.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MistText.copy(alpha = 0.82f)
                    )
                }
                if (personalMap.effectiveReliefs.isNotEmpty()) {
                    Text(
                        text = "Lo que sí te dio aire",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = SagePrimary
                    )
                    personalMap.effectiveReliefs.forEach { relief ->
                        Text(
                            text = "· $relief",
                            style = MaterialTheme.typography.bodySmall,
                            color = CreamText.copy(alpha = 0.88f)
                        )
                    }
                }
                if (personalMap.consultationQuestions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Preguntas listas para tu próxima consulta",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = AmberAccent.copy(alpha = 0.90f)
                    )
                    personalMap.consultationQuestions.forEach { q ->
                        Text(
                            text = "• $q",
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                            color = MistText.copy(alpha = 0.88f)
                        )
                    }
                }
            }
        }

        EditorialRule(alpha = 0.12f)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            EditorialChapterHeader(
                title = "Tus palabras en días claros",
                subtitle = "Frases tuyas que eliges guardar; Remanso puede recordarlas con tacto cuando se nuble"
            )
            groundedAnchors.forEach { anchor ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "«${anchor.text}»",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = LoraFontFamily,
                            fontStyle = FontStyle.Italic,
                            lineHeight = 18.sp
                        ),
                        color = CreamText.copy(alpha = 0.90f),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onDeleteAnchor(anchor.id) }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Quitar frase guardada",
                            tint = DimMistText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = anchorDraft,
                    onValueChange = { anchorDraft = it },
                    placeholder = { Text("Escribe algo que hoy ves claro…", style = MaterialTheme.typography.bodySmall) },
                    colors = remansoFieldColors(),
                    maxLines = 2,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    enabled = anchorDraft.isNotBlank(),
                    onClick = {
                        onSaveAnchor(anchorDraft)
                        anchorDraft = ""
                    },
                    modifier = Modifier.testTag("panel_add_anchor_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = "Guardar frase de calma",
                        tint = if (anchorDraft.isNotBlank()) AmberAccent else DimMistText,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }

        EditorialRule(alpha = 0.12f)

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            EditorialChapterHeader(
                title = "Chequeo opcional",
                subtitle = screenings.firstOrNull()?.let { "Último registro: ${it.type} (${it.score} pts)" }
                    ?: "Solo si quieres una referencia rápida"
            )
            Spacer(modifier = Modifier.height(6.dp))
            EditorialActionRow(
                label = "Ánimo (PHQ-9)",
                detail = screenings.firstOrNull { it.type == "PHQ9" }?.let { "${it.score} pts" } ?: "Empezar",
                icon = Icons.Rounded.Assessment,
                onClick = { onStartScreening("PHQ9") }
            )
            EditorialActionRow(
                label = "Tensión (GAD-7)",
                detail = screenings.firstOrNull { it.type == "GAD7" }?.let { "${it.score} pts" } ?: "Empezar",
                icon = Icons.Rounded.Assessment,
                showBottomRule = false,
                onClick = { onStartScreening("GAD7") }
            )
        }

        EditorialRule(alpha = 0.12f)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            EditorialChapterHeader(
                title = "Resumen para consulta",
                subtitle = "Una página clara para llevar cuando tú decidas"
            )
            Spacer(modifier = Modifier.height(2.dp))
            Button(
                onClick = onSharePdf,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SageContainer,
                    contentColor = CreamText
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("panel_share_pdf_btn")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Compartir resumen PDF", maxLines = 1)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                TextButton(
                    onClick = onSavePdf,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("panel_save_pdf_btn")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = CreamText.copy(alpha = 0.88f), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Guardar PDF", color = CreamText.copy(alpha = 0.90f), style = MaterialTheme.typography.labelMedium)
                }
                TextButton(
                    onClick = onPreviewSummary,
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = SagePrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Leer texto", color = SagePrimary, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
internal fun RefugeChapterContent(
    audioState: AudioUiState,
    noiseBedState: NoiseBedUiState,
    audioCacheState: AudioCacheState,
    selectedSoundMode: AdaptiveSoundMode,
    isDiscoveringAudio: Boolean,
    likedUrls: Set<String>,
    aiMusicSuggestions: List<GeminiCompanion.MusicSuggestion>,
    isLoadingMusicAi: Boolean,
    quote: PublicDomainQuote,
    books: List<BookItem>,
    isLoadingBookAi: Boolean,
    onSelectSoundMode: (AdaptiveSoundMode) -> Unit,
    onPlayAdaptiveRadio: () -> Unit,
    onSkipNextTrack: () -> Unit,
    onLikeCurrentTrack: () -> Unit,
    onDislikeCurrentTrack: () -> Unit,
    onToggleCacheCurrentTrack: () -> Unit,
    onClearAudioCache: () -> Unit,
    onToggleNoiseBed: (NoiseBedType) -> Unit,
    onSetNoiseBedVolume: (Float) -> Unit,
    autoAtmosphereEnabled: Boolean = true,
    onToggleAutoAtmosphere: (Boolean) -> Unit = {},
    onPickAudio: () -> Unit,
    onToggleAudioPlayPause: () -> Unit,
    onSetAudioVolume: (Float) -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    onClearCustomAudio: () -> Unit,
    onRequestMusicSuggestions: (String) -> Unit,
    onNextQuote: () -> Unit,
    onReflectQuote: (PublicDomainQuote) -> Unit,
    onRequestBookSuggestion: () -> Unit,
    onAddBook: (String, String, String) -> Unit,
    onCycleBookStatus: (BookItem) -> Unit,
    onDeleteBook: (Long) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        AdaptiveAudioStudio(
            audioState = audioState,
            noiseBedState = noiseBedState,
            audioCacheState = audioCacheState,
            selectedSoundMode = selectedSoundMode,
            isDiscoveringAudio = isDiscoveringAudio,
            likedUrls = likedUrls,
            aiMusicSuggestions = aiMusicSuggestions,
            isLoadingMusicAi = isLoadingMusicAi,
            onSelectSoundMode = onSelectSoundMode,
            onPlayAdaptiveRadio = onPlayAdaptiveRadio,
            onSkipNextTrack = onSkipNextTrack,
            onLikeCurrentTrack = onLikeCurrentTrack,
            onDislikeCurrentTrack = onDislikeCurrentTrack,
            onToggleCacheCurrentTrack = onToggleCacheCurrentTrack,
            onClearAudioCache = onClearAudioCache,
            onToggleNoiseBed = onToggleNoiseBed,
            onSetNoiseBedVolume = onSetNoiseBedVolume,
            autoAtmosphereEnabled = autoAtmosphereEnabled,
            onToggleAutoAtmosphere = onToggleAutoAtmosphere,
            onPickAudio = onPickAudio,
            onToggleAudioPlayPause = onToggleAudioPlayPause,
            onSetAudioVolume = onSetAudioVolume,
            onSetSleepTimer = onSetSleepTimer,
            onClearCustomAudio = onClearCustomAudio,
            onRequestMusicSuggestions = onRequestMusicSuggestions
        )

        EditorialRule(alpha = 0.13f)

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            EditorialChapterHeader(
                title = "Una pausa para leer",
                subtitle = "Citas libres e ideas breves"
            )
            LibrarySectionCard(
                quote = quote,
                books = books,
                isLoadingBookAi = isLoadingBookAi,
                onNextQuote = onNextQuote,
                onReflectQuote = onReflectQuote,
                onRequestBookSuggestion = onRequestBookSuggestion,
                onAddBook = onAddBook,
                onCycleBookStatus = onCycleBookStatus,
                onDeleteBook = onDeleteBook
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
internal fun SettingsChapterContent(
    settings: RemansoSettings,
    ambientLightLux: Float = -1f,
    onUpdateBackdrop: (BackdropStyle) -> Unit,
    onUpdateThemeMode: (ThemeMode) -> Unit = {},
    onUpdateAmbientMotion: (Boolean) -> Unit,
    onUpdateBatterySaver: (Boolean) -> Unit,
    onUpdateAmbientLightOptIn: (Boolean) -> Unit = {},
    onToggleMorningLight: (Boolean) -> Unit,
    onToggleSleepDim: (Boolean) -> Unit,
    onUpdateUserName: (String) -> Unit = {},
    onUpdateCompanionPace: (CompanionPace) -> Unit = {},
    onUpdateReplyLength: (ReplyLength) -> Unit = {},
    onUpdatePreferredDomains: (String) -> Unit = {},
    onUpdateAutoSpeakReplies: (Boolean) -> Unit = {},
    onStartNewConversation: () -> Unit = {},
    onUpdateShareSummary: (Boolean) -> Unit,
    onUpdateShareSensitive: (Boolean) -> Unit,
    onUpdateMemory: (String, String) -> Unit,
    thinkingMap: LivingThinkingMap = LivingThinkingMap(),
    onToggleAutoUpdateThinkingMap: (Boolean) -> Unit = {},
    onUpdateHypothesisStatus: (String, HypothesisStatus) -> Unit = { _, _ -> },
    onEditHypothesis: (String, String, String) -> Unit = { _, _, _ -> },
    onDeleteHypothesis: (String) -> Unit = {},
    onAddHypothesis: (String) -> Unit = {},
    onAddTension: (String, String) -> Unit = { _, _ -> },
    onDeleteTension: (String) -> Unit = {},
    onUpdateWeeklyQuestion: (String) -> Unit = {},
    onClearWeeklyQuestion: () -> Unit = {},
    onRemoveThinkingListItem: (String, String) -> Unit = { _, _ -> },
    autoBackupStatus: AutoBackupStatus = AutoBackupStatus(),
    onUpdateFlagSecure: (Boolean) -> Unit,
    onUpdateBiometricEnabled: (Boolean) -> Unit = {},
    onUpdateAutoBackupEnabled: (Boolean) -> Unit = {},
    onRunAutoBackupNow: () -> Unit = {},
    onRestoreLatestAutoBackup: () -> Unit = {},
    onUpdateSupportContact: (String, String, String) -> Unit,
    onOpenPinDialog: () -> Unit,
    onImportProfile: () -> Unit = {},
    onExportProfile: () -> Unit = {},
    onExportJson: () -> Unit,
    onExportEncrypted: () -> Unit,
    onRestoreBackup: () -> Unit,
    onShowDiagnostics: () -> Unit,
    onRequestWipe: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            EditorialChapterHeader(
                title = "Atmósfera y luz",
                subtitle = "El fondo acompaña la hora real de tu teléfono sin deslumbrarte"
            )
            EnvironmentAndAnchorsContent(
                settings = settings,
                ambientLightLux = ambientLightLux,
                onUpdateBackdrop = onUpdateBackdrop,
                onUpdateThemeMode = onUpdateThemeMode,
                onUpdateAmbientMotion = onUpdateAmbientMotion,
                onUpdateBatterySaver = onUpdateBatterySaver,
                onUpdateAmbientLightOptIn = onUpdateAmbientLightOptIn,
                onToggleMorningLight = onToggleMorningLight,
                onToggleSleepDim = onToggleSleepDim
            )
        }

        EditorialRule(alpha = 0.13f)

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            EditorialChapterHeader(
                title = "Lo que Remanso recuerda",
                subtitle = "Puedes editarlo o mantener tus notas más íntimas solo en este teléfono"
            )
            MemoryEditorContent(
                settings = settings,
                onUpdateUserName = onUpdateUserName,
                onUpdateCompanionPace = onUpdateCompanionPace,
                onUpdateReplyLength = onUpdateReplyLength,
                onUpdatePreferredDomains = onUpdatePreferredDomains,
                onUpdateAutoSpeakReplies = onUpdateAutoSpeakReplies,
                onStartNewConversation = onStartNewConversation,
                onUpdateShareSummary = onUpdateShareSummary,
                onUpdateShareSensitive = onUpdateShareSensitive,
                onSaveMemory = onUpdateMemory
            )
            Spacer(modifier = Modifier.height(6.dp))
            LivingThinkingMapSection(
                map = thinkingMap,
                autoUpdateEnabled = settings.autoUpdateThinkingMap,
                onToggleAutoUpdate = onToggleAutoUpdateThinkingMap,
                onUpdateHypothesisStatus = onUpdateHypothesisStatus,
                onEditHypothesis = onEditHypothesis,
                onDeleteHypothesis = onDeleteHypothesis,
                onAddHypothesis = onAddHypothesis,
                onAddTension = onAddTension,
                onDeleteTension = onDeleteTension,
                onUpdateWeeklyQuestion = onUpdateWeeklyQuestion,
                onClearWeeklyQuestion = onClearWeeklyQuestion,
                onRemoveListItem = onRemoveThinkingListItem
            )
        }

        EditorialRule(alpha = 0.13f)

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            EditorialChapterHeader(
                title = "Privacidad y copias",
                subtitle = "Llave local, resguardo con clave y contacto de confianza"
            )
            PrivacyAndSupportContent(
                settings = settings,
                autoBackupStatus = autoBackupStatus,
                onUpdateFlagSecure = onUpdateFlagSecure,
                onUpdateBiometricEnabled = onUpdateBiometricEnabled,
                onUpdateAutoBackupEnabled = onUpdateAutoBackupEnabled,
                onRunAutoBackupNow = onRunAutoBackupNow,
                onRestoreLatestAutoBackup = onRestoreLatestAutoBackup,
                onSaveContact = onUpdateSupportContact,
                onOpenPinDialog = onOpenPinDialog,
                onImportProfile = onImportProfile,
                onExportProfile = onExportProfile,
                onExportJson = onExportJson,
                onExportEncrypted = onExportEncrypted,
                onRestoreBackup = onRestoreBackup,
                onShowDiagnostics = onShowDiagnostics,
                onRequestWipe = onRequestWipe
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun MonographStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    unit: String? = null
) {
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = DimMistText,
            maxLines = 1
        )
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = LoraFontFamily,
                    fontSize = 24.sp
                ),
                color = CreamText,
                maxLines = 1
            )
            if (unit != null) {
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelSmall,
                    color = DimMistText,
                    modifier = Modifier.padding(start = 2.dp, bottom = 4.dp)
                )
            }
        }
    }
}

internal fun resolveDisplayName(context: Context, uri: Uri): String {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        } ?: "Audio propio"
    } catch (_: Exception) {
        "Audio propio"
    }
}
