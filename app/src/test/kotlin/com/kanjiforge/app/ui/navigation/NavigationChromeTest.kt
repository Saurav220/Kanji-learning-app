package com.kanjiforge.app.ui.navigation

import com.kanjiforge.app.data.reference.model.StudySequenceFamily
import com.kanjiforge.app.domain.QuizPrompt
import com.kanjiforge.app.domain.SessionMode
import com.kanjiforge.app.domain.SessionSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationChromeTest {

    @Test
    fun studySessionRouteRoundTripsAllSessionSpecs() {
        val specs = listOf(
            SessionSpec.DailyReview,
            SessionSpec.TroubleKanji,
            SessionSpec.SingleKanji(26085),
            SessionSpec.Collection("set-42"),
            SessionSpec.SequenceSet(StudySequenceFamily.KLC, level = 3, offset = 20, batchSize = 10),
        )
        specs.forEach { spec ->
            val route = StudySessionRoute.from(SessionMode.QUIZ, spec)
            assertEquals(SessionMode.QUIZ, route.mode)
            assertEquals(spec, route.toSpec())
            assertNull(route.quizPrompt)

            val focusedRoute = StudySessionRoute.from(SessionMode.QUIZ, spec, QuizPrompt.READING, cramMode = true)
            assertEquals(QuizPrompt.READING, focusedRoute.quizPrompt)
            assertTrue(focusedRoute.cramMode)
            assertEquals(spec, focusedRoute.toSpec())

            val cardRoute = StudySessionRoute.from(SessionMode.CARDS, spec, QuizPrompt.READING)
            assertNull(cardRoute.quizPrompt)
        }
    }

    @Test
    fun chromeAndDrawerSelectionMapAllRoutesConsistently() {
        val todayChrome = resolveChrome(AppRouteKey.TODAY)
        assertTrue(todayChrome.isTopLevel)
        assertTrue(todayChrome.showSearchFab)
        assertTrue(todayChrome.showSettings)

        val sessionChrome = resolveChrome(AppRouteKey.STUDY_SESSION)
        assertFalse(sessionChrome.isTopLevel)
        assertFalse(sessionChrome.showSettings)
        assertFalse(sessionChrome.showSearchFab)

        assertEquals(AppRouteKey.KANA_LIBRARY, drawerSelectionFor(AppRouteKey.KANA_LIBRARY))
        assertEquals(AppRouteKey.RADICALS_LIBRARY, drawerSelectionFor(AppRouteKey.RADICALS_LIBRARY))
        assertEquals(AppRouteKey.OUTLIER_LIBRARY, drawerSelectionFor(AppRouteKey.OUTLIER_LIBRARY))
        assertEquals(AppRouteKey.TEXT_ANALYZER, drawerSelectionFor(AppRouteKey.TEXT_ANALYZER))
        assertEquals(AppRouteKey.STUDY_SEQUENCES, drawerSelectionFor(AppRouteKey.STUDY_LEVELS))
        assertEquals(AppRouteKey.STUDY_SEQUENCES, drawerSelectionFor(AppRouteKey.STUDY_SETS))
        assertEquals(AppRouteKey.COLLECTIONS, drawerSelectionFor(AppRouteKey.COLLECTION_DETAIL))
    }

    @Test
    fun allRoutesResolveTopBarAndDrawerSelectionCleanly() {
        AppRouteKey.entries.forEach { key ->
            val chrome = resolveChrome(key)
            assertTrue("Expected non-blank title for $key", chrome.title.isNotBlank())
            assertNotNull(drawerSelectionFor(key))
        }
        assertEquals(AppRouteKey.KANJI_LIST, drawerSelectionFor(AppRouteKey.KANJI_DETAIL))
        assertEquals(AppRouteKey.WORD_LIST, drawerSelectionFor(AppRouteKey.WORD_DETAIL))
        assertEquals(AppRouteKey.WORD_LIST, drawerSelectionFor(AppRouteKey.WORD_SETS))
        assertEquals(AppRouteKey.WORD_LIST, drawerSelectionFor(AppRouteKey.WORD_QUIZ))
        assertEquals(AppRouteKey.TODAY, drawerSelectionFor(AppRouteKey.AUDIO_COMMUTE))
        assertEquals(AppRouteKey.TODAY, drawerSelectionFor(AppRouteKey.KANJI_BLITZ))
        assertEquals(AppRouteKey.TODAY, drawerSelectionFor(AppRouteKey.RADICAL_FORGE))
        assertEquals(AppRouteKey.TODAY, drawerSelectionFor(AppRouteKey.TWIN_DUEL))
        assertFalse(resolveChrome(AppRouteKey.KANJI_BLITZ).isTopLevel)
        assertFalse(resolveChrome(AppRouteKey.RADICAL_FORGE).isTopLevel)
        assertFalse(resolveChrome(AppRouteKey.TWIN_DUEL).isTopLevel)
    }
}
