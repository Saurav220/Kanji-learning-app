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
import com.kanjiforge.app.data.reference.model.RadicalSummary
import com.kanjiforge.app.domain.SessionMode
import com.kanjiforge.app.domain.SessionRecord
import com.kanjiforge.app.domain.StrokeMatchFeedback
import com.kanjiforge.app.domain.StrokeMatcher
import com.kanjiforge.app.domain.StrokePoint
import com.kanjiforge.app.domain.StudyStore
import com.kanjiforge.app.domain.SvgPathSampler
import com.kanjiforge.app.ui.components.ForgeCard
import com.kanjiforge.app.ui.components.ForgeProgressBar
import com.kanjiforge.app.ui.components.KanjiDrawingPad
import com.kanjiforge.app.ui.components.KanjiHaptic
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

data class RadicalStrokeGroup(
    val strokeCount: Int,
    val label: String,
    val radicals: List<RadicalSummary>,
)

fun groupRadicalsByStrokeCount(radicals: List<RadicalSummary>): List<RadicalStrokeGroup> {
    if (radicals.isEmpty()) return emptyList()
    val sorted = radicals.sortedWith(
        compareBy<RadicalSummary>(
            { it.strokeCount ?: Int.MAX_VALUE },
            { it.sequence ?: Int.MAX_VALUE },
            { it.code },
        ),
    )
    return sorted
        .groupBy { it.strokeCount ?: Int.MAX_VALUE }
        .entries
        .map { (count, items) ->
            val label = when {
                count == Int.MAX_VALUE -> "Other"
                count == 1 -> "1 stroke"
                else -> "$count strokes"
            }
            RadicalStrokeGroup(strokeCount = count, label = label, radicals = items)
        }
}

enum class RadicalPracticeMode {
    FLASHCARDS,
    QUIZ,
    WRITING;

    fun displayLabel(): String = when (this) {
        FLASHCARDS -> "Radical flashcards"
        QUIZ -> "Radical quiz"
        WRITING -> "Write radicals"
    }
}

data class RadicalPracticeCardState(
    val radical: RadicalSummary,
    val revealed: Boolean = false,
    val options: List<String> = emptyList(),
    val correctAnswer: String = "",
    val selectedAnswer: String? = null,
    val didNotKnow: Boolean = false,
    val wasCorrect: Boolean = false,
)

sealed interface RadicalPracticeUiState {
    data object Loading : RadicalPracticeUiState
    data class Active(
        val card: RadicalPracticeCardState,
        val index: Int,
        val total: Int,
        val mode: RadicalPracticeMode,
    ) : RadicalPracticeUiState

    data class Empty(val title: String, val message: String) : RadicalPracticeUiState
    data class Complete(
        val title: String,
        val message: String,
        val mode: RadicalPracticeMode,
        val answeredCount: Int,
        val correctCount: Int,
    ) : RadicalPracticeUiState

    data class Error(val message: String) : RadicalPracticeUiState
}

class RadicalPracticeController(
    private val mode: RadicalPracticeMode,
    private val selectedCodes: Set<Int> = emptySet(),
    private val catalog: ReferenceCatalog,
    private val store: StudyStore,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val randomSeed: Long = clock.millis(),
    private val scope: CoroutineScope,
    private val saveScope: CoroutineScope = scope,
    private val onSessionSaved: (Long) -> Unit = {},
) {
    private val _state = MutableStateFlow<RadicalPracticeUiState>(RadicalPracticeUiState.Loading)
    val state: StateFlow<RadicalPracticeUiState> = _state.asStateFlow()

    private val sessionId = UUID.randomUUID().toString()
    private val startedAt = clock.millis()
    private val finishMutex = Mutex()

    private var distractorPool: List<RadicalSummary> = emptyList()
    private var queue: MutableList<RadicalSummary> = mutableListOf()
    private var currentIndex = 0
    private var answeredCount = 0
    private var correctCount = 0
    private var retriedCodes = emptySet<Int>()
    private var sessionSaved = false
    private var exitTriggered = false

    init {
        load()
    }

    fun retry() = load()

    private fun answerLabelFor(radical: RadicalSummary): String = when {
        radical.meaning.isNotBlank() -> radical.meaning
        radical.reading.isNotBlank() -> radical.reading
        radical.sequence != null -> "Radical No. ${radical.sequence}"
        else -> "Radical ${radical.character}"
    }

    private fun load() {
        _state.value = RadicalPracticeUiState.Loading
        scope.launch {
            try {
                val all = catalog.listAllRadicals()
                    .filter { it.character.isNotBlank() }
                distractorPool = all.filter { it.meaning.isNotBlank() || it.reading.isNotBlank() }
                val candidates = all.filter { item ->
                    val matchesSelection = selectedCodes.isEmpty() || item.code in selectedCodes
                    val matchesMode = when (mode) {
                        RadicalPracticeMode.FLASHCARDS -> selectedCodes.isNotEmpty() || item.meaning.isNotBlank() || item.reading.isNotBlank()
                        RadicalPracticeMode.QUIZ -> if (selectedCodes.isNotEmpty()) {
                            item.meaning.isNotBlank() || item.reading.isNotBlank()
                        } else {
                            item.meaning.isNotBlank()
                        }
                        RadicalPracticeMode.WRITING -> item.strokePaths.isNotEmpty() &&
                            (selectedCodes.isNotEmpty() || item.meaning.isNotBlank() || item.reading.isNotBlank())
                    }
                    matchesSelection && matchesMode
                }
                val ordered = candidates.shuffled(Random(randomSeed))
                if (ordered.isEmpty()) {
                    _state.value = RadicalPracticeUiState.Empty(
                        title = "No radicals available",
                        message = "No matching radicals were found for this study mode.",
                    )
                    return@launch
                }
                queue = ordered.toMutableList()
                currentIndex = 0
                answeredCount = 0
                correctCount = 0
                retriedCodes = emptySet()

                _state.value = RadicalPracticeUiState.Active(
                    card = prepareCard(0, queue[0]),
                    index = 0,
                    total = queue.size,
                    mode = mode,
                )
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _state.value = RadicalPracticeUiState.Error(error.message ?: "Could not load radical practice.")
            }
        }
    }

    fun selectOption(option: String?) {
        val current = _state.value as? RadicalPracticeUiState.Active ?: return
        if (current.mode != RadicalPracticeMode.QUIZ || current.card.selectedAnswer != null) return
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
        val current = _state.value as? RadicalPracticeUiState.Active ?: return
        if (current.mode != RadicalPracticeMode.QUIZ || current.card.selectedAnswer == null) return
        scope.launch {
            val prefs = store.preferences.first()
            if (!current.card.wasCorrect && prefs.repeatWrongAnswers && current.card.radical.code !in retriedCodes) {
                queue += current.card.radical
                retriedCodes = retriedCodes + current.card.radical.code
            }
            answeredCount += 1
            if (current.card.wasCorrect) correctCount += 1
            advanceInternal()
        }
    }

    fun revealFlashcard() {
        val current = _state.value as? RadicalPracticeUiState.Active ?: return
        if (current.mode != RadicalPracticeMode.FLASHCARDS || current.card.revealed) return
        _state.value = current.copy(card = current.card.copy(revealed = true))
    }

    fun completeFlashcard(confident: Boolean) {
        val current = _state.value as? RadicalPracticeUiState.Active ?: return
        if (current.mode != RadicalPracticeMode.FLASHCARDS) return
        scope.launch {
            val prefs = store.preferences.first()
            if (!confident && prefs.repeatWrongAnswers && current.card.radical.code !in retriedCodes) {
                queue += current.card.radical
                retriedCodes = retriedCodes + current.card.radical.code
            }
            answeredCount += 1
            if (confident) correctCount += 1
            advanceInternal()
        }
    }

    fun completeWritingCard(confident: Boolean) {
        val current = _state.value as? RadicalPracticeUiState.Active ?: return
        if (current.mode != RadicalPracticeMode.WRITING) return
        scope.launch {
            answeredCount += 1
            if (confident) correctCount += 1
            advanceInternal()
        }
    }

    private suspend fun advanceInternal() {
        val nextIndex = currentIndex + 1
        if (nextIndex >= queue.size) {
            finishIfAnswered()
            _state.value = RadicalPracticeUiState.Complete(
                title = "${mode.displayLabel()} complete.",
                message = "$correctCount of $answeredCount practiced.",
                mode = mode,
                answeredCount = answeredCount,
                correctCount = correctCount,
            )
        } else {
            currentIndex = nextIndex
            _state.value = RadicalPracticeUiState.Active(
                card = prepareCard(nextIndex, queue[nextIndex]),
                index = nextIndex,
                total = queue.size,
                mode = mode,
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
                        RadicalPracticeMode.FLASHCARDS -> SessionMode.CARDS
                        RadicalPracticeMode.QUIZ -> SessionMode.QUIZ
                        RadicalPracticeMode.WRITING -> SessionMode.WRITING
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

    private fun prepareCard(index: Int, radical: RadicalSummary): RadicalPracticeCardState {
        if (mode != RadicalPracticeMode.QUIZ) {
            return RadicalPracticeCardState(radical = radical)
        }
        val correct = answerLabelFor(radical)
        val random = Random(randomSeed + index * 37L)
        val distractors = distractorPool.asSequence()
            .filter { it.code != radical.code }
            .map(::answerLabelFor)
            .filter { it.isNotBlank() && it != correct }
            .distinct()
            .toList()
            .shuffled(random)
            .take(3)
        val options = (distractors + correct).distinct().shuffled(random)
        return RadicalPracticeCardState(
            radical = radical,
            options = options,
            correctAnswer = correct,
        )
    }
}

class RadicalPracticeViewModel(
    mode: RadicalPracticeMode,
    selectedCodes: Set<Int>,
    catalog: ReferenceCatalog,
    store: StudyStore,
    clock: Clock,
    applicationScope: CoroutineScope,
    onSessionSaved: (Long) -> Unit = {},
) : ViewModel() {
    private val controller = RadicalPracticeController(
        mode = mode,
        selectedCodes = selectedCodes,
        catalog = catalog,
        store = store,
        clock = clock,
        scope = viewModelScope,
        saveScope = applicationScope,
        onSessionSaved = onSessionSaved,
    )

    val uiState: StateFlow<RadicalPracticeUiState> = controller.state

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
fun RadicalPracticeScreen(
    viewModel: RadicalPracticeViewModel,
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
        RadicalPracticeUiState.Loading -> {
            Column(
                Modifier.fillMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator()
                Spacer(Modifier.height(12.dp))
                Text("Preparing radical practice…", style = MaterialTheme.typography.titleMedium)
            }
        }
        is RadicalPracticeUiState.Error -> {
            RadicalOutcomeShell(
                icon = Icons.Outlined.ErrorOutline,
                accent = MaterialTheme.colorScheme.error,
                title = "Could not start radical practice",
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
        is RadicalPracticeUiState.Empty -> {
            RadicalOutcomeShell(
                icon = Icons.Outlined.School,
                accent = MaterialTheme.colorScheme.secondary,
                title = current.title,
                message = current.message,
                actions = {
                    Button(
                        onClick = onExit,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    ) { Text("Back to radicals") }
                },
            )
        }
        is RadicalPracticeUiState.Complete -> {
            val accuracy = if (current.answeredCount > 0) {
                ((current.correctCount.toFloat() / current.answeredCount) * 100f).roundToInt()
            } else {
                0
            }
            RadicalOutcomeShell(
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
                    ) { Text("Back to radicals") }
                },
            )
        }
        is RadicalPracticeUiState.Active -> {
            ActiveRadicalPracticeContent(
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
private fun ActiveRadicalPracticeContent(
    state: RadicalPracticeUiState.Active,
    onSelectOption: (String?) -> Unit,
    onAdvanceQuiz: () -> Unit,
    onRevealFlashcard: () -> Unit,
    onCompleteFlashcard: (Boolean) -> Unit,
    onCompleteWriting: (Boolean) -> Unit,
) {
    val card = state.card
    val haptics = rememberKanjiHaptics()
    val reduceMotion = rememberReduceMotion()
    val themeColors = KanjiForgeTheme.colors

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
                    text = state.mode.displayLabel(),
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
            targetState = state.index to card.radical.code,
            transitionSpec = {
                if (reduceMotion) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    (fadeIn(tween(180)) + slideInHorizontally(tween(180)) { it / 16 }) togetherWith fadeOut(tween(130))
                }
            },
            modifier = Modifier.weight(1f).widthIn(max = 680.dp).fillMaxWidth(),
            label = "radical-practice-card",
        ) { targetPair ->
            val snapshotHolder = remember { mutableStateOf(state) }
            if (targetPair == (state.index to card.radical.code)) {
                snapshotHolder.value = state
            }
            val shown = snapshotHolder.value
            when (shown.mode) {
                RadicalPracticeMode.QUIZ -> RadicalQuizBody(
                    card = shown.card,
                    reduceMotion = reduceMotion,
                    onSelectOption = { option ->
                        haptics(if (option == shown.card.correctAnswer) KanjiHaptic.CONFIRM else KanjiHaptic.REJECT)
                        onSelectOption(option)
                    },
                )
                RadicalPracticeMode.FLASHCARDS -> RadicalFlashcardBody(
                    card = shown.card,
                    reduceMotion = reduceMotion,
                )
                RadicalPracticeMode.WRITING -> RadicalWritingBody(
                    cardIndex = shown.index,
                    radical = shown.card.radical,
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
                        RadicalPracticeMode.QUIZ -> {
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
                                                "${card.radical.character} — ${card.correctAnswer}",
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
                        RadicalPracticeMode.FLASHCARDS -> {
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
                        RadicalPracticeMode.WRITING -> {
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
private fun RadicalFlashcardBody(
    card: RadicalPracticeCardState,
    reduceMotion: Boolean,
) {
    val radical = card.radical
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ForgeCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    radical.strokeCount?.let { count ->
                        MetaPill(if (count == 1) "1 stroke" else "$count strokes")
                    }
                    radical.sequence?.let { seq ->
                        MetaPill("No. $seq")
                    }
                }
                Text(
                    text = radical.character,
                    fontFamily = FontFamily.Serif,
                    fontSize = 88.sp,
                    lineHeight = 98.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                AnimatedVisibility(
                    visible = card.revealed,
                    enter = if (reduceMotion) EnterTransition.None else fadeIn(tween(180)) + expandVertically(tween(200)),
                    exit = ExitTransition.None,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        if (radical.meaning.isNotBlank()) {
                            Text(
                                text = radical.meaning,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center,
                            )
                        }
                        if (radical.reading.isNotBlank()) {
                            Text(
                                text = radical.reading,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                        if (radical.strokePaths.isNotEmpty()) {
                            val playbackController = rememberStrokePlaybackController(
                                resetKey = radical.code,
                                totalStrokes = radical.strokePaths.size,
                                initialShowGuide = true,
                            )
                            val playback = playbackController.state
                            val activeVisible = if (playback.isPlaying || playback.visibleCount > 0) playback.visibleCount else 0

                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                StrokePathCanvas(
                                    paths = radical.strokePaths,
                                    modifier = Modifier.widthIn(max = 180.dp).fillMaxWidth().aspectRatio(1f),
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
    }
}

@Composable
private fun RadicalQuizBody(
    card: RadicalPracticeCardState,
    reduceMotion: Boolean,
    onSelectOption: (String) -> Unit,
) {
    val themeColors = KanjiForgeTheme.colors
    val answered = card.selectedAnswer != null
    val optionLabels = listOf("A", "B", "C", "D")

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ForgeCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    card.radical.strokeCount?.let { count ->
                        MetaPill(if (count == 1) "1 stroke" else "$count strokes")
                    }
                    card.radical.sequence?.let { seq ->
                        MetaPill("No. $seq")
                    }
                }
                Text(
                    "What does this radical mean?",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = card.radical.character,
                    fontFamily = FontFamily.Serif,
                    fontSize = 84.sp,
                    lineHeight = 96.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                AnimatedVisibility(
                    visible = answered && card.radical.reading.isNotBlank(),
                    enter = if (reduceMotion) EnterTransition.None else fadeIn(tween(180)) + expandVertically(tween(200)),
                    exit = ExitTransition.None,
                ) {
                    Text(
                        text = "Reading: ${card.radical.reading}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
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
private fun RadicalWritingBody(
    cardIndex: Int,
    radical: RadicalSummary,
) {
    val strokes = radical.strokePaths
    val expectedSamples = remember(radical.code, strokes) {
        strokes.map { SvgPathSampler.samplePath(it) }
    }
    val haptics = rememberKanjiHaptics()
    var isDrawing by remember { mutableStateOf(false) }
    var drawnPaths by remember(cardIndex, radical.code) { mutableStateOf<List<List<Offset>>>(emptyList()) }
    var matchedCount by remember(cardIndex, radical.code) { mutableStateOf(0) }
    var hintIndex by remember(cardIndex, radical.code) { mutableStateOf<Int?>(null) }
    var feedback by remember(cardIndex, radical.code) { mutableStateOf<String?>(null) }
    val playbackController = rememberStrokePlaybackController(
        resetKey = cardIndex to radical.code,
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
                        radical.strokeCount?.let { count ->
                            MetaPill(if (count == 1) "1 stroke" else "$count strokes")
                        }
                        if (strokes.isNotEmpty()) {
                            Text(
                                "$matchedCount / ${strokes.size} strokes",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Text(
                        text = radical.meaning.ifBlank { "Radical ${radical.character}" },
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
                    } else if (radical.reading.isNotBlank()) {
                        Text(
                            "Reading: ${radical.reading}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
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
private fun RadicalOutcomeShell(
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
