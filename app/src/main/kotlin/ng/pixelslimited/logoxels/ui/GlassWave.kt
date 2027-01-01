package ng.pixelslimited.logoxels.ui

import android.content.Context
import android.graphics.RenderEffect
import android.os.Build
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.BackdropEffectScope
import com.kyant.backdrop.effects.effect
import kotlin.math.hypot

/** False when the phone's animations are switched off (Developer options or accessibility "Remove animations"). */
fun motionOn(context: Context): Boolean =
    runCatching { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f }.getOrDefault(true)

@Composable
fun rememberMotionOn(): Boolean {
    val context = LocalContext.current
    return remember { motionOn(context) }
}

/**
 * Distortion wave: touching liquid glass sends one ring out from the finger that bends what is behind the glass, the way
 * a drop ripples water, and fades as it spreads. Android 13+ (it needs a runtime shader); skipped when animations are off.
 */
class GlassWave {
    var center by mutableStateOf(Offset.Unspecified)
        private set
    val progress = Animatable(1f)

    suspend fun start(at: Offset) {
        center = at
        progress.snapTo(0f)
        progress.animateTo(1f, tween(760, easing = LinearOutSlowInEasing))
    }
}

/** A wave for one glass pane, or null where it cannot run (older Android, animations off). */
@Composable
fun rememberGlassWave(): GlassWave? {
    val on = rememberMotionOn()
    return remember(on) { if (on && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) GlassWave() else null }
}

/** Adds the travelling wave to a glass pane's backdrop effects; call it after lens() so the rim still refracts. */
fun BackdropEffectScope.glassWave(wave: GlassWave?) {
    if (wave == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val t = wave.progress.value
    val c = wave.center
    if (t >= 1f || !c.isSpecified) return
    applyWave(c, t)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun BackdropEffectScope.applyWave(c: Offset, t: Float) {
    val shader = obtainRuntimeShader("GlassWave", WAVE_SHADER)
    val reach = hypot(size.width, size.height)
    val fade = (1f - t) * (1f - t)
    shader.setFloatUniform("offset", -padding, -padding)
    shader.setFloatUniform("center", c.x, c.y)
    shader.setFloatUniform("radius", t * reach)
    shader.setFloatUniform("width", 26.dp.toPx())
    shader.setFloatUniform("amp", 7.dp.toPx() * fade)
    effect(RenderEffect.createRuntimeShaderEffect(shader, "content"))
}

private const val WAVE_SHADER = """
uniform shader content;
uniform float2 offset;
uniform float2 center;
uniform float radius;
uniform float width;
uniform float amp;

half4 main(float2 coord) {
    float2 d = (coord + offset) - center;
    float dist = length(d);
    float x = (dist - radius) / width;
    if (abs(x) >= 1.0 || dist < 0.5) {
        return content.eval(coord);
    }
    float push = sin(x * 3.14159265) * (1.0 - x * x) * amp;
    return content.eval(coord - (d / dist) * push);
}
"""

/**
 * Follow-through for sheets and pop-ups: the panel grows in from a little smaller, overshoots its size slightly and settles,
 * like something with weight coming to rest. Appears at once when animations are off.
 */
fun Modifier.popIn(): Modifier = composed {
    val on = rememberMotionOn()
    val s = remember { Animatable(if (on) 0.9f else 1f) }
    LaunchedEffect(Unit) { if (on) s.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow)) }
    graphicsLayer {
        scaleX = s.value
        scaleY = s.value
        transformOrigin = TransformOrigin(0.5f, 0.6f)
    }
}
