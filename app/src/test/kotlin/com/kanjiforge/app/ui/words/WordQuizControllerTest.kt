package com.kanjiforge.app.ui.words

import com.kanjiforge.app.FakeReferenceCatalog
import com.kanjiforge.app.FakeStudyStore
import com.kanjiforge.app.MutableClock
import com.kanjiforge.app.data.reference.model.WordSummary
import com.kanjiforge.app.domain.Rating
import com.kanjiforge.app.domain.ReviewRecord
import com.kanjiforge.app.domain.ReviewType
import com.kanjiforge.app.domain.SessionMode
import com.kanjiforge.app.domain.StudyCatalog
import com.kanjiforge.app.domain.StudyPreferences
import com.kanjiforge.app.domain.WordDeckSetsState
import com.kanjiforge.app.domain.WordDecksState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WordQuizControllerTest {

    private fun makeWord(
        id: Long,
        form: String,
        reading: String,
        romaji: String,
        meaning: String,
        jlpt: Int = 5,
        common: Boolean = true,
    ) = WordSummary(
        id = id,
        forms = if (form.isNotBlank()) listOf(form) else emptyList(),
        readings = listOf(reading),
        romaji = listOf(romaji),
        glosses = listOf(meaning),
        tags = listOf("n"),
        jlpt = jlpt,
        common = common,
        translation = meaning,
        notes = "",
    )

    @Test
    fun studyCatalog_observesWordDecksAndSetsOrderedN5ToN1() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)

        (1L..12L).forEach { id ->
            catalog.wordsById[id] = makeWord(id, "語$id", "ご$id", "go$id", "word $id", jlpt = 5)
        }
        catalog.wordsById[101L] = makeWord(101L, "難", "なん", "nan", "difficulty", jlpt = 1)

        store._reviews.value = listOf(
            ReviewRecord(
                type = ReviewType.WORD,
                id = "1",
                repetitions = 1,
                intervalDays = 1.0,
                dueAt = clock.millis() - 1_000L, // due
                lastReviewedAt = clock.millis() - 10_000L,
                firstReviewedAt = clock.millis() - 10_000L,
                lastRating = Rating.GOOD,
            ),
            ReviewRecord(
                type = ReviewType.WORD,
                id = "2",
                repetitions = 2,
                intervalDays = 5.0,
                dueAt = clock.millis() + 5 * 86_400_000L, // not due
                lastReviewedAt = clock.millis() - 1_000L,
                firstReviewedAt = clock.millis() - 100_000L,
                lastRating = Rating.GOOD,
            ),
        )

        val studyCatalog = StudyCatalog(reference = catalog, store = store, clock = clock, tickIntervalMs = 0L)
        val decks = studyCatalog.observeWordDecks().first { it is WordDecksState.Ready } as WordDecksState.Ready

        assertEquals(listOf(5, 1), decks.levels.map { it.level })
        val n5 = decks.levels.first()
        assertEquals(12, n5.totalWords)
        assertEquals(2, n5.learned)
        assertEquals(1, n5.due)

        val setsState = studyCatalog.observeWordDeckSets(5).first { it is WordDeckSetsState.Ready } as WordDeckSetsState.Ready
        assertEquals(12, setsState.totalWords)
        assertEquals(2, setsState.sets.size)
        assertEquals(10, setsState.sets[0].totalInSet)
        assertEquals("Review", setsState.sets[0].actionLabel)
        assertEquals(2, setsState.sets[1].totalInSet)
        assertEquals("Study", setsState.sets[1].actionLabel)
    }

    @Test
    fun wordQuizNextTen_prioritizesDueThenUnseenIgnoresDailyNewAndRevealsReadings() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)

        (1L..6L).forEach { id ->
            catalog.wordsById[id] = makeWord(id, "言葉$id", "ことば$id", "kotoba$id", "meaning $id", jlpt = 5)
        }
        // Kana-only word
        catalog.wordsById[7L] = makeWord(7L, "", "ええ", "ee", "yes, right", jlpt = 5)

        // Restrict dailyNew to 1 for kanji — word quiz must ignore kanji dailyNew cap!
        store._preferences.value = StudyPreferences(dailyNew = 1, repeatWrongAnswers = true)
        store._reviews.value = listOf(
            ReviewRecord(
                type = ReviewType.WORD,
                id = "6",
                repetitions = 1,
                intervalDays = 1.0,
                dueAt = clock.millis() - 500L, // due
                lastReviewedAt = clock.millis() - 5_000L,
                firstReviewedAt = clock.millis() - 5_000L,
                lastRating = Rating.GOOD,
            ),
            ReviewRecord(
                type = ReviewType.WORD,
                id = "5",
                repetitions = 2,
                intervalDays = 7.0,
                dueAt = clock.millis() + 7 * 86_400_000L, // future, not due
                lastReviewedAt = clock.millis() - 1_000L,
                firstReviewedAt = clock.millis() - 50_000L,
                lastRating = Rating.GOOD,
            ),
        )

        val controller = WordQuizController(
            level = 5,
            offset = null,
            batchSize = 10,
            catalog = catalog,
            store = store,
            clock = clock,
            randomSeed = 7L,
            scope = this,
        )
        advanceUntilIdle()

        val active1 = controller.state.value as WordQuizUiState.Active
        // Due word 6 + 5 unseen words (1,2,3,4,7) = 6 actionable words (future word 5 excluded)
        assertEquals(6, active1.total)
        assertEquals(6L, active1.card.word.id)
        assertEquals(listOf("ことば6"), active1.card.readings)
        assertEquals("kotoba6", active1.card.romaji)
        assertEquals(4, active1.card.options.size)
        assertTrue(active1.card.correctAnswer in active1.card.options)

        // Miss word 6 -> should record AGAIN review and repeat once at end of session
        val wrongOption = active1.card.options.first { it != active1.card.correctAnswer }
        controller.selectOption(wrongOption)
        advanceUntilIdle()

        val answered1 = controller.state.value as WordQuizUiState.Active
        assertFalse(answered1.card.wasCorrect)
        assertNotNull(store._reviews.value.firstOrNull { it.type == ReviewType.WORD && it.id == "6" })
        assertEquals(Rating.AGAIN, store._reviews.value.first { it.type == ReviewType.WORD && it.id == "6" }.lastRating)

        controller.advance()
        advanceUntilIdle()

        val active2 = controller.state.value as WordQuizUiState.Active
        assertEquals(7, active2.total) // repeated missed card appended once
        assertEquals(1L, active2.card.word.id)

        // Finish remaining cards with correct answers
        while (controller.state.value is WordQuizUiState.Active) {
            val current = controller.state.value as WordQuizUiState.Active
            controller.selectOption(current.card.correctAnswer)
            advanceUntilIdle()
            controller.advance()
            advanceUntilIdle()
        }

        val complete = controller.state.value as WordQuizUiState.Complete
        assertEquals(7, complete.answeredCount)
        assertEquals(6, complete.correctCount)
        assertEquals(1, store._sessions.value.size)
        assertEquals(SessionMode.QUIZ, store._sessions.value.first().mode)
        assertEquals(7, store._sessions.value.first().total)
    }

    @Test
    fun wordQuizFixedSet_excludesNonDueWhenActionableExistAndFallsBackWhenAllLearned() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)

        (1L..4L).forEach { id ->
            catalog.wordsById[id] = makeWord(id, "単語$id", "たんご$id", "tango$id", "term $id", jlpt = 4)
        }
        store._reviews.value = (1L..4L).map { id ->
            ReviewRecord(
                type = ReviewType.WORD,
                id = id.toString(),
                repetitions = 2,
                intervalDays = 5.0,
                dueAt = clock.millis() + 5 * 86_400_000L,
                lastReviewedAt = clock.millis() - (5L - id) * 60_000L,
                firstReviewedAt = clock.millis() - 10 * 86_400_000L,
                lastRating = Rating.GOOD,
            )
        }

        val controller = WordQuizController(
            level = 4,
            offset = 0,
            batchSize = 10,
            catalog = catalog,
            store = store,
            clock = clock,
            randomSeed = 11L,
            scope = this,
        )
        advanceUntilIdle()

        val active = controller.state.value as WordQuizUiState.Active
        assertEquals(4, active.total)
        assertEquals(1L, active.card.word.id)
    }

    @Test
    fun wordFlashcardsAndReadingQuiz_supportDueWordsCollectionsAndUndo() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)

        (1L..5L).forEach { id ->
            catalog.wordsById[id] = makeWord(id, "単語$id", "たんご$id", "tango$id", "term $id", jlpt = 5)
        }
        store._reviews.value = listOf(
            ReviewRecord(
                type = ReviewType.WORD,
                id = "1",
                repetitions = 1,
                intervalDays = 1.0,
                dueAt = clock.millis() - 5_000L,
                lastReviewedAt = clock.millis() - 100_000L,
                firstReviewedAt = clock.millis() - 100_000L,
                lastRating = Rating.GOOD,
            ),
            ReviewRecord(
                type = ReviewType.WORD,
                id = "2",
                repetitions = 1,
                intervalDays = 1.0,
                dueAt = clock.millis() - 1_000L,
                lastReviewedAt = clock.millis() - 100_000L,
                firstReviewedAt = clock.millis() - 100_000L,
                lastRating = Rating.GOOD,
            ),
        )

        val flashcardsController = WordQuizController(
            level = 5,
            offset = null,
            batchSize = 20,
            catalog = catalog,
            store = store,
            clock = clock,
            randomSeed = 5L,
            scope = this,
            source = WordSessionSource.DUE_WORDS,
            studyMode = WordStudyMode.FLASHCARDS,
        )
        advanceUntilIdle()

        val fc1 = flashcardsController.state.value as WordQuizUiState.Active
        assertEquals(2, fc1.total)
        assertEquals(WordStudyMode.FLASHCARDS, fc1.studyMode)
        assertEquals(4, fc1.card.ratingPreviews.size)
        assertFalse(fc1.card.revealed)

        flashcardsController.reveal()
        assertTrue((flashcardsController.state.value as WordQuizUiState.Active).card.revealed)

        flashcardsController.rate(Rating.EASY)
        advanceUntilIdle()

        val fc2 = flashcardsController.state.value as WordQuizUiState.Active
        assertEquals(1, fc2.index)
        assertTrue(fc2.canUndo)
        assertEquals(Rating.EASY, store._reviews.value.first { it.id == "1" }.lastRating)

        flashcardsController.undoLastRating()
        advanceUntilIdle()

        val restored = flashcardsController.state.value as WordQuizUiState.Active
        assertEquals(0, restored.index)
        assertEquals(Rating.GOOD, store._reviews.value.first { it.id == "1" }.lastRating)

        // Collection word reading quiz
        val setId = store.createSet("Vocab", emptyList(), listOf(3L, 4L))
        val readingController = WordQuizController(
            level = 5,
            offset = null,
            batchSize = 10,
            catalog = catalog,
            store = store,
            clock = clock,
            randomSeed = 7L,
            scope = this,
            source = WordSessionSource.COLLECTION,
            studyMode = WordStudyMode.QUIZ_READING,
            setId = setId,
        )
        advanceUntilIdle()

        val rq = readingController.state.value as WordQuizUiState.Active
        assertEquals(2, rq.total)
        assertEquals("たんご3", rq.card.correctAnswer)
        assertTrue(rq.card.options.size == 4)
        assertTrue("たんご3" in rq.card.options)
    }

    @Test
    fun wordTypedRecallListeningAndCramModeWorkWithoutTouchingSrs() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)

        (1L..4L).forEach { id ->
            catalog.wordsById[id] = makeWord(id, "水$id", "みず$id", "mizu$id", "water $id", jlpt = 5)
        }
        store.setSuspended(ReviewType.WORD, "4", true)

        val controller = WordQuizController(
            level = 5,
            offset = 0,
            batchSize = 10,
            catalog = catalog,
            store = store,
            clock = clock,
            randomSeed = 3L,
            scope = this,
            source = WordSessionSource.JLPT,
            studyMode = WordStudyMode.TYPED_READING,
            cramMode = true,
        )
        advanceUntilIdle()

        val active = controller.state.value as WordQuizUiState.Active
        assertEquals(3, active.total) // word 4 suspended & excluded
        assertTrue(active.cramMode)
        assertTrue(active.card.isTyped)

        controller.submitTypedAnswer("mizu1")
        advanceUntilIdle()
        val answered = controller.state.value as WordQuizUiState.Active
        assertTrue(answered.card.wasCorrect)
        assertTrue("Cram mode must leave reviews empty", store._reviews.value.isEmpty())

        val listeningController = WordQuizController(
            level = 5,
            offset = 0,
            batchSize = 10,
            catalog = catalog,
            store = store,
            clock = clock,
            randomSeed = 5L,
            scope = this,
            source = WordSessionSource.JLPT,
            studyMode = WordStudyMode.QUIZ_LISTENING,
        )
        advanceUntilIdle()
        val listenActive = listeningController.state.value as WordQuizUiState.Active
        assertTrue(listenActive.card.isListening)
        assertEquals(4, listenActive.card.options.size)
        assertTrue(listenActive.card.correctAnswer in listenActive.card.options)
    }

    @Test
    fun exitAfterAnswerSavesScoreBeforeNext() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)
        (1L..4L).forEach { id ->
            catalog.wordsById[id] = makeWord(id, "単語$id", "たんご$id", "tango$id", "term $id", jlpt = 5)
        }
        val setId = store.createSet("Words", emptyList(), listOf(1L, 2L, 3L))
        val controller = WordQuizController(
            level = 5, offset = null, batchSize = 10, source = WordSessionSource.COLLECTION,
            setId = setId, studyMode = WordStudyMode.QUIZ_READING,
            catalog = catalog, store = store, clock = clock, randomSeed = 1L, scope = this,
        )
        advanceUntilIdle()
        fun active() = controller.state.value as WordQuizUiState.Active
        controller.selectOption(active().card.correctAnswer)
        advanceUntilIdle()
        controller.finishAndExit {}
        advanceUntilIdle()
        assertEquals(1, store._sessions.value.single().total)
        assertEquals(1, store._sessions.value.single().correct)
    }

    @Test
    fun collectionExcludesSuspendedAndBuriedCards() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)
        (1L..4L).forEach { id ->
            catalog.wordsById[id] = makeWord(id, "単語$id", "たんご$id", "tango$id", "term $id", jlpt = 5)
        }
        val setId = store.createSet("Words", emptyList(), listOf(1L, 2L, 3L))
        store.setSuspended(ReviewType.WORD, "1", true)
        store.buryUntil(ReviewType.WORD, "2", clock.millis() + 60_000L, clock.millis())
        val controller = WordQuizController(
            level = 5, offset = null, batchSize = 10, source = WordSessionSource.COLLECTION,
            setId = setId, studyMode = WordStudyMode.FLASHCARDS,
            catalog = catalog, store = store, clock = clock, randomSeed = 1L, scope = this,
        )
        advanceUntilIdle()
        fun active() = controller.state.value as WordQuizUiState.Active
        assertEquals(3L, active().card.word.id)
    }

    @Test
    fun undoDoesNotReplayBuriedCard() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)
        (1L..4L).forEach { id ->
            catalog.wordsById[id] = makeWord(id, "単語$id", "たんご$id", "tango$id", "term $id", jlpt = 5)
        }
        val setId = store.createSet("Words", emptyList(), listOf(1L, 2L, 3L))
        val controller = WordQuizController(
            level = 5, offset = null, batchSize = 10, source = WordSessionSource.COLLECTION,
            setId = setId, studyMode = WordStudyMode.FLASHCARDS,
            catalog = catalog, store = store, clock = clock, randomSeed = 1L, scope = this,
        )
        advanceUntilIdle()
        fun active() = controller.state.value as WordQuizUiState.Active
        controller.reveal()
        controller.rate(Rating.GOOD)
        advanceUntilIdle()
        controller.buryCurrentCard()
        advanceUntilIdle()
        controller.undoLastRating()
        advanceUntilIdle()
        controller.reveal()
        controller.rate(Rating.GOOD)
        advanceUntilIdle()
        assertEquals(3L, active().card.word.id)
    }

    @Test
    fun undoDoesNotReplaySuspendedCard() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)
        (1L..4L).forEach { id ->
            catalog.wordsById[id] = makeWord(id, "単語$id", "たんご$id", "tango$id", "term $id", jlpt = 5)
        }
        val setId = store.createSet("Words", emptyList(), listOf(1L, 2L, 3L))
        val controller = WordQuizController(
            level = 5, offset = null, batchSize = 10, source = WordSessionSource.COLLECTION,
            setId = setId, studyMode = WordStudyMode.FLASHCARDS,
            catalog = catalog, store = store, clock = clock, randomSeed = 1L, scope = this,
        )
        advanceUntilIdle()
        fun active() = controller.state.value as WordQuizUiState.Active
        controller.reveal()
        controller.rate(Rating.GOOD)
        advanceUntilIdle()
        controller.suspendCurrentCard()
        advanceUntilIdle()
        controller.undoLastRating()
        advanceUntilIdle()
        controller.reveal()
        controller.rate(Rating.GOOD)
        advanceUntilIdle()
        assertEquals(3L, active().card.word.id)
    }
}
