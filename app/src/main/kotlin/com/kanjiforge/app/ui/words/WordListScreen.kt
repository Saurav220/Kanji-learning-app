package com.kanjiforge.app.ui.words

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kanjiforge.app.data.reference.ReferenceCatalog
import com.kanjiforge.app.data.reference.model.PartOfSpeech
import com.kanjiforge.app.data.reference.model.WordFilter
import com.kanjiforge.app.data.reference.model.WordSummary
import com.kanjiforge.app.domain.RecentActivityEntry
import com.kanjiforge.app.domain.RecentActivityKind
import com.kanjiforge.app.domain.StudyCatalog
import com.kanjiforge.app.domain.WordDecksState
import com.kanjiforge.app.domain.WordLevelSummary
import com.kanjiforge.app.domain.WordSearchQueryParser
import com.kanjiforge.app.domain.WordSearchTags
import com.kanjiforge.app.domain.WordTagDefinition
import com.kanjiforge.app.domain.WordTagGroup
import com.kanjiforge.app.ui.components.AutoLoadMoreEffect
import com.kanjiforge.app.ui.components.CreateStudyDeckDialog
import com.kanjiforge.app.ui.components.EmptyMessage
import com.kanjiforge.app.ui.components.ForgeCard
import com.kanjiforge.app.ui.components.ForgeProgressBar
import com.kanjiforge.app.ui.components.KanjiHaptic
import com.kanjiforge.app.ui.components.LevelCircleBadge
import com.kanjiforge.app.ui.components.LocalSnackbarHostState
import com.kanjiforge.app.ui.components.MetaPill
import com.kanjiforge.app.ui.components.SearchBarField
import com.kanjiforge.app.ui.components.SearchModeTabsRow
import com.kanjiforge.app.ui.components.SectionLabel
import com.kanjiforge.app.ui.components.rememberKanjiHaptics
import com.kanjiforge.app.ui.search.PagedSearchState
import com.kanjiforge.app.ui.search.PagedSearchViewModel
import com.kanjiforge.app.ui.search.SearchPhase
import com.kanjiforge.app.ui.theme.KanjiForgeTheme
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

data class WordListUiState(
    val search: PagedSearchState<WordFilter, WordSummary>,
    val decks: WordDecksState = WordDecksState.Loading,
    val tagCounts: Map<String, Int> = emptyMap(),
    val matchCount: Int? = null,
    val effectiveFilter: WordFilter = WordFilter(),
) {
    val hasActiveCriteria: Boolean
        get() = search.query.isNotBlank() || effectiveFilter != WordFilter()
}

@OptIn(FlowPreview::class)
class WordListViewModel(
    private val reference: ReferenceCatalog,
    private val studyCatalog: StudyCatalog,
) : PagedSearchViewModel<WordFilter, WordSummary>(
    initialFilter = WordFilter(),
    pageSize = 50,
    fetchPage = { query, filter, offset, limit ->
        studyCatalog.searchWordsPage(query, filter, offset, limit)
    },
) {
    private val tagCountsFlow = MutableStateFlow<Map<String, Int>>(emptyMap())
    private val matchCountFlow = MutableStateFlow<Int?>(null)

    val uiState: StateFlow<WordListUiState> = combine(
        state,
        studyCatalog.observeWordDecks(),
        tagCountsFlow,
        matchCountFlow,
    ) { searchState, decksState, tagCounts, matchCount ->
        val parsed = WordSearchQueryParser.parse(searchState.query, searchState.filter)
        WordListUiState(
            search = searchState,
            decks = decksState,
            tagCounts = tagCounts,
            matchCount = matchCount,
            effectiveFilter = parsed.effectiveFilter,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WordListUiState(search = state.value),
    )

    init {
        viewModelScope.launch {
            tagCountsFlow.value = runCatching { reference.countWordTags() }.getOrDefault(emptyMap())
        }
        viewModelScope.launch {
            state
                .map { it.query to it.filter }
                .distinctUntilChanged()
                .debounce(200L)
                .collectLatest { (query, filter) ->
                    if (query.isBlank() && filter == WordFilter()) {
                        matchCountFlow.value = null
                    } else {
                        matchCountFlow.value = runCatching {
                            studyCatalog.countWordsMatching(query, filter, cap = 1001)
                        }.getOrNull()
                    }
                }
        }
    }

    fun applyTagGroupSelection(group: WordTagGroup, selectedCodes: Set<String>) {
        val groupCodes = WordSearchTags.codesFor(group)
        val currentQuery = state.value.query
        val updatedQuery = WordSearchQueryParser.replaceGroupTagsInQuery(currentQuery, groupCodes, selectedCodes)
        updateFilter { current ->
            current.copy(tags = current.tags - groupCodes)
        }
        onQueryChange(updatedQuery)
    }

    fun applyQuickOptions(jlpt: Int?, commonOnly: Boolean, savedOnly: Boolean) {
        val updatedQuery = WordSearchQueryParser.updateQuickOptionsInQuery(
            rawQuery = state.value.query,
            jlpt = jlpt,
            commonOnly = commonOnly,
            savedOnly = savedOnly,
        )
        updateFilter { current ->
            current.copy(jlpt = null, commonOnly = false, savedOnly = false)
        }
        onQueryChange(updatedQuery)
    }

    fun insertCommandHint(token: String) {
        val current = state.value.query.trim()
        val updated = when {
            current.isEmpty() -> token
            WordSearchQueryParser.tokenize(current).any { it.equals(token, ignoreCase = true) } -> current
            else -> "$current $token"
        }
        onQueryChange(updated)
    }

    fun clearAllFilters() {
        onQueryChange("")
        updateFilter { WordFilter() }
    }

    suspend fun createDeckFromWords(name: String, wordIds: List<Long>): Result<String> = runCatching {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Deck name cannot be empty." }
        val distinctIds = wordIds.distinct()
        val setId = studyCatalog.createCollectionWithWords(trimmed, distinctIds)
        studyCatalog.recordRecentActivity(
            RecentActivityEntry(
                id = "collection:$setId",
                kind = RecentActivityKind.COLLECTION,
                title = trimmed,
                badge = "集",
                itemCount = distinctIds.size,
                setId = setId,
            ),
        )
        setId
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordListScreen(
    viewModel: WordListViewModel,
    onOpenWordDeck: (Int) -> Unit,
    onOpen: (Long) -> Unit,
    onSwitchToKanji: () -> Unit = {},
    onOpenCreatedDeck: (String) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val state = uiState.search
    val decksState = uiState.decks
    val listState = rememberLazyListState()
    val haptics = rememberKanjiHaptics()
    val colors = KanjiForgeTheme.colors
    val scope = rememberCoroutineScope()
    val snackbarHostState = LocalSnackbarHostState.current
    val effectiveFilter = uiState.effectiveFilter
    val hasActiveCriteria = uiState.hasActiveCriteria
    val hasMore = (state.phase as? SearchPhase.Ready)?.hasMore == true

    var showJlptDecks by rememberSaveable { mutableStateOf(false) }
    var activeTagDialogGroup by remember { mutableStateOf<WordTagGroup?>(null) }
    var showOptionsDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var selectedWordIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showCreateDeckDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.query, state.filter) {
        selectedWordIds = emptySet()
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )

    val wordsTabLabel = remember(uiState.matchCount, hasActiveCriteria) {
        val count = uiState.matchCount
        when {
            !hasActiveCriteria || count == null -> "WORDS"
            count > 1000 -> "WORDS (1000+)"
            else -> "WORDS ($count)"
        }
    }

    val fieldActive = remember(effectiveFilter.tags) {
        effectiveFilter.tags.any { it in WordSearchTags.codesFor(WordTagGroup.FIELD) }
    }
    val posActive = remember(effectiveFilter.tags, effectiveFilter.partOfSpeech) {
        effectiveFilter.partOfSpeech != null ||
            effectiveFilter.tags.any { it in WordSearchTags.codesFor(WordTagGroup.PART_OF_SPEECH) }
    }
    val miscActive = remember(effectiveFilter.tags) {
        effectiveFilter.tags.any { it in WordSearchTags.codesFor(WordTagGroup.MISC) }
    }
    val optionsActive = effectiveFilter.jlpt != null || effectiveFilter.commonOnly || effectiveFilter.savedOnly

    AutoLoadMoreEffect(
        listState = listState,
        enabled = hasMore,
        onLoadMore = viewModel::loadMore,
    )

    Column(Modifier.fillMaxSize().imePadding()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.topBarContainer)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            SearchBarField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                placeholder = "Search words, readings, romaji, or -comp",
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SearchModeTabsRow(
            wordsSelected = true,
            wordsLabel = wordsTabLabel,
            onSelectWords = {},
            onSelectKanji = onSwitchToKanji,
        )

        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val columns = if (maxWidth >= 700.dp) 2 else 1
            val itemRows = remember(state.items, columns) { state.items.chunked(columns) }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = if (columns > 1) 24.dp else 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!hasActiveCriteria) {
                    item(key = "word-decks-toggle") {
                        ForgeCard(onClick = { showJlptDecks = !showJlptDecks }) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "Quiz by JLPT level",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        "Study N5–N1 vocabulary decks with flashcards or quizzes",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Icon(
                                    if (showJlptDecks) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = "Toggle JLPT word decks",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    if (showJlptDecks) {
                        when (val decks = decksState) {
                            WordDecksState.Loading -> {
                                item(key = "word-decks-loading") {
                                    Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator()
                                    }
                                }
                            }
                            is WordDecksState.Error -> {
                                item(key = "word-decks-error") {
                                    Text(decks.message, color = MaterialTheme.colorScheme.error)
                                }
                            }
                            is WordDecksState.Ready -> {
                                val deckRows = decks.levels.chunked(columns)
                                itemsIndexed(
                                    deckRows,
                                    key = { _, row -> "word-deck-row-${row.first().level}" },
                                    contentType = { _, _ -> "word-deck-row" },
                                ) { _, row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        row.forEach { summary ->
                                            WordLevelDeckCard(
                                                summary = summary,
                                                accent = colors.jlptColor(summary.level),
                                                modifier = Modifier.weight(1f),
                                                onClick = { onOpenWordDeck(summary.level) },
                                            )
                                        }
                                        if (row.size < columns) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "word-search-hints-header") {
                        Text(
                            text = "Search using kanji, kana, romaji, or any of the special commands below. Tap one to try it:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                        )
                    }

                    items(
                        items = WordSearchQueryParser.commandHints,
                        key = { "hint-${it.token}" },
                        contentType = { "command-hint" },
                    ) { hint ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    haptics(KanjiHaptic.TICK)
                                    viewModel.onQueryChange(hint.insertToken)
                                }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.widthIn(min = 56.dp),
                            ) {
                                Text(
                                    text = hint.token,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                            Text(
                                text = hint.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                } else {
                    item(key = "word-active-chips") {
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            effectiveFilter.jlpt?.let { level ->
                                FilterChip(
                                    selected = true,
                                    onClick = {
                                        haptics(KanjiHaptic.TICK)
                                        viewModel.applyQuickOptions(
                                            jlpt = null,
                                            commonOnly = effectiveFilter.commonOnly,
                                            savedOnly = effectiveFilter.savedOnly,
                                        )
                                    },
                                    colors = chipColors,
                                    label = { Text("N$level") },
                                    trailingIcon = { Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                )
                            }
                            if (effectiveFilter.commonOnly) {
                                FilterChip(
                                    selected = true,
                                    onClick = {
                                        haptics(KanjiHaptic.TICK)
                                        viewModel.applyQuickOptions(
                                            jlpt = effectiveFilter.jlpt,
                                            commonOnly = false,
                                            savedOnly = effectiveFilter.savedOnly,
                                        )
                                    },
                                    colors = chipColors,
                                    label = { Text("Common") },
                                    trailingIcon = { Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                )
                            }
                            if (effectiveFilter.savedOnly) {
                                FilterChip(
                                    selected = true,
                                    onClick = {
                                        haptics(KanjiHaptic.TICK)
                                        viewModel.applyQuickOptions(
                                            jlpt = effectiveFilter.jlpt,
                                            commonOnly = effectiveFilter.commonOnly,
                                            savedOnly = false,
                                        )
                                    },
                                    colors = chipColors,
                                    label = { Text("Favorites") },
                                    trailingIcon = { Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                )
                            }
                            effectiveFilter.tags.sorted().forEach { code ->
                                val tagLabel = WordSearchTags.labelForTag(code) ?: "-$code"
                                FilterChip(
                                    selected = true,
                                    onClick = {
                                        haptics(KanjiHaptic.TICK)
                                        val nextTokens = WordSearchQueryParser.tokenize(state.query)
                                            .filterNot { it.equals("-$code", ignoreCase = true) }
                                        viewModel.updateFilter { it.copy(tags = it.tags - code) }
                                        viewModel.onQueryChange(nextTokens.joinToString(" "))
                                    },
                                    colors = chipColors,
                                    label = { Text("$tagLabel (-$code)") },
                                    trailingIcon = { Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                )
                            }
                            effectiveFilter.partOfSpeech?.let { pos ->
                                FilterChip(
                                    selected = true,
                                    onClick = {
                                        haptics(KanjiHaptic.TICK)
                                        viewModel.updateFilter { it.copy(partOfSpeech = null) }
                                    },
                                    colors = chipColors,
                                    label = { Text(pos.label) },
                                    trailingIcon = { Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                )
                            }
                            FilterChip(
                                selected = false,
                                onClick = {
                                    haptics(KanjiHaptic.TICK)
                                    viewModel.clearAllFilters()
                                },
                                label = { Text("Reset all") },
                                trailingIcon = { Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            )
                        }
                    }

                    if (state.items.isNotEmpty()) {
                        item(key = "word-select-all-bar") {
                            val loadedIds = state.items.mapTo(linkedSetOf()) { it.id }
                            val selectedLoadedCount = loadedIds.count { it in selectedWordIds }
                            val allSelected = loadedIds.isNotEmpty() && selectedLoadedCount == loadedIds.size
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        haptics(KanjiHaptic.TICK)
                                        selectedWordIds = if (allSelected) {
                                            emptySet()
                                        } else {
                                            loadedIds
                                        }
                                    }
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Checkbox(
                                    checked = allSelected,
                                    onCheckedChange = { checked ->
                                        haptics(KanjiHaptic.TICK)
                                        selectedWordIds = if (checked) loadedIds else emptySet()
                                    },
                                )
                                Text(
                                    text = if (selectedLoadedCount > 0) {
                                        "$selectedLoadedCount of ${state.items.size} selected"
                                    } else {
                                        "Select all (${state.items.size})"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (selectedLoadedCount > 0) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    fontWeight = if (selectedLoadedCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f),
                                )
                                if (selectedWordIds.isNotEmpty()) {
                                    Button(
                                        onClick = {
                                            haptics(KanjiHaptic.TAP)
                                            showCreateDeckDialog = true
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    ) {
                                        Text("CREATE DECK", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }

                    if (state.phase is SearchPhase.Loading) {
                        item(key = "word-loading") {
                            Box(Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    if (state.phase is SearchPhase.Empty) {
                        item(key = "word-empty") {
                            EmptyMessage("No words found", "Try adjusting your search query or active filters.")
                        }
                    }

                    itemsIndexed(itemRows, key = { _, row -> row.first().id }, contentType = { _, _ -> "word-row" }) { _, row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            row.forEach { word ->
                                val isSelected = word.id in selectedWordIds
                                val inSelectionMode = selectedWordIds.isNotEmpty()
                                val toggleWord = {
                                    haptics(KanjiHaptic.TICK)
                                    selectedWordIds = if (isSelected) {
                                        selectedWordIds - word.id
                                    } else {
                                        selectedWordIds + word.id
                                    }
                                }
                                WordSearchResultCard(
                                    word = word,
                                    selected = isSelected,
                                    showCheckbox = inSelectionMode,
                                    onClick = {
                                        if (inSelectionMode) toggleWord() else onOpen(word.id)
                                    },
                                    onLongClick = toggleWord,
                                    onToggleSelect = toggleWord,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (row.size < columns) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }

                    when (val phase = state.phase) {
                        is SearchPhase.Error -> {
                            item(key = "word-error") {
                                Column(
                                    Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(phase.message, color = MaterialTheme.colorScheme.error)
                                    Button(onClick = viewModel::retry, shape = RoundedCornerShape(10.dp), modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text("Retry")
                                    }
                                }
                            }
                        }
                        SearchPhase.Appending -> {
                            item(key = "word-appending") {
                                Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            }
                        }
                        is SearchPhase.Ready -> {
                            if (phase.hasMore) {
                                item(key = "word-load-more") {
                                    TextButton(
                                        onClick = viewModel::loadMore,
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    ) {
                                        Text("Load more")
                                    }
                                }
                            }
                        }
                        SearchPhase.Loading, SearchPhase.Empty -> Unit
                    }
                }
                item(key = "word-bottom-spacer") { Spacer(Modifier.height(12.dp)) }
            }
        }

        // Bottom 5-icon filter bar (Field of application, Part of speech, Usage & dialect, Options, Info)
        WordSearchFilterBar(
            fieldActive = fieldActive,
            posActive = posActive,
            miscActive = miscActive,
            optionsActive = optionsActive,
            onOpenField = { activeTagDialogGroup = WordTagGroup.FIELD },
            onOpenPos = { activeTagDialogGroup = WordTagGroup.PART_OF_SPEECH },
            onOpenMisc = { activeTagDialogGroup = WordTagGroup.MISC },
            onOpenOptions = { showOptionsDialog = true },
            onOpenHelp = { showHelpDialog = true },
        )
    }

    activeTagDialogGroup?.let { group ->
        val groupCodes = remember(group) { WordSearchTags.codesFor(group) }
        val initialSelected = remember(group, effectiveFilter.tags) {
            effectiveFilter.tags.filterTo(linkedSetOf()) { it in groupCodes }
        }
        WordTagFilterDialog(
            group = group,
            tagCounts = uiState.tagCounts,
            initialSelected = initialSelected,
            onConfirm = { selected ->
                viewModel.applyTagGroupSelection(group, selected)
                activeTagDialogGroup = null
            },
            onDismiss = { activeTagDialogGroup = null },
        )
    }

    if (showOptionsDialog) {
        WordSearchOptionsDialog(
            initialJlpt = effectiveFilter.jlpt,
            initialCommonOnly = effectiveFilter.commonOnly,
            initialSavedOnly = effectiveFilter.savedOnly,
            onConfirm = { jlpt, commonOnly, savedOnly ->
                viewModel.applyQuickOptions(jlpt = jlpt, commonOnly = commonOnly, savedOnly = savedOnly)
                showOptionsDialog = false
            },
            onDismiss = { showOptionsDialog = false },
        )
    }

    if (showHelpDialog) {
        WordSearchHelpDialog(
            onInsertHint = { token ->
                viewModel.insertCommandHint(token)
                showHelpDialog = false
            },
            onDismiss = { showHelpDialog = false },
        )
    }

    if (showCreateDeckDialog && selectedWordIds.isNotEmpty()) {
        val orderedSelectedIds = remember(state.items, selectedWordIds) {
            val fromVisible = state.items.map { it.id }.filter { it in selectedWordIds }
            val extra = selectedWordIds.filter { it !in fromVisible }
            fromVisible + extra
        }
        CreateStudyDeckDialog(
            itemCountLabel = "${orderedSelectedIds.size} word${if (orderedSelectedIds.size == 1) "" else "s"} selected",
            suggestedName = WordSearchQueryParser.suggestDeckName(state.query, effectiveFilter),
            onCreate = { deckName ->
                showCreateDeckDialog = false
                scope.launch {
                    viewModel.createDeckFromWords(deckName, orderedSelectedIds)
                        .onSuccess { setId ->
                            haptics(KanjiHaptic.CONFIRM)
                            selectedWordIds = emptySet()
                            snackbarHostState?.showSnackbar(
                                "Deck \"$deckName\" created.",
                                duration = SnackbarDuration.Short,
                            )
                            onOpenCreatedDeck(setId)
                        }
                        .onFailure { err ->
                            haptics(KanjiHaptic.REJECT)
                            snackbarHostState?.showSnackbar(
                                err.message ?: "Could not create deck.",
                                duration = SnackbarDuration.Short,
                            )
                        }
                }
            },
            onDismiss = { showCreateDeckDialog = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun WordSearchResultCard(
    word: WordSummary,
    selected: Boolean,
    showCheckbox: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = KanjiForgeTheme.colors
    val headword = word.forms.firstOrNull()?.takeIf(String::isNotBlank)
        ?: word.readings.firstOrNull().orEmpty()
    val primaryReading = word.readings.firstOrNull().orEmpty()
    val romajiLine = word.romaji.firstOrNull().orEmpty()
    val posSummary = remember(word.tags) {
        word.tags.mapNotNull { code ->
            WordSearchTags.byCode[code]?.takeIf { it.group == WordTagGroup.PART_OF_SPEECH }?.label
        }.distinct().take(3).joinToString(", ")
    }
    val fieldTags = remember(word.tags) {
        word.tags.mapNotNull { code ->
            WordSearchTags.byCode[code]?.takeIf { it.group == WordTagGroup.FIELD }?.label?.lowercase(Locale.ROOT)
        }.distinct().take(4)
    }
    val glossLines = remember(word.glosses, word.translation) {
        if (word.glosses.isNotEmpty()) word.glosses.take(4)
        else listOf(word.translation.ifBlank { "Meaning unavailable" })
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 0.75.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else colors.cardBorder.copy(alpha = 0.75f),
        ),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (showCheckbox) {
                    Checkbox(
                        checked = selected,
                        onCheckedChange = { onToggleSelect() },
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(Modifier.weight(1f)) {
                    if (primaryReading.isNotBlank() && primaryReading != headword) {
                        Text(
                            text = primaryReading,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = headword,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (romajiLine.isNotBlank()) {
                        Text(
                            text = romajiLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (word.common) {
                        MetaPill(
                            text = "C",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    word.jlpt?.let { level ->
                        val tint = colors.jlptColor(level)
                        MetaPill(
                            text = "N$level",
                            containerColor = tint.copy(alpha = 0.14f),
                            contentColor = tint,
                        )
                    }
                }
            }

            if (posSummary.isNotBlank()) {
                Text(
                    text = posSummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            glossLines.forEachIndexed { index, gloss ->
                val isLast = index == glossLines.lastIndex
                val annotated = buildAnnotatedString {
                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Medium)) {
                        append("${index + 1}. ")
                    }
                    append(gloss)
                    if (isLast && fieldTags.isNotEmpty()) {
                        append(" ")
                        fieldTags.forEachIndexed { tagIdx, tagName ->
                            if (tagIdx > 0) append(" ")
                            withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)) {
                                append("[$tagName]")
                            }
                        }
                    }
                }
                Text(
                    text = annotated,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun WordSearchFilterBar(
    fieldActive: Boolean,
    posActive: Boolean,
    miscActive: Boolean,
    optionsActive: Boolean,
    onOpenField: () -> Unit,
    onOpenPos: () -> Unit,
    onOpenMisc: () -> Unit,
    onOpenOptions: () -> Unit,
    onOpenHelp: () -> Unit,
) {
    val colors = KanjiForgeTheme.colors
    val haptics = rememberKanjiHaptics()

    Surface(
        color = colors.dockContainer,
        modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
    ) {
        Column(Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 0.75.dp, color = colors.dockBorder)
            Row(
                modifier = Modifier.fillMaxWidth().height(50.dp).padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterBarIconButton(
                    icon = Icons.Outlined.Language,
                    contentDescription = "Field of application",
                    active = fieldActive,
                    onClick = {
                        haptics(KanjiHaptic.TICK)
                        onOpenField()
                    },
                )
                FilterBarIconButton(
                    icon = Icons.Outlined.LocalOffer,
                    contentDescription = "Part of speech",
                    active = posActive,
                    onClick = {
                        haptics(KanjiHaptic.TICK)
                        onOpenPos()
                    },
                )
                FilterBarIconButton(
                    icon = Icons.Outlined.Extension,
                    contentDescription = "Usage and dialect",
                    active = miscActive,
                    onClick = {
                        haptics(KanjiHaptic.TICK)
                        onOpenMisc()
                    },
                )
                FilterBarIconButton(
                    icon = Icons.Outlined.Settings,
                    contentDescription = "JLPT and quick options",
                    active = optionsActive,
                    onClick = {
                        haptics(KanjiHaptic.TICK)
                        onOpenOptions()
                    },
                )
                FilterBarIconButton(
                    icon = Icons.Outlined.Info,
                    contentDescription = "Search commands guide",
                    active = false,
                    onClick = {
                        haptics(KanjiHaptic.TICK)
                        onOpenHelp()
                    },
                )
            }
        }
    }
}

@Composable
private fun FilterBarIconButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Box(contentAlignment = Alignment.TopEnd) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (active) {
            Box(
                modifier = Modifier
                    .padding(top = 8.dp, end = 8.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}

@Composable
private fun WordTagFilterDialog(
    group: WordTagGroup,
    tagCounts: Map<String, Int>,
    initialSelected: Set<String>,
    onConfirm: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    val colors = KanjiForgeTheme.colors
    var draftSelection by remember(group, initialSelected) { mutableStateOf(initialSelected) }
    val numberFormat = remember { NumberFormat.getIntegerInstance(Locale.US) }

    val sortedItems: List<WordTagDefinition> = remember(group, tagCounts) {
        val defs = WordSearchTags.definitionsFor(group)
        if (tagCounts.isEmpty()) defs
        else defs.sortedByDescending { tagCounts[it.code] ?: 0 }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp),
        ) {
            Column(Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = group.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = group.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider(thickness = 0.75.dp, color = colors.dockBorder.copy(alpha = 0.65f))

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false).fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    items(sortedItems, key = { it.code }, contentType = { "word-tag" }) { tag ->
                        val checked = tag.code in draftSelection
                        val count = tagCounts[tag.code]
                        val countLabel = if (count != null) {
                            "${numberFormat.format(count)} words (-${tag.code})"
                        } else {
                            "(-${tag.code})"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptics(KanjiHaptic.TICK)
                                    draftSelection = if (checked) draftSelection - tag.code else draftSelection + tag.code
                                }
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = tag.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = countLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    haptics(KanjiHaptic.TICK)
                                    draftSelection = if (isChecked) draftSelection + tag.code else draftSelection - tag.code
                                },
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 0.75.dp, color = colors.dockBorder.copy(alpha = 0.65f))

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            draftSelection = emptySet()
                        },
                    ) {
                        Text("RESET", fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) {
                        Text("CANCEL", fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(
                        onClick = {
                            haptics(KanjiHaptic.CONFIRM)
                            onConfirm(draftSelection)
                        },
                    ) {
                        Text("OK", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordSearchOptionsDialog(
    initialJlpt: Int?,
    initialCommonOnly: Boolean,
    initialSavedOnly: Boolean,
    onConfirm: (jlpt: Int?, commonOnly: Boolean, savedOnly: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    val colors = KanjiForgeTheme.colors
    var selectedJlpt by remember(initialJlpt) { mutableStateOf(initialJlpt) }
    var commonOnly by remember(initialCommonOnly) { mutableStateOf(initialCommonOnly) }
    var savedOnly by remember(initialSavedOnly) { mutableStateOf(initialSavedOnly) }
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Search options",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Filter by JLPT level or word status",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider(thickness = 0.75.dp, color = colors.dockBorder.copy(alpha = 0.65f))

                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionLabel("JLPT LEVEL")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            (5 downTo 1).forEach { level ->
                                FilterChip(
                                    selected = selectedJlpt == level,
                                    onClick = {
                                        haptics(KanjiHaptic.TICK)
                                        selectedJlpt = if (selectedJlpt == level) null else level
                                    },
                                    colors = chipColors,
                                    label = { Text("N$level (n$level)") },
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                haptics(KanjiHaptic.TICK)
                                commonOnly = !commonOnly
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Common words only", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Command: -c",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Checkbox(checked = commonOnly, onCheckedChange = { commonOnly = it })
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                haptics(KanjiHaptic.TICK)
                                savedOnly = !savedOnly
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Favorites only", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Command: -f",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Checkbox(checked = savedOnly, onCheckedChange = { savedOnly = it })
                    }
                }

                HorizontalDivider(thickness = 0.75.dp, color = colors.dockBorder.copy(alpha = 0.65f))

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            selectedJlpt = null
                            commonOnly = false
                            savedOnly = false
                        },
                    ) {
                        Text("RESET", fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) {
                        Text("CANCEL", fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(
                        onClick = {
                            haptics(KanjiHaptic.CONFIRM)
                            onConfirm(selectedJlpt, commonOnly, savedOnly)
                        },
                    ) {
                        Text("OK", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun WordSearchHelpDialog(
    onInsertHint: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = KanjiForgeTheme.colors

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp),
        ) {
            Column(Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Search commands",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Combine multiple commands with spaces. Tap any example to insert it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider(thickness = 0.75.dp, color = colors.dockBorder.copy(alpha = 0.65f))

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(
                        items = WordSearchQueryParser.commandHints,
                        key = { "help-${it.token}" },
                        contentType = { "help-hint" },
                    ) { hint ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onInsertHint(hint.insertToken) }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.widthIn(min = 56.dp),
                            ) {
                                Text(
                                    text = hint.token,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                            Text(
                                text = hint.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 0.75.dp, color = colors.dockBorder.copy(alpha = 0.65f))

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("CLOSE", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun WordLevelDeckCard(
    summary: WordLevelSummary,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val progress = if (summary.totalWords > 0) {
        (summary.learned.toFloat() / summary.totalWords).coerceIn(0f, 1f)
    } else {
        0f
    }

    ForgeCard(onClick = onClick, modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LevelCircleBadge(label = "N${summary.level}", accent = accent)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "JLPT N${summary.level}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "${summary.totalWords} words · ${summary.learned} studied",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (summary.due > 0) {
                    MetaPill(
                        text = "${summary.due} due",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
                Icon(
                    Icons.Outlined.ChevronRight,
                    contentDescription = "Open JLPT N${summary.level} word sets",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ForgeProgressBar(progress = progress, color = accent, height = 4.dp)
        }
    }
}
