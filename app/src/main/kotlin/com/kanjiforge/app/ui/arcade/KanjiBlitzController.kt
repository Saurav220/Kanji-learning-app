package com.kanjiforge.app.ui.arcade

import com.kanjiforge.app.domain.SessionActivity
import com.kanjiforge.app.domain.ArcadeSession
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kanjiforge.app.data.reference.ReferenceCatalog
import com.kanjiforge.app.data.reference.model.KanjiFilter
import com.kanjiforge.app.data.reference.model.KanjiSummary
import com.kanjiforge.app.data.reference.model.QuizCandidateInfo
import com.kanjiforge.app.domain.DailyForgeQuest
import com.kanjiforge.app.domain.ForgeGamificationEngine
import com.kanjiforge.app.domain.ForgeMilestoneBadge
import com.kanjiforge.app.domain.ForgeProfileCodec
import com.kanjiforge.app.domain.ForgeRank
import com.kanjiforge.app.domain.GuidedLevelSummary
import com.kanjiforge.app.domain.Rating
import com.kanjiforge.app.domain.ReviewScheduler
import com.kanjiforge.app.domain.ReviewType
import com.kanjiforge.app.domain.StudyStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import kotlin.math.roundToInt
import kotlin.random.Random

enum class BlitzDeckSource(val label: String, val jlptLevel: Int?) {
    SMART("Smart Mix", null),
    DUE_TROUBLE("Due & Trouble", null),
    JLPT_5("N5", 5),
    JLPT_4("N4", 4),
    JLPT_3("N3", 3),
    JLPT_2("N2", 2),
    JLPT_1("N1", 1),
}

enum class BlitzPromptKind(val label: String) {
    MEANING("Meanings"),
    READING("Readings"),
    KANJI("Find Kanji"),
    MIXED("Wild Mix"),
}

data class BlitzQuestion(
    val target: KanjiSummary,
    val promptKind: BlitzPromptKind,
    val promptHeadline: String,
    val promptSubline: String,
    val isKanjiPrompt: Boolean,
    val options: List<String>,
    val correctOption: String,
    val optionToKanjiChar: Map<String, String>,
)

enum class BlitzFeedback { NONE, CORRECT, WRONG }

sealed interface KanjiBlitzUiState {
    data class Setup(
        val selectedDeck: BlitzDeckSource,
        val selectedPrompt: BlitzPromptKind,
        val updateSrs: Boolean,
        val bestScore: Int,
        val bestCombo: Int,
    ) : KanjiBlitzUiState

    data object Loading : KanjiBlitzUiState

    data class Playing(
        val question: BlitzQuestion,
        val timeLeftMs: Long,
        val totalTimeMs: Long = BLITZ_DURATION_MS,
        val score: Int,
        val combo: Int,
        val maxCombo: Int,
        val correctCount: Int,
        val wrongCount: Int,
        val selectedOption: String? = null,
        val lastDeltaText: String? = null,
        val lastFeedback: BlitzFeedback = BlitzFeedback.NONE,
        val lastHookHint: String? = null,
        val isAnswerLocked: Boolean = false,
        val updateSrs: Boolean = false,
        val xpEarnedSoFar: Int = 0,
        val xpEventSeq: Int = 0,
        val lastXpDelta: Int = 0,
    ) : KanjiBlitzUiState

    data class Finished(
        val score: Int,
        val isNewBest: Boolean,
        val bestScore: Int,
        val correctCount: Int,
        val wrongCount: Int,
        val maxCombo: Int,
        val xpEarned: Int,
        val missedKanji: List<KanjiSummary>,
        val newlyCompletedQuests: List<DailyForgeQuest>,
        val newlyUnlockedBadges: List<ForgeMilestoneBadge>,
        val rank: ForgeRank,
        val totalXp: Int,
        val levelSummary: GuidedLevelSummary,
    ) : KanjiBlitzUiState

    data class Empty(val message: String) : KanjiBlitzUiState

    companion object {
        const val BLITZ_DURATION_MS = 60_000L
    }
}

class KanjiBlitzController(
    private val catalog: ReferenceCatalog,
    private val store: StudyStore,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val scope: CoroutineScope,
    initialJlpt: Int? = null,
    private val randomSeed: Long = clock.millis(),
    private val autoRunTimer: Boolean = true,
) {
    private var selectedDeck: BlitzDeckSource = when (initialJlpt) {
        5 -> BlitzDeckSource.JLPT_5
        4 -> BlitzDeckSource.JLPT_4
        3 -> BlitzDeckSource.JLPT_3
        2 -> BlitzDeckSource.JLPT_2
        1 -> BlitzDeckSource.JLPT_1
        else -> BlitzDeckSource.SMART
    }
    private var selectedPrompt: BlitzPromptKind = BlitzPromptKind.MIXED
    private var updateSrs: Boolean = false
    private var bestScore: Int = 0
    private var bestCombo: Int = 0

    private val _state = MutableStateFlow<KanjiBlitzUiState>(
        KanjiBlitzUiState.Setup(
            selectedDeck = selectedDeck,
            selectedPrompt = selectedPrompt,
            updateSrs = updateSrs,
            bestScore = 0,
            bestCombo = 0,
        ),
    )
    val state: StateFlow<KanjiBlitzUiState> = _state.asStateFlow()

    private var timerJob: Job? = null
    private var advanceJob: Job? = null
    private var pool: List<KanjiSummary> = emptyList()
    private var candidateInfoByCode: Map<Int, QuizCandidateInfo> = emptyMap()
    private val session = ArcadeSession(SessionActivity.BLITZ)
    private var questionIndex = 0
    private var score = 0
    private var combo = 0
    private var maxCombo = 0
    private var correctCount = 0
    private var wrongCount = 0
    private var xpEarned = 0
    private var xpEventSeq = 0
    private var timeLeftMs = KanjiBlitzUiState.BLITZ_DURATION_MS
    private var finished = false
    private val missedByCode = linkedMapOf<Int, KanjiSummary>()

    init {
        scope.launch {
            val profile = ForgeProfileCodec.decode(store.preferences.first().gamificationJson)
            bestScore = profile.blitzBestScore
            bestCombo = profile.blitzBestCombo
            val cur = _state.value
            if (cur is KanjiBlitzUiState.Setup) {
                _state.value = cur.copy(bestScore = bestScore, bestCombo = bestCombo)
            }
        }
    }

    fun selectDeck(deck: BlitzDeckSource) {
        selectedDeck = deck
        val cur = _state.value
        if (cur is KanjiBlitzUiState.Setup) _state.value = cur.copy(selectedDeck = deck)
    }

    fun selectPrompt(prompt: BlitzPromptKind) {
        selectedPrompt = prompt
        val cur = _state.value
        if (cur is KanjiBlitzUiState.Setup) _state.value = cur.copy(selectedPrompt = prompt)
    }

    fun toggleUpdateSrs(enabled: Boolean) {
        updateSrs = enabled
        val cur = _state.value
        if (cur is KanjiBlitzUiState.Setup) _state.value = cur.copy(updateSrs = enabled)
    }

    fun backToSetup() {
        stopTimers()
        _state.value = KanjiBlitzUiState.Setup(
            selectedDeck = selectedDeck,
            selectedPrompt = selectedPrompt,
            updateSrs = updateSrs,
            bestScore = bestScore,
            bestCombo = bestCombo,
        )
    }

    fun startRound() {
        stopTimers()
        finished = false
        questionIndex = 0
        score = 0
        combo = 0
        maxCombo = 0
        correctCount = 0
        wrongCount = 0
        xpEarned = 0
        xpEventSeq = 0
        timeLeftMs = KanjiBlitzUiState.BLITZ_DURATION_MS
        missedByCode.clear()

        scope.launch {
            _state.value = KanjiBlitzUiState.Loading
            try {
                val now = clock.millis()
                val reviews = store.reviews.first().filter { it.type == ReviewType.KANJI }
                val loadedPool = loadCandidatePool(reviews, now)
                if (loadedPool.size < 4) {
                    _state.value = KanjiBlitzUiState.Empty(
                        "Need at least 4 kanji to run a Blitz round. Choose Smart Mix or a JLPT level.",
                    )
                    return@launch
                }
                pool = loadedPool.shuffled(Random(randomSeed))
                candidateInfoByCode = catalog.getQuizCandidates(
                    codes = pool.map { it.code },
                    includeWords = false,
                    includeSentences = false,
                )
                val firstQ = buildQuestion(0)
                session.start(clock.millis())
                _state.value = KanjiBlitzUiState.Playing(
                    question = firstQ,
                    timeLeftMs = timeLeftMs,
                    score = 0,
                    combo = 0,
                    maxCombo = 0,
                    correctCount = 0,
                    wrongCount = 0,
                    updateSrs = updateSrs,
                )
                if (autoRunTimer) {
                    startCountdown()
                }
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                _state.value = KanjiBlitzUiState.Empty(error.message ?: "Could not load Blitz deck.")
            }
        }
    }

    fun answer(option: String) {
        val current = _state.value as? KanjiBlitzUiState.Playing ?: return
        if (current.isAnswerLocked || finished) return

        val q = current.question
        val isCorrect = option == q.correctOption
        val now = clock.millis()

        session.answer(q.target.character, isCorrect, now)
        if (isCorrect) {
            combo += 1
            if (combo > maxCombo) maxCombo = combo
            correctCount += 1
            val mult = ForgeGamificationEngine.comboMultiplier(combo)
            val points = (10 * mult).roundToInt()
            val actionXp = ForgeGamificationEngine.xpForAction(5, combo)
            score += points
            xpEarned += actionXp
            xpEventSeq += 1
            timeLeftMs = (timeLeftMs + CORRECT_TIME_BONUS_MS).coerceAtMost(KanjiBlitzUiState.BLITZ_DURATION_MS)
            _state.value = current.copy(
                score = score,
                combo = combo,
                maxCombo = maxCombo,
                correctCount = correctCount,
                timeLeftMs = timeLeftMs,
                selectedOption = option,
                lastDeltaText = "+$points · +1.5s",
                lastFeedback = BlitzFeedback.CORRECT,
                lastHookHint = null,
                isAnswerLocked = true,
                xpEarnedSoFar = xpEarned,
                xpEventSeq = xpEventSeq,
                lastXpDelta = actionXp,
            )
            if (updateSrs) {
                scope.launch { runCatching { store.recordReview(ReviewType.KANJI, q.target.character, Rating.GOOD, now) } }
            }
            scheduleNextQuestion(delayMs = CORRECT_ADVANCE_MS)
        } else {
            combo = 0
            wrongCount += 1
            missedByCode[q.target.code] = q.target
            timeLeftMs = (timeLeftMs - WRONG_TIME_PENALTY_MS).coerceAtLeast(0L)
            val confusedChar = q.optionToKanjiChar[option]
            if (!confusedChar.isNullOrBlank() && confusedChar != q.target.character) {
                scope.launch { runCatching { store.recordConfusion(q.target.character, confusedChar, now) } }
            }
            if (updateSrs) {
                scope.launch { runCatching { store.recordReview(ReviewType.KANJI, q.target.character, Rating.AGAIN, now) } }
            }
            val readingHint = candidateInfoByCode[q.target.code]?.readings?.firstOrNull().orEmpty()
            val hookHint = "${q.target.character} = ${shortMeaning(q.target.meaning)}" +
                if (readingHint.isNotBlank()) " · $readingHint" else ""
            _state.value = current.copy(
                combo = 0,
                wrongCount = wrongCount,
                timeLeftMs = timeLeftMs,
                selectedOption = option,
                lastDeltaText = "−2.5s",
                lastFeedback = BlitzFeedback.WRONG,
                lastHookHint = hookHint,
                isAnswerLocked = true,
            )
            if (timeLeftMs <= 0L) {
                finishRound()
            } else {
                scheduleNextQuestion(delayMs = WRONG_ADVANCE_MS)
            }
        }
    }

    fun expireTimerForTest() {
        timeLeftMs = 0L
        finishRound()
    }

    fun finishEarly() {
        if (!finished && _state.value is KanjiBlitzUiState.Playing) {
            finishRound()
        }
    }

    fun stopTimers() {
        timerJob?.cancel()
        timerJob = null
        advanceJob?.cancel()
        advanceJob = null
    }

    private fun startCountdown() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (!finished && timeLeftMs > 0L) {
                delay(TIMER_TICK_MS)
                timeLeftMs = (timeLeftMs - TIMER_TICK_MS).coerceAtLeast(0L)
                val current = _state.value
                if (current is KanjiBlitzUiState.Playing) {
                    _state.value = current.copy(timeLeftMs = timeLeftMs)
                }
                if (timeLeftMs <= 0L) {
                    finishRound()
                    break
                }
            }
        }
    }

    private fun scheduleNextQuestion(delayMs: Long) {
        advanceJob?.cancel()
        advanceJob = scope.launch {
            delay(delayMs)
            if (finished || timeLeftMs <= 0L) {
                finishRound()
                return@launch
            }
            questionIndex += 1
            val nextQ = buildQuestion(questionIndex)
            _state.value = KanjiBlitzUiState.Playing(
                question = nextQ,
                timeLeftMs = timeLeftMs,
                score = score,
                combo = combo,
                maxCombo = maxCombo,
                correctCount = correctCount,
                wrongCount = wrongCount,
                updateSrs = updateSrs,
                xpEarnedSoFar = xpEarned,
                xpEventSeq = xpEventSeq,
            )
        }
    }

    private fun finishRound() {
        if (finished) return
        finished = true
        stopTimers()

        val finalScore = score
        val finalCorrect = correctCount
        val finalWrong = wrongCount
        val finalMaxCombo = maxCombo
        val finalXp = xpEarned
        val missedList = missedByCode.values.toList()

        val now = clock.millis()
        val record = session.finish(now, finalCorrect + finalWrong, finalCorrect) ?: return
        scope.launch {
            if (record.total > 0) store.finishSession(record)
            val today = Instant.ofEpochMilli(now).atZone(clock.zone).toLocalDate()
            val prefs = store.preferences.first()
            val reviews = store.reviews.first().filter { it.type == ReviewType.KANJI }
            val sessions = store.sessions.first()
            val oldProfile = ForgeProfileCodec.decode(prefs.gamificationJson)
            val isNewBest = finalScore > oldProfile.blitzBestScore && finalScore > 0
            val matureCount = reviews.count { it.intervalDays >= 21.0 }

            val update = ForgeGamificationEngine.recordActivity(
                currentProfile = session.withResults(oldProfile),
                today = today,
                reviewedDelta = finalCorrect + finalWrong,
                maxComboHit = finalMaxCombo,
                craftDelta = finalCorrect,
                bonusXpDelta = finalXp,
                blitzScore = finalScore,
                blitzCombo = finalMaxCombo,
                totalReviews = reviews.size,
                matureCount = matureCount,
                currentStreak = 0,
            )
            store.updatePreferences { it.copy(gamificationJson = ForgeProfileCodec.encode(update.updatedProfile)) }
            bestScore = update.updatedProfile.blitzBestScore
            bestCombo = update.updatedProfile.blitzBestCombo

            val totalXp = ForgeGamificationEngine.totalXp(reviews, sessions, update.updatedProfile)
            val rank = ForgeGamificationEngine.rankForXp(totalXp)
            val levelSummary = ForgeGamificationEngine.computeGuidedLevel(totalXp)

            _state.value = KanjiBlitzUiState.Finished(
                score = finalScore,
                isNewBest = isNewBest,
                bestScore = bestScore,
                correctCount = finalCorrect,
                wrongCount = finalWrong,
                maxCombo = finalMaxCombo,
                xpEarned = update.totalBonusXpAwarded,
                missedKanji = missedList,
                newlyCompletedQuests = update.newlyClaimedQuests,
                newlyUnlockedBadges = update.newlyUnlockedBadges,
                rank = rank,
                totalXp = totalXp,
                levelSummary = levelSummary,
            )
        }
    }

    private suspend fun loadCandidatePool(
        reviews: List<com.kanjiforge.app.domain.ReviewRecord>,
        now: Long,
    ): List<KanjiSummary> {
        val deck = selectedDeck
        return when {
            deck.jlptLevel != null -> {
                catalog.searchKanji("", KanjiFilter(jlpt = deck.jlptLevel), limit = 80).items
            }
            deck == BlitzDeckSource.DUE_TROUBLE -> {
                val targetIds = reviews
                    .filter { it.dueAt <= now || ReviewScheduler.isTroubleReview(it) }
                    .sortedBy { it.dueAt }
                    .take(80)
                    .map { it.id }
                val fetched = if (targetIds.isEmpty()) emptyList() else catalog.getKanjiSummaries(targetIds).values.toList()
                if (fetched.size >= 8) {
                    fetched
                } else {
                    (fetched + catalog.searchKanji("", KanjiFilter(jlpt = 5), limit = 80).items).distinctBy { it.code }
                }
            }
            else -> {
                val studiedIds = reviews.sortedByDescending { it.lastReviewedAt }.take(40).map { it.id }
                val studied = if (studiedIds.isEmpty()) emptyList() else catalog.getKanjiSummaries(studiedIds).values.toList()
                val n5 = catalog.searchKanji("", KanjiFilter(jlpt = 5), limit = 60).items
                (studied + n5).distinctBy { it.code }.take(80)
            }
        }
    }

    private fun buildQuestion(index: Int): BlitzQuestion {
        val target = pool[index % pool.size]
        val rnd = Random(randomSeed + 97L * index)
        val targetInfo = candidateInfoByCode[target.code]
        val hasReading = !targetInfo?.readings.isNullOrEmpty()

        val resolvedKind = when (selectedPrompt) {
            BlitzPromptKind.MEANING -> BlitzPromptKind.MEANING
            BlitzPromptKind.READING -> if (hasReading) BlitzPromptKind.READING else BlitzPromptKind.MEANING
            BlitzPromptKind.KANJI -> BlitzPromptKind.KANJI
            BlitzPromptKind.MIXED -> {
                val options = buildList {
                    add(BlitzPromptKind.MEANING)
                    add(BlitzPromptKind.KANJI)
                    if (hasReading) add(BlitzPromptKind.READING)
                }
                options[index % options.size]
            }
        }

        fun answerFor(item: KanjiSummary): String {
            val info = candidateInfoByCode[item.code]
            return when (resolvedKind) {
                BlitzPromptKind.KANJI -> item.character
                BlitzPromptKind.READING -> info?.readings?.firstOrNull().orEmpty().ifBlank { shortMeaning(item.meaning) }
                else -> shortMeaning(item.meaning).ifBlank { item.character }
            }
        }

        val correct = answerFor(target)
        val distractors = pool.filter { it.code != target.code }.shuffled(rnd)
        val optionMap = linkedMapOf<String, String>(correct to target.character)
        for (cand in distractors) {
            if (optionMap.size >= 4) break
            val label = answerFor(cand)
            if (label.isNotBlank() && label !in optionMap) {
                optionMap[label] = cand.character
            }
        }
        val options = optionMap.keys.toList().shuffled(rnd)
        val headline = if (resolvedKind == BlitzPromptKind.KANJI) {
            shortMeaning(target.meaning).ifBlank { target.character }
        } else {
            target.character
        }
        val subline = when (resolvedKind) {
            BlitzPromptKind.MEANING -> "Pick the meaning"
            BlitzPromptKind.READING -> "Pick the reading"
            BlitzPromptKind.KANJI -> targetInfo?.readings?.firstOrNull()?.let { "Pick the kanji · $it" } ?: "Pick the kanji"
            BlitzPromptKind.MIXED -> "Pick the answer"
        }

        return BlitzQuestion(
            target = target,
            promptKind = resolvedKind,
            promptHeadline = headline,
            promptSubline = subline,
            isKanjiPrompt = resolvedKind == BlitzPromptKind.KANJI,
            options = options,
            correctOption = correct,
            optionToKanjiChar = optionMap,
        )
    }

    private fun shortMeaning(raw: String): String =
        raw.split(';', ',').firstOrNull()?.trim().orEmpty().ifBlank { raw }

    companion object {
        private const val TIMER_TICK_MS = 100L
        private const val CORRECT_TIME_BONUS_MS = 1_500L
        private const val WRONG_TIME_PENALTY_MS = 2_500L
        private const val CORRECT_ADVANCE_MS = 180L
        private const val WRONG_ADVANCE_MS = 650L
    }
}

class KanjiBlitzViewModel(
    catalog: ReferenceCatalog,
    store: StudyStore,
    clock: Clock,
    initialJlpt: Int? = null,
) : ViewModel() {
    private val controller = KanjiBlitzController(
        catalog = catalog,
        store = store,
        clock = clock,
        scope = viewModelScope,
        initialJlpt = initialJlpt,
    )

    val state: StateFlow<KanjiBlitzUiState> = controller.state

    fun selectDeck(deck: BlitzDeckSource) = controller.selectDeck(deck)
    fun selectPrompt(prompt: BlitzPromptKind) = controller.selectPrompt(prompt)
    fun toggleUpdateSrs(enabled: Boolean) = controller.toggleUpdateSrs(enabled)
    fun startRound() = controller.startRound()
    fun answer(option: String) = controller.answer(option)
    fun finishEarly() = controller.finishEarly()
    fun backToSetup() = controller.backToSetup()

    override fun onCleared() {
        controller.stopTimers()
        super.onCleared()
    }
}
