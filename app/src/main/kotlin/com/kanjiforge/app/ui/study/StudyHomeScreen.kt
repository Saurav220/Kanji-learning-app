package com.kanjiforge.app.ui.study

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Quiz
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.kanjiforge.app.data.reference.model.StudySequenceFamily
import com.kanjiforge.app.domain.DeckSetSummary
import com.kanjiforge.app.domain.LevelProgressSummary
import com.kanjiforge.app.domain.QuizPrompt
import com.kanjiforge.app.domain.SequenceLevelsState
import com.kanjiforge.app.domain.SequenceSetsState
import com.kanjiforge.app.domain.SessionMode
import com.kanjiforge.app.domain.StudyCatalog
import com.kanjiforge.app.domain.TodayDashboardState
import com.kanjiforge.app.domain.description
import com.kanjiforge.app.domain.displayLabel
import com.kanjiforge.app.ui.components.EmptyMessage
import com.kanjiforge.app.ui.components.ForgeCard
import com.kanjiforge.app.ui.components.ForgeProgressBar
import com.kanjiforge.app.ui.components.KanjiHaptic
import com.kanjiforge.app.ui.components.KanjiListRow
import com.kanjiforge.app.ui.components.LevelCircleBadge
import com.kanjiforge.app.ui.components.MetaPill
import com.kanjiforge.app.ui.components.ModeIconBadge
import com.kanjiforge.app.ui.components.ScreenHeading
import com.kanjiforge.app.ui.components.SectionLabel
import com.kanjiforge.app.ui.components.SpeechBubbleTail
import com.kanjiforge.app.ui.components.rememberKanjiHaptics
import com.kanjiforge.app.ui.theme.KanjiForgeTheme
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlin.math.roundToInt

class StudySequencesViewModel(studyCatalog: StudyCatalog) : ViewModel() {
    val uiState: StateFlow<TodayDashboardState> = studyCatalog.observeTodayDashboard()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayDashboardState.Loading)
}

class StudyLevelsViewModel(
    val family: StudySequenceFamily,
    studyCatalog: StudyCatalog,
) : ViewModel() {
    val uiState: StateFlow<SequenceLevelsState> = studyCatalog.observeSequenceLevels(family)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SequenceLevelsState.Loading)
}

class StudySetsViewModel(
    val family: StudySequenceFamily,
    val level: Int,
    studyCatalog: StudyCatalog,
) : ViewModel() {
    val uiState: StateFlow<SequenceSetsState> = studyCatalog.observeSequenceSets(family, level)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SequenceSetsState.Loading)
}

@Composable
fun StudySequencesScreen(
    viewModel: StudySequencesViewModel,
    onSelectSequence: (StudySequenceFamily) -> Unit,
    onStartDaily: (SessionMode) -> Unit,
) {
    val dashboardState by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = rememberKanjiHaptics()
    val colors = KanjiForgeTheme.colors

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 700.dp) 2 else 1
        val familyRows = remember(columns) { StudySequenceFamily.entries.chunked(columns) }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = if (columns > 1) 24.dp else 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (val dash = dashboardState) {
                TodayDashboardState.Loading -> Unit
                is TodayDashboardState.Ready -> {
                    item { SectionLabel("Daily review") }
                    item {
                        ForgeCard {
                            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        "${dash.dueKanji} kanji due",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        "${dash.reviewedToday} reviewed today · ${dash.remainingNew} new left (target ${dash.dailyNew})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Button(
                                    enabled = dash.dueKanji > 0 || dash.remainingNew > 0,
                                    onClick = {
                                        haptics(KanjiHaptic.TAP)
                                        onStartDaily(SessionMode.CARDS)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                ) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (dash.dueKanji > 0) "Start review" else "Start new kanji")
                                }
                            }
                        }
                    }
                }
            }
            item { SectionLabel("Daily practice modes", modifier = Modifier.padding(top = 4.dp)) }
            item {
                if (columns > 1) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StudyModeCard("Flashcards", "Meaning & reading", Icons.Outlined.AutoStories, colors.modeCardsAccent, Modifier.weight(1f)) {
                            onStartDaily(SessionMode.CARDS)
                        }
                        StudyModeCard("Multiple choice", "Quick recall quiz", Icons.Outlined.Quiz, colors.modeQuizAccent, Modifier.weight(1f)) {
                            onStartDaily(SessionMode.QUIZ)
                        }
                        StudyModeCard("Writing", "Draw & compare", Icons.Outlined.Gesture, colors.modeWritingAccent, Modifier.weight(1f)) {
                            onStartDaily(SessionMode.WRITING)
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StudyModeCard("Flashcards", "Meaning, reading, or character prompts", Icons.Outlined.AutoStories, colors.modeCardsAccent) {
                            onStartDaily(SessionMode.CARDS)
                        }
                        StudyModeCard("Multiple choice", "Test meanings and readings", Icons.Outlined.Quiz, colors.modeQuizAccent) {
                            onStartDaily(SessionMode.QUIZ)
                        }
                        StudyModeCard("Writing practice", "Draw with touch or pen and compare with the guide", Icons.Outlined.Gesture, colors.modeWritingAccent) {
                            onStartDaily(SessionMode.WRITING)
                        }
                    }
                }
            }
            item {
                Spacer(Modifier.height(6.dp))
                ScreenHeading(
                    "STUDY ROOM",
                    "Choose a kanji sequence",
                    "Follow an ordered curriculum in focused 10-kanji sets.",
                )
            }
            item { SectionLabel("Curated sequences", modifier = Modifier.padding(top = 4.dp)) }
            itemsIndexed(familyRows, key = { _, row -> "sequence-${row.first().name}" }, contentType = { _, _ -> "sequence-row" }) { _, row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { family ->
                        StudySequenceChoice(family, Modifier.weight(1f)) { onSelectSequence(family) }
                    }
                    if (row.size < columns) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
            item {
                Text(
                    "Review intervals follow the FSRS-5 memory model.",
                    Modifier.padding(vertical = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
fun StudyLevelsScreen(
    viewModel: StudyLevelsViewModel,
    onSelectLevel: (Int) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 700.dp) 2 else 1

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = if (columns > 1) 24.dp else 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                ScreenHeading(
                    "STUDY ROOM",
                    viewModel.family.title,
                    "Open a level to see its 10-kanji study sets and progress.",
                )
            }
            when (val current = state) {
                SequenceLevelsState.Loading -> {
                    item {
                        Box(Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is SequenceLevelsState.Error -> {
                    item { Text(current.message, color = MaterialTheme.colorScheme.error) }
                }
                is SequenceLevelsState.Ready -> {
                    item {
                        Text(
                            "${current.remainingNew} new kanji left today · target ${current.dailyNew}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (current.levels.isEmpty()) {
                        item {
                            EmptyMessage("No sequence entries", "No readable sequence entries are available.")
                        }
                    } else {
                        val levelRows = current.levels.chunked(columns)
                        itemsIndexed(levelRows, key = { _, row -> "${row.first().deck.family.name}-${row.first().deck.level}" }, contentType = { _, _ -> "level-row" }) { _, row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                row.forEach { summary ->
                                    StudyLevelRow(summary, Modifier.weight(1f)) { onSelectLevel(summary.deck.level) }
                                }
                                if (row.size < columns) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudySetsScreen(
    viewModel: StudySetsViewModel,
    onOpenKanji: (Int) -> Unit = {},
    onOpenReading: () -> Unit = {},
    onStartSet: (SessionMode, QuizPrompt?, offset: Int, batchSize: Int, cramMode: Boolean) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = rememberKanjiHaptics()
    var showStudyMenu by remember { mutableStateOf(false) }
    var pendingMenuTitle by remember { mutableStateOf("") }
    var pendingOffset by remember { mutableIntStateOf(0) }
    var pendingSize by remember { mutableIntStateOf(10) }
    var previewSet by remember { mutableStateOf<DeckSetSummary?>(null) }

    fun openStudyMenu(title: String, offset: Int, batchSize: Int) {
        pendingMenuTitle = title
        pendingOffset = offset
        pendingSize = batchSize
        showStudyMenu = true
    }

    Column(Modifier.fillMaxSize()) {
        when (val current = state) {
            SequenceSetsState.Loading -> {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is SequenceSetsState.Error -> {
                Box(Modifier.weight(1f).fillMaxWidth().padding(20.dp)) {
                    Text(current.message, color = MaterialTheme.colorScheme.error)
                }
            }
            is SequenceSetsState.Ready -> {
                if (current.sets.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth().padding(20.dp)) {
                        EmptyMessage("Empty level", "No kanji are available in this level.")
                    }
                } else {
                    val activeSetIndex = remember(current.sets) {
                        current.sets.indexOfFirst { it.due > 0 || it.learned < it.totalInSet }
                            .takeIf { it >= 0 } ?: 0
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        itemsIndexed(
                            items = current.sets,
                            key = { _, set -> "${current.family.name}-${current.level}-set-${set.setNumber}" },
                            contentType = { _, _ -> "study-set-row" },
                        ) { index, setSummary ->
                            StudySetListRow(
                                setSummary = setSummary,
                                isActiveSet = index == activeSetIndex,
                                onInspect = {
                                    haptics(KanjiHaptic.TAP)
                                    previewSet = setSummary
                                },
                                onStudy = {
                                    openStudyMenu(
                                        title = "${viewModel.family.shortDeckTitle(viewModel.level)} - Set ${setSummary.setNumber}",
                                        offset = setSummary.offset,
                                        batchSize = setSummary.batchSize,
                                    )
                                },
                            )
                            val dividerStart = if (index == current.sets.lastIndex) 0.dp else 64.dp
                            HorizontalDivider(
                                modifier = Modifier.padding(start = dividerStart),
                                thickness = 0.75.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f),
                            )
                        }
                    }

                    StudySetsBottomBar(
                        title = viewModel.family.shortDeckTitle(viewModel.level),
                        subtitle = "${current.sets.size} sets - ${current.totalKanji} kanji",
                        enabled = current.sets.any { it.canStudy },
                        onStudy = {
                            openStudyMenu(
                                title = viewModel.family.shortDeckTitle(viewModel.level),
                                offset = 0,
                                batchSize = current.totalKanji.coerceAtMost(100),
                            )
                        },
                    )
                }
            }
        }
    }

    previewSet?.let { activePreview ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { previewSet = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Set ${activePreview.setNumber} - ${activePreview.totalInSet} kanji",
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (activePreview.learned > 0 || activePreview.due > 0) {
                            Text(
                                text = "${activePreview.learned}/${activePreview.totalInSet} studied" +
                                    if (activePreview.due > 0) " · ${activePreview.due} due" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(onClick = { previewSet = null }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close")
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(
                        items = activePreview.kanjiItems,
                        key = { it.code },
                        contentType = { "preview-kanji" },
                    ) { kanji ->
                        ForgeCard(
                            onClick = {
                                previewSet = null
                                onOpenKanji(kanji.code)
                            },
                        ) {
                            KanjiListRow(
                                character = kanji.character,
                                title = kanji.meaning.ifBlank { "Kanji" },
                                subtitle = listOfNotNull(
                                    kanji.jlpt?.let { "N$it" },
                                    kanji.strokeCount?.let { "$it strokes" },
                                ).joinToString(" · "),
                            )
                        }
                    }
                }
                Button(
                    onClick = {
                        previewSet = null
                        openStudyMenu(
                            title = "${viewModel.family.shortDeckTitle(viewModel.level)} - Set ${activePreview.setNumber}",
                            offset = activePreview.offset,
                            batchSize = activePreview.batchSize,
                        )
                    },
                    enabled = activePreview.canStudy,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(
                        text = if (activePreview.canStudy) "STUDY SET ${activePreview.setNumber}" else "LIMIT REACHED",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showStudyMenu) {
        SetStudyMenuDialog(
            title = pendingMenuTitle,
            onFlashcards = {
                showStudyMenu = false
                onStartSet(SessionMode.CARDS, null, pendingOffset, pendingSize, false)
            },
            onQuiz = {
                showStudyMenu = false
                onStartSet(SessionMode.QUIZ, null, pendingOffset, pendingSize, false)
            },
            onWriting = {
                showStudyMenu = false
                onStartSet(SessionMode.WRITING, null, pendingOffset, pendingSize, false)
            },
            onReading = {
                showStudyMenu = false
                onOpenReading()
            },
            onDismiss = { showStudyMenu = false },
        )
    }
}

@Composable
private fun SetStudyMenuDialog(
    title: String,
    onFlashcards: () -> Unit,
    onQuiz: () -> Unit,
    onWriting: () -> Unit,
    onReading: () -> Unit,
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
                SetStudyMenuRow(
                    title = "Flashcard study",
                    subtitle = "Character rote memorization",
                    accent = colors.modeWritingAccent,
                    onClick = onFlashcards,
                )
                SetStudyMenuRow(
                    title = "Multiple choice quizzes",
                    subtitle = "Quick knowledge check",
                    accent = colors.modeQuizAccent,
                    onClick = onQuiz,
                )
                SetStudyMenuRow(
                    title = "Writing challenges",
                    subtitle = "Stroke detection and self-check",
                    accent = colors.jlptColor(2),
                    onClick = onWriting,
                )
                SetStudyMenuRow(
                    title = "Learn by reading",
                    subtitle = "Read kanji-graded exercises",
                    accent = MaterialTheme.colorScheme.primary,
                    onClick = onReading,
                )
            }
        },
        confirmButton = {},
    )
}

@Composable
private fun SetStudyMenuRow(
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
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                fontSize = 17.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val quizFocusPickerPrompts = listOf(
    QuizPrompt.INFO_TO_KANJI,
    QuizPrompt.MEANING,
    QuizPrompt.READING,
    QuizPrompt.EXAMPLE_TO_KANJI,
)

@Composable
fun QuizFocusPickerDialog(
    currentFocus: QuizPrompt,
    onSelectFocus: (QuizPrompt) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        title = {
            Text(
                text = "Select quiz type",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                quizFocusPickerPrompts.forEachIndexed { index, prompt ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.RadioButton) {
                                haptics(KanjiHaptic.TAP)
                                onSelectFocus(prompt)
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = prompt.displayLabel(),
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = prompt.description(),
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        RadioButton(
                            selected = prompt == currentFocus,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(
                                selectedColor = MaterialTheme.colorScheme.secondary,
                                unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                    if (index < quizFocusPickerPrompts.lastIndex) {
                        HorizontalDivider(
                            thickness = 0.75.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    haptics(KanjiHaptic.TAP)
                    onDismiss()
                },
            ) {
                Text(
                    text = "CLOSE",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudyModePickerDialog(
    selectedMode: SessionMode,
    onSelectMode: (SessionMode) -> Unit,
    selectedQuizFocus: QuizPrompt,
    onSelectQuizFocus: (QuizPrompt) -> Unit,
    cramMode: Boolean = false,
    onToggleCramMode: ((Boolean) -> Unit)? = null,
    onStart: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = KanjiForgeTheme.colors
    val haptics = rememberKanjiHaptics()
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Choose a study mode", style = MaterialTheme.typography.titleLarge, fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StudyModeOption(
                    title = "Flashcard study",
                    description = "Review character, meaning, and reading prompts.",
                    icon = Icons.Outlined.AutoStories,
                    accent = colors.modeCardsAccent,
                    selected = selectedMode == SessionMode.CARDS,
                ) { onSelectMode(SessionMode.CARDS) }
                StudyModeOption(
                    title = "Multiple choice",
                    description = "Check your recall with a short quiz.",
                    icon = Icons.Outlined.Quiz,
                    accent = colors.modeQuizAccent,
                    selected = selectedMode == SessionMode.QUIZ,
                ) { onSelectMode(SessionMode.QUIZ) }
                AnimatedVisibility(visible = selectedMode == SessionMode.QUIZ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 2.dp, bottom = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            "Quiz focus",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            quizFocusPickerPrompts.forEach { prompt ->
                                FilterChip(
                                    selected = selectedQuizFocus == prompt,
                                    onClick = {
                                        haptics(KanjiHaptic.TICK)
                                        onSelectQuizFocus(prompt)
                                    },
                                    colors = chipColors,
                                    label = { Text(prompt.displayLabel()) },
                                )
                            }
                        }
                    }
                }
                StudyModeOption(
                    title = "Writing practice",
                    description = "Draw each kanji, then compare with the stroke guide.",
                    icon = Icons.Outlined.Gesture,
                    accent = colors.modeWritingAccent,
                    selected = selectedMode == SessionMode.WRITING,
                ) { onSelectMode(SessionMode.WRITING) }
                if (onToggleCramMode != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Cram mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Practice without changing FSRS intervals or due dates.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = cramMode,
                            onCheckedChange = {
                                haptics(KanjiHaptic.TICK)
                                onToggleCramMode(it)
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onStart, shape = RoundedCornerShape(10.dp), modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Start")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun StudySequenceChoice(
    family: StudySequenceFamily,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    ForgeCard(onClick = onClick, modifier = modifier) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 74.dp).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(family.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f, fill = false))
                    MetaPill(text = family.rangeLabel)
                }
                Text(family.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudyLevelRow(
    summary: LevelProgressSummary,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit,
) {
    val colors = KanjiForgeTheme.colors
    val deck = summary.deck
    val setCount = (deck.count + 9) / 10
    val progress = if (deck.count == 0) 0f else summary.learned.toFloat() / deck.count
    val pct = (progress * 100f).roundToInt()
    val accent = when (deck.family) {
        StudySequenceFamily.JLPT, StudySequenceFamily.JLPT_REVISED -> colors.jlptColor(deck.level)
        else -> MaterialTheme.colorScheme.secondary
    }
    val badgeText = when (deck.family) {
        StudySequenceFamily.JLPT, StudySequenceFamily.JLPT_REVISED -> "N${deck.level}"
        StudySequenceFamily.SCHOOL_GRADES, StudySequenceFamily.JOUYOU_REVISED -> "G${deck.level}"
        StudySequenceFamily.HADAMITZKY -> "ALL"
        else -> "${deck.level}"
    }

    ForgeCard(onClick = onOpen, modifier = modifier) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LevelCircleBadge(label = badgeText, accent = accent, size = 42.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(deck.family.deckTitle(deck.level), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${deck.count} kanji · $setCount study sets",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text("$pct%", style = MaterialTheme.typography.labelLarge, color = accent)
                Icon(
                    Icons.Outlined.ChevronRight,
                    contentDescription = "Open ${deck.family.deckTitle(deck.level)}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ForgeProgressBar(progress = progress, color = accent, height = 4.dp)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                MetaPill(text = "${summary.learned} studied")
                if (summary.due > 0) {
                    MetaPill(
                        text = "${summary.due} due",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }
        }
    }
}

@Composable
private fun StudySetListRow(
    setSummary: DeckSetSummary,
    isActiveSet: Boolean,
    onInspect: () -> Unit,
    onStudy: () -> Unit,
) {
    val caretColor = MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp)
            .clickable(onClick = onInspect)
            .padding(end = 18.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.width(10.dp).height(16.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (isActiveSet) {
                SpeechBubbleTail(
                    color = caretColor,
                    width = 7.dp,
                    height = 10.dp,
                    pointLeft = false,
                )
            }
        }
        Box(
            modifier = Modifier.width(46.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = setSummary.leadCharacter.ifBlank { setSummary.setNumber.toString() },
                fontSize = 28.sp,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "Set ${setSummary.setNumber} - ${setSummary.totalInSet} kanji",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (setSummary.learned > 0 || setSummary.due > 0) {
                Text(
                    text = "${setSummary.learned}/${setSummary.totalInSet} studied" +
                        if (setSummary.due > 0) " · ${setSummary.due} due" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        StudyActionPillButton(
            text = "STUDY",
            enabled = setSummary.canStudy,
            onClick = onStudy,
        )
    }
}

@Composable
private fun StudySetsBottomBar(
    title: String,
    subtitle: String,
    enabled: Boolean,
    onStudy: () -> Unit,
) {
    val colors = KanjiForgeTheme.colors
    Column(Modifier.fillMaxWidth()) {
        HorizontalDivider(
            thickness = 0.75.dp,
            color = colors.dockBorder,
        )
        Surface(color = colors.dockContainer) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(12.dp))
                StudyActionPillButton(
                    text = "STUDY",
                    enabled = enabled,
                    onClick = onStudy,
                )
            }
        }
    }
}

@Composable
private fun StudyActionPillButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    val colors = KanjiForgeTheme.colors
    Surface(
        modifier = Modifier
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, role = Role.Button) {
                haptics(KanjiHaptic.TAP)
                onClick()
            },
        shape = RoundedCornerShape(8.dp),
        color = if (enabled) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(0.75.dp, colors.cardBorder.copy(alpha = 0.7f)),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun StudyModeOption(
    title: String,
    description: String,
    icon: ImageVector,
    accent: Color,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val colors = KanjiForgeTheme.colors
    ForgeCard(
        onClick = onSelect,
        containerColor = if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow,
        borderColor = if (selected) MaterialTheme.colorScheme.primary else colors.cardBorder,
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 58.dp).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ModeIconBadge(icon = icon, accent = accent, size = 36.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            RadioButton(selected = selected, onClick = null)
        }
    }
}

@Composable
private fun StudyModeCard(
    title: String,
    copy: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onStart: () -> Unit,
) {
    ForgeCard(onClick = onStart, modifier = modifier) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 70.dp).padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ModeIconBadge(icon = icon, accent = accent, size = 40.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                Text(copy, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
