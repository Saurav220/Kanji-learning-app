package com.kanjiforge.app.ui.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kanjiforge.app.domain.ImmersionSentence
import com.kanjiforge.app.domain.QuickInspectKanji
import com.kanjiforge.app.domain.ReviewType
import com.kanjiforge.app.domain.SentenceReadability
import com.kanjiforge.app.domain.SentenceReaderState
import com.kanjiforge.app.domain.StudyCatalog
import com.kanjiforge.app.ui.components.EmptyMessage
import com.kanjiforge.app.ui.components.ForgeCard
import com.kanjiforge.app.ui.components.FuriganaText
import com.kanjiforge.app.ui.components.JapaneseSpeechButton
import com.kanjiforge.app.ui.components.KanjiHaptic
import com.kanjiforge.app.ui.components.LocalShowFurigana
import com.kanjiforge.app.ui.components.LocalSpeechReady
import com.kanjiforge.app.ui.components.MetaPill
import com.kanjiforge.app.ui.components.QuickInspectKanjiSheet
import com.kanjiforge.app.ui.components.ScreenHeading
import com.kanjiforge.app.ui.components.rememberKanjiHaptics
import com.kanjiforge.app.ui.theme.KanjiForgeColors
import com.kanjiforge.app.ui.theme.KanjiForgeTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ReaderFilter(val label: String) {
    RECOMMENDED("Best mix"),
    ONE_UNKNOWN("i+1 (1 new)"),
    READABLE("100% readable"),
    ALL("All"),
}

data class SentenceReaderUiState(
    val content: SentenceReaderState = SentenceReaderState.Loading,
    val filter: ReaderFilter = ReaderFilter.RECOMMENDED,
    val showTranslations: Boolean = false,
    val quickInspect: QuickInspectKanji? = null,
)

class SentenceReaderViewModel(
    private val studyCatalog: StudyCatalog,
    val jlpt: Int? = null,
) : ViewModel() {
    val readIds = studyCatalog.readSentenceIds
    fun toggleRead(id: Long) = studyCatalog.toggleSentenceRead(id)

    private val filter = MutableStateFlow(if (jlpt == null) ReaderFilter.RECOMMENDED else ReaderFilter.ALL)
    private val showTranslations = MutableStateFlow(false)
    private val quickInspect = MutableStateFlow<QuickInspectKanji?>(null)

    val uiState: StateFlow<SentenceReaderUiState> = combine(
        studyCatalog.observeSentenceReader(jlpt),
        filter,
        showTranslations,
        quickInspect,
    ) { content, activeFilter, showEn, inspect ->
        SentenceReaderUiState(
            content = content,
            filter = activeFilter,
            showTranslations = showEn,
            quickInspect = inspect,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SentenceReaderUiState())

    fun setFilter(next: ReaderFilter) {
        filter.value = next
    }

    fun toggleTranslations() {
        showTranslations.value = !showTranslations.value
    }

    fun inspectKanji(character: String) {
        viewModelScope.launch {
            quickInspect.value = studyCatalog.loadQuickInspectKanji(character)
        }
    }

    fun dismissInspect() {
        quickInspect.value = null
    }

    fun toggleInspectFavorite() {
        val current = quickInspect.value ?: return
        val nextSaved = !current.isSaved
        viewModelScope.launch {
            studyCatalog.toggleFavorite(ReviewType.KANJI, current.detail.summary.character, nextSaved)
            quickInspect.value = current.copy(isSaved = nextSaved)
        }
    }
}

@Composable
fun SentenceReaderScreen(
    viewModel: SentenceReaderViewModel,
    onPracticeKanji: (Int) -> Unit,
    onOpenFullKanji: (Int) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val readIds by viewModel.readIds.collectAsStateWithLifecycle()
    val globalFurigana = LocalShowFurigana.current
    val speechReady = LocalSpeechReady.current
    var showFurigana by remember(globalFurigana) { mutableStateOf(globalFurigana) }
    val haptics = rememberKanjiHaptics()
    val colors = KanjiForgeTheme.colors
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )
    val readyContent = uiState.content as? SentenceReaderState.Ready
    val filteredSentences = remember(readyContent, uiState.filter) {
        readyContent?.let { content ->
            content.sentences.filter { item ->
                when (uiState.filter) {
                    ReaderFilter.RECOMMENDED -> item.readability != SentenceReadability.CHALLENGE || item.unknownChars.size <= 2
                    ReaderFilter.ONE_UNKNOWN -> item.readability == SentenceReadability.ONE_UNKNOWN
                    ReaderFilter.READABLE -> item.readability == SentenceReadability.FULLY_READABLE
                    ReaderFilter.ALL -> true
                }
            }.ifEmpty {
                if (uiState.filter == ReaderFilter.RECOMMENDED) content.sentences else emptyList()
            }
        }.orEmpty()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "reader-heading") {
            ScreenHeading(
                "COMPREHENSIBLE INPUT",
                viewModel.jlpt?.let { "Level ${6 - it} · JLPT N$it" } ?: "Sentence reader",
                "Natural sentences sorted by how many kanji you already know — ideal for i+1 immersion.",
            )
        }

        when (val content = uiState.content) {
            SentenceReaderState.Loading -> {
                item(key = "reader-loading") {
                    Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            is SentenceReaderState.Error -> {
                item(key = "reader-error") {
                    EmptyMessage("Could not load sentences", content.message)
                }
            }
            is SentenceReaderState.Ready -> {
                item(key = "reader-stats") {
                    ForgeCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                "${content.knownKanjiCount} studied kanji · ${content.oneUnknownCount} i+1 · ${content.fullyReadableCount} readable",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                "Tap any kanji pill below a sentence to inspect its meaning, readings, or bookmark it.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                item(key = "reader-controls") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ReaderFilter.entries.forEach { f ->
                            FilterChip(
                                selected = uiState.filter == f,
                                onClick = {
                                    haptics(KanjiHaptic.TICK)
                                    viewModel.setFilter(f)
                                },
                                colors = chipColors,
                                label = { Text(f.label) },
                            )
                        }
                        FilterChip(
                            selected = showFurigana,
                            onClick = {
                                haptics(KanjiHaptic.TICK)
                                showFurigana = !showFurigana
                            },
                            colors = chipColors,
                            label = { Text("Furigana") },
                        )
                        FilterChip(
                            selected = uiState.showTranslations,
                            onClick = {
                                haptics(KanjiHaptic.TICK)
                                viewModel.toggleTranslations()
                            },
                            colors = chipColors,
                            label = { Text("English") },
                        )
                    }
                }

                if (filteredSentences.isEmpty()) {
                    item(key = "reader-empty", contentType = "reader-empty") {
                        EmptyMessage("No matching sentences yet", "Study more kanji or switch filter to All.")
                    }
                } else {
                    items(
                        items = filteredSentences,
                        key = { it.sentence.id },
                        contentType = { "immersion-sentence" },
                    ) { entry ->
                        ImmersionSentenceCard(
                            entry = entry,
                            isRead = entry.sentence.id in readIds,
                            onToggleRead = { viewModel.toggleRead(entry.sentence.id) },
                            showFurigana = showFurigana,
                            globalShowTranslation = uiState.showTranslations,
                            speechReady = speechReady,
                            colors = colors,
                            haptics = haptics,
                            onInspectKanji = viewModel::inspectKanji,
                        )
                    }
                }
            }
        }

        item(key = "reader-bottom") {
            Spacer(Modifier.height(16.dp))
        }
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
                onOpenFullKanji(code)
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImmersionSentenceCard(
    entry: ImmersionSentence,
    isRead: Boolean,
    onToggleRead: () -> Unit,
    showFurigana: Boolean,
    globalShowTranslation: Boolean,
    speechReady: Boolean,
    colors: KanjiForgeColors,
    haptics: (KanjiHaptic) -> Unit,
    onInspectKanji: (String) -> Unit,
) {
    var localReveal by remember(entry.sentence.id) { mutableStateOf(false) }
    val showTranslation = globalShowTranslation || localReveal

    val badgeColor = when (entry.readability) {
        SentenceReadability.ONE_UNKNOWN -> MaterialTheme.colorScheme.primary
        SentenceReadability.FULLY_READABLE -> colors.ratingGood
        SentenceReadability.CHALLENGE -> colors.modeQuizAccent
    }
    val unknownSet = remember(entry.unknownChars) { entry.unknownChars.toSet() }

    ForgeCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                MetaPill(
                    text = entry.readability.label,
                    containerColor = badgeColor.copy(alpha = 0.16f),
                    contentColor = badgeColor,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        "${entry.knownCount}/${entry.kanjiChars.size} known",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    JapaneseSpeechButton(
                        text = entry.sentence.plainText,
                        contentDescription = "Listen",
                        isReady = speechReady,
                    )
                }
            }

            FuriganaText(
                rawText = entry.sentence.text,
                style = MaterialTheme.typography.titleMedium,
                showReadings = showFurigana,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                entry.kanjiChars.forEach { ch ->
                    val isNew = ch in unknownSet
                    Surface(
                        onClick = {
                            haptics(KanjiHaptic.TAP)
                            onInspectKanji(ch)
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isNew) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = if (isNew) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                        } else {
                            null
                        },
                    ) {
                        Text(
                            text = ch,
                            fontFamily = FontFamily.Serif,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isNew) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            TextButton(onClick = onToggleRead) {
                Text(if (isRead) "Read · Mark as unread" else "Mark as read")
            }
            if (entry.sentence.translation.isNotBlank()) {
                if (showTranslation) {
                    Text(
                        text = entry.sentence.translation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    TextButton(onClick = {
                        haptics(KanjiHaptic.TICK)
                        localReveal = true
                    }) {
                        Text("Reveal translation")
                    }
                }
            }
        }
    }
}
