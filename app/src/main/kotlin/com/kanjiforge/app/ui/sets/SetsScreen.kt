package com.kanjiforge.app.ui.sets

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kanjiforge.app.domain.CollectionDetailState
import com.kanjiforge.app.domain.CollectionTransfer
import com.kanjiforge.app.domain.CollectionsState
import com.kanjiforge.app.domain.QuizPrompt
import com.kanjiforge.app.domain.ResolvedSetMember
import com.kanjiforge.app.domain.ReviewType
import com.kanjiforge.app.domain.SessionMode
import com.kanjiforge.app.domain.StudyCatalog
import com.kanjiforge.app.ui.components.EmptyMessage
import com.kanjiforge.app.ui.components.ForgeCard
import com.kanjiforge.app.ui.components.KanjiGlyphBadge
import com.kanjiforge.app.ui.components.KanjiHaptic
import com.kanjiforge.app.ui.components.LocalSnackbarHostState
import com.kanjiforge.app.ui.components.MetaPill
import com.kanjiforge.app.ui.components.ScreenHeading
import com.kanjiforge.app.ui.components.SectionLabel
import com.kanjiforge.app.ui.components.rememberKanjiHaptics
import com.kanjiforge.app.ui.study.StudyModePickerDialog
import com.kanjiforge.app.ui.words.WordStudyMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

data class CollectionsUiState(
    val content: CollectionsState = CollectionsState.Loading,
    val draftName: String = "",
    val statusMessage: Pair<Boolean, String>? = null,
)

class CollectionsViewModel(
    private val studyCatalog: StudyCatalog,
) : ViewModel() {
    private val draftName = MutableStateFlow("")
    private val statusMessage = MutableStateFlow<Pair<Boolean, String>?>(null)

    val uiState: StateFlow<CollectionsUiState> = combine(
        studyCatalog.observeCollections(),
        draftName,
        statusMessage,
    ) { content, name, message ->
        CollectionsUiState(
            content = content,
            draftName = name,
            statusMessage = message,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CollectionsUiState())

    fun onDraftNameChange(value: String) {
        draftName.value = value
    }

    fun createFromFavorites() {
        val name = draftName.value.trim()
        if (name.isEmpty()) return
        viewModelScope.launch {
            runCatching { studyCatalog.createCollectionFromFavorites(name) }
                .onSuccess {
                    draftName.value = ""
                    statusMessage.value = true to "Collection created from saved items."
                }
                .onFailure {
                    statusMessage.value = false to (it.message ?: "Could not create collection.")
                }
        }
    }

    fun createFromText(name: String, rawText: String) {
        val trimmedName = name.trim()
        val chars = CollectionTransfer.extractImportKanji(rawText)
        if (trimmedName.isEmpty() || chars.isEmpty()) return
        viewModelScope.launch {
            runCatching { studyCatalog.createCollectionWithKanji(trimmedName, chars) }
                .onSuccess {
                    statusMessage.value = true to "Imported ${chars.size} kanji into \"$trimmedName\"."
                }
                .onFailure {
                    statusMessage.value = false to (it.message ?: "Could not import kanji text.")
                }
        }
    }
}

data class CollectionDetailUiState(
    val content: CollectionDetailState = CollectionDetailState.Loading,
    val isDeleted: Boolean = false,
)

class CollectionDetailViewModel(
    private val setId: String,
    private val studyCatalog: StudyCatalog,
) : ViewModel() {
    private val isDeleted = MutableStateFlow(false)

    val uiState: StateFlow<CollectionDetailUiState> = combine(
        studyCatalog.observeCollectionDetail(setId),
        isDeleted,
    ) { content, deleted ->
        CollectionDetailUiState(content = content, isDeleted = deleted)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CollectionDetailUiState())

    fun moveMember(type: ReviewType, itemId: String, direction: Int) {
        viewModelScope.launch {
            studyCatalog.moveCollectionMember(setId, type, itemId, direction)
        }
    }

    fun removeMember(type: ReviewType, itemId: String) {
        viewModelScope.launch {
            studyCatalog.removeCollectionMember(setId, type, itemId)
        }
    }

    fun restoreMember(type: ReviewType, itemId: String) {
        viewModelScope.launch {
            studyCatalog.setCollectionMembership(setId, type, itemId, true)
        }
    }

    fun deleteSet() {
        viewModelScope.launch {
            studyCatalog.deleteCollection(setId)
            isDeleted.value = true
        }
    }

    fun onDeletionHandled() {
        isDeleted.value = false
    }

    suspend fun exportAnkiTsv(): String = studyCatalog.exportCollectionAnkiTsv(setId)
}

@Composable
fun CollectionsScreen(
    viewModel: CollectionsViewModel,
    onOpenAnalyzer: () -> Unit = {},
    onOpenCollection: (String) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val haptics = rememberKanjiHaptics()
    val name = uiState.draftName
    val statusMessage = uiState.statusMessage
    var showImportDialog by remember { mutableStateOf(false) }

    LazyColumn(
        Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "collections-heading") {
            ScreenHeading(
                "YOUR COLLECTIONS",
                "Saved sets",
                "Build ordered study lists from the kanji and words you save.",
            )
        }

        when (val current = uiState.content) {
            CollectionsState.Loading -> {
                item(key = "collections-loading") {
                    Box(Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            is CollectionsState.Ready -> {
                val hasSaved = (current.favoriteKanjiCount + current.favoriteWordCount) > 0
                val submitCreate = {
                    if (name.isNotBlank() && hasSaved) {
                        focusManager.clearFocus()
                        haptics(KanjiHaptic.CONFIRM)
                        viewModel.createFromFavorites()
                    }
                }
                item(key = "collections-create") {
                    ForgeCard {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionLabel("Create from saved items")
                            OutlinedTextField(
                                value = name,
                                onValueChange = viewModel::onDraftNameChange,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Collection name") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                trailingIcon = if (name.isNotEmpty()) {
                                    {
                                        IconButton(onClick = { viewModel.onDraftNameChange("") }) {
                                            Icon(Icons.Outlined.Close, contentDescription = "Clear name")
                                        }
                                    }
                                } else {
                                    null
                                },
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { submitCreate() }),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MetaPill("${current.favoriteKanjiCount} characters")
                                MetaPill("${current.favoriteWordCount} words")
                            }
                            Button(
                                enabled = name.isNotBlank() && hasSaved,
                                onClick = submitCreate,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            ) { Text("Create collection") }
                            statusMessage?.let { (success, text) ->
                                Text(
                                    text,
                                    color = if (success) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
                item(key = "collections-import-analyze") {
                    ForgeCard {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionLabel("Import & analyze")
                            Text(
                                "Extract kanji from any pasted passage or jump into the Text Analyzer.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        haptics(KanjiHaptic.TAP)
                                        showImportDialog = true
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                ) { Text("Import text") }
                                OutlinedButton(
                                    onClick = {
                                        haptics(KanjiHaptic.TAP)
                                        onOpenAnalyzer()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                ) { Text("Text analyzer") }
                            }
                        }
                    }
                }
                if (current.sets.isEmpty()) {
                    item(key = "collections-empty") {
                        EmptyMessage(
                            "No collections yet",
                            "Save a few characters or words, then create a collection or add an item from its detail page.",
                            icon = Icons.Outlined.Bookmarks,
                        )
                    }
                } else {
                    item(key = "collections-list-label") {
                        SectionLabel("Your lists", badge = current.sets.size.toString(), modifier = Modifier.padding(top = 4.dp))
                    }
                    itemsIndexed(current.sets, key = { _, set -> set.id }, contentType = { _, _ -> "collection-summary" }) { _, set ->
                        val date = Instant.ofEpochMilli(set.createdAt).atZone(ZoneId.systemDefault()).toLocalDate()
                        ForgeCard(onClick = { onOpenCollection(set.id) }) {
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(set.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        MetaPill("${set.kanjiCount} kanji")
                                        MetaPill("${set.wordCount} words")
                                        MetaPill(date.toString())
                                    }
                                }
                                Icon(Icons.Outlined.ChevronRight, contentDescription = "Open ${set.name}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
        item(key = "collections-spacer") { Spacer(Modifier.height(16.dp)) }
    }

    if (showImportDialog) {
        ImportKanjiTextDialog(
            onImport = { importName, raw ->
                viewModel.createFromText(importName, raw)
                showImportDialog = false
            },
            onDismiss = { showImportDialog = false },
        )
    }
}

@Composable
private fun ImportKanjiTextDialog(
    onImport: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var rawText by remember { mutableStateOf("") }
    val extracted = remember(rawText) { CollectionTransfer.extractImportKanji(rawText) }
    val haptics = rememberKanjiHaptics()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Import kanji from text") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Collection name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    label = { Text("Paste kanji or Japanese text") },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    if (extracted.isEmpty()) "No kanji detected yet."
                    else "${extracted.size} kanji detected: ${extracted.take(18).joinToString(" ")}${if (extracted.size > 18) "…" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                onClick = {
                    haptics(KanjiHaptic.CONFIRM)
                    onImport(name, rawText)
                },
                enabled = name.isNotBlank() && extracted.isNotEmpty(),
            ) { Text("Create (${extracted.size})") }
        },
    )
}

@Composable
fun CollectionDetailScreen(
    viewModel: CollectionDetailViewModel,
    defaultQuizFocus: QuizPrompt,
    onStartStudy: (SessionMode, QuizPrompt?, String, Boolean) -> Unit,
    onStartWordStudy: (WordStudyMode, String, Boolean) -> Unit,
    onOpenKanji: (Int) -> Unit,
    onOpenWord: (Long) -> Unit,
    onDeleted: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = LocalSnackbarHostState.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberKanjiHaptics()
    var confirmDelete by remember { mutableStateOf(false) }
    var showModePicker by remember { mutableStateOf(false) }
    var showWordModePicker by remember { mutableStateOf(false) }
    var selectedMode by remember { mutableStateOf(SessionMode.CARDS) }
    var selectedQuizFocus by remember { mutableStateOf(defaultQuizFocus) }
    var cramMode by remember { mutableStateOf(false) }
    var wordCramMode by remember { mutableStateOf(false) }

    val exportTsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/tab-separated-values"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = runCatching {
                    val tsv = viewModel.exportAnkiTsv()
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(tsv.toByteArray(Charsets.UTF_8))
                    } ?: error("Could not open destination")
                }.isSuccess
                snackbarHostState?.showSnackbar(
                    if (ok) "Exported Anki TSV." else "Could not export TSV.",
                    duration = SnackbarDuration.Short,
                )
            }
        }
    }

    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) {
            viewModel.onDeletionHandled()
            onDeleted()
        }
    }

    when (val current = uiState.content) {
        CollectionDetailState.Loading -> {
            Box(Modifier.fillMaxSize().padding(vertical = 36.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        CollectionDetailState.NotFound -> {
            EmptyMessage("Collection not found", "This collection may have been deleted.", icon = Icons.Outlined.Bookmarks)
        }
        is CollectionDetailState.Ready -> {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                item(key = "collection-heading") {
                    ScreenHeading(
                        "YOUR COLLECTION",
                        current.set.name,
                        "Members keep their saved order. Add items from kanji and word detail pages.",
                    )
                }
                item(key = "collection-summary") {
                    ForgeCard {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MetaPill(
                                    text = "${current.members.count { it.type == ReviewType.KANJI }} characters",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                MetaPill(text = "${current.members.count { it.type == ReviewType.WORD }} words")
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Button(
                                    enabled = current.members.any { it.type == ReviewType.KANJI },
                                    onClick = {
                                        haptics(KanjiHaptic.TAP)
                                        selectedMode = SessionMode.CARDS
                                        selectedQuizFocus = defaultQuizFocus
                                        showModePicker = true
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                ) { Text("Study kanji") }
                                if (current.members.any { it.type == ReviewType.WORD }) {
                                    OutlinedButton(
                                        onClick = {
                                            haptics(KanjiHaptic.TAP)
                                            showWordModePicker = true
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    ) { Text("Study words") }
                                }
                                OutlinedButton(
                                    onClick = {
                                        haptics(KanjiHaptic.TAP)
                                        val slug = current.set.name.trim()
                                            .replace(Regex("""[^A-Za-z0-9_-]+"""), "-")
                                            .trim('-')
                                            .ifEmpty { "collection" }
                                        exportTsvLauncher.launch("kanjiforge-$slug.tsv")
                                    },
                                    enabled = current.members.isNotEmpty(),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                ) { Text("Export Anki") }
                                OutlinedButton(
                                    onClick = {
                                        haptics(KanjiHaptic.TAP)
                                        confirmDelete = true
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text("Delete", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
                if (current.members.isEmpty()) {
                    item(key = "collection-empty") {
                        EmptyMessage("This collection is empty", "Add a kanji or word from its detail page.", icon = Icons.Outlined.Bookmarks)
                    }
                } else {
                    itemsIndexed(current.members, key = { _, member -> "${member.type}:${member.itemId}" }, contentType = { _, member -> member.type }) { index, member ->
                        CollectionMemberRow(
                            member = member,
                            index = index,
                            total = current.members.size,
                            onOpen = {
                                when {
                                    member.kanjiCode != null -> onOpenKanji(member.kanjiCode)
                                    member.wordId != null -> onOpenWord(member.wordId)
                                }
                            },
                            onMove = { direction -> viewModel.moveMember(member.type, member.itemId, direction) },
                            onRemove = {
                                viewModel.removeMember(member.type, member.itemId)
                                snackbarHostState?.let { host ->
                                    scope.launch {
                                        host.currentSnackbarData?.dismiss()
                                        val result = host.showSnackbar(
                                            message = "Removed ${member.title}",
                                            actionLabel = "Undo",
                                            duration = SnackbarDuration.Short,
                                        )
                                        if (result == SnackbarResult.ActionPerformed) {
                                            viewModel.restoreMember(member.type, member.itemId)
                                        }
                                    }
                                }
                            },
                        )
                    }
                }
                item(key = "collection-spacer") { Spacer(Modifier.height(16.dp)) }
            }

            if (confirmDelete) {
                AlertDialog(
                    onDismissRequest = { confirmDelete = false },
                    containerColor = MaterialTheme.colorScheme.surface,
                    title = { Text("Delete ${current.set.name}?") },
                    text = { Text("The collection and its ordered member list will be removed. Your saved favorites stay unchanged.") },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                haptics(KanjiHaptic.HEAVY)
                                confirmDelete = false
                                viewModel.deleteSet()
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { confirmDelete = false },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { Text("Cancel") }
                    },
                )
            }

            if (showModePicker) {
                StudyModePickerDialog(
                    selectedMode = selectedMode,
                    onSelectMode = { selectedMode = it },
                    selectedQuizFocus = selectedQuizFocus,
                    onSelectQuizFocus = { selectedQuizFocus = it },
                    cramMode = cramMode,
                    onToggleCramMode = { cramMode = it },
                    onStart = {
                        showModePicker = false
                        val focus = if (selectedMode == SessionMode.QUIZ) selectedQuizFocus else null
                        onStartStudy(selectedMode, focus, current.set.id, cramMode)
                    },
                    onDismiss = { showModePicker = false },
                )
            }

            if (showWordModePicker) {
                AlertDialog(
                    onDismissRequest = { showWordModePicker = false },
                    containerColor = MaterialTheme.colorScheme.surface,
                    title = { Text("Study collection words") },
                    text = {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Cram mode", style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = wordCramMode,
                                    onCheckedChange = {
                                        haptics(KanjiHaptic.TICK)
                                        wordCramMode = it
                                    },
                                )
                            }
                            WordStudyMode.entries.forEach { mode ->
                                OutlinedButton(
                                    onClick = {
                                        haptics(KanjiHaptic.TAP)
                                        showWordModePicker = false
                                        onStartWordStudy(mode, current.set.id, wordCramMode)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                ) {
                                    Text(mode.displayLabel())
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showWordModePicker = false }) { Text("Cancel") }
                    },
                )
            }
        }
    }
}

@Composable
private fun CollectionMemberRow(
    member: ResolvedSetMember,
    index: Int,
    total: Int,
    onOpen: () -> Unit,
    onMove: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    val canOpen = member.kanjiCode != null || member.wordId != null
    val haptics = rememberKanjiHaptics()
    ForgeCard(onClick = onOpen, enabled = canOpen) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (member.type == ReviewType.KANJI) {
                    KanjiGlyphBadge(glyph = member.title, size = 46.dp)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (member.type == ReviewType.WORD) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(member.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            MetaPill("Word")
                        }
                    } else {
                        Text(member.subtitle.ifBlank { member.title }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    if (member.type == ReviewType.WORD && member.subtitle.isNotBlank()) {
                        Text(member.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (canOpen) {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    enabled = index > 0,
                    onClick = {
                        haptics(KanjiHaptic.TICK)
                        onMove(-1)
                    },
                ) {
                    Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move ${member.title} up")
                }
                IconButton(
                    enabled = index < total - 1,
                    onClick = {
                        haptics(KanjiHaptic.TICK)
                        onMove(1)
                    },
                ) {
                    Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move ${member.title} down")
                }
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = {
                        haptics(KanjiHaptic.TAP)
                        onRemove()
                    },
                ) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Remove ${member.title}",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}
