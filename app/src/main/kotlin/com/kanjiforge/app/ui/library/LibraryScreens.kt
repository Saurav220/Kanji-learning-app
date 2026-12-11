package com.kanjiforge.app.ui.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
                    StaticLibraryState.Ready(filtered)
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun KanaLibraryScreen(
    viewModel: KanaLibraryViewModel,
    onStartPractice: (KanaScriptFilter, KanaPracticeMode, Boolean) -> Unit = { _, _, _ -> },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val state = uiState.content
    val query = uiState.query
    val scriptFilter = uiState.scriptFilter
    val haptics = rememberKanjiHaptics()
    val colors = KanjiForgeTheme.colors
    var selectedKana by remember { mutableStateOf<KanaSummary?>(null) }
    var includeDakuten by remember { mutableStateOf(false) }
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 62.dp),
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "kana-heading", span = { GridItemSpan(maxLineSpan) }) {
            ScreenHeading(
                "REFERENCE LIBRARY",
                "Kana charts",
                "Tap any character to inspect stroke order and hear pronunciation.",
            )
        }
        item(key = "kana-search", span = { GridItemSpan(maxLineSpan) }) {
            SearchBarField(
                value = query,
                onValueChange = viewModel::onQueryChange,
                placeholder = "Search kana, reading, or example",
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item(key = "kana-filters", span = { GridItemSpan(maxLineSpan) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = scriptFilter == KanaScriptFilter.ALL,
                    onClick = {
                        haptics(KanjiHaptic.TICK)
                        viewModel.selectScript(KanaScriptFilter.ALL)
                    },
                    colors = chipColors,
                    label = { Text("All") },
                )
                FilterChip(
                    selected = scriptFilter == KanaScriptFilter.HIRAGANA,
                    onClick = {
                        haptics(KanjiHaptic.TICK)
                        viewModel.selectScript(KanaScriptFilter.HIRAGANA)
                    },
                    colors = chipColors,
                    label = { Text("Hiragana") },
                )
                FilterChip(
                    selected = scriptFilter == KanaScriptFilter.KATAKANA,
                    onClick = {
                        haptics(KanjiHaptic.TICK)
                        viewModel.selectScript(KanaScriptFilter.KATAKANA)
                    },
                    colors = chipColors,
                    label = { Text("Katakana") },
                )
            }
        }
        item(key = "kana-practice-card", span = { GridItemSpan(maxLineSpan) }) {
            ForgeCard {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Practice kana", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        FilterChip(
                            selected = includeDakuten,
                            onClick = {
                                haptics(KanjiHaptic.TICK)
                                includeDakuten = !includeDakuten
                            },
                            colors = chipColors,
                            label = { Text("Include dakuten") },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                onStartPractice(scriptFilter, KanaPracticeMode.QUIZ, includeDakuten)
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                        ) { Text("Kana quiz") }
                        androidx.compose.material3.OutlinedButton(
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                onStartPractice(scriptFilter, KanaPracticeMode.WRITING, includeDakuten)
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                        ) { Text("Write kana") }
                    }
                }
            }
        }

        when (val current = state) {
            StaticLibraryState.Loading -> {
                item(key = "kana-loading", span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            is StaticLibraryState.Error -> {
                item(key = "kana-error", span = { GridItemSpan(maxLineSpan) }) {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(current.message, color = MaterialTheme.colorScheme.error)
                        Button(onClick = viewModel::retry, shape = RoundedCornerShape(12.dp), modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Retry")
                        }
                    }
                }
            }
            is StaticLibraryState.Ready -> {
                if (current.items.isEmpty()) {
                    item(key = "kana-empty", span = { GridItemSpan(maxLineSpan) }) {
                        EmptyMessage("No entries found", "Try another query or script filter.")
                    }
                } else {
                    gridItems(current.items, key = { "kana-${it.character}" }, contentType = { "kana-cell" }) { item ->
                        ForgeCard(
                            onClick = { selectedKana = item },
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 70.dp).padding(horizontal = 4.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    item.character,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    item.reading,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
        }
        item(key = "kana-spacer", span = { GridItemSpan(maxLineSpan) }) { Spacer(Modifier.height(16.dp)) }
    }

    selectedKana?.let { kana ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedKana = null },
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RadicalsLibraryScreen(
    viewModel: RadicalsLibraryViewModel,
    onBrowseRadical: (Int) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val state = uiState.content
    val query = uiState.query

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "radicals-heading") {
            ScreenHeading("REFERENCE LIBRARY", "Radicals", "Tap any radical to browse matching kanji.")
        }
        item(key = "radicals-search") {
            SearchBarField(
                value = query,
                onValueChange = viewModel::onQueryChange,
                placeholder = "Search radical, meaning, or reading",
                modifier = Modifier.fillMaxWidth(),
            )
        }

        when (val current = state) {
            StaticLibraryState.Loading -> {
                item(key = "radicals-loading") {
                    Box(Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            is StaticLibraryState.Error -> {
                item(key = "radicals-error") {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(current.message, color = MaterialTheme.colorScheme.error)
                        Button(onClick = viewModel::retry, shape = RoundedCornerShape(12.dp), modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Retry")
                        }
                    }
                }
            }
            is StaticLibraryState.Ready -> {
                if (current.items.isEmpty()) {
                    item(key = "radicals-empty") { EmptyMessage("No radicals found", "Try another search term.") }
                } else {
                    items(current.items, key = { "radical-${it.code}" }, contentType = { "radical-card" }) { item ->
                        ForgeCard(onClick = { onBrowseRadical(item.code) }) {
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                KanjiGlyphBadge(glyph = item.character.ifBlank { "·" }, size = 50.dp)
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(item.meaning.ifBlank { "Meaning unavailable" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        item.reading.takeIf(String::isNotBlank)?.let { MetaPill(it) }
                                        item.strokeCount?.let { MetaPill("$it strokes") }
                                        item.sequence?.let { MetaPill("No. $it") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item(key = "radicals-spacer") { Spacer(Modifier.height(16.dp)) }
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
