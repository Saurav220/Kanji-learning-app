package com.kanjiforge.app.ui.recall

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kanjiforge.app.data.reference.ReferenceCatalog
import com.kanjiforge.app.data.reference.model.KanjiSummary
import com.kanjiforge.app.domain.ForgeGamificationEngine
import com.kanjiforge.app.domain.ForgeProfileCodec
import com.kanjiforge.app.domain.RecallCard
import com.kanjiforge.app.domain.RecallPlan
import com.kanjiforge.app.domain.RecallRound
import com.kanjiforge.app.domain.ReviewType
import com.kanjiforge.app.domain.SessionMode
import com.kanjiforge.app.domain.SessionRecord
import com.kanjiforge.app.domain.StudyStore
import java.time.Clock
import java.time.LocalDate
import com.kanjiforge.app.domain.SessionActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class RecallState(
    val round: RecallRound? = null,
    val busy: Boolean = false,
    val error: String? = null,
    val bonusXp: Int = 0,
    val quests: List<String> = emptyList(),
    val exit: Boolean = false,
)

class RecallController(
    private val reference: ReferenceCatalog,
    private val store: StudyStore,
    private val clock: Clock,
    private val scope: CoroutineScope,
    private val plan: suspend () -> RecallPlan,
) {
    private val mutable = MutableStateFlow(RecallState())
    val state = mutable.asStateFlow()
    private var started = 0L
    private var sessionId = ""
    private var saved = false

    init { start() }

    fun start(missedOnly: Boolean = false) {
        val previous = mutable.value
        if (previous.busy || previous.round?.finished == false) return
        val replay = if (missedOnly) previous.round?.results?.filterNot { it.clean } else null
        mutable.value = RecallState(busy = true)
        scope.launch {
            try {
                val round = if (replay != null) {
                    RecallRound(replay.map { it.card.copy(isNew = false, options = it.card.options.shuffled()) }, true)
                } else {
                    loadRound(plan())
                }
                sessionId = (if (round.practiceOnly) SessionActivity.PRACTICE else SessionActivity.RECALL).newId()
                started = clock.millis()
                saved = false
                mutable.value = RecallState(round)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutable.value = RecallState(error = "Couldn’t load the kanji. Try again.")
            }
        }
    }

    private suspend fun loadRound(selection: RecallPlan): RecallRound {
        if (selection.size == 0) return RecallRound(emptyList(), true)
        val hidden = store.cardStates.first().filter {
            it.type == ReviewType.KANJI && (it.suspended || it.isBuried(clock.millis()))
        }.mapTo(mutableSetOf()) { it.id }
        val details = selection.characters.filterNot { it in hidden }.mapNotNull { reference.getKanji(it) }
        val notes = store.notes.first().filter { it.type == ReviewType.KANJI }.associate { it.id to it.text }
        val pool = (details.map { it.summary } + reference.searchKanji("", limit = 32).items)
            .distinctBy { it.code }.filterNot { it.character in hidden }
        val cards = details.map { detail ->
            val id = detail.summary.character
            RecallCard.create(detail, notes[id].orEmpty(), id in selection.newCharacters, pool)
        }
        return RecallRound(cards, selection.practiceOnly)
    }

    // The displayed round is the token for each action. Two taps on one button can't skip a turn.
    private fun accepts(round: RecallRound) = mutable.value.let {
        !it.busy && !it.exit && it.round === round && !round.finished
    }

    fun advance(round: RecallRound) {
        if (accepts(round)) mutable.value = RecallState(round.advance())
    }

    fun choose(round: RecallRound, option: KanjiSummary) {
        if (!accepts(round)) return
        val selected = round.choose(option)
        mutable.value = RecallState(selected)
        val target = round.turn?.card?.character ?: return
        if (selected !== round && target != option.character) {
            scope.launch {
                try {
                    store.recordConfusion(target, option.character, clock.millis())
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // A separate look-alike statistic should never interrupt the current review.
                }
            }
        }
    }

    fun hint(round: RecallRound) {
        if (accepts(round)) mutable.value = RecallState(round.hint())
    }

    fun grade(round: RecallRound, recalled: Boolean, drew: Boolean) {
        if (!accepts(round) || !round.revealed) return
        mutable.value = RecallState(round, busy = true)
        scope.launch {
            withContext(NonCancellable) {
                var next = round.grade(recalled, drew)
                if (!round.practiceOnly && next.results.size > round.results.size) {
                    val outcome = next.results.last()
                    val review = try {
                        store.recordReview(ReviewType.KANJI, outcome.card.character, outcome.rating, clock.millis())
                    } catch (_: Exception) {
                        mutable.value = RecallState(round, error = "Review wasn’t saved. Tap your rating to retry.")
                        return@withContext
                    }
                    next = next.copy(results = round.results + outcome.copy(review = review))
                }
                if (next.finished) finish(next, exit = false) else mutable.value = RecallState(next)
            }
        }
    }

    fun close() {
        val current = mutable.value
        if (current.busy || current.exit) return
        val round = current.round
        if (round == null || round.results.isEmpty() || saved) {
            mutable.value = current.copy(exit = true)
        } else {
            mutable.value = current.copy(busy = true)
            scope.launch { withContext(NonCancellable) { finish(round, exit = true) } }
        }
    }

    private suspend fun finish(round: RecallRound, exit: Boolean) {
        val end = clock.millis()
        val session = SessionRecord(
            sessionId, SessionMode.QUIZ, started, end, round.results.size, round.cleanCount,
        )
        try {
            store.finishSession(session)
            val reviews = store.reviews.first().filter { it.type == ReviewType.KANJI }
            val mature = reviews.count { it.intervalDays >= 21 }
            val bonus = if (round.practiceOnly) 0 else
                ForgeGamificationEngine.xpForAction(10, round.bestCombo) - 10
            var awarded = 0
            var quests = emptyList<String>()
            store.updatePreferences { prefs ->
                val profile = ForgeProfileCodec.decode(prefs.gamificationJson)
                val practice = if (round.practiceOnly) round.results.associate {
                    it.card.character to com.kanjiforge.app.domain.PracticeResult(end, it.clean, "Free practice")
                } else emptyMap()
                val update = ForgeGamificationEngine.recordActivity(
                    currentProfile = profile.copy(practice = profile.practice + practice),
                    today = LocalDate.now(clock),
                    reviewedDelta = round.results.size,
                    maxComboHit = round.bestCombo,
                    craftDelta = round.written,
                    bonusXpDelta = bonus,
                    totalReviews = reviews.size,
                    matureCount = mature,
                )
                quests = update.newlyClaimedQuests.map { it.title }
                awarded = update.totalBonusXpAwarded
                prefs.copy(gamificationJson = ForgeProfileCodec.encode(update.updatedProfile))
            }
            saved = true
            mutable.value = RecallState(round, bonusXp = awarded, quests = quests, exit = exit)
        } catch (_: Exception) {
            // The session id is stable on retry. Individual FSRS writes have already succeeded.
            mutable.value = RecallState(round, error = "Couldn’t save the session summary. Try finishing again.")
        }
    }
}

class RecallViewModel(
    reference: ReferenceCatalog,
    store: StudyStore,
    clock: Clock,
    plan: suspend () -> RecallPlan,
) : ViewModel() {
    val controller = RecallController(reference, store, clock, viewModelScope, {
        withContext(Dispatchers.Default) { plan() }
    })
}
