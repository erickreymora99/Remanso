package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.R
import com.example.ai.GeminiCompanion
import com.example.audio.AdaptiveSoundMode
import com.example.audio.AudioCacheState
import com.example.audio.AudioUiState
import com.example.audio.NoiseBedType
import com.example.audio.NoiseBedUiState
import com.example.data.AutoBackupStatus
import com.example.data.BackdropStyle
import com.example.data.BookItem
import com.example.data.DailyEntry
import com.example.data.GroundedAnchor
import com.example.data.PreferencesStore
import com.example.data.PublicDomainQuote
import com.example.data.RemansoSettings
import com.example.data.ScreeningResult
import com.example.data.ThemeMode
import com.example.diagnostics.LocalDiagnostics
import com.example.domain.CircadianReport
import com.example.domain.HypothesisStatus
import com.example.domain.LivingThinkingMap
import com.example.domain.PersonalMapReport
import com.example.domain.SundayLetter
import com.example.ui.components.RemansoHaptics
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CreamText
import com.example.ui.theme.DimMistText
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.MidnightBorder
import com.example.ui.theme.MidnightCanvas
import com.example.ui.theme.MidnightDeep
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MidnightSurfaceHigh
import com.example.ui.theme.MistText
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SagePrimary
import com.example.ui.theme.WarmCare
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.io.File
import java.io.OutputStream
import java.util.Locale

private fun initialTabForSection(section: String?): Int = when (section) {
    "audio", "music", "library" -> 1
    "memory", "environment", "privacy", "support" -> 2
    "anchors" -> 0
    else -> 0
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscreetPanelSheet(
    initialSection: String?,
    asSidePane: Boolean = false,
    sidePaneWidth: Dp = 420.dp,
    settings: RemansoSettings,
    audioState: AudioUiState,
    noiseBedState: NoiseBedUiState = NoiseBedUiState(),
    audioCacheState: AudioCacheState = AudioCacheState(),
    autoBackupStatus: AutoBackupStatus = AutoBackupStatus(),
    isDiscoveringAudio: Boolean = false,
    circadianReport: CircadianReport,
    dailyEntries: List<DailyEntry> = emptyList(),
    personalMap: PersonalMapReport? = null,
    sundayLetter: SundayLetter? = null,
    sundayPolishOverride: String? = null,
    isPolishingSunday: Boolean = false,
    groundedAnchors: List<GroundedAnchor> = emptyList(),
    ambientLightLux: Float = -1f,
    screenings: List<ScreeningResult>,
    aiMusicSuggestions: List<GeminiCompanion.MusicSuggestion>,
    isLoadingMusicAi: Boolean,
    quote: PublicDomainQuote,
    books: List<BookItem>,
    isLoadingBookAi: Boolean,
    statusBanner: String? = null,
    onDismissBanner: () -> Unit = {},
    onStatusNotice: (String) -> Unit = {},
    onDismiss: () -> Unit,
    onBuildClinicalSummary: suspend () -> String,
    onBuildClinicalPdfFile: suspend () -> File,
    onWriteClinicalPdfToStream: suspend (OutputStream) -> Unit,
    onBuildExportJson: suspend () -> String,
    onBuildEncryptedBackup: suspend (String) -> String,
    onRestoreBackup: suspend (String, String?) -> Boolean,
    onStartScreening: (String) -> Unit,
    onPolishSundayLetter: () -> Unit = {},
    onReflectSundayLetter: (String) -> Unit = {},
    onOpenRehearsalDesk: () -> Unit = {},
    onOpenClinicalGuide: () -> Unit = {},
    onOpenDecompressPause: () -> Unit = {},
    onOpenEveningClosure: () -> Unit = {},
    onSaveAnchor: (String) -> Unit = {},
    onDeleteAnchor: (String) -> Unit = {},
    onSetCustomAudio: (String, String) -> Unit,
    onSelectSoundMode: (AdaptiveSoundMode) -> Unit = {},
    onPlayAdaptiveRadio: () -> Unit = {},
    onSkipNextTrack: () -> Unit = {},
    onLikeCurrentTrack: () -> Unit = {},
    onDislikeCurrentTrack: () -> Unit = {},
    onToggleCacheCurrentTrack: () -> Unit = {},
    onClearAudioCache: () -> Unit = {},
    onToggleNoiseBed: (NoiseBedType) -> Unit = {},
    onSetNoiseBedVolume: (Float) -> Unit = {},
    onToggleAutoAtmosphere: (Boolean) -> Unit = {},
    onClearCustomAudio: () -> Unit,
    onToggleAudioPlayPause: () -> Unit,
    onSetAudioVolume: (Float) -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    onRequestMusicSuggestions: (String) -> Unit,
    onNextQuote: () -> Unit,
    onReflectQuote: (PublicDomainQuote) -> Unit,
    onRequestBookSuggestion: () -> Unit,
    onAddBook: (String, String, String) -> Unit,
    onCycleBookStatus: (BookItem) -> Unit,
    onDeleteBook: (Long) -> Unit,
    onUpdateMemory: (String, String) -> Unit,
    onUpdateUserName: (String) -> Unit = {},
    onUpdateCompanionPace: (com.example.data.CompanionPace) -> Unit = {},
    onUpdateReplyLength: (com.example.data.ReplyLength) -> Unit = {},
    onUpdatePreferredDomains: (String) -> Unit = {},
    onUpdateAutoSpeakReplies: (Boolean) -> Unit = {},
    onStartNewConversation: () -> Unit = {},
    onUpdateShareSummary: (Boolean) -> Unit,
    onUpdateShareSensitive: (Boolean) -> Unit,
    onExportProfileJson: () -> String = { "{}" },
    onImportProfileJson: (String) -> Boolean = { false },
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
    onLockNow: () -> Unit,
    onUpdateBackdrop: (BackdropStyle) -> Unit,
    onUpdateThemeMode: (ThemeMode) -> Unit = {},
    onUpdateAmbientMotion: (Boolean) -> Unit,
    onUpdateBatterySaver: (Boolean) -> Unit,
    onUpdateAmbientLightOptIn: (Boolean) -> Unit = {},
    onUpdateFlagSecure: (Boolean) -> Unit,
    onUpdateBiometricEnabled: (Boolean) -> Unit = {},
    onOpenHistorySearch: () -> Unit = {},
    onUpdateAutoBackupEnabled: (Boolean) -> Unit = {},
    onRunAutoBackupNow: () -> Unit = {},
    onRestoreLatestAutoBackup: () -> Unit = {},
    onUpdateSleepReminder: (Boolean, Int, Int) -> Unit,
    onUpdateMorningLightReminder: (Boolean, Int, Int) -> Unit,
    onUpdateSupportContact: (String, String, String) -> Unit,
    onSetPin: (String) -> Unit,
    onWipeAllData: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedTab by remember(initialSection) { mutableIntStateOf(initialTabForSection(initialSection)) }
    val scrollState = rememberScrollState()

    var summaryPreview by remember { mutableStateOf<String?>(null) }
    var diagnosticsPreview by remember { mutableStateOf<String?>(null) }
    var pendingEncryptedPassphrase by remember { mutableStateOf<String?>(null) }
    var pendingRestoreContent by remember { mutableStateOf<String?>(null) }
    var showEncryptPassphraseDialog by remember { mutableStateOf(false) }
    var showRestorePassphraseDialog by remember { mutableStateOf(false) }
    var showWipeStep1 by remember { mutableStateOf(false) }
    var showWipeStep2 by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {}
            onSetCustomAudio(uri.toString(), resolveDisplayName(context, uri))
        }
    }

    val pdfSaver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                try {
                    val out = context.contentResolver.openOutputStream(uri)
                    if (out == null) {
                        onStatusNotice("No se pudo abrir el destino para guardar el PDF.")
                    } else {
                        out.use { onWriteClinicalPdfToStream(it) }
                        onStatusNotice("Resumen PDF guardado en tu teléfono.")
                    }
                } catch (_: Exception) {
                    onStatusNotice("No se pudo guardar el PDF. Intenta otra carpeta.")
                }
            }
        }
    }

    val encryptedBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        val pass = pendingEncryptedPassphrase
        pendingEncryptedPassphrase = null
        if (uri != null && !pass.isNullOrBlank()) {
            scope.launch {
                try {
                    val envelope = onBuildEncryptedBackup(pass)
                    val out = context.contentResolver.openOutputStream(uri)
                    if (out == null) {
                        onStatusNotice("No se pudo abrir el destino para la copia cifrada.")
                    } else {
                        out.use { it.write(envelope.toByteArray(Charsets.UTF_8)) }
                        onStatusNotice("Copia cifrada guardada en tu teléfono.")
                    }
                } catch (_: Exception) {
                    onStatusNotice("No se pudo guardar la copia cifrada.")
                }
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = onBuildExportJson()
                    val out = context.contentResolver.openOutputStream(uri)
                    if (out == null) {
                        onStatusNotice("No se pudo abrir el destino para exportar.")
                    } else {
                        out.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                        onStatusNotice("Copia en texto guardada en tu teléfono.")
                    }
                } catch (_: Exception) {
                    onStatusNotice("No se pudo guardar la copia en texto.")
                }
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                try {
                    val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    if (raw.isNullOrBlank()) {
                        onStatusNotice("El archivo seleccionado está vacío o no se pudo leer.")
                    } else {
                        val isEncrypted = try {
                            org.json.JSONObject(raw.trim()).optString("format") == "remanso_encrypted_backup"
                        } catch (_: Exception) {
                            false
                        }
                        if (isEncrypted) {
                            pendingRestoreContent = raw
                            showRestorePassphraseDialog = true
                        } else {
                            onRestoreBackup(raw, null)
                        }
                    }
                } catch (_: Exception) {
                    onStatusNotice("No se pudo leer el archivo de copia.")
                }
            }
        }
    }

    val profileImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                if (raw.isNullOrBlank()) {
                    onStatusNotice("El archivo de perfil está vacío o no se pudo leer.")
                } else {
                    onImportProfileJson(raw)
                }
            } catch (_: Exception) {
                onStatusNotice("No se pudo leer el archivo de perfil.")
            }
        }
    }

    val profileExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) {
            try {
                val json = onExportProfileJson()
                val out = context.contentResolver.openOutputStream(uri)
                if (out == null) {
                    onStatusNotice("No se pudo abrir el destino para exportar tu perfil.")
                } else {
                    out.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                    onStatusNotice("Perfil exportado correctamente.")
                }
            } catch (_: Exception) {
                onStatusNotice("No se pudo exportar tu perfil.")
            }
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val chapterLabels = listOf(
        stringResource(R.string.panel_tab_notebook),
        stringResource(R.string.panel_tab_refuge),
        stringResource(R.string.panel_tab_settings)
    )
    val panelTitle = stringResource(R.string.panel_title)
    val panelSubtitle = stringResource(R.string.panel_subtitle)
    val lockDesc = stringResource(R.string.cd_lock_now)
    val searchDesc = stringResource(R.string.cd_search_history)
    val closeDesc = stringResource(R.string.cd_close_panel)

    val panelBody: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (asSidePane) Modifier.fillMaxHeight() else Modifier)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MidnightCanvas.copy(alpha = if (asSidePane) 0.90f else 0.84f),
                            MidnightDeep.copy(alpha = if (asSidePane) 0.96f else 0.94f)
                        )
                    )
                )
                .then(if (asSidePane) Modifier.statusBarsPadding() else Modifier)
                .navigationBarsPadding()
        ) {
            if (!asSidePane) {
                // Whisper-quiet editorial drag handle pill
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
            }

            // Serif masthead
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 12.dp, top = if (asSidePane) 16.dp else 6.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = panelTitle,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = LoraFontFamily,
                            fontSize = 26.sp
                        ),
                        color = CreamText
                    )
                    Text(
                        text = panelSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = DimMistText
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (settings.isPinEnabled) {
                        IconButton(onClick = onLockNow, modifier = Modifier.testTag("panel_lock_now_btn")) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = lockDesc,
                                tint = AmberAccent.copy(alpha = 0.85f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    IconButton(onClick = onOpenHistorySearch, modifier = Modifier.testTag("panel_search_btn")) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = searchDesc,
                            tint = MistText.copy(alpha = 0.85f),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("panel_close_btn")) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = closeDesc,
                            tint = MistText.copy(alpha = 0.85f),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            // 3 calm chapter tabs with continuous sliding amber ink underline
            val headerRuleAlpha by animateFloatAsState(
                targetValue = if (scrollState.value > 8) 0.22f else 0.09f,
                animationSpec = tween(220),
                label = "panel_header_rule_alpha"
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                val tabSpacing = 24.dp
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val tabWidth = (maxWidth - tabSpacing * (chapterLabels.size - 1)) / chapterLabels.size
                    val indicatorOffset by animateDpAsState(
                        targetValue = (tabWidth + tabSpacing) * selectedTab,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "panel_tab_indicator"
                    )
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(tabSpacing)
                        ) {
                            chapterLabels.forEachIndexed { idx, label ->
                                val active = selectedTab == idx
                                Box(
                                    modifier = Modifier
                                        .width(tabWidth)
                                        .height(48.dp)
                                        .semantics { selected = active }
                                        .clickable(role = Role.Tab) {
                                            if (selectedTab != idx) {
                                                RemansoHaptics.compassTick(context, settings.hapticBreathing)
                                                selectedTab = idx
                                                scope.launch { scrollState.scrollTo(0) }
                                            }
                                        },
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = if (active) LoraFontFamily else MaterialTheme.typography.titleSmall.fontFamily,
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                            letterSpacing = 0.2.sp
                                        ),
                                        color = if (active) CreamText else DimMistText,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .offset(x = indicatorOffset)
                                .width(32.dp)
                                .height(2.2.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(AmberSoft, AmberAccent)
                                    )
                                )
                        )
                    }
                }
            }
            EditorialRule(alpha = headerRuleAlpha)

            androidx.compose.animation.AnimatedVisibility(
                visible = !statusBanner.isNullOrBlank(),
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(180))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 10.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    AmberAccent.copy(alpha = 0.14f),
                                    MidnightSurfaceHigh.copy(alpha = 0.22f)
                                )
                            )
                        )
                        .clickable { onDismissBanner() }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("panel_status_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(16.dp)
                            .clip(CircleShape)
                            .background(AmberAccent.copy(alpha = 0.82f))
                    )
                    Text(
                        text = statusBanner.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = CreamText.copy(alpha = 0.94f),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Scrollable chapter body with directional damped spring transitions
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        val dir = if (targetState > initialState) 1 else -1
                        (slideInHorizontally(
                            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
                        ) { w -> (w * 0.08f * dir).toInt() } + fadeIn(tween(240))) togetherWith
                            (slideOutHorizontally(tween(180)) { w -> (-w * 0.06f * dir).toInt() } + fadeOut(tween(160)))
                    },
                    label = "panel_chapter_slide"
                ) { tab ->
                    when (tab) {
                        0 -> NotebookChapterContent(
                            rehearsalSubtitle = "Reunión, charla, estudio o práctica",
                            circadianReport = circadianReport,
                            dailyEntries = dailyEntries,
                            personalMap = personalMap,
                            sundayLetter = sundayLetter,
                            sundayPolishOverride = sundayPolishOverride,
                            isPolishingSunday = isPolishingSunday,
                            weeklyQuestion = thinkingMap.weeklyQuestion,
                            groundedAnchors = groundedAnchors,
                            screenings = screenings,
                            onPolishSundayLetter = onPolishSundayLetter,
                            onReflectSundayLetter = onReflectSundayLetter,
                            onOpenRehearsalDesk = onOpenRehearsalDesk,
                            onOpenClinicalGuide = onOpenClinicalGuide,
                            onOpenDecompressPause = onOpenDecompressPause,
                            onOpenEveningClosure = onOpenEveningClosure,
                            onSaveAnchor = onSaveAnchor,
                            onDeleteAnchor = onDeleteAnchor,
                            onStartScreening = onStartScreening,
                            onSavePdf = { pdfSaver.launch("remanso_expediente_1pag.pdf") },
                            onSharePdf = {
                                scope.launch {
                                    try {
                                        val pdfFile = onBuildClinicalPdfFile()
                                        val contentUri = FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            pdfFile
                                        )
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/pdf"
                                            putExtra(Intent.EXTRA_STREAM, contentUri)
                                            putExtra(Intent.EXTRA_SUBJECT, "Resumen clínico — Remanso")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Compartir PDF clínico"))
                                    } catch (_: Exception) {
                                        onStatusNotice("No se pudo compartir el PDF en este momento.")
                                    }
                                }
                            },
                            onPreviewSummary = { scope.launch { summaryPreview = onBuildClinicalSummary() } }
                        )

                        1 -> RefugeChapterContent(
                            audioState = audioState,
                            noiseBedState = noiseBedState,
                            audioCacheState = audioCacheState,
                            selectedSoundMode = AdaptiveSoundMode.fromKey(settings.soundModeKey),
                            isDiscoveringAudio = isDiscoveringAudio,
                            likedUrls = remember(settings.likedAudioUrlsJson) {
                                PreferencesStore.decodeStringSet(settings.likedAudioUrlsJson)
                            },
                            aiMusicSuggestions = aiMusicSuggestions,
                            isLoadingMusicAi = isLoadingMusicAi,
                            quote = quote,
                            books = books,
                            isLoadingBookAi = isLoadingBookAi,
                            onSelectSoundMode = onSelectSoundMode,
                            onPlayAdaptiveRadio = onPlayAdaptiveRadio,
                            onSkipNextTrack = onSkipNextTrack,
                            onLikeCurrentTrack = onLikeCurrentTrack,
                            onDislikeCurrentTrack = onDislikeCurrentTrack,
                            onToggleCacheCurrentTrack = onToggleCacheCurrentTrack,
                            onClearAudioCache = onClearAudioCache,
                            onToggleNoiseBed = onToggleNoiseBed,
                            onSetNoiseBedVolume = onSetNoiseBedVolume,
                            autoAtmosphereEnabled = settings.autoAtmosphereEnabled,
                            onToggleAutoAtmosphere = onToggleAutoAtmosphere,
                            onPickAudio = { audioPicker.launch(arrayOf("audio/*")) },
                            onToggleAudioPlayPause = onToggleAudioPlayPause,
                            onSetAudioVolume = onSetAudioVolume,
                            onSetSleepTimer = onSetSleepTimer,
                            onClearCustomAudio = onClearCustomAudio,
                            onRequestMusicSuggestions = onRequestMusicSuggestions,
                            onNextQuote = onNextQuote,
                            onReflectQuote = onReflectQuote,
                            onRequestBookSuggestion = onRequestBookSuggestion,
                            onAddBook = onAddBook,
                            onCycleBookStatus = onCycleBookStatus,
                            onDeleteBook = onDeleteBook
                        )

                        else -> SettingsChapterContent(
                            settings = settings,
                            ambientLightLux = ambientLightLux,
                            onUpdateBackdrop = onUpdateBackdrop,
                            onUpdateThemeMode = onUpdateThemeMode,
                            onUpdateAmbientMotion = onUpdateAmbientMotion,
                            onUpdateBatterySaver = onUpdateBatterySaver,
                            onUpdateAmbientLightOptIn = onUpdateAmbientLightOptIn,
                            onToggleMorningLight = { enabled ->
                                if (enabled) ensureNotificationPermission()
                                onUpdateMorningLightReminder(enabled, settings.checkinReminderHour, settings.checkinReminderMinute)
                            },
                            onToggleSleepDim = { enabled ->
                                if (enabled) ensureNotificationPermission()
                                onUpdateSleepReminder(enabled, settings.sleepReminderHour, settings.sleepReminderMinute)
                            },
                            onUpdateUserName = onUpdateUserName,
                            onUpdateCompanionPace = onUpdateCompanionPace,
                            onUpdateReplyLength = onUpdateReplyLength,
                            onUpdatePreferredDomains = onUpdatePreferredDomains,
                            onUpdateAutoSpeakReplies = onUpdateAutoSpeakReplies,
                            onStartNewConversation = onStartNewConversation,
                            onUpdateShareSummary = onUpdateShareSummary,
                            onUpdateShareSensitive = onUpdateShareSensitive,
                            onUpdateMemory = onUpdateMemory,
                            thinkingMap = thinkingMap,
                            onToggleAutoUpdateThinkingMap = onToggleAutoUpdateThinkingMap,
                            onUpdateHypothesisStatus = onUpdateHypothesisStatus,
                            onEditHypothesis = onEditHypothesis,
                            onDeleteHypothesis = onDeleteHypothesis,
                            onAddHypothesis = onAddHypothesis,
                            onAddTension = onAddTension,
                            onDeleteTension = onDeleteTension,
                            onUpdateWeeklyQuestion = onUpdateWeeklyQuestion,
                            onClearWeeklyQuestion = onClearWeeklyQuestion,
                            onRemoveThinkingListItem = onRemoveThinkingListItem,
                            autoBackupStatus = autoBackupStatus,
                            onUpdateFlagSecure = onUpdateFlagSecure,
                            onUpdateBiometricEnabled = onUpdateBiometricEnabled,
                            onUpdateAutoBackupEnabled = onUpdateAutoBackupEnabled,
                            onRunAutoBackupNow = onRunAutoBackupNow,
                            onRestoreLatestAutoBackup = onRestoreLatestAutoBackup,
                            onUpdateSupportContact = onUpdateSupportContact,
                            onOpenPinDialog = { showPinDialog = true },
                            onImportProfile = { profileImportLauncher.launch(arrayOf("application/json", "*/*")) },
                            onExportProfile = {
                                val slug = settings.displayName.lowercase(Locale.ROOT)
                                    .filter { it.isLetterOrDigit() || it == '_' || it == '-' }
                                    .ifBlank { "remanso" }
                                profileExportLauncher.launch("${slug}_profile.json")
                            },
                            onExportJson = { exportLauncher.launch("remanso_respaldo.json") },
                            onExportEncrypted = { showEncryptPassphraseDialog = true },
                            onRestoreBackup = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                            onShowDiagnostics = { diagnosticsPreview = LocalDiagnostics.formattedReport() },
                            onRequestWipe = { showWipeStep1 = true }
                        )
                    }
                }
            }
        }
    }

    if (asSidePane) {
        var paneBackProgress by remember { mutableStateOf(0f) }
        PredictiveBackHandler(enabled = true) { progress ->
            try {
                progress.collect { event ->
                    paneBackProgress = event.progress.coerceIn(0f, 1f)
                }
                paneBackProgress = 0f
                onDismiss()
            } catch (_: CancellationException) {
                paneBackProgress = 0f
            }
        }
        Box(
            modifier = Modifier
                .width(sidePaneWidth)
                .fillMaxHeight()
                .graphicsLayer {
                    translationX = paneBackProgress * 72f
                    alpha = 1f - paneBackProgress * 0.25f
                }
                .testTag("panel_supporting_pane")
        ) {
            panelBody()
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(0.8.dp)
                    .background(MidnightBorder.copy(alpha = 0.55f))
            )
        }
    } else {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MidnightCanvas.copy(alpha = 0.86f),
            contentColor = CreamText,
            dragHandle = null
        ) {
            panelBody()
        }
    }

    if (asSidePane) {
        var paneBackProgress by remember { mutableStateOf(0f) }
        PredictiveBackHandler(enabled = true) { progress ->
            try {
                progress.collect { event ->
                    paneBackProgress = event.progress.coerceIn(0f, 1f)
                }
                paneBackProgress = 0f
                onDismiss()
            } catch (_: CancellationException) {
                paneBackProgress = 0f
            }
        }
        Box(
            modifier = Modifier
                .width(sidePaneWidth)
                .fillMaxHeight()
                .graphicsLayer {
                    translationX = paneBackProgress * 72f
                    alpha = 1f - paneBackProgress * 0.25f
                }
                .testTag("panel_supporting_pane")
        ) {
            panelBody()
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(0.8.dp)
                    .background(MidnightBorder.copy(alpha = 0.55f))
            )
        }
    } else {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MidnightCanvas.copy(alpha = 0.86f),
            contentColor = CreamText,
            dragHandle = null
        ) {
            panelBody()
        }
    }

    if (summaryPreview != null) {
        AlertDialog(
            onDismissRequest = { summaryPreview = null },
            containerColor = MidnightSurface,
            title = { Text("Resumen en texto plano", style = MaterialTheme.typography.headlineSmall.copy(fontFamily = LoraFontFamily), color = CreamText) },
            text = {
                Text(
                    text = summaryPreview.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MistText,
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            },
            confirmButton = { TextButton(onClick = { summaryPreview = null }) { Text(stringResource(R.string.action_close), color = SagePrimary) } }
        )
    }

    if (diagnosticsPreview != null) {
        AlertDialog(
            onDismissRequest = { diagnosticsPreview = null },
            containerColor = MidnightSurface,
            title = { Text("Diagnóstico local", style = MaterialTheme.typography.headlineSmall.copy(fontFamily = LoraFontFamily), color = CreamText) },
            text = {
                Text(
                    text = diagnosticsPreview.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MistText,
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            },
            confirmButton = { TextButton(onClick = { diagnosticsPreview = null }) { Text(stringResource(R.string.action_close), color = SagePrimary) } }
        )
    }

    if (showEncryptPassphraseDialog) {
        var pass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showEncryptPassphraseDialog = false },
            containerColor = MidnightSurface,
            title = { Text("Copia protegida", style = MaterialTheme.typography.headlineSmall.copy(fontFamily = LoraFontFamily), color = CreamText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Protege tu archivo con una frase secreta (mín. 8 caracteres). No la guardamos.", style = MaterialTheme.typography.bodySmall, color = MistText)
                    OutlinedTextField(
                        value = pass,
                        onValueChange = { pass = it },
                        label = { Text("Contraseña de cifrado") },
                        visualTransformation = PasswordVisualTransformation(),
                        colors = remansoFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = pass.length >= 8,
                    onClick = {
                        pendingEncryptedPassphrase = pass
                        showEncryptPassphraseDialog = false
                        encryptedBackupLauncher.launch("remanso_respaldo_cifrado.remanso.json")
                    }
                ) { Text("Elegir destino", color = SagePrimary) }
            },
            dismissButton = {
                TextButton(onClick = { showEncryptPassphraseDialog = false }) { Text("Cancelar", color = MistText) }
            }
        )
    }

    if (showRestorePassphraseDialog && pendingRestoreContent != null) {
        var restorePass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = {
                showRestorePassphraseDialog = false
                pendingRestoreContent = null
            },
            containerColor = MidnightSurface,
            title = { Text("Abrir copia cifrada", style = MaterialTheme.typography.headlineSmall.copy(fontFamily = LoraFontFamily), color = CreamText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Escribe la frase secreta con la que protegiste este respaldo. Reemplazará tus registros locales si la clave coincide.", style = MaterialTheme.typography.bodySmall, color = MistText)
                    OutlinedTextField(
                        value = restorePass,
                        onValueChange = { restorePass = it },
                        label = { Text("Contraseña de cifrado") },
                        visualTransformation = PasswordVisualTransformation(),
                        colors = remansoFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = restorePass.isNotEmpty(),
                    onClick = {
                        val content = pendingRestoreContent
                        pendingRestoreContent = null
                        showRestorePassphraseDialog = false
                        if (content != null) {
                            scope.launch { onRestoreBackup(content, restorePass) }
                        }
                    }
                ) { Text("Restaurar", color = SagePrimary) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showRestorePassphraseDialog = false
                    pendingRestoreContent = null
                }) { Text(stringResource(R.string.action_cancel), color = MistText) }
            }
        )
    }

    if (showPinDialog) {
        PinSetupDialog(
            isEnabled = settings.isPinEnabled,
            onDismiss = { showPinDialog = false },
            onSave = { newPin ->
                onSetPin(newPin)
                showPinDialog = false
            }
        )
    }

    if (showWipeStep1) {
        AlertDialog(
            onDismissRequest = { showWipeStep1 = false },
            containerColor = MidnightSurface,
            title = { Text("¿Borrar todos tus datos?", style = MaterialTheme.typography.headlineSmall.copy(fontFamily = LoraFontFamily), color = CreamText) },
            text = { Text("Esto eliminará tus mensajes, sueño, notas, música, libros y memoria local en este teléfono.", color = MistText) },
            confirmButton = {
                TextButton(onClick = {
                    showWipeStep1 = false
                    showWipeStep2 = true
                }) { Text(stringResource(R.string.action_continue), color = WarmCare) }
            },
            dismissButton = { TextButton(onClick = { showWipeStep1 = false }) { Text(stringResource(R.string.action_cancel), color = MistText) } }
        )
    }

    if (showWipeStep2) {
        AlertDialog(
            onDismissRequest = { showWipeStep2 = false },
            containerColor = MidnightSurface,
            title = { Text("Confirmación final", style = MaterialTheme.typography.headlineSmall.copy(fontFamily = LoraFontFamily), color = CreamText) },
            text = { Text("No se puede deshacer si no guardaste antes una copia cifrada o JSON.", color = MistText) },
            confirmButton = {
                TextButton(onClick = {
                    showWipeStep2 = false
                    onWipeAllData()
                }) { Text(stringResource(R.string.action_wipe_all), color = WarmCare) }
            },
            dismissButton = { TextButton(onClick = { showWipeStep2 = false }) { Text(stringResource(R.string.action_back), color = MistText) } }
        )
    }
}

