package dev.yimura.ember.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The frosted surface the panels, the dock and the cards share: a translucent
 * fill of the palette's glass base, a one-pixel hairline, and a soft drop
 * shadow. The fill is translucent rather than blurred: Compose cannot blur what
 * is behind its own window, so the wallpaper shows through at a low alpha.
 */
fun Modifier.glass(
    palette: Palette,
    shape: Shape,
    alpha: Float = Tokens.GLASS_ALPHA_PANEL,
    elevation: Dp = 12.dp,
): Modifier = this
    .shadow(elevation, shape, ambientColor = palette.shadow, spotColor = palette.shadow)
    .clip(shape)
    .background(palette.glassBase.copy(alpha = alpha))
    .border(1.dp, palette.hairlineStrong, shape)

/** A fully rounded end, whatever the height. */
val PillShape = RoundedCornerShape(percent = 50)
