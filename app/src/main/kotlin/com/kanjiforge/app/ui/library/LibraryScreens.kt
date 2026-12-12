package com.kanjiforge.app.ui.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kanjiforge.app.data.reference.ReferenceCatalog
import com.kanjiforge.app.data.reference.model.KanaSummary
import com.kanjiforge.app.data.reference.model.OutlierCharacterSummary
import com.kanjiforge.app.data.reference.model.OutlierSummary
import com.kanjiforge.app.data.reference.model.RadicalSummary
import com.kanjiforge.app.ui.components.AutoLoadMoreEffect
import com.kanjiforge.app.ui.components.EmptyMessage
import com.kanjiforge.app.ui.components.ForgeCard
import com.kanjiforge.app.ui.components.JapaneseSpeechButton
import com.kanjiforge.app.ui.components.KanjiGlyphBadge
import com.kanjiforge.app.ui.components.KanjiHaptic
import com.kanjiforge.app.ui.components.MetaPill
import com.kanjiforge.app.ui.components.ScreenHeading
import com.kanjiforge.app.ui.components.SearchBarField
import com.kanjiforge.app.ui.components.StrokeOrderControls
import com.kanjiforge.app.ui.components.StrokePathCanvas
import com.kanjiforge.app.ui.components.rememberKanjiHaptics
import com.kanjiforge.app.ui.components.rememberStrokePlaybackController
import com.kanjiforge.app.ui.search.PagedSearchController
import com.kanjiforge.app.ui.search.PagedSearchState
import com.kanjiforge.app.ui.search.SearchPhase
import com.kanjiforge.app.ui.theme.KanjiForgeTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class KanaScriptFilter { ALL, HIRAGANA, KATAKANA }

sealed interface StaticLibraryState<out T> {
    data object Loading : StaticLibraryState<Nothing>
    data class Ready<T>(val items: List<T>) : StaticLibraryState<T>
    data class Error(val message: String) : StaticLibraryState<Nothing>
}

data class KanaLibraryUiState(
    val query: String = "",
    val scriptFilter: KanaScriptFilter = KanaScriptFilter.ALL,
    val content: StaticLibraryState<KanaSummary> = StaticLibraryState.Loading,
)

class KanaLibraryViewModel(private val reference: ReferenceCatalog) : ViewModel() {
    private val allKana = MutableStateFlow<StaticLibraryState<KanaSummary>>(StaticLibraryState.Loading)
    private val queryFlow = MutableStateFlow("")
    private val scriptFilterFlow = MutableStateFlow(KanaScriptFilter.ALL)

    val uiState: StateFlow<KanaLibraryUiState> =
        combine(allKana, queryFlow, scriptFilterFlow) { loaded, q, script ->
            val content = when (loaded) {
                StaticLibraryState.Loading -> StaticLibraryState.Loading
                is StaticLibraryState.Error -> loaded
                is StaticLibraryState.Ready -> {
                    val needle = q.trim()
                    val filtered = loaded.items.filter { item ->
                        val matchesScript = when (script) {
                            KanaScriptFilter.ALL -> true
                            KanaScriptFilter.HIRAGANA -> !item.katakana
                            KanaScriptFilter.KATAKANA -> item.katakana
                        }
                        val matchesQuery = needle.isEmpty() ||
                            item.character.contains(needle, ignoreCase = true) ||
                            item.reading.contains(needle, ignoreCase = true) ||
                            item.meaning.contains(needle, ignoreCase = true)
                        matchesScript && matchesQuery
                    }
                    StaticLibraryState.Ready(filtered)
                }
            }
            KanaLibraryUiState(query = q, scriptFilter = script, content = content)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), KanaLibraryUiState())

    init {
        load()
    }

    fun onQueryChange(value: String) {
        queryFlow.value = value
    }

    fun selectScript(filter: KanaScriptFilter) {
        scriptFilterFlow.value = filter
    }

    fun retry() = load()

    private fun load() {
        viewModelScope.launch {
            allKana.value = StaticLibraryState.Loading
            try {
                allKana.value = StaticLibraryState.Ready(reference.listKana())
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                allKana.value = StaticLibraryState.Error(error.message ?: "Could not load kana charts.")
            }
        }
    }
}

data class RadicalsLibraryUiState(
    val query: String = "",
    val content: StaticLibraryState<RadicalSummary> = StaticLibraryState.Loading,
)

class RadicalsLibraryViewModel(private val reference: ReferenceCatalog) : ViewModel() {
    private val allRadicals = MutableStateFlow<StaticLibraryState<RadicalSummary>>(StaticLibraryState.Loading)
    private val queryFlow = MutableStateFlow("")

    val uiState: StateFlow<RadicalsLibraryUiState> =
        combine(allRadicals, queryFlow) { loaded, q ->
            val content = when (loaded) {
                StaticLibraryState.Loading -> StaticLibraryState.Loading
                is StaticLibraryState.Error -> loaded
                is StaticLibraryState.Ready -> {
                    val needle = q.trim()
                    val filtered = if (needle.isEmpty()) loaded.items else loaded.items.filter { item ->
                        item.character.contains(needle, ignoreCase = true) ||
                            item.meaning.contains(needle, ignoreCase = true) ||
                            item.reading.contains(needle, ignoreCase = true)
                    }
                    StaticLibraryState.Ready(
                        filtered.sortedWith(
                            compareBy<RadicalSummary>(
                                { it.strokeCount ?: Int.MAX_VALUE },
                                { it.sequence ?: Int.MAX_VALUE },
                                { it.code },
                            ),
                        ),
                    )
                }
            }
            RadicalsLibraryUiState(query = q, content = content)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RadicalsLibraryUiState())

    init {
        load()
    }

    fun onQueryChange(value: String) {
        queryFlow.value = value
    }

    fun retry() = load()

    private fun load() {
        viewModelScope.launch {
            allRadicals.value = StaticLibraryState.Loading
            try {
                allRadicals.value = StaticLibraryState.Ready(reference.listAllRadicals())
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                allRadicals.value = StaticLibraryState.Error(error.message ?: "Could not load radicals.")
            }
        }
    }
}

data class OutlierLibraryUiState(
    val showAncientForms: Boolean = false,
    val articleState: PagedSearchState<Unit, OutlierSummary> = PagedSearchState(
        query = "",
        filter = Unit,
        items = emptyList(),
        phase = SearchPhase.Loading,
    ),
    val characterQuery: String = "",
    val characterState: StaticLibraryState<OutlierCharacterSummary> = StaticLibraryState.Loading,
)

class OutlierLibraryViewModel(private val reference: ReferenceCatalog) : ViewModel() {
    private val articlePager = PagedSearchController<Unit, OutlierSummary>(
        initialFilter = Unit,
        pageSize = 50,
        scope = viewModelScope,
        fetchPage = { query, _, offset, limit -> reference.searchOutlier(query, offset, limit) },
    )

    private val showAncientFormsFlow = MutableStateFlow(false)
    private val allCharacters = MutableStateFlow<StaticLibraryState<OutlierCharacterSummary>>(StaticLibraryState.Loading)
    private val characterQueryFlow = MutableStateFlow("")

    val uiState: StateFlow<OutlierLibraryUiState> =
        combine(
            showAncientFormsFlow,
            articlePager.state,
            allCharacters,
            characterQueryFlow,
        ) { showAncientForms, articles, loadedCharacters, q ->
            val filteredCharacters = when (loadedCharacters) {
                StaticLibraryState.Loading -> StaticLibraryState.Loading
                is StaticLibraryState.Error -> loadedCharacters
                is StaticLibraryState.Ready -> {
                    val needle = q.trim()
                    val filtered = if (needle.isEmpty()) loadedCharacters.items else loadedCharacters.items.filter {
                        it.name.contains(needle, ignoreCase = true)
                    }
                    StaticLibraryState.Ready(filtered)
                }
            }
            OutlierLibraryUiState(
                showAncientForms = showAncientForms,
                articleState = articles,
                characterQuery = q,
                characterState = filteredCharacters,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = OutlierLibraryUiState(articleState = articlePager.state.value),
        )

    init {
        loadCharacters()
    }

    fun selectTab(ancientForms: Boolean) {
        showAncientFormsFlow.value = ancientForms
    }

    fun onArticleQueryChange(query: String) = articlePager.onQueryChange(query)
    fun loadMoreArticles() = articlePager.loadMore()
    fun retryArticles() = articlePager.retry()

    fun onCharacterQueryChange(query: String) {
        characterQueryFlow.value = query
    }

    fun retryCharacters() = loadCharacters()

    private fun loadCharacters() {
        viewModelScope.launch {
            allCharacters.value = StaticLibraryState.Loading
            try {
                allCharacters.value = StaticLibraryState.Ready(reference.listAllOutlierCharacters())
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                allCharacters.value = StaticLibraryState.Error(error.message ?: "Could not load ancient forms.")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun KanaLibraryScreen(
    viewModel: KanaLibraryViewModel,
    onStartPractice: (KanaScriptFilter, KanaPracticeMode, Boolean, List<String>) -> Unit = { _, _, _, _ -> },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val state = uiState.content
    val haptics = rememberKanjiHaptics()
    val colors = KanjiForgeTheme.colors

    var chartScript by rememberSaveable { mutableStateOf(KanaChartScript.HIRAGANA) }
    var selectionMode by rememberSaveable { mutableStateOf(false) }
    var selectedChars by remember { mutableStateOf<Set<String>>(emptySet()) }
    var hideHints by rememberSaveable { mutableStateOf(false) }
    var inspectedKana by remember { mutableStateOf<KanaSummary?>(null) }
    var showStudyMenu by remember { mutableStateOf(false) }

    val allKana = (state as? StaticLibraryState.Ready)?.items.orEmpty()
    val chartRows = remember(allKana, chartScript) {
        buildKanaChartRows(allKana, chartScript)
    }
    val visibleCharacters = remember(allKana, chartScript) {
        resolveKanaStudyCharacters(allKana, chartScript, emptySet())
    }
    val selectedInVisible = remember(visibleCharacters, selectedChars) {
        visibleCharacters.filter { it in selectedChars }
    }
    val studyCharacters = remember(visibleCharacters, selectedInVisible) {
        selectedInVisible.ifEmpty { visibleCharacters }
    }

    Column(Modifier.fillMaxSize()) {
        // Compact chart controls bar (selection toggle + hint visibility toggle)
        Surface(
            color = colors.topBarContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (selectionMode) {
                        Text(
                            text = if (selectedInVisible.isEmpty()) "Select kana to study" else "${selectedInVisible.size} selected",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f).padding(start = 4.dp),
                        )
                        TextButton(
                            onClick = {
                                haptics(KanjiHaptic.TICK)
                                selectedChars = if (selectedInVisible.size == visibleCharacters.size) {
                                    emptySet()
                                } else {
                                    visibleCharacters.toSet()
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(if (selectedInVisible.size == visibleCharacters.size) "None" else "All")
                        }
                    } else {
                        Text(
                            text = "Tap any kana to inspect · hold to select",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f).padding(start = 4.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            selectionMode = !selectionMode
                            if (!selectionMode) selectedChars = emptySet()
                        },
                    ) {
                        Icon(
                            imageVector = if (selectionMode) Icons.Filled.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                            contentDescription = "Toggle multi-select kana",
                            tint = if (selectionMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            hideHints = !hideHints
                        },
                    ) {
                        Icon(
                            imageVector = if (hideHints) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (hideHints) "Show romaji and counterpart" else "Hide romaji and counterpart",
                            tint = if (hideHints) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                HorizontalDivider(thickness = 0.75.dp, color = colors.dockBorder.copy(alpha = 0.55f))
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (val current = state) {
                StaticLibraryState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is StaticLibraryState.Error -> {
                    Column(
                        Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(current.message, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = viewModel::retry, shape = RoundedCornerShape(10.dp)) {
                            Text("Retry")
                        }
                    }
                }
                is StaticLibraryState.Ready -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        itemsIndexed(
                            items = chartRows,
                            key = { index, row ->
                                val firstChar = row.firstOrNull { it != null }?.primary?.character ?: "empty"
                                "kana-row-$index-$firstChar"
                            },
                            contentType = { _, _ -> "kana-row" },
                        ) { _, row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                row.forEach { cell ->
                                    if (cell == null) {
                                        Spacer(Modifier.weight(1f))
                                    } else {
                                        val isSelected = cell.primary.character in selectedChars
                                        val containerColor = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        }
                                        val borderColor = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            colors.cardBorder.copy(alpha = 0.75f)
                                        }
                                        val borderWidth = if (isSelected) 1.5.dp else 0.75.dp

                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = containerColor,
                                            border = BorderStroke(borderWidth, borderColor),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 58.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .combinedClickable(
                                                    onClick = {
                                                        haptics(KanjiHaptic.TICK)
                                                        if (selectionMode) {
                                                            val ch = cell.primary.character
                                                            selectedChars = if (ch in selectedChars) selectedChars - ch else selectedChars + ch
                                                        } else {
                                                            inspectedKana = cell.primary
                                                        }
                                                    },
                                                    onLongClick = {
                                                        haptics(KanjiHaptic.CONFIRM)
                                                        selectionMode = true
                                                        val ch = cell.primary.character
                                                        selectedChars = if (ch in selectedChars) selectedChars - ch else selectedChars + ch
                                                    },
                                                ),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center,
                                            ) {
                                                Text(
                                                    text = cell.primary.character,
                                                    fontFamily = FontFamily.Serif,
                                                    fontSize = 26.sp,
                                                    lineHeight = 30.sp,
                                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                                    textAlign = TextAlign.Center,
                                                )
                                                if (!hideHints) {
                                                    Spacer(Modifier.width(5.dp))
                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.Center,
                                                    ) {
                                                        cell.secondary?.let { sec ->
                                                            Text(
                                                                text = sec.character,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (isSelected) {
                                                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                                                } else {
                                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                                },
                                                                maxLines = 1,
                                                            )
                                                        }
                                                        Text(
                                                            text = cell.primary.reading,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (isSelected) {
                                                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurfaceVariant
                                                            },
                                                            maxLines = 1,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sticky bottom script-swap + STUDY dock matching the screenshot
        Surface(
            color = colors.dockContainer,
            modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
        ) {
            Column(Modifier.fillMaxWidth()) {
                HorizontalDivider(thickness = 0.75.dp, color = colors.dockBorder)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = allKana.isNotEmpty()) {
                                haptics(KanjiHaptic.TICK)
                                chartScript = chartScript.next()
                                selectedChars = emptySet()
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SwapVert,
                            contentDescription = "Switch script",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Column {
                            Text(
                                text = chartScript.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (selectedInVisible.isNotEmpty()) {
                                    "${selectedInVisible.size} selected"
                                } else {
                                    "${visibleCharacters.size} kana"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selectedInVisible.isNotEmpty()) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = {
                            haptics(KanjiHaptic.TAP)
                            showStudyMenu = true
                        },
                        enabled = visibleCharacters.isNotEmpty(),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    ) {
                        Text("STUDY", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showStudyMenu) {
        val countLabel = if (selectedInVisible.isNotEmpty()) {
            "${selectedInVisible.size} selected"
        } else {
            "${visibleCharacters.size} kana"
        }
        LibraryStudyMenuDialog(
            title = "${chartScript.label} ($countLabel)",
            onFlashcards = {
                showStudyMenu = false
                onStartPractice(chartScript.toPracticeFilter(), KanaPracticeMode.FLASHCARDS, true, studyCharacters)
            },
            onQuiz = {
                showStudyMenu = false
                onStartPractice(chartScript.toPracticeFilter(), KanaPracticeMode.QUIZ, true, studyCharacters)
            },
            onWriting = {
                showStudyMenu = false
                onStartPractice(chartScript.toPracticeFilter(), KanaPracticeMode.WRITING, true, studyCharacters)
            },
            onDismiss = { showStudyMenu = false },
        )
    }

    inspectedKana?.let { kana ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { inspectedKana = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            val details = listOf(kana.example, kana.meaning, kana.translation, kana.origin)
                .filter(String::isNotBlank)
                .joinToString(" · ")
            val tags = listOfNotNull(
                if (kana.katakana) "Katakana" else "Hiragana",
                if (kana.archaic) "Archaic" else null,
                if (kana.diacritic) "Diacritic" else null,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    KanjiGlyphBadge(glyph = kana.character, size = 68.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(kana.reading, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            tags.forEach { tag ->
                                MetaPill(
                                    text = tag,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                        if (details.isNotBlank()) {
                            Text(details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, colors.cardBorder),
                    ) {
                        JapaneseSpeechButton(kana.character, contentDescription = "Play kana reading")
                    }
                }

                if (kana.strokePaths.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    val playbackController = rememberStrokePlaybackController(
                        resetKey = kana.character,
                        totalStrokes = kana.strokePaths.size,
                        initialShowGuide = true,
                    )
                    val playback = playbackController.state
                    val activeVisible = if (playback.isPlaying || playback.visibleCount > 0) playback.visibleCount else 0

                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        StrokePathCanvas(
                            paths = kana.strokePaths,
                            modifier = Modifier.widthIn(max = 220.dp).fillMaxWidth().aspectRatio(1f),
                            showGuide = playback.showGuide,
                            activeCount = activeVisible,
                        )
                    }
                    StrokeOrderControls(
                        state = playback,
                        onTogglePlay = playbackController::togglePlay,
                        onStepNext = playbackController::stepNext,
                        showGuideToggle = true,
                        onToggleGuide = playbackController::toggleGuide,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun RadicalsLibraryScreen(
    viewModel: RadicalsLibraryViewModel,
    onBrowseRadical: (Int) -> Unit = {},
    onStartPractice: (RadicalPracticeMode, List<Int>) -> Unit = { _, _ -> },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val state = uiState.content
    val query = uiState.query
    val haptics = rememberKanjiHaptics()
    val colors = KanjiForgeTheme.colors

    var selectionMode by rememberSaveable { mutableStateOf(false) }
    var selectedCodes by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var hideHints by rememberSaveable { mutableStateOf(false) }
    var inspectedRadical by remember { mutableStateOf<RadicalSummary?>(null) }
    var showStudyMenu by remember { mutableStateOf(false) }

    val allRadicals = (state as? StaticLibraryState.Ready)?.items.orEmpty()
    val strokeGroups = remember(allRadicals) { groupRadicalsByStrokeCount(allRadicals) }
    val visibleCodes = remember(allRadicals) { allRadicals.map { it.code }.toSet() }
    val selectedVisible = remember(allRadicals, selectedCodes) {
        allRadicals.map { it.code }.filter { it in selectedCodes }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        // Search + Multi-select + Hint-visibility toolbar
        Surface(
            color = colors.topBarContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SearchBarField(
                        value = query,
                        onValueChange = viewModel::onQueryChange,
                        placeholder = "Search radical, meaning, or reading",
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            selectionMode = !selectionMode
                            if (!selectionMode) selectedCodes = emptySet()
                        },
                    ) {
                        Icon(
                            imageVector = if (selectionMode) Icons.Filled.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                            contentDescription = "Toggle multi-select radicals",
                            tint = if (selectionMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            hideHints = !hideHints
                        },
                    ) {
                        Icon(
                            imageVector = if (hideHints) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (hideHints) "Show meanings and readings" else "Hide meanings and readings",
                            tint = if (hideHints) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (selectionMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (selectedVisible.isEmpty()) "Tap radicals to select" else "${selectedVisible.size} selected",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = {
                                haptics(KanjiHaptic.TICK)
                                selectedCodes = if (selectedVisible.size == visibleCodes.size) {
                                    emptySet()
                                } else {
                                    visibleCodes
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        ) {
                            Text(if (selectedVisible.size == visibleCodes.size) "Clear all" else "Select all")
                        }
                    }
                }
                HorizontalDivider(thickness = 0.75.dp, color = colors.dockBorder.copy(alpha = 0.55f))
            }
        }

        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val columns = if (maxWidth >= 700.dp) 5 else 4
            val groupedRows = remember(strokeGroups, columns) {
                strokeGroups.map { group -> group to group.radicals.chunked(columns) }
            }
            when (val current = state) {
                StaticLibraryState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is StaticLibraryState.Error -> {
                    Column(
                        Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(current.message, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = viewModel::retry, shape = RoundedCornerShape(10.dp)) {
                            Text("Retry")
                        }
                    }
                }
                is StaticLibraryState.Ready -> {
                    if (current.items.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            EmptyMessage("No radicals found", "Try another search term.")
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            groupedRows.forEach { (group, chunked) ->
                                val groupCodes = group.radicals.map { it.code }
                                val allGroupSelected = groupCodes.isNotEmpty() && groupCodes.all { it in selectedCodes }

                                item(
                                    key = "rad-header-${group.strokeCount}",
                                    contentType = "radical-group-header",
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = group.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "${group.radicals.size}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(Modifier.weight(1f))
                                        if (selectionMode) {
                                            TextButton(
                                                onClick = {
                                                    haptics(KanjiHaptic.TICK)
                                                    selectedCodes = if (allGroupSelected) {
                                                        selectedCodes - groupCodes.toSet()
                                                    } else {
                                                        selectedCodes + groupCodes
                                                    }
                                                },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                            ) {
                                                Text(
                                                    text = if (allGroupSelected) "Deselect group" else "Select group",
                                                    style = MaterialTheme.typography.labelMedium,
                                                )
                                            }
                                        }
                                    }
                                }

                                itemsIndexed(
                                    items = chunked,
                                    key = { rowIndex, row -> "rad-${group.strokeCount}-$rowIndex-${row.first().code}" },
                                    contentType = { _, _ -> "radical-row" },
                                ) { _, row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        row.forEach { radical ->
                                            val isSelected = radical.code in selectedCodes
                                            val containerColor = if (isSelected) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surface
                                            }
                                            val borderColor = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                colors.cardBorder.copy(alpha = 0.75f)
                                            }
                                            val borderWidth = if (isSelected) 1.5.dp else 0.75.dp

                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = containerColor,
                                                border = BorderStroke(borderWidth, borderColor),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = if (hideHints) 64.dp else 86.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .combinedClickable(
                                                        onClick = {
                                                            haptics(KanjiHaptic.TICK)
                                                            if (selectionMode) {
                                                                selectedCodes = if (isSelected) {
                                                                    selectedCodes - radical.code
                                                                } else {
                                                                    selectedCodes + radical.code
                                                                }
                                                            } else {
                                                                inspectedRadical = radical
                                                            }
                                                        },
                                                        onLongClick = {
                                                            haptics(KanjiHaptic.CONFIRM)
                                                            selectionMode = true
                                                            selectedCodes = if (isSelected) {
                                                                selectedCodes - radical.code
                                                            } else {
                                                                selectedCodes + radical.code
                                                            }
                                                        },
                                                    ),
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 6.dp, vertical = 8.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center,
                                                ) {
                                                    Text(
                                                        text = radical.character.ifBlank { "·" },
                                                        fontFamily = FontFamily.Serif,
                                                        fontSize = 28.sp,
                                                        lineHeight = 32.sp,
                                                        color = if (isSelected) {
                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurface
                                                        },
                                                        textAlign = TextAlign.Center,
                                                    )
                                                    if (!hideHints) {
                                                        val subtitleText = radical.meaning
                                                            .ifBlank { radical.reading }
                                                        if (subtitleText.isNotBlank()) {
                                                            Spacer(Modifier.height(4.dp))
                                                            Text(
                                                                text = subtitleText,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (isSelected) {
                                                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                                                } else {
                                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                                },
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                textAlign = TextAlign.Center,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        repeat(columns - row.size) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                            item(key = "radicals-spacer") { Spacer(Modifier.height(12.dp)) }
                        }
                    }
                }
            }
        }

        // Sticky bottom Radicals + STUDY bar
        Surface(
            color = colors.dockContainer,
            modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
        ) {
            Column(Modifier.fillMaxWidth()) {
                HorizontalDivider(thickness = 0.75.dp, color = colors.dockBorder)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Radicals",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (selectedVisible.isNotEmpty()) {
                                "${selectedVisible.size} selected"
                            } else {
                                "${allRadicals.size} radicals"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (selectedVisible.isNotEmpty()) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                    Button(
                        onClick = {
                            haptics(KanjiHaptic.TAP)
                            showStudyMenu = true
                        },
                        enabled = allRadicals.isNotEmpty(),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    ) {
                        Text("STUDY", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showStudyMenu) {
        val countLabel = if (selectedVisible.isNotEmpty()) {
            "${selectedVisible.size} selected"
        } else {
            "${allRadicals.size} radicals"
        }
        val targetCodes = selectedVisible
        LibraryStudyMenuDialog(
            title = "Radicals ($countLabel)",
            onFlashcards = {
                showStudyMenu = false
                onStartPractice(RadicalPracticeMode.FLASHCARDS, targetCodes)
            },
            onQuiz = {
                showStudyMenu = false
                onStartPractice(RadicalPracticeMode.QUIZ, targetCodes)
            },
            onWriting = {
                showStudyMenu = false
                onStartPractice(RadicalPracticeMode.WRITING, targetCodes)
            },
            onDismiss = { showStudyMenu = false },
        )
    }

    inspectedRadical?.let { radical ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { inspectedRadical = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    KanjiGlyphBadge(glyph = radical.character.ifBlank { "·" }, size = 68.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = radical.meaning.ifBlank { "Radical ${radical.character}" },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            radical.reading.takeIf(String::isNotBlank)?.let { MetaPill(it) }
                            radical.strokeCount?.let { count ->
                                MetaPill(if (count == 1) "1 stroke" else "$count strokes")
                            }
                            radical.sequence?.let { seq -> MetaPill("No. $seq") }
                        }
                    }
                }

                if (radical.strokePaths.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    val playbackController = rememberStrokePlaybackController(
                        resetKey = radical.code,
                        totalStrokes = radical.strokePaths.size,
                        initialShowGuide = true,
                    )
                    val playback = playbackController.state
                    val activeVisible = if (playback.isPlaying || playback.visibleCount > 0) playback.visibleCount else 0

                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        StrokePathCanvas(
                            paths = radical.strokePaths,
                            modifier = Modifier.widthIn(max = 200.dp).fillMaxWidth().aspectRatio(1f),
                            showGuide = playback.showGuide,
                            activeCount = activeVisible,
                        )
                    }
                    StrokeOrderControls(
                        state = playback,
                        onTogglePlay = playbackController::togglePlay,
                        onStepNext = playbackController::stepNext,
                        showGuideToggle = true,
                        onToggleGuide = playbackController::toggleGuide,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val code = radical.code
                            inspectedRadical = null
                            onBrowseRadical(code)
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Text("Browse kanji")
                    }
                    Button(
                        onClick = {
                            val code = radical.code
                            inspectedRadical = null
                            selectedCodes = setOf(code)
                            selectionMode = true
                            showStudyMenu = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Text("Study")
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryStudyMenuDialog(
    title: String,
    onFlashcards: () -> Unit,
    onQuiz: () -> Unit,
    onWriting: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = KanjiForgeTheme.colors
    val haptics = rememberKanjiHaptics()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = {
                        haptics(KanjiHaptic.TAP)
                        onDismiss()
                    },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = "Close",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LibraryStudyMenuRow(
                    title = "Flashcard study",
                    subtitle = "Character rote memorization",
                    accent = colors.modeWritingAccent,
                    onClick = onFlashcards,
                )
                LibraryStudyMenuRow(
                    title = "Multiple choice quizzes",
                    subtitle = "Quick knowledge check",
                    accent = colors.modeQuizAccent,
                    onClick = onQuiz,
                )
                LibraryStudyMenuRow(
                    title = "Writing challenges",
                    subtitle = "Stroke detection and self-check",
                    accent = colors.jlptColor(2),
                    onClick = onWriting,
                )
            }
        },
        confirmButton = {},
    )
}

@Composable
private fun LibraryStudyMenuRow(
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button) {
                haptics(KanjiHaptic.TAP)
                onClick()
            }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.28f)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(15.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun OutlierLibraryScreen(viewModel: OutlierLibraryViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val articleState = uiState.articleState
    val characterState = uiState.characterState
    val characterQuery = uiState.characterQuery
    val showCharacters = uiState.showAncientForms
    val articleListState = rememberLazyListState()
    val characterListState = rememberLazyListState()
    val haptics = rememberKanjiHaptics()
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )

    val hasMoreArticles = !showCharacters && (articleState.phase as? SearchPhase.Ready)?.hasMore == true
    AutoLoadMoreEffect(
        listState = articleListState,
        enabled = hasMoreArticles,
        onLoadMore = viewModel::loadMoreArticles,
    )

    LazyColumn(
        state = if (showCharacters) characterListState else articleListState,
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "outlier-heading") {
            ScreenHeading(
                "OUTLIER REFERENCE",
                "Ideas behind the forms",
                "Readable article text and historical character forms from the local snapshot.",
            )
        }
        item(key = "outlier-tabs") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showCharacters,
                    onClick = {
                        haptics(KanjiHaptic.TICK)
                        viewModel.selectTab(false)
                    },
                    colors = chipColors,
                    label = { Text("Articles") },
                )
                FilterChip(
                    selected = showCharacters,
                    onClick = {
                        haptics(KanjiHaptic.TICK)
                        viewModel.selectTab(true)
                    },
                    colors = chipColors,
                    label = { Text("Ancient forms") },
                )
            }
        }

        if (!showCharacters) {
            item(key = "outlier-article-search") {
                SearchBarField(
                    value = articleState.query,
                    onValueChange = viewModel::onArticleQueryChange,
                    placeholder = "Search readable articles",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (articleState.phase is SearchPhase.Loading) {
                item(key = "outlier-article-loading") {
                    Box(Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            if (articleState.phase is SearchPhase.Empty) {
                item(key = "outlier-article-empty") { EmptyMessage("No articles found", "Try another keyword.") }
            }
            items(articleState.items, key = { "outlier-${it.id}" }, contentType = { "outlier-article" }) { item ->
                ForgeCard {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                item.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            if (item.keyConcept) {
                                MetaPill(
                                    text = "KEY CONCEPT",
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                        if (item.ancientForm.isNotBlank()) {
                            MetaPill(text = "Ancient form: ${item.ancientForm}")
                        }
                        Text(
                            item.text.ifBlank { "No readable article text in the snapshot." },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            when (val phase = articleState.phase) {
                is SearchPhase.Error -> item(key = "outlier-article-error") {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(phase.message, color = MaterialTheme.colorScheme.error)
                        Button(onClick = viewModel::retryArticles, shape = RoundedCornerShape(12.dp), modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Retry")
                        }
                    }
                }
                SearchPhase.Appending -> item(key = "outlier-article-appending") {
                    Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is SearchPhase.Ready -> if (phase.hasMore) {
                    item(key = "outlier-article-loadmore") {
                        TextButton(
                            onClick = viewModel::loadMoreArticles,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Text("Load more")
                        }
                    }
                }
                SearchPhase.Loading, SearchPhase.Empty -> Unit
            }
        } else {
            item(key = "outlier-char-search") {
                SearchBarField(
                    value = characterQuery,
                    onValueChange = viewModel::onCharacterQueryChange,
                    placeholder = "Search ancient forms",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            when (val current = characterState) {
                StaticLibraryState.Loading -> item(key = "outlier-char-loading") {
                    Box(Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is StaticLibraryState.Error -> item(key = "outlier-char-error") {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(current.message, color = MaterialTheme.colorScheme.error)
                        Button(onClick = viewModel::retryCharacters, shape = RoundedCornerShape(12.dp), modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Retry")
                        }
                    }
                }
                is StaticLibraryState.Ready -> {
                    if (current.items.isEmpty()) {
                        item(key = "outlier-char-empty") { EmptyMessage("No ancient forms found", "Try another keyword.") }
                    } else {
                        items(current.items, key = { "outlier-char-${it.id}" }, contentType = { "outlier-character" }) { item ->
                            ForgeCard {
                                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        MetaPill(text = "Historical form")
                                    }
                                    if (item.paths.isNotEmpty()) {
                                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                            StrokePathCanvas(
                                                paths = item.paths,
                                                modifier = Modifier.widthIn(max = 220.dp).fillMaxWidth().aspectRatio(1f),
                                                showGuide = false,
                                                activeCount = item.paths.size,
                                                viewBox = item.viewBox,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item(key = "outlier-spacer") { Spacer(Modifier.height(16.dp)) }
    }
}
