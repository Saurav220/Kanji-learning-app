package com.kanjiforge.app.ui.library

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kanjiforge.app.domain.AnalyzedKanjiEntry
import com.kanjiforge.app.domain.AnalyzedKanjiStatus
import com.kanjiforge.app.domain.QuickInspectKanji
import com.kanjiforge.app.domain.ReviewType
import com.kanjiforge.app.domain.StudyCatalog
import com.kanjiforge.app.domain.TextAnalysisResult
import com.kanjiforge.app.ui.components.EmptyMessage
import com.kanjiforge.app.ui.components.ForgeCard
import com.kanjiforge.app.ui.components.KanjiHaptic
import com.kanjiforge.app.ui.components.KanjiListRow
import com.kanjiforge.app.ui.components.LocalSnackbarHostState
import com.kanjiforge.app.ui.components.QuickInspectKanjiSheet
import com.kanjiforge.app.ui.components.ScreenHeading
import com.kanjiforge.app.ui.components.rememberKanjiHaptics
import com.kanjiforge.app.ui.theme.KanjiForgeTheme
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Surface
import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class AnalyzerFilter(val label: String) {
    ALL("All"),
    UNKNOWN("Unknown"),
    DUE("Due"),
    STUDIED("Studied"),
}

data class TextAnalyzerUiState(
    val inputText: String = "",
    val filter: AnalyzerFilter = AnalyzerFilter.ALL,
    val isAnalyzing: Boolean = false,
    val result: TextAnalysisResult? = null,
    val statusMessage: String? = null,
    val quickInspect: QuickInspectKanji? = null,
)

class TextAnalyzerViewModel(
    initialText: String,
    private val studyCatalog: StudyCatalog,
) : ViewModel() {
    private val _uiState = MutableStateFlow(TextAnalyzerUiState(inputText = initialText))
    val uiState: StateFlow<TextAnalyzerUiState> = _uiState.asStateFlow()

    init {
        if (initialText.isNotBlank()) {
            analyze(initialText)
        }
    }

    fun onTextChange(text: String) {
        _uiState.value = _uiState.value.copy(inputText = text)
        analyze(text)
    }

    fun setFilter(filter: AnalyzerFilter) {
        _uiState.value = _uiState.value.copy(filter = filter)
    }

    fun clearStatusMessage() {
        _uiState.value = _uiState.value.copy(statusMessage = null)
    }

    fun inspectKanji(character: String) {
        viewModelScope.launch {
            val item = studyCatalog.loadQuickInspectKanji(character)
            _uiState.value = _uiState.value.copy(quickInspect = item)
        }
    }

    fun dismissInspect() {
        _uiState.value = _uiState.value.copy(quickInspect = null)
    }

    fun toggleInspectFavorite() {
        val current = _uiState.value.quickInspect ?: return
        val nextSaved = !current.isSaved
        viewModelScope.launch {
            studyCatalog.toggleFavorite(ReviewType.KANJI, current.detail.summary.character, nextSaved)
            _uiState.value = _uiState.value.copy(quickInspect = current.copy(isSaved = nextSaved))
        }
    }

    private fun analyze(text: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isAnalyzing = true)
            val analyzed = runCatching { studyCatalog.analyzeText(text) }.getOrNull()
            _uiState.value = _uiState.value.copy(isAnalyzing = false, result = analyzed)
        }
    }

    fun saveKanjiToCollection(name: String, chars: List<String>) {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || chars.isEmpty()) return
        viewModelScope.launch {
            runCatching { studyCatalog.createCollectionWithKanji(trimmed, chars) }
                .onSuccess {
                    _uiState.value = _uiState.value.copy(
                        statusMessage = "Saved ${chars.size} kanji to \"$trimmed\".",
                    )
                }
                .onFailure {
                    _uiState.value = _uiState.value.copy(
                        statusMessage = it.message ?: "Could not save collection.",
                    )
                }
        }
    }
}

@Composable
fun TextAnalyzerScreen(
    viewModel: TextAnalyzerViewModel,
    onOpenKanji: (Int) -> Unit,
    onPracticeKanji: (Int) -> Unit = onOpenKanji,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboard.current
    val context = LocalContext.current
    val snackbarHostState = LocalSnackbarHostState.current
    val scope = rememberCoroutineScope()
    val haptics = rememberKanjiHaptics()
    val colors = KanjiForgeTheme.colors
    var pendingSaveChars by remember { mutableStateOf<List<String>?>(null) }
    var draftCollectionName by remember { mutableStateOf("Reading vocabulary") }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        viewModel.clearStatusMessage()
        scope.launch {
            snackbarHostState?.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    val result = uiState.result
    val allEntries = result?.entries.orEmpty()
    val filteredEntries = remember(allEntries, uiState.filter) {
        when (uiState.filter) {
            AnalyzerFilter.ALL -> allEntries
            AnalyzerFilter.UNKNOWN -> allEntries.filter { it.status == AnalyzedKanjiStatus.UNSTUDIED }
            AnalyzerFilter.DUE -> allEntries.filter { it.status == AnalyzedKanjiStatus.DUE }
            AnalyzerFilter.STUDIED -> allEntries.filter {
                it.status == AnalyzedKanjiStatus.LEARNING || it.status == AnalyzedKanjiStatus.MATURE
            }
        }
    }
    val unknownChars = remember(allEntries) {
        allEntries.filter { it.status == AnalyzedKanjiStatus.UNSTUDIED }.map { it.summary.character }
    }
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "analyzer-heading") {
            ScreenHeading(
                "JAPANESE PASSAGE",
                "Text analyzer",
                "Paste or share any Japanese text to break down every kanji against your SRS progress.",
            )
        }

        item(key = "analyzer-input") {
            ForgeCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = uiState.inputText,
                        onValueChange = viewModel::onTextChange,
                        placeholder = { Text("Paste Japanese sentences, lyrics, or articles…") },
                        minLines = 3,
                        maxLines = 7,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val clipData = clipboard.getClipEntry()?.clipData
                                    val pasted = if (clipData != null && clipData.itemCount > 0) {
                                        clipData.getItemAt(0).coerceToText(context)?.toString().orEmpty()
                                    } else {
                                        ""
                                    }
                                    if (pasted.isNotBlank()) {
                                        haptics(KanjiHaptic.TAP)
                                        viewModel.onTextChange(pasted)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                        ) {
                            Text("Paste")
                        }
                        OutlinedButton(
                            onClick = {
                                haptics(KanjiHaptic.TICK)
                                viewModel.onTextChange("")
                            },
                            enabled = uiState.inputText.isNotEmpty(),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                        ) {
                            Text("Clear")
                        }
                    }
                }
            }
        }

        if (uiState.isAnalyzing) {
            item(key = "analyzer-loading") {
                Box(Modifier.fillMaxWidth().padding(vertical = 18.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else if (result != null && result.entries.isNotEmpty()) {
            item(key = "analyzer-summary") {
                val unknownCount = allEntries.count { it.status == AnalyzedKanjiStatus.UNSTUDIED }
                val dueCount = allEntries.count { it.status == AnalyzedKanjiStatus.DUE }
                val matureCount = allEntries.count { it.status == AnalyzedKanjiStatus.MATURE }
                ForgeCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            "${result.uniqueCatalogCount} unique kanji (${result.totalKanjiOccurrences} total occurrences)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "$unknownCount new · $dueCount due · $matureCount mature",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    haptics(KanjiHaptic.TAP)
                                    draftCollectionName = "Unknown kanji"
                                    pendingSaveChars = unknownChars
                                },
                                enabled = unknownChars.isNotEmpty(),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                            ) {
                                Text("Save unknown (${unknownChars.size})")
                            }
                            OutlinedButton(
                                onClick = {
                                    haptics(KanjiHaptic.TAP)
                                    draftCollectionName = "Analyzed passage"
                                    pendingSaveChars = allEntries.map { it.summary.character }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                            ) {
                                Text("Save all")
                            }
                        }
                    }
                }
            }

            item(key = "analyzer-filters") {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AnalyzerFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = uiState.filter == filter,
                            onClick = {
                                haptics(KanjiHaptic.TICK)
                                viewModel.setFilter(filter)
                            },
                            colors = chipColors,
                            label = { Text(filter.label) },
                        )
                    }
                }
            }

            item(key = "analyzer-interactive-passage") {
                InteractivePassageCard(
                    entries = allEntries,
                    onTapKanji = viewModel::inspectKanji,
                )
            }

            if (filteredEntries.isEmpty()) {
                item(key = "analyzer-empty-filtered") {
                    EmptyMessage("No kanji in this filter", "Try switching back to All.")
                }
            } else {
                items(
                    items = filteredEntries,
                    key = { it.summary.code },
                    contentType = { "analyzed-kanji" },
                ) { entry ->
                    AnalyzerKanjiCard(
                        entry = entry,
                        jlptColor = entry.summary.jlpt?.let { colors.jlptColor(it) },
                        onClick = { onOpenKanji(entry.summary.code) },
                    )
                }
            }
        } else if (uiState.inputText.isNotBlank()) {
            item(key = "analyzer-no-kanji") {
                EmptyMessage("No catalog kanji found", "Try pasting Japanese text containing kanji characters.")
            }
        }

        item(key = "analyzer-bottom") { Spacer(Modifier.height(16.dp)) }
    }

    val charsToSave = pendingSaveChars
    if (charsToSave != null) {
        AlertDialog(
            onDismissRequest = { pendingSaveChars = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Save to collection") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Create a collection with ${charsToSave.size} kanji.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = draftCollectionName,
                        onValueChange = { draftCollectionName = it },
                        label = { Text("Collection name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingSaveChars = null }) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics(KanjiHaptic.CONFIRM)
                        viewModel.saveKanjiToCollection(draftCollectionName, charsToSave)
                        pendingSaveChars = null
                    },
                    enabled = draftCollectionName.isNotBlank(),
                ) {
                    Text("Save")
                }
            },
        )
    }

    val inspected = uiState.quickInspect
    if (inspected != null) {
        QuickInspectKanjiSheet(
            item = inspected,
            onDismiss = viewModel::dismissInspect,
            onToggleFavorite = viewModel::toggleInspectFavorite,
            onPracticeNow = { code ->
                viewModel.dismissInspect()
                onPracticeKanji(code)
            },
            onOpenFullEntry = { code ->
                viewModel.dismissInspect()
                onOpenKanji(code)
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InteractivePassageCard(
    entries: List<AnalyzedKanjiEntry>,
    onTapKanji: (String) -> Unit,
) {
    val colors = KanjiForgeTheme.colors
    val haptics = rememberKanjiHaptics()
    ForgeCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "Tap any kanji to quick-inspect",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                entries.forEach { entry ->
                    val (bg, fg, border) = when (entry.status) {
                        AnalyzedKanjiStatus.UNSTUDIED -> Triple(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.onPrimaryContainer,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                        )
                        AnalyzedKanjiStatus.DUE -> Triple(
                            MaterialTheme.colorScheme.tertiaryContainer,
                            MaterialTheme.colorScheme.onTertiaryContainer,
                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f),
                        )
                        AnalyzedKanjiStatus.MATURE -> Triple(
                            colors.successContainer,
                            colors.onSuccessContainer,
                            colors.ratingGood.copy(alpha = 0.45f),
                        )
                        AnalyzedKanjiStatus.LEARNING,
                        AnalyzedKanjiStatus.SUSPENDED,
                        -> Triple(
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            MaterialTheme.colorScheme.onSurface,
                            MaterialTheme.colorScheme.outlineVariant,
                        )
                    }
                    Surface(
                        onClick = {
                            haptics(KanjiHaptic.TAP)
                            onTapKanji(entry.summary.character)
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = bg,
                        border = BorderStroke(0.75.dp, border),
                    ) {
                        Text(
                            text = entry.summary.character,
                            fontFamily = FontFamily.Serif,
                            style = MaterialTheme.typography.titleMedium,
                            color = fg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyzerKanjiCard(
    entry: AnalyzedKanjiEntry,
    jlptColor: androidx.compose.ui.graphics.Color?,
    onClick: () -> Unit,
) {
    val metaTags = buildList {
        val statusColor = when (entry.status) {
            AnalyzedKanjiStatus.DUE -> MaterialTheme.colorScheme.tertiary
            AnalyzedKanjiStatus.MATURE -> MaterialTheme.colorScheme.primary
            else -> null
        }
        add(entry.status.label to statusColor)
        entry.summary.jlpt?.let { add("N$it" to jlptColor) }
        if (entry.occurrences > 1) add("×${entry.occurrences}" to null)
        if (entry.isFavorite) add("Saved" to null)
    }
    ForgeCard(onClick = onClick) {
        KanjiListRow(
            character = entry.summary.character,
            title = entry.summary.meaning,
            subtitle = "",
            metaTags = metaTags,
        )
    }
}
