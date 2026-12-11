package com.kanjiforge.app.ui.words

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kanjiforge.app.domain.ReviewType
import com.kanjiforge.app.domain.StudyCatalog
import com.kanjiforge.app.domain.WordDetailState
import com.kanjiforge.app.domain.displayLabel
import com.kanjiforge.app.domain.formatInterval
import com.kanjiforge.app.ui.components.CollectionPickerButton
import com.kanjiforge.app.ui.components.EmptyMessage
import com.kanjiforge.app.ui.components.ForgeCard
import com.kanjiforge.app.ui.components.JapaneseSpeechButton
import com.kanjiforge.app.ui.components.KanjiGlyphBadge
import com.kanjiforge.app.ui.components.KanjiHaptic
import com.kanjiforge.app.ui.components.LocalSnackbarHostState
import com.kanjiforge.app.ui.components.MetaPill
import com.kanjiforge.app.ui.components.PersonalNoteCard
import com.kanjiforge.app.ui.components.SectionLabel
import com.kanjiforge.app.ui.components.rememberKanjiHaptics
import com.kanjiforge.app.ui.theme.KanjiForgeTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WordDetailUiState(
    val content: WordDetailState = WordDetailState.Loading,
    val collectionError: String? = null,
)

class WordDetailViewModel(
    val id: Long,
    private val studyCatalog: StudyCatalog,
) : ViewModel() {
    private val collectionError = MutableStateFlow<String?>(null)

    val uiState: StateFlow<WordDetailUiState> = combine(
        studyCatalog.observeWordDetail(id),
        collectionError,
    ) { content, error ->
        WordDetailUiState(content = content, collectionError = error)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WordDetailUiState())

    fun toggleFavorite(save: Boolean) {
        viewModelScope.launch {
            studyCatalog.toggleFavorite(ReviewType.WORD, id.toString(), save)
        }
    }

    fun setCollectionMembership(setId: String, member: Boolean) {
        viewModelScope.launch {
            collectionError.value = null
            runCatching {
                studyCatalog.setCollectionMembership(setId, ReviewType.WORD, id.toString(), member)
            }.onFailure {
                collectionError.value = it.message ?: "Could not update collection."
            }
        }
    }

    fun createCollection(name: String) {
        viewModelScope.launch {
            collectionError.value = null
            runCatching {
                studyCatalog.createCollectionWithItem(name, ReviewType.WORD, id.toString())
            }.onFailure {
                collectionError.value = it.message ?: "Could not create the collection."
            }
        }
    }

    fun clearCollectionError() {
        collectionError.value = null
    }

    fun saveNote(text: String) {
        viewModelScope.launch {
            studyCatalog.saveNote(ReviewType.WORD, id.toString(), text)
        }
    }

    fun setSuspended(suspended: Boolean) {
        viewModelScope.launch {
            studyCatalog.setSuspended(ReviewType.WORD, id.toString(), suspended)
        }
    }

    fun buryUntilTomorrow() {
        viewModelScope.launch {
            studyCatalog.buryUntilTomorrow(ReviewType.WORD, id.toString())
        }
    }

    fun resetProgress() {
        viewModelScope.launch {
            studyCatalog.resetReview(ReviewType.WORD, id.toString())
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordDetailScreen(
    viewModel: WordDetailViewModel,
    onOpenKanji: (Int) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = rememberKanjiHaptics()
    val snackbarHostState = LocalSnackbarHostState.current
    val scope = rememberCoroutineScope()
    val colors = KanjiForgeTheme.colors
    var confirmReset by remember { mutableStateOf(false) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (val current = uiState.content) {
            WordDetailState.Loading -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            WordDetailState.NotFound -> {
                item {
                    EmptyMessage("Word not found", "This entry is unavailable in the local catalog.")
                }
            }
            is WordDetailState.Error -> {
                item { Text(current.message, color = MaterialTheme.colorScheme.error) }
            }
            is WordDetailState.Ready -> {
                val entry = current.word
                item {
                    ForgeCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)) {
                        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (entry.common) {
                                    MetaPill(
                                        text = "Common",
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                                entry.jlpt?.let { level ->
                                    val tint = colors.jlptColor(level)
                                    MetaPill(
                                        text = "JLPT N$level",
                                        containerColor = tint.copy(alpha = 0.16f),
                                        contentColor = tint,
                                    )
                                }
                                entry.tags.take(4).forEach { tag ->
                                    MetaPill(text = tag)
                                }
                            }

                            Text(
                                entry.forms.joinToString(" · ").ifBlank { "Written form unavailable" },
                                fontSize = 32.sp,
                                lineHeight = 40.sp,
                                fontWeight = FontWeight.SemiBold,
                            )

                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        entry.readings.joinToString(" · ").ifBlank { "Reading unavailable" },
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    if (entry.romaji.isNotEmpty()) {
                                        Text(
                                            entry.romaji.joinToString(" · "),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, colors.cardBorder),
                                ) {
                                    JapaneseSpeechButton(
                                        text = entry.readings.firstOrNull().orEmpty(),
                                        contentDescription = "Play word reading",
                                    )
                                }
                            }

                            if (entry.glosses.isNotEmpty() || entry.translation.isNotBlank()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    entry.glosses.forEachIndexed { index, gloss ->
                                        Row(
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(top = 2.dp)
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = "${index + 1}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                            Text(gloss, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                        }
                                    }
                                    if (entry.translation.isNotBlank()) {
                                        Text(
                                            entry.translation,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val nextSaved = !current.isSaved
                                haptics(if (nextSaved) KanjiHaptic.CONFIRM else KanjiHaptic.TAP)
                                viewModel.toggleFavorite(nextSaved)
                                snackbarHostState?.let { host ->
                                    scope.launch {
                                        host.currentSnackbarData?.dismiss()
                                        host.showSnackbar(
                                            if (nextSaved) "Saved word" else "Removed from saved",
                                            duration = SnackbarDuration.Short,
                                        )
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Icon(
                                if (current.isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = null,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(if (current.isSaved) "Saved word" else "Save word")
                        }
                        CollectionPickerButton(
                            choices = current.collectionChoices,
                            errorMessage = uiState.collectionError,
                            onToggleCollection = viewModel::setCollectionMembership,
                            onCreateCollection = viewModel::createCollection,
                            onDismissError = viewModel::clearCollectionError,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                if (current.containedKanji.isNotEmpty()) {
                    item {
                        ForgeCard {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionLabel("Kanji in this word", badge = current.containedKanji.size.toString())
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    current.containedKanji.forEach { kanji ->
                                        ForgeCard(
                                            onClick = { onOpenKanji(kanji.code) },
                                            shape = RoundedCornerShape(10.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                KanjiGlyphBadge(glyph = kanji.character, size = 34.dp)
                                                if (kanji.meaning.isNotBlank()) {
                                                    Text(
                                                        kanji.meaning,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                item {
                    val isSuspended = current.cardState?.suspended == true
                    val isBuried = current.cardState?.isBuried(System.currentTimeMillis()) == true
                    val rev = current.review
                    ForgeCard {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionLabel("Study status")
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
                            if (rev == null) {
                                Text(
                                    "Not studied yet in Word Quiz or Word Flashcards.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Reviews", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(rev.repetitions.toString(), style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Serif)
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text("Interval", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(formatInterval(rev.intervalDays), style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Serif)
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text("Last rating", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(rev.lastRating.displayLabel(), style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Serif)
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        haptics(KanjiHaptic.TICK)
                                        viewModel.setSuspended(!isSuspended)
                                        scope.launch {
                                            snackbarHostState?.showSnackbar(
                                                if (isSuspended) "Word unsuspended" else "Word suspended from reviews",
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
                                        viewModel.buryUntilTomorrow()
                                        scope.launch {
                                            snackbarHostState?.showSnackbar("Word buried until tomorrow", duration = SnackbarDuration.Short)
                                        }
                                    },
                                    enabled = !isSuspended,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.heightIn(min = 42.dp),
                                ) {
                                    Text("Bury 1d")
                                }
                                if (rev != null) {
                                    OutlinedButton(
                                        onClick = {
                                            haptics(KanjiHaptic.TICK)
                                            confirmReset = true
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
                item {
                    PersonalNoteCard(
                        note = current.note,
                        placeholder = "Write a memory cue or usage note for this word…",
                        onSaveNote = viewModel::saveNote,
                    )
                }
                if (entry.notes.isNotBlank()) {
                    item {
                        ForgeCard {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SectionLabel("Notes")
                                Text(entry.notes, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Reset word review progress?") },
            text = {
                Text(
                    "Clear FSRS-5 scheduling history for this word? Your bookmark and note will be kept.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetProgress()
                        confirmReset = false
                    },
                ) {
                    Text("Reset")
                }
            },
        )
    }
}
