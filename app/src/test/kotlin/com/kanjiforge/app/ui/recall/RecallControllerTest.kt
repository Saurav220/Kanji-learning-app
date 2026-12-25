package com.kanjiforge.app.ui.recall

import com.kanjiforge.app.FakeReferenceCatalog
import com.kanjiforge.app.FakeStudyStore
import com.kanjiforge.app.MutableClock
import com.kanjiforge.app.data.reference.model.KanjiDetail
import com.kanjiforge.app.data.reference.model.KanjiSummary
import com.kanjiforge.app.data.reference.model.StudySequenceFamily
import com.kanjiforge.app.data.reference.model.WordSummary
import com.kanjiforge.app.domain.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecallControllerTest {
    private val clock = MutableClock(1_700_000_000_000L)
    private val store = FakeStudyStore(clock)
    private val reference = FakeReferenceCatalog()
    private val library = StudyCatalog(reference, store, clock, tickIntervalMs = Long.MAX_VALUE)
    private val characters = listOf("日", "月", "山", "火", "水", "川")
    private val meanings = listOf("sun, day", "moon", "mountain", "fire", "water", "river")

    init {
        characters.forEachIndexed { i, ch ->
            reference.addKanji(detail(ch, meanings[i]))
        }
        reference.sequenceDecks[StudySequenceFamily.JLPT to 5] = reference.kanjiList.reversed()
    }

    private fun detail(ch: String, meaning: String) = KanjiDetail(
        KanjiSummary(ch.codePointAt(0), ch, meaning, 3, 5, 1, 1),
        meaning, listOf("カ"), emptyList(), emptyList(), "", emptyList(), emptyList(),
        "", null, "", emptyList(), emptyList(), emptyList(),
    )

    @Test fun dashboardAndRoundUseTheSameLevelOrderAndDailyLimit() = runTest {
        assertEquals(listOf("川", "水", "火", "山", "月"), library.nextRecallPlan().characters)
        store.setSuspended(ReviewType.KANJI, "川", true)
        store.buryUntil(ReviewType.KANJI, "火", clock.millis() + 60_000)
        store.recordReview(ReviewType.KANJI, "日", Rating.GOOD)
        store.recordReview(ReviewType.WORD, "水", Rating.AGAIN)
        store.updatePreferences { it.copy(dailyNew = 3) }
        val plan = library.nextRecallPlan()
        assertEquals(listOf("水", "山"), plan.characters)
        assertEquals(2, plan.newCharacters.size)
        clock.advanceMinutes(2)
        assertEquals(listOf("水", "火"), library.nextRecallPlan().characters)
        store.updatePreferences { it.copy(dailyNew = 1) }
        val extra = library.nextRecallPlan()
        assertTrue(extra.practiceOnly)
        assertEquals(listOf("日"), extra.characters)
        clock.advanceDays(1)
        assertEquals(1, library.nextRecallPlan().newCharacters.size)
    }

    @Test fun prioritizesLowRecallAndRespectsNewFirstAndVacation() = runTest {
        store.recordReview(ReviewType.KANJI, "日", Rating.GOOD)
        store.recordReview(ReviewType.KANJI, "月", Rating.AGAIN)
        clock.advanceDays(5)
        store.updatePreferences { it.copy(maxSessionSize = 2) }
        assertEquals(listOf("月", "日"), library.nextRecallPlan().characters)
        store.updatePreferences { it.copy(prioritizeNewKanji = true, dailyNew = 1) }
        val mixed = library.nextRecallPlan()
        assertEquals(listOf("川", "月"), mixed.characters)
        assertEquals(1, mixed.dueCount)
        store.setVacationMode(true)
        val vacation = library.nextRecallPlan()
        assertTrue(vacation.practiceOnly)
        assertTrue(vacation.newCharacters.isEmpty())
        assertEquals("月", vacation.characters.first())
    }

    @Test fun newCardsHaveSpacedIntroductionsAndUniqueAnswers() {
        val alternatives = reference.kanjiList + detail("昼", "day").summary
        val cards = reference.detailsByChar.values.take(5).map {
            RecallCard.create(it, "personal story", true, alternatives)
        }
        val round = RecallRound(cards, false)
        assertEquals(15, round.turns.size)
        assertTrue(round.turns.zipWithNext().none { (a, b) -> a.card == b.card })
        assertTrue(round.turns.takeLast(5).all { it.step == RecallStep.WRITE })
        assertFalse(cards.first().options.any { it.character == "昼" })
        for (card in cards) {
            assertEquals(4, card.options.distinct().size)
            assertTrue(card.summary in card.options)
            assertEquals("personal story", card.hook.story)
        }
        assertSame(round, round.grade(recalled = true, drew = true))
        assertSame(round, round.choose(cards.first().summary))
    }

    @Test fun partialExitSavesOnlyCompletedChecksOnce() = runTest {
        val controller = RecallController(reference, store, clock, this) { RecallPlan(characters.take(2)) }
        advanceUntilIdle()
        fun current() = controller.state.value.round!!
        repeat(2) {
            val round = current()
            assertEquals(RecallStep.MEANING, round.turn!!.step)
            controller.advance(round)
            assertSame(round, current())
            controller.choose(round, round.turn!!.card.summary)
            controller.advance(current())
        }
        val prompt = current()
        controller.advance(prompt)
        controller.advance(prompt)
        val shown = current()
        controller.grade(shown, true, true)
        controller.grade(shown, false, false)
        advanceUntilIdle()
        controller.close()
        controller.close()
        advanceUntilIdle()
        assertEquals(1, store._reviews.value.single().repetitions)
        assertEquals(1, store._sessions.value.single().total)
        val profile = ForgeProfileCodec.decode(store._preferences.value.gamificationJson)
        assertEquals(1, profile.questReviewedCount)
        assertEquals(1, profile.questForgeOrWriteCount)
        assertTrue(controller.state.value.exit)
    }

    @Test fun separateMissesRecoverWithoutOverwritingFirstReviewOrInflatingTheSession() = runTest {
        val controller = RecallController(reference, store, clock, this) { RecallPlan(characters.take(2)) }
        advanceUntilIdle()
        fun current() = controller.state.value.round!!
        fun answer(wrong: Boolean) {
            val round = current()
            val card = round.turn!!.card
            controller.choose(round, if (wrong) card.options.first { it != card.summary } else card.summary)
            controller.advance(current())
        }
        answer(true)
        answer(false)
        for (correct in listOf(true, false, true)) {
            controller.advance(current())
            controller.grade(current(), correct, true)
            advanceUntilIdle()
        }
        val end = current()
        assertTrue(end.finished)
        assertEquals(0, end.cleanCount)
        assertTrue(end.results.last().recovered)
        assertEquals(2, store._sessions.value.single().total)
        assertEquals(0, store._sessions.value.single().correct)
        assertEquals("日", store._confusionPairs.value.single().targetChar)
        val snapshot = store._reviews.value
        assertEquals(2, snapshot.size)
        assertTrue(snapshot.all { it.lastRating == Rating.AGAIN && it.lapses == 1 })
        controller.start(missedOnly = true)
        advanceUntilIdle()
        assertTrue(current().practiceOnly)
        answer(false)
        answer(false)
        repeat(2) {
            controller.advance(current())
            controller.grade(current(), true, false)
            advanceUntilIdle()
        }
        assertEquals(2, current().cleanCount)
        assertEquals(snapshot, store._reviews.value)
        controller.close()
        assertEquals(2, store._sessions.value.size)
    }

    @Test fun loneCardWithoutAlternativesStillSupportsRecallAndEndsAfterOneRetry() = runTest {
        val single = FakeReferenceCatalog().apply { addKanji(detail("水", "water")) }
        val controller = RecallController(single, store, clock, this) { RecallPlan(listOf("水"), setOf("水")) }
        advanceUntilIdle()
        fun current() = controller.state.value.round!!
        assertEquals(RecallStep.LEARN, current().turn!!.step)
        controller.advance(current())
        for (step in listOf(RecallStep.WRITE, RecallStep.RETRY)) {
            assertEquals(step, current().turn!!.step)
            controller.advance(current())
            controller.grade(current(), false, false)
            advanceUntilIdle()
        }
        assertTrue(current().finished)
        assertFalse(current().results.single().recovered)
        assertEquals(1, store._reviews.value.single().lapses)
    }

    @Test fun aHintHidesTheAnswerAndAidedSuccessEarnsHard() = runTest {
        fun word(text: String, kana: String, level: Int) = WordSummary(
            1L, listOf(text), listOf(kana), emptyList(), listOf("example"), emptyList(), level, true, "", "",
        )
        reference.addKanji(detail("日", "day").copy(
            on = listOf("ニチ"), kun = listOf("ひ"),
            words = listOf(word("期日", "きじつ", 1), word("火曜日", "かようび", 5), word("毎日", "まいにち", 5)),
        ))
        val controller = RecallController(reference, store, clock, this) { RecallPlan(listOf("日")) }
        advanceUntilIdle()
        fun current() = controller.state.value.round!!
        val card = current().cards.single()
        assertEquals("毎□  まいにち", card.hint)
        controller.hint(current())
        assertFalse(current().hinted)
        controller.choose(current(), card.summary)
        controller.advance(current())
        controller.hint(current())
        assertTrue(current().hinted)
        controller.advance(current())
        controller.grade(current(), true, false)
        advanceUntilIdle()
        assertEquals(Rating.HARD, store._reviews.value.single().lastRating)
        assertTrue(current().results.single().assisted)
        assertEquals(0, current().cleanCount)
    }

    @Test fun cardsWithoutMeaningsCannotBlockLaterCards() = runTest {
        reference.addKanji(detail("川", ""))
        store.updatePreferences { it.copy(dailyNew = 1) }
        assertEquals(listOf("水"), library.nextRecallPlan().characters)
    }
}
