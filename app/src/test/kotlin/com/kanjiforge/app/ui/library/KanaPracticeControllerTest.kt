package com.kanjiforge.app.ui.library

import com.kanjiforge.app.FakeReferenceCatalog
import com.kanjiforge.app.FakeStudyStore
import com.kanjiforge.app.MutableClock
import com.kanjiforge.app.data.reference.model.KanaSummary
import com.kanjiforge.app.domain.SessionMode
import com.kanjiforge.app.domain.StudyPreferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class KanaPracticeControllerTest {

    private fun kana(ch: String, reading: String, katakana: Boolean = false, diacritic: Boolean = false, archaic: Boolean = false) =
        KanaSummary(
            character = ch,
            reading = reading,
            example = ch,
            meaning = reading,
            translation = reading,
            origin = "安",
            katakana = katakana,
            archaic = archaic,
            diacritic = diacritic,
            strokeCount = 2,
            strokePaths = listOf("M 20 20 L 80 20", "M 50 15 L 50 85"),
        )

    @Test
    fun kanaQuiz_filtersScriptDakutenArchaicAndRetriesMissed() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)
        store._preferences.value = StudyPreferences(repeatWrongAnswers = true)

        catalog.kanaList = listOf(
            kana("あ", "a"),
            kana("い", "i"),
            kana("う", "u"),
            kana("え", "e"),
            kana("が", "ga", diacritic = true),
            kana("ゐ", "wi", archaic = true),
            kana("ア", "a", katakana = true),
        )

        val controller = KanaPracticeController(
            scriptFilter = KanaScriptFilter.HIRAGANA,
            mode = KanaPracticeMode.QUIZ,
            includeDakuten = false,
            batchSize = 10,
            catalog = catalog,
            store = store,
            clock = clock,
            randomSeed = 9L,
            scope = this,
        )
        advanceUntilIdle()

        val first = controller.state.value as KanaPracticeUiState.Active
        assertEquals(4, first.total)
        assertFalse(first.card.kana.katakana)
        assertFalse(first.card.kana.diacritic)
        assertEquals(4, first.card.options.size)

        // Miss card 0 -> appended once at end
        val wrong = first.card.options.first { it != first.card.correctAnswer }
        controller.selectOption(wrong)
        controller.advanceQuiz()
        advanceUntilIdle()

        val afterFirst = controller.state.value as KanaPracticeUiState.Active
        assertEquals(5, afterFirst.total)

        while (controller.state.value is KanaPracticeUiState.Active) {
            val active = controller.state.value as KanaPracticeUiState.Active
            controller.selectOption(active.card.correctAnswer)
            controller.advanceQuiz()
            advanceUntilIdle()
        }

        val complete = controller.state.value as KanaPracticeUiState.Complete
        assertEquals(5, complete.answeredCount)
        assertEquals(4, complete.correctCount)
        assertEquals(1, store._sessions.value.size)
        assertEquals(SessionMode.QUIZ, store._sessions.value.first().mode)
    }

    @Test
    fun kanaWriting_completesAndPersistsWritingSession() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)
        catalog.kanaList = listOf(
            kana("ア", "a", katakana = true),
            kana("ガ", "ga", katakana = true, diacritic = true),
        )

        val controller = KanaPracticeController(
            scriptFilter = KanaScriptFilter.KATAKANA,
            mode = KanaPracticeMode.WRITING,
            includeDakuten = true,
            batchSize = 10,
            catalog = catalog,
            store = store,
            clock = clock,
            randomSeed = 3L,
            scope = this,
        )
        advanceUntilIdle()

        val active = controller.state.value as KanaPracticeUiState.Active
        assertEquals(2, active.total)
        assertTrue(active.card.kana.katakana)

        controller.completeWritingCard(confident = true)
        advanceUntilIdle()
        controller.completeWritingCard(confident = false)
        advanceUntilIdle()

        val complete = controller.state.value as KanaPracticeUiState.Complete
        assertEquals(2, complete.answeredCount)
        assertEquals(1, complete.correctCount)
        assertEquals(SessionMode.WRITING, store._sessions.value.first().mode)
    }

    @Test
    fun kanaSelectedCharactersQuiz_usesSelectedSubsetAndFullDistractorPoolAndFlashcardsWork() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)
        catalog.kanaList = listOf(
            kana("あ", "a"),
            kana("い", "i"),
            kana("う", "u"),
            kana("え", "e"),
            kana("お", "o"),
            kana("ア", "a", katakana = true),
            kana("ゐ", "wi", archaic = true),
        )

        val quizController = KanaPracticeController(
            scriptFilter = KanaScriptFilter.HIRAGANA,
            mode = KanaPracticeMode.QUIZ,
            includeDakuten = false,
            selectedCharacters = setOf("あ", "い"),
            catalog = catalog,
            store = store,
            clock = clock,
            randomSeed = 11L,
            scope = this,
        )
        advanceUntilIdle()

        val firstQuiz = quizController.state.value as KanaPracticeUiState.Active
        assertEquals(2, firstQuiz.total)
        assertEquals(4, firstQuiz.card.options.size)

        val cardController = KanaPracticeController(
            scriptFilter = KanaScriptFilter.HIRAGANA,
            mode = KanaPracticeMode.FLASHCARDS,
            selectedCharacters = setOf("あ"),
            catalog = catalog,
            store = store,
            clock = clock,
            randomSeed = 5L,
            scope = this,
        )
        advanceUntilIdle()

        val initialFlashcard = cardController.state.value as KanaPracticeUiState.Active
        assertFalse(initialFlashcard.card.revealed)
        assertEquals("ア", initialFlashcard.card.counterpart)

        cardController.revealFlashcard()
        val revealedCard = cardController.state.value as KanaPracticeUiState.Active
        assertTrue(revealedCard.card.revealed)

        cardController.completeFlashcard(confident = true)
        advanceUntilIdle()
        val cardDone = cardController.state.value as KanaPracticeUiState.Complete
        assertEquals(1, cardDone.correctCount)
        assertEquals(SessionMode.CARDS, store._sessions.value.first().mode)

        // Chart builder excludes archaic by default and pairs hiragana + katakana
        val rows = buildKanaChartRows(catalog.kanaList, KanaChartScript.HIRAGANA)
        val flattened = rows.flatten().filterNotNull()
        assertEquals(5, flattened.size)
        assertEquals("ア", flattened.first { it.primary.character == "あ" }.secondary?.character)
    }
}
