package ng.pixelslimited.logoxels.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * Glass slider thumb: it swells the moment a finger lands, stretches with the speed of the slide, springs back, and shows
 * the slider's current value on the glass. [surface] is the app's pill-shaped glass modifier.
 */
@Composable
fun GlassThumb(text: String, dragging: Boolean, stretch: Float, surface: Modifier, ink: Color, modifier: Modifier = Modifier, height: Dp = 44.dp) {
    val grow by animateFloatAsState(if (dragging) 1f else 0f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow), label = "thumbGrow")
    val pull by animateFloatAsState(stretch, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium), label = "thumbPull")
    val w = (text.length * 8 + 26).dp.coerceAtLeast(52.dp) + 14.dp * grow + pull.dp
    val h = height + 6.dp * grow
    Box(modifier.size(w, h)) {
        Box(Modifier.fillMaxSize().then(surface))
        Text(text, Modifier.align(Alignment.Center), color = ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, style = TextStyle(fontFeatureSettings = "tnum"))
    }
}

/** Reports whether a finger is down on this element, without taking the touch from anything else. */
fun Modifier.touchState(onChange: (Boolean) -> Unit): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        onChange(true)
        do {
            val ev = awaitPointerEvent(PointerEventPass.Final)
        } while (ev.changes.any { it.pressed })
        onChange(false)
    }
}

/** Default text for a slider thumb: whole numbers, and 0..1 style ranges as 0..100. */
fun glassValueText(v: Float, lo: Float, hi: Float): String =
    if (hi - lo <= 2.5f) (v * 100f).roundToInt().toString() else v.roundToInt().toString()
