package com.kanjiforge.app.domain

import com.kanjiforge.app.FakeReferenceCatalog
import com.kanjiforge.app.data.reference.model.KanjiDetail
import com.kanjiforge.app.data.reference.model.KanjiSummary
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class TextAnalyzerTest {

    @Test
    fun classifiesExtractedKanjiByReviewStatusAndSuspendedFlag() = runTest {
        val catalog = FakeReferenceCatalog()
        fun kanji(code: Int, ch: String, meaning: String) = KanjiDetail(
            summary = KanjiSummary(code, ch, meaning, 4, 5, 1, 1),
            translation = "", on = emptyList(), kun = emptyList(), nanori = emptyList(),
            romanizedReading = "", strokePaths = emptyList(), radicals = emptyList(),
            decomposition = "", classicalRadical = null, notes = "",
            words = emptyList(), sentences = emptyList(), names = emptyList(),
        )
        catalog.addKanji(kanji(26085, "日", "day"))
        catalog.addKanji(kanji(26412, "本", "book"))
        catalog.addKanji(kanji(27700, "水", "water"))
        catalog.addKanji(kanji(28779, "火", "fire"))

        val now = 1_700_000_000_000L
        val reviews = listOf(
            ReviewRecord(ReviewType.KANJI, "日", 1, 1.0, dueAt = now - 10_000L, lastReviewedAt = now - 86_400_000L, firstReviewedAt = now - 86_400_000L, lastRating = Rating.GOOD),
            ReviewRecord(ReviewType.KANJI, "本", 4, 30.0, dueAt = now + 864_000_000L, lastReviewedAt = now - 10_000L, firstReviewedAt = now - 2_000_000_000L, lastRating = Rating.EASY),
        )
        val states = listOf(CardState(ReviewType.KANJI, "火", suspended = true, updatedAt = now))
        val favorites = listOf(FavoriteRecord(ReviewType.KANJI, "日", now))

        val result = TextAnalyzer.analyze(
            text = "日本水火日",
            catalog = catalog,
            reviews = reviews,
            favorites = favorites,
            cardStates = states,
            now = now,
        )

        assertEquals(5, result.totalKanjiOccurrences)
        assertEquals(4, result.uniqueCatalogCount)
        val byChar = result.entries.associateBy { it.summary.character }
        assertEquals(2, byChar["日"]?.occurrences)
        assertEquals(AnalyzedKanjiStatus.DUE, byChar["日"]?.status)
        assertEquals(true, byChar["日"]?.isFavorite)
        assertEquals(AnalyzedKanjiStatus.MATURE, byChar["本"]?.status)
        assertEquals(AnalyzedKanjiStatus.UNSTUDIED, byChar["水"]?.status)
        assertEquals(AnalyzedKanjiStatus.SUSPENDED, byChar["火"]?.status)
    }
}
