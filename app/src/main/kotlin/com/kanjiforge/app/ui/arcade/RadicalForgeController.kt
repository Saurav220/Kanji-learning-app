package com.kanjiforge.app.ui.arcade

import com.kanjiforge.app.domain.SessionActivity
import com.kanjiforge.app.domain.ArcadeSession
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kanjiforge.app.data.reference.ReferenceCatalog
import com.kanjiforge.app.data.reference.model.KanjiDetail
import com.kanjiforge.app.data.reference.model.KanjiFilter
import com.kanjiforge.app.data.reference.model.KanjiSummary
import com.kanjiforge.app.domain.DailyForgeQuest
import com.kanjiforge.app.domain.ForgeGamificationEngine
import com.kanjiforge.app.domain.ForgeMilestoneBadge
import com.kanjiforge.app.domain.ForgeProfileCodec
import com.kanjiforge.app.domain.ForgeRank
import com.kanjiforge.app.domain.KanjiMemoryHook
import com.kanjiforge.app.domain.MnemonicStoryEngine
import com.kanjiforge.app.domain.Rating
import com.kanjiforge.app.domain.ReviewType
import com.kanjiforge.app.domain.StudyStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import kotlin.random.Random

data class RadicalOption(
    val code: Int,
    val character: String,
    val meaning: String,
)

data class RadicalForgePuzzle(
    val detail: KanjiDetail,
    val requiredRadicals: List<RadicalOption>,
    val trayOptions: List<RadicalOption>,
    val memoryHook: KanjiMemoryHook,
)

sealed interface RadicalForgeUiState {
    data object Loading : RadicalForgeUiState

    data class Playing(
        val index: Int,
        val total: Int,
        val puzzle: RadicalForgePuzzle,
        val selectedCodes: List<Int>,
        val lockedHintCodes: Set<Int>,
        val mistakesOnCard: Int,
        val solved: Boolean,
        val shakeSeq: Int,
        val feedbackText: String?,
        val combo: Int,
        val maxCombo: Int,
        val forgedCount: Int,
        val sessionXp: Int,
        val xpEventSeq: Int,
        val lastXpDelta: Int,
        val syncSrs: Boolean,
    ) : RadicalForgeUiState

    data class Finished(
        val total: Int,
        val forgedCount: Int,
        val perfectCount: Int,
        val maxCombo: Int,
        val xpEarned: Int,
        val missedKanji: List<KanjiSummary>,
        val newlyCompletedQuests: List<DailyForgeQuest>,
        val newlyUnlockedBadges: List<ForgeMilestoneBadge>,
        val rank: ForgeRank,
        val totalXp: Int,
    ) : RadicalForgeUiState

    data class Empty(val message: String) : RadicalForgeUiState
}

class RadicalForgeController(
    private val catalog: ReferenceCatalog,
    private val store: StudyStore,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val scope: CoroutineScope,
    private val initialJlpt: Int? = null,
    private val randomSeed: Long = clock.millis(),
    private val puzzleCount: Int = 10,
) {
    private val _state = MutableStateFlow<RadicalForgeUiState>(RadicalForgeUiState.Loading)
    val state: StateFlow<RadicalForgeUiState> = _state.asStateFlow()

    private var puzzles: List<RadicalForgePuzzle> = emptyList()
    private val session = ArcadeSession(SessionActivity.FORGE)
    private var currentIndex = 0
    private var combo = 0
    private var maxCombo = 0
    private var forgedCount = 0
    private var perfectCount = 0
    private var sessionXp = 0
    private var xpEventSeq = 0
    private var shakeSeq = 0
    private var syncSrs = false
    private val missedByCode = linkedMapOf<Int, KanjiSummary>()

    init {
        loadPuzzles()
    }

    fun toggleSyncSrs(enabled: Boolean) {
        syncSrs = enabled
        val cur = _state.value
        if (cur is RadicalForgeUiState.Playing) {
            _state.value = cur.copy(syncSrs = enabled)
        }
    }

    fun reloadRound() {
        loadPuzzles()
    }

    private fun loadPuzzles() {
        currentIndex = 0
        combo = 0
        maxCombo = 0
        forgedCount = 0
        perfectCount = 0
        sessionXp = 0
        xpEventSeq = 0
        shakeSeq = 0
        missedByCode.clear()

        scope.launch {
            _state.value = RadicalForgeUiState.Loading
            try {
                val rnd = Random(randomSeed + System.nanoTime())
                val allRadicals = catalog.listAllRadicals()
                    .filter { it.character.isNotBlank() && it.meaning.isNotBlank() }
                val candidateSummaries = if (initialJlpt != null) {
                    catalog.searchKanji("", KanjiFilter(jlpt = initialJlpt), limit = 100).items
                } else {
                    val n5 = catalog.searchKanji("", KanjiFilter(jlpt = 5), limit = 60).items
                    val n4 = catalog.searchKanji("", KanjiFilter(jlpt = 4), limit = 60).items
                    (n5 + n4).distinctBy { it.code }
                }.shuffled(rnd)

                val built = mutableListOf<RadicalForgePuzzle>()
                for (summary in candidateSummaries) {
                    if (built.size >= puzzleCount) break
                    val detail = catalog.getKanji(summary.character) ?: continue
                    val required = detail.radicals
                        .filter { it.character.isNotBlank() && it.character != detail.summary.character && it.meaning.isNotBlank() }
                        .distinctBy { it.code }
                        .distinctBy { it.character }
                        .take(4)
                        .map { RadicalOption(it.code, it.character, shortMeaning(it.meaning)) }
                    if (required.size < 2) continue

                    val requiredCodes = required.map { it.code }.toSet()
                    val requiredChars = required.map { it.character }.toSet()
                    val distractorTarget = (8 - required.size).coerceAtLeast(4)
                    val distractors = allRadicals
                        .filter { it.code !in requiredCodes && it.character !in requiredChars }
                        .shuffled(rnd)
                        .take(distractorTarget)
                        .map { RadicalOption(it.code, it.character, shortMeaning(it.meaning)) }
                    if (distractors.isEmpty()) continue

                    val tray = (required + distractors).shuffled(rnd)
                    val note = store.observeNote(ReviewType.KANJI, detail.summary.character).first().orEmpty()
                    val hook = MnemonicStoryEngine.buildMemoryHook(detail, userNote = note)
                    built += RadicalForgePuzzle(
                        detail = detail,
                        requiredRadicals = required,
                        trayOptions = tray,
                        memoryHook = hook,
                    )
                }

                if (built.isEmpty()) {
                    _state.value = RadicalForgeUiState.Empty(
                        "Not enough multi-radical kanji found for Radical Forge right now.",
                    )
                    return@launch
                }

                puzzles = built
                session.start(clock.millis())
                _state.value = RadicalForgeUiState.Playing(
                    index = 0,
                    total = puzzles.size,
                    puzzle = puzzles[0],
                    selectedCodes = emptyList(),
                    lockedHintCodes = emptySet(),
                    mistakesOnCard = 0,
                    solved = false,
                    shakeSeq = 0,
                    feedbackText = null,
                    combo = 0,
                    maxCombo = 0,
                    forgedCount = 0,
                    sessionXp = 0,
                    xpEventSeq = 0,
                    lastXpDelta = 0,
                    syncSrs = syncSrs,
                )
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                _state.value = RadicalForgeUiState.Empty(error.message ?: "Could not load Radical Forge.")
            }
        }
    }

    fun selectTrayRadical(code: Int) {
        val cur = _state.value as? RadicalForgeUiState.Playing ?: return
        if (cur.solved) return
        if (code in cur.selectedCodes) return
        val needed = cur.puzzle.requiredRadicals.size
        if (cur.selectedCodes.size >= needed) return

        val nextSelected = cur.selectedCodes + code
        if (nextSelected.size < needed) {
            _state.value = cur.copy(selectedCodes = nextSelected, feedbackText = null)
            return
        }

        val requiredSet = cur.puzzle.requiredRadicals.map { it.code }.toSet()
        if (nextSelected.toSet() == requiredSet) {
            combo += 1
            if (combo > maxCombo) maxCombo = combo
            forgedCount += 1
            val clean = cur.mistakesOnCard == 0 && cur.lockedHintCodes.isEmpty()
            session.answer(cur.puzzle.detail.summary.character, clean, clock.millis())
            if (clean) perfectCount += 1
            val xp = ForgeGamificationEngine.xpForAction(20, combo)
            sessionXp += xp
            xpEventSeq += 1
            if (syncSrs) {
                val now = clock.millis()
                val rating = if (clean) Rating.GOOD else Rating.HARD
                scope.launch {
                    runCatching { store.recordReview(ReviewType.KANJI, cur.puzzle.detail.summary.character, rating, now) }
                }
            }
            _state.value = cur.copy(
                selectedCodes = nextSelected,
                solved = true,
                feedbackText = "FORGED! ${cur.puzzle.detail.summary.character} locked into memory.",
                combo = combo,
                maxCombo = maxCombo,
                forgedCount = forgedCount,
                sessionXp = sessionXp,
                xpEventSeq = xpEventSeq,
                lastXpDelta = xp,
            )
        } else {
            combo = 0
            shakeSeq += 1
            val nextMistakes = cur.mistakesOnCard + 1
            missedByCode[cur.puzzle.detail.summary.code] = cur.puzzle.detail.summary
            val keptHints = cur.lockedHintCodes.toList()
            _state.value = cur.copy(
                selectedCodes = keptHints,
                mistakesOnCard = nextMistakes,
                shakeSeq = shakeSeq,
                feedbackText = "Not quite — check the radical meanings or tap Reveal 1 Piece.",
                combo = 0,
            )
        }
    }

    fun removeSlotRadical(code: Int) {
        val cur = _state.value as? RadicalForgeUiState.Playing ?: return
        if (cur.solved || code in cur.lockedHintCodes) return
        _state.value = cur.copy(
            selectedCodes = cur.selectedCodes.filterNot { it == code },
            feedbackText = null,
        )
    }

    fun revealHintPiece() {
        val cur = _state.value as? RadicalForgeUiState.Playing ?: return
        if (cur.solved) return
        val missing = cur.puzzle.requiredRadicals
            .firstOrNull { it.code !in cur.lockedHintCodes }
            ?: return
        val nextLocked = cur.lockedHintCodes + missing.code
        val nextSelected = (cur.selectedCodes.filter { it in nextLocked || it != missing.code } + missing.code)
            .distinct()
            .take(cur.puzzle.requiredRadicals.size)

        val requiredSet = cur.puzzle.requiredRadicals.map { it.code }.toSet()
        if (nextSelected.size == requiredSet.size && nextSelected.toSet() == requiredSet) {
            forgedCount += 1
            session.answer(cur.puzzle.detail.summary.character, false, clock.millis())
            val xp = 10
            sessionXp += xp
            xpEventSeq += 1
            _state.value = cur.copy(
                selectedCodes = nextSelected,
                lockedHintCodes = nextLocked,
                solved = true,
                feedbackText = "Revealed & forged ${cur.puzzle.detail.summary.character}!",
                forgedCount = forgedCount,
                sessionXp = sessionXp,
                xpEventSeq = xpEventSeq,
                lastXpDelta = xp,
            )
        } else {
            _state.value = cur.copy(
                selectedCodes = nextSelected,
                lockedHintCodes = nextLocked,
                feedbackText = "Locked piece: ${missing.character} (${missing.meaning})",
            )
        }
    }

    fun nextPuzzle() {
        val cur = _state.value as? RadicalForgeUiState.Playing ?: return
        if (!cur.solved) return
        val nextIdx = currentIndex + 1
        if (nextIdx >= puzzles.size) {
            finishRound()
        } else {
            currentIndex = nextIdx
            _state.value = RadicalForgeUiState.Playing(
                index = nextIdx,
                total = puzzles.size,
                puzzle = puzzles[nextIdx],
                selectedCodes = emptyList(),
                lockedHintCodes = emptySet(),
                mistakesOnCard = 0,
                solved = false,
                shakeSeq = 0,
                feedbackText = null,
                combo = combo,
                maxCombo = maxCombo,
                forgedCount = forgedCount,
                sessionXp = sessionXp,
                xpEventSeq = xpEventSeq,
                lastXpDelta = 0,
                syncSrs = syncSrs,
            )
        }
    }

    private fun finishRound() {
        val now = clock.millis()
        val record = session.finish(now, puzzles.size, perfectCount) ?: return
        scope.launch {
            if (record.total > 0) store.finishSession(record)
            val today = Instant.ofEpochMilli(now).atZone(clock.zone).toLocalDate()
            val prefs = store.preferences.first()
            val reviews = store.reviews.first().filter { it.type == ReviewType.KANJI }
            val sessions = store.sessions.first()
            val oldProfile = ForgeProfileCodec.decode(prefs.gamificationJson)
            val matureCount = reviews.count { it.intervalDays >= 21.0 }

            val update = ForgeGamificationEngine.recordActivity(
                currentProfile = session.withResults(oldProfile),
                today = today,
                reviewedDelta = forgedCount,
                maxComboHit = maxCombo,
                craftDelta = forgedCount,
                bonusXpDelta = sessionXp,
                radicalSolvedDelta = forgedCount,
                totalReviews = reviews.size,
                matureCount = matureCount,
            )
            store.updatePreferences { it.copy(gamificationJson = ForgeProfileCodec.encode(update.updatedProfile)) }
            val totalXp = ForgeGamificationEngine.totalXp(reviews, sessions, update.updatedProfile)
            _state.value = RadicalForgeUiState.Finished(
                total = puzzles.size,
                forgedCount = forgedCount,
                perfectCount = perfectCount,
                maxCombo = maxCombo,
                xpEarned = update.totalBonusXpAwarded,
                missedKanji = missedByCode.values.toList(),
                newlyCompletedQuests = update.newlyClaimedQuests,
                newlyUnlockedBadges = update.newlyUnlockedBadges,
                rank = ForgeGamificationEngine.rankForXp(totalXp),
                totalXp = totalXp,
            )
        }
    }

    private fun shortMeaning(raw: String): String =
        raw.split(';', ',').firstOrNull()?.trim().orEmpty().take(18)
}

class RadicalForgeViewModel(
    catalog: ReferenceCatalog,
    store: StudyStore,
    clock: Clock,
    initialJlpt: Int? = null,
) : ViewModel() {
    private val controller = RadicalForgeController(
        catalog = catalog,
        store = store,
        clock = clock,
        scope = viewModelScope,
        initialJlpt = initialJlpt,
    )

    val state: StateFlow<RadicalForgeUiState> = controller.state

    fun selectTrayRadical(code: Int) = controller.selectTrayRadical(code)
    fun removeSlotRadical(code: Int) = controller.removeSlotRadical(code)
    fun revealHintPiece() = controller.revealHintPiece()
    fun nextPuzzle() = controller.nextPuzzle()
    fun toggleSyncSrs(enabled: Boolean) = controller.toggleSyncSrs(enabled)
    fun reloadRound() = controller.reloadRound()
}
