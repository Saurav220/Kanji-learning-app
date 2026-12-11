package com.kanjiforge.app.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kanjiforge.app.data.backup.BackupManager
import com.kanjiforge.app.data.backup.BackupResult
import com.kanjiforge.app.domain.CardDirection
import com.kanjiforge.app.domain.QuizPrompt
import com.kanjiforge.app.domain.StudyPreferences
import com.kanjiforge.app.domain.StudyStore
import com.kanjiforge.app.domain.ThemeMode
import com.kanjiforge.app.domain.displayLabel
import com.kanjiforge.app.reminders.StudyReminderScheduler
import com.kanjiforge.app.ui.components.ForgeCard
import com.kanjiforge.app.ui.components.KanjiHaptic
import com.kanjiforge.app.ui.components.LocalSnackbarHostState
import com.kanjiforge.app.ui.components.ScreenHeading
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

    fun onBackupSnackbarShown() {
        pendingSnackbarResult.value = null
    }

    fun exportBackup(openStream: () -> OutputStream?) {
        viewModelScope.launch {
            val result = withContext(ioDispatcher) {
                val stream = runCatching { openStream() }.getOrNull()
                    ?: return@withContext BackupResult(false, "Could not open the backup destination.")
                backup.exportTo(stream)
            }
            lastBackupResult.value = result
            pendingSnackbarResult.value = result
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
}

@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val preferences = uiState.preferences
    val backupResult = uiState.lastBackupResult
    val haptics = rememberKanjiHaptics()
    val snackbarHostState = LocalSnackbarHostState.current
    var directionMenu by remember { mutableStateOf(false) }
    var quizPromptMenu by remember { mutableStateOf(false) }
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )

    LaunchedEffect(uiState.pendingSnackbarResult) {
        val result = uiState.pendingSnackbarResult ?: return@LaunchedEffect
        haptics(if (result.success) KanjiHaptic.CONFIRM else KanjiHaptic.REJECT)
        viewModel.onBackupSnackbarShown()
        snackbarHostState?.showSnackbar(result.message, duration = SnackbarDuration.Short)
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            viewModel.exportBackup { context.contentResolver.openOutputStream(uri) }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.importBackup { context.contentResolver.openInputStream(uri) }
        }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            val updated = preferences.copy(reminderEnabled = true)
            viewModel.updatePreferences { it.copy(reminderEnabled = true) }
            StudyReminderScheduler.sync(context, updated)
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeading(
            "SETTINGS",
            "Make it work for you",
            "Choose a comfortable pace and keep a portable copy of your learning state.",
        )

        ForgeCard {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("Appearance")
                Text("Theme", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = preferences.effectiveThemeMode == mode,
                            onClick = {
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences {
                                    it.copy(
                                        themeMode = mode,
                                        amoledDark = mode == ThemeMode.AMOLED,
                                    )
                                }
                            },
                            colors = chipColors,
                            label = { Text(mode.displayLabel()) },
                        )
                    }
                }
            }
        }

        ForgeCard {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionLabel("Study rhythm")
                Text("New characters each day", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 20, 30, 50, 100).forEach { value ->
                        FilterChip(
                            selected = preferences.dailyNew == value,
                            onClick = {
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(dailyNew = value) }
                            },
                            colors = chipColors,
                            label = { Text(value.toString()) },
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text("Card prompt", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Box {
                    OutlinedButton(
                        onClick = {
                            haptics(KanjiHaptic.TAP)
                            directionMenu = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text(preferences.cardDirection.displayLabel(), modifier = Modifier.weight(1f))
                        Icon(Icons.Outlined.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(directionMenu, { directionMenu = false }) {
                        CardDirection.entries.forEach { direction ->
                            DropdownMenuItem(
                                text = { Text(direction.displayLabel()) },
                                onClick = {
                                    haptics(KanjiHaptic.TICK)
                                    directionMenu = false
                                    viewModel.updatePreferences { it.copy(cardDirection = direction) }
                                },
                            )
                        }
                    }
                }

                Text("Default quiz focus", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Box {
                    OutlinedButton(
                        onClick = {
                            haptics(KanjiHaptic.TAP)
                            quizPromptMenu = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text(preferences.quizPrompt.displayLabel(), modifier = Modifier.weight(1f))
                        Icon(Icons.Outlined.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(quizPromptMenu, { quizPromptMenu = false }) {
                        QuizPrompt.entries.forEach { prompt ->
                            DropdownMenuItem(
                                text = { Text(prompt.displayLabel()) },
                                onClick = {
                                    haptics(KanjiHaptic.TICK)
                                    quizPromptMenu = false
                                    viewModel.updatePreferences { it.copy(quizPrompt = prompt) }
                                },
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                PreferenceSwitch(
                    title = "Repeat missed answers",
                    description = "Add a missed quiz card once at the end of this session.",
                    checked = preferences.repeatWrongAnswers,
                ) { checked -> viewModel.updatePreferences { it.copy(repeatWrongAnswers = checked) } }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                PreferenceSwitch(
                    title = "Autoplay Japanese readings",
                    description = "Use the Japanese voice installed on this Android device.",
                    checked = preferences.autoPlayAudio,
                ) { checked -> viewModel.updatePreferences { it.copy(autoPlayAudio = checked) } }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                PreferenceSwitch(
                    title = "Guided stroke check",
                    description = "Check stroke order and direction offline during writing practice.",
                    checked = preferences.guidedStrokeCheck,
                ) { checked -> viewModel.updatePreferences { it.copy(guidedStrokeCheck = checked) } }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                PreferenceSwitch(
                    title = "Show furigana",
                    description = "Display hiragana reading guides above kanji in example sentences.",
                    checked = preferences.showFurigana,
                ) { checked -> viewModel.updatePreferences { it.copy(showFurigana = checked) } }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                PreferenceSwitch(
                    title = "Calligraphy brush taper",
                    description = "Vary stroke width naturally while writing instead of a uniform line.",
                    checked = preferences.brushStyle,
                ) { checked -> viewModel.updatePreferences { it.copy(brushStyle = checked) } }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                PreferenceSwitch(
                    title = "Smart confusable distractors",
                    description = "Include visually similar look-alike kanji in quiz choices and track mix-ups.",
                    checked = preferences.smartDistractors,
                ) { checked -> viewModel.updatePreferences { it.copy(smartDistractors = checked) } }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                PreferenceSwitch(
                    title = "Vacation mode (pause reviews)",
                    description = "Pause due reviews while away and shift scheduled dates forward when you resume.",
                    checked = preferences.vacationMode,
                ) { checked ->
                    viewModel.setVacationMode(checked)
                    StudyReminderScheduler.sync(context, preferences.copy(vacationMode = checked))
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text("Speech speed", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.7f to "0.7× Slow", 1.0f to "1.0× Normal", 1.2f to "1.2× Fast").forEach { (rate, label) ->
                        FilterChip(
                            selected = kotlin.math.abs(preferences.speechRate - rate) < 0.05f,
                            onClick = {
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(speechRate = rate) }
                            },
                            colors = chipColors,
                            label = { Text(label) },
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text("Target retention (FSRS-5)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.85 to "85%", 0.90 to "90%", 0.95 to "95%").forEach { (value, label) ->
                        FilterChip(
                            selected = kotlin.math.abs(preferences.desiredRetention - value) < 0.01,
                            onClick = {
                                haptics(KanjiHaptic.TICK)
                                viewModel.updatePreferences { it.copy(desiredRetention = value) }
                            },
                            colors = chipColors,
                            label = { Text(label) },
                        )
                    }
                }
            }
        }

        ForgeCard {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("Daily reminder")
                PreferenceSwitch(
                    title = "Offline review reminder",
                    description = "Notify locally when kanji or words are due. No network required.",
                    checked = preferences.reminderEnabled,
                ) { checked ->
                    if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!granted) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            return@PreferenceSwitch
                        }
                    }
                    val updated = preferences.copy(reminderEnabled = checked)
                    viewModel.updatePreferences { it.copy(reminderEnabled = checked) }
                    StudyReminderScheduler.sync(context, updated)
                }
                if (preferences.reminderEnabled) {
                    Text("Reminder time", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(8 to 0, 12 to 0, 18 to 0, 20 to 0, 21 to 30).forEach { (hour, minute) ->
                            val label = "%02d:%02d".format(java.util.Locale.US, hour, minute)
                            FilterChip(
                                selected = preferences.reminderHour == hour && preferences.reminderMinute == minute,
                                onClick = {
                                    haptics(KanjiHaptic.TICK)
                                    val updated = preferences.copy(reminderHour = hour, reminderMinute = minute)
                                    viewModel.updatePreferences { it.copy(reminderHour = hour, reminderMinute = minute) }
                                    StudyReminderScheduler.sync(context, updated)
                                },
                                colors = chipColors,
                                label = { Text(label) },
                            )
                        }
                    }
                }
            }
        }

        ForgeCard {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("Backup & provenance")
                Text("Your study data stays on this device", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "Export favorites, collections, preferences, review records, and session history. Version 2 JSON backups can be merged with this app or the KanjiForge browser prototype.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            haptics(KanjiHaptic.TAP)
                            exportLauncher.launch("kanjiforge-backup-${LocalDate.now()}.json")
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) { Text("Export backup") }
                    OutlinedButton(
                        onClick = {
                            haptics(KanjiHaptic.TAP)
                            importLauncher.launch(arrayOf("application/json", "text/*"))
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) { Text("Import & merge") }
                }
                backupResult?.let { result ->
                    Text(
                        result.message,
                        color = if (result.success) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(top = 4.dp))
                Text("Content sources", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    "Readable records come from the supplied Kanji Study 7.8.3 runtime snapshot. Encoded KLC and SRS fields and sparse Outlier binary payloads were not decoded. Stroke checking and handwriting lookup run offline on-device; spaced repetition uses the FSRS-5 memory model. Japanese reading playback uses the device's system text-to-speech engine. Zero network permissions, accounts, or analytics.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun PreferenceSwitch(title: String, description: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val haptics = rememberKanjiHaptics()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = { next ->
                    haptics(KanjiHaptic.TICK)
                    onCheckedChange(next)
                },
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}
