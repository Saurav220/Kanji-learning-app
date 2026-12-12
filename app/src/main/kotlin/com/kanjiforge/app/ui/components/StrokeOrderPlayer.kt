package com.kanjiforge.app.ui.components

import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.graphics.PathParser
import com.kanjiforge.app.ui.theme.KanjiForgeTheme
import kotlinx.coroutines.delay
import kotlin.math.min

val LocalCharacterFontFamily = staticCompositionLocalOf<FontFamily> { FontFamily.Serif }
val LocalStrokeAnimationSpeedMs = staticCompositionLocalOf { 420L }
val LocalAutoplayStrokeAnimations = staticCompositionLocalOf { false }
val LocalAnimateStrokes = staticCompositionLocalOf { true }
val LocalDrawingPadMaxDp = staticCompositionLocalOf { 300 }
val LocalDrawingPadGridLines = staticCompositionLocalOf { 2 }
val LocalShowRomaji = staticCompositionLocalOf { true }
val LocalSimplifyReadings = staticCompositionLocalOf { false }
val LocalSimplifyMeanings = staticCompositionLocalOf { false }
val LocalShowNotesInLists = staticCompositionLocalOf { true }
val LocalLargeExampleText = staticCompositionLocalOf { false }
val LocalLeftHanded = staticCompositionLocalOf { false }

data class StrokePlaybackState(
    val totalStrokes: Int,
    val visibleCount: Int = 0,
    val isPlaying: Boolean = false,
    val showGuide: Boolean = true,
) {
    fun togglePlay(): StrokePlaybackState {
        if (totalStrokes <= 0) return this
        return if (isPlaying) copy(isPlaying = false) else copy(isPlaying = true, visibleCount = 0)
    }

    fun stepNext(): StrokePlaybackState {
        if (totalStrokes <= 0) return this
        return copy(
            isPlaying = false,
            showGuide = false,
            visibleCount = (visibleCount + 1).coerceAtMost(totalStrokes),
        )
    }

    fun toggleGuide(): StrokePlaybackState = copy(showGuide = !showGuide)

    fun onTick(): StrokePlaybackState {
        if (!isPlaying || totalStrokes <= 0) return copy(isPlaying = false)
        val next = (visibleCount + 1).coerceAtMost(totalStrokes)
        return copy(visibleCount = next, isPlaying = next < totalStrokes)
    }

    fun reset(newTotalStrokes: Int, initialShowGuide: Boolean = true): StrokePlaybackState =
        StrokePlaybackState(
            totalStrokes = newTotalStrokes.coerceAtLeast(0),
            visibleCount = 0,
            isPlaying = false,
            showGuide = initialShowGuide,
        )
}

@Stable
class StrokePlaybackController(
    initialTotalStrokes: Int,
    initialShowGuide: Boolean = true,
) {
    var state by mutableStateOf(
        StrokePlaybackState(
            totalStrokes = initialTotalStrokes.coerceAtLeast(0),
            showGuide = initialShowGuide,
        ),
    )
        internal set

    fun togglePlay() {
        state = state.togglePlay()
    }

    fun stepNext() {
        state = state.stepNext()
    }

    fun toggleGuide() {
        state = state.toggleGuide()
    }

    internal fun syncStrokeCount(totalStrokes: Int, initialShowGuide: Boolean) {
        if (state.totalStrokes != totalStrokes) {
            state = state.reset(totalStrokes, initialShowGuide)
        }
    }
}

@Composable
fun rememberStrokePlaybackController(
    resetKey: Any?,
    totalStrokes: Int,
    initialShowGuide: Boolean = true,
    stepDelayMs: Long = LocalStrokeAnimationSpeedMs.current,
    autoplay: Boolean = LocalAutoplayStrokeAnimations.current,
): StrokePlaybackController {
    val controller = remember(resetKey) {
        StrokePlaybackController(initialTotalStrokes = totalStrokes, initialShowGuide = initialShowGuide)
    }
    SideEffect {
        controller.syncStrokeCount(totalStrokes, initialShowGuide)
    }
    LaunchedEffect(resetKey, autoplay, totalStrokes) {
        if (autoplay && totalStrokes > 0 && !controller.state.isPlaying && controller.state.visibleCount == 0) {
            controller.togglePlay()
        }
    }
    if (controller.state.isPlaying && totalStrokes > 0) {
        LaunchedEffect(resetKey, totalStrokes, stepDelayMs) {
            while (controller.state.isPlaying && totalStrokes > 0) {
                delay(stepDelayMs)
                controller.state = controller.state.onTick()
            }
        }
    }
    return controller
}

private val VIEW_BOX_SPLIT_REGEX = Regex("[,\\s]+")
private val STROKE_CANVAS_SHAPE = RoundedCornerShape(18.dp)

@Composable
fun StrokePathCanvas(
    paths: List<String>,
    modifier: Modifier = Modifier,
    showGuide: Boolean = true,
    activeCount: Int = paths.size,
    viewBox: String = "0 0 109 109",
    drawBackground: Boolean = true,
    animateActiveStroke: Boolean = true,
    showStrokeNumbers: Boolean = true,
    hintStrokeIndex: Int? = null,
    showStartDotsOnly: Boolean = false,
) {
    val parsed = remember(paths) {
        paths.mapNotNull { runCatching { PathParser.createPathFromPathData(it) }.getOrNull() }
    }
    val bounds = remember(viewBox) {
        val values = viewBox.trim().split(VIEW_BOX_SPLIT_REGEX).mapNotNull(String::toFloatOrNull)
        if (values.size == 4 && values[2] > 0f && values[3] > 0f) values else listOf(0f, 0f, 109f, 109f)
    }
    val reduceMotion = rememberReduceMotion()
    val globalAnimateStrokes = LocalAnimateStrokes.current
    val effectiveAnimate = animateActiveStroke && globalAnimateStrokes && !reduceMotion
    val clampedActive = activeCount.coerceIn(0, parsed.size)
    val strokeProgress = remember { Animatable(1f) }
    val partialPath = remember { Path() }
    val pathMeasure = remember { PathMeasure() }
    val startPoint = remember { FloatArray(2) }

    LaunchedEffect(parsed, clampedActive, effectiveAnimate) {
        if (effectiveAnimate && clampedActive > 0) {
            strokeProgress.snapTo(0f)
            strokeProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 320, easing = LinearEasing),
            )
        } else {
            strokeProgress.snapTo(1f)
        }
    }

    val colors = KanjiForgeTheme.colors
    val guideArgb = colors.canvasGuideStroke.toArgb()
    val activeArgb = colors.canvasActiveStroke.toArgb()
    val hintArgb = MaterialTheme.colorScheme.tertiary.toArgb()
    val numberBgArgb = MaterialTheme.colorScheme.primary.toArgb()
    val numberTextArgb = MaterialTheme.colorScheme.onPrimary.toArgb()

    val guidePaint = remember(guideArgb) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = guideArgb
            style = Paint.Style.STROKE
            strokeWidth = 1.9f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
    }
    val activePaint = remember(activeArgb) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = activeArgb
            style = Paint.Style.STROKE
            strokeWidth = 3.2f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
    }
    val hintPaint = remember(hintArgb) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = hintArgb
            style = Paint.Style.STROKE
            strokeWidth = 3.6f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
    }
    val numberCirclePaint = remember(numberBgArgb) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = numberBgArgb
            style = Paint.Style.FILL
        }
    }
    val numberTextPaint = remember(numberTextArgb) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = numberTextArgb
            textAlign = Paint.Align.CENTER
            textSize = 6.2f
            isFakeBoldText = true
        }
    }

    val canvasModifier = modifier
        .clip(STROKE_CANVAS_SHAPE)
        .then(
            if (drawBackground) {
                Modifier
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .border(1.dp, colors.cardBorder, STROKE_CANVAS_SHAPE)
            } else {
                Modifier
            },
        )

    Canvas(canvasModifier) {
        val native = drawContext.canvas.nativeCanvas
        val save = native.save()
        val minX = bounds[0]
        val minY = bounds[1]
        val boxWidth = bounds[2]
        val boxHeight = bounds[3]
        val scale = min(size.width / boxWidth, size.height / boxHeight)
        native.translate(
            (size.width - boxWidth * scale) / 2f - minX * scale,
            (size.height - boxHeight * scale) / 2f - minY * scale,
        )
        native.scale(scale, scale)

        if (showGuide) {
            parsed.forEach { native.drawPath(it, guidePaint) }
        } else if (showStartDotsOnly) {
            parsed.forEachIndexed { idx, p ->
                pathMeasure.setPath(p, false)
                if (pathMeasure.length > 0f && pathMeasure.getPosTan(0f, startPoint, null)) {
                    native.drawCircle(startPoint[0], startPoint[1], 3.2f, guidePaint)
                    if (idx == activeCount) {
                        native.drawCircle(startPoint[0], startPoint[1], 4.4f, numberCirclePaint)
                        native.drawText(
                            (idx + 1).toString(),
                            startPoint[0],
                            startPoint[1] + 2.0f,
                            numberTextPaint,
                        )
                    }
                }
            }
        }
        val count = clampedActive
        for (i in 0 until (count - 1).coerceAtLeast(0)) {
            native.drawPath(parsed[i], activePaint)
        }
        if (count > 0) {
            val currentPath = parsed[count - 1]
            val fraction = strokeProgress.value.coerceIn(0f, 1f)
            if (fraction >= 0.999f) {
                native.drawPath(currentPath, activePaint)
            } else {
                pathMeasure.setPath(currentPath, false)
                partialPath.rewind()
                pathMeasure.getSegment(0f, pathMeasure.length * fraction, partialPath, true)
                native.drawPath(partialPath, activePaint)
            }
            if (showStrokeNumbers) {
                pathMeasure.setPath(currentPath, false)
                if (pathMeasure.length > 0f && pathMeasure.getPosTan(0f, startPoint, null)) {
                    native.drawCircle(startPoint[0], startPoint[1], 4.6f, numberCirclePaint)
                    native.drawText(
                        count.toString(),
                        startPoint[0],
                        startPoint[1] + 2.2f,
                        numberTextPaint,
                    )
                }
            }
        }
        if (hintStrokeIndex != null && hintStrokeIndex in parsed.indices) {
            val hintPath = parsed[hintStrokeIndex]
            native.drawPath(hintPath, hintPaint)
            if (showStrokeNumbers) {
                pathMeasure.setPath(hintPath, false)
                if (pathMeasure.length > 0f && pathMeasure.getPosTan(0f, startPoint, null)) {
                    native.drawCircle(startPoint[0], startPoint[1], 4.8f, numberCirclePaint)
                    native.drawText(
                        (hintStrokeIndex + 1).toString(),
                        startPoint[0],
                        startPoint[1] + 2.2f,
                        numberTextPaint,
                    )
                }
            }
        }
        native.restoreToCount(save)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StrokeOrderControls(
    state: StrokePlaybackState,
    onTogglePlay: () -> Unit,
    onStepNext: () -> Unit,
    modifier: Modifier = Modifier,
    showGuideToggle: Boolean = false,
    onToggleGuide: () -> Unit = {},
) {
    val hasStrokes = state.totalStrokes > 0
    val haptics = rememberKanjiHaptics()
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        if (hasStrokes) {
            MetaPill(
                text = "${state.visibleCount} / ${state.totalStrokes} strokes",
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OutlinedButton(
            onClick = {
                haptics(KanjiHaptic.TAP)
                onTogglePlay()
            },
            enabled = hasStrokes,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Icon(if (state.isPlaying) Icons.Outlined.Stop else Icons.Outlined.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(if (state.isPlaying) "Stop" else "Play")
        }
        OutlinedButton(
            onClick = {
                haptics(KanjiHaptic.TICK)
                onStepNext()
            },
            enabled = hasStrokes && state.visibleCount < state.totalStrokes,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.SkipNext, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Step")
        }
        if (showGuideToggle) {
            OutlinedButton(
                onClick = {
                    haptics(KanjiHaptic.TICK)
                    onToggleGuide()
                },
                enabled = hasStrokes,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Icon(
                    if (state.showGuide) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = null,
                )
                Spacer(Modifier.width(6.dp))
                Text(if (state.showGuide) "Hide guide" else "Show guide")
            }
        }
    }
}
