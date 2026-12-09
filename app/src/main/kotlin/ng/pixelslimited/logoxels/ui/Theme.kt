package ng.pixelslimited.logoxels.ui

import android.content.Context
import androidx.compose.material3.Typography
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

/** Light/dark switch, read by the colours below so every screen follows it. */
internal object Pal {
    var dark by mutableStateOf(false)
}

// Golden-ratio palette from the blue hue: Main (S80 B70), Splash accent (hue -137.5, S80 B95), Light (S31 B81), Dark (S80 B27).
// Dark and Light are the two base tones, Splash is the one accent, Main is the brand blue.
private val GMain = Color(0xFF246DB2)
private val GMainOnDark = Color(0xFF61ACF2)
private val GLight = Color(0xFF8FAFCF)
private val GDark = Color(0xFF0E2A45)
/** The one splash accent (lime). Use sparingly: highlights and "new" marks only. */
internal val Splash: Color = Color(0xFFCCF230)
internal val Ink: Color get() = if (Pal.dark) oklch(0.965f, 0.003f, 265f) else GDark
internal val Muted: Color get() = if (Pal.dark) lerp(GLight, Color.White, 0.15f) else lerp(GDark, GLight, 0.45f)
internal val Accent: Color get() = if (Pal.dark) GMainOnDark else GMain
// Dark depth: canvas back, then panels, then bars, each a step lighter.
internal val Back: Color get() = if (Pal.dark) GDark else lerp(Color.White, GLight, 0.16f)
internal val PanelBg: Color get() = if (Pal.dark) lerp(GDark, GLight, 0.10f) else lerp(Color.White, GLight, 0.05f)
internal val Bar: Color get() = if (Pal.dark) lerp(GDark, GLight, 0.20f) else Color.White
internal val SelBg: Color get() = if (Pal.dark) lerp(GDark, GMain, 0.45f) else lerp(Color.White, GLight, 0.40f)
/** Lines are see-through ink, so they read the same on every surface. */
internal val Line: Color get() = if (Pal.dark) Color.White.copy(alpha = 0.16f) else GDark.copy(alpha = 0.16f)

/**
 * Interface font. Century Gothic is a licensed font and cannot be shipped with the app, so the build
 * bundles an open font of the same geometric style (assets/fonts/ui.ttf); bold is drawn from it.
 * Falls back to the system font when the file is missing.
 */
@OptIn(ExperimentalTextApi::class)
internal fun uiFont(ctx: Context): FontFamily {
    val present = runCatching { ctx.assets.list("fonts")?.contains("ui.ttf") == true }.getOrDefault(false)
    return if (present) FontFamily(Font("fonts/ui.ttf", ctx.assets, FontWeight.Normal)) else FontFamily.Default
}

internal fun Typography.withFont(f: FontFamily) = copy(
    displayLarge = displayLarge.copy(fontFamily = f), displayMedium = displayMedium.copy(fontFamily = f),
    displaySmall = displaySmall.copy(fontFamily = f), headlineLarge = headlineLarge.copy(fontFamily = f),
    headlineMedium = headlineMedium.copy(fontFamily = f), headlineSmall = headlineSmall.copy(fontFamily = f),
    titleLarge = titleLarge.copy(fontFamily = f), titleMedium = titleMedium.copy(fontFamily = f),
    titleSmall = titleSmall.copy(fontFamily = f), bodyLarge = bodyLarge.copy(fontFamily = f),
    bodyMedium = bodyMedium.copy(fontFamily = f), bodySmall = bodySmall.copy(fontFamily = f),
    labelLarge = labelLarge.copy(fontFamily = f), labelMedium = labelMedium.copy(fontFamily = f),
    labelSmall = labelSmall.copy(fontFamily = f),
)
