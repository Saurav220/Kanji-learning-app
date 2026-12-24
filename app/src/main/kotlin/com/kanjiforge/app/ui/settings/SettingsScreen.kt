package com.kanjiforge.app.ui.settings

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kanjiforge.app.data.backup.BackupManager
import com.kanjiforge.app.data.backup.BackupResult
import com.kanjiforge.app.domain.CardDirection
import com.kanjiforge.app.domain.CharacterFontStyle
import com.kanjiforge.app.domain.QuizPrompt
import com.kanjiforge.app.domain.ScreenOrientationMode
import com.kanjiforge.app.domain.StrokeAnimationSpeed
import com.kanjiforge.app.domain.StudyPreferences
import com.kanjiforge.app.domain.StudyStore
import com.kanjiforge.app.domain.ThemeMode
import com.kanjiforge.app.domain.displayLabel
import com.kanjiforge.app.reminders.StudyReminderReceiver
import com.kanjiforge.app.reminders.StudyReminderScheduler
import com.kanjiforge.app.ui.components.ForgeCard
import com.kanjiforge.app.ui.components.KanjiHaptic
import com.kanjiforge.app.ui.components.LocalSnackbarHostState
import com.kanjiforge.app.ui.components.LocalSpeechSpeaker
import com.kanjiforge.app.ui.components.SectionLabel
import com.kanjiforge.app.ui.components.rememberKanjiHaptics
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.time.LocalDate
import java.util.Locale
import com.kanjiforge.app.ui.icons.KanjiIcons

private enum class SettingsCategory(
    val title: String,
    val subtitle: String,
) {
    STUDY_OPTIONS("Study options", "Show romaji, simplify meanings, quiz timer, study target"),
    DISPLAY("Display settings", "Character font, theme, auto-rotate, drawing pad, accessibility"),
    GUIDED_STUDY("Guided Study settings", "Study workload, session size, quiz behavior, FSRS schedule"),
    NOTIFICATIONS("Notifications", "Study reminders, streak gating, target reached"),
    AUDIO("Audio", "Autoplay pronunciation, speech rate, TTS check"),
    BACKUP("Backup and restore", "Local JSON backup, notes import and export"),
    TROUBLESHOOTING("Troubleshooting", "Underscore blanks, animations, selective resets"),
    ABOUT("About", "Version, open data credits, offline privacy"),
}

private enum class PendingResetAction(
    val title: String,
    val message: String,
    val confirmLabel: String,
    val doneMessage: String,
) {
    CLEAR_SESSIONS(
        title = "Clear saved sessions?",
        message = "Remove your locally stored study session log. Kanji mastery levels and custom sets will not be removed.",
        confirmLabel = "Clear sessions",
        doneMessage = "Saved sessions cleared.",
    ),
    CLEAR_CONFUSIONS(
        title = "Clear confused kanji?",
        message = "Reset your recorded kanji confusion pairs from quiz mistakes.",
        confirmLabel = "Clear confusions",
        doneMessage = "Confused kanji list cleared.",
    ),
    CLEAR_RECENT_ACTIVITY(
        title = "Clear recent activity?",
        message = "Reset the shortcut history shown in the home screen Recent Activity card.",
        confirmLabel = "Clear activity",
        doneMessage = "Recent activity cleared.",
    ),
    CLEAR_NOTES(
        title = "Clear character notes?",
        message = "Delete all personal notes written on kanji and word cards. Consider exporting notes first.",
        confirmLabel = "Clear notes",
        doneMessage = "All personal notes cleared.",
    ),
    RESET_PREFERENCES(
        title = "Reset preferences?",
        message = "Restore all settings to their defaults. Your study progress, favorites, notes, and custom sets remain safe.",
        confirmLabel = "Reset preferences",
        doneMessage = "Preferences restored to defaults.",
    ),
    RESET_ALL_PROGRESS(
        title = "Reset all study data?",
        message = "Permanently clear reviews, sessions, favorites, notes, confusion pairs, and custom sets. This cannot be undone.",
        confirmLabel = "Reset all data",
        doneMessage = "All study data reset.",
    ),
}

private data class ActivePicker<T>(
    val title: String,
    val options: List<Pair<T, String>>,
    val selected: T,
    val onSelect: (T) -> Unit,
)

data class SettingsUiState(
    val preferences: StudyPreferences = StudyPreferences(),
    val lastBackupResult: BackupResult? = null,
    val pendingSnackbarResult: BackupResult? = null,
)

class SettingsViewModel(
    private val store: StudyStore,
    private val backup: BackupManager,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val lastBackupResult = MutableStateFlow<BackupResult?>(null)
    private val pendingSnackbarResult = MutableStateFlow<BackupResult?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        store.preferences,
        lastBackupResult,
        pendingSnackbarResult,
    ) { preferences, lastResult, snackbarResult ->
        SettingsUiState(
            preferences = preferences,
            lastBackupResult = lastResult,
            pendingSnackbarResult = snackbarResult,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun updatePreferences(transform: (StudyPreferences) -> StudyPreferences) {
        viewModelScope.launch { store.updatePreferences(transform) }
    }

    fun setVacationMode(enabled: Boolean) {
        viewModelScope.launch { store.setVacationMode(enabled) }
    }

    suspend fun clearConfusions() {
        store.clearConfusions()
    }

    suspend fun clearRecentActivity() {
        store.updatePreferences { it.copy(recentActivityJson = "") }
    }

    suspend fun clearSessions() {
        store.clearSessions()
    }

    suspend fun clearNotes() {
        store.clearNotes()
    }

    suspend fun resetPreferences() {
        store.resetPreferences()
    }

    suspend fun resetAllProgress() {
        store.resetAllProgress()
    }

    fun onBackupSnackbarShown() {
        pendingSnackbarResult.value = null
    }

    fun exportBackup(openStream: () -> OutputStream?) {
        runIoResult("Could not open the backup destination.") { backup.exportTo(it) }.let { block ->
            viewModelScope.launch { block(openStream) }
        }
    }

    fun importBackup(openStream: () -> InputStream?) {
        viewModelScope.launch {
            val result = withContext(ioDispatcher) {
                val stream = runCatching { openStream() }.getOrNull()
                    ?: return@withContext BackupResult(false, "Could not read the backup file.")
                backup.importFrom(stream)
            }
            lastBackupResult.value = result
            pendingSnackbarResult.value = result
        }
    }

    fun exportNotes(openStream: () -> OutputStream?) {
        viewModelScope.launch {
            val result = withContext(ioDispatcher) {
                val stream = runCatching { openStream() }.getOrNull()
                    ?: return@withContext BackupResult(false, "Could not open the notes export file.")
                backup.exportNotesTsv(stream)
            }
            lastBackupResult.value = result
            pendingSnackbarResult.value = result
        }
    }

    fun importNotes(openStream: () -> InputStream?) {
        viewModelScope.launch {
            val result = withContext(ioDispatcher) {
                val stream = runCatching { openStream() }.getOrNull()
                    ?: return@withContext BackupResult(false, "Could not read the notes file.")
                backup.importNotesTsv(stream)
            }
            lastBackupResult.value = result
            pendingSnackbarResult.value = result
        }
    }

    private fun runIoResult(
        errorMessage: String,
        action: suspend (OutputStream) -> BackupResult,
    ): suspend (() -> OutputStream?) -> Unit = { openStream ->
        val result = withContext(ioDispatcher) {
            val stream = runCatching { openStream() }.getOrNull()
                ?: return@withContext BackupResult(false, errorMessage)
            action(stream)
        }
        lastBackupResult.value = result
        pendingSnackbarResult.value = result
    }
}

@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val context = LocalContext.current
    val snackbarHost = LocalSnackbarHostState.current
    val haptics = rememberKanjiHaptics()
    val speech = LocalSpeechSpeaker.current
    val speechReady by speech.isReady.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = uiState.preferences
    val scope = rememberCoroutineScope()

    var activeCategoryName by rememberSaveable { mutableStateOf<String?>(null) }
    val activeCategory = activeCategoryName?.let { name ->
        SettingsCategory.entries.firstOrNull { it.name == name }
    }

    var activePicker by remember { mutableStateOf<ActivePicker<Any>?>(null) }
    var pendingReset by remember { mutableStateOf<PendingResetAction?>(null) }
    var editingReminderMessage by remember { mutableStateOf(false) }

    BackHandler(enabled = activeCategory != null) {
        activeCategoryName = null
    }

    val notificationPermissionGranted = remember(context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            true
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        }
    }
    var hasNotificationPermission by remember { mutableStateOf(notificationPermissionGranted) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasNotificationPermission = granted
        if (!granted) {
            viewModel.updatePreferences { it.copy(reminderEnabled = false) }
            StudyReminderScheduler.sync(context, prefs.copy(reminderEnabled = false))
            scope.launch {
                snackbarHost?.showSnackbar("Notification permission was not granted.")
            }
        } else if (prefs.reminderEnabled) {
            StudyReminderScheduler.sync(context, prefs)
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup { context.contentResolver.openOutputStream(uri) }
        }
    }
    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importBackup { context.contentResolver.openInputStream(uri) }
        }
    }
    val exportNotesLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/tab-separated-values"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportNotes { context.contentResolver.openOutputStream(uri) }
        }
    }
    val importNotesLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importNotes { context.contentResolver.openInputStream(uri) }
        }
    }

    LaunchedEffect(uiState.pendingSnackbarResult) {
        val result = uiState.pendingSnackbarResult ?: return@LaunchedEffect
        snackbarHost?.showSnackbar(result.message, duration = SnackbarDuration.Short)
        viewModel.onBackupSnackbarShown()
    }

    if (activeCategory == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            SettingsCategory.entries.forEachIndexed { index, category ->
                SettingsCategoryRow(
                    title = category.title,
                    subtitle = category.subtitle,
                    onClick = {
                        haptics(KanjiHaptic.TAP)
                        activeCategoryName = category.name
                    },
                )
                if (index < SettingsCategory.entries.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        return
    }

    val appVersion = remember(context) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0),
                ).versionName
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0).versionName
            }
        }.getOrNull().orEmpty().ifBlank { "1.0" }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    haptics(KanjiHaptic.TAP)
                    activeCategoryName = null
                },
            ) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to Settings")
            }
            Text(
                text = activeCategory.title,
                style = MaterialTheme.typography.titleLarge,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        HorizontalDivider(thickness = 0.75.dp, color = MaterialTheme.colorScheme.outlineVariant)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (activeCategory) {
                SettingsCategory.STUDY_OPTIONS -> {
                    SettingsSectionCard {
                        SettingsPickerRow(
                            title = "Default quiz focus",
                            subtitle = prefs.quizPrompt.displayLabel(),
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                activePicker = ActivePicker(
                                    title = "Default quiz focus",
                                    options = QuizPrompt.entries.map { it to it.displayLabel() },
                                    selected = prefs.quizPrompt,
                                    onSelect = { selected ->
                                        val prompt = selected as QuizPrompt
                                        viewModel.updatePreferences { it.copy(quizPrompt = prompt) }
                                    },
                                )
                            },
                        )
                        SettingsRowDivider()
                        SettingsPickerRow(
                            title = "Card prompt direction",
                            subtitle = prefs.cardDirection.displayLabel(),
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                activePicker = ActivePicker(
                                    title = "Card prompt direction",
                                    options = CardDirection.entries.map { it to it.displayLabel() },
                                    selected = prefs.cardDirection,
                                    onSelect = { selected ->
                                        val dir = selected as CardDirection
                                        viewModel.updatePreferences { it.copy(cardDirection = dir) }
                                    },
                                )
                            },
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            title = "Show romaji",
                            subtitle = "Display romaji reading tiles above kana.",
                            checked = prefs.showRomaji,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(showRomaji = enabled) }
                            },
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            title = "Simplify kanji readings",
                            subtitle = "Limit study reading tiles to key on/kun readings.",
                            checked = prefs.simplifyReadings,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(simplifyReadings = enabled) }
                            },
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            title = "Simplify kanji meanings",
                            subtitle = "Show only the primary meaning during flashcard study.",
                            checked = prefs.simplifyMeanings,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(simplifyMeanings = enabled) }
                            },
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            title = "Smart distractors",
                            subtitle = "Prioritize visually similar kanji as quiz decoys.",
                            checked = prefs.smartDistractors,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(smartDistractors = enabled) }
                            },
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            title = "Guided stroke checking",
                            subtitle = "Validate stroke order and direction during writing practice.",
                            checked = prefs.guidedStrokeCheck,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(guidedStrokeCheck = enabled) }
                            },
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            title = "Brush calligraphy style",
                            subtitle = "Render kanji stroke paths with tapered shodo brush strokes.",
                            checked = prefs.brushStyle,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(brushStyle = enabled) }
                            },
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            title = "Show furigana",
                            subtitle = "Display phonetic readings above compound kanji in sentences.",
                            checked = prefs.showFurigana,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(showFurigana = enabled) }
                            },
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            title = "Disable vibrations",
                            subtitle = "Turn off tactile haptic feedback across study and quizzes.",
                            checked = prefs.disableVibrations,
                            onCheckedChange = { enabled ->
                                viewModel.updatePreferences { it.copy(disableVibrations = enabled) }
                            },
                        )
                    }

                    SectionLabel("Daily study target")
                    SettingsSectionCard {
                        SettingsPickerRow(
                            title = "Target study time",
                            subtitle = "${prefs.dailyTargetMinutes} minutes per day",
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                activePicker = ActivePicker(
                                    title = "Daily target study time",
                                    options = listOf(5, 10, 15, 20, 30, 45, 60).map { it to "$it minutes" },
                                    selected = prefs.dailyTargetMinutes,
                                    onSelect = { selected ->
                                        val mins = selected as Int
                                        viewModel.updatePreferences { it.copy(dailyTargetMinutes = mins) }
                                    },
                                )
                            },
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            title = "Study streak requires target",
                            subtitle = "Only count days in your streak map that reach your daily target.",
                            checked = prefs.streakRequiresTarget,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(streakRequiresTarget = enabled) }
                            },
                        )
                    }

                    SectionLabel("Multiple choice quiz timer")
                    SettingsSectionCard {
                        SettingsPickerRow(
                            title = "Per-question timer",
                            subtitle = if (prefs.quizTimerSeconds <= 0) "Off" else "${prefs.quizTimerSeconds} seconds",
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                activePicker = ActivePicker(
                                    title = "Multiple choice quiz timer",
                                    options = listOf(
                                        0 to "Off (no time limit)",
                                        5 to "5 seconds",
                                        10 to "10 seconds",
                                        15 to "15 seconds",
                                        20 to "20 seconds",
                                        30 to "30 seconds",
                                    ),
                                    selected = prefs.quizTimerSeconds,
                                    onSelect = { selected ->
                                        val sec = selected as Int
                                        viewModel.updatePreferences { it.copy(quizTimerSeconds = sec) }
                                    },
                                )
                            },
                        )
                    }
                }

                SettingsCategory.DISPLAY -> {
                    SettingsSectionCard {
                        SettingsPickerRow(
                            title = "Character font",
                            subtitle = "${prefs.characterFont.displayLabel()} — Stroke diagrams always use vector paths.",
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                activePicker = ActivePicker(
                                    title = "Character font",
                                    options = CharacterFontStyle.entries.map { it to it.displayLabel() },
                                    selected = prefs.characterFont,
                                    onSelect = { selected ->
                                        val font = selected as CharacterFontStyle
                                        viewModel.updatePreferences { it.copy(characterFont = font) }
                                    },
                                )
                            },
                        )
                        SettingsRowDivider()
                        SettingsPickerRow(
                            title = "Day/Night mode",
                            subtitle = prefs.effectiveThemeMode.displayLabel(),
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                activePicker = ActivePicker(
                                    title = "Day/Night mode",
                                    options = ThemeMode.entries.map { it to it.displayLabel() },
                                    selected = prefs.effectiveThemeMode,
                                    onSelect = { selected ->
                                        val mode = selected as ThemeMode
                                        viewModel.updatePreferences {
                                            it.copy(
                                                themeMode = mode,
                                                amoledDark = mode == ThemeMode.AMOLED,
                                            )
                                        }
                                    },
                                )
                            },
                        )
                        SettingsRowDivider()
                        SettingsPickerRow(
                            title = "Auto-rotate screen",
                            subtitle = prefs.screenOrientation.displayLabel(),
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                activePicker = ActivePicker(
                                    title = "Screen orientation",
                                    options = ScreenOrientationMode.entries.map { it to it.displayLabel() },
                                    selected = prefs.screenOrientation,
                                    onSelect = { selected ->
                                        val orient = selected as ScreenOrientationMode
                                        viewModel.updatePreferences { it.copy(screenOrientation = orient) }
                                    },
                                )
                            },
                        )
                        SettingsRowDivider()
                        SettingsPickerRow(
                            title = "Stroke animation speed",
                            subtitle = prefs.strokeAnimationSpeed.label,
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                activePicker = ActivePicker(
                                    title = "Stroke animation speed",
                                    options = StrokeAnimationSpeed.entries.map { it to it.label },
                                    selected = prefs.strokeAnimationSpeed,
                                    onSelect = { selected ->
                                        val speed = selected as StrokeAnimationSpeed
                                        viewModel.updatePreferences { it.copy(strokeAnimationSpeed = speed) }
                                    },
                                )
                            },
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            title = "Autoplay stroke animations",
                            subtitle = "Automatically play stroke order animations when diagrams open.",
                            checked = prefs.autoplayStrokeAnimations,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(autoplayStrokeAnimations = enabled) }
                            },
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            title = "Keep screen on",
                            subtitle = "Prevent the display from sleeping during active study screens.",
                            checked = prefs.keepScreenOn,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(keepScreenOn = enabled) }
                            },
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            title = "Remove transitions",
                            subtitle = "Skip screen and card reveal animations in study sessions.",
                            checked = prefs.removeTransitions,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(removeTransitions = enabled) }
                            },
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            title = "Remove stroke transitions",
                            subtitle = "Draw strokes instantaneously without progressive sweep animations.",
                            checked = prefs.removeStrokeTransitions,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(removeStrokeTransitions = enabled) }
                            },
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            title = "Show notes in lists",
                            subtitle = "Display your saved personal notes inside card detail & quiz panels.",
                            checked = prefs.showNotesInLists,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(showNotesInLists = enabled) }
                            },
                        )
                        SettingsRowDivider()
                        SettingsPickerRow(
                            title = "Drawing pad max size",
                            subtitle = "${prefs.drawingPadMaxDp} × ${prefs.drawingPadMaxDp} dp",
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                activePicker = ActivePicker(
                                    title = "Drawing pad max size",
                                    options = listOf(240, 300, 360, 420).map { it to "$it × $it dp" },
                                    selected = prefs.drawingPadMaxDp,
                                    onSelect = { selected ->
                                        val size = selected as Int
                                        viewModel.updatePreferences { it.copy(drawingPadMaxDp = size) }
                                    },
                                )
                            },
                        )
                        SettingsRowDivider()
                        SettingsPickerRow(
                            title = "Drawing pad grid lines",
                            subtitle = gridLinesLabel(prefs.drawingPadGridLines),
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                activePicker = ActivePicker(
                                    title = "Drawing pad grid lines",
                                    options = listOf(0, 2, 4).map { it to gridLinesLabel(it) },
                                    selected = prefs.drawingPadGridLines,
                                    onSelect = { selected ->
                                        val lines = selected as Int
                                        viewModel.updatePreferences { it.copy(drawingPadGridLines = lines) }
                                    },
                                )
                            },
                        )
                    }

                    SectionLabel("Accessibility")
                    SettingsSectionCard {
                        SettingsSwitchRow(
                            title = "Increase example text size",
                            subtitle = "Use larger Japanese & translation typography in example words and sentences.",
                            checked = prefs.largeExampleText,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(largeExampleText = enabled) }
                            },
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            title = "Colorblind support",
                            subtitle = "Shift green mastery & quiz feedback colors to high-contrast blue.",
                            checked = prefs.colorblindSupport,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(colorblindSupport = enabled) }
                            },
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            title = "Left handed",
                            subtitle = "Move Undo to the right and Clear to the left under writing pads.",
                            checked = prefs.leftHanded,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(leftHanded = enabled) }
                            },
                        )
                    }
                }

                SettingsCategory.GUIDED_STUDY -> {
                    SettingsSectionCard {
                        SettingsPickerRow(
                            title = "Daily new character goal",
                            subtitle = "${prefs.dailyNew} new kanji per day",
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                activePicker = ActivePicker(
                                    title = "Daily new character goal",
                                    options = listOf(5, 10, 20, 30, 50, 100).map { it to "$it new kanji / day" },
                                    selected = prefs.dailyNew,
                                    onSelect = { selected ->
                                        val count = selected as Int
                                        viewModel.updatePreferences { it.copy(dailyNew = count) }
                                    },
                                )
                            },
                        )
                        SettingsRowDivider()
                        SettingsPickerRow(
                            title = "Max session size",
                            subtitle = "${prefs.maxSessionSize} cards per Guided Study session",
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                activePicker = ActivePicker(
                                    title = "Max session size",
                                    options = listOf(10, 15, 20, 30, 50).map { it to "$it cards" },
                                    selected = prefs.maxSessionSize,
                                    onSelect = { selected ->
                                        val cap = selected as Int
                                        viewModel.updatePreferences { it.copy(maxSessionSize = cap) }
                                    },
                                )
                            },
                        )
                        SettingsRowDivider()
                        SettingsPickerRow(
                            title = "Target FSRS retention",
                            subtitle = "${(prefs.desiredRetention * 100).toInt()}% recall probability",
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                activePicker = ActivePicker(
                                    title = "Target FSRS retention",
                                    options = listOf(0.80, 0.85, 0.90, 0.92, 0.95).map {
                                        it to "${(it * 100).toInt()}%"
                                    },
                                    selected = prefs.desiredRetention,
                                    onSelect = { selected ->
                                        val r = selected as Double
                                        viewModel.updatePreferences { it.copy(desiredRetention = r) }
                                    },
                                )
                            },
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            title = "Prioritize new kanji",
                            subtitle = "Present unseen kanji before due SRS reviews in daily sessions.",
                            checked = prefs.prioritizeNewKanji,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(prioritizeNewKanji = enabled) }
                            },
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            title = "Hide quiz reading hints",
                            subtitle = "Hide reading tiles until you choose or type an answer.",
                            checked = prefs.hideQuizReadingHints,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(hideQuizReadingHints = enabled) }
                            },
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            title = "Repeat missed quiz questions",
                            subtitle = "Re-queue incorrect quiz cards later in the same session.",
                            checked = prefs.repeatWrongAnswers,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(repeatWrongAnswers = enabled) }
                            },
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            title = "Auto-advance correct answers",
                            subtitle = "Automatically advance after answering a quiz card correctly.",
                            checked = prefs.autoAdvanceQuiz,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(autoAdvanceQuiz = enabled) }
                            },
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            title = "Vacation mode",
                            subtitle = if (prefs.vacationMode) {
                                "Active — SRS review intervals are frozen while you're away."
                            } else {
                                "Freeze due review decay and pause reminders while away."
                            },
                            checked = prefs.vacationMode,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.setVacationMode(enabled)
                                StudyReminderScheduler.sync(context, prefs.copy(vacationMode = enabled))
                            },
                        )
                    }
                }

                SettingsCategory.NOTIFICATIONS -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                        ForgeCard {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    "Allow notifications",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    "Notifications are used for offline daily study reminders and daily target alerts.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedButton(
                                    onClick = {
                                        haptics(KanjiHaptic.TAP)
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                ) { Text("Allow notifications") }
                            }
                        }
                    }

                    SectionLabel("Study reminders")
                    SettingsSectionCard {
                        SettingsSwitchRow(
                            title = "Enable reminders",
                            subtitle = "Receive an offline reminder when reviews are waiting.",
                            checked = prefs.reminderEnabled,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                                    viewModel.updatePreferences { it.copy(reminderEnabled = true) }
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    val updated = prefs.copy(reminderEnabled = enabled)
                                    viewModel.updatePreferences { it.copy(reminderEnabled = enabled) }
                                    StudyReminderScheduler.sync(context, updated)
                                }
                            },
                        )
                        SettingsRowDivider()
                        val timeText = String.format(Locale.US, "%02d:%02d", prefs.reminderHour, prefs.reminderMinute)
                        SettingsActionRow(
                            title = "Reminder time",
                            subtitle = "Notify daily at $timeText",
                            enabled = prefs.reminderEnabled,
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                TimePickerDialog(
                                    context,
                                    { _, hour, minute ->
                                        val updated = prefs.copy(
                                            reminderEnabled = true,
                                            reminderHour = hour,
                                            reminderMinute = minute,
                                        )
                                        viewModel.updatePreferences {
                                            it.copy(
                                                reminderEnabled = true,
                                                reminderHour = hour,
                                                reminderMinute = minute,
                                            )
                                        }
                                        StudyReminderScheduler.sync(context, updated)
                                    },
                                    prefs.reminderHour,
                                    prefs.reminderMinute,
                                    DateFormat.is24HourFormat(context),
                                ).show()
                            },
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            title = "Require study streak",
                            subtitle = "Only notify if you studied yesterday or today.",
                            checked = prefs.reminderRequireStreak,
                            enabled = prefs.reminderEnabled,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(reminderRequireStreak = enabled) }
                            },
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            title = "Use study target",
                            subtitle = "Skip reminder if you already reached today's study target.",
                            checked = prefs.reminderUseStudyTarget,
                            enabled = prefs.reminderEnabled,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(reminderUseStudyTarget = enabled) }
                            },
                        )
                        SettingsRowDivider()
                        SettingsActionRow(
                            title = "Custom reminder message",
                            subtitle = prefs.reminderCustomMessage.ifBlank {
                                "Default: \"You have {due} due for review today.\""
                            },
                            enabled = prefs.reminderEnabled,
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                editingReminderMessage = true
                            },
                        )
                        SettingsRowDivider()
                        SettingsActionRow(
                            title = "Send test notification",
                            subtitle = "Preview your reminder notification immediately.",
                            enabled = true,
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                val sent = StudyReminderReceiver.sendTestNotification(context, prefs)
                                scope.launch {
                                    snackbarHost?.showSnackbar(
                                        if (sent) "Test notification sent."
                                        else "Grant notification permission first to preview alerts.",
                                    )
                                }
                            },
                        )
                    }

                    SectionLabel("Study target")
                    SettingsSectionCard {
                        SettingsSwitchRow(
                            title = "Target reached notification",
                            subtitle = "Notify when your session time reaches ${prefs.dailyTargetMinutes} minutes today.",
                            checked = prefs.targetReachedNotification,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                                    viewModel.updatePreferences { it.copy(targetReachedNotification = true) }
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.updatePreferences { it.copy(targetReachedNotification = enabled) }
                                }
                            },
                        )
                    }
                }

                SettingsCategory.AUDIO -> {
                    val soundPlayer = com.kanjiforge.app.ui.components.LocalSoundPlayer.current
                    SettingsSectionCard {
                        SettingsSwitchRow(
                            title = "Study sound effects",
                            subtitle = "Play subtle Japanese koto chimes, bamboo snaps, and hanko stamps.",
                            checked = prefs.soundEffectsEnabled,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(soundEffectsEnabled = enabled) }
                                if (enabled) {
                                    soundPlayer.setEnabled(true)
                                    soundPlayer.play(com.kanjiforge.app.ui.components.ForgeSoundCue.CORRECT, combo = 4)
                                }
                            },
                        )
                        SettingsRowDivider()
                        SettingsActionRow(
                            title = "Preview chime",
                            subtitle = "Play a sample pentatonic recall chime.",
                            enabled = prefs.soundEffectsEnabled,
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                soundPlayer.play(com.kanjiforge.app.ui.components.ForgeSoundCue.CORRECT, combo = 4)
                            },
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            title = "Auto-play pronunciation",
                            subtitle = "Speak Japanese readings aloud automatically when cards appear.",
                            checked = prefs.autoPlayAudio,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(autoPlayAudio = enabled) }
                            },
                        )
                        SettingsRowDivider()
                        SettingsPickerRow(
                            title = "Speech speed",
                            subtitle = speechRateLabel(prefs.speechRate),
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                activePicker = ActivePicker(
                                    title = "Speech speed",
                                    options = listOf(0.7f, 0.85f, 1.0f, 1.15f, 1.3f).map {
                                        it to speechRateLabel(it)
                                    },
                                    selected = prefs.speechRate,
                                    onSelect = { selected ->
                                        val rate = selected as Float
                                        viewModel.updatePreferences { it.copy(speechRate = rate) }
                                    },
                                )
                            },
                        )
                        SettingsRowDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = speechReady) {
                                    haptics(KanjiHaptic.TAP)
                                    speech.speak("日本語")
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "Test offline speech (日本語)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    if (speechReady) {
                                        "Device Japanese TTS engine is ready. Tap to hear a sample."
                                    } else {
                                        "No offline Japanese TTS voice is currently available on this device."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Icon(
                                imageVector = KanjiIcons.AutoMirrored.Outlined.VolumeUp,
                                contentDescription = "Test pronunciation",
                                tint = if (speechReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                SettingsCategory.BACKUP -> {
                    SectionLabel("Local storage")
                    SettingsSectionCard {
                        SettingsActionRow(
                            title = "Export backup file",
                            subtitle = "Save progress, custom sets, and notes to a local JSON file.",
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                exportBackupLauncher.launch("kanjiforge-backup-${LocalDate.now()}.json")
                            },
                        )
                        SettingsRowDivider()
                        SettingsActionRow(
                            title = "Import backup file",
                            subtitle = "Restore or merge a previously exported KanjiForge JSON backup.",
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                        )
                        SettingsRowDivider()
                        SettingsActionRow(
                            title = "Export info edits / notes",
                            subtitle = "Export all personal notes to a tab-separated text file (.tsv).",
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                exportNotesLauncher.launch("kanjiforge-notes-${LocalDate.now()}.tsv")
                            },
                        )
                        SettingsRowDivider()
                        SettingsActionRow(
                            title = "Import info edits / notes",
                            subtitle = "Import kanji or word notes from a tab-separated text file.",
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                importNotesLauncher.launch(arrayOf("text/tab-separated-values", "text/plain", "*/*"))
                            },
                        )
                    }

                    SectionLabel("Backup settings")
                    SettingsSectionCard {
                        SettingsSwitchRow(
                            title = "Export/import application settings",
                            subtitle = "Include app settings when exporting and override local settings when importing a backup.",
                            checked = prefs.includeSettingsInBackup,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(includeSettingsInBackup = enabled) }
                            },
                        )
                    }

                    uiState.lastBackupResult?.let { result ->
                        Text(
                            text = result.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (result.success) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }

                SettingsCategory.TROUBLESHOOTING -> {
                    SettingsSectionCard {
                        SettingsSwitchRow(
                            title = "Underscore in quizzes",
                            subtitle = "Use ＿ instead of ○ for missing kanji blanks in example word quizzes.",
                            checked = prefs.useUnderscoreBlank,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(useUnderscoreBlank = enabled) }
                            },
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            title = "Ignore disabled animations",
                            subtitle = "Play study and stroke transitions even when system reduce-motion is active.",
                            checked = prefs.ignoreSystemReduceMotion,
                            onCheckedChange = { enabled ->
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(ignoreSystemReduceMotion = enabled) }
                            },
                        )
                    }

                    SectionLabel("Reset")
                    SettingsSectionCard {
                        SettingsActionRow(
                            title = "Clear saved sessions",
                            subtitle = "Remove all locally stored session records.",
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                pendingReset = PendingResetAction.CLEAR_SESSIONS
                            },
                        )
                        SettingsRowDivider()
                        SettingsActionRow(
                            title = "Clear confused kanji",
                            subtitle = "Reset locally recorded kanji confusion mistakes.",
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                pendingReset = PendingResetAction.CLEAR_CONFUSIONS
                            },
                        )
                        SettingsRowDivider()
                        SettingsActionRow(
                            title = "Clear recent activity",
                            subtitle = "Reset your home screen Recent Activity card.",
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                pendingReset = PendingResetAction.CLEAR_RECENT_ACTIVITY
                            },
                        )
                        SettingsRowDivider()
                        SettingsActionRow(
                            title = "Clear character notes",
                            subtitle = "Delete all personal study notes.",
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                pendingReset = PendingResetAction.CLEAR_NOTES
                            },
                        )
                        SettingsRowDivider()
                        SettingsActionRow(
                            title = "Reset preferences",
                            subtitle = "Restore all settings to defaults without touching progress or custom sets.",
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                pendingReset = PendingResetAction.RESET_PREFERENCES
                            },
                        )
                        SettingsRowDivider()
                        SettingsActionRow(
                            title = "Reset application data",
                            subtitle = "Erase all reviews, sessions, favorites, notes, and custom sets.",
                            destructive = true,
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                pendingReset = PendingResetAction.RESET_ALL_PROGRESS
                            },
                        )
                    }
                }

                SettingsCategory.ABOUT -> {
                    SettingsSectionCard {
                        SettingsActionRow(
                            title = "KanjiForge",
                            subtitle = "Version $appVersion · Offline-first Japanese study studio",
                            onClick = {},
                        )
                        SettingsRowDivider()
                        SettingsActionRow(
                            title = "Offline privacy",
                            subtitle = "Zero INTERNET permission. All kanji dictionaries, audio synthesis, FSRS scheduling, and backups stay exclusively on your device.",
                            onClick = {},
                        )
                        SettingsRowDivider()
                        SettingsActionRow(
                            title = "Open data credits",
                            subtitle = "Stroke vectors derived from KanjiVG (CC BY-SA 3.0); character & word metadata from KANJIDIC2 / JMdict / Tanaka Corpus; spaced repetition powered by FSRS-4.5.",
                            onClick = {},
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    activePicker?.let { picker ->
        SingleChoicePickerDialog(
            picker = picker,
            onDismiss = { activePicker = null },
        )
    }

    pendingReset?.let { action ->
        AlertDialog(
            onDismissRequest = { pendingReset = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    action.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                )
            },
            text = {
                Text(
                    action.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics(KanjiHaptic.TAP)
                        val target = action
                        pendingReset = null
                        scope.launch {
                            when (target) {
                                PendingResetAction.CLEAR_SESSIONS -> viewModel.clearSessions()
                                PendingResetAction.CLEAR_CONFUSIONS -> viewModel.clearConfusions()
                                PendingResetAction.CLEAR_RECENT_ACTIVITY -> viewModel.clearRecentActivity()
                                PendingResetAction.CLEAR_NOTES -> viewModel.clearNotes()
                                PendingResetAction.RESET_PREFERENCES -> {
                                    viewModel.resetPreferences()
                                    StudyReminderScheduler.sync(context, StudyPreferences())
                                }
                                PendingResetAction.RESET_ALL_PROGRESS -> {
                                    viewModel.resetAllProgress()
                                    StudyReminderScheduler.sync(context, StudyPreferences())
                                }
                            }
                            snackbarHost?.showSnackbar(target.doneMessage)
                        }
                    },
                    colors = if (action == PendingResetAction.RESET_ALL_PROGRESS) {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        )
                    } else {
                        ButtonDefaults.buttonColors()
                    },
                ) { Text(action.confirmLabel) }
            },
            dismissButton = {
                TextButton(onClick = { pendingReset = null }) { Text("Cancel") }
            },
        )
    }

    if (editingReminderMessage) {
        var draft by rememberSaveable(prefs.reminderCustomMessage) { mutableStateOf(prefs.reminderCustomMessage) }
        AlertDialog(
            onDismissRequest = { editingReminderMessage = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    "Custom reminder message",
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Leave blank for the default reminder, or use {due} to insert how many items are due.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("You have {due} due for review today.") },
                        singleLine = false,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics(KanjiHaptic.TAP)
                        val trimmed = draft.trim()
                        viewModel.updatePreferences { it.copy(reminderCustomMessage = trimmed) }
                        editingReminderMessage = false
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (draft.isNotBlank()) {
                        TextButton(onClick = { draft = "" }) { Text("Clear") }
                    }
                    TextButton(onClick = { editingReminderMessage = false }) { Text("Cancel") }
                }
            },
        )
    }
}

@Composable
private fun <T> SingleChoicePickerDialog(
    picker: ActivePicker<T>,
    onDismiss: () -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                picker.title,
                style = MaterialTheme.typography.titleLarge,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                picker.options.forEach { (value, label) ->
                    val isSelected = value == picker.selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = {
                                    haptics(KanjiHaptic.TICK)
                                    picker.onSelect(value)
                                    onDismiss()
                                },
                            )
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = isSelected, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun SettingsCategoryRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = KanjiIcons.Outlined.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SettingsSectionCard(
    content: @Composable ColumnScope.() -> Unit,
) {
    ForgeCard {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content,
        )
    }
}

@Composable
private fun SettingsRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
    )
}

@Composable
private fun SettingsPickerRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    enabled: Boolean = true,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = when {
                    !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    destructive -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurface
                },
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                },
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                },
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                },
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, enabled = enabled, onCheckedChange = null)
    }
}

private fun CharacterFontStyle.displayLabel(): String = when (this) {
    CharacterFontStyle.SERIF -> "Serif"
    CharacterFontStyle.SANS -> "Sans-serif"
    CharacterFontStyle.HANDWRITTEN -> "Handwritten"
}

private fun ScreenOrientationMode.displayLabel(): String = when (this) {
    ScreenOrientationMode.SYSTEM -> "Use system setting"
    ScreenOrientationMode.PORTRAIT -> "Portrait"
    ScreenOrientationMode.LANDSCAPE -> "Landscape"
}

private fun gridLinesLabel(lines: Int): String = when (lines) {
    0 -> "None"
    4 -> "4 × 4"
    else -> "2 × 2"
}

private fun speechRateLabel(rate: Float): String = when {
    rate <= 0.75f -> "0.7× Slow"
    rate <= 0.9f -> "0.85× Gentle"
    rate <= 1.05f -> "1.0× Normal"
    rate <= 1.2f -> "1.15× Brisk"
    else -> "1.3× Fast"
}
