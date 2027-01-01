package ng.pixelslimited.logoxels.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy

/** The captured colour glow behind the app; glass panels refract it. Null means flat. */
val LocalGlassBackdrop = compositionLocalOf<LayerBackdrop?> { null }

/** Puts a soft colour glow in its own captured layer behind [content], the same arrangement as Usrah, so glass panels have something to bend. */
@Composable
fun GlassHost(page: Color, accent: Color, content: @Composable () -> Unit) {
    val bd = rememberLayerBackdrop()
    val dark = page.luminance() < 0.5f
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize().layerBackdrop(bd).background(page).drawBehind {
                fun blob(c: Color, x: Float, y: Float, r: Float, a: Float) = drawRect(
                    Brush.radialGradient(listOf(c.copy(alpha = a), c.copy(alpha = 0f)), center = Offset(size.width * x, size.height * y), radius = size.width * r),
                )
                blob(accent, 0.05f, 0.05f, 1.0f, if (dark) 0.30f else 0.34f)
                blob(accent, 1.0f, 0.55f, 0.9f, if (dark) 0.22f else 0.20f)
                blob(if (dark) Color(0xFF3A4540) else Color(0xFFD9D2BF), 0.15f, 1.0f, 0.8f, if (dark) 0.18f else 0.30f)
            },
        )
        CompositionLocalProvider(LocalGlassBackdrop provides bd) { content() }
    }
}

/**
 * Liquid glass in the iOS 27 manner: a clear, layered pane whose rim bends the light (lens with colour fringing),
 * lifted by a soft shadow and a specular edge. Touching it presses it in with a springy bounce and a light follows the
 * finger. Android 13+ gets the lens, Android 12 blur only, older phones the plain translucent fill.
 * [interactive] is false for buttons, which already scale on press.
 */
fun Modifier.glassPanel(shape: Shape, interactive: Boolean = true, backdrop: Backdrop? = null, tint: Color? = null): Modifier = composed {
    val backdrop = backdrop ?: LocalGlassBackdrop.current
    if (backdrop == null) {
        this.clip(shape).background(Color.White.copy(alpha = 0.12f))
    } else {
        var pressed by remember { mutableStateOf(false) }
        var down by remember { mutableStateOf(false) }
        var drag by remember { mutableStateOf(Offset.Zero) }
        var touch by remember { mutableStateOf(Offset.Unspecified) }
        val wave = rememberGlassWave()
        val waveScope = rememberCoroutineScope()
        val lean by animateFloatAsState(drag.x, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium), label = "glassLean")
        val scale by animateFloatAsState(
            if (pressed) 1.045f else 1f,
            spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow), label = "glassScale",
        )
        val glow by animateFloatAsState(if (down) 1f else 0f, tween(if (down) 120 else 320), label = "glassGlow")
        val clear = 0.6f
        val dark = androidx.compose.material3.MaterialTheme.colorScheme.background.luminance() < 0.5f
        this
            .then(
                if (!interactive) Modifier else Modifier.pointerInput(Unit) {
                    awaitEachGesture {
                        val first = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        down = true
                        pressed = true
                        touch = first.position
                        if (wave != null) waveScope.launch { wave.start(first.position) }
                        drag = Offset.Zero
                        do {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            val c = ev.changes.firstOrNull() ?: break
                            touch = c.position
                            drag = c.position - first.position
                            // Dragging (scrolling) is not a press: the panel lets go of the squeeze, but the light keeps following
                            // the finger and the panel leans a little the way it swipes.
                            if (drag.getDistance() > viewConfiguration.touchSlop) pressed = false
                        } while (ev.changes.any { it.pressed })
                        pressed = false
                        down = false
                        drag = Offset.Zero
                    }
                },
            )
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    blur(lerp(7f, 1f, clear).dp.toPx())
                    val s = this.shape
                    if (s is CornerBasedShape) {
                        val r = minOf(
                            s.topStart.toPx(size, this), s.topEnd.toPx(size, this),
                            s.bottomStart.toPx(size, this), s.bottomEnd.toPx(size, this),
                            size.minDimension / 2f,
                        )
                        lens(
                            refractionHeight = minOf(r, 18.dp.toPx()),
                            refractionAmount = minOf(r * 2f, 36.dp.toPx()),
                            depthEffect = true,
                            chromaticAberration = true,
                        )
                    }
                    glassWave(wave)
                },
                layerBlock = if (!interactive) null else ({ scaleX = scale; scaleY = scale; translationX = (lean * 0.07f).coerceIn(-16f, 16f) }),
                onDrawSurface = {
                    drawRect(Color.White.copy(alpha = if (dark) lerp(0.20f, 0.03f, clear) else lerp(0.60f, 0.16f, clear)))
                    if (tint != null) drawRect(tint)
                    if (glow > 0.01f && touch != Offset.Unspecified) {
                        drawRect(
                            Brush.radialGradient(
                                listOf(Color.White.copy(alpha = 0.32f * glow), Color.Transparent),
                                center = touch, radius = size.maxDimension * 0.7f,
                            ),
                        )
                    }
                },
            )
            .clip(shape)
    }
}

