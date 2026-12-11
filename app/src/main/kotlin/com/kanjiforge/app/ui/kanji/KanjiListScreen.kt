package com.kanjiforge.app.ui.kanji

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kanjiforge.app.data.reference.ReferenceCatalog
import com.kanjiforge.app.data.reference.model.KanjiFilter
import com.kanjiforge.app.data.reference.model.KanjiSummary
import com.kanjiforge.app.data.reference.model.RadicalSummary
import com.kanjiforge.app.data.reference.model.StudyRatingFilter
import com.kanjiforge.app.domain.HandwritingMatch
import com.kanjiforge.app.domain.HandwritingRecognizer
import com.kanjiforge.app.domain.StrokePoint
import com.kanjiforge.app.domain.StudyCatalog
import com.kanjiforge.app.domain.displayLabel
import com.kanjiforge.app.domain.gradeLabel
import com.kanjiforge.app.ui.components.AutoLoadMoreEffect
import com.kanjiforge.app.ui.components.EmptyMessage
import com.kanjiforge.app.ui.components.ForgeCard
import com.kanjiforge.app.ui.components.KanjiDrawingPad
import com.kanjiforge.app.ui.components.KanjiGlyphBadge
import com.kanjiforge.app.ui.components.KanjiHaptic
import com.kanjiforge.app.ui.components.KanjiListRow
import com.kanjiforge.app.ui.components.ScreenHeading
import com.kanjiforge.app.ui.components.SearchBarField
import com.kanjiforge.app.ui.components.rememberKanjiHaptics
import com.kanjiforge.app.ui.search.PagedSearchState
import com.kanjiforge.app.ui.search.PagedSearchViewModel
import com.kanjiforge.app.ui.search.SearchPhase
import com.kanjiforge.app.ui.theme.KanjiForgeTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class HandwritingSearchState(
    val strokes: List<List<Offset>> = emptyList(),
    val matches: List<HandwritingMatch> = emptyList(),
    val isRecognizing: Boolean = false,
)

data class KanjiListUiState(
    val search: PagedSearchState<KanjiFilter, KanjiSummary>,
    val radicals: List<RadicalSummary> = emptyList(),
    val handwriting: HandwritingSearchState = HandwritingSearchState(),
)

class KanjiListViewModel(
    initialGrade: Int?,
    studyCatalog: StudyCatalog,
    private val reference: ReferenceCatalog,
    initialRadical: Int? = null,
    initialSavedOnly: Boolean = false,
) : PagedSearchViewModel<KanjiFilter, KanjiSummary>(
    initialFilter = KanjiFilter(
        grade = initialGrade,
        radicals = initialRadical?.let { setOf(it) } ?: emptySet(),
        savedOnly = initialSavedOnly,
    ),
    pageSize = 60,
    fetchPage = { query, filter, offset, limit ->
        studyCatalog.searchKanjiPage(query, filter, offset, limit)
    },
) {
    private val radicalsFlow = MutableStateFlow<List<RadicalSummary>>(emptyList())
    private val handwritingFlow = MutableStateFlow(HandwritingSearchState())
    private var handwritingJob: Job? = null

    val uiState: StateFlow<KanjiListUiState> = combine(
        state,
        radicalsFlow,
        handwritingFlow,
    ) { searchState, radicals, handwriting ->
        KanjiListUiState(search = searchState, radicals = radicals, handwriting = handwriting)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = KanjiListUiState(search = state.value),
    )

    init {
        viewModelScope.launch {
            radicalsFlow.value = runCatching { reference.listAllRadicals() }.getOrDefault(emptyList())
        }
    }

    fun onHandwritingPathsChange(paths: List<List<Offset>>) {
        handwritingFlow.value = handwritingFlow.value.copy(strokes = paths, isRecognizing = paths.isNotEmpty())
        handwritingJob?.cancel()
        if (paths.isEmpty()) {
            handwritingFlow.value = HandwritingSearchState()
            return
        }
        handwritingJob = viewModelScope.launch {
            val count = paths.size
            val minStrokes = (count - 1).coerceAtLeast(1)
            val maxStrokes = count + 2
            val matches = withContext(Dispatchers.Default) {
                val candidates = runCatching {
                    reference.listKanjiStrokeCandidates(minStrokes, maxStrokes, limit = 600)
                }.getOrDefault(emptyList())
                val drawn = paths.map { stroke -> stroke.map { StrokePoint(it.x, it.y) } }
                HandwritingRecognizer.recognize(drawn, candidates, limit = 14)
            }
            handwritingFlow.value = handwritingFlow.value.copy(
                matches = matches,
                isRecognizing = false,
            )
        }
    }

    fun undoHandwritingStroke() {
        val current = handwritingFlow.value.strokes
        if (current.isNotEmpty()) onHandwritingPathsChange(current.dropLast(1))
    }

    fun clearHandwriting() {
        onHandwritingPathsChange(emptyList())
    }
}

@Composable
fun KanjiListScreen(
    viewModel: KanjiListViewModel,
    onOpen: (Int) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val state = uiState.search
    val radicals = uiState.radicals
    val listState = rememberLazyListState()
    val haptics = rememberKanjiHaptics()
    val colors = KanjiForgeTheme.colors
    var showRadicalPicker by remember { mutableStateOf(false) }
    var showHandwritingSheet by remember { mutableStateOf(false) }

    val filter = state.filter
    val selectedRadicals = filter.effectiveRadicals
    val hasActiveFilters = filter != KanjiFilter()
    val hasMore = (state.phase as? SearchPhase.Ready)?.hasMore == true
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
        selectedTrailingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )

    AutoLoadMoreEffect(
        listState = listState,
        enabled = hasMore,
        onLoadMore = viewModel::loadMore,
    )

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 700.dp) 2 else 1
        val itemRows = remember(state.items, columns) { state.items.chunked(columns) }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().imePadding(),
            contentPadding = PaddingValues(horizontal = if (columns > 1) 24.dp else 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "kanji-heading") {
                ScreenHeading(
                    eyebrow = "KANJI LIBRARY",
                    title = "Kanji dictionary",
                )
            }
            item(key = "kanji-search-field") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SearchBarField(
                        value = state.query,
                        onValueChange = viewModel::onQueryChange,
                        placeholder = "Kanji, meaning, reading, or romaji",
                        modifier = Modifier.weight(1f),
                    )
                    FilledTonalIconButton(
                        onClick = {
                            haptics(KanjiHaptic.TAP)
                            showHandwritingSheet = true
                        },
                        modifier = Modifier.size(52.dp),
                    ) {
                        Icon(
                            Icons.Outlined.Draw,
                            contentDescription = "Draw kanji to search",
                        )
                    }
                }
            }
            item(key = "kanji-primary-filters") {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = filter.savedOnly,
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            viewModel.updateFilter { it.copy(savedOnly = !it.savedOnly) }
                        },
                        colors = chipColors,
                        label = { Text("Saved") },
                    )
                    FilterChip(
                        selected = filter.dueOnly,
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            viewModel.updateFilter { it.copy(dueOnly = !it.dueOnly) }
                        },
                        colors = chipColors,
                        label = { Text("Due") },
                    )
                    (1..5).forEach { value ->
                        FilterChip(
                            selected = filter.jlpt == value,
                            onClick = {
                                haptics(KanjiHaptic.TICK)
                                viewModel.updateFilter { it.copy(jlpt = if (it.jlpt == value) null else value) }
                            },
                            colors = chipColors,
                            label = { Text("N$value") },
                        )
                    }
                }
            }
            item(key = "kanji-secondary-filters") {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceFilterChip(
                        title = "Grade",
                        selectedLabel = filter.grade?.let(::gradeLabel),
                        choices = (1..10).map { it to gradeLabel(it) },
                        onSelect = { selected -> viewModel.updateFilter { it.copy(grade = selected) } },
                    )
                    ChoiceFilterChip(
                        title = "Strokes",
                        selectedLabel = filter.strokeCount?.toString(),
                        choices = (1..33).map { it to it.toString() },
                        onSelect = { selected -> viewModel.updateFilter { it.copy(strokeCount = selected) } },
                    )
                    val selectedRadicalItems = remember(radicals, selectedRadicals) {
                        radicals.filter { it.code in selectedRadicals }
                    }
                    FilterChip(
                        selected = selectedRadicals.isNotEmpty(),
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            showRadicalPicker = true
                        },
                        colors = chipColors,
                        label = {
                            val label = when {
                                selectedRadicals.isEmpty() -> "Radicals"
                                selectedRadicalItems.size == 1 -> {
                                    val first = selectedRadicalItems.first()
                                    val name = first.meaning.ifBlank { "No. ${first.sequence ?: first.code}" }
                                    "Radical: ${first.character} $name"
                                }
                                else -> "Radicals (${selectedRadicals.size})"
                            }
                            Text(label)
                        },
                        trailingIcon = { Icon(Icons.Outlined.ArrowDropDown, contentDescription = null) },
                    )
                    ChoiceFilterChip(
                        title = "Rating",
                        selectedLabel = filter.studyRating?.displayLabel(),
                        choices = StudyRatingFilter.entries.map { it to it.displayLabel() },
                        onSelect = { selected -> viewModel.updateFilter { it.copy(studyRating = selected) } },
                    )
                    if (hasActiveFilters || state.query.isNotBlank()) {
                        FilterChip(
                            selected = false,
                            onClick = {
                                haptics(KanjiHaptic.TICK)
                                viewModel.onQueryChange("")
                                viewModel.updateFilter { KanjiFilter() }
                            },
                            label = { Text("Clear") },
                            trailingIcon = { Icon(Icons.Outlined.Close, contentDescription = null) },
                        )
                    }
                }
            }

            if (state.phase is SearchPhase.Loading) {
                item(key = "kanji-loading") {
                    Box(Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }

            if (state.phase is SearchPhase.Empty) {
                item(key = "kanji-empty") { EmptyMessage("No characters found", "Try another spelling or remove a filter.") }
            }

            itemsIndexed(itemRows, key = { _, row -> row.first().code }, contentType = { _, _ -> "kanji-row" }) { _, row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    row.forEach { item ->
                        val metaTags = buildList {
                            item.jlpt?.let { level -> add("JLPT N$level" to colors.jlptColor(level)) }
                            item.grade?.let { grade -> add(gradeLabel(grade) to null) }
                            item.strokeCount?.let { strokes -> add("$strokes strokes" to null) }
                        }
                        ForgeCard(
                            onClick = { onOpen(item.code) },
                            modifier = Modifier.weight(1f),
                        ) {
                            KanjiListRow(
                                character = item.character,
                                title = item.meaning,
                                subtitle = "",
                                metaTags = metaTags,
                            )
                        }
                    }
                    if (row.size < columns) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            when (val phase = state.phase) {
                is SearchPhase.Error -> {
                    item(key = "kanji-error") {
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
                    item(key = "kanji-appending") {
                        Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is SearchPhase.Ready -> {
                    if (phase.hasMore) {
                        item(key = "kanji-load-more") {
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
            item(key = "kanji-bottom-spacer") { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showRadicalPicker) {
        RadicalPickerDialog(
            radicals = radicals,
            selectedCodes = selectedRadicals,
            onToggle = { code ->
                haptics(KanjiHaptic.TICK)
                viewModel.updateFilter { current ->
                    val next = if (code in current.effectiveRadicals) {
                        current.effectiveRadicals - code
                    } else {
                        current.effectiveRadicals + code
                    }
                    current.copy(radical = null, radicals = next)
                }
            },
            onClearAll = {
                haptics(KanjiHaptic.TICK)
                viewModel.updateFilter { it.copy(radical = null, radicals = emptySet()) }
            },
            onDismiss = { showRadicalPicker = false },
        )
    }

    if (showHandwritingSheet) {
        HandwritingSearchSheet(
            state = uiState.handwriting,
            onPathsChange = viewModel::onHandwritingPathsChange,
            onUndo = {
                haptics(KanjiHaptic.TICK)
                viewModel.undoHandwritingStroke()
            },
            onClear = {
                haptics(KanjiHaptic.TICK)
                viewModel.clearHandwriting()
            },
            onPickKanji = { summary ->
                haptics(KanjiHaptic.TAP)
                showHandwritingSheet = false
                onOpen(summary.code)
            },
            onFilterByCharacter = { summary ->
                haptics(KanjiHaptic.TAP)
                showHandwritingSheet = false
                viewModel.onQueryChange(summary.character)
            },
            onDismiss = { showHandwritingSheet = false },
        )
    }
}

@Composable
private fun <T> ChoiceFilterChip(
    title: String,
    selectedLabel: String?,
    choices: List<Pair<T, String>>,
    onSelect: (T?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val haptics = rememberKanjiHaptics()
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
        selectedTrailingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )
    Box {
        FilterChip(
            selected = selectedLabel != null,
            onClick = {
                haptics(KanjiHaptic.TICK)
                expanded = true
            },
            colors = chipColors,
            label = { Text(if (selectedLabel != null) "$title: $selectedLabel" else title) },
            trailingIcon = { Icon(Icons.Outlined.ArrowDropDown, contentDescription = null) },
        )
        DropdownMenu(expanded, { expanded = false }) {
            DropdownMenuItem(
                text = { Text("Any") },
                onClick = {
                    haptics(KanjiHaptic.TICK)
                    onSelect(null)
                    expanded = false
                },
            )
            choices.forEach { (value, label) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        haptics(KanjiHaptic.TICK)
                        onSelect(value)
                        expanded = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RadicalPickerDialog(
    radicals: List<RadicalSummary>,
    selectedCodes: Set<Int>,
    onToggle: (Int) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(radicals, search) {
        val needle = search.trim()
        if (needle.isEmpty()) radicals
        else radicals.filter {
            it.character.contains(needle, ignoreCase = true) ||
                it.meaning.contains(needle, ignoreCase = true) ||
                it.reading.contains(needle, ignoreCase = true)
        }
    }
    val chosenItems = remember(radicals, selectedCodes) {
        radicals.filter { it.code in selectedCodes }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Filter by radicals") },
        text = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SearchBarField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = "Search radical, meaning, or reading",
                    modifier = Modifier.fillMaxWidth(),
                    imeAction = ImeAction.Done,
                )
                if (chosenItems.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        chosenItems.forEach { rad ->
                            FilterChip(
                                selected = true,
                                onClick = { onToggle(rad.code) },
                                label = { Text("${rad.character} ${rad.meaning.ifBlank { "" }}".trim()) },
                                trailingIcon = { Icon(Icons.Outlined.Close, contentDescription = "Remove") },
                            )
                        }
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    item(key = "radical-any") {
                        RadicalPickerRow(
                            glyph = null,
                            label = "Any radical (clear all)",
                            selected = selectedCodes.isEmpty(),
                            onClick = onClearAll,
                        )
                    }
                    items(filtered, key = { it.code }, contentType = { "radical-option" }) { item ->
                        val label = buildString {
                            append(item.meaning.ifBlank { "Radical ${item.sequence ?: item.code}" })
                            if (item.reading.isNotBlank()) append(" (${item.reading})")
                        }
                        RadicalPickerRow(
                            glyph = item.character,
                            label = label,
                            selected = item.code in selectedCodes,
                            onClick = { onToggle(item.code) },
                        )
                    }
                }
            }
        },
        dismissButton = {
            if (selectedCodes.isNotEmpty()) {
                TextButton(onClick = onClearAll, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Clear")
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Done")
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HandwritingSearchSheet(
    state: HandwritingSearchState,
    onPathsChange: (List<List<Offset>>) -> Unit,
    onUndo: () -> Unit,
    onClear: () -> Unit,
    onPickKanji: (KanjiSummary) -> Unit,
    onFilterByCharacter: (KanjiSummary) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        "Draw kanji to search",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        if (state.strokes.isEmpty()) "Draw strokes below in standard order"
                        else "${state.strokes.size} stroke${if (state.strokes.size == 1) "" else "s"} drawn",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onUndo,
                        enabled = state.strokes.isNotEmpty(),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 44.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "Undo stroke", modifier = Modifier.size(16.dp))
                    }
                    OutlinedButton(
                        onClick = onClear,
                        enabled = state.strokes.isNotEmpty(),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 44.dp),
                    ) {
                        Text("Clear")
                    }
                }
            }

            if (state.isRecognizing) {
                Text(
                    "Matching strokes…",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            } else if (state.matches.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.matches, key = { it.summary.code }) { match ->
                        ForgeCard(
                            onClick = { onPickKanji(match.summary) },
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    match.summary.character,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontFamily = FontFamily.Serif,
                                )
                                Text(
                                    match.summary.meaning.take(14),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                                TextButton(
                                    onClick = { onFilterByCharacter(match.summary) },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                ) {
                                    Text("Filter", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            } else if (state.strokes.isNotEmpty()) {
                Text(
                    "No close matches yet — keep drawing or clear to try again.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            KanjiDrawingPad(
                paths = state.strokes,
                onPathsChange = onPathsChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
                drawBackground = true,
            )
        }
    }
}

@Composable
private fun RadicalPickerRow(
    glyph: String?,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = KanjiForgeTheme.colors
    ForgeCard(
        onClick = onClick,
        containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceContainerLow,
        borderColor = if (selected) MaterialTheme.colorScheme.primary else colors.cardBorder,
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!glyph.isNullOrBlank()) {
                KanjiGlyphBadge(glyph = glyph, size = 36.dp)
            }
            Text(
                label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            )
            if (selected) {
                Icon(
                    Icons.Outlined.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
