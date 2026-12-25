package com.kanjiforge.app.ui.arcade

import com.kanjiforge.app.domain.SessionActivity
import com.kanjiforge.app.domain.ArcadeSession
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kanjiforge.app.data.reference.ReferenceCatalog
import com.kanjiforge.app.data.reference.model.KanjiDetail
import com.kanjiforge.app.data.reference.model.KanjiSummary
import com.kanjiforge.app.domain.DailyForgeQuest
import com.kanjiforge.app.domain.ForgeGamificationEngine
import com.kanjiforge.app.domain.ForgeMilestoneBadge
import com.kanjiforge.app.domain.ForgeProfileCodec
import com.kanjiforge.app.domain.ForgeRank
import com.kanjiforge.app.domain.MnemonicStoryEngine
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

data class TwinDuelRound(
    val target: KanjiDetail,
    val options: List<KanjiDetail>,
    val isFromUserConfusion: Boolean,
)

sealed interface TwinDuelUiState {
    data object Loading : TwinDuelUiState

    data class Playing(
        val index: Int,
        val total: Int,
        val round: TwinDuelRound,
        val showReadings: Boolean,
        val selectedChar: String?,
        val wasCorrect: Boolean,
        val contrastSpotlight: String?,
        val combo: Int,
        val maxCombo: Int,
        val wins: Int,
        val sessionXp: Int,
        val xpEventSeq: Int,
        val lastXpDelta: Int,
    ) : TwinDuelUiState

    data class Finished(
        val total: Int,
        val wins: Int,
        val maxCombo: Int,
        val xpEarned: Int,
        val missedKanji: List<KanjiSummary>,
        val newlyCompletedQuests: List<DailyForgeQuest>,
        val newlyUnlockedBadges: List<ForgeMilestoneBadge>,
        val rank: ForgeRank,
        val totalXp: Int,
    ) : TwinDuelUiState

    data class Empty(val message: String) : TwinDuelUiState
}

class TwinDuelController(
    private val catalog: ReferenceCatalog,
    private val store: StudyStore,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val scope: CoroutineScope,
    private val focusConfusions: Boolean = true,
    private val randomSeed: Long = clock.millis(),
    private val roundCount: Int = 10,
) {
    private val _state = MutableStateFlow<TwinDuelUiState>(TwinDuelUiState.Loading)
    val state: StateFlow<TwinDuelUiState> = _state.asStateFlow()

    private var rounds: List<TwinDuelRound> = emptyList()
    private val session = ArcadeSession(SessionActivity.DUEL)
    private var currentIndex = 0
    private var showReadings = true
    private var combo = 0
    private var maxCombo = 0
    private var wins = 0
    private var sessionXp = 0
    private var xpEventSeq = 0
    private val missedByCode = linkedMapOf<Int, KanjiSummary>()

    init {
        loadDuels()
    }

    fun toggleReadings() {
        showReadings = !showReadings
        val cur = _state.value
        if (cur is TwinDuelUiState.Playing) {
            _state.value = cur.copy(showReadings = showReadings)
        }
    }

    fun reloadRound() {
        loadDuels()
    }

    private fun loadDuels() {
        currentIndex = 0
        combo = 0
        maxCombo = 0
        wins = 0
        sessionXp = 0
        xpEventSeq = 0
        missedByCode.clear()

        scope.launch {
            _state.value = TwinDuelUiState.Loading
            try {
                val rnd = Random(randomSeed + System.nanoTime())
                val built = mutableListOf<TwinDuelRound>()
                val usedTargets = mutableSetOf<String>()

                // 1) Prioritize actual user confusion pairs
                if (focusConfusions) {
                    val confusions = store.confusionPairs.first()
                    for (pair in confusions) {
                        if (built.size >= roundCount) break
                        if (pair.targetChar in usedTargets) continue
                        val targetDetail = catalog.getKanji(pair.targetChar) ?: continue
                        val confusedDetail = catalog.getKanji(pair.confusedChar) ?: continue
                        val extras = runCatching { catalog.findSimilarKanji(targetDetail, limit = 3) }
                            .getOrDefault(emptyList())
                            .filter { it.character != targetDetail.summary.character && it.character != confusedDetail.summary.character }
                            .mapNotNull { catalog.getKanji(it.character) }
                            .take(2)
                        val opts = (listOf(targetDetail, confusedDetail) + extras)
                            .distinctBy { it.summary.character }
                            .shuffled(rnd)
                        if (opts.size >= 2) {
                            built += TwinDuelRound(targetDetail, opts, isFromUserConfusion = true)
                            usedTargets += pair.targetChar
                        }
                    }
                }

                // 2) Fill with curated iconic look-alike twin clusters
                val clusters = ICONIC_TWIN_CLUSTERS.shuffled(rnd)
                for (cluster in clusters) {
                    if (built.size >= roundCount) break
                    val details = cluster.mapNotNull { ch -> catalog.getKanji(ch) }
                        .distinctBy { it.summary.character }
                    if (details.size < 2) continue
                    val target = details.firstOrNull { it.summary.character !in usedTargets } ?: continue
                    val opts = details.take(4).shuffled(rnd)
                    built += TwinDuelRound(target, opts, isFromUserConfusion = false)
                    usedTargets += target.summary.character
                }

                if (built.isEmpty()) {
                    _state.value = TwinDuelUiState.Empty("Could not find look-alike kanji pairs in your local catalog.")
                    return@launch
                }

                rounds = built
                session.start(clock.millis())
                _state.value = TwinDuelUiState.Playing(
                    index = 0,
                    total = rounds.size,
                    round = rounds[0],
                    showReadings = showReadings,
                    selectedChar = null,
                    wasCorrect = false,
                    contrastSpotlight = null,
                    combo = 0,
                    maxCombo = 0,
                    wins = 0,
                    sessionXp = 0,
                    xpEventSeq = 0,
                    lastXpDelta = 0,
                )
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                _state.value = TwinDuelUiState.Empty(error.message ?: "Could not load Twin Duel.")
            }
        }
    }

    fun pickKanji(character: String) {
        val cur = _state.value as? TwinDuelUiState.Playing ?: return
        if (cur.selectedChar != null) return

        val target = cur.round.target
        val isCorrect = character == target.summary.character
        val rival = if (isCorrect) {
            cur.round.options.firstOrNull { it.summary.character != target.summary.character }
        } else {
            cur.round.options.firstOrNull { it.summary.character == character }
        }
        val contrast = rival?.let { MnemonicStoryEngine.buildTwinContrast(target, it) }

        session.answer(target.summary.character, isCorrect, clock.millis())
        if (isCorrect) {
            combo += 1
            if (combo > maxCombo) maxCombo = combo
            wins += 1
            val xp = ForgeGamificationEngine.xpForAction(14, combo)
            sessionXp += xp
            xpEventSeq += 1
            _state.value = cur.copy(
                selectedChar = character,
                wasCorrect = true,
                contrastSpotlight = contrast,
                combo = combo,
                maxCombo = maxCombo,
                wins = wins,
                sessionXp = sessionXp,
                xpEventSeq = xpEventSeq,
                lastXpDelta = xp,
            )
        } else {
            combo = 0
            missedByCode[target.summary.code] = target.summary
            val now = clock.millis()
            scope.launch { runCatching { store.recordConfusion(target.summary.character, character, now) } }
            _state.value = cur.copy(
                selectedChar = character,
                wasCorrect = false,
                contrastSpotlight = contrast,
                combo = 0,
            )
        }
    }

    fun nextRound() {
        val cur = _state.value as? TwinDuelUiState.Playing ?: return
        if (cur.selectedChar == null) return
        val nextIdx = currentIndex + 1
        if (nextIdx >= rounds.size) {
            finishDuel()
        } else {
            currentIndex = nextIdx
            _state.value = TwinDuelUiState.Playing(
                index = nextIdx,
                total = rounds.size,
                round = rounds[nextIdx],
                showReadings = showReadings,
                selectedChar = null,
                wasCorrect = false,
                contrastSpotlight = null,
                combo = combo,
                maxCombo = maxCombo,
                wins = wins,
                sessionXp = sessionXp,
                xpEventSeq = xpEventSeq,
                lastXpDelta = 0,
            )
        }
    }

    private fun finishDuel() {
        val now = clock.millis()
        val record = session.finish(now, rounds.size, wins) ?: return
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
                reviewedDelta = rounds.size,
                maxComboHit = maxCombo,
                craftDelta = wins,
                bonusXpDelta = sessionXp,
                twinWinsDelta = wins,
                totalReviews = reviews.size,
                matureCount = matureCount,
            )
            store.updatePreferences { it.copy(gamificationJson = ForgeProfileCodec.encode(update.updatedProfile)) }
            val totalXp = ForgeGamificationEngine.totalXp(reviews, sessions, update.updatedProfile)
            _state.value = TwinDuelUiState.Finished(
                total = rounds.size,
                wins = wins,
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

    companion object {
        val ICONIC_TWIN_CLUSTERS: List<List<String>> = listOf(
            listOf("未", "末"),
            listOf("土", "士"),
            listOf("待", "持", "特", "時"),
            listOf("右", "左", "石"),
            listOf("大", "太", "犬"),
            listOf("人", "入", "八"),
            listOf("日", "目", "白"),
            listOf("木", "本", "体"),
            listOf("午", "牛"),
            listOf("刀", "力"),
            listOf("王", "玉"),
            listOf("貝", "見"),
            listOf("間", "問", "聞"),
            listOf("話", "語", "読"),
            listOf("買", "売"),
            listOf("休", "体"),
            listOf("飲", "飯"),
            listOf("晴", "清", "精"),
            listOf("千", "干"),
            listOf("早", "草"),
            listOf("天", "夫"),
            listOf("矢", "失"),
            listOf("鳥", "島"),
            listOf("氷", "永"),
        )
    }
}

class TwinDuelViewModel(
    catalog: ReferenceCatalog,
    store: StudyStore,
    clock: Clock,
    focusConfusions: Boolean = true,
) : ViewModel() {
    private val controller = TwinDuelController(
        catalog = catalog,
        store = store,
        clock = clock,
        scope = viewModelScope,
        focusConfusions = focusConfusions,
    )

    val state: StateFlow<TwinDuelUiState> = controller.state

    fun pickKanji(character: String) = controller.pickKanji(character)
    fun nextRound() = controller.nextRound()
    fun toggleReadings() = controller.toggleReadings()
    fun reloadRound() = controller.reloadRound()
}
