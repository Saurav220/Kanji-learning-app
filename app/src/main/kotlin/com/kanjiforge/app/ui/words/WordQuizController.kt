package com.kanjiforge.app.ui.words

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kanjiforge.app.data.reference.ReferenceCatalog
import com.kanjiforge.app.data.reference.model.WordSummary
import com.kanjiforge.app.domain.Rating
import com.kanjiforge.app.domain.ReviewRecord
import com.kanjiforge.app.domain.ReviewScheduler
import com.kanjiforge.app.domain.ReviewType
import com.kanjiforge.app.domain.RomajiConverter
import com.kanjiforge.app.domain.SessionMode
import com.kanjiforge.app.domain.SessionRecord
import com.kanjiforge.app.domain.StudyStore
import com.kanjiforge.app.domain.formatCompactInterval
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
import java.time.Instant
import java.util.UUID
import kotlin.random.Random

enum class WordSessionSource { JLPT, DUE_WORDS, COLLECTION }

enum class WordStudyMode {
    QUIZ_MEANING,
    QUIZ_READING,
    TYPED_READING,
    TYPED_MEANING,
    QUIZ_LISTENING,
    FLASHCARDS;

    fun displayLabel(): String = when (this) {
        QUIZ_MEANING -> "Meaning quiz"
        QUIZ_READING -> "Reading quiz"
        TYPED_READING -> "Type reading"
        TYPED_MEANING -> "Type meaning"
        QUIZ_LISTENING -> "Listening quiz"
        FLASHCARDS -> "Flashcards"
    }
}

data class WordQuizCardState(
    val word: WordSummary,
    val promptForm: String,
    val readings: List<String>,
    val romaji: String,
    val spokenReading: String,
    val options: List<String>,
    val correctAnswer: String,
    val acceptedAnswers: List<String> = listOf(correctAnswer),
    val isTyped: Boolean = false,
    val isListening: Boolean = false,
    val meaning: String = word.glosses.firstOrNull(String::isNotBlank) ?: word.translation.trim(),
    val revealed: Boolean = false,
    val ratingPreviews: Map<Rating, String> = emptyMap(),
    val userNote: String = "",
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
        val studyMode: WordStudyMode = WordStudyMode.QUIZ_MEANING,
        val isSubmitting: Boolean = false,
        val canUndo: Boolean = false,
        val cramMode: Boolean = false,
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
    private val source: WordSessionSource = WordSessionSource.JLPT,
    private val studyMode: WordStudyMode = WordStudyMode.QUIZ_MEANING,
    private val setId: String? = null,
    private val cramMode: Boolean = false,
) {
    private data class WordUndoSnapshot(
        val index: Int,
        val word: WordSummary,
        val previousReview: ReviewRecord?,
        val wasCorrect: Boolean,
    )

    private val _state = MutableStateFlow<WordQuizUiState>(WordQuizUiState.Loading)
    val state: StateFlow<WordQuizUiState> = _state.asStateFlow()

    private val sessionId = UUID.randomUUID().toString()
    private val startedAt = clock.millis()
    private val finishMutex = Mutex()
    private val scheduler = ReviewScheduler()

    private var allLevelWords: List<WordSummary> = emptyList()
    private var distractorPoolWords: List<WordSummary> = emptyList()
    private var queue: MutableList<WordSummary> = mutableListOf()
    private var currentIndex = 0
    private var answeredCount = 0
    private var correctCount = 0
    private var retriedWordIds = setOf<Long>()
    private var undoStack = mutableListOf<WordUndoSnapshot>()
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
                val hiddenIds = store.cardStates.first()
                    .filter { it.type == ReviewType.WORD && (it.suspended || it.isBuried(now)) }
                    .map { it.id }
                    .toSet()
                val selectedQueue: List<WordSummary>

                when (source) {
                    WordSessionSource.JLPT -> {
                        val rawLevelWords = catalog.listJlptWords(level = level, offset = 0, limit = 5000)
                        allLevelWords = rawLevelWords.filter { word ->
                            meaningOf(word).isNotBlank() && promptFormOf(word).isNotBlank()
                        }
                        distractorPoolWords = allLevelWords
                        selectedQueue = buildQueue(
                            allWords = allLevelWords.filter { it.id.toString() !in hiddenIds },
                            wordReviews = wordReviews,
                            now = now,
                        )
                    }
                    WordSessionSource.DUE_WORDS -> {
                        val safeBatch = batchSize.coerceIn(1, 50)
                        val due = wordReviews
                            .filter { it.dueAt <= now && it.id !in hiddenIds }
                            .sortedBy { it.dueAt }
                            .take(safeBatch)
                        val wordIds = due.mapNotNull { it.id.toLongOrNull() }
                        val resolved = catalog.getWords(wordIds)
                        selectedQueue = wordIds.mapNotNull { resolved[it] }
                            .filter { meaningOf(it).isNotBlank() && promptFormOf(it).isNotBlank() }
                        distractorPoolWords = if (selectedQueue.size >= 4) {
                            selectedQueue
                        } else {
                            (selectedQueue + catalog.listJlptWords(level = 5, offset = 0, limit = 100))
                                .distinctBy { it.id }
                        }
                    }
                    WordSessionSource.COLLECTION -> {
                        val members = store.getSetItems(setId.orEmpty())
                            .filter { it.type == ReviewType.WORD && it.itemId !in hiddenIds }
                            .mapNotNull { it.itemId.toLongOrNull() }
                        val resolved = catalog.getWords(members)
                        selectedQueue = members.mapNotNull { resolved[it] }
                            .filter { meaningOf(it).isNotBlank() && promptFormOf(it).isNotBlank() }
                        distractorPoolWords = if (selectedQueue.size >= 4) {
                            selectedQueue
                        } else {
                            (selectedQueue + catalog.listJlptWords(level = 5, offset = 0, limit = 100))
                                .distinctBy { it.id }
                        }
                    }
                }

                if (selectedQueue.isEmpty()) {
                    _state.value = when (source) {
                        WordSessionSource.JLPT -> WordQuizUiState.Empty(
                            title = "No words available",
                            message = "No quizzable words were found for JLPT N$level.",
                            backLabel = "Back to word sets",
                        )
                        WordSessionSource.DUE_WORDS -> WordQuizUiState.Empty(
                            title = "No due words right now",
                            message = "All studied vocabulary is up to date.",
                            backLabel = "Back to today",
                        )
                        WordSessionSource.COLLECTION -> WordQuizUiState.Empty(
                            title = "No words in this collection",
                            message = "Add words to this collection from dictionary entries first.",
                            backLabel = "Back to collection",
                        )
                    }
                    return@launch
                }
                queue = selectedQueue.toMutableList()
                currentIndex = 0
                answeredCount = 0
                correctCount = 0
                retriedWordIds = emptySet()
                undoStack.clear()

                val reviewsById = wordReviews.associateBy { it.id }
                val firstCard = prepareCard(
                    index = 0,
                    word = queue[0],
                    reviewsById = reviewsById,
                    desiredRetention = prefs.desiredRetention,
                    now = now,
                )
                _state.value = WordQuizUiState.Active(
                    card = firstCard,
                    index = 0,
                    total = queue.size,
                    headerSubtitle = headerSubtitle(queue.size),
                    autoPlayAudio = prefs.autoPlayAudio,
                    studyMode = studyMode,
                    canUndo = false,
                    cramMode = cramMode,
                )
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _state.value = WordQuizUiState.Error(error.message ?: "Could not start word session.")
            }
        }
    }

    fun reveal() {
        val current = _state.value as? WordQuizUiState.Active ?: return
        if (studyMode != WordStudyMode.FLASHCARDS || current.card.revealed || current.isSubmitting) return
        _state.value = current.copy(card = current.card.copy(revealed = true))
    }

    fun rate(rating: Rating) {
        val current = _state.value as? WordQuizUiState.Active ?: return
        if (studyMode != WordStudyMode.FLASHCARDS || current.isSubmitting) return
        _state.value = current.copy(isSubmitting = true)

        scope.launch {
            try {
                val wordId = current.card.word.id.toString()
                val previousReview = store.reviews.first()
                    .firstOrNull { it.type == ReviewType.WORD && it.id == wordId }
                if (!cramMode) {
                    store.recordReview(
                        type = ReviewType.WORD,
                        id = wordId,
                        rating = rating,
                        now = clock.millis(),
                    )
                }
                val wasCorrect = rating == Rating.GOOD || rating == Rating.EASY
                undoStack += WordUndoSnapshot(
                    index = current.index,
                    word = current.card.word,
                    previousReview = previousReview,
                    wasCorrect = wasCorrect,
                )
                countAnswer(wasCorrect)

                advanceToNextOrComplete(prefs = store.preferences.first())
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                val latest = _state.value as? WordQuizUiState.Active
                if (latest != null) _state.value = latest.copy(isSubmitting = false)
            }
        }
    }

    fun undoLastRating() {
        val current = _state.value as? WordQuizUiState.Active ?: return
        if (studyMode != WordStudyMode.FLASHCARDS || current.isSubmitting || undoStack.isEmpty()) return
        _state.value = current.copy(isSubmitting = true)

        scope.launch {
            try {
                val snapshot = undoStack.removeAt(undoStack.lastIndex)
                store.restoreReview(ReviewType.WORD, snapshot.word.id.toString(), snapshot.previousReview)
                answeredCount = (answeredCount - 1).coerceAtLeast(0)
                if (snapshot.wasCorrect) {
                    correctCount = (correctCount - 1).coerceAtLeast(0)
                }
                currentIndex = snapshot.index
                val prefs = store.preferences.first()
                val now = clock.millis()
                val reviewsById = store.reviews.first()
                    .filter { it.type == ReviewType.WORD }
                    .associateBy { it.id }
                val restoredCard = prepareCard(
                    index = snapshot.index,
                    word = snapshot.word,
                    reviewsById = reviewsById,
                    desiredRetention = prefs.desiredRetention,
                    now = now,
                ).copy(revealed = true)
                _state.value = WordQuizUiState.Active(
                    card = restoredCard,
                    index = snapshot.index,
                    total = queue.size,
                    headerSubtitle = headerSubtitle(queue.size),
                    autoPlayAudio = prefs.autoPlayAudio,
                    studyMode = studyMode,
                    isSubmitting = false,
                    canUndo = undoStack.isNotEmpty(),
                    cramMode = cramMode,
                )
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                val latest = _state.value as? WordQuizUiState.Active
                if (latest != null) _state.value = latest.copy(isSubmitting = false)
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
                if (!cramMode) {
                    store.recordReview(
                        type = ReviewType.WORD,
                        id = card.word.id.toString(),
                        rating = if (isCorrect) Rating.GOOD else Rating.AGAIN,
                        now = clock.millis(),
                    )
                }
                countAnswer(isCorrect)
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

    fun submitTypedAnswer(input: String) {
        val current = _state.value as? WordQuizUiState.Active ?: return
        val card = current.card
        if (!card.isTyped || card.selectedAnswer != null || current.isSubmitting) return
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return
        _state.value = current.copy(isSubmitting = true)

        scope.launch {
            try {
                val isCorrect = when (studyMode) {
                    WordStudyMode.TYPED_READING -> RomajiConverter.matchesReading(trimmed, card.acceptedAnswers)
                    WordStudyMode.TYPED_MEANING -> RomajiConverter.matchesMeaning(trimmed, card.acceptedAnswers)
                    else -> trimmed.equals(card.correctAnswer, ignoreCase = true)
                }
                if (!cramMode) {
                    store.recordReview(
                        type = ReviewType.WORD,
                        id = card.word.id.toString(),
                        rating = if (isCorrect) Rating.GOOD else Rating.AGAIN,
                        now = clock.millis(),
                    )
                }
                val displayInput = if (studyMode == WordStudyMode.TYPED_READING && RomajiConverter.isAsciiRomaji(trimmed)) {
                    "$trimmed (${RomajiConverter.toHiragana(trimmed)})"
                } else {
                    trimmed
                }
                countAnswer(isCorrect)
                val updatedCard = card.copy(
                    selectedAnswer = displayInput,
                    didNotKnow = false,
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

    private fun countAnswer(wasCorrect: Boolean) {
        answeredCount += 1
        if (wasCorrect) correctCount += 1
    }

    fun buryCurrentCard() {
        val current = _state.value as? WordQuizUiState.Active ?: return
        if (current.isSubmitting) return
        _state.value = current.copy(isSubmitting = true)
        scope.launch {
            try {
                val now = clock.millis()
                val zone = clock.zone
                val tomorrowStart = Instant.ofEpochMilli(now)
                    .atZone(zone)
                    .toLocalDate()
                    .plusDays(1)
                    .atStartOfDay(zone)
                    .toInstant()
                    .toEpochMilli()
                store.buryUntil(ReviewType.WORD, current.card.word.id.toString(), tomorrowStart, now)
                advanceToNextOrComplete(prefs = store.preferences.first(), removeCurrent = true)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                val latest = _state.value as? WordQuizUiState.Active
                if (latest != null) _state.value = latest.copy(isSubmitting = false)
            }
        }
    }

    fun suspendCurrentCard() {
        val current = _state.value as? WordQuizUiState.Active ?: return
        if (current.isSubmitting) return
        _state.value = current.copy(isSubmitting = true)
        scope.launch {
            try {
                store.setSuspended(ReviewType.WORD, current.card.word.id.toString(), true, clock.millis())
                advanceToNextOrComplete(prefs = store.preferences.first(), removeCurrent = true)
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

                advanceToNextOrComplete(prefs = prefs)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                val latest = _state.value as? WordQuizUiState.Active
                if (latest != null) _state.value = latest.copy(isSubmitting = false)
            }
        }
    }

    private suspend fun advanceToNextOrComplete(
        prefs: com.kanjiforge.app.domain.StudyPreferences,
        removeCurrent: Boolean = false,
    ) {
        // Undo can rewind past this card. Keep earlier snapshot indices intact.
        if (removeCurrent) queue.removeAt(currentIndex)
        val nextIndex = if (removeCurrent) currentIndex else currentIndex + 1
        if (nextIndex >= queue.size) {
            finishIfAnswered()
            val (title, message, backLabel) = when (source) {
                WordSessionSource.JLPT -> {
                    val setLabel = offset?.let { "Set ${(it / 10) + 1} · " }.orEmpty()
                    val heading = if (studyMode == WordStudyMode.FLASHCARDS) "Word session complete." else "Word quiz complete."
                    Triple(
                        heading,
                        "${setLabel}JLPT N$level · $correctCount of $answeredCount correct.",
                        "Back to word sets",
                    )
                }
                WordSessionSource.DUE_WORDS -> Triple(
                    "Due words complete.",
                    "$correctCount of $answeredCount recalled.",
                    "Back to today",
                )
                WordSessionSource.COLLECTION -> Triple(
                    "Collection words complete.",
                    "$correctCount of $answeredCount recalled.",
                    "Back to collection",
                )
            }
            _state.value = WordQuizUiState.Complete(
                title = title,
                message = message,
                answeredCount = answeredCount,
                correctCount = correctCount,
                backLabel = backLabel,
            )
        } else {
            currentIndex = nextIndex
            val now = clock.millis()
            val reviewsById = store.reviews.first()
                .filter { it.type == ReviewType.WORD }
                .associateBy { it.id }
            val nextCard = prepareCard(
                index = nextIndex,
                word = queue[nextIndex],
                reviewsById = reviewsById,
                desiredRetention = prefs.desiredRetention,
                now = now,
            )
            _state.value = WordQuizUiState.Active(
                card = nextCard,
                index = nextIndex,
                total = queue.size,
                headerSubtitle = headerSubtitle(queue.size),
                autoPlayAudio = prefs.autoPlayAudio,
                studyMode = studyMode,
                isSubmitting = false,
                canUndo = studyMode == WordStudyMode.FLASHCARDS && undoStack.isNotEmpty(),
                cramMode = cramMode,
            )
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
                            mode = if (studyMode == WordStudyMode.FLASHCARDS) SessionMode.CARDS else SessionMode.QUIZ,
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

    private suspend fun prepareCard(
        index: Int,
        word: WordSummary,
        reviewsById: Map<String, ReviewRecord> = emptyMap(),
        desiredRetention: Double = ReviewScheduler.DEFAULT_DESIRED_RETENTION,
        now: Long = clock.millis(),
    ): WordQuizCardState {
        val promptForm = promptFormOf(word)
        val readings = word.readings.filter(String::isNotBlank).distinct()
        val spoken = readings.firstOrNull() ?: promptForm
        val romajiText = word.romaji.filter(String::isNotBlank).distinct().joinToString(" · ")
        val meaning = meaningOf(word)
        val previews = if (cramMode) {
            emptyMap()
        } else {
            scheduler.previewIntervals(
                previous = reviewsById[word.id.toString()],
                now = now,
                desiredRetention = desiredRetention.coerceIn(0.70, 0.99),
            ).mapValues { (_, days) -> formatCompactInterval(days) }
        }
        val userNote = store.observeNote(ReviewType.WORD, word.id.toString()).first().orEmpty()

        val random = Random(randomSeed + index * 31L)
        val isTyped = studyMode == WordStudyMode.TYPED_READING || studyMode == WordStudyMode.TYPED_MEANING
        val isListening = studyMode == WordStudyMode.QUIZ_LISTENING
        val (correctAnswer, options) = when (studyMode) {
            WordStudyMode.QUIZ_MEANING, WordStudyMode.TYPED_MEANING -> {
                val distractors = if (isTyped) emptyList() else {
                    distractorPoolWords.asSequence()
                        .filter { candidate ->
                            candidate.id != word.id &&
                                promptFormOf(candidate) != promptForm &&
                                meaningOf(candidate) != meaning
                        }
                        .map(::meaningOf)
                        .filter(String::isNotBlank)
                        .distinct()
                        .toList()
                        .shuffled(random)
                        .take(3)
                }
                meaning to if (isTyped) emptyList() else (distractors + meaning).distinct().shuffled(random)
            }
            WordStudyMode.QUIZ_READING, WordStudyMode.TYPED_READING -> {
                val targetReading = readings.firstOrNull() ?: promptForm
                val distractors = if (isTyped) emptyList() else {
                    distractorPoolWords.asSequence()
                        .filter { candidate -> candidate.id != word.id }
                        .mapNotNull { candidate -> candidate.readings.firstOrNull(String::isNotBlank) }
                        .filter { it != targetReading }
                        .distinct()
                        .toList()
                        .shuffled(random)
                        .take(3)
                }
                targetReading to if (isTyped) emptyList() else (distractors + targetReading).distinct().shuffled(random)
            }
            WordStudyMode.QUIZ_LISTENING -> {
                val answer = "$promptForm · $meaning"
                val distractors = distractorPoolWords.asSequence()
                    .filter { candidate -> candidate.id != word.id }
                    .map { candidate -> "${promptFormOf(candidate)} · ${meaningOf(candidate)}" }
                    .filter { it != answer }
                    .distinct()
                    .toList()
                    .shuffled(random)
                    .take(3)
                answer to (distractors + answer).distinct().shuffled(random)
            }
            WordStudyMode.FLASHCARDS -> meaning to emptyList()
        }
        val acceptedAnswers = when (studyMode) {
            WordStudyMode.TYPED_READING -> readings.ifEmpty { listOf(correctAnswer) }
            WordStudyMode.TYPED_MEANING -> (word.glosses + listOfNotNull(word.translation.takeIf(String::isNotBlank)))
                .filter(String::isNotBlank)
                .distinct()
                .ifEmpty { listOf(correctAnswer) }
            else -> listOf(correctAnswer)
        }

        return WordQuizCardState(
            word = word,
            promptForm = promptForm,
            readings = readings,
            romaji = romajiText,
            spokenReading = spoken,
            options = options,
            correctAnswer = correctAnswer,
            acceptedAnswers = acceptedAnswers,
            isTyped = isTyped,
            isListening = isListening,
            meaning = meaning,
            revealed = false,
            ratingPreviews = previews,
            userNote = userNote,
        )
    }

    private fun headerSubtitle(total: Int): String = when (source) {
        WordSessionSource.JLPT -> {
            val prefix = offset?.let { "Set ${(it / 10) + 1}" } ?: "Next $total"
            "JLPT N$level · $prefix"
        }
        WordSessionSource.DUE_WORDS -> "Due words · $total"
        WordSessionSource.COLLECTION -> "Collection · $total words"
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
    source: WordSessionSource = WordSessionSource.JLPT,
    studyMode: WordStudyMode = WordStudyMode.QUIZ_MEANING,
    setId: String? = null,
    cramMode: Boolean = false,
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
        source = source,
        studyMode = studyMode,
        setId = setId,
        cramMode = cramMode,
    )

    val uiState: StateFlow<WordQuizUiState> = controller.state

    private val _exitCompleted = MutableStateFlow(false)
    val exitCompleted: StateFlow<Boolean> = _exitCompleted.asStateFlow()

    fun reveal() = controller.reveal()
    fun rate(rating: Rating) = controller.rate(rating)
    fun undoLastRating() = controller.undoLastRating()
    fun selectOption(option: String?) = controller.selectOption(option)
    fun submitTypedAnswer(input: String) = controller.submitTypedAnswer(input)
    fun advance() = controller.advance()
    fun buryCurrentCard() = controller.buryCurrentCard()
    fun suspendCurrentCard() = controller.suspendCurrentCard()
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
