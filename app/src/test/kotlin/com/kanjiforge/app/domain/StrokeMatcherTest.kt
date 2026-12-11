package com.kanjiforge.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StrokeMatcherTest {

    @Test
    fun svgPathSampler_parsesLineAndCurveCommandsIntoNormalizedPoints() {
        val linePoints = SvgPathSampler.samplePath("M 10 54.5 L 99 54.5", sampleCount = 16)
        assertEquals(16, linePoints.size)
        assertEquals(10f / 109f, linePoints.first().x, 0.01f)
        assertEquals(0.5f, linePoints.first().y, 0.01f)
        assertEquals(99f / 109f, linePoints.last().x, 0.01f)

        val curvePoints = SvgPathSampler.samplePath("M 20 20 C 30 50, 70 50, 80 80", sampleCount = 24)
        assertEquals(24, curvePoints.size)
        assertTrue(curvePoints.last().x > curvePoints.first().x)
        assertTrue(curvePoints.last().y > curvePoints.first().y)

        val relativeHV = SvgPathSampler.samplePath("M 20 20 h 50 v 40 z", sampleCount = 12)
        assertEquals(12, relativeHV.size)
    }

    @Test
    fun evaluateStroke_distinguishesMatchWrongDirectionAndMismatch() {
        val expected = SvgPathSampler.samplePath("M 15 54.5 L 94 54.5")

        // Exact forward stroke with slight finger wobble -> MATCHED
        val goodDrawn = listOf(
            StrokePoint(0.16f, 0.51f),
            StrokePoint(0.45f, 0.49f),
            StrokePoint(0.84f, 0.50f),
        )
        val matchResult = StrokeMatcher.evaluateStroke(goodDrawn, expected)
        assertEquals(StrokeMatchFeedback.MATCHED, matchResult.feedback)
        assertTrue(matchResult.score > 0.6f)

        // Drawn right-to-left instead of left-to-right -> WRONG_DIRECTION
        val reverseDrawn = listOf(
            StrokePoint(0.85f, 0.50f),
            StrokePoint(0.50f, 0.50f),
            StrokePoint(0.14f, 0.50f),
        )
        val reverseResult = StrokeMatcher.evaluateStroke(reverseDrawn, expected)
        assertEquals(StrokeMatchFeedback.WRONG_DIRECTION, reverseResult.feedback)

        // Completely wrong vertical stroke -> MISMATCH
        val verticalDrawn = listOf(
            StrokePoint(0.50f, 0.10f),
            StrokePoint(0.50f, 0.50f),
            StrokePoint(0.50f, 0.90f),
        )
        val mismatchResult = StrokeMatcher.evaluateStroke(verticalDrawn, expected)
        assertEquals(StrokeMatchFeedback.MISMATCH, mismatchResult.feedback)
    }

    @Test
    fun evaluateStroke_handlesShortDotStrokesWithoutDirectionPenalty() {
        val dotExpected = SvgPathSampler.samplePath("M 52 20 L 56 24")
        val dotDrawn = listOf(StrokePoint(0.50f, 0.21f), StrokePoint(0.51f, 0.22f))
        val res = StrokeMatcher.evaluateStroke(dotDrawn, dotExpected)
        assertEquals(StrokeMatchFeedback.MATCHED, res.feedback)
    }

    @Test
    fun suggestRating_reflectsMistakesAndHints() {
        assertEquals(Rating.EASY, StrokeMatcher.suggestRating(totalStrokes = 5, mistakes = 0, hintsUsed = 0))
        assertEquals(Rating.GOOD, StrokeMatcher.suggestRating(totalStrokes = 5, mistakes = 1, hintsUsed = 1))
        assertEquals(Rating.HARD, StrokeMatcher.suggestRating(totalStrokes = 6, mistakes = 2, hintsUsed = 2))
        assertEquals(Rating.AGAIN, StrokeMatcher.suggestRating(totalStrokes = 4, mistakes = 4, hintsUsed = 4))
    }
}
