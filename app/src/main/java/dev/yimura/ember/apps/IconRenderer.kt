package dev.yimura.ember.apps

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import dev.yimura.ember.settings.IconStyle

/** Colours the renderer needs; the UI's palette is Compose, so these are plain ARGB ints. */
data class IconInk(val tileFill: Int, val accent: Int)

/**
 * Draws every app icon into one shared rounded tile, so a grid of apps from
 * a dozen vendors reads as a single set instead of a dozen shapes.
 */
object IconRenderer {
    private const val CORNER = 0.28f

    // An adaptive icon's layers are 108 dp wide with a 72 dp safe zone; the
    // visible window is the middle two thirds, so each layer overhangs by a quarter.
    private const val ADAPTIVE_OVERHANG = 0.25f
    private const val LEGACY_INSET = 0.16f

    fun render(source: Drawable, px: Int, style: IconStyle, ink: IconInk): Bitmap {
        val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.clipPath(tilePath(px))
        val themed = style == IconStyle.Themed
        when {
            themed && source is AdaptiveIconDrawable && source.monochrome != null -> drawThemed(canvas, source, px, ink)
            source is AdaptiveIconDrawable -> drawAdaptive(canvas, source, px, desaturate = themed)
            else -> drawLegacy(canvas, source, px, ink, desaturate = themed)
        }
        return bitmap
    }

    private fun tilePath(px: Int): Path {
        val radius = px * CORNER
        return Path().apply { addRoundRect(RectF(0f, 0f, px.toFloat(), px.toFloat()), radius, radius, Path.Direction.CW) }
    }

    private fun drawAdaptive(canvas: Canvas, icon: AdaptiveIconDrawable, px: Int, desaturate: Boolean) {
        val over = (px * ADAPTIVE_OVERHANG).toInt()
        val filter = if (desaturate) grayscale() else null
        for (layer in listOf(icon.background, icon.foreground)) {
            drawLayer(canvas, layer, -over, -over, px + over, px + over, filter)
        }
    }

    private fun drawThemed(canvas: Canvas, icon: AdaptiveIconDrawable, px: Int, ink: IconInk) {
        canvas.drawColor(ink.tileFill)
        val over = (px * ADAPTIVE_OVERHANG).toInt()
        val mono = icon.monochrome ?: return
        drawLayer(canvas, mono, -over, -over, px + over, px + over, PorterDuffColorFilter(ink.accent, PorterDuff.Mode.SRC_IN))
    }

    private fun drawLegacy(canvas: Canvas, icon: Drawable, px: Int, ink: IconInk, desaturate: Boolean) {
        canvas.drawColor(ink.tileFill)
        val inset = (px * LEGACY_INSET).toInt()
        drawLayer(canvas, icon, inset, inset, px - inset, px - inset, if (desaturate) grayscale() else null)
    }

    private fun drawLayer(canvas: Canvas, layer: Drawable?, l: Int, t: Int, r: Int, b: Int, filter: ColorFilter?) {
        val drawable = layer?.mutate() ?: return
        drawable.setBounds(l, t, r, b)
        drawable.colorFilter = filter
        drawable.draw(canvas)
    }

    private fun grayscale(): ColorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
}
