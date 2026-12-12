package com.kanjiforge.app.domain

import com.kanjiforge.app.FakeReferenceCatalog
import com.kanjiforge.app.FakeStudyStore
import com.kanjiforge.app.MutableClock
import com.kanjiforge.app.data.reference.model.WordFilter
import com.kanjiforge.app.data.reference.model.WordSummary
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WordSearchFiltersTest {

    private fun word(
        id: Long,
        form: String,
        reading: String,
        romaji: String,
        gloss: String,
        tags: List<String>,
        jlpt: Int? = 5,
        common: Boolean = true,
    ) = WordSummary(
        id = id,
        forms = listOf(form),
        readings = listOf(reading),
        romaji = listOf(romaji),
        glosses = listOf(gloss),
        tags = tags,
        jlpt = jlpt,
        common = common,
        translation = gloss,
        notes = "",
    )

    @Test
    fun parserExtractsTagCommandsJlptCommonFavoritesExactQuotesAndKanjiCount() {
        val parsed = WordSearchQueryParser.parse("""-comp -med n4 -c -f -c3 2 "bus" hello""")
        assertEquals("bus hello", parsed.text)
        assertEquals(4, parsed.effectiveFilter.jlpt)
        assertTrue(parsed.effectiveFilter.commonOnly)
        assertTrue(parsed.effectiveFilter.savedOnly)
        assertTrue(parsed.effectiveFilter.exactMeaningOnly)
        assertEquals(setOf("comp", "med", "c3", "k2"), parsed.effectiveFilter.tags)
    }

    @Test
    fun replaceGroupTagsPreservesUserTextAndOtherGroupTags() {
        val initial = "bus n5 -c -med -n"
        val updatedField = WordSearchQueryParser.replaceGroupTagsInQuery(
            rawQuery = initial,
            groupCodes = WordSearchTags.codesFor(WordTagGroup.FIELD),
            selectedCodes = setOf("comp", "math"),
        )
        val parsed = WordSearchQueryParser.parse(updatedField)
        assertEquals("bus", parsed.text)
        assertEquals(5, parsed.effectiveFilter.jlpt)
        assertTrue(parsed.effectiveFilter.commonOnly)
        assertEquals(setOf("comp", "math", "n"), parsed.effectiveFilter.tags)
        assertFalse("med" in parsed.effectiveFilter.tags)
    }

    @Test
    fun studyCatalogSearchWordsPageFiltersByTagAndFavoritesAndCountsTags() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val ref = FakeReferenceCatalog()
        ref.wordsById[1L] = word(1L, "レコード", "れこーど", "rekoodo", "record (data structure)", listOf("n", "comp"), jlpt = 5, common = true)
        ref.wordsById[2L] = word(2L, "病院", "びょういん", "byouin", "hospital", listOf("n", "med"), jlpt = 5, common = true)
        ref.wordsById[3L] = word(3L, "計算機", "けいさんき", "keisanki", "calculator", listOf("n", "comp", "math"), jlpt = 2, common = false)

        val store = FakeStudyStore(clock)
        store.toggleFavorite(ReviewType.WORD, "3", saved = true)
        val studyCatalog = StudyCatalog(reference = ref, store = store, clock = clock, tickIntervalMs = 0L)

        val compPage = studyCatalog.searchWordsPage("-comp", WordFilter(), offset = 0, limit = 50)
        assertEquals(listOf(1L, 3L), compPage.items.map { it.id })

        val favCompPage = studyCatalog.searchWordsPage("-comp -f", WordFilter(), offset = 0, limit = 50)
        assertEquals(listOf(3L), favCompPage.items.map { it.id })
        assertEquals(1, studyCatalog.countWordsMatching("-comp -f", WordFilter()))

        val counts = ref.countWordTags()
        assertEquals(2, counts["comp"])
        assertEquals(1, counts["med"])
        assertEquals(1, counts["math"])
        assertEquals(3, counts["n"])

        assertEquals("Computing · N5", WordSearchQueryParser.suggestDeckName("-comp n5", WordSearchQueryParser.parse("-comp n5").effectiveFilter))
        assertEquals("Selected words", WordSearchQueryParser.suggestDeckName("", WordFilter()))

        val setId = studyCatalog.createCollectionWithWords("Computing N5", listOf(1L, 3L, 1L))
        val items = store.getSetItems(setId)
        assertEquals(listOf("1", "3"), items.map { it.itemId })
    }
}
