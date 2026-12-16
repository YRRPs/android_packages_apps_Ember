package dev.yimura.ember.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.yimura.ember.R

/**
 * The colours of one theme variant. Everything else in the UI is a translucent
 * layer of [overlay] or [text] over the wallpaper, so a variant only has to
 * say what the ground and the ink are.
 */
data class Palette(
    val glassBase: Color,
    val text: Color,
    /** White lifts a dark ground; black sinks a light one. */
    val overlay: Color,
    val accent: Color,
    val textOnAccent: Color,
    val isLight: Boolean,
) {
    val surface04 = overlay.copy(alpha = 0.04f)
    val surface07 = overlay.copy(alpha = 0.07f)
    val hairline = overlay.copy(alpha = 0.08f)
    val hairlineStrong = overlay.copy(alpha = 0.10f)
    val accentFill = accent.copy(alpha = 0.14f)
    val accentBorder = accent.copy(alpha = 0.30f)
    val surface10 = overlay.copy(alpha = 0.10f)
    val success = Color(0xFF3FB950)
    val text2 = text.copy(alpha = 0.55f)
    val text3 = text.copy(alpha = 0.40f)
    val shadow = Color.Black.copy(alpha = if (isLight) 0.14f else 0.42f)

    companion object {
        private val Crimson = Color(0xFFDC143C)
        private val Frost = Color(0xFFE6EDF3)
        private val Ink = Color(0xFF0D1117)

        fun dark(accent: Color = Crimson) = Palette(Ink, Frost, Color.White, accent, Color.White, isLight = false)
        fun light(accent: Color = Crimson) = Palette(Color(0xFFF6F8FA), Ink, Ink, accent, Color.White, isLight = true)
    }
}

/** Corner radii, sizes and glass strengths; one place so the surfaces stay consistent. */
object Tokens {
    val radiusPanel = 18.dp
    val radiusWindow = 20.dp
    val radiusRow = 12.dp
    val radiusTile = 10.dp
    val radiusCard = 14.dp
    val radiusMenu = 13.dp
    val radiusChip = 9.dp
    val radiusKbd = 6.dp
    val radiusPip = 7.dp
    // Over a blurred wallpaper the glass can be thin; Ember.glassAlpha thickens it without blur.
    const val GLASS_ALPHA_BAR = 0.72f
    const val GLASS_ALPHA_PANEL = 0.74f
    const val GLASS_ALPHA_CARD = 0.70f

    // Sheets cover the home screen, so they must hide it rather than show it through.
    const val GLASS_ALPHA_SHEET = 0.995f
}

/** Display face for the clock and page titles; mono for everything else. */
object Fonts {
    val Mono = FontFamily(
        Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
        Font(R.font.jetbrains_mono_medium, FontWeight.Medium),
        Font(R.font.jetbrains_mono_semibold, FontWeight.SemiBold),
    )
    val Display = FontFamily(
        Font(R.font.space_grotesk_medium, FontWeight.Medium),
        Font(R.font.space_grotesk_bold, FontWeight.Bold),
    )
}

/** The text styles the UI uses, by role. */
class Typography(palette: Palette) {
    // Clock and date sit straight on the wallpaper, so they carry a soft shadow for any image.
    private val onWallpaper = Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 2f), 12f)
    val clock = TextStyle(fontFamily = Fonts.Display, fontWeight = FontWeight.Medium, fontSize = 72.sp, color = palette.text, shadow = onWallpaper)
    val date = TextStyle(fontFamily = Fonts.Mono, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = palette.text.copy(alpha = 0.80f), shadow = onWallpaper)
    val title = TextStyle(fontFamily = Fonts.Display, fontWeight = FontWeight.Medium, fontSize = 20.sp, color = palette.text)
    val label = TextStyle(fontFamily = Fonts.Mono, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = palette.text)
    val caption = TextStyle(fontFamily = Fonts.Mono, fontWeight = FontWeight.Normal, fontSize = 10.sp, color = palette.text3)
    val tileLabel = TextStyle(fontFamily = Fonts.Mono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = palette.text.copy(alpha = 0.85f))
    val section = TextStyle(fontFamily = Fonts.Mono, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = palette.text3, letterSpacing = 1.2.sp)
    val value = TextStyle(fontFamily = Fonts.Display, fontWeight = FontWeight.Medium, fontSize = 28.sp, color = palette.text)
    val field = TextStyle(fontFamily = Fonts.Mono, fontWeight = FontWeight.Normal, fontSize = 15.sp, color = palette.text)
}

private val LocalPalette = staticCompositionLocalOf { Palette.dark() }
private val LocalTypography = staticCompositionLocalOf { Typography(Palette.dark()) }
private val LocalBlurred = staticCompositionLocalOf { true }

object Ember {
    val palette: Palette @Composable @ReadOnlyComposable get() = LocalPalette.current
    val type: Typography @Composable @ReadOnlyComposable get() = LocalTypography.current

    /** A glass fill strength: [base] over a blurred wallpaper, near-opaque without blur. */
    @Composable
    @ReadOnlyComposable
    fun glassAlpha(base: Float): Float = if (LocalBlurred.current) base else maxOf(base, OPAQUE_FLOOR)

    private const val OPAQUE_FLOOR = 0.94f
}

/**
 * Dark by default, like the desktop shell: text sits straight on the wallpaper, and
 * only a dark ground keeps it readable on any image. Light is available for previews.
 */
@Composable
fun EmberTheme(
    accent: Color = Palette.dark().accent,
    blurred: Boolean = true,
    dark: Boolean = true,
    content: @Composable () -> Unit,
) {
    val palette = if (dark) Palette.dark(accent) else Palette.light(accent)
    CompositionLocalProvider(
        LocalPalette provides palette,
        LocalTypography provides Typography(palette),
        LocalBlurred provides blurred,
        content = content,
    )
}
