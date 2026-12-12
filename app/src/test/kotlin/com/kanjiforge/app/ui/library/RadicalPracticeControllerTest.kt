package com.kanjiforge.app.ui.library

import com.kanjiforge.app.FakeReferenceCatalog
import com.kanjiforge.app.FakeStudyStore
import com.kanjiforge.app.MutableClock
import com.kanjiforge.app.data.reference.model.RadicalSummary
import com.kanjiforge.app.domain.SessionMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RadicalPracticeControllerTest {

    private fun radical(code: Int, ch: String, meaning: String, reading: String, strokes: Int, seq: Int = code) =
        RadicalSummary(
            code = code,
            character = ch,
            meaning = meaning,
            reading = reading,
            strokeCount = strokes,
            sequence = seq,
            strokePaths = listOf("M 10 50 L 90 50"),
        )

    @Test
    fun groupRadicalsByStrokeCount_sortsAscendingWithCorrectLabels() {
        val grouped = groupRadicalsByStrokeCount(
            listOf(
                radical(3, "口", "mouth", "くち", strokes = 3, seq = 30),
                radical(1, "一", "one", "いち", strokes = 1, seq = 1),
                radical(2, "人", "person", "ひと", strokes = 2, seq = 9),
                radical(4, "丨", "line", "ぼう", strokes = 1, seq = 2),
            ),
        )
        assertEquals(listOf("1 stroke", "2 strokes", "3 strokes"), grouped.map { it.label })
        assertEquals(listOf("一", "丨"), grouped[0].radicals.map { it.character })
    }

    @Test
    fun radicalQuizAndFlashcards_supportSingleSelectionAndFullDistractorPool() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)
        catalog.radicalsList = listOf(
            radical(1, "一", "one", "いち", 1),
            radical(2, "人", "person", "ひと", 2),
            radical(3, "口", "mouth", "くち", 3),
            radical(4, "日", "sun", "ひ", 4),
            radical(5, "木", "tree", "き", 4),
        )

        val quiz = RadicalPracticeController(
            mode = RadicalPracticeMode.QUIZ,
            selectedCodes = setOf(2),
            catalog = catalog,
            store = store,
            clock = clock,
            randomSeed = 7L,
            scope = this,
        )
        advanceUntilIdle()

        val active = quiz.state.value as RadicalPracticeUiState.Active
        assertEquals(1, active.total)
        assertEquals("person", active.card.correctAnswer)
        assertEquals(4, active.card.options.size)

        quiz.selectOption("person")
        quiz.advanceQuiz()
        advanceUntilIdle()
        val quizDone = quiz.state.value as RadicalPracticeUiState.Complete
        assertEquals(1, quizDone.correctCount)
        assertEquals(SessionMode.QUIZ, store._sessions.value.first().mode)

        val flashcards = RadicalPracticeController(
            mode = RadicalPracticeMode.FLASHCARDS,
            selectedCodes = setOf(1, 3),
            catalog = catalog,
            store = store,
            clock = clock,
            randomSeed = 1L,
            scope = this,
        )
        advanceUntilIdle()
        val card = flashcards.state.value as RadicalPracticeUiState.Active
        assertEquals(2, card.total)
        assertFalse(card.card.revealed)
        flashcards.revealFlashcard()
        assertTrue((flashcards.state.value as RadicalPracticeUiState.Active).card.revealed)
    }
}
