package com.kanjiforge.app.ui.library

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kanjiforge.app.data.reference.ReferenceCatalog
import com.kanjiforge.app.data.reference.model.KanaSummary
import com.kanjiforge.app.domain.SessionMode
import com.kanjiforge.app.domain.SessionRecord
import com.kanjiforge.app.domain.StrokeMatchFeedback
import com.kanjiforge.app.domain.StrokeMatcher
import com.kanjiforge.app.domain.StrokePoint
import com.kanjiforge.app.domain.StudyStore
import com.kanjiforge.app.domain.SvgPathSampler
import com.kanjiforge.app.ui.components.ForgeCard
import com.kanjiforge.app.ui.components.ForgeProgressBar
import com.kanjiforge.app.ui.components.JapaneseSpeechButton
import com.kanjiforge.app.ui.components.KanjiDrawingPad
import com.kanjiforge.app.ui.components.KanjiHaptic
import com.kanjiforge.app.ui.components.LocalSpeechSpeaker
import com.kanjiforge.app.ui.components.MetaPill
import com.kanjiforge.app.ui.components.MetricTile
import com.kanjiforge.app.ui.components.StrokeOrderControls
import com.kanjiforge.app.ui.components.StrokePathCanvas
import com.kanjiforge.app.ui.components.rememberKanjiHaptics
import com.kanjiforge.app.ui.components.rememberReduceMotion
import com.kanjiforge.app.ui.components.rememberStrokePlaybackController
import com.kanjiforge.app.ui.theme.KanjiForgeTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Clock
import java.util.UUID
import kotlin.math.roundToInt
import kotlin.random.Random

enum class KanaPracticeMode {
    FLASHCARDS,
    QUIZ,
    WRITING;

    fun displayLabel(): String = when (this) {
        FLASHCARDS -> "Kana flashcards"
        QUIZ -> "Kana quiz"
        WRITING -> "Write kana"
    }
}

data class KanaPracticeCardState(
    val kana: KanaSummary,
    val counterpart: String? = null,
    val revealed: Boolean = false,
    val options: List<String> = emptyList(),
    val correctAnswer: String = kana.reading,
    val selectedAnswer: String? = null,
    val didNotKnow: Boolean = false,
    val wasCorrect: Boolean = false,
)

sealed interface KanaPracticeUiState {
    data object Loading : KanaPracticeUiState
    data class Active(
        val card: KanaPracticeCardState,
        val index: Int,
        val total: Int,
        val mode: KanaPracticeMode,
        val scriptFilter: KanaScriptFilter,
        val autoPlayAudio: Boolean,
    ) : KanaPracticeUiState

    data class Empty(val title: String, val message: String) : KanaPracticeUiState
    data class Complete(
        val title: String,
        val message: String,
        val mode: KanaPracticeMode,
        val answeredCount: Int,
        val correctCount: Int,
    ) : KanaPracticeUiState

    data class Error(val message: String) : KanaPracticeUiState
}

class KanaPracticeController(
    private val scriptFilter: KanaScriptFilter,
    private val mode: KanaPracticeMode,
    private val includeDakuten: Boolean = false,
    private val batchSize: Int = 10,
    private val selectedCharacters: Set<String> = emptySet(),
    private val catalog: ReferenceCatalog,
    private val store: StudyStore,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val randomSeed: Long = clock.millis(),
    private val scope: CoroutineScope,
    private val saveScope: CoroutineScope = scope,
    private val onSessionSaved: (Long) -> Unit = {},
) {
    private val _state = MutableStateFlow<KanaPracticeUiState>(KanaPracticeUiState.Loading)
    val state: StateFlow<KanaPracticeUiState> = _state.asStateFlow()

    private val sessionId = UUID.randomUUID().toString()
    private val startedAt = clock.millis()
    private val finishMutex = Mutex()

    private var pool: List<KanaSummary> = emptyList()
    private var counterpartsByKey: Map<Pair<String, Boolean>, String> = emptyMap()
    private var queue: MutableList<KanaSummary> = mutableListOf()
    private var currentIndex = 0
    private var answeredCount = 0
    private var correctCount = 0
    private var retriedChars = emptySet<String>()
    private var sessionSaved = false
    private var exitTriggered = false

    init {
        load()
    }

    fun retry() = load()

    private fun load() {
        _state.value = KanaPracticeUiState.Loading
        scope.launch {
            try {
                val prefs = store.preferences.first()
                val allActive = catalog.listKana()
                    .filter { !it.archaic && it.character.isNotBlank() && it.reading.isNotBlank() }
                counterpartsByKey = allActive.associate { (it.reading to !it.katakana) to it.character }
                val scriptMatching = allActive.filter { item ->
                    when (scriptFilter) {
                        KanaScriptFilter.ALL -> true
                        KanaScriptFilter.HIRAGANA -> !item.katakana
                        KanaScriptFilter.KATAKANA -> item.katakana
                    }
                }
                pool = if (scriptMatching.distinctBy { it.reading }.size >= 4) scriptMatching else allActive
                val filteredCandidates = if (selectedCharacters.isNotEmpty()) {
                    allActive.filter { item ->
                        item.character in selectedCharacters &&
                            (mode != KanaPracticeMode.WRITING || item.strokePaths.isNotEmpty())
                    }
                } else {
                    scriptMatching.filter { item ->
                        (includeDakuten || !item.diacritic) &&
                            (mode != KanaPracticeMode.WRITING || item.strokePaths.isNotEmpty())
                    }
                }
                val limit = if (selectedCharacters.isNotEmpty()) {
                    filteredCandidates.size.coerceAtLeast(1)
                } else {
                    batchSize.coerceIn(1, 200)
                }
                val selected = filteredCandidates.shuffled(Random(randomSeed)).take(limit)
                if (selected.isEmpty()) {
                    _state.value = KanaPracticeUiState.Empty(
                        title = "No kana available",
                        message = "No matching kana characters were found for this filter.",
                    )
                    return@launch
                }
                queue = selected.toMutableList()
                currentIndex = 0
                answeredCount = 0
                correctCount = 0
                retriedChars = emptySet()

                _state.value = KanaPracticeUiState.Active(
                    card = prepareCard(0, queue[0]),
                    index = 0,
                    total = queue.size,
                    mode = mode,
                    scriptFilter = scriptFilter,
                    autoPlayAudio = prefs.autoPlayAudio,
                )
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _state.value = KanaPracticeUiState.Error(error.message ?: "Could not load kana practice.")
            }
        }
    }

    fun selectOption(option: String?) {
        val current = _state.value as? KanaPracticeUiState.Active ?: return
        if (current.mode != KanaPracticeMode.QUIZ || current.card.selectedAnswer != null) return
        val isCorrect = option != null && option == current.card.correctAnswer
        _state.value = current.copy(
            card = current.card.copy(
                selectedAnswer = option.orEmpty(),
                didNotKnow = option.isNullOrBlank(),
                wasCorrect = isCorrect,
            ),
        )
    }

    fun advanceQuiz() {
        val current = _state.value as? KanaPracticeUiState.Active ?: return
        if (current.mode != KanaPracticeMode.QUIZ || current.card.selectedAnswer == null) return
        scope.launch {
            val prefs = store.preferences.first()
            if (!current.card.wasCorrect && prefs.repeatWrongAnswers && current.card.kana.character !in retriedChars) {
                queue += current.card.kana
                retriedChars = retriedChars + current.card.kana.character
            }
            answeredCount += 1
            if (current.card.wasCorrect) correctCount += 1
            advanceInternal(prefs.autoPlayAudio)
        }
    }

    fun revealFlashcard() {
        val current = _state.value as? KanaPracticeUiState.Active ?: return
        if (current.mode != KanaPracticeMode.FLASHCARDS || current.card.revealed) return
        _state.value = current.copy(card = current.card.copy(revealed = true))
    }

    fun completeFlashcard(confident: Boolean) {
        val current = _state.value as? KanaPracticeUiState.Active ?: return
        if (current.mode != KanaPracticeMode.FLASHCARDS) return
        scope.launch {
            val prefs = store.preferences.first()
            if (!confident && prefs.repeatWrongAnswers && current.card.kana.character !in retriedChars) {
                queue += current.card.kana
                retriedChars = retriedChars + current.card.kana.character
            }
            answeredCount += 1
            if (confident) correctCount += 1
            advanceInternal(prefs.autoPlayAudio)
        }
    }

    fun completeWritingCard(confident: Boolean) {
        val current = _state.value as? KanaPracticeUiState.Active ?: return
        if (current.mode != KanaPracticeMode.WRITING) return
        scope.launch {
            val prefs = store.preferences.first()
            answeredCount += 1
            if (confident) correctCount += 1
            advanceInternal(prefs.autoPlayAudio)
        }
    }

    private suspend fun advanceInternal(autoPlayAudio: Boolean) {
        val nextIndex = currentIndex + 1
        if (nextIndex >= queue.size) {
            finishIfAnswered()
            _state.value = KanaPracticeUiState.Complete(
                title = "${mode.displayLabel()} complete.",
                message = "$correctCount of $answeredCount practiced.",
                mode = mode,
                answeredCount = answeredCount,
                correctCount = correctCount,
            )
        } else {
            currentIndex = nextIndex
            _state.value = KanaPracticeUiState.Active(
                card = prepareCard(nextIndex, queue[nextIndex]),
                index = nextIndex,
                total = queue.size,
                mode = mode,
                scriptFilter = scriptFilter,
                autoPlayAudio = autoPlayAudio,
            )
        }
    }

    suspend fun finishIfAnswered() {
        finishMutex.withLock {
            if (!sessionSaved && answeredCount > 0) {
                sessionSaved = true
                withContext(NonCancellable) {
                    val finishedAt = clock.millis()
                    val sessionMode = when (mode) {
                        KanaPracticeMode.FLASHCARDS -> SessionMode.CARDS
                        KanaPracticeMode.QUIZ -> SessionMode.QUIZ
                        KanaPracticeMode.WRITING -> SessionMode.WRITING
                    }
                    store.finishSession(
                        SessionRecord(
                            id = sessionId,
                            mode = sessionMode,
                            startedAt = startedAt,
                            finishedAt = finishedAt,
                            total = answeredCount,
                            correct = correctCount,
                        ),
                    )
                    onSessionSaved((finishedAt - startedAt).coerceAtLeast(1_000L))
                }
            }
        }
    }

    fun finishAndExit(onDone: () -> Unit) {
        if (exitTriggered) return
        exitTriggered = true
        scope.launch {
            try {
                finishIfAnswered()
            } finally {
                onDone()
            }
        }
    }

    fun saveProgressOnDestroy() {
        if (!sessionSaved && answeredCount > 0) {
            saveScope.launch { finishIfAnswered() }
        }
    }

    private fun prepareCard(index: Int, kana: KanaSummary): KanaPracticeCardState {
        val counterpart = counterpartsByKey[kana.reading to kana.katakana]
        if (mode == KanaPracticeMode.WRITING || mode == KanaPracticeMode.FLASHCARDS) {
            return KanaPracticeCardState(kana = kana, counterpart = counterpart)
        }
        val random = Random(randomSeed + index * 37L)
        val distractors = pool.asSequence()
            .filter { it.character != kana.character && it.reading != kana.reading }
            .map { it.reading }
            .distinct()
            .toList()
            .shuffled(random)
            .take(3)
        val options = (distractors + kana.reading).distinct().shuffled(random)
        return KanaPracticeCardState(
            kana = kana,
            counterpart = counterpart,
            options = options,
            correctAnswer = kana.reading,
        )
    }
}

class KanaPracticeViewModel(
    scriptFilter: KanaScriptFilter,
    mode: KanaPracticeMode,
    includeDakuten: Boolean,
    batchSize: Int = 71,
    selectedCharacters: Set<String> = emptySet(),
    catalog: ReferenceCatalog,
    store: StudyStore,
    clock: Clock,
    applicationScope: CoroutineScope,
    onSessionSaved: (Long) -> Unit = {},
) : ViewModel() {
    private val controller = KanaPracticeController(
        scriptFilter = scriptFilter,
        mode = mode,
        includeDakuten = includeDakuten,
        batchSize = batchSize,
        selectedCharacters = selectedCharacters,
        catalog = catalog,
        store = store,
        clock = clock,
        scope = viewModelScope,
        saveScope = applicationScope,
        onSessionSaved = onSessionSaved,
    )

    val uiState: StateFlow<KanaPracticeUiState> = controller.state

    private val _exitCompleted = MutableStateFlow(false)
    val exitCompleted: StateFlow<Boolean> = _exitCompleted.asStateFlow()

    fun selectOption(option: String?) = controller.selectOption(option)
    fun advanceQuiz() = controller.advanceQuiz()
    fun revealFlashcard() = controller.revealFlashcard()
    fun completeFlashcard(confident: Boolean) = controller.completeFlashcard(confident)
    fun completeWritingCard(confident: Boolean) = controller.completeWritingCard(confident)
    fun requestExit() = controller.finishAndExit { _exitCompleted.value = true }
    fun onExitHandled() {
        _exitCompleted.value = false
    }
    fun retry() = controller.retry()

    override fun onCleared() {
        controller.saveProgressOnDestroy()
        super.onCleared()
    }
}

@Composable
fun KanaPracticeScreen(
    viewModel: KanaPracticeViewModel,
    registerExitHandler: ((() -> Unit)?) -> Unit,
    onExit: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val exitCompleted by viewModel.exitCompleted.collectAsStateWithLifecycle()
    val exitAction = remember(viewModel) { { viewModel.requestExit() } }

    LaunchedEffect(exitCompleted) {
        if (exitCompleted) {
            viewModel.onExitHandled()
            onExit()
        }
    }

    BackHandler(onBack = exitAction)
    DisposableEffect(registerExitHandler, exitAction) {
        registerExitHandler(exitAction)
        onDispose { registerExitHandler(null) }
    }

    when (val current = state) {
        KanaPracticeUiState.Loading -> {
            Column(
                Modifier.fillMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator()
                Spacer(Modifier.height(12.dp))
                Text("Preparing kana practice…", style = MaterialTheme.typography.titleMedium)
            }
        }
        is KanaPracticeUiState.Error -> {
            KanaOutcomeShell(
                icon = Icons.Outlined.ErrorOutline,
                accent = MaterialTheme.colorScheme.error,
                title = "Could not start kana practice",
                message = current.message,
                actions = {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onExit,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) { Text("Back") }
                        Button(
                            onClick = viewModel::retry,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) { Text("Retry") }
                    }
                },
            )
        }
        is KanaPracticeUiState.Empty -> {
            KanaOutcomeShell(
                icon = Icons.Outlined.School,
                accent = MaterialTheme.colorScheme.secondary,
                title = current.title,
                message = current.message,
                actions = {
                    Button(
                        onClick = onExit,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    ) { Text("Back to kana charts") }
                },
            )
        }
        is KanaPracticeUiState.Complete -> {
            val accuracy = if (current.answeredCount > 0) {
                ((current.correctCount.toFloat() / current.answeredCount) * 100f).roundToInt()
            } else {
                0
            }
            KanaOutcomeShell(
                icon = Icons.Outlined.CheckCircle,
                accent = MaterialTheme.colorScheme.secondary,
                title = current.title,
                message = current.message,
                extraContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MetricTile(
                            label = "Practiced",
                            value = current.answeredCount.toString(),
                            accent = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        MetricTile(
                            label = "Accuracy",
                            value = "$accuracy%",
                            accent = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                },
                actions = {
                    Button(
                        onClick = onExit,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    ) { Text("Back to kana charts") }
                },
            )
        }
        is KanaPracticeUiState.Active -> {
            ActiveKanaPracticeContent(
                state = current,
                onSelectOption = viewModel::selectOption,
                onAdvanceQuiz = viewModel::advanceQuiz,
                onRevealFlashcard = viewModel::revealFlashcard,
                onCompleteFlashcard = viewModel::completeFlashcard,
                onCompleteWriting = viewModel::completeWritingCard,
            )
        }
    }
}

@Composable
private fun ActiveKanaPracticeContent(
    state: KanaPracticeUiState.Active,
    onSelectOption: (String?) -> Unit,
    onAdvanceQuiz: () -> Unit,
    onRevealFlashcard: () -> Unit,
    onCompleteFlashcard: (Boolean) -> Unit,
    onCompleteWriting: (Boolean) -> Unit,
) {
    val card = state.card
    val speech = LocalSpeechSpeaker.current
    val speechReady by speech.isReady.collectAsStateWithLifecycle()
    val haptics = rememberKanjiHaptics()
    val reduceMotion = rememberReduceMotion()
    val themeColors = KanjiForgeTheme.colors
    val scriptLabel = when (state.scriptFilter) {
        KanaScriptFilter.ALL -> "Hiragana & Katakana"
        KanaScriptFilter.HIRAGANA -> "Hiragana"
        KanaScriptFilter.KATAKANA -> "Katakana"
    }

    LaunchedEffect(state.index, card.kana.character, card.selectedAnswer, card.revealed, state.autoPlayAudio, speechReady) {
        val shouldSpeak = when (state.mode) {
            KanaPracticeMode.QUIZ -> card.selectedAnswer != null
            KanaPracticeMode.FLASHCARDS -> card.revealed
            KanaPracticeMode.WRITING -> false
        }
        if (shouldSpeak && state.autoPlayAudio && speechReady) {
            speech.speak(card.kana.character)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${state.mode.displayLabel()} · $scriptLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "${state.index + 1} / ${state.total}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ForgeProgressBar(
                progress = ((state.index + 1f) / state.total.coerceAtLeast(1)).coerceIn(0f, 1f),
                height = 3.dp,
            )
        }

        AnimatedContent(
            targetState = state.index to card.kana.character,
            transitionSpec = {
                if (reduceMotion) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    (fadeIn(tween(180)) + slideInHorizontally(tween(180)) { it / 16 }) togetherWith fadeOut(tween(130))
                }
            },
            modifier = Modifier.weight(1f).widthIn(max = 680.dp).fillMaxWidth(),
            label = "kana-practice-card",
        ) { targetPair ->
            val snapshotHolder = remember { mutableStateOf(state) }
            if (targetPair == (state.index to card.kana.character)) {
                snapshotHolder.value = state
            }
            val shown = snapshotHolder.value
            when (shown.mode) {
                KanaPracticeMode.QUIZ -> KanaQuizBody(
                    card = shown.card,
                    reduceMotion = reduceMotion,
                    onSelectOption = { option ->
                        haptics(if (option == shown.card.correctAnswer) KanjiHaptic.CONFIRM else KanjiHaptic.REJECT)
                        onSelectOption(option)
                    },
                )
                KanaPracticeMode.FLASHCARDS -> KanaFlashcardBody(
                    card = shown.card,
                    reduceMotion = reduceMotion,
                )
                KanaPracticeMode.WRITING -> KanaWritingBody(
                    cardIndex = shown.index,
                    kana = shown.card.kana,
                )
            }
        }

        Surface(
            color = themeColors.dockContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                HorizontalDivider(thickness = 0.75.dp, color = themeColors.dockBorder)
                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    when (state.mode) {
                        KanaPracticeMode.QUIZ -> {
                            if (card.selectedAnswer == null) {
                                OutlinedButton(
                                    onClick = {
                                        haptics(KanjiHaptic.TAP)
                                        onSelectOption(null)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                ) {
                                    Text("I don't know", style = MaterialTheme.typography.labelLarge)
                                }
                            } else {
                                val verdictIcon = when {
                                    card.wasCorrect -> Icons.Outlined.CheckCircle
                                    card.didNotKnow -> Icons.Outlined.Info
                                    else -> Icons.Outlined.Cancel
                                }
                                val verdictColor = when {
                                    card.wasCorrect -> themeColors.onSuccessContainer
                                    card.didNotKnow -> MaterialTheme.colorScheme.onSurfaceVariant
                                    else -> MaterialTheme.colorScheme.onErrorContainer
                                }
                                val bannerColor = when {
                                    card.wasCorrect -> themeColors.successContainer
                                    card.didNotKnow -> MaterialTheme.colorScheme.surfaceVariant
                                    else -> MaterialTheme.colorScheme.errorContainer
                                }
                                Surface(
                                    color = bannerColor,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(verdictIcon, contentDescription = null, tint = verdictColor)
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                when {
                                                    card.wasCorrect -> "Correct"
                                                    card.didNotKnow -> "Keep this one in mind"
                                                    else -> "Not quite"
                                                },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = verdictColor,
                                            )
                                            Text(
                                                "${card.kana.character} = ${card.correctAnswer}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = verdictColor,
                                            )
                                        }
                                    }
                                }
                                Button(
                                    onClick = {
                                        haptics(KanjiHaptic.TAP)
                                        onAdvanceQuiz()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                                ) {
                                    Text(if (state.index + 1 >= state.total) "Finish" else "Next")
                                }
                            }
                        }
                        KanaPracticeMode.FLASHCARDS -> {
                            if (!card.revealed) {
                                Button(
                                    onClick = {
                                        haptics(KanjiHaptic.TAP)
                                        onRevealFlashcard()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                                ) {
                                    Text("REVEAL ANSWER")
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            haptics(KanjiHaptic.TAP)
                                            onCompleteFlashcard(false)
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                                    ) { Text("Needs practice") }
                                    Button(
                                        onClick = {
                                            haptics(KanjiHaptic.CONFIRM)
                                            onCompleteFlashcard(true)
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                                    ) {
                                        Text(if (state.index + 1 >= state.total) "Got it · Finish" else "Got it · Next")
                                    }
                                }
                            }
                        }
                        KanaPracticeMode.WRITING -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        haptics(KanjiHaptic.TAP)
                                        onCompleteWriting(false)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                                ) { Text("Needs practice") }
                                Button(
                                    onClick = {
                                        haptics(KanjiHaptic.CONFIRM)
                                        onCompleteWriting(true)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                                ) {
                                    Text(if (state.index + 1 >= state.total) "Got it · Finish" else "Got it · Next")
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
private fun KanaFlashcardBody(
    card: KanaPracticeCardState,
    reduceMotion: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ForgeCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MetaPill(if (card.kana.katakana) "Katakana" else "Hiragana")
                    if (card.kana.diacritic) {
                        MetaPill("Dakuten")
                    }
                }
                Text(
                    text = card.kana.character,
                    fontFamily = FontFamily.Serif,
                    fontSize = 96.sp,
                    lineHeight = 108.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    JapaneseSpeechButton(card.kana.character, contentDescription = "Play kana")
                }

                AnimatedVisibility(
                    visible = card.revealed,
                    enter = if (reduceMotion) EnterTransition.None else fadeIn(tween(180)) + expandVertically(tween(200)),
                    exit = ExitTransition.None,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = card.kana.reading,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (!card.counterpart.isNullOrBlank()) {
                            Text(
                                text = "${if (card.kana.katakana) "Hiragana" else "Katakana"}: ${card.counterpart}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                        if (card.kana.example.isNotBlank()) {
                            Text(
                                text = "Example: ${card.kana.example}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                        }
                        if (card.kana.origin.isNotBlank()) {
                            Text(
                                text = "Origin: ${card.kana.origin}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KanaQuizBody(
    card: KanaPracticeCardState,
    reduceMotion: Boolean,
    onSelectOption: (String) -> Unit,
) {
    val themeColors = KanjiForgeTheme.colors
    val scrollState = rememberScrollState()
    val answered = card.selectedAnswer != null
    val optionLabels = listOf("A", "B", "C", "D")

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(scrollState).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ForgeCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                MetaPill(if (card.kana.katakana) "Katakana" else "Hiragana")
                Text(
                    "How is this kana read?",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = card.kana.character,
                    fontFamily = FontFamily.Serif,
                    fontSize = 84.sp,
                    lineHeight = 96.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                AnimatedVisibility(
                    visible = answered,
                    enter = if (reduceMotion) EnterTransition.None else fadeIn(tween(180)) + expandVertically(tween(200)),
                    exit = ExitTransition.None,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            if (card.kana.example.isNotBlank()) {
                                Text(
                                    "Example: ${card.kana.example}",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            if (card.kana.origin.isNotBlank()) {
                                Text(
                                    "Origin: ${card.kana.origin}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                            JapaneseSpeechButton(card.kana.character, contentDescription = "Play kana")
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            card.options.forEachIndexed { index, option ->
                val correctOption = answered && option == card.correctAnswer
                val wrongChoice = card.selectedAnswer == option && option != card.correctAnswer
                val optionColor = when {
                    !answered -> MaterialTheme.colorScheme.surface
                    correctOption -> themeColors.successContainer
                    wrongChoice -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                }
                val contentColor = when {
                    correctOption -> themeColors.onSuccessContainer
                    wrongChoice -> MaterialTheme.colorScheme.onErrorContainer
                    else -> MaterialTheme.colorScheme.onSurface
                }

                ForgeCard(
                    onClick = { onSelectOption(option) },
                    enabled = !answered,
                    containerColor = optionColor,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(contentColor.copy(alpha = 0.10f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = optionLabels.getOrElse(index) { "${index + 1}" },
                                style = MaterialTheme.typography.labelMedium,
                                color = contentColor,
                            )
                        }
                        Text(option, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = contentColor)
                    }
                }
            }
        }
    }
}

@Composable
private fun KanaWritingBody(
    cardIndex: Int,
    kana: KanaSummary,
) {
    val strokes = kana.strokePaths
    val expectedSamples = remember(kana.character, strokes) {
        strokes.map { SvgPathSampler.samplePath(it) }
    }
    val haptics = rememberKanjiHaptics()
    var isDrawing by remember { mutableStateOf(false) }
    var drawnPaths by remember(cardIndex, kana.character) { mutableStateOf<List<List<Offset>>>(emptyList()) }
    var matchedCount by remember(cardIndex, kana.character) { mutableStateOf(0) }
    var hintIndex by remember(cardIndex, kana.character) { mutableStateOf<Int?>(null) }
    var feedback by remember(cardIndex, kana.character) { mutableStateOf<String?>(null) }
    val playbackController = rememberStrokePlaybackController(
        resetKey = cardIndex to kana.character,
        totalStrokes = strokes.size,
        initialShowGuide = true,
    )
    val playback = playbackController.state

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState(), enabled = !isDrawing)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ForgeCard {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        MetaPill(if (kana.katakana) "Katakana" else "Hiragana")
                        if (strokes.isNotEmpty()) {
                            Text(
                                "$matchedCount / ${strokes.size} strokes",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Text(
                        "Write \"${kana.reading}\"",
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (!feedback.isNullOrBlank()) {
                        Text(
                            feedback.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (hintIndex != null) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                        )
                    } else if (kana.example.isNotBlank()) {
                        Text(
                            "Example: ${kana.example}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    JapaneseSpeechButton(kana.character, contentDescription = "Play kana")
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 290.dp)
                .aspectRatio(1f)
                .align(Alignment.CenterHorizontally),
        ) {
            val activeVisible = if (playback.isPlaying) {
                playback.visibleCount
            } else {
                maxOf(matchedCount, if (!playback.showGuide) playback.visibleCount else 0)
            }
            StrokePathCanvas(
                paths = strokes,
                modifier = Modifier.matchParentSize(),
                showGuide = playback.showGuide && !playback.isPlaying,
                activeCount = activeVisible,
                drawBackground = true,
                hintStrokeIndex = hintIndex,
            )
            KanjiDrawingPad(
                paths = drawnPaths,
                onPathsChange = { updated ->
                    if (playback.isPlaying || updated.size <= drawnPaths.size || matchedCount >= expectedSamples.size) {
                        drawnPaths = updated
                        return@KanjiDrawingPad
                    }
                    val stroke = updated.last().map { StrokePoint(it.x, it.y) }
                    val res = StrokeMatcher.evaluateStroke(stroke, expectedSamples[matchedCount])
                    when (res.feedback) {
                        StrokeMatchFeedback.MATCHED -> {
                            haptics(KanjiHaptic.CONFIRM)
                            matchedCount += 1
                            hintIndex = null
                            feedback = if (matchedCount >= strokes.size) {
                                "All ${strokes.size} strokes matched!"
                            } else {
                                "Stroke $matchedCount matched"
                            }
                            drawnPaths = emptyList()
                        }
                        StrokeMatchFeedback.WRONG_DIRECTION -> {
                            haptics(KanjiHaptic.REJECT)
                            hintIndex = matchedCount
                            feedback = "Try stroke ${matchedCount + 1} in the opposite direction"
                            drawnPaths = emptyList()
                        }
                        StrokeMatchFeedback.MISMATCH -> {
                            haptics(KanjiHaptic.REJECT)
                            hintIndex = matchedCount
                            feedback = "Check stroke ${matchedCount + 1} — follow the guide"
                            drawnPaths = emptyList()
                        }
                    }
                },
                onDrawingChanged = { isDrawing = it },
                modifier = Modifier.matchParentSize(),
                drawBackground = false,
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    haptics(KanjiHaptic.TICK)
                    if (matchedCount > 0) {
                        matchedCount -= 1
                        feedback = null
                    }
                },
                enabled = matchedCount > 0,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Undo")
            }
            OutlinedButton(
                onClick = {
                    haptics(KanjiHaptic.TAP)
                    drawnPaths = emptyList()
                    matchedCount = 0
                    hintIndex = null
                    feedback = null
                },
                enabled = drawnPaths.isNotEmpty() || matchedCount > 0 || hintIndex != null,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.Clear, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Clear")
            }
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

@Composable
private fun KanaOutcomeShell(
    icon: ImageVector,
    accent: Color,
    title: String,
    message: String,
    extraContent: @Composable () -> Unit = {},
    actions: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        ForgeCard(modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
                }
                Text(
                    title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                extraContent()
                actions()
            }
        }
    }
}
