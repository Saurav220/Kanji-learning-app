package com.kanjiforge.app.domain

import com.kanjiforge.app.data.reference.model.KanjiSummary
import kotlin.math.abs

data class KanjiStrokeCandidate(
    val summary: KanjiSummary,
    val strokePaths: List<String>,
)

data class HandwritingMatch(
    val summary: KanjiSummary,
    /** Lower score indicates a closer match (0f = ideal). */
    val score: Float,
)

/**
 * Offline kanji handwriting matcher using [SvgPathSampler] and [StrokeMatcher].
 */
object HandwritingRecognizer {
    private const val STROKE_COUNT_PENALTY = 0.18f
    private const val SAMPLE_COUNT = 24

    fun recognize(
        drawnStrokes: List<List<StrokePoint>>,
        candidates: List<KanjiStrokeCandidate>,
        limit: Int = 12,
    ): List<HandwritingMatch> {
        val nonEmptyDrawn = drawnStrokes.filter { it.isNotEmpty() }
        if (nonEmptyDrawn.isEmpty() || candidates.isEmpty() || limit <= 0) return emptyList()

        val sampledDrawn = nonEmptyDrawn.map { StrokeMatcher.resample(it, SAMPLE_COUNT) }
        val drawnCount = sampledDrawn.size

        return candidates.mapNotNull { candidate ->
            val templatePaths = candidate.strokePaths
            if (templatePaths.isEmpty()) return@mapNotNull null

            val sampledTemplates = templatePaths.mapNotNull { path ->
                SvgPathSampler.samplePath(path, sampleCount = SAMPLE_COUNT).takeIf { it.isNotEmpty() }
            }
            if (sampledTemplates.isEmpty()) return@mapNotNull null

            val compared = minOf(drawnCount, sampledTemplates.size)
            var distanceSum = 0f
            for (i in 0 until compared) {
                val result = StrokeMatcher.evaluateStroke(sampledDrawn[i], sampledTemplates[i])
                val penalty = when (result.feedback) {
                    StrokeMatchFeedback.MATCHED -> 0f
                    StrokeMatchFeedback.WRONG_DIRECTION -> 0.12f
                    StrokeMatchFeedback.MISMATCH -> 0.25f
                }
                distanceSum += (1f - result.score) + penalty
            }
            val meanDistance = distanceSum / compared.toFloat()
            val countDiff = abs(drawnCount - sampledTemplates.size)
            val frequencyBonus = when (candidate.summary.jlpt) {
                5 -> -0.025f
                4 -> -0.020f
                3 -> -0.015f
                2 -> -0.010f
                1 -> -0.005f
                else -> 0f
            }
            val totalScore = (meanDistance + countDiff * STROKE_COUNT_PENALTY + frequencyBonus).coerceAtLeast(0f)
            HandwritingMatch(summary = candidate.summary, score = totalScore)
        }
            .sortedWith(
                compareBy<HandwritingMatch> { it.score }
                    .thenByDescending { it.summary.jlpt ?: 0 }
                    .thenBy { it.summary.sequence ?: Int.MAX_VALUE }
                    .thenBy { it.summary.code },
            )
            .take(limit)
    }
}
