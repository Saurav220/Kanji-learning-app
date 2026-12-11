package com.kanjiforge.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RomajiConverterTest {

    @Test
    fun convertsStandardAndPalatalizedRomajiToHiragana() {
        assertEquals("みず", RomajiConverter.toHiragana("mizu"))
        assertEquals("がっこう", RomajiConverter.toHiragana("gakkou"))
        assertEquals("しんぶん", RomajiConverter.toHiragana("shinbun"))
        assertEquals("ちゃわん", RomajiConverter.toHiragana("chawan"))
        assertEquals("みず", RomajiConverter.toHiragana("ミズ"))
    }

    @Test
    fun convertsKatakanaAndDetectsAsciiRomaji() {
        assertEquals("ミズ", RomajiConverter.toKatakana("mizu"))
        assertTrue(RomajiConverter.isAsciiRomaji("kokoro"))
        assertFalse(RomajiConverter.isAsciiRomaji("心"))
    }

    @Test
    fun matchesReadingsIgnoringOkuriganaDotsAndCase() {
        val valid = listOf("シン", "こころ", "み.ず")
        assertTrue(RomajiConverter.matchesReading("kokoro", valid))
        assertTrue(RomajiConverter.matchesReading("shin", valid))
        assertTrue(RomajiConverter.matchesReading("mizu", valid))
        assertTrue(RomajiConverter.matchesReading("ココロ", valid))
        assertFalse(RomajiConverter.matchesReading("yama", valid))
    }

    @Test
    fun matchesMeaningsAcrossCommaGlossesAndParentheses() {
        val glosses = listOf("water", "to flow (of liquid); stream")
        assertTrue(RomajiConverter.matchesMeaning("water", glosses))
        assertTrue(RomajiConverter.matchesMeaning("WATER", glosses))
        assertTrue(RomajiConverter.matchesMeaning("flow", glosses))
        assertTrue(RomajiConverter.matchesMeaning("stream", glosses))
        assertFalse(RomajiConverter.matchesMeaning("fire", glosses))
    }

    @Test
    fun convertsKanaReadingsToRomajiHandlingDigraphsGeminationLongVowelsAndMarkers() {
        assertEquals("nichi", RomajiConverter.kanaToRomaji("ニチ"))
        assertEquals("jitsu", RomajiConverter.kanaToRomaji("ジツ"))
        assertEquals("hi", RomajiConverter.kanaToRomaji("ひ"))
        assertEquals("ka", RomajiConverter.kanaToRomaji("-か"))
        assertEquals("kitte", RomajiConverter.kanaToRomaji("きっ.て"))
        assertEquals("chuu", RomajiConverter.kanaToRomaji("チュウ"))
        assertEquals("kaa", RomajiConverter.kanaToRomaji("カー"))
    }
}
