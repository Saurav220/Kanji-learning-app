package com.kanjiforge.app.domain

import com.kanjiforge.app.data.reference.model.KanjiDetail
import com.kanjiforge.app.data.reference.model.KanjiSummary
import com.kanjiforge.app.data.reference.model.WordSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CollectionTransferTest {

    @Test
    fun exportsAnkiTsvWithHeaderNotesAndTags() {
        val kanji = listOf(
            KanjiDetail(
                summary = KanjiSummary(26085, "日", "day, sun", 4, 5, 1, 1),
                translation = "", on = listOf("ニチ"), kun = listOf("ひ"), nanori = emptyList(),
                romanizedReading = "nichi", strokePaths = emptyList(), radicals = emptyList(),
                decomposition = "", classicalRadical = null, notes = "Core kanji",
                words = emptyList(), sentences = emptyList(), names = emptyList(),
            ),
        )
        val words = listOf(
            WordSummary(1L, listOf("日本"), listOf("にほん"), listOf("nihon"), listOf("Japan"), emptyList(), 5, true, "Japan", ""),
        )
        val tsv = CollectionTransfer.exportAnkiTsv(
            kanji = kanji,
            words = words,
            notes = mapOf("kanji:日" to "Line 1\nLine 2\tTabbed"),
            deckTag = "JLPT Core",
        )
        val lines = tsv.trimEnd('\n').split('\n')
        assertEquals("Front\tReading\tMeaning\tNotes\tTags", lines[0])
        assertTrue(lines[1].startsWith("日\tニチ · ひ\tday, sun\t"))
        assertTrue(lines[1].contains("Line 1<br>Line 2 Tabbed"))
        assertTrue(lines[1].endsWith("\tJLPT_Core kanji JLPT_N5"))
        assertTrue(lines[2].startsWith("日本\tにほん\tJapan\t"))
        assertTrue(lines[2].endsWith("\tJLPT_Core word JLPT_N5"))
    }

    @Test
    fun extractsDistinctKanjiFromMixedText() {
        val extracted = CollectionTransfer.extractImportKanji("今日は水と火を見ます。今日！")
        assertEquals(listOf("今", "日", "水", "火", "見"), extracted)
    }
}
