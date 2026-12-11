package com.kanjiforge.app.domain

import com.kanjiforge.app.data.reference.model.ComponentKanjiCandidate
import com.kanjiforge.app.data.reference.model.KanjiDetail
import com.kanjiforge.app.data.reference.model.KanjiSummary
import com.kanjiforge.app.data.reference.model.RadicalLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneticFamilyAnalyzerTest {

    @Test
    fun groupsPhoneticFamilyTracksBuildsIntoAndGeneratesMnemonicScaffold() {
        val target = KanjiDetail(
            summary = KanjiSummary(100, "寺", "temple", 6, 4, 2, 100),
            translation = "temple",
            on = listOf("ジ"),
            kun = listOf("てら"),
            nanori = emptyList(),
            romanizedReading = "ji, tera",
            strokePaths = emptyList(),
            radicals = listOf(
                RadicalLink(32, "土", "earth", 1),
                RadicalLink(41, "寸", "inch", 1),
            ),
            decomposition = "⿱土寸",
            classicalRadical = 41,
            notes = "",
            words = emptyList(),
            sentences = emptyList(),
            names = emptyList(),
        )

        val candidates = listOf(
            ComponentKanjiCandidate(
                summary = KanjiSummary(101, "時", "time", 10, 5, 2, 101),
                onReadings = listOf("じ"), // hiragana variant should still match "ジ"
                radicalCodes = setOf(72, 100),
                decomposition = "⿰日寺",
            ),
            ComponentKanjiCandidate(
                summary = KanjiSummary(102, "持", "hold", 9, 4, 3, 102),
                onReadings = listOf("ジ"),
                radicalCodes = setOf(64, 100),
                decomposition = "⿰扌寺",
            ),
            ComponentKanjiCandidate(
                summary = KanjiSummary(103, "待", "wait", 9, 4, 3, 103),
                onReadings = listOf("タイ"),
                radicalCodes = setOf(60, 100),
                decomposition = "⿰彳寺",
            ),
        )

        val reviews = mapOf(
            "時" to ReviewRecord(ReviewType.KANJI, "時", 4, 30.0, 200L, 100L, 10L, Rating.GOOD),
            "持" to ReviewRecord(ReviewType.KANJI, "持", 1, 1.0, 200L, 100L, 10L, Rating.GOOD),
        )

        val analysis = PhoneticFamilyAnalyzer.analyze(
            detail = target,
            candidates = candidates,
            reviewsByChar = reviews,
            suspendedChars = emptySet(),
        )

        assertEquals("ジ", analysis.phoneticGroupReading)
        assertEquals(listOf("時", "持"), analysis.phoneticFamily.map { it.summary.character })
        assertEquals(KanjiMasteryTier.MATURE, analysis.phoneticFamily[0].masteryTier)
        assertEquals(listOf("時", "持", "待"), analysis.buildsInto.map { it.summary.character })
        assertEquals("寺 = 土 (earth) + 寸 (inch) → ", analysis.mnemonicScaffold)
        assertTrue(analysis.buildsInto.any { it.summary.character == "待" })
    }
}
