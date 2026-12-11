package com.kanjiforge.app.domain

import kotlin.math.hypot

data class StrokePoint(val x: Float, val y: Float)

enum class StrokeMatchFeedback {
    MATCHED,
    WRONG_DIRECTION,
    MISMATCH,
}

data class StrokeMatchResult(
    val feedback: StrokeMatchFeedback,
    val score: Float,
)

/**
 * Parses SVG path strings (such as KanjiVG stroke data) into normalized [0..1] polyline points.
 */
object SvgPathSampler {
    fun samplePath(
        pathData: String,
        viewBox: String = "0 0 109 109",
        sampleCount: Int = 24,
    ): List<StrokePoint> {
        val rawPoints = parseToRawPoints(pathData)
        if (rawPoints.isEmpty()) return emptyList()
        val bounds = parseViewBox(viewBox)
        val minX = bounds[0]
        val minY = bounds[1]
        val width = bounds[2]
        val height = bounds[3]
        val normalized = rawPoints.map { pt ->
            StrokePoint(
                x = ((pt.x - minX) / width).coerceIn(0f, 1f),
                y = ((pt.y - minY) / height).coerceIn(0f, 1f),
            )
        }
        return StrokeMatcher.resample(normalized, sampleCount.coerceAtLeast(2))
    }

    private fun parseViewBox(viewBox: String): FloatArray {
        val nums = viewBox.trim().split(Regex("[,\\s]+")).mapNotNull(String::toFloatOrNull)
        return if (nums.size == 4 && nums[2] > 0f && nums[3] > 0f) {
            floatArrayOf(nums[0], nums[1], nums[2], nums[3])
        } else {
            floatArrayOf(0f, 0f, 109f, 109f)
        }
    }

    private fun parseToRawPoints(pathData: String): List<StrokePoint> {
        val tokens = tokenize(pathData)
        if (tokens.isEmpty()) return emptyList()

        val points = mutableListOf<StrokePoint>()
        var idx = 0
        var cmd = ' '
        var curX = 0f
        var curY = 0f
        var startX = 0f
        var startY = 0f
        var lastCubicCtrlX = 0f
        var lastCubicCtrlY = 0f
        var lastQuadCtrlX = 0f
        var lastQuadCtrlY = 0f
        var prevCmd = ' '

        fun hasNumber(): Boolean = idx < tokens.size && tokens[idx].toFloatOrNull() != null
        fun nextFloat(): Float = tokens[idx++].toFloat()

        while (idx < tokens.size) {
            val token = tokens[idx]
            if (token.length == 1 && token[0].isLetter()) {
                cmd = token[0]
                idx++
            } else if (cmd == ' ') {
                break
            }

            when (cmd) {
                'M', 'm' -> {
                    var first = true
                    while (hasNumber()) {
                        val x = nextFloat()
                        if (!hasNumber()) break
                        val y = nextFloat()
                        if (cmd == 'm') {
                            curX += x
                            curY += y
                        } else {
                            curX = x
                            curY = y
                        }
                        if (first) {
                            startX = curX
                            startY = curY
                            first = false
                        }
                        points += StrokePoint(curX, curY)
                        prevCmd = cmd
                        cmd = if (cmd == 'm') 'l' else 'L'
                    }
                }
                'L', 'l' -> {
                    while (hasNumber()) {
                        val x = nextFloat()
                        if (!hasNumber()) break
                        val y = nextFloat()
                        if (cmd == 'l') {
                            curX += x
                            curY += y
                        } else {
                            curX = x
                            curY = y
                        }
                        points += StrokePoint(curX, curY)
                        prevCmd = cmd
                    }
                }
                'H', 'h' -> {
                    while (hasNumber()) {
                        val x = nextFloat()
                        curX = if (cmd == 'h') curX + x else x
                        points += StrokePoint(curX, curY)
                        prevCmd = cmd
                    }
                }
                'V', 'v' -> {
                    while (hasNumber()) {
                        val y = nextFloat()
                        curY = if (cmd == 'v') curY + y else y
                        points += StrokePoint(curX, curY)
                        prevCmd = cmd
                    }
                }
                'C', 'c' -> {
                    while (hasNumber()) {
                        val x1 = nextFloat()
                        val y1 = if (hasNumber()) nextFloat() else break
                        val x2 = if (hasNumber()) nextFloat() else break
                        val y2 = if (hasNumber()) nextFloat() else break
                        val x = if (hasNumber()) nextFloat() else break
                        val y = if (hasNumber()) nextFloat() else break
                        val rel = cmd == 'c'
                        val ax1 = if (rel) curX + x1 else x1
                        val ay1 = if (rel) curY + y1 else y1
                        val ax2 = if (rel) curX + x2 else x2
                        val ay2 = if (rel) curY + y2 else y2
                        val ax = if (rel) curX + x else x
                        val ay = if (rel) curY + y else y
                        sampleCubic(curX, curY, ax1, ay1, ax2, ay2, ax, ay, points)
                        lastCubicCtrlX = ax2
                        lastCubicCtrlY = ay2
                        curX = ax
                        curY = ay
                        prevCmd = cmd
                    }
                }
                'S', 's' -> {
                    while (hasNumber()) {
                        val x2 = nextFloat()
                        val y2 = if (hasNumber()) nextFloat() else break
                        val x = if (hasNumber()) nextFloat() else break
                        val y = if (hasNumber()) nextFloat() else break
                        val rel = cmd == 's'
                        val hasPrevCubic = prevCmd in charArrayOf('C', 'c', 'S', 's')
                        val ax1 = if (hasPrevCubic) 2f * curX - lastCubicCtrlX else curX
                        val ay1 = if (hasPrevCubic) 2f * curY - lastCubicCtrlY else curY
                        val ax2 = if (rel) curX + x2 else x2
                        val ay2 = if (rel) curY + y2 else y2
                        val ax = if (rel) curX + x else x
                        val ay = if (rel) curY + y else y
                        sampleCubic(curX, curY, ax1, ay1, ax2, ay2, ax, ay, points)
                        lastCubicCtrlX = ax2
                        lastCubicCtrlY = ay2
                        curX = ax
                        curY = ay
                        prevCmd = cmd
                    }
                }
                'Q', 'q' -> {
                    while (hasNumber()) {
                        val x1 = nextFloat()
                        val y1 = if (hasNumber()) nextFloat() else break
                        val x = if (hasNumber()) nextFloat() else break
                        val y = if (hasNumber()) nextFloat() else break
                        val rel = cmd == 'q'
                        val ax1 = if (rel) curX + x1 else x1
                        val ay1 = if (rel) curY + y1 else y1
                        val ax = if (rel) curX + x else x
                        val ay = if (rel) curY + y else y
                        sampleQuadratic(curX, curY, ax1, ay1, ax, ay, points)
                        lastQuadCtrlX = ax1
                        lastQuadCtrlY = ay1
                        curX = ax
                        curY = ay
                        prevCmd = cmd
                    }
                }
                'T', 't' -> {
                    while (hasNumber()) {
                        val x = nextFloat()
                        val y = if (hasNumber()) nextFloat() else break
                        val rel = cmd == 't'
                        val hasPrevQuad = prevCmd in charArrayOf('Q', 'q', 'T', 't')
                        val ax1 = if (hasPrevQuad) 2f * curX - lastQuadCtrlX else curX
                        val ay1 = if (hasPrevQuad) 2f * curY - lastQuadCtrlY else curY
                        val ax = if (rel) curX + x else x
                        val ay = if (rel) curY + y else y
                        sampleQuadratic(curX, curY, ax1, ay1, ax, ay, points)
                        lastQuadCtrlX = ax1
                        lastQuadCtrlY = ay1
                        curX = ax
                        curY = ay
                        prevCmd = cmd
                    }
                }
                'Z', 'z' -> {
                    curX = startX
                    curY = startY
                    points += StrokePoint(curX, curY)
                    prevCmd = cmd
                    cmd = ' '
                }
                else -> idx++
            }
        }
        return points
    }

    private fun sampleCubic(
        x0: Float, y0: Float,
        x1: Float, y1: Float,
        x2: Float, y2: Float,
        x3: Float, y3: Float,
        out: MutableList<StrokePoint>,
    ) {
        val steps = 10
        for (i in 1..steps) {
            val t = i / steps.toFloat()
            val mt = 1f - t
            val x = mt * mt * mt * x0 + 3f * mt * mt * t * x1 + 3f * mt * t * t * x2 + t * t * t * x3
            val y = mt * mt * mt * y0 + 3f * mt * mt * t * y1 + 3f * mt * t * t * y2 + t * t * t * y3
            out += StrokePoint(x, y)
        }
    }

    private fun sampleQuadratic(
        x0: Float, y0: Float,
        x1: Float, y1: Float,
        x2: Float, y2: Float,
        out: MutableList<StrokePoint>,
    ) {
        val steps = 8
        for (i in 1..steps) {
            val t = i / steps.toFloat()
            val mt = 1f - t
            val x = mt * mt * x0 + 2f * mt * t * x1 + t * t * x2
            val y = mt * mt * y0 + 2f * mt * t * y1 + t * t * y2
            out += StrokePoint(x, y)
        }
    }

    private fun tokenize(pathData: String): List<String> {
        val tokens = mutableListOf<String>()
        var i = 0
        while (i < pathData.length) {
            val ch = pathData[i]
            when {
                ch.isWhitespace() || ch == ',' -> i++
                ch.isLetter() -> {
                    tokens += ch.toString()
                    i++
                }
                ch == '-' || ch == '+' || ch == '.' || ch.isDigit() -> {
                    val start = i
                    if (ch == '-' || ch == '+') i++
                    var seenDot = (pathData.getOrNull(start) == '.')
                    while (i < pathData.length) {
                        val c = pathData[i]
                        if (c.isDigit()) {
                            i++
                        } else if (c == '.' && !seenDot) {
                            seenDot = true
                            i++
                        } else if ((c == 'e' || c == 'E') && i + 1 < pathData.length) {
                            i++
                            if (pathData[i] == '+' || pathData[i] == '-') i++
                        } else {
                            break
                        }
                    }
                    tokens += pathData.substring(start, i)
                }
                else -> i++
            }
        }
        return tokens
    }
}

/**
 * Pure-Kotlin geometric stroke comparator for offline guided kanji & kana writing practice.
 */
object StrokeMatcher {
    private const val DEFAULT_SAMPLES = 24
    private const val MAX_MEAN_DISTANCE = 0.24f
    private const val MAX_ENDPOINT_DISTANCE = 0.30f
    private const val MIN_DIRECTION_LENGTH = 0.08f

    fun resample(points: List<StrokePoint>, count: Int = DEFAULT_SAMPLES): List<StrokePoint> {
        if (points.isEmpty()) return emptyList()
        if (points.size == 1 || count <= 1) return List(count.coerceAtLeast(1)) { points.first() }

        val lengths = FloatArray(points.size)
        var totalLength = 0f
        for (i in 1 until points.size) {
            totalLength += distance(points[i - 1], points[i])
            lengths[i] = totalLength
        }
        if (totalLength < 1e-5f) {
            return List(count) { points.first() }
        }

        val result = ArrayList<StrokePoint>(count)
        result += points.first()
        var seg = 1
        for (k in 1 until count - 1) {
            val target = (k.toFloat() / (count - 1)) * totalLength
            while (seg < points.lastIndex && lengths[seg] < target) {
                seg++
            }
            val prevLen = lengths[seg - 1]
            val segLen = (lengths[seg] - prevLen).coerceAtLeast(1e-6f)
            val t = ((target - prevLen) / segLen).coerceIn(0f, 1f)
            val a = points[seg - 1]
            val b = points[seg]
            result += StrokePoint(
                x = a.x + (b.x - a.x) * t,
                y = a.y + (b.y - a.y) * t,
            )
        }
        result += points.last()
        return result
    }

    fun pathLength(points: List<StrokePoint>): Float {
        if (points.size < 2) return 0f
        var sum = 0f
        for (i in 1 until points.size) {
            sum += distance(points[i - 1], points[i])
        }
        return sum
    }

    fun evaluateStroke(
        drawn: List<StrokePoint>,
        expected: List<StrokePoint>,
    ): StrokeMatchResult {
        if (drawn.isEmpty() || expected.isEmpty()) {
            return StrokeMatchResult(StrokeMatchFeedback.MISMATCH, 0f)
        }
        val expectedLength = pathLength(expected)
        val drawnSampled = resample(drawn, DEFAULT_SAMPLES)
        val expectedSampled = resample(expected, DEFAULT_SAMPLES)

        val forwardMean = meanDistance(drawnSampled, expectedSampled)
        val startDist = distance(drawnSampled.first(), expectedSampled.first())
        val endDist = distance(drawnSampled.last(), expectedSampled.last())

        val score = (1f - (forwardMean / 0.35f)).coerceIn(0f, 1f)

        if (expectedLength < MIN_DIRECTION_LENGTH) {
            val dotDist = distance(drawnSampled.first(), expectedSampled.first())
            val matched = dotDist <= MAX_ENDPOINT_DISTANCE && forwardMean <= MAX_MEAN_DISTANCE
            return StrokeMatchResult(
                feedback = if (matched) StrokeMatchFeedback.MATCHED else StrokeMatchFeedback.MISMATCH,
                score = score,
            )
        }

        if (forwardMean <= MAX_MEAN_DISTANCE && startDist <= MAX_ENDPOINT_DISTANCE && endDist <= MAX_ENDPOINT_DISTANCE) {
            return StrokeMatchResult(StrokeMatchFeedback.MATCHED, score)
        }

        val reversedExpected = expectedSampled.asReversed()
        val reverseMean = meanDistance(drawnSampled, reversedExpected)
        val reverseStart = distance(drawnSampled.first(), reversedExpected.first())
        val reverseEnd = distance(drawnSampled.last(), reversedExpected.last())
        if (reverseMean + 0.03f < forwardMean &&
            reverseStart < startDist &&
            reverseMean <= MAX_MEAN_DISTANCE &&
            reverseStart <= MAX_ENDPOINT_DISTANCE &&
            reverseEnd <= MAX_ENDPOINT_DISTANCE
        ) {
            return StrokeMatchResult(StrokeMatchFeedback.WRONG_DIRECTION, score)
        }

        return StrokeMatchResult(StrokeMatchFeedback.MISMATCH, score)
    }

    fun suggestRating(totalStrokes: Int, mistakes: Int, hintsUsed: Int): Rating {
        if (totalStrokes <= 0) return Rating.GOOD
        return when {
            mistakes == 0 && hintsUsed == 0 -> Rating.EASY
            mistakes <= 1 && hintsUsed <= 1 -> Rating.GOOD
            mistakes <= maxOf(2, totalStrokes / 2) -> Rating.HARD
            else -> Rating.AGAIN
        }
    }

    private fun meanDistance(a: List<StrokePoint>, b: List<StrokePoint>): Float {
        val count = minOf(a.size, b.size)
        if (count == 0) return Float.MAX_VALUE
        var sum = 0f
        for (i in 0 until count) {
            sum += distance(a[i], b[i])
        }
        return sum / count
    }

    private fun distance(a: StrokePoint, b: StrokePoint): Float =
        hypot(a.x - b.x, a.y - b.y)
}
