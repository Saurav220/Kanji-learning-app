package com.kanjiforge.app.domain

import com.kanjiforge.app.data.reference.model.KanjiSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HandwritingRecognizerTest {

    @Test
    fun ranksExactStrokeMatchFirstAboveMismatches() {
        val ichi = KanjiStrokeCandidate(
            summary = KanjiSummary(19968, "一", "one", strokeCount = 1, jlpt = 5, grade = 1, sequence = 1),
            strokePaths = listOf("M15,54 L94,54"),
        )
        val vertical = KanjiStrokeCandidate(
            summary = KanjiSummary(20008, "丨", "line", strokeCount = 1, jlpt = null, grade = null, sequence = 200),
            strokePaths = listOf("M54,15 L54,94"),
        )
        val cross = KanjiStrokeCandidate(
            summary = KanjiSummary(21313, "十", "ten", strokeCount = 2, jlpt = 5, grade = 1, sequence = 2),
            strokePaths = listOf("M15,54 L94,54", "M54,15 L54,94"),
        )

        val horizontalStroke = listOf(
            listOf(StrokePoint(0.14f, 0.50f), StrokePoint(0.50f, 0.50f), StrokePoint(0.86f, 0.50f)),
        )
        val ranked = HandwritingRecognizer.recognize(horizontalStroke, listOf(vertical, cross, ichi))
        assertTrue(ranked.isNotEmpty())
        assertEquals("一", ranked.first().summary.character)
    }

    @Test
    fun emptyDrawingReturnsNoMatches() {
        val ichi = KanjiStrokeCandidate(
            summary = KanjiSummary(19968, "一", "one", strokeCount = 1, jlpt = 5, grade = 1, sequence = 1),
            strokePaths = listOf("M15,54 L94,54"),
        )
        assertTrue(HandwritingRecognizer.recognize(emptyList(), listOf(ichi)).isEmpty())
    }
}
