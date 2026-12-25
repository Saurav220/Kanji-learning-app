package com.kanjiforge.app.ui.kanji

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kanjiforge.app.data.reference.model.KanjiSummary
import com.kanjiforge.app.domain.KanjiDetailState
import com.kanjiforge.app.domain.KanjiFamilyAnalysis
import com.kanjiforge.app.domain.KanjiWallClassifier
import com.kanjiforge.app.domain.studyLabel
import com.kanjiforge.app.domain.KanjiMasteryTier
import com.kanjiforge.app.domain.ReviewType
import com.kanjiforge.app.domain.SessionMode
import com.kanjiforge.app.domain.StrokeMatchFeedback
import com.kanjiforge.app.domain.StrokeMatcher
import com.kanjiforge.app.domain.StrokePoint
import com.kanjiforge.app.domain.StudyCatalog
import com.kanjiforge.app.domain.SvgPathSampler
import com.kanjiforge.app.domain.displayLabel
import com.kanjiforge.app.domain.extractKanjiCharacters
import com.kanjiforge.app.domain.formatInterval
import com.kanjiforge.app.domain.gradeLabel
import com.kanjiforge.app.ui.components.CollectionPickerButton
import com.kanjiforge.app.ui.components.EmptyMessage
import com.kanjiforge.app.ui.components.ForgeCard
import com.kanjiforge.app.ui.components.FuriganaText
import com.kanjiforge.app.ui.components.JapaneseSpeechButton
import com.kanjiforge.app.ui.components.KanjiDrawingPad
import com.kanjiforge.app.ui.components.KanjiHaptic
import com.kanjiforge.app.ui.components.LocalShowFurigana
import com.kanjiforge.app.ui.components.LocalSnackbarHostState
import com.kanjiforge.app.ui.components.MetaPill
import com.kanjiforge.app.ui.components.PersonalNoteCard
import com.kanjiforge.app.ui.components.ReadingChipRow
import com.kanjiforge.app.ui.components.RecessedKanjiFrame
import com.kanjiforge.app.ui.components.SectionLabel
import com.kanjiforge.app.ui.components.StrokeOrderControls
import com.kanjiforge.app.ui.components.StrokePathCanvas
import com.kanjiforge.app.ui.components.rememberKanjiHaptics
import com.kanjiforge.app.ui.components.rememberStrokePlaybackController
import com.kanjiforge.app.ui.theme.KanjiForgeTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.kanjiforge.app.ui.icons.KanjiIcons

data class KanjiDetailUiState(
    val content: KanjiDetailState = KanjiDetailState.Loading,
    val collectionError: String? = null,
)

class KanjiDetailViewModel(
    val code: Int,
    private val studyCatalog: StudyCatalog,
) : ViewModel() {
    private val collectionError = MutableStateFlow<String?>(null)

    val uiState: StateFlow<KanjiDetailUiState> = combine(
        studyCatalog.observeKanjiDetail(code),
        collectionError,
    ) { content, error ->
        KanjiDetailUiState(content = content, collectionError = error)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), KanjiDetailUiState())

    fun toggleFavorite(character: String, save: Boolean) {
        viewModelScope.launch {
            studyCatalog.toggleFavorite(ReviewType.KANJI, character, save)
        }
    }

    fun setCollectionMembership(setId: String, character: String, member: Boolean) {
        viewModelScope.launch {
            collectionError.value = null
            runCatching {
                studyCatalog.setCollectionMembership(setId, ReviewType.KANJI, character, member)
            }.onFailure {
                collectionError.value = it.message ?: "Could not update collection."
            }
        }
    }

    fun createCollection(name: String, character: String) {
        viewModelScope.launch {
            collectionError.value = null
            runCatching {
                studyCatalog.createCollectionWithItem(name, ReviewType.KANJI, character)
            }.onFailure {
                collectionError.value = it.message ?: "Could not create the collection."
            }
        }
    }

    fun clearCollectionError() {
        collectionError.value = null
    }

    fun saveNote(character: String, text: String) {
        viewModelScope.launch {
            studyCatalog.saveNote(ReviewType.KANJI, character, text)
        }
    }

    fun setSuspended(character: String, suspended: Boolean) {
        viewModelScope.launch {
            studyCatalog.setSuspended(ReviewType.KANJI, character, suspended)
        }
    }

    fun buryUntilTomorrow(character: String) {
        viewModelScope.launch {
            studyCatalog.buryUntilTomorrow(ReviewType.KANJI, character)
        }
    }

    fun resetProgress(character: String) {
        viewModelScope.launch {
            studyCatalog.resetReview(ReviewType.KANJI, character)
        }
    }
}

@Composable
fun KanjiDetailScreen(
    viewModel: KanjiDetailViewModel,
    onStart: (SessionMode, Int) -> Unit,
    onWord: (Long) -> Unit,
    onOpenRadical: (Int) -> Unit = {},
    onOpenKanji: (Int) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val globalFurigana = LocalShowFurigana.current
    var showSentenceReadings by remember(globalFurigana) { mutableStateOf(globalFurigana) }
    var compareTarget by remember { mutableStateOf<KanjiSummary?>(null) }
    var confirmResetChar by remember { mutableStateOf<String?>(null) }

    when (val current = uiState.content) {
        KanjiDetailState.Loading -> {
            Box(Modifier.fillMaxSize().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        KanjiDetailState.NotFound -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyMessage("Character not found", "This character is unavailable in the local catalog.")
            }
        }
        is KanjiDetailState.Error -> {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(current.message, color = MaterialTheme.colorScheme.error)
            }
        }
        is KanjiDetailState.Ready -> {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val isWide = maxWidth >= 760.dp
                if (isWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier.weight(0.92f),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            HeroSpecimenCard(
                                current = current,
                                onToggleFavorite = viewModel::toggleFavorite,
                            )
                            QuickStudyActions(
                                code = viewModel.code,
                                current = current,
                                collectionError = uiState.collectionError,
                                onStart = onStart,
                                onToggleCollection = { setId, member ->
                                    viewModel.setCollectionMembership(setId, current.detail.summary.character, member)
                                },
                                onCreateCollection = { name ->
                                    viewModel.createCollection(name, current.detail.summary.character)
                                },
                                onDismissCollectionError = viewModel::clearCollectionError,
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1.08f),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            StrokeOrderCard(code = viewModel.code, strokePaths = current.detail.strokePaths)
                            ScratchpadPracticeCard(code = viewModel.code, strokePaths = current.detail.strokePaths)
                            GuidedStudyCard(
                                current = current,
                                onToggleSuspend = {
                                    val suspended = current.cardState?.suspended == true
                                    viewModel.setSuspended(current.detail.summary.character, !suspended)
                                },
                                onBury = { viewModel.buryUntilTomorrow(current.detail.summary.character) },
                                onRequestReset = { confirmResetChar = current.detail.summary.character },
                            )
                            PersonalNoteCard(
                                note = current.note,
                                placeholder = "Write a mnemonic or study note for ${current.detail.summary.character}…",
                                onSaveNote = { text -> viewModel.saveNote(current.detail.summary.character, text) },
                                scaffoldText = current.familyAnalysis?.mnemonicScaffold,
                            )
                            val family = current.familyAnalysis
                            if (family != null && family.phoneticFamily.isNotEmpty()) {
                                PhoneticFamilyCard(
                                    family = family,
                                    onOpenKanji = onOpenKanji,
                                )
                            }
                            if (family != null && family.buildsInto.isNotEmpty()) {
                                BuildsIntoCard(
                                    family = family,
                                    onOpenKanji = onOpenKanji,
                                )
                            }
                            if (current.similarKanji.isNotEmpty()) {
                                SimilarKanjiCard(
                                    similar = current.similarKanji,
                                    onOpenKanji = onOpenKanji,
                                    onCompare = { compareTarget = it },
                                )
                            }
                            if (current.outlierEntries.isNotEmpty()) {
                                OutlierEtymologyCard(entries = current.outlierEntries)
                            }
                            RadicalsCard(
                                current = current,
                                onOpenRadical = onOpenRadical,
                                onOpenKanji = onOpenKanji,
                            )
                            WordsCard(current = current, onWord = onWord)
                            SentencesCard(
                                current = current,
                                showSentenceReadings = showSentenceReadings,
                                onToggleReadings = { showSentenceReadings = !showSentenceReadings },
                                onOpenKanji = onOpenKanji,
                            )
                            NamesCard(current = current)
                            SourceNotesCard(notes = current.detail.notes)
                        }
                    }
                } else {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        item {
                            HeroSpecimenCard(
                                current = current,
                                onToggleFavorite = viewModel::toggleFavorite,
                            )
                        }
                        item {
                            QuickStudyActions(
                                code = viewModel.code,
                                current = current,
                                collectionError = uiState.collectionError,
                                onStart = onStart,
                                onToggleCollection = { setId, member ->
                                    viewModel.setCollectionMembership(setId, current.detail.summary.character, member)
                                },
                                onCreateCollection = { name ->
                                    viewModel.createCollection(name, current.detail.summary.character)
                                },
                                onDismissCollectionError = viewModel::clearCollectionError,
                            )
                        }
                        item { StrokeOrderCard(code = viewModel.code, strokePaths = current.detail.strokePaths) }
                        item { ScratchpadPracticeCard(code = viewModel.code, strokePaths = current.detail.strokePaths) }
                        item {
                            GuidedStudyCard(
                                current = current,
                                onToggleSuspend = {
                                    val suspended = current.cardState?.suspended == true
                                    viewModel.setSuspended(current.detail.summary.character, !suspended)
                                },
                                onBury = { viewModel.buryUntilTomorrow(current.detail.summary.character) },
                                onRequestReset = { confirmResetChar = current.detail.summary.character },
                            )
                        }
                        item {
                            PersonalNoteCard(
                                note = current.note,
                                placeholder = "Write a mnemonic or study note for ${current.detail.summary.character}…",
                                onSaveNote = { text -> viewModel.saveNote(current.detail.summary.character, text) },
                                scaffoldText = current.familyAnalysis?.mnemonicScaffold,
                            )
                        }
                        val family = current.familyAnalysis
                        if (family != null && family.phoneticFamily.isNotEmpty()) {
                            item {
                                PhoneticFamilyCard(
                                    family = family,
                                    onOpenKanji = onOpenKanji,
                                )
                            }
                        }
                        if (family != null && family.buildsInto.isNotEmpty()) {
                            item {
                                BuildsIntoCard(
                                    family = family,
                                    onOpenKanji = onOpenKanji,
                                )
                            }
                        }
                        if (current.similarKanji.isNotEmpty()) {
                            item {
                                SimilarKanjiCard(
                                    similar = current.similarKanji,
                                    onOpenKanji = onOpenKanji,
                                    onCompare = { compareTarget = it },
                                )
                            }
                        }
                        if (current.outlierEntries.isNotEmpty()) {
                            item { OutlierEtymologyCard(entries = current.outlierEntries) }
                        }
                        if (current.detail.radicals.isNotEmpty() || current.detail.decomposition.isNotBlank()) {
                            item {
                                RadicalsCard(
                                    current = current,
                                    onOpenRadical = onOpenRadical,
                                    onOpenKanji = onOpenKanji,
                                )
                            }
                        }
                        item { WordsCard(current = current, onWord = onWord) }
                        item {
                            SentencesCard(
                                current = current,
                                showSentenceReadings = showSentenceReadings,
                                onToggleReadings = { showSentenceReadings = !showSentenceReadings },
                                onOpenKanji = onOpenKanji,
                            )
                        }
                        item { NamesCard(current = current) }
                        if (current.detail.notes.isNotBlank()) {
                            item { SourceNotesCard(notes = current.detail.notes) }
                        }
                        item { Spacer(Modifier.height(16.dp)) }
                    }
                }
            }

            val other = compareTarget
            if (other != null) {
                CompareKanjiDialog(
                    primary = current.detail.summary,
                    other = other,
                    onOpenOther = {
                        compareTarget = null
                        onOpenKanji(other.code)
                    },
                    onDismiss = { compareTarget = null },
                )
            }
        }
    }

    val resetChar = confirmResetChar
    if (resetChar != null) {
        AlertDialog(
            onDismissRequest = { confirmResetChar = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Reset review progress?") },
            text = {
                Text(
                    "Clear FSRS-5 history, interval, and lapses for $resetChar? Your saved bookmark and note will be kept.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            dismissButton = {
                TextButton(onClick = { confirmResetChar = null }) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetProgress(resetChar)
                        confirmResetChar = null
                    },
                ) {
                    Text("Reset")
                }
            },
        )
    }
}

@Composable
private fun HeroSpecimenCard(
    current: KanjiDetailState.Ready,
    onToggleFavorite: (character: String, save: Boolean) -> Unit,
) {
    val entry = current.detail
    val character = entry.summary.character
    val haptics = rememberKanjiHaptics()
    val snackbarHostState = LocalSnackbarHostState.current
    val scope = rememberCoroutineScope()

    val metaSummary = listOfNotNull(
        entry.summary.jlpt?.let { "JLPT N$it" },
        entry.summary.grade?.let(::gradeLabel),
        entry.summary.strokeCount?.let { "$it strokes" },
        entry.summary.sequence?.let { "#$it" },
    ).joinToString(" · ")

    ForgeCard {
        Column(
            Modifier.fillMaxWidth().padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = metaSummary.ifBlank { "Kanji" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        JapaneseSpeechButton(
                            text = entry.on.firstOrNull() ?: entry.kun.firstOrNull().orEmpty(),
                            contentDescription = "Play character reading",
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (current.isSaved) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        IconButton(
                            onClick = {
                                val nextSaved = !current.isSaved
                                haptics(if (nextSaved) KanjiHaptic.CONFIRM else KanjiHaptic.TAP)
                                onToggleFavorite(character, nextSaved)
                                snackbarHostState?.let { host ->
                                    scope.launch {
                                        host.currentSnackbarData?.dismiss()
                                        host.showSnackbar(
                                            if (nextSaved) "Saved character" else "Removed from saved",
                                            duration = SnackbarDuration.Short,
                                        )
                                    }
                                }
                            },
                        ) {
                            Icon(
                                imageVector = if (current.isSaved) KanjiIcons.Filled.Bookmark else KanjiIcons.Outlined.BookmarkBorder,
                                contentDescription = if (current.isSaved) "Remove saved character" else "Save character",
                                tint = if (current.isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            RecessedKanjiFrame(
                character = character,
                size = 168.dp,
                glyphSize = 84.sp,
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    entry.summary.meaning.ifBlank { "Meaning unavailable in source" },
                    style = MaterialTheme.typography.headlineMedium,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                if (entry.translation.isNotBlank() && entry.translation != entry.summary.meaning) {
                    Text(
                        entry.translation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            if (entry.on.isNotEmpty() || entry.kun.isNotEmpty() || entry.nanori.isNotEmpty()) {
                ReadingChipRow(on = entry.on, kun = entry.kun, nanori = entry.nanori)
            }
        }
    }
}

@Composable
private fun QuickStudyActions(
    code: Int,
    current: KanjiDetailState.Ready,
    collectionError: String?,
    onStart: (SessionMode, Int) -> Unit,
    onToggleCollection: (setId: String, member: Boolean) -> Unit,
    onCreateCollection: (name: String) -> Unit,
    onDismissCollectionError: () -> Unit,
) {
    val haptics = rememberKanjiHaptics()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = {
                    haptics(KanjiHaptic.TAP)
                    onStart(SessionMode.CARDS, code)
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Icon(KanjiIcons.Outlined.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Study flashcards")
            }
            OutlinedButton(
                onClick = {
                    haptics(KanjiHaptic.TAP)
                    onStart(SessionMode.WRITING, code)
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Icon(KanjiIcons.Outlined.Gesture, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Write practice")
            }
        }
        CollectionPickerButton(
            choices = current.collectionChoices,
            errorMessage = collectionError,
            onToggleCollection = onToggleCollection,
            onCreateCollection = onCreateCollection,
            onDismissError = onDismissCollectionError,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun StrokeOrderCard(code: Int, strokePaths: List<String>) {
    ForgeCard {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SectionLabel(
                title = "Stroke order",
                badge = strokePaths.size.takeIf { it > 0 }?.let { "$it strokes" },
            )
            if (strokePaths.isNotEmpty()) {
                val playbackController = rememberStrokePlaybackController(
                    resetKey = code,
                    totalStrokes = strokePaths.size,
                    initialShowGuide = true,
                )
                val playback = playbackController.state
                val activeVisible = if (playback.isPlaying || playback.visibleCount > 0) playback.visibleCount else 0

                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    StrokePathCanvas(
                        paths = strokePaths,
                        modifier = Modifier.widthIn(max = 210.dp).fillMaxWidth().aspectRatio(1f),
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
            } else {
                Text(
                    "Stroke data is unavailable for this character.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ScratchpadPracticeCard(code: Int, strokePaths: List<String>) {
    var expanded by remember(code) { mutableStateOf(false) }
    var showGhostGuide by remember(code) { mutableStateOf(true) }
    var paths by remember(code) { mutableStateOf<List<List<Offset>>>(emptyList()) }
    var strokeHint by remember(code) { mutableStateOf<String?>(null) }
    val haptics = rememberKanjiHaptics()

    val sampledExpected = remember(strokePaths) {
        strokePaths.map { SvgPathSampler.samplePath(it) }
    }

    ForgeCard {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    SectionLabel("Practice scratchpad")
                    Text(
                        "Draw freely on the canvas while inspecting stroke paths.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = {
                        haptics(KanjiHaptic.TAP)
                        expanded = !expanded
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = 42.dp),
                ) {
                    Text(if (expanded) "Hide pad" else "Open pad")
                }
            }

            if (expanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (strokePaths.isNotEmpty()) {
                        FilterChip(
                            selected = showGhostGuide,
                            onClick = {
                                haptics(KanjiHaptic.TICK)
                                showGhostGuide = !showGhostGuide
                            },
                            label = { Text(if (showGhostGuide) "Guide on" else "Guide off") },
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(
                        onClick = {
                            if (paths.isNotEmpty()) {
                                haptics(KanjiHaptic.TICK)
                                paths = paths.dropLast(1)
                                strokeHint = null
                            }
                        },
                        enabled = paths.isNotEmpty(),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 40.dp),
                    ) {
                        Icon(KanjiIcons.AutoMirrored.Outlined.Undo, contentDescription = "Undo stroke", modifier = Modifier.size(16.dp))
                    }
                    OutlinedButton(
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            paths = emptyList()
                            strokeHint = null
                        },
                        enabled = paths.isNotEmpty(),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 40.dp),
                    ) {
                        Text("Clear")
                    }
                }

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier.widthIn(max = 260.dp).fillMaxWidth().aspectRatio(1f),
                    ) {
                        if (showGhostGuide && strokePaths.isNotEmpty()) {
                            StrokePathCanvas(
                                paths = strokePaths,
                                modifier = Modifier.fillMaxSize(),
                                showGuide = true,
                                activeCount = 0,
                            )
                        }
                        KanjiDrawingPad(
                            paths = paths,
                            onPathsChange = { updated ->
                                paths = updated
                                val lastIdx = updated.lastIndex
                                if (lastIdx >= 0 && lastIdx < sampledExpected.size) {
                                    val drawnPts = updated[lastIdx].map { StrokePoint(it.x, it.y) }
                                    val eval = StrokeMatcher.evaluateStroke(drawnPts, sampledExpected[lastIdx])
                                    strokeHint = when (eval.feedback) {
                                        StrokeMatchFeedback.MATCHED -> "Stroke ${lastIdx + 1}/${sampledExpected.size}: Good"
                                        StrokeMatchFeedback.WRONG_DIRECTION -> "Stroke ${lastIdx + 1}: Check stroke direction"
                                        StrokeMatchFeedback.MISMATCH -> "Stroke ${lastIdx + 1}: Check placement/shape"
                                    }
                                } else {
                                    strokeHint = null
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                            drawBackground = !showGhostGuide || strokePaths.isEmpty(),
                        )
                    }
                }
                strokeHint?.let { msg ->
                    Text(
                        msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun GuidedStudyCard(
    current: KanjiDetailState.Ready,
    onToggleSuspend: () -> Unit,
    onBury: () -> Unit,
    onRequestReset: () -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    val snackbarHostState = LocalSnackbarHostState.current
    val scope = rememberCoroutineScope()
    val isSuspended = current.cardState?.suspended == true
    val isBuried = current.cardState?.isBuried(System.currentTimeMillis()) == true

    ForgeCard {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val review = current.review
            SectionLabel(
                title = KanjiWallClassifier.classify(review, isSuspended, current.practice).studyLabel,
                trailing = current.dueText?.let { due ->
                    {
                        Text(due, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                    }
                },
            )
            if (isSuspended || isBuried) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (isSuspended) {
                        MetaPill(
                            text = "Suspended",
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                    if (isBuried) {
                        MetaPill(
                            text = "Buried until tomorrow",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }
            current.practice?.let {
                Text("Last practice · ${it.source} · " + if (it.correct) "Correct" else "Needs practice",
                    style = MaterialTheme.typography.bodyMedium)
            }
            if (review == null) {
                Text(
                    "No scheduled reviews yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Reviews", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(review.repetitions.toString(), style = MaterialTheme.typography.titleLarge, fontFamily = FontFamily.Serif)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Interval", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            formatInterval(review.intervalDays),
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = FontFamily.Serif,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Last rating", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            review.lastRating.displayLabel(),
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = FontFamily.Serif,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
                val hasFsrs = review.stability != null || review.difficulty != null || review.lapses > 0
                if (hasFsrs) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        current.retrievabilityPercent?.let { recall ->
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Recall est.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("$recall%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        review.stability?.let { stability ->
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Stability", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatInterval(stability), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        review.difficulty?.let { diff ->
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Difficulty", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${"%.1f".format(java.util.Locale.US, diff)}/10", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Lapses", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(review.lapses.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        haptics(KanjiHaptic.TICK)
                        onToggleSuspend()
                        scope.launch {
                            snackbarHostState?.showSnackbar(
                                if (isSuspended) "Card unsuspended" else "Card suspended from reviews",
                                duration = SnackbarDuration.Short,
                            )
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = 42.dp),
                ) {
                    Text(if (isSuspended) "Unsuspend" else "Suspend")
                }
                OutlinedButton(
                    onClick = {
                        haptics(KanjiHaptic.TICK)
                        onBury()
                        scope.launch {
                            snackbarHostState?.showSnackbar("Buried until tomorrow", duration = SnackbarDuration.Short)
                        }
                    },
                    enabled = !isSuspended,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = 42.dp),
                ) {
                    Text("Bury 1d")
                }
                if (review != null) {
                    OutlinedButton(
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            onRequestReset()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 42.dp),
                    ) {
                        Text("Reset")
                    }
                }
            }
        }
    }
}

@Composable
private fun SimilarKanjiCard(
    similar: List<KanjiSummary>,
    onOpenKanji: (Int) -> Unit,
    onCompare: (KanjiSummary) -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    ForgeCard {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel("Look-alike kanji", badge = similar.size.toString())
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                similar.forEach { item ->
                    ForgeCard(
                        onClick = {
                            haptics(KanjiHaptic.TAP)
                            onCompare(item)
                        },
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                item.character,
                                style = MaterialTheme.typography.headlineMedium,
                                fontFamily = FontFamily.Serif,
                            )
                            Text(
                                item.meaning.take(12),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                            TextButton(
                                onClick = { onOpenKanji(item.code) },
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                            ) {
                                Text("Open", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PhoneticFamilyCard(
    family: KanjiFamilyAnalysis,
    onOpenKanji: (Int) -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    val colors = KanjiForgeTheme.colors
    ForgeCard {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel(
                title = "Phonetic sound family",
                badge = family.phoneticGroupReading ?: family.phoneticFamily.size.toString(),
            )
            Text(
                "Kanji sharing both structure and on-yomi reading (${family.phoneticGroupReading.orEmpty()}).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                family.phoneticFamily.forEach { member ->
                    val tierColor = when (member.masteryTier) {
                        KanjiMasteryTier.MATURE -> colors.ratingGood
                        KanjiMasteryTier.YOUNG -> colors.modeWritingAccent
                        KanjiMasteryTier.LEARNING -> colors.modeQuizAccent
                        KanjiMasteryTier.TROUBLE -> MaterialTheme.colorScheme.error
                        else -> null
                    }
                    ForgeCard(
                        onClick = {
                            haptics(KanjiHaptic.TAP)
                            onOpenKanji(member.summary.code)
                        },
                        shape = RoundedCornerShape(12.dp),
                        borderColor = tierColor?.copy(alpha = 0.6f) ?: colors.cardBorder,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                member.summary.character,
                                style = MaterialTheme.typography.headlineMedium,
                                fontFamily = FontFamily.Serif,
                            )
                            Text(
                                member.summary.meaning.take(12),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BuildsIntoCard(
    family: KanjiFamilyAnalysis,
    onOpenKanji: (Int) -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    val colors = KanjiForgeTheme.colors
    ForgeCard {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel("Builds into", badge = family.buildsInto.size.toString())
            Text(
                "Compound kanji that incorporate this character or radical.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                family.buildsInto.forEach { member ->
                    val tierColor = when (member.masteryTier) {
                        KanjiMasteryTier.MATURE -> colors.ratingGood
                        KanjiMasteryTier.YOUNG -> colors.modeWritingAccent
                        KanjiMasteryTier.LEARNING -> colors.modeQuizAccent
                        KanjiMasteryTier.TROUBLE -> MaterialTheme.colorScheme.error
                        else -> null
                    }
                    ForgeCard(
                        onClick = {
                            haptics(KanjiHaptic.TAP)
                            onOpenKanji(member.summary.code)
                        },
                        shape = RoundedCornerShape(12.dp),
                        borderColor = tierColor?.copy(alpha = 0.6f) ?: colors.cardBorder,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                member.summary.character,
                                style = MaterialTheme.typography.headlineMedium,
                                fontFamily = FontFamily.Serif,
                            )
                            Text(
                                member.summary.meaning.take(12),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OutlierEtymologyCard(entries: List<com.kanjiforge.app.data.reference.model.OutlierSummary>) {
    ForgeCard {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel("Etymology (Outlier)", badge = entries.size.toString())
            entries.forEachIndexed { idx, entry ->
                if (idx > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(entry.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        if (entry.keyConcept) {
                            MetaPill(text = "Key concept")
                        }
                        if (entry.ancientForm.isNotBlank()) {
                            MetaPill(text = entry.ancientForm)
                        }
                    }
                    if (entry.text.isNotBlank()) {
                        Text(
                            entry.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompareKanjiDialog(
    primary: KanjiSummary,
    other: KanjiSummary,
    onOpenOther: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Compare look-alike kanji") },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                listOf(primary, other).forEach { item ->
                    ForgeCard(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                item.character,
                                fontSize = 48.sp,
                                fontFamily = FontFamily.Serif,
                            )
                            Text(
                                item.meaning.ifBlank { "—" },
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                listOfNotNull(
                                    item.jlpt?.let { "N$it" },
                                    item.strokeCount?.let { "$it st" },
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
        confirmButton = {
            Button(onClick = onOpenOther) {
                Text("Open ${other.character}")
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RadicalsCard(
    current: KanjiDetailState.Ready,
    onOpenRadical: (Int) -> Unit,
    onOpenKanji: (Int) -> Unit,
) {
    val entry = current.detail
    val haptics = rememberKanjiHaptics()
    val componentKanji = remember(entry.decomposition, entry.summary.character) {
        extractKanjiCharacters(entry.decomposition).filter { it != entry.summary.character }
    }
    if (entry.radicals.isEmpty() && entry.decomposition.isBlank()) return
    ForgeCard {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel("Radicals & decomposition")
            if (entry.radicals.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    entry.radicals.forEach { radical ->
                        Surface(
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                onOpenRadical(radical.code)
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Text(
                                text = "${radical.character} ${radical.meaning}".trim(),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
            if (entry.decomposition.isNotBlank()) {
                Text(
                    "Components: ${entry.decomposition}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (componentKanji.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    componentKanji.forEach { ch ->
                        Surface(
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                onOpenKanji(ch.codePointAt(0))
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        ) {
                            Text(
                                text = ch,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = FontFamily.Serif,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WordsCard(
    current: KanjiDetailState.Ready,
    onWord: (Long) -> Unit,
) {
    val words = current.detail.words
    val haptics = rememberKanjiHaptics()
    val colors = KanjiForgeTheme.colors

    ForgeCard {
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
            SectionLabel(
                title = "Words",
                badge = "${words.size}",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
            if (words.isEmpty()) {
                Text(
                    "No linked words were recorded.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                )
            } else {
                Spacer(Modifier.height(6.dp))
                words.forEachIndexed { index, word ->
                    if (index > 0) {
                        HorizontalDivider(
                            thickness = 0.75.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics(KanjiHaptic.TAP)
                                onWord(word.id)
                            }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    word.forms.firstOrNull() ?: word.readings.firstOrNull().orEmpty(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    word.readings.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                            Text(
                                word.glosses.firstOrNull() ?: word.translation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        val speakText = word.readings.firstOrNull(String::isNotBlank)
                            ?: word.forms.firstOrNull(String::isNotBlank).orEmpty()
                        if (speakText.isNotBlank()) {
                            JapaneseSpeechButton(
                                text = speakText,
                                contentDescription = "Play word reading",
                            )
                        }
                        Icon(KanjiIcons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SentencesCard(
    current: KanjiDetailState.Ready,
    showSentenceReadings: Boolean,
    onToggleReadings: () -> Unit,
    onOpenKanji: (Int) -> Unit,
) {
    val sentences = current.detail.sentences
    val targetChar = current.detail.summary.character
    val haptics = rememberKanjiHaptics()

    ForgeCard {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel(
                title = "Sentences",
                badge = "${sentences.size}",
                trailing = if (sentences.isNotEmpty()) {
                    {
                        FilterChip(
                            selected = showSentenceReadings,
                            onClick = {
                                haptics(KanjiHaptic.TICK)
                                onToggleReadings()
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                            label = { Text(if (showSentenceReadings) "Furigana on" else "Furigana off") },
                        )
                    }
                } else {
                    null
                },
            )
            if (sentences.isEmpty()) {
                Text(
                    "No linked sentences were recorded.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                sentences.forEachIndexed { index, sentence ->
                    if (index > 0) {
                        HorizontalDivider(thickness = 0.75.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    val otherKanji = remember(sentence.id, targetChar) {
                        extractKanjiCharacters(sentence.plainText).filter { it != targetChar }.take(8)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                FuriganaText(
                                    rawText = sentence.text,
                                    style = MaterialTheme.typography.bodyLarge,
                                    showReadings = showSentenceReadings,
                                )
                                if (sentence.translation.isNotBlank()) {
                                    Text(
                                        sentence.translation,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (sentence.plainText.isNotBlank()) {
                                JapaneseSpeechButton(
                                    text = sentence.plainText,
                                    contentDescription = "Play sentence",
                                )
                            }
                        }
                        if (otherKanji.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                otherKanji.forEach { ch ->
                                    Surface(
                                        onClick = {
                                            haptics(KanjiHaptic.TAP)
                                            onOpenKanji(ch.codePointAt(0))
                                        },
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    ) {
                                        Text(
                                            text = ch,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontFamily = FontFamily.Serif,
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

@Composable
private fun NamesCard(current: KanjiDetailState.Ready) {
    val names = current.detail.names
    ForgeCard {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Name examples", badge = names.size.toString())
            Text(
                names.joinToString(" · ") { "${it.name} (${it.reading})" }
                    .ifBlank { "No linked names were recorded." },
                style = MaterialTheme.typography.bodyMedium,
                color = if (names.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun SourceNotesCard(notes: String) {
    if (notes.isBlank()) return
    ForgeCard {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionLabel("Source notes")
            Text(notes, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
