package com.kanjiforge.app.domain

import com.kanjiforge.app.data.reference.model.KanjiDetail
import com.kanjiforge.app.data.reference.model.KanjiSummary
import com.kanjiforge.app.data.reference.model.OutlierSummary
import com.kanjiforge.app.data.reference.model.RadicalLink
import com.kanjiforge.app.data.reference.model.WordSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MnemonicStoryEngineTest {

    private fun kanji(
        char: String,
        meaning: String,
        radicals: List<RadicalLink> = emptyList(),
        on: List<String> = emptyList(),
        strokes: Int = 5,
    ): KanjiDetail = KanjiDetail(
        summary = KanjiSummary(char.codePointAt(0), char, meaning, strokes, 5, 1, 1),
        translation = meaning,
        on = on,
        kun = emptyList(),
        nanori = emptyList(),
        romanizedReading = "",
        strokePaths = emptyList(),
        radicals = radicals,
        decomposition = "",
        classicalRadical = radicals.firstOrNull()?.code,
        notes = "",
        words = listOf(WordSummary(1L, listOf("${char}語"), listOf("ご"), listOf("go"), listOf(meaning), listOf("n"), 5, true, "", "")),
        sentences = emptyList(),
        names = emptyList(),
    )

    @Test
    fun personalNoteOverridesCuratedStory() {
        val rest = kanji(
            "休",
            "rest",
            radicals = listOf(RadicalLink(1, "亻", "person", 1), RadicalLink(2, "木", "tree", 1)),
            on = listOf("キュウ"),
        )
        val curated = MnemonicStoryEngine.buildMemoryHook(rest)
        assertFalse(curated.isPersonalNote)
        assertTrue(curated.story.contains("tree", ignoreCase = true))
        assertNotNull(curated.phoneticCue)

        val custom = MnemonicStoryEngine.buildMemoryHook(rest, userNote = "My custom nap under a cherry tree")
        assertTrue(custom.isPersonalNote)
        assertEquals("My custom nap under a cherry tree", custom.story)
    }

    @Test
    fun synthesizesStoryFromRadicalsAndOutlierWhenUncurated() {
        val rare = kanji(
            "森",
            "forest",
            radicals = listOf(RadicalLink(2, "木", "tree", 3)),
        )
        val outlier = listOf(OutlierSummary(1L, "森", "Three trees gathered into a dense woodland.", true, ""))
        val hook = MnemonicStoryEngine.buildMemoryHook(kanji("謎", "riddle", listOf(RadicalLink(10, "言", "word", 1), RadicalLink(11, "迷", "lost", 1))), outlierEntries = outlier)
        assertTrue(hook.story.contains("Three trees"))

        val dynamic = MnemonicStoryEngine.buildMemoryHook(
            kanji("謎", "riddle", listOf(RadicalLink(10, "言", "word", 1), RadicalLink(11, "迷", "lost", 1))),
        )
        assertTrue(dynamic.story.contains("riddle"))
        assertEquals(2, dynamic.pieces.size)
        assertNotNull(rare.summary.character)
    }

    @Test
    fun twinContrastHighlightsUniqueRadicals() {
        val wait = kanji("待", "wait", listOf(RadicalLink(1, "彳", "step", 1), RadicalLink(2, "寺", "temple", 1)))
        val hold = kanji("持", "hold", listOf(RadicalLink(3, "扌", "hand", 1), RadicalLink(2, "寺", "temple", 1)))
        val contrast = MnemonicStoryEngine.buildTwinContrast(wait, hold)
        assertTrue(contrast.contains("扌"))
        assertTrue(contrast.contains("彳"))
        assertTrue(contrast.contains("持"))
        assertTrue(contrast.contains("待"))
    }
}
