package com.kanjiforge.app.ui.study

import com.kanjiforge.app.FakeReferenceCatalog
import com.kanjiforge.app.FakeStudyStore
import com.kanjiforge.app.MutableClock
import com.kanjiforge.app.data.reference.model.KanjiDetail
import com.kanjiforge.app.data.reference.model.KanjiSummary
import com.kanjiforge.app.data.reference.model.SentenceSummary
import com.kanjiforge.app.data.reference.model.StudySequenceFamily
import com.kanjiforge.app.data.reference.model.WordSummary
import com.kanjiforge.app.domain.CardDirection
import com.kanjiforge.app.domain.QuizPrompt
import com.kanjiforge.app.domain.Rating
import com.kanjiforge.app.domain.ReviewRecord
import com.kanjiforge.app.domain.ReviewType
import com.kanjiforge.app.domain.SessionMode
import com.kanjiforge.app.domain.SessionSpec
import com.kanjiforge.app.domain.StudyPreferences
import com.kanjiforge.app.domain.SentenceReaderState
import com.kanjiforge.app.domain.StudyCatalog
import com.kanjiforge.app.domain.TodayDashboardState
import com.kanjiforge.app.ui.navigation.StudySessionRoute
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StudySessionControllerTest {

    @Test
    fun dueOnlyRouteExcludesNewFutureAndHiddenEvenWhenNewIsPrioritized() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)
        store._preferences.value = StudyPreferences(prioritizeNewKanji = true)
        listOf("日", "月", "水", "木").forEachIndexed { index, char ->
            catalog.addKanji(makeDetail(index + 1, char, char))
        }
        for (char in listOf("日", "月")) {
            store.recordReview(ReviewType.KANJI, char, Rating.AGAIN, clock.millis() - 3_600_000)
        }
        store.setSuspended(ReviewType.KANJI, "月", true)
        store.recordReview(ReviewType.KANJI, "水", Rating.EASY, clock.millis())
        val route = StudySessionRoute.from(SessionMode.CARDS, SessionSpec.DueOnly)
        val controller = StudySessionController(
            mode = route.mode, spec = route.toSpec(), catalog = catalog, store = store,
            clock = clock, randomSeed = 1L, scope = this,
        )
        advanceUntilIdle()
        val active = controller.state.value as StudySessionUiState.Active
        assertEquals(1, active.total)
        assertEquals("日", active.card.summary.character)
    }

    @Test
    fun dashboardButtonRespectsSessionLimitAndKeepsBacklogVisible() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val store = FakeStudyStore(clock)
        store._preferences.value = StudyPreferences(maxSessionSize = 1)
        for (char in listOf("日", "月")) {
            store.recordReview(ReviewType.KANJI, char, Rating.AGAIN, clock.millis() - 3_600_000)
        }
        val dashboard = StudyCatalog(FakeReferenceCatalog(), store, clock, tickIntervalMs = 0)
            .observeTodayDashboard().filterIsInstance<TodayDashboardState.Ready>().first()
        assertEquals(2, dashboard.dueKanji)
        assertEquals(1, dashboard.nextSessionSize)
        assertEquals(1, dashboard.copy(dueKanji = 0, remainingNew = 10).nextSessionSize)
    }

    @Test
    fun dashboardLimitsNewCardsToAvailableCatalogAndDailyBudget() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)
        listOf("日", "月", "水", "木").forEachIndexed { index, char ->
            catalog.addKanji(makeDetail(index + 1, char, char))
        }
        val study = StudyCatalog(catalog, store, clock, tickIntervalMs = 0)
        suspend fun remaining() = study.observeTodayDashboard()
            .filterIsInstance<TodayDashboardState.Ready>().first().remainingNew
        store._preferences.value = StudyPreferences(dailyNew = 2)
        store.recordReview(ReviewType.KANJI, "日", Rating.GOOD, clock.millis())
        assertEquals(1, remaining())
        store._preferences.value = StudyPreferences(dailyNew = 100)
        store.setSuspended(ReviewType.KANJI, "月", true)
        store.buryUntil(ReviewType.KANJI, "水", clock.millis() + 1000, clock.millis())
        assertEquals(1, remaining())
        store.setSuspended(ReviewType.KANJI, "木", true)
        assertEquals(0, remaining())
    }

    @Test
    fun gradedReaderUsesHardestKanjiAndIgnoresReviewHistoryForProgress() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)
        val easy = makeDetail(1, "日", "day", sentenceRaw = "日です。")
        val hard = makeDetail(2, "翼", "wing", sentenceRaw = "日の翼。")
        catalog.addKanji(easy.copy(sentences = easy.sentences + hard.sentences))
        catalog.addKanji(hard)
        catalog.sequenceDecks[StudySequenceFamily.JLPT to 5] = listOf(easy.summary)
        catalog.sequenceDecks[StudySequenceFamily.JLPT to 1] = listOf(hard.summary)
        store.recordReview(ReviewType.KANJI, "日", Rating.GOOD, clock.millis())
        val study = StudyCatalog(catalog, store, clock, tickIntervalMs = 0)
        suspend fun sentences(level: Int) = study.observeSentenceReader(level)
            .filterIsInstance<SentenceReaderState.Ready>().first().sentences.map { it.sentence.id }
        assertEquals(listOf(1L), sentences(5))
        assertEquals(listOf(2L), sentences(1))
        val dashboard = study.observeTodayDashboard().filterIsInstance<TodayDashboardState.Ready>().first()
        assertEquals(0, dashboard.gradedReadingLevels.first().percentRead)
        study.toggleSentenceRead(1L)
        val updated = study.observeTodayDashboard().filterIsInstance<TodayDashboardState.Ready>().first()
        assertEquals(100, updated.gradedReadingLevels.first().percentRead)
        assertEquals(0, updated.gradedReadingLevels.last().percentRead)
    }

    @Test
    fun readMarksSurviveRecreationAndCanBeRemoved() {
        val clock = MutableClock(1_700_000_000_000L)
        var saved = emptySet<Long>()
        fun open() = StudyCatalog(FakeReferenceCatalog(), FakeStudyStore(clock), clock,
            initialReadIds = saved, persistReadIds = { saved = it })
        open().toggleSentenceRead(42L)
        assertEquals(setOf(42L), open().readSentenceIds.value)
        open().toggleSentenceRead(42L)
        assertTrue(open().readSentenceIds.value.isEmpty())
    }


    private fun makeDetail(
        code: Int,
        char: String,
        meaning: String,
        reading: String = "on$code",
        sentenceRaw: String = "",
    ): KanjiDetail {
        val summary = KanjiSummary(code, char, meaning, strokeCount = 4, jlpt = 5, grade = 1, sequence = code)
        return KanjiDetail(
            summary = summary,
            translation = meaning,
            on = listOf(reading),
            kun = emptyList(),
            nanori = emptyList(),
            romanizedReading = reading,
            strokePaths = listOf("M 10 10 L 90 90"),
            radicals = emptyList(),
            decomposition = "",
            classicalRadical = null,
            notes = "",
            words = listOf(WordSummary(code.toLong(), listOf("${char}語"), listOf(reading), listOf(reading), listOf(meaning), listOf("n"), 5, true, "", "")),
            sentences = if (sentenceRaw.isNotEmpty()) listOf(SentenceSummary(code.toLong(), sentenceRaw, "tr")) else emptyList(),
            names = emptyList(),
        )
    }

    @Test
    fun sequenceSetRespectsDailyNewCapOrdersDueBeforeOlderAndResetsRevealOnAdvance() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)

        val deck = (1..10).map { i ->
            val ch = Char(0x4E00 + i).toString()
            makeDetail(0x4E00 + i, ch, "meaning-$i").also { catalog.addKanji(it) }.summary
        }
        catalog.sequenceDecks[StudySequenceFamily.JLPT to 5] = deck

        // 2 new kanji already reviewed today, dailyNew = 4 => remainingNew = 2.
        // Cards 1..6 are reviewed (1..3 due, 4..6 older); cards 7..10 are unseen in Set 1 -> 7, 8 picked first.
        val todayStart = clock.millis() - 1_000L
        store._preferences.value = StudyPreferences(dailyNew = 4, cardDirection = CardDirection.MEANING, autoPlayAudio = true)
        store._reviews.value = (1..6).map { i ->
            val ch = Char(0x4E00 + i).toString()
            ReviewRecord(
                type = ReviewType.KANJI,
                id = ch,
                repetitions = 1,
                intervalDays = 1.0,
                dueAt = if (i <= 3) clock.millis() - (10 - i) * 1_000L else clock.millis() + i * 100_000L,
                lastReviewedAt = todayStart + if (i <= 2) 100L else -90_000_000L,
                firstReviewedAt = if (i <= 2) todayStart else todayStart - 90_000_000L,
                lastRating = Rating.GOOD,
            )
        }

        val controller = StudySessionController(
            mode = SessionMode.CARDS,
            spec = SessionSpec.SequenceSet(StudySequenceFamily.JLPT, 5, offset = 0, batchSize = 10),
            catalog = catalog,
            store = store,
            clock = clock,
            scope = this,
        )
        advanceUntilIdle()

        val first = controller.state.value as StudySessionUiState.Active
        // Unseen 7, 8 (2 allowed) + due 1..3 = 5 actionable cards (non-due cards 4..6 are excluded)
        assertEquals(5, first.total)
        assertEquals(Char(0x4E00 + 7).toString(), first.card.summary.character)
        assertTrue(first.card.isNewCard)
        assertFalse(first.card.revealed)

        controller.reveal()
        assertTrue((controller.state.value as StudySessionUiState.Active).card.revealed)

        // Rapid double-tap rate only records 1 review for card 0
        controller.rate(Rating.GOOD)
        controller.rate(Rating.EASY)
        advanceUntilIdle()

        val second = controller.state.value as StudySessionUiState.Active
        assertEquals(1, second.index)
        assertEquals(Char(0x4E00 + 8).toString(), second.card.summary.character)
        assertFalse("Advancing must reset revealed before emitting card", second.card.revealed)
    }

    @Test
    fun sequenceSetFallsBackToOlderCardsOnlyWhenNoUnseenOrDueRemain() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)

        val deck = (1..4).map { i ->
            val ch = Char(0x4E00 + i).toString()
            makeDetail(0x4E00 + i, ch, "meaning-$i").also { catalog.addKanji(it) }.summary
        }
        catalog.sequenceDecks[StudySequenceFamily.JLPT to 5] = deck

        store._reviews.value = (1..4).map { i ->
            val ch = Char(0x4E00 + i).toString()
            ReviewRecord(
                type = ReviewType.KANJI,
                id = ch,
                repetitions = 2,
                intervalDays = 5.0,
                dueAt = clock.millis() + 5 * 86_400_000L,
                lastReviewedAt = clock.millis() - (5 - i) * 60_000L,
                firstReviewedAt = clock.millis() - 10 * 86_400_000L,
                lastRating = Rating.GOOD,
            )
        }

        val controller = StudySessionController(
            mode = SessionMode.CARDS,
            spec = SessionSpec.SequenceSet(StudySequenceFamily.JLPT, 5, offset = 0, batchSize = 10),
            catalog = catalog,
            store = store,
            clock = clock,
            scope = this,
        )
        advanceUntilIdle()

        val active = controller.state.value as StudySessionUiState.Active
        assertEquals(4, active.total)
        assertEquals(Char(0x4E00 + 1).toString(), active.card.summary.character)
    }

    @Test
    fun quizUsesSingleBatchQueryStripsFuriganaAndRetriesMissedCardOnce() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)

        val d1 = makeDetail(1, "一", "one", "いち", "{2ことし}今年　は　{ひと}一つ。")
        val d2 = makeDetail(2, "二", "two", "に", "{ふた}二つ　ある。")
        val d3 = makeDetail(3, "三", "three", "さん", "{みっ}三つ。")
        val d4 = makeDetail(4, "四", "four", "よん", "{よっ}四つ。")
        listOf(d1, d2, d3, d4).forEach(catalog::addKanji)
        catalog.sequenceDecks[StudySequenceFamily.JLPT to 5] = listOf(d1.summary, d2.summary)

        store._preferences.value = StudyPreferences(
            quizPrompt = QuizPrompt.SENTENCE,
            repeatWrongAnswers = true,
        )

        val controller = StudySessionController(
            mode = SessionMode.QUIZ,
            spec = SessionSpec.SequenceSet(StudySequenceFamily.JLPT, 5, offset = 0, batchSize = 10),
            catalog = catalog,
            store = store,
            clock = clock,
            randomSeed = 42L,
            scope = this,
        )
        advanceUntilIdle()

        val q1 = controller.state.value as StudySessionUiState.Active
        val quiz1 = q1.card.quiz!!
        assertEquals(QuizPrompt.SENTENCE, quiz1.prompt)
        assertEquals("今年は一つ。", quiz1.correctAnswer)
        assertEquals(1, catalog.getQuizCandidatesCalls)
        assertEquals(true, catalog.lastQuizIncludeSentences)
        assertEquals(false, catalog.lastQuizIncludeWords)
        assertNull(quiz1.selectedAnswer)

        // Miss first card -> should be appended once at end of queue
        controller.selectQuizOption(quiz1.options.first { it != quiz1.correctAnswer })
        advanceUntilIdle()
        controller.advanceAfterQuiz()
        advanceUntilIdle()

        val q2 = controller.state.value as StudySessionUiState.Active
        assertEquals(3, q2.total)
        assertNull("Next card must clear selectedAnswer before emit", q2.card.quiz?.selectedAnswer)

        // Answer card 2 correctly
        controller.selectQuizOption(q2.card.quiz!!.correctAnswer)
        advanceUntilIdle()
        controller.advanceAfterQuiz()
        advanceUntilIdle()

        // Card 3 is the retried card 1; miss it again -> must NOT append a second retry
        val q3 = controller.state.value as StudySessionUiState.Active
        assertEquals("一", q3.card.summary.character)
        controller.selectQuizOption(null)
        advanceUntilIdle()
        controller.advanceAfterQuiz()
        advanceUntilIdle()

        val complete = controller.state.value as StudySessionUiState.Complete
        assertEquals(3, complete.answeredCount)
        assertEquals(1, complete.correctCount)
        assertEquals(1, store._sessions.value.size)
    }

    @Test
    fun finishIfAnsweredIgnoresZeroZeroExitsAndIsIdempotent() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)
        catalog.addKanji(makeDetail(1, "日", "day"))

        val controller = StudySessionController(
            mode = SessionMode.WRITING,
            spec = SessionSpec.SingleKanji(1),
            catalog = catalog,
            store = store,
            clock = clock,
            scope = this,
        )
        advanceUntilIdle()

        var exited = false
        controller.finishAndExit { exited = true }
        advanceUntilIdle()

        assertTrue(exited)
        assertEquals("0/0 sessions must not be saved", 0, store._sessions.value.size)

        controller.rate(Rating.GOOD)
        advanceUntilIdle()
        controller.finishIfAnswered()
        advanceUntilIdle()

        assertEquals(1, store._sessions.value.size)
        assertEquals(1, store._sessions.value.first().total)
        assertEquals(1, store._sessions.value.first().correct)
    }

    @Test
    fun explicitQuizFocusOverridesPreferencesAcrossAllQuestions() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)

        val d1 = makeDetail(1, "一", "one", "いち")
        val d2 = makeDetail(2, "二", "two", "に")
        val d3 = makeDetail(3, "三", "three", "さん")
        val d4 = makeDetail(4, "四", "four", "よん")
        listOf(d1, d2, d3, d4).forEach(catalog::addKanji)
        catalog.sequenceDecks[StudySequenceFamily.JLPT to 5] = listOf(d1.summary, d2.summary)

        store._preferences.value = StudyPreferences(quizPrompt = QuizPrompt.MIXED)

        val controller = StudySessionController(
            mode = SessionMode.QUIZ,
            spec = SessionSpec.SequenceSet(StudySequenceFamily.JLPT, 5, offset = 0, batchSize = 10),
            catalog = catalog,
            store = store,
            clock = clock,
            randomSeed = 7L,
            scope = this,
            quizFocus = QuizPrompt.READING,
        )
        advanceUntilIdle()

        val q1 = controller.state.value as StudySessionUiState.Active
        assertEquals(QuizPrompt.READING, q1.quizFocus)
        assertEquals(QuizPrompt.READING, q1.card.quiz?.prompt)
        assertEquals("いち", q1.card.quiz?.correctAnswer)

        controller.selectQuizOption(q1.card.quiz!!.correctAnswer)
        advanceUntilIdle()
        controller.advanceAfterQuiz()
        advanceUntilIdle()

        val q2 = controller.state.value as StudySessionUiState.Active
        assertEquals(QuizPrompt.READING, q2.quizFocus)
        assertEquals(QuizPrompt.READING, q2.card.quiz?.prompt)
        assertEquals("に", q2.card.quiz?.correctAnswer)
    }

    @Test
    fun missingReadingOrWordFallsBackToMeaningAndMatchesPrompt() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)

        val noReadingSummary = KanjiSummary(1, "々", "repetition", strokeCount = 3, jlpt = null, grade = null, sequence = 1)
        val noReadingDetail = KanjiDetail(
            summary = noReadingSummary,
            translation = "repetition",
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
        val d2 = makeDetail(2, "二", "two", "に")
        val d3 = makeDetail(3, "三", "three", "さん")
        val d4 = makeDetail(4, "四", "four", "よん")
        listOf(noReadingDetail, d2, d3, d4).forEach(catalog::addKanji)
        catalog.sequenceDecks[StudySequenceFamily.JLPT to 5] = listOf(noReadingSummary)

        val readingController = StudySessionController(
            mode = SessionMode.QUIZ,
            spec = SessionSpec.SequenceSet(StudySequenceFamily.JLPT, 5, offset = 0, batchSize = 10),
            catalog = catalog,
            store = store,
            clock = clock,
            randomSeed = 11L,
            scope = this,
            quizFocus = QuizPrompt.READING,
        )
        advanceUntilIdle()

        val readingActive = readingController.state.value as StudySessionUiState.Active
        assertEquals(QuizPrompt.MEANING, readingActive.card.quiz?.prompt)
        assertEquals("repetition", readingActive.card.quiz?.correctAnswer)

        val wordController = StudySessionController(
            mode = SessionMode.QUIZ,
            spec = SessionSpec.SequenceSet(StudySequenceFamily.JLPT, 5, offset = 0, batchSize = 10),
            catalog = catalog,
            store = store,
            clock = clock,
            randomSeed = 11L,
            scope = this,
            quizFocus = QuizPrompt.WORD,
        )
        advanceUntilIdle()

        val wordActive = wordController.state.value as StudySessionUiState.Active
        assertEquals(QuizPrompt.MEANING, wordActive.card.quiz?.prompt)
        assertEquals("repetition", wordActive.card.quiz?.correctAnswer)
    }

    @Test
    fun ratingPreviewsUndoNoteAndTroubleKanjiSpecWorkEndToEnd() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)

        val d1 = makeDetail(0x65E5, "日", "day", "にち")
        val d2 = makeDetail(0x6708, "月", "month", "げつ")
        catalog.addKanji(d1)
        catalog.addKanji(d2)
        store.saveNote(ReviewType.KANJI, "日", "Remember the sun")
        store._reviews.value = listOf(
            ReviewRecord(
                type = ReviewType.KANJI,
                id = "日",
                repetitions = 0,
                intervalDays = 0.01,
                dueAt = clock.millis() - 1000L,
                lastReviewedAt = clock.millis() - 5000L,
                firstReviewedAt = clock.millis() - 5000L,
                lastRating = Rating.AGAIN,
                stability = 0.4,
                difficulty = 8.0,
                lapses = 3,
            ),
            ReviewRecord(
                type = ReviewType.KANJI,
                id = "月",
                repetitions = 2,
                intervalDays = 10.0,
                dueAt = clock.millis() + 500_000L,
                lastReviewedAt = clock.millis() - 5000L,
                firstReviewedAt = clock.millis() - 500_000L,
                lastRating = Rating.GOOD,
                stability = 10.0,
                difficulty = 4.0,
                lapses = 0,
            ),
        )

        val controller = StudySessionController(
            mode = SessionMode.CARDS,
            spec = SessionSpec.TroubleKanji,
            catalog = catalog,
            store = store,
            clock = clock,
            scope = this,
        )
        advanceUntilIdle()

        val active1 = controller.state.value as StudySessionUiState.Active
        assertEquals(1, active1.total)
        assertEquals("日", active1.card.summary.character)
        assertEquals("Remember the sun", active1.card.userNote)
        assertEquals(4, active1.card.ratingPreviews.size)
        assertFalse(active1.canUndo)

        // Add second card to test undo before completion
        val seqCatalog = FakeReferenceCatalog().apply {
            addKanji(d1)
            addKanji(d2)
            sequenceDecks[StudySequenceFamily.JLPT to 5] = listOf(d1.summary, d2.summary)
        }
        val seqStore = FakeStudyStore(clock).apply {
            saveNote(ReviewType.KANJI, "日", "Sun note")
        }
        val seqController = StudySessionController(
            mode = SessionMode.CARDS,
            spec = SessionSpec.SequenceSet(StudySequenceFamily.JLPT, 5, offset = 0, batchSize = 10),
            catalog = seqCatalog,
            store = seqStore,
            clock = clock,
            scope = this,
        )
        advanceUntilIdle()

        seqController.reveal()
        seqController.rate(Rating.GOOD)
        advanceUntilIdle()

        val second = seqController.state.value as StudySessionUiState.Active
        assertEquals(1, second.index)
        assertTrue(second.canUndo)
        assertEquals(1, seqStore._reviews.value.size)

        seqController.undoLastRating()
        advanceUntilIdle()

        val restored = seqController.state.value as StudySessionUiState.Active
        assertEquals(0, restored.index)
        assertTrue(restored.card.revealed)
        assertFalse(restored.canUndo)
        assertTrue("Undoing an unseen card must remove the newly created review", seqStore._reviews.value.isEmpty())
    }

    @Test
    fun typedRecallListeningCramModeAndSuspendBuryBehaveProperly() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)

        val d1 = makeDetail(1, "水", "water", "みず")
        val d2 = makeDetail(2, "火", "fire", "ひ")
        val d3 = makeDetail(3, "木", "tree", "き")
        val d4 = makeDetail(4, "山", "mountain", "やま")
        listOf(d1, d2, d3, d4).forEach(catalog::addKanji)
        catalog.sequenceDecks[StudySequenceFamily.JLPT to 5] = listOf(d1.summary, d2.summary)

        val cramTypedController = StudySessionController(
            mode = SessionMode.QUIZ,
            spec = SessionSpec.SequenceSet(StudySequenceFamily.JLPT, 5, offset = 0, batchSize = 10),
            catalog = catalog,
            store = store,
            clock = clock,
            randomSeed = 9L,
            scope = this,
            quizFocus = QuizPrompt.TYPED_READING,
            cramMode = true,
        )
        advanceUntilIdle()

        val active1 = cramTypedController.state.value as StudySessionUiState.Active
        assertTrue(active1.cramMode)
        assertTrue(active1.card.quiz?.isTyped == true)
        assertTrue(active1.card.ratingPreviews.isEmpty())

        cramTypedController.submitTypedAnswer("mizu")
        advanceUntilIdle()

        val answered1 = cramTypedController.state.value as StudySessionUiState.Active
        assertTrue(answered1.card.quiz?.wasCorrect == true)
        assertTrue("Cram mode must not persist FSRS reviews", store._reviews.value.isEmpty())

        cramTypedController.advanceAfterQuiz()
        advanceUntilIdle()

        val active2 = cramTypedController.state.value as StudySessionUiState.Active
        assertEquals("火", active2.card.summary.character)
        cramTypedController.suspendCurrentCard()
        advanceUntilIdle()

        assertTrue(store._cardStates.value.any { it.id == "火" && it.suspended })
        assertTrue(cramTypedController.state.value is StudySessionUiState.Complete)

        val listeningController = StudySessionController(
            mode = SessionMode.QUIZ,
            spec = SessionSpec.SequenceSet(StudySequenceFamily.JLPT, 5, offset = 0, batchSize = 10),
            catalog = catalog,
            store = store,
            clock = clock,
            randomSeed = 9L,
            scope = this,
            quizFocus = QuizPrompt.LISTENING,
        )
        advanceUntilIdle()
        val listeningActive = listeningController.state.value as StudySessionUiState.Active
        assertEquals(1, listeningActive.total) // suspended "火" excluded!
        assertTrue(listeningActive.card.quiz?.isListening == true)
        assertEquals("水 · water", listeningActive.card.quiz?.correctAnswer)
    }

    @Test
    fun smartDistractorsIncludeLookAlikesAndRecordConfusionOnMistake() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)

        val sharedRad = com.kanjiforge.app.data.reference.model.RadicalLink(60, "彳", "step", 1)
        val target = KanjiDetail(
            KanjiSummary(1, "待", "wait", 9, 4, 3, 1), "wait", listOf("タイ"), listOf("まつ"), emptyList(),
            "matsu", emptyList(), listOf(sharedRad), "", 60, "", emptyList(), emptyList(), emptyList(),
        )
        val lookAlike = KanjiDetail(
            KanjiSummary(2, "持", "hold", 9, 4, 3, 2), "hold", listOf("ジ"), listOf("もつ"), emptyList(),
            "motsu", emptyList(), listOf(sharedRad), "", 60, "", emptyList(), emptyList(), emptyList(),
        )
        val other1 = makeDetail(3, "山", "mountain", "やま")
        val other2 = makeDetail(4, "川", "river", "かわ")
        listOf(target, lookAlike, other1, other2).forEach(catalog::addKanji)
        catalog.sequenceDecks[StudySequenceFamily.JLPT to 4] = listOf(target.summary)

        val controller = StudySessionController(
            mode = SessionMode.QUIZ,
            spec = SessionSpec.SequenceSet(StudySequenceFamily.JLPT, 4, offset = 0, batchSize = 10),
            catalog = catalog,
            store = store,
            clock = clock,
            randomSeed = 3L,
            scope = this,
            quizFocus = QuizPrompt.MEANING,
        )
        advanceUntilIdle()

        val active = controller.state.value as StudySessionUiState.Active
        val options = active.card.quiz?.options.orEmpty()
        assertTrue("Look-alike distractor 'hold' must be included in smart quiz options", "hold" in options)

        controller.selectQuizOption("hold")
        advanceUntilIdle()

        assertEquals(1, store._confusionPairs.value.size)
        assertEquals("待", store._confusionPairs.value.first().targetChar)
        assertEquals("持", store._confusionPairs.value.first().confusedChar)
    }

    @Test
    fun skipCurrentCardAdvancesQueueWithoutRecordingReviewOrHidingCard() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)
        val d1 = makeDetail(1, "日", "day", "にち")
        val d2 = makeDetail(2, "月", "month", "げつ")
        catalog.addKanji(d1)
        catalog.addKanji(d2)
        catalog.sequenceDecks[StudySequenceFamily.JLPT to 5] = listOf(d1.summary, d2.summary)

        val controller = StudySessionController(
            mode = SessionMode.CARDS,
            spec = SessionSpec.SequenceSet(StudySequenceFamily.JLPT, 5, offset = 0, batchSize = 10),
            catalog = catalog,
            store = store,
            clock = clock,
            randomSeed = 1L,
            scope = this,
        )
        advanceUntilIdle()

        val first = controller.state.value as StudySessionUiState.Active
        assertEquals("日", first.card.summary.character)

        controller.skipCurrentCard()
        advanceUntilIdle()

        val second = controller.state.value as StudySessionUiState.Active
        assertEquals("月", second.card.summary.character)
        assertTrue(store._reviews.value.isEmpty())
        assertTrue(store._cardStates.value.isEmpty())
    }

    @Test
    fun quizGeneratesSixOptionsAndTracksLiveCorrectAndWrongCountsWithoutDoubleCounting() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)
        val entries = listOf(
            makeDetail(1, "大", "large", "だい"),
            makeDetail(2, "小", "small", "しょう"),
            makeDetail(3, "上", "above", "じょう"),
            makeDetail(4, "下", "below", "か"),
            makeDetail(5, "足", "leg", "あし"),
            makeDetail(6, "口", "mouth", "くち"),
            makeDetail(7, "一", "one", "いち"),
        )
        entries.forEach(catalog::addKanji)
        catalog.sequenceDecks[StudySequenceFamily.JLPT to 5] = entries.map { it.summary }

        val controller = StudySessionController(
            mode = SessionMode.QUIZ,
            spec = SessionSpec.SequenceSet(StudySequenceFamily.JLPT, 5, offset = 0, batchSize = 2),
            catalog = catalog,
            store = store,
            clock = clock,
            randomSeed = 42L,
            scope = this,
            quizFocus = QuizPrompt.MEANING,
        )
        advanceUntilIdle()

        val first = controller.state.value as StudySessionUiState.Active
        assertEquals(0, first.correctCount)
        assertEquals(0, first.wrongCount)
        val firstQuiz = first.card.quiz!!
        assertEquals(6, firstQuiz.options.size)

        // Answer first question correctly
        controller.selectQuizOption(firstQuiz.correctAnswer)
        advanceUntilIdle()
        val firstAnswered = controller.state.value as StudySessionUiState.Active
        assertEquals(1, firstAnswered.correctCount)
        assertEquals(0, firstAnswered.wrongCount)

        // Advance to second question -> no double-counting
        controller.advanceAfterQuiz()
        advanceUntilIdle()
        val second = controller.state.value as StudySessionUiState.Active
        assertEquals(1, second.correctCount)
        assertEquals(0, second.wrongCount)

        // Answer second question wrongly
        val wrongOption = second.card.quiz!!.options.first { it != second.card.quiz!!.correctAnswer }
        controller.selectQuizOption(wrongOption)
        advanceUntilIdle()
        val secondAnswered = controller.state.value as StudySessionUiState.Active
        assertEquals(1, secondAnswered.correctCount)
        assertEquals(1, secondAnswered.wrongCount)
    }

    @Test
    fun infoToKanjiAndExampleToKanjiQuizPromptsProvideSixKanjiOptionsAndMaskedWordHints() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)

        val flowerWord = com.kanjiforge.app.data.reference.model.WordSummary(
            id = 500L,
            forms = listOf("花見"),
            readings = listOf("はなみ"),
            romaji = listOf("hanami"),
            glosses = listOf("cherry blossom viewing"),
            tags = listOf("n"),
            jlpt = 5,
            common = true,
            translation = "cherry blossom viewing",
            notes = "",
        )
        val flowerDetail = KanjiDetail(
            KanjiSummary(1, "花", "flower", 7, 5, 1, 1),
            "flower",
            listOf("カ"),
            listOf("はな"),
            emptyList(),
            "hana",
            emptyList(),
            emptyList(),
            "",
            null,
            "",
            listOf(flowerWord),
            emptyList(),
            emptyList(),
        )
        val others = listOf(
            makeDetail(2, "山", "mountain", "やま"),
            makeDetail(3, "川", "river", "かわ"),
            makeDetail(4, "日", "day", "にち"),
            makeDetail(5, "月", "month", "げつ"),
            makeDetail(6, "木", "tree", "き"),
            makeDetail(7, "水", "water", "みず"),
        )
        (listOf(flowerDetail) + others).forEach(catalog::addKanji)
        catalog.sequenceDecks[StudySequenceFamily.JLPT to 5] = (listOf(flowerDetail) + others).map { it.summary }

        val infoController = StudySessionController(
            mode = SessionMode.QUIZ,
            spec = SessionSpec.SequenceSet(StudySequenceFamily.JLPT, 5, offset = 0, batchSize = 1),
            catalog = catalog,
            store = store,
            clock = clock,
            randomSeed = 11L,
            scope = this,
            quizFocus = QuizPrompt.INFO_TO_KANJI,
        )
        advanceUntilIdle()
        val infoQuiz = (infoController.state.value as StudySessionUiState.Active).card.quiz!!
        assertEquals(QuizPrompt.INFO_TO_KANJI, infoQuiz.prompt)
        assertEquals("花", infoQuiz.correctAnswer)
        assertEquals(6, infoQuiz.options.size)
        assertTrue("花" in infoQuiz.options)

        val exampleController = StudySessionController(
            mode = SessionMode.QUIZ,
            spec = SessionSpec.SequenceSet(StudySequenceFamily.JLPT, 5, offset = 0, batchSize = 1),
            catalog = catalog,
            store = store,
            clock = clock,
            randomSeed = 11L,
            scope = this,
            quizFocus = QuizPrompt.EXAMPLE_TO_KANJI,
        )
        advanceUntilIdle()
        val exampleQuiz = (exampleController.state.value as StudySessionUiState.Active).card.quiz!!
        assertEquals(QuizPrompt.EXAMPLE_TO_KANJI, exampleQuiz.prompt)
        assertEquals("花", exampleQuiz.correctAnswer)
        assertEquals("○見", exampleQuiz.maskedExampleWord)
        assertEquals("はなみ", exampleQuiz.exampleReading)
        assertEquals("cherry blossom viewing", exampleQuiz.exampleMeaning)
        assertEquals(6, exampleQuiz.options.size)
    }

    @Test
    fun useUnderscoreBlankPrioritizeNewKanjiAndMaxSessionSizeWorkEndToEnd() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)

        store.updatePreferences {
            it.copy(
                useUnderscoreBlank = true,
                prioritizeNewKanji = true,
                maxSessionSize = 2,
                quizTimerSeconds = 15,
                hideQuizReadingHints = true,
                autoAdvanceQuiz = false,
                simplifyReadings = true,
                simplifyMeanings = true,
            )
        }

        val flowerWord = WordSummary(
            id = 501L,
            forms = listOf("花見"),
            readings = listOf("はなみ"),
            romaji = listOf("hanami"),
            glosses = listOf("cherry blossom viewing"),
            tags = listOf("n"),
            jlpt = 5,
            common = true,
            translation = "cherry blossom viewing",
            notes = "",
        )
        val flowerDetail = KanjiDetail(
            KanjiSummary(1, "花", "flower", 7, 5, 1, 1),
            "flower",
            listOf("カ"),
            listOf("はな"),
            emptyList(),
            "hana",
            emptyList(),
            emptyList(),
            "",
            null,
            "",
            listOf(flowerWord),
            emptyList(),
            emptyList(),
        )
        val mountain = makeDetail(2, "山", "mountain", "やま")
        val river = makeDetail(3, "川", "river", "かわ")
        val day = makeDetail(4, "日", "day", "にち")
        listOf(flowerDetail, mountain, river, day).forEach(catalog::addKanji)

        store._reviews.value = listOf(
            ReviewRecord(
                type = ReviewType.KANJI,
                id = "日",
                repetitions = 1,
                intervalDays = 1.0,
                dueAt = clock.millis() - 1_000L,
                lastReviewedAt = clock.millis() - 10_000L,
                firstReviewedAt = clock.millis() - 10_000L,
                lastRating = Rating.GOOD,
            ),
        )

        val controller = StudySessionController(
            mode = SessionMode.QUIZ,
            spec = SessionSpec.DailyReview,
            catalog = catalog,
            store = store,
            clock = clock,
            randomSeed = 7L,
            scope = this,
            quizFocus = QuizPrompt.EXAMPLE_TO_KANJI,
        )
        advanceUntilIdle()

        val active = controller.state.value as StudySessionUiState.Active
        assertEquals(2, active.total)
        assertEquals("花", active.card.summary.character)
        assertEquals("＿見", active.card.quiz?.maskedExampleWord)
        assertEquals(15, active.quizTimerSeconds)
        assertTrue(active.hideQuizReadingHints)
        assertFalse(active.autoAdvanceQuiz)
        assertTrue(active.simplifyReadings)
        assertTrue(active.simplifyMeanings)
    }

    @Test
    fun exitAfterAnswerSavesScoreBeforeNext() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)
        catalog.addKanji(makeDetail(1, "水", "water", "みず"))
        catalog.addKanji(makeDetail(2, "火", "fire", "ひ"))
        catalog.addKanji(makeDetail(3, "木", "tree", "き"))
        val setId = store.createSet("Kanji", listOf("水", "火", "木"), emptyList())
        val controller = StudySessionController(
            spec = SessionSpec.Collection(setId), mode = SessionMode.QUIZ,
            catalog = catalog, store = store, clock = clock, randomSeed = 1L, scope = this,
        )
        advanceUntilIdle()
        fun active() = controller.state.value as StudySessionUiState.Active
        controller.selectQuizOption(active().card.quiz!!.correctAnswer)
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
        catalog.addKanji(makeDetail(1, "水", "water", "みず"))
        catalog.addKanji(makeDetail(2, "火", "fire", "ひ"))
        catalog.addKanji(makeDetail(3, "木", "tree", "き"))
        val setId = store.createSet("Kanji", listOf("水", "火", "木"), emptyList())
        store.setSuspended(ReviewType.KANJI, "水", true)
        store.buryUntil(ReviewType.KANJI, "火", clock.millis() + 60_000L, clock.millis())
        val controller = StudySessionController(
            spec = SessionSpec.Collection(setId), mode = SessionMode.CARDS,
            catalog = catalog, store = store, clock = clock, randomSeed = 1L, scope = this,
        )
        advanceUntilIdle()
        fun active() = controller.state.value as StudySessionUiState.Active
        assertEquals("木", active().card.summary.character)
    }

    @Test
    fun undoDoesNotReplayBuriedCard() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)
        catalog.addKanji(makeDetail(1, "水", "water", "みず"))
        catalog.addKanji(makeDetail(2, "火", "fire", "ひ"))
        catalog.addKanji(makeDetail(3, "木", "tree", "き"))
        val setId = store.createSet("Kanji", listOf("水", "火", "木"), emptyList())
        val controller = StudySessionController(
            spec = SessionSpec.Collection(setId), mode = SessionMode.CARDS,
            catalog = catalog, store = store, clock = clock, randomSeed = 1L, scope = this,
        )
        advanceUntilIdle()
        fun active() = controller.state.value as StudySessionUiState.Active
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
        assertEquals("木", active().card.summary.character)
    }

    @Test
    fun undoDoesNotReplaySuspendedCard() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)
        catalog.addKanji(makeDetail(1, "水", "water", "みず"))
        catalog.addKanji(makeDetail(2, "火", "fire", "ひ"))
        catalog.addKanji(makeDetail(3, "木", "tree", "き"))
        val setId = store.createSet("Kanji", listOf("水", "火", "木"), emptyList())
        val controller = StudySessionController(
            spec = SessionSpec.Collection(setId), mode = SessionMode.CARDS,
            catalog = catalog, store = store, clock = clock, randomSeed = 1L, scope = this,
        )
        advanceUntilIdle()
        fun active() = controller.state.value as StudySessionUiState.Active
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
        assertEquals("木", active().card.summary.character)
    }

    @Test
    fun tracksComboXpInlineNoteAndRestartsMissedOnly() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)

        val sun = makeDetail(1, "日", "sun", "ニチ")
        val moon = makeDetail(2, "月", "moon", "ゲツ")
        catalog.addKanji(sun)
        catalog.addKanji(moon)

        val controller = StudySessionController(
            mode = SessionMode.CARDS,
            spec = SessionSpec.DailyReview,
            catalog = catalog,
            store = store,
            clock = clock,
            scope = this,
        )
        advanceUntilIdle()

        val first = controller.state.value as StudySessionUiState.Active
        assertEquals("日", first.card.summary.character)
        controller.saveInlineNote("Golden sun inside a frame")
        advanceUntilIdle()
        val noted = controller.state.value as StudySessionUiState.Active
        assertTrue(noted.card.memoryHook?.isPersonalNote == true)
        assertEquals("Golden sun inside a frame", noted.card.memoryHook?.story)

        controller.rate(Rating.GOOD)
        advanceUntilIdle()
        val second = controller.state.value as StudySessionUiState.Active
        assertEquals(1, second.currentCombo)
        assertEquals(10, second.sessionXp)

        controller.rate(Rating.AGAIN)
        advanceUntilIdle()
        val complete = controller.state.value as StudySessionUiState.Complete
        assertEquals(1, complete.maxCombo)
        assertEquals(10, complete.xpEarned)
        assertEquals(1, complete.missedKanji.size)
        assertEquals("月", complete.missedKanji.first().character)

        controller.restartMissedOnly()
        advanceUntilIdle()
        val replay = controller.state.value as StudySessionUiState.Active
        assertEquals(1, replay.total)
        assertEquals("月", replay.card.summary.character)
    }
}
