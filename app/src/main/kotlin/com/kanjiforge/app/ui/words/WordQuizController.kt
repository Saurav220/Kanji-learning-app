package com.kanjiforge.app.ui.words

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kanjiforge.app.data.reference.ReferenceCatalog
import com.kanjiforge.app.data.reference.model.WordSummary
import com.kanjiforge.app.domain.Rating
import com.kanjiforge.app.domain.ReviewRecord
import com.kanjiforge.app.domain.ReviewType
import com.kanjiforge.app.domain.SessionMode
import com.kanjiforge.app.domain.SessionRecord
import com.kanjiforge.app.domain.StudyStore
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
import kotlin.random.Random

data class WordQuizCardState(
    val word: WordSummary,
    val promptForm: String,
    val readings: List<String>,
    val romaji: String,
    val spokenReading: String,
    val options: List<String>,
    val correctAnswer: String,
    val selectedAnswer: String? = null,
    val didNotKnow: Boolean = false,
    val wasCorrect: Boolean = false,
)

sealed interface WordQuizUiState {
    data object Loading : WordQuizUiState
    data class Active(
        val card: WordQuizCardState,
        val index: Int,
        val total: Int,
        val headerSubtitle: String,
        val autoPlayAudio: Boolean,
        val isSubmitting: Boolean = false,
    ) : WordQuizUiState

    data class Empty(
        val title: String,
        val message: String,
        val backLabel: String,
    ) : WordQuizUiState

    data class Complete(
        val title: String,
        val message: String,
        val answeredCount: Int,
        val correctCount: Int,
        val backLabel: String,
    ) : WordQuizUiState

    data class Error(val message: String) : WordQuizUiState
}

class WordQuizController(
    private val level: Int,
    private val offset: Int?,
    private val batchSize: Int = 10,
    private val catalog: ReferenceCatalog,
    private val store: StudyStore,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val randomSeed: Long = clock.millis(),
    private val scope: CoroutineScope,
    private val saveScope: CoroutineScope = scope,
) {
    private val _state = MutableStateFlow<WordQuizUiState>(WordQuizUiState.Loading)
    val state: StateFlow<WordQuizUiState> = _state.asStateFlow()

    private val sessionId = UUID.randomUUID().toString()
    private val startedAt = clock.millis()
    private val finishMutex = Mutex()

    private var allLevelWords: List<WordSummary> = emptyList()
    private var queue: MutableList<WordSummary> = mutableListOf()
    private var currentIndex = 0
    private var answeredCount = 0
    private var correctCount = 0
    private var retriedWordIds = setOf<Long>()
    private var sessionSaved = false
    private var exitTriggered = false

    init {
        load()
    }

    fun retry() {
        load()
    }

    private fun load() {
        _state.value = WordQuizUiState.Loading
        scope.launch {
            try {
                val now = clock.millis()
                val prefs = store.preferences.first()
                val wordReviews = store.reviews.first().filter { it.type == ReviewType.WORD }
                val rawLevelWords = catalog.listJlptWords(level = level, offset = 0, limit = 5000)
                allLevelWords = rawLevelWords.filter { word ->
                    meaningOf(word).isNotBlank() && promptFormOf(word).isNotBlank()
                }
                val selectedQueue = buildQueue(
                    allWords = allLevelWords,
                    wordReviews = wordReviews,
                    now = now,
                )
                if (selectedQueue.isEmpty()) {
                    _state.value = WordQuizUiState.Empty(
                        title = "No words available",
                        message = "No quizzable words were found for JLPT N$level.",
                        backLabel = "Back to word sets",
                    )
                    return@launch
                }
                queue = selectedQueue.toMutableList()
                currentIndex = 0
                answeredCount = 0
                correctCount = 0
                retriedWordIds = emptySet()

                val firstCard = prepareCard(index = 0, word = queue[0])
                _state.value = WordQuizUiState.Active(
                    card = firstCard,
                    index = 0,
                    total = queue.size,
                    headerSubtitle = headerSubtitle(queue.size),
                    autoPlayAudio = prefs.autoPlayAudio,
                )
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _state.value = WordQuizUiState.Error(error.message ?: "Could not start word quiz.")
            }
        }
    }

    fun selectOption(option: String?) {
        val current = _state.value as? WordQuizUiState.Active ?: return
        val card = current.card
        if (card.selectedAnswer != null || current.isSubmitting) return
        _state.value = current.copy(isSubmitting = true)

        scope.launch {
            try {
                val isCorrect = option != null && option == card.correctAnswer
                store.recordReview(
                    type = ReviewType.WORD,
                    id = card.word.id.toString(),
                    rating = if (isCorrect) Rating.GOOD else Rating.AGAIN,
                    now = clock.millis(),
                )
                val updatedCard = card.copy(
                    selectedAnswer = option.orEmpty(),
                    didNotKnow = option.isNullOrBlank(),
                    wasCorrect = isCorrect,
                )
                _state.value = current.copy(
                    card = updatedCard,
                    isSubmitting = false,
                )
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                val latest = _state.value as? WordQuizUiState.Active
                if (latest != null) _state.value = latest.copy(isSubmitting = false)
            }
        }
    }

    fun advance() {
        val current = _state.value as? WordQuizUiState.Active ?: return
        val card = current.card
        if (card.selectedAnswer == null || current.isSubmitting) return
        _state.value = current.copy(isSubmitting = true)

        scope.launch {
            try {
                val prefs = store.preferences.first()
                if (!card.wasCorrect && prefs.repeatWrongAnswers && card.word.id !in retriedWordIds) {
                    queue.add(card.word)
                    retriedWordIds = retriedWordIds + card.word.id
                }
                answeredCount += 1
                if (card.wasCorrect) correctCount += 1

                val nextIndex = currentIndex + 1
                if (nextIndex >= queue.size) {
                    finishIfAnswered()
                    val setLabel = offset?.let { "Set ${(it / 10) + 1} · " }.orEmpty()
                    _state.value = WordQuizUiState.Complete(
                        title = "Word quiz complete.",
                        message = "${setLabel}JLPT N$level · $correctCount of $answeredCount correct.",
                        answeredCount = answeredCount,
                        correctCount = correctCount,
                        backLabel = "Back to word sets",
                    )
                } else {
                    currentIndex = nextIndex
                    val nextCard = prepareCard(index = nextIndex, word = queue[nextIndex])
                    _state.value = WordQuizUiState.Active(
                        card = nextCard,
                        index = nextIndex,
                        total = queue.size,
                        headerSubtitle = headerSubtitle(queue.size),
                        autoPlayAudio = prefs.autoPlayAudio,
                        isSubmitting = false,
                    )
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                val latest = _state.value as? WordQuizUiState.Active
                if (latest != null) _state.value = latest.copy(isSubmitting = false)
            }
        }
    }

    suspend fun finishIfAnswered() {
        finishMutex.withLock {
            if (!sessionSaved && answeredCount > 0) {
                sessionSaved = true
                withContext(NonCancellable) {
                    store.finishSession(
                        SessionRecord(
                            id = sessionId,
                            mode = SessionMode.QUIZ,
                            startedAt = startedAt,
                            finishedAt = clock.millis(),
                            total = answeredCount,
                            correct = correctCount,
                        ),
                    )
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

    private fun buildQueue(
        allWords: List<WordSummary>,
        wordReviews: List<ReviewRecord>,
        now: Long,
    ): List<WordSummary> {
        val safeBatch = batchSize.coerceIn(1, 100)
        val reviewed = wordReviews.associateBy { it.id }

        if (offset != null) {
            val slice = allWords.drop(offset.coerceAtLeast(0)).take(safeBatch)
            val unseen = slice.filter { it.id.toString() !in reviewed }
            val practiced = slice.mapNotNull { word -> reviewed[word.id.toString()]?.let { it to word } }
            val due = practiced.filter { it.first.dueAt <= now }.sortedBy { it.first.dueAt }.map { it.second }
            val actionable = (unseen + due).distinctBy { it.id }
            if (actionable.isNotEmpty()) {
                return actionable.take(safeBatch)
            }
            val older = practiced.sortedBy { it.first.lastReviewedAt }.map { it.second }
            return older.distinctBy { it.id }.take(safeBatch)
        }

        val practiced = allWords.mapNotNull { word -> reviewed[word.id.toString()]?.let { it to word } }
        val due = practiced.filter { it.first.dueAt <= now }.sortedBy { it.first.dueAt }.map { it.second }
        val unseen = allWords.filter { it.id.toString() !in reviewed }
        val actionable = (due + unseen).distinctBy { it.id }
        if (actionable.isNotEmpty()) {
            return actionable.take(safeBatch)
        }
        return practiced.sortedBy { it.first.lastReviewedAt }.map { it.second }.distinctBy { it.id }.take(safeBatch)
    }

    private fun prepareCard(index: Int, word: WordSummary): WordQuizCardState {
        val promptForm = promptFormOf(word)
        val correctAnswer = meaningOf(word)
        val random = Random(randomSeed + index * 31L)
        val distractors = allLevelWords.asSequence()
            .filter { candidate ->
                candidate.id != word.id &&
                    promptFormOf(candidate) != promptForm &&
                    meaningOf(candidate) != correctAnswer
            }
            .map(::meaningOf)
            .filter(String::isNotBlank)
            .distinct()
            .toList()
            .shuffled(random)
            .take(3)
        val options = (distractors + correctAnswer).distinct().shuffled(random)

        val readings = word.readings.filter(String::isNotBlank).distinct()
        val spoken = readings.firstOrNull() ?: promptForm
        val romajiText = word.romaji.filter(String::isNotBlank).distinct().joinToString(" · ")

        return WordQuizCardState(
            word = word,
            promptForm = promptForm,
            readings = readings,
            romaji = romajiText,
            spokenReading = spoken,
            options = options,
            correctAnswer = correctAnswer,
        )
    }

    private fun headerSubtitle(total: Int): String {
        val prefix = offset?.let { "Set ${(it / 10) + 1}" } ?: "Next $total"
        return "JLPT N$level · $prefix"
    }

    private fun promptFormOf(word: WordSummary): String =
        word.forms.firstOrNull(String::isNotBlank) ?: word.readings.firstOrNull(String::isNotBlank).orEmpty()

    private fun meaningOf(word: WordSummary): String =
        word.glosses.firstOrNull(String::isNotBlank) ?: word.translation.trim()
}

class WordQuizViewModel(
    level: Int,
    offset: Int?,
    batchSize: Int,
    catalog: ReferenceCatalog,
    store: StudyStore,
    clock: Clock,
    applicationScope: CoroutineScope,
) : ViewModel() {
    private val controller = WordQuizController(
        level = level,
        offset = offset,
        batchSize = batchSize,
        catalog = catalog,
        store = store,
        clock = clock,
        scope = viewModelScope,
        saveScope = applicationScope,
    )

    val uiState: StateFlow<WordQuizUiState> = controller.state

    private val _exitCompleted = MutableStateFlow(false)
    val exitCompleted: StateFlow<Boolean> = _exitCompleted.asStateFlow()

    fun selectOption(option: String?) = controller.selectOption(option)
    fun advance() = controller.advance()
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
