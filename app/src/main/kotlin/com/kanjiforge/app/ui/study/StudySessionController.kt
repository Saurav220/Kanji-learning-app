package com.kanjiforge.app.ui.study

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kanjiforge.app.data.reference.ReferenceCatalog
import com.kanjiforge.app.data.reference.model.KanjiDetail
import com.kanjiforge.app.data.reference.model.KanjiFilter
import com.kanjiforge.app.data.reference.model.KanjiSummary
import com.kanjiforge.app.data.reference.model.QuizCandidateInfo
import com.kanjiforge.app.domain.CardDirection
import com.kanjiforge.app.domain.CardState
import com.kanjiforge.app.domain.DailyForgeQuest
import com.kanjiforge.app.domain.ForgeGamificationEngine
import com.kanjiforge.app.domain.ForgeMilestoneBadge
import com.kanjiforge.app.domain.ForgeProfileCodec
import com.kanjiforge.app.domain.ForgeRank
import com.kanjiforge.app.domain.GuidedLevelSummary
import com.kanjiforge.app.domain.KanjiMemoryHook
import com.kanjiforge.app.domain.KanjiMemoryStage
import com.kanjiforge.app.domain.KanjiStagePromotion
import com.kanjiforge.app.domain.MnemonicStoryEngine
import com.kanjiforge.app.domain.QuizPrompt
import com.kanjiforge.app.domain.Rating
import com.kanjiforge.app.domain.ReviewRecord
import com.kanjiforge.app.domain.ReviewScheduler
import com.kanjiforge.app.domain.ReviewType
import com.kanjiforge.app.domain.RomajiConverter
import com.kanjiforge.app.domain.SessionMode
import com.kanjiforge.app.domain.SessionRecord
import com.kanjiforge.app.domain.SessionSpec
import com.kanjiforge.app.domain.StudyPreferences
import com.kanjiforge.app.domain.StudyStore
import com.kanjiforge.app.domain.formatCompactInterval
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

data class QuizQuestionState(
    val prompt: QuizPrompt,
    val options: List<String>,
    val correctAnswer: String,
    val acceptedAnswers: List<String> = listOf(correctAnswer),
    val isTyped: Boolean = false,
    val isListening: Boolean = false,
    val selectedAnswer: String? = null,
    val didNotKnow: Boolean = false,
    val wasCorrect: Boolean = false,
    val optionToKanjiChar: Map<String, String> = emptyMap(),
    val maskedExampleWord: String? = null,
    val exampleReading: String? = null,
    val exampleMeaning: String? = null,
)

data class StudyCardState(
    val summary: KanjiSummary,
    val detail: KanjiDetail,
    val isNewCard: Boolean,
    val cardDirection: CardDirection,
    val spokenReading: String,
    val revealed: Boolean = false,
    val quiz: QuizQuestionState? = null,
    val ratingPreviews: Map<Rating, String> = emptyMap(),
    val userNote: String = "",
    val reviewIntervalDays: Double = 0.0,
    val memoryHook: KanjiMemoryHook? = null,
    val currentStage: KanjiMemoryStage = KanjiMemoryStage.UNSEEN,
    val confusedTwinContrast: String? = null,
)

sealed interface StudySessionUiState {
    data object Loading : StudySessionUiState
    data class Active(
        val card: StudyCardState,
        val index: Int,
        val total: Int,
        val mode: SessionMode,
        val headerSubtitle: String?,
        val autoPlayAudio: Boolean,
        val quizFocus: QuizPrompt? = null,
        val isSubmitting: Boolean = false,
        val canUndo: Boolean = false,
        val guidedStrokeCheck: Boolean = true,
        val cramMode: Boolean = false,
        val correctCount: Int = 0,
        val wrongCount: Int = 0,
        val quizTimerSeconds: Int = 0,
        val hideQuizReadingHints: Boolean = false,
        val autoAdvanceQuiz: Boolean = true,
        val showRomaji: Boolean = true,
        val simplifyReadings: Boolean = false,
        val simplifyMeanings: Boolean = false,
        val currentCombo: Int = 0,
        val maxCombo: Int = 0,
        val sessionXp: Int = 0,
        val lastXpDelta: Int = 0,
        val xpEventSeq: Int = 0,
        val lastPromotion: KanjiStagePromotion? = null,
    ) : StudySessionUiState

    data class Empty(
        val title: String,
        val message: String,
        val backLabel: String,
    ) : StudySessionUiState

    data class Complete(
        val title: String,
        val message: String,
        val mode: SessionMode,
        val answeredCount: Int,
        val correctCount: Int,
        val backLabel: String,
        val maxCombo: Int = 0,
        val xpEarned: Int = 0,
        val promotions: List<KanjiStagePromotion> = emptyList(),
        val missedKanji: List<KanjiSummary> = emptyList(),
        val newlyCompletedQuests: List<DailyForgeQuest> = emptyList(),
        val newlyUnlockedBadges: List<ForgeMilestoneBadge> = emptyList(),
        val currentRank: ForgeRank? = null,
        val totalXp: Int = 0,
        val levelSummary: GuidedLevelSummary? = null,
    ) : StudySessionUiState

    data class Error(val message: String) : StudySessionUiState
}

class StudySessionController(
    private val mode: SessionMode,
    private val spec: SessionSpec,
    private val catalog: ReferenceCatalog,
    private val store: StudyStore,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val randomSeed: Long = clock.millis(),
    private val scope: CoroutineScope,
    private val saveScope: CoroutineScope = scope,
    private val quizFocus: QuizPrompt? = null,
    private val cramMode: Boolean = false,
) {
    private val _state = MutableStateFlow<StudySessionUiState>(StudySessionUiState.Loading)
    val state: StateFlow<StudySessionUiState> = _state.asStateFlow()

    private data class UndoSnapshot(
        val index: Int,
        val summary: KanjiSummary,
        val previousReview: ReviewRecord?,
        val wasCorrect: Boolean,
    )

    private val sessionId = UUID.randomUUID().toString()
    private val startedAt = clock.millis()
    private val finishMutex = Mutex()
    private val scheduler = ReviewScheduler()

    private var queue = mutableListOf<KanjiSummary>()
    private var currentIndex = 0
    private var reviewedAtStart = emptySet<String>()
    private var missedCardIds = emptySet<String>()
    private val missedKanjiByCode = linkedMapOf<Int, KanjiSummary>()
    private val sessionPromotions = mutableListOf<KanjiStagePromotion>()
    private var undoStack = mutableListOf<UndoSnapshot>()
    private var answeredCount = 0
    private var correctCount = 0
    private var currentCombo = 0
    private var maxCombo = 0
    private var sessionXp = 0
    private var lastXpDelta = 0
    private var xpEventSeq = 0
    private var lastPromotion: KanjiStagePromotion? = null
    private var lastNewlyClaimedQuests: List<DailyForgeQuest> = emptyList()
    private var lastNewlyUnlockedBadges: List<ForgeMilestoneBadge> = emptyList()
    private var lastRank: ForgeRank? = null
    private var lastTotalXp: Int = 0
    private var lastLevelSummary: GuidedLevelSummary? = null
    private var sessionSaved = false
    private var completed = false
    private var exitTriggered = false

    init {
        loadSession()
    }

    fun retry() {
        loadSession()
    }

    private fun loadSession() {
        scope.launch {
            _state.value = StudySessionUiState.Loading
            currentIndex = 0
            missedCardIds = emptySet()
            missedKanjiByCode.clear()
            sessionPromotions.clear()
            undoStack.clear()
            answeredCount = 0
            correctCount = 0
            currentCombo = 0
            maxCombo = 0
            sessionXp = 0
            lastXpDelta = 0
            xpEventSeq = 0
            lastPromotion = null
            lastNewlyClaimedQuests = emptyList()
            lastNewlyUnlockedBadges = emptyList()
            lastRank = null
            lastTotalXp = 0
            lastLevelSummary = null
            completed = false
            sessionSaved = false

            try {
                val now = clock.millis()
                val prefs = store.preferences.first()
                val allReviews = store.reviews.first()
                val cardStates = store.cardStates.first()
                val hiddenIds = cardStates
                    .filter { it.type == ReviewType.KANJI && (it.suspended || it.isBuried(now)) }
                    .map { it.id }
                    .toSet()
                val kanjiReviews = allReviews.filter { it.type == ReviewType.KANJI }
                reviewedAtStart = kanjiReviews.asSequence().map { it.id }.toSet()

                val zone = clock.zone
                val localStart = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
                    .atStartOfDay(zone).toInstant().toEpochMilli()
                val newToday = kanjiReviews.count { it.firstReviewedAt >= localStart }
                val remainingNew = if (cramMode) 100 else (prefs.dailyNew - newToday).coerceAtLeast(0)

                val builtQueue = buildQueue(
                    spec = spec,
                    kanjiReviews = kanjiReviews,
                    hiddenIds = hiddenIds,
                    remainingNew = remainingNew,
                    now = now,
                    maxDailySessionSize = prefs.maxSessionSize,
                    prioritizeNewKanji = prefs.prioritizeNewKanji,
                )
                queue = builtQueue.toMutableList()

                if (queue.isEmpty()) {
                    _state.value = emptyStateFor(spec)
                    return@launch
                }

                val firstCard = prepareCard(
                    index = 0,
                    summary = queue[0],
                    prefs = prefs,
                    reviewsById = kanjiReviews.associateBy { it.id },
                    now = now,
                )
                val effectiveQuizFocus = if (mode == SessionMode.QUIZ) quizFocus ?: prefs.quizPrompt else null
                _state.value = StudySessionUiState.Active(
                    card = firstCard,
                    index = 0,
                    total = queue.size,
                    mode = mode,
                    headerSubtitle = headerSubtitleFor(spec, queue.size),
                    autoPlayAudio = prefs.autoPlayAudio,
                    quizFocus = effectiveQuizFocus,
                    isSubmitting = false,
                    canUndo = false,
                    guidedStrokeCheck = prefs.guidedStrokeCheck,
                    cramMode = cramMode,
                    quizTimerSeconds = prefs.quizTimerSeconds,
                    hideQuizReadingHints = prefs.hideQuizReadingHints,
                    autoAdvanceQuiz = prefs.autoAdvanceQuiz,
                    showRomaji = prefs.showRomaji,
                    simplifyReadings = prefs.simplifyReadings,
                    simplifyMeanings = prefs.simplifyMeanings,
                )
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                _state.value = StudySessionUiState.Error(
                    error.message ?: "Could not build this study session.",
                )
            }
        }
    }

    fun reveal() {
        val current = _state.value as? StudySessionUiState.Active ?: return
        if (current.card.revealed || current.isSubmitting) return
        _state.value = current.copy(card = current.card.copy(revealed = true))
    }

    fun rate(rating: Rating) {
        val current = _state.value as? StudySessionUiState.Active ?: return
        if (current.isSubmitting) return
        _state.value = current.copy(isSubmitting = true)
        scope.launch {
            try {
                val charId = current.card.summary.character
                val previousReview = store.reviews.first()
                    .firstOrNull { it.type == ReviewType.KANJI && it.id == charId }
                val updatedReview = if (!cramMode) {
                    store.recordReview(ReviewType.KANJI, charId, rating, clock.millis())
                } else {
                    null
                }
                val wasCorrect = rating == Rating.GOOD || rating == Rating.EASY
                val isComboKeep = rating != Rating.AGAIN
                if (isComboKeep) {
                    currentCombo += 1
                    if (currentCombo > maxCombo) maxCombo = currentCombo
                    val baseXp = when (mode) {
                        SessionMode.WRITING -> 15
                        else -> if (rating == Rating.EASY) 12 else 10
                    }
                    val delta = ForgeGamificationEngine.xpForAction(baseXp, currentCombo)
                    sessionXp += delta
                    lastXpDelta = delta
                    xpEventSeq += 1
                } else {
                    currentCombo = 0
                    lastXpDelta = 0
                    missedKanjiByCode[current.card.summary.code] = current.card.summary
                }
                lastPromotion = if (updatedReview != null) {
                    val fromStage = ForgeGamificationEngine.stageFor(previousReview)
                    val toStage = ForgeGamificationEngine.stageFor(updatedReview)
                    if (toStage.rankOrder > fromStage.rankOrder && fromStage != KanjiMemoryStage.UNSEEN) {
                        KanjiStagePromotion(
                            character = charId,
                            meaning = current.card.summary.meaning,
                            fromStage = fromStage,
                            toStage = toStage,
                        ).also { sessionPromotions += it }
                    } else {
                        null
                    }
                } else {
                    null
                }
                undoStack += UndoSnapshot(
                    index = current.index,
                    summary = current.card.summary,
                    previousReview = previousReview,
                    wasCorrect = wasCorrect,
                )
                countAnswer(wasCorrect)
                advanceInternal(wasCorrect = wasCorrect, currentCard = current.card.summary)
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                val latest = _state.value as? StudySessionUiState.Active
                if (latest != null) _state.value = latest.copy(isSubmitting = false)
            }
        }
    }

    fun saveInlineNote(text: String) {
        val current = _state.value as? StudySessionUiState.Active ?: return
        val charId = current.card.summary.character
        scope.launch {
            store.saveNote(ReviewType.KANJI, charId, text, clock.millis())
            val latest = _state.value as? StudySessionUiState.Active ?: return@launch
            if (latest.card.summary.character == charId) {
                val updatedHook = MnemonicStoryEngine.buildMemoryHook(latest.card.detail, userNote = text)
                _state.value = latest.copy(
                    card = latest.card.copy(
                        userNote = text.trim(),
                        memoryHook = updatedHook,
                    ),
                )
            }
        }
    }

    fun restartMissedOnly() {
        val toDrill = missedKanjiByCode.values.toList()
        if (toDrill.isEmpty()) return
        scope.launch {
            _state.value = StudySessionUiState.Loading
            queue = toDrill.toMutableList()
            currentIndex = 0
            missedCardIds = emptySet()
            missedKanjiByCode.clear()
            sessionPromotions.clear()
            undoStack.clear()
            answeredCount = 0
            correctCount = 0
            currentCombo = 0
            maxCombo = 0
            sessionXp = 0
            lastXpDelta = 0
            xpEventSeq = 0
            lastPromotion = null
            completed = false
            sessionSaved = false

            val now = clock.millis()
            val prefs = store.preferences.first()
            val reviewsById = store.reviews.first()
                .filter { it.type == ReviewType.KANJI }
                .associateBy { it.id }
            val firstCard = prepareCard(
                index = 0,
                summary = queue[0],
                prefs = prefs,
                reviewsById = reviewsById,
                now = now,
            )
            val effectiveQuizFocus = if (mode == SessionMode.QUIZ) quizFocus ?: prefs.quizPrompt else null
            _state.value = StudySessionUiState.Active(
                card = firstCard,
                index = 0,
                total = queue.size,
                mode = mode,
                headerSubtitle = "Missed review · ${queue.size} ${if (queue.size == 1) "card" else "cards"}",
                autoPlayAudio = prefs.autoPlayAudio,
                quizFocus = effectiveQuizFocus,
                isSubmitting = false,
                canUndo = false,
                guidedStrokeCheck = prefs.guidedStrokeCheck,
                cramMode = cramMode,
                quizTimerSeconds = prefs.quizTimerSeconds,
                hideQuizReadingHints = prefs.hideQuizReadingHints,
                autoAdvanceQuiz = prefs.autoAdvanceQuiz,
                showRomaji = prefs.showRomaji,
                simplifyReadings = prefs.simplifyReadings,
                simplifyMeanings = prefs.simplifyMeanings,
            )
        }
    }

    fun undoLastRating() {
        val current = _state.value as? StudySessionUiState.Active ?: return
        if (current.isSubmitting || mode == SessionMode.QUIZ || undoStack.isEmpty()) return
        _state.value = current.copy(isSubmitting = true)
        scope.launch {
            try {
                val snapshot = undoStack.removeAt(undoStack.lastIndex)
                store.restoreReview(ReviewType.KANJI, snapshot.summary.character, snapshot.previousReview)
                answeredCount = (answeredCount - 1).coerceAtLeast(0)
                if (snapshot.wasCorrect) {
                    correctCount = (correctCount - 1).coerceAtLeast(0)
                }
                currentIndex = snapshot.index
                val prefs = store.preferences.first()
                val now = clock.millis()
                val reviewsById = store.reviews.first()
                    .filter { it.type == ReviewType.KANJI }
                    .associateBy { it.id }
                val restoredCard = prepareCard(
                    index = snapshot.index,
                    summary = snapshot.summary,
                    prefs = prefs,
                    reviewsById = reviewsById,
                    now = now,
                ).copy(revealed = mode == SessionMode.CARDS)
                _state.value = StudySessionUiState.Active(
                    card = restoredCard,
                    index = snapshot.index,
                    total = queue.size,
                    mode = mode,
                    headerSubtitle = headerSubtitleFor(spec, queue.size),
                    autoPlayAudio = prefs.autoPlayAudio,
                    quizFocus = null,
                    isSubmitting = false,
                    canUndo = undoStack.isNotEmpty(),
                    guidedStrokeCheck = prefs.guidedStrokeCheck,
                    cramMode = cramMode,
                    correctCount = correctCount,
                    wrongCount = (answeredCount - correctCount).coerceAtLeast(0),
                )
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                val latest = _state.value as? StudySessionUiState.Active
                if (latest != null) _state.value = latest.copy(isSubmitting = false)
            }
        }
    }

    fun toggleGuidedStrokeCheck(enabled: Boolean) {
        val current = _state.value as? StudySessionUiState.Active
        if (current != null) {
            _state.value = current.copy(guidedStrokeCheck = enabled)
        }
        scope.launch {
            store.updatePreferences { it.copy(guidedStrokeCheck = enabled) }
        }
    }

    fun selectQuizOption(option: String?) {
        val current = _state.value as? StudySessionUiState.Active ?: return
        val quiz = current.card.quiz ?: return
        if (quiz.selectedAnswer != null || current.isSubmitting) return
        _state.value = current.copy(isSubmitting = true)

        scope.launch {
            try {
                val now = clock.millis()
                val isCorrect = option != null && option == quiz.correctAnswer
                var contrastText: String? = null
                if (!isCorrect && option != null) {
                    val confusedChar = quiz.optionToKanjiChar[option]
                    if (!confusedChar.isNullOrBlank() && confusedChar != current.card.summary.character) {
                        store.recordConfusion(current.card.summary.character, confusedChar, now)
                        val confusedDetail = runCatching { catalog.getKanji(confusedChar) }.getOrNull()
                        if (confusedDetail != null) {
                            contrastText = MnemonicStoryEngine.buildTwinContrast(current.card.detail, confusedDetail)
                        }
                    }
                }
                val previousReview = if (!cramMode) {
                    store.reviews.first().firstOrNull { it.type == ReviewType.KANJI && it.id == current.card.summary.character }
                } else null
                val updatedReview = if (!cramMode) {
                    store.recordReview(
                        ReviewType.KANJI,
                        current.card.summary.character,
                        if (isCorrect) Rating.GOOD else Rating.AGAIN,
                        now,
                    )
                } else null

                if (isCorrect) {
                    currentCombo += 1
                    if (currentCombo > maxCombo) maxCombo = currentCombo
                    val delta = ForgeGamificationEngine.xpForAction(10, currentCombo)
                    sessionXp += delta
                    lastXpDelta = delta
                    xpEventSeq += 1
                } else {
                    currentCombo = 0
                    lastXpDelta = 0
                    missedKanjiByCode[current.card.summary.code] = current.card.summary
                }
                lastPromotion = if (updatedReview != null) {
                    val fromStage = ForgeGamificationEngine.stageFor(previousReview)
                    val toStage = ForgeGamificationEngine.stageFor(updatedReview)
                    if (toStage.rankOrder > fromStage.rankOrder && fromStage != KanjiMemoryStage.UNSEEN) {
                        KanjiStagePromotion(
                            character = current.card.summary.character,
                            meaning = current.card.summary.meaning,
                            fromStage = fromStage,
                            toStage = toStage,
                        ).also { sessionPromotions += it }
                    } else null
                } else null

                val updatedQuiz = quiz.copy(
                    selectedAnswer = option.orEmpty(),
                    didNotKnow = option.isNullOrBlank(),
                    wasCorrect = isCorrect,
                )
                countAnswer(isCorrect)
                _state.value = current.copy(
                    card = current.card.copy(
                        quiz = updatedQuiz,
                        confusedTwinContrast = contrastText,
                    ),
                    isSubmitting = false,
                    correctCount = correctCount,
                    wrongCount = answeredCount - correctCount,
                    currentCombo = currentCombo,
                    maxCombo = maxCombo,
                    sessionXp = sessionXp,
                    lastXpDelta = lastXpDelta,
                    xpEventSeq = xpEventSeq,
                    lastPromotion = lastPromotion,
                )
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                val latest = _state.value as? StudySessionUiState.Active
                if (latest != null) _state.value = latest.copy(isSubmitting = false)
            }
        }
    }

    fun submitTypedAnswer(input: String) {
        val current = _state.value as? StudySessionUiState.Active ?: return
        val quiz = current.card.quiz ?: return
        if (!quiz.isTyped || quiz.selectedAnswer != null || current.isSubmitting) return
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return
        _state.value = current.copy(isSubmitting = true)

        scope.launch {
            try {
                val isCorrect = when (quiz.prompt) {
                    QuizPrompt.TYPED_READING -> RomajiConverter.matchesReading(trimmed, quiz.acceptedAnswers)
                    QuizPrompt.TYPED_MEANING -> RomajiConverter.matchesMeaning(trimmed, quiz.acceptedAnswers)
                    else -> trimmed.equals(quiz.correctAnswer, ignoreCase = true)
                }
                if (!cramMode) {
                    store.recordReview(
                        ReviewType.KANJI,
                        current.card.summary.character,
                        if (isCorrect) Rating.GOOD else Rating.AGAIN,
                        clock.millis(),
                    )
                }
                val displayInput = if (quiz.prompt == QuizPrompt.TYPED_READING && RomajiConverter.isAsciiRomaji(trimmed)) {
                    "$trimmed (${RomajiConverter.toHiragana(trimmed)})"
                } else {
                    trimmed
                }
                if (isCorrect) {
                    currentCombo += 1
                    if (currentCombo > maxCombo) maxCombo = currentCombo
                    val delta = ForgeGamificationEngine.xpForAction(12, currentCombo)
                    sessionXp += delta
                    lastXpDelta = delta
                    xpEventSeq += 1
                } else {
                    currentCombo = 0
                    lastXpDelta = 0
                    missedKanjiByCode[current.card.summary.code] = current.card.summary
                }
                val updatedQuiz = quiz.copy(
                    selectedAnswer = displayInput,
                    didNotKnow = false,
                    wasCorrect = isCorrect,
                )
                countAnswer(isCorrect)
                _state.value = current.copy(
                    card = current.card.copy(quiz = updatedQuiz),
                    isSubmitting = false,
                    correctCount = correctCount,
                    wrongCount = answeredCount - correctCount,
                    currentCombo = currentCombo,
                    maxCombo = maxCombo,
                    sessionXp = sessionXp,
                    lastXpDelta = lastXpDelta,
                    xpEventSeq = xpEventSeq,
                )
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                val latest = _state.value as? StudySessionUiState.Active
                if (latest != null) _state.value = latest.copy(isSubmitting = false)
            }
        }
    }

    fun buryCurrentCard() {
        val current = _state.value as? StudySessionUiState.Active ?: return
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
                store.buryUntil(ReviewType.KANJI, current.card.summary.character, tomorrowStart, now)
                skipCurrentCardInternal(removeCurrent = true)
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                val latest = _state.value as? StudySessionUiState.Active
                if (latest != null) _state.value = latest.copy(isSubmitting = false)
            }
        }
    }

    fun suspendCurrentCard() {
        val current = _state.value as? StudySessionUiState.Active ?: return
        if (current.isSubmitting) return
        _state.value = current.copy(isSubmitting = true)
        scope.launch {
            try {
                store.setSuspended(ReviewType.KANJI, current.card.summary.character, true, clock.millis())
                skipCurrentCardInternal(removeCurrent = true)
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                val latest = _state.value as? StudySessionUiState.Active
                if (latest != null) _state.value = latest.copy(isSubmitting = false)
            }
        }
    }

    fun skipCurrentCard() {
        val current = _state.value as? StudySessionUiState.Active ?: return
        if (current.isSubmitting) return
        _state.value = current.copy(isSubmitting = true)
        scope.launch {
            try {
                skipCurrentCardInternal()
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                val latest = _state.value as? StudySessionUiState.Active
                if (latest != null) _state.value = latest.copy(isSubmitting = false)
            }
        }
    }

    private suspend fun skipCurrentCardInternal(removeCurrent: Boolean = false) {
        val prefs = store.preferences.first()
        // Undo can rewind past this card. Keep earlier snapshot indices intact.
        if (removeCurrent) queue.removeAt(currentIndex)
        val nextIndex = if (removeCurrent) currentIndex else currentIndex + 1
        if (nextIndex >= queue.size) {
            completed = true
            finishIfAnswered()
            _state.value = completeStateFor(spec, answeredCount, correctCount)
        } else {
            currentIndex = nextIndex
            val now = clock.millis()
            val reviewsById = store.reviews.first()
                .filter { it.type == ReviewType.KANJI }
                .associateBy { it.id }
            val nextCard = prepareCard(
                index = nextIndex,
                summary = queue[nextIndex],
                prefs = prefs,
                reviewsById = reviewsById,
                now = now,
            )
            val effectiveQuizFocus = if (mode == SessionMode.QUIZ) quizFocus ?: prefs.quizPrompt else null
            _state.value = StudySessionUiState.Active(
                card = nextCard,
                index = nextIndex,
                total = queue.size,
                mode = mode,
                headerSubtitle = headerSubtitleFor(spec, queue.size),
                autoPlayAudio = prefs.autoPlayAudio,
                quizFocus = effectiveQuizFocus,
                isSubmitting = false,
                canUndo = mode != SessionMode.QUIZ && undoStack.isNotEmpty(),
                guidedStrokeCheck = prefs.guidedStrokeCheck,
                cramMode = cramMode,
                correctCount = correctCount,
                wrongCount = (answeredCount - correctCount).coerceAtLeast(0),
                quizTimerSeconds = prefs.quizTimerSeconds,
                hideQuizReadingHints = prefs.hideQuizReadingHints,
                autoAdvanceQuiz = prefs.autoAdvanceQuiz,
                showRomaji = prefs.showRomaji,
                simplifyReadings = prefs.simplifyReadings,
                simplifyMeanings = prefs.simplifyMeanings,
                currentCombo = currentCombo,
                maxCombo = maxCombo,
                sessionXp = sessionXp,
                xpEventSeq = xpEventSeq,
            )
        }
    }

    fun advanceAfterQuiz() {
        val current = _state.value as? StudySessionUiState.Active ?: return
        val quiz = current.card.quiz ?: return
        if (quiz.selectedAnswer == null || current.isSubmitting) return
        _state.value = current.copy(isSubmitting = true)
        scope.launch {
            try {
                advanceInternal(wasCorrect = quiz.wasCorrect, currentCard = current.card.summary)
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                val latest = _state.value as? StudySessionUiState.Active
                if (latest != null) _state.value = latest.copy(isSubmitting = false)
            }
        }
    }

    suspend fun finishIfAnswered() {
        finishMutex.withLock {
            if (!sessionSaved && answeredCount > 0) {
                sessionSaved = true
                withContext(NonCancellable) {
                    val finishedAt = clock.millis()
                    store.finishSession(
                        SessionRecord(
                            id = sessionId,
                            mode = mode,
                            startedAt = startedAt,
                            finishedAt = finishedAt,
                            total = answeredCount,
                            correct = correctCount,
                        ),
                    )
                    runCatching {
                        val today = Instant.ofEpochMilli(finishedAt).atZone(clock.zone).toLocalDate()
                        val prefs = store.preferences.first()
                        val reviews = store.reviews.first().filter { it.type == ReviewType.KANJI }
                        val sessions = store.sessions.first()
                        val oldProfile = ForgeProfileCodec.decode(prefs.gamificationJson)
                        val matureCount = reviews.count { it.intervalDays >= 21.0 }
                        val bonusDelta = (sessionXp - correctCount * 10).coerceAtLeast(0)
                        val update = ForgeGamificationEngine.recordActivity(
                            currentProfile = oldProfile,
                            today = today,
                            reviewedDelta = answeredCount,
                            maxComboHit = maxCombo,
                            craftDelta = if (mode == SessionMode.WRITING) correctCount else 0,
                            bonusXpDelta = bonusDelta,
                            totalReviews = reviews.size,
                            matureCount = matureCount,
                        )
                        store.updatePreferences { it.copy(gamificationJson = ForgeProfileCodec.encode(update.updatedProfile)) }
                        val totalXp = ForgeGamificationEngine.totalXp(reviews, sessions, update.updatedProfile)
                        lastNewlyClaimedQuests = update.newlyClaimedQuests
                        lastNewlyUnlockedBadges = update.newlyUnlockedBadges
                        lastTotalXp = totalXp
                        lastRank = ForgeGamificationEngine.rankForXp(totalXp)
                        lastLevelSummary = ForgeGamificationEngine.computeGuidedLevel(totalXp)
                    }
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

    private fun countAnswer(wasCorrect: Boolean) {
        answeredCount += 1
        if (wasCorrect) correctCount += 1
    }

    private suspend fun advanceInternal(wasCorrect: Boolean, currentCard: KanjiSummary) {
        val prefs = store.preferences.first()
        if (mode == SessionMode.QUIZ && !wasCorrect) {
            val updated = appendMissedCard(
                existingQueue = queue,
                card = currentCard,
                retriedIds = missedCardIds,
                shouldRepeat = prefs.repeatWrongAnswers,
            )
            queue = updated.first.toMutableList()
            missedCardIds = updated.second
        }


        val nextIndex = currentIndex + 1
        if (nextIndex >= queue.size) {
            completed = true
            finishIfAnswered()
            _state.value = completeStateFor(spec, answeredCount, correctCount)
        } else {
            currentIndex = nextIndex
            val now = clock.millis()
            val reviewsById = store.reviews.first()
                .filter { it.type == ReviewType.KANJI }
                .associateBy { it.id }
            val nextCard = prepareCard(
                index = nextIndex,
                summary = queue[nextIndex],
                prefs = prefs,
                reviewsById = reviewsById,
                now = now,
            )
            val effectiveQuizFocus = if (mode == SessionMode.QUIZ) quizFocus ?: prefs.quizPrompt else null
            _state.value = StudySessionUiState.Active(
                card = nextCard,
                index = nextIndex,
                total = queue.size,
                mode = mode,
                headerSubtitle = headerSubtitleFor(spec, queue.size),
                autoPlayAudio = prefs.autoPlayAudio,
                quizFocus = effectiveQuizFocus,
                isSubmitting = false,
                canUndo = mode != SessionMode.QUIZ && undoStack.isNotEmpty(),
                guidedStrokeCheck = prefs.guidedStrokeCheck,
                cramMode = cramMode,
                correctCount = correctCount,
                wrongCount = (answeredCount - correctCount).coerceAtLeast(0),
                quizTimerSeconds = prefs.quizTimerSeconds,
                hideQuizReadingHints = prefs.hideQuizReadingHints,
                autoAdvanceQuiz = prefs.autoAdvanceQuiz,
                showRomaji = prefs.showRomaji,
                simplifyReadings = prefs.simplifyReadings,
                simplifyMeanings = prefs.simplifyMeanings,
                currentCombo = currentCombo,
                maxCombo = maxCombo,
                sessionXp = sessionXp,
                lastXpDelta = lastXpDelta,
                xpEventSeq = xpEventSeq,
                lastPromotion = lastPromotion,
            )
        }
    }

    private suspend fun buildQueue(
        spec: SessionSpec,
        kanjiReviews: List<ReviewRecord>,
        hiddenIds: Set<String>,
        remainingNew: Int,
        now: Long,
        maxDailySessionSize: Int = 30,
        prioritizeNewKanji: Boolean = false,
    ): List<KanjiSummary> = when (spec) {
        is SessionSpec.Collection -> {
            val items = store.getSetItems(spec.setId)
                .filter { it.type == ReviewType.KANJI && it.itemId !in hiddenIds }
            val summaries = catalog.getKanjiSummaries(items.map { it.itemId })
            items.mapNotNull { summaries[it.itemId] }
        }
        is SessionSpec.SingleKanji -> {
            catalog.getKanjiByCode(spec.code)?.summary?.let(::listOf).orEmpty()
        }
        is SessionSpec.SequenceSet -> {
            val deck = catalog.searchStudyDeck(
                family = spec.family,
                level = spec.level,
                offset = spec.offset,
                limit = spec.batchSize.coerceIn(1, 100),
            ).filter { it.character !in hiddenIds }
            buildStudyDeckBatch(
                deck = deck,
                reviews = kanjiReviews,
                remainingNew = remainingNew,
                now = now,
                batchSize = spec.batchSize.coerceIn(1, 100),
            )
        }
        SessionSpec.TroubleKanji -> {
            val trouble = kanjiReviews
                .filter { it.id !in hiddenIds && ReviewScheduler.isTroubleReview(it) }
                .sortedWith(
                    compareByDescending<ReviewRecord> { it.lapses }
                        .thenByDescending { it.difficulty ?: 0.0 }
                        .thenBy { it.stability ?: it.intervalDays },
                )
                .take(20)
            val byChar = catalog.getKanjiSummaries(trouble.map { it.id })
            trouble.mapNotNull { byChar[it.id] }
        }
        SessionSpec.DueOnly, SessionSpec.DailyReview -> {
            val sessionCap = maxDailySessionSize.coerceIn(1, 200)
            val due = kanjiReviews.filter { it.dueAt <= now && it.id !in hiddenIds }.sortedBy { it.dueAt }.take(sessionCap)
            val dueByChar = catalog.getKanjiSummaries(due.map { it.id })
            val dueCards = due.mapNotNull { dueByChar[it.id] }
            val seen = kanjiReviews.asSequence().map { it.id }.toSet() + hiddenIds
            val unseen = mutableListOf<KanjiSummary>()
            var pageOffset = 0
            while (spec != SessionSpec.DueOnly && unseen.size < remainingNew) {
                val page = catalog.searchKanji("", offset = pageOffset, limit = 100)
                if (page.items.isEmpty()) break
                unseen += page.items.filter { it.character !in seen }.take(remainingNew - unseen.size)
                if (!page.hasMore) break
                pageOffset += page.items.size
            }
            val ordered = if (prioritizeNewKanji) unseen + dueCards else dueCards + unseen
            ordered.distinctBy { it.code }.take(sessionCap)
        }
    }

    private suspend fun prepareCard(
        index: Int,
        summary: KanjiSummary,
        prefs: StudyPreferences,
        reviewsById: Map<String, ReviewRecord> = emptyMap(),
        now: Long = clock.millis(),
    ): StudyCardState {
        val detail = catalog.getKanji(summary.character) ?: minimalDetail(summary)
        val isNewCard = summary.character !in reviewedAtStart
        val direction = if (isNewCard) CardDirection.KANJI else prefs.cardDirection
        val spokenReading = (detail.on + detail.kun).firstOrNull().orEmpty()
        val existingReview = reviewsById[summary.character]
        val previews = if (cramMode) {
            emptyMap()
        } else {
            scheduler.previewIntervals(
                previous = existingReview,
                now = now,
                desiredRetention = prefs.desiredRetention.coerceIn(0.70, 0.99),
            ).mapValues { (_, days) -> formatCompactInterval(days) }
        }
        val note = store.observeNote(ReviewType.KANJI, summary.character).first().orEmpty()

        val quiz = if (mode == SessionMode.QUIZ) {
            buildQuizQuestion(
                index = index,
                target = summary,
                detail = detail,
                preferred = quizFocus ?: prefs.quizPrompt,
                useSmartConfusable = prefs.smartDistractors,
                blankSymbol = if (prefs.useUnderscoreBlank) "＿" else "○",
            )
        } else {
            null
        }

        return StudyCardState(
            summary = summary,
            detail = detail,
            isNewCard = isNewCard,
            cardDirection = direction,
            spokenReading = spokenReading,
            revealed = false,
            quiz = quiz,
            ratingPreviews = previews,
            userNote = note,
            reviewIntervalDays = existingReview?.intervalDays ?: 0.0,
            memoryHook = MnemonicStoryEngine.buildMemoryHook(detail, userNote = note),
            currentStage = ForgeGamificationEngine.stageFor(existingReview),
        )
    }

    private suspend fun buildQuizQuestion(
        index: Int,
        target: KanjiSummary,
        detail: KanjiDetail,
        preferred: QuizPrompt,
        useSmartConfusable: Boolean = true,
        blankSymbol: String = "○",
    ): QuizQuestionState {
        val similarFirst = if (useSmartConfusable) {
            runCatching { catalog.findSimilarKanji(detail, limit = 6) }.getOrDefault(emptyList())
                .filter { it.code != target.code }
        } else {
            emptyList()
        }
        val pool = when (spec) {
            is SessionSpec.SequenceSet -> {
                val deck = catalog.searchStudyDeck(spec.family, spec.level, limit = 100)
                if (deck.size >= 8) deck else (deck + buildSmartDistractorPool(index = index, target = target, detail = detail)).distinctBy { it.code }
            }
            else -> buildSmartDistractorPool(index = index, target = target, detail = detail)
        }
        val similarCodes = similarFirst.map { it.code }.toSet()
        val fallback = pool.filter { it.code != target.code && it.code !in similarCodes }
            .shuffled(Random(randomSeed + index))
        val distractors = (similarFirst + fallback).take(11)
        val allCandidates = (distractors + target).distinctBy { it.code }

        val includeWords = preferred == QuizPrompt.WORD ||
            preferred == QuizPrompt.MIXED ||
            preferred == QuizPrompt.EXAMPLE_TO_KANJI
        val includeSentences = preferred == QuizPrompt.SENTENCE || preferred == QuizPrompt.MIXED
        val candidateInfos = catalog.getQuizCandidates(
            codes = allCandidates.map { it.code },
            includeWords = includeWords,
            includeSentences = includeSentences,
        )

        val targetInfo = candidateInfos[target.code]
        val hasReading = !targetInfo?.readings.isNullOrEmpty() || detail.on.isNotEmpty() || detail.kun.isNotEmpty()
        val hasWord = !targetInfo?.sampleWord.isNullOrBlank() ||
            detail.words.any { word -> word.forms.any { it.contains(target.character) } }
        val hasSentence = !targetInfo?.sampleSentence.isNullOrBlank() ||
            detail.sentences.any { it.plainText.isNotBlank() }

        val prompt = resolveQuizPrompt(preferred, index, hasReading, hasWord, hasSentence)

        fun answerText(item: KanjiSummary): String {
            val info: QuizCandidateInfo? = candidateInfos[item.code]
            return when (prompt) {
                QuizPrompt.INFO_TO_KANJI, QuizPrompt.EXAMPLE_TO_KANJI -> item.character
                QuizPrompt.MEANING, QuizPrompt.MIXED, QuizPrompt.TYPED_MEANING -> item.meaning.ifBlank { item.character }
                QuizPrompt.READING, QuizPrompt.TYPED_READING -> {
                    val reading = info?.readings?.firstOrNull()
                        ?: if (item.code == target.code) (detail.on + detail.kun).firstOrNull() else null
                    reading.orEmpty().ifBlank { item.meaning }
                }
                QuizPrompt.WORD -> {
                    val word = info?.sampleWord ?: if (item.code == target.code) {
                        detail.words.asSequence().flatMap { it.forms.asSequence() }
                            .firstOrNull { it.contains(item.character) }
                    } else null
                    word.orEmpty().ifBlank { item.meaning }
                }
                QuizPrompt.SENTENCE -> {
                    val sentence = info?.sampleSentence ?: if (item.code == target.code) {
                        detail.sentences.firstOrNull { it.plainText.isNotBlank() }?.plainText
                    } else null
                    sentence.orEmpty().ifBlank { item.meaning }
                }
                QuizPrompt.LISTENING -> {
                    val meaning = item.meaning.ifBlank { item.character }
                    "${item.character} · $meaning"
                }
            }
        }

        val correct = answerText(target)
        val isTyped = prompt == QuizPrompt.TYPED_READING || prompt == QuizPrompt.TYPED_MEANING
        val isListening = prompt == QuizPrompt.LISTENING
        val acceptedAnswers = when (prompt) {
            QuizPrompt.TYPED_READING -> {
                val all = (targetInfo?.readings.orEmpty() + detail.on + detail.kun).filter(String::isNotBlank).distinct()
                if (all.isNotEmpty()) all else listOf(correct)
            }
            QuizPrompt.TYPED_MEANING -> {
                listOfNotNull(
                    target.meaning.takeIf(String::isNotBlank),
                    detail.translation.takeIf(String::isNotBlank),
                ).distinct().ifEmpty { listOf(correct) }
            }
            else -> listOf(correct)
        }
        val optionLimit = if (prompt == QuizPrompt.SENTENCE) 4 else 6
        val options = if (isTyped) {
            emptyList()
        } else if (useSmartConfusable && similarFirst.isNotEmpty()) {
            val similarCodes = similarFirst.map { it.code }.toSet()
            val rnd = Random(randomSeed + 31L * index)
            val similarAnswers = distractors
                .filter { it.code in similarCodes }
                .map(::answerText)
                .filter { it.isNotBlank() && it != correct }
                .distinct()
                .take(2)
            val otherAnswers = distractors
                .filter { it.code !in similarCodes }
                .map(::answerText)
                .filter { it.isNotBlank() && it != correct && it !in similarAnswers }
                .distinct()
                .shuffled(rnd)
            val neededDistractors = optionLimit - 1
            val chosen = (similarAnswers + otherAnswers).take(neededDistractors)
            if (chosen.size < neededDistractors) {
                makeQuizOptions(
                    correct = correct,
                    distractors = distractors.map(::answerText),
                    limit = optionLimit,
                    random = rnd,
                )
            } else {
                (chosen + correct).shuffled(rnd)
            }
        } else {
            makeQuizOptions(
                correct = correct,
                distractors = distractors.map(::answerText),
                limit = optionLimit,
                random = Random(randomSeed + 31L * index),
            )
        }
        val optionToKanjiChar = buildMap {
            distractors.forEach { cand ->
                val text = answerText(cand)
                if (text.isNotBlank() && text != correct) {
                    putIfAbsent(text, cand.character)
                }
            }
            put(correct, target.character)
        }
        val exampleWordEntry = if (prompt == QuizPrompt.EXAMPLE_TO_KANJI) {
            detail.words
                .sortedByDescending { it.common }
                .firstOrNull { word -> word.forms.any { it.contains(target.character) } }
        } else {
            null
        }
        val exampleForm = exampleWordEntry?.forms?.firstOrNull { it.contains(target.character) }
            ?: if (prompt == QuizPrompt.EXAMPLE_TO_KANJI) targetInfo?.sampleWord else null
        val maskedExampleWord = exampleForm?.replace(target.character, blankSymbol)
        val exampleReading = exampleWordEntry?.readings?.firstOrNull()?.takeIf(String::isNotBlank)
        val exampleMeaning = exampleWordEntry?.let { word ->
            word.glosses.take(2).joinToString("; ").ifBlank { word.translation }.takeIf(String::isNotBlank)
        }
        return QuizQuestionState(
            prompt = prompt,
            options = options,
            correctAnswer = correct,
            acceptedAnswers = acceptedAnswers,
            isTyped = isTyped,
            isListening = isListening,
            optionToKanjiChar = optionToKanjiChar,
            maskedExampleWord = maskedExampleWord,
            exampleReading = exampleReading,
            exampleMeaning = exampleMeaning,
        )
    }

    private suspend fun buildSmartDistractorPool(
        index: Int,
        target: KanjiSummary,
        detail: KanjiDetail,
    ): List<KanjiSummary> {
        val collected = linkedMapOf<Int, KanjiSummary>()
        target.jlpt?.let { jlptLevel ->
            catalog.searchKanji("", KanjiFilter(jlpt = jlptLevel), limit = 60).items
                .forEach { if (it.code != target.code) collected.putIfAbsent(it.code, it) }
        }
        val radicalCode = detail.classicalRadical ?: detail.radicals.firstOrNull()?.code
        if (radicalCode != null && collected.size < 24) {
            catalog.searchKanji("", KanjiFilter(radical = radicalCode), limit = 40).items
                .forEach { if (it.code != target.code) collected.putIfAbsent(it.code, it) }
        }
        if (target.strokeCount != null && collected.size < 24) {
            catalog.searchKanji("", KanjiFilter(strokeCount = target.strokeCount), limit = 40).items
                .forEach { if (it.code != target.code) collected.putIfAbsent(it.code, it) }
        }
        if (collected.size < 16) {
            catalog.searchKanji("", offset = (index * 11) % 6500, limit = 100).items
                .forEach { if (it.code != target.code) collected.putIfAbsent(it.code, it) }
        }
        return collected.values.toList()
    }

    private fun buildStudyDeckBatch(
        deck: List<KanjiSummary>,
        reviews: List<ReviewRecord>,
        remainingNew: Int,
        now: Long,
        batchSize: Int,
    ): List<KanjiSummary> {
        if (batchSize <= 0) return emptyList()
        val reviewed = reviews.asSequence()
            .filter { it.type == ReviewType.KANJI }
            .associateBy { it.id }
        val unseen = deck.filter { it.character !in reviewed }.take(remainingNew.coerceAtLeast(0))
        val practiced = deck.mapNotNull { item -> reviewed[item.character]?.let { it to item } }
        val due = practiced.filter { it.first.dueAt <= now }.sortedBy { it.first.dueAt }.map { it.second }
        val actionable = (unseen + due).distinctBy { it.character }
        if (actionable.isNotEmpty()) {
            return actionable.take(batchSize)
        }
        val older = practiced.sortedBy { it.first.lastReviewedAt }.map { it.second }
        return older.distinctBy { it.character }.take(batchSize)
    }

    private fun makeQuizOptions(
        correct: String,
        distractors: List<String>,
        limit: Int,
        random: Random,
    ): List<String> {
        if (correct.isBlank() || limit <= 0) return emptyList()
        val answers = (distractors + correct).filter(String::isNotBlank).distinct()
        if (answers.size <= limit) return answers.shuffled(random)
        return (answers.filterNot { it == correct }.shuffled(random).take(limit - 1) + correct).shuffled(random)
    }

    private fun resolveQuizPrompt(
        preferred: QuizPrompt,
        position: Int,
        hasReading: Boolean,
        hasWord: Boolean,
        hasSentence: Boolean,
    ): QuizPrompt {
        val available = buildList {
            add(QuizPrompt.MEANING)
            if (hasReading) add(QuizPrompt.READING)
            if (hasWord) add(QuizPrompt.WORD)
            if (hasSentence) add(QuizPrompt.SENTENCE)
        }
        return when (preferred) {
            QuizPrompt.INFO_TO_KANJI -> QuizPrompt.INFO_TO_KANJI
            QuizPrompt.EXAMPLE_TO_KANJI -> if (hasWord) QuizPrompt.EXAMPLE_TO_KANJI else QuizPrompt.INFO_TO_KANJI
            QuizPrompt.MIXED -> available[position.mod(available.size)]
            QuizPrompt.READING -> if (hasReading) QuizPrompt.READING else QuizPrompt.MEANING
            QuizPrompt.TYPED_READING -> if (hasReading) QuizPrompt.TYPED_READING else QuizPrompt.TYPED_MEANING
            QuizPrompt.TYPED_MEANING -> QuizPrompt.TYPED_MEANING
            QuizPrompt.LISTENING -> if (hasReading) QuizPrompt.LISTENING else QuizPrompt.MEANING
            QuizPrompt.WORD -> when {
                hasWord -> QuizPrompt.WORD
                hasReading -> QuizPrompt.READING
                else -> QuizPrompt.MEANING
            }
            QuizPrompt.SENTENCE -> when {
                hasSentence -> QuizPrompt.SENTENCE
                hasReading -> QuizPrompt.READING
                else -> QuizPrompt.MEANING
            }
            QuizPrompt.MEANING -> QuizPrompt.MEANING
        }
    }

    private fun appendMissedCard(
        existingQueue: List<KanjiSummary>,
        card: KanjiSummary,
        retriedIds: Set<String>,
        shouldRepeat: Boolean,
    ): Pair<List<KanjiSummary>, Set<String>> {
        if (!shouldRepeat || card.character in retriedIds) return existingQueue to retriedIds
        return (existingQueue + card) to (retriedIds + card.character)
    }

    private fun headerSubtitleFor(spec: SessionSpec, size: Int): String? = when (spec) {
        is SessionSpec.SequenceSet -> {
            val unit = if (size == 1) "CARD" else "CARDS"
            "${spec.family.levelLabel(spec.level)} · SET ${spec.offset / 10 + 1} · $size $unit"
        }
        SessionSpec.TroubleKanji -> "Trouble kanji · $size ${if (size == 1) "card" else "cards"}"
        else -> null
    }

    private fun emptyStateFor(spec: SessionSpec): StudySessionUiState.Empty = when (spec) {
        is SessionSpec.SequenceSet -> StudySessionUiState.Empty(
            title = "No cards are ready in this set right now.",
            message = "No reviews are due here, and today's new-kanji limit may be reached. Choose another set or come back tomorrow.",
            backLabel = "Back to sets",
        )
        is SessionSpec.Collection -> StudySessionUiState.Empty(
            title = "No characters to study.",
            message = "Add kanji to this collection first, then start a study session.",
            backLabel = "Back to collection",
        )
        is SessionSpec.SingleKanji -> StudySessionUiState.Empty(
            title = "Character unavailable.",
            message = "This kanji could not be loaded from the local catalog.",
            backLabel = "Back to character",
        )
        SessionSpec.TroubleKanji -> StudySessionUiState.Empty(
            title = "No trouble kanji right now.",
            message = "Kanji with repeated lapses or high FSRS difficulty will appear here automatically.",
            backLabel = "Back to progress",
        )
        SessionSpec.DueOnly -> StudySessionUiState.Empty(
            title = "You’re all caught up.",
            message = "No kanji reviews are due right now.",
            backLabel = "Back to study",
        )
        SessionSpec.DailyReview -> StudySessionUiState.Empty(
            title = "You’re all caught up.",
            message = "No due or new kanji are waiting right now. Choose a character from the library to practice it directly.",
            backLabel = "Back to study",
        )
    }

    private fun completeStateFor(
        spec: SessionSpec,
        answered: Int,
        correct: Int,
    ): StudySessionUiState.Complete = when (spec) {
        is SessionSpec.SequenceSet -> StudySessionUiState.Complete(
            title = "${spec.family.levelLabel(spec.level)} set ${spec.offset / 10 + 1} complete.",
            message = "$answered cards practiced.",
            mode = mode,
            answeredCount = answered,
            correctCount = correct,
            backLabel = "Back to sets",
            maxCombo = maxCombo,
            xpEarned = sessionXp,
            promotions = sessionPromotions.toList(),
            missedKanji = missedKanjiByCode.values.toList(),
            newlyCompletedQuests = lastNewlyClaimedQuests,
            newlyUnlockedBadges = lastNewlyUnlockedBadges,
            currentRank = lastRank,
            totalXp = lastTotalXp,
            levelSummary = lastLevelSummary,
        )
        is SessionSpec.Collection -> StudySessionUiState.Complete(
            title = "Collection session complete.",
            message = "$answered cards practiced.",
            mode = mode,
            answeredCount = answered,
            correctCount = correct,
            backLabel = "Back to collection",
            maxCombo = maxCombo,
            xpEarned = sessionXp,
            promotions = sessionPromotions.toList(),
            missedKanji = missedKanjiByCode.values.toList(),
            newlyCompletedQuests = lastNewlyClaimedQuests,
            newlyUnlockedBadges = lastNewlyUnlockedBadges,
            currentRank = lastRank,
            totalXp = lastTotalXp,
            levelSummary = lastLevelSummary,
        )
        is SessionSpec.SingleKanji -> StudySessionUiState.Complete(
            title = "Practice complete.",
            message = "$answered card practiced.",
            mode = mode,
            answeredCount = answered,
            correctCount = correct,
            backLabel = "Back to character",
            maxCombo = maxCombo,
            xpEarned = sessionXp,
            promotions = sessionPromotions.toList(),
            missedKanji = missedKanjiByCode.values.toList(),
            newlyCompletedQuests = lastNewlyClaimedQuests,
            newlyUnlockedBadges = lastNewlyUnlockedBadges,
            currentRank = lastRank,
            totalXp = lastTotalXp,
            levelSummary = lastLevelSummary,
        )
        SessionSpec.TroubleKanji -> StudySessionUiState.Complete(
            title = "Trouble kanji review complete.",
            message = "$answered cards practiced.",
            mode = mode,
            answeredCount = answered,
            correctCount = correct,
            backLabel = "Back to progress",
            maxCombo = maxCombo,
            xpEarned = sessionXp,
            promotions = sessionPromotions.toList(),
            missedKanji = missedKanjiByCode.values.toList(),
            newlyCompletedQuests = lastNewlyClaimedQuests,
            newlyUnlockedBadges = lastNewlyUnlockedBadges,
            currentRank = lastRank,
            totalXp = lastTotalXp,
            levelSummary = lastLevelSummary,
        )
        SessionSpec.DueOnly, SessionSpec.DailyReview -> StudySessionUiState.Complete(
            title = "Session complete.",
            message = "$answered cards practiced.",
            mode = mode,
            answeredCount = answered,
            correctCount = correct,
            backLabel = "Back to study",
            maxCombo = maxCombo,
            xpEarned = sessionXp,
            promotions = sessionPromotions.toList(),
            missedKanji = missedKanjiByCode.values.toList(),
            newlyCompletedQuests = lastNewlyClaimedQuests,
            newlyUnlockedBadges = lastNewlyUnlockedBadges,
            currentRank = lastRank,
            totalXp = lastTotalXp,
            levelSummary = lastLevelSummary,
        )
    }

    private fun minimalDetail(summary: KanjiSummary) = KanjiDetail(
        summary = summary,
        translation = "",
        on = emptyList(),
        kun = emptyList(),
        nanori = emptyList(),
        romanizedReading = "",
        strokePaths = emptyList(),
        radicals = emptyList(),
        decomposition = "",
        classicalRadical = null,
        notes = "",
        words = emptyList(),
        sentences = emptyList(),
        names = emptyList(),
    )
}

class StudySessionViewModel(
    mode: SessionMode,
    spec: SessionSpec,
    catalog: ReferenceCatalog,
    store: StudyStore,
    clock: Clock,
    applicationScope: CoroutineScope,
    quizFocus: QuizPrompt? = null,
    cramMode: Boolean = false,
) : ViewModel() {
    private val controller = StudySessionController(
        mode = mode,
        spec = spec,
        catalog = catalog,
        store = store,
        clock = clock,
        scope = viewModelScope,
        saveScope = applicationScope,
        quizFocus = quizFocus,
        cramMode = cramMode,
    )

    val state: StateFlow<StudySessionUiState> = controller.state

    private val _exitCompleted = MutableStateFlow(false)
    val exitCompleted: StateFlow<Boolean> = _exitCompleted.asStateFlow()

    fun reveal() = controller.reveal()
    fun rate(rating: Rating) = controller.rate(rating)
    fun undoLastRating() = controller.undoLastRating()
    fun saveInlineNote(text: String) = controller.saveInlineNote(text)
    fun restartMissedOnly() = controller.restartMissedOnly()
    fun toggleGuidedStrokeCheck(enabled: Boolean) = controller.toggleGuidedStrokeCheck(enabled)
    fun selectQuizOption(option: String?) = controller.selectQuizOption(option)
    fun submitTypedAnswer(answer: String) = controller.submitTypedAnswer(answer)
    fun advanceAfterQuiz() = controller.advanceAfterQuiz()
    fun buryCurrentCard() = controller.buryCurrentCard()
    fun suspendCurrentCard() = controller.suspendCurrentCard()
    fun skipCurrentCard() = controller.skipCurrentCard()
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
