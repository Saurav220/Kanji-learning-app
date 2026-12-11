package com.kanjiforge.app.ui.words

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.kanjiforge.app.domain.StudyCatalog
import com.kanjiforge.app.domain.WordDeckSetSummary
import com.kanjiforge.app.domain.WordDeckSetsState
import com.kanjiforge.app.ui.components.EmptyMessage
import com.kanjiforge.app.ui.components.ForgeCard
import com.kanjiforge.app.ui.components.ForgeProgressBar
import com.kanjiforge.app.ui.components.KanjiGlyphBadge
import com.kanjiforge.app.ui.components.KanjiHaptic
import com.kanjiforge.app.ui.components.MetaPill
import com.kanjiforge.app.ui.components.ScreenHeading
import com.kanjiforge.app.ui.components.SectionLabel
import com.kanjiforge.app.ui.components.rememberKanjiHaptics
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class WordSetsViewModel(
    val level: Int,
    studyCatalog: StudyCatalog,
) : ViewModel() {
    val uiState: StateFlow<WordDeckSetsState> = studyCatalog.observeWordDeckSets(level)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WordDeckSetsState.Loading)
}

@Composable
fun WordSetsScreen(
    viewModel: WordSetsViewModel,
    onQuizNextTen: (level: Int, mode: WordStudyMode, cramMode: Boolean) -> Unit,
    onStartSet: (level: Int, offset: Int, batchSize: Int, mode: WordStudyMode, cramMode: Boolean) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = rememberKanjiHaptics()
    var selectedMode by remember { mutableStateOf(WordStudyMode.QUIZ_MEANING) }
    var cramMode by remember { mutableStateOf(false) }
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 700.dp) 2 else 1

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = if (columns > 1) 24.dp else 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "word-sets-heading") {
                ScreenHeading(
                    "WORD DECK",
                    "JLPT N${viewModel.level} words",
                    "Quiz yourself on meanings in focused 10-word sets. Readings appear after each answer.",
                )
            }
            when (val current = state) {
                WordDeckSetsState.Loading -> {
                    item(key = "word-sets-loading") {
                        Box(Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is WordDeckSetsState.Error -> {
                    item(key = "word-sets-error") {
                        Text(current.message, color = MaterialTheme.colorScheme.error)
                    }
                }
                is WordDeckSetsState.Ready -> {
                    item(key = "word-sets-hero") {
                        ForgeCard {
                            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        "${current.dueTotal} due · ${current.learnedTotal} of ${current.totalWords} studied",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        "${current.sets.size} sets · Prioritizes due and new words first",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    WordStudyMode.entries.forEach { mode ->
                                        FilterChip(
                                            selected = selectedMode == mode,
                                            onClick = {
                                                haptics(KanjiHaptic.TICK)
                                                selectedMode = mode
                                            },
                                            colors = chipColors,
                                            label = { Text(mode.displayLabel()) },
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        "Cram mode (keep SRS intervals unchanged)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Switch(
                                        checked = cramMode,
                                        onCheckedChange = {
                                            haptics(KanjiHaptic.TICK)
                                            cramMode = it
                                        },
                                    )
                                }
                                Button(
                                    enabled = current.totalWords > 0,
                                    onClick = {
                                        haptics(KanjiHaptic.TAP)
                                        onQuizNextTen(current.level, selectedMode, cramMode)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                ) {
                                    Icon(Icons.Outlined.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        if (selectedMode == WordStudyMode.FLASHCARDS) {
                                            "Study next 10 words"
                                        } else {
                                            "Quiz next 10 words"
                                        },
                                    )
                                }
                            }
                        }
                    }
                    if (current.sets.isEmpty()) {
                        item(key = "word-sets-empty") {
                            EmptyMessage("Empty level", "No JLPT N${current.level} words are available.")
                        }
                    } else {
                        item(key = "word-sets-section") {
                            SectionLabel("10-word sets", modifier = Modifier.padding(top = 4.dp))
                        }
                        val setRows = current.sets.chunked(columns)
                        itemsIndexed(
                            setRows,
                            key = { _, row -> "word-set-${current.level}-${row.first().setNumber}" },
                            contentType = { _, _ -> "word-set-row" },
                        ) { _, row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                row.forEach { setSummary ->
                                    WordDeckSetRow(
                                        setSummary = setSummary,
                                        modifier = Modifier.weight(1f),
                                        onQuiz = { onStartSet(current.level, setSummary.offset, setSummary.batchSize, selectedMode, cramMode) },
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
            item(key = "word-sets-spacer") { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun WordDeckSetRow(
    setSummary: WordDeckSetSummary,
    modifier: Modifier = Modifier,
    onQuiz: () -> Unit,
) {
    val progress = if (setSummary.totalInSet > 0) {
        (setSummary.learned.toFloat() / setSummary.totalInSet).coerceIn(0f, 1f)
    } else {
        0f
    }
    val actionBg = when {
        setSummary.due > 0 -> MaterialTheme.colorScheme.tertiaryContainer
        setSummary.learned < setSummary.totalInSet -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val actionFg = when {
        setSummary.due > 0 -> MaterialTheme.colorScheme.onTertiaryContainer
        setSummary.learned < setSummary.totalInSet -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    ForgeCard(onClick = onQuiz, modifier = modifier) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                KanjiGlyphBadge(
                    glyph = setSummary.leadWord.take(2).ifBlank { setSummary.setNumber.toString() },
                    size = 46.dp,
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Set ${setSummary.setNumber}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${setSummary.totalInSet} words · ${setSummary.learned} studied · ${setSummary.due} due",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                MetaPill(
                    text = setSummary.actionLabel,
                    containerColor = actionBg,
                    contentColor = actionFg,
                )
            }
            ForgeProgressBar(progress = progress, height = 4.dp)
        }
    }
}
