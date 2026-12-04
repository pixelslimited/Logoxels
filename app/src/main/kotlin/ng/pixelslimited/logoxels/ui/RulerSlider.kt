package ng.pixelslimited.logoxels.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

/** Glass ruler slider: a glass track and a swelling glass thumb over the scale; a haptic click per step; ticks fade toward the edges. */
@Composable
fun RulerSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChangeFinished: (() -> Unit)? = null,
    steps: Int = 100,
) {
    val accent = Accent
    val ink = Ink
    val haptic = LocalHapticFeedback.current
    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onValueChange)
    val finished by rememberUpdatedState(onValueChangeFinished)
    val step = (valueRange.endInclusive - valueRange.start) / steps
    var dragging by remember { mutableStateOf(false) }
    val thumbW by animateDpAsState(if (dragging) 46.dp else 32.dp, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow), label = "thumbW")
    Box(
        modifier.fillMaxWidth().height(52.dp).semantics { progressBarRangeInfo = ProgressBarRangeInfo(value.coerceIn(valueRange), valueRange, steps - 1); setProgress { t -> change(t.coerceIn(valueRange.start, valueRange.endInclusive)); true } }.pointerInput(valueRange, steps) {
            val tickPx = 10.dp.toPx()
            var lastIdx = ((current - valueRange.start) / step).roundToInt()
            detectHorizontalDragGestures(onDragStart = { dragging = true }, onDragEnd = { dragging = false; finished?.invoke() }, onDragCancel = { dragging = false; finished?.invoke() }) { pointer, dx ->
                pointer.consume()
                val v = (current - dx / tickPx * step).coerceIn(valueRange.start, valueRange.endInclusive)
                val idx = ((v - valueRange.start) / step).roundToInt()
                if (idx != lastIdx) { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); lastIdx = idx }
                change(v)
            }
        },
    ) {
        Box(Modifier.fillMaxWidth().height(44.dp).align(Alignment.Center).sliderGlass(RoundedCornerShape(22.dp), androidx.compose.ui.graphics.Color.White.copy(alpha = 0.04f)))
        Canvas(Modifier.fillMaxWidth().height(40.dp).align(Alignment.Center)) {
            val tickPx = 10.dp.toPx()
            val cx = size.width / 2f
            val pos = (value - valueRange.start) / step
            val half = (size.width / 2f / tickPx).toInt() + 2
            val base = floor(pos).toInt()
            for (i in (base - half)..(base + half)) {
                if (i < 0 || i > steps) continue
                val x = cx + (i - pos) * tickPx
                val d = abs(x - cx) / (size.width / 2f)
                val fade = (1f - d * d).coerceIn(0f, 1f)
                val major = i % 10 == 0
                val h = (if (major) 26.dp.toPx() else if (i % 5 == 0) 18.dp.toPx() else 12.dp.toPx()) * (0.55f + 0.45f * fade)
                drawLine(ink.copy(alpha = (if (major) 0.55f else 0.3f) * fade), Offset(x, size.height / 2f - h / 2f), Offset(x, size.height / 2f + h / 2f), strokeWidth = if (major) 2.dp.toPx() else 1.5.dp.toPx(), cap = StrokeCap.Round)
            }
            drawLine(accent, Offset(cx, 8.dp.toPx()), Offset(cx, size.height - 8.dp.toPx()), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        }
        Box(Modifier.align(Alignment.Center).size(thumbW, 44.dp).sliderGlass(RoundedCornerShape(22.dp), accent.copy(alpha = 0.22f), lift = true))
    }
}

/** Self-contained glass look (no backdrop capture): clear gradient pane, soft shadow and a light rim. */
private fun Modifier.sliderGlass(shape: androidx.compose.ui.graphics.Shape, tint: androidx.compose.ui.graphics.Color, lift: Boolean = false): Modifier =
    (if (lift) this.shadow(8.dp, shape, clip = false, ambientColor = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.3f), spotColor = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.3f)) else this)
        .clip(shape)
        .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.34f), androidx.compose.ui.graphics.Color.White.copy(alpha = 0.10f))))
        .background(tint)
        .border(1.dp, androidx.compose.ui.graphics.Brush.linearGradient(listOf(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f), androidx.compose.ui.graphics.Color.White.copy(alpha = 0.08f), androidx.compose.ui.graphics.Color.White.copy(alpha = 0.5f))), shape)

/** Glass thumb drawn on a slider canvas, centred on [cx]. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.glassThumb(cx: Float, w: Float, accent: androidx.compose.ui.graphics.Color) {
    val h = size.height - 6.dp.toPx()
    val left = cx - w / 2f
    val top = (size.height - h) / 2f
    val o = androidx.compose.ui.geometry.Offset(left, top)
    val sz = androidx.compose.ui.geometry.Size(w, h)
    val r = androidx.compose.ui.geometry.CornerRadius(h / 2f, h / 2f)
    drawRoundRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.42f), androidx.compose.ui.graphics.Color.White.copy(alpha = 0.12f)), startY = top, endY = top + h), o, sz, r)
    drawRoundRect(accent.copy(alpha = 0.22f), o, sz, r)
    drawRoundRect(androidx.compose.ui.graphics.Brush.linearGradient(listOf(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f), androidx.compose.ui.graphics.Color.White.copy(alpha = 0.1f), androidx.compose.ui.graphics.Color.White.copy(alpha = 0.6f)), start = o, end = androidx.compose.ui.geometry.Offset(left + w, top + h)), o, sz, r, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
}
