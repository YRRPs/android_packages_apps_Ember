package dev.yimura.ember.ui.drawer

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yimura.ember.apps.AppEntry
import dev.yimura.ember.ui.theme.Ember
import dev.yimura.ember.ui.theme.pressable

private const val ICON_CORNER = 0.28f

/** An app icon with its notification dot. The bitmap is already drawn in the shared tile shape. */
@Composable
fun AppIcon(icon: ImageBitmap?, size: Dp, badge: Int, modifier: Modifier = Modifier) {
    val palette = Ember.palette
    Box(modifier.size(size)) {
        if (icon != null) {
            Image(icon, contentDescription = null, modifier = Modifier.size(size))
        } else {
            Box(Modifier.size(size).background(palette.surface07, RoundedCornerShape(size * ICON_CORNER)))
        }
        if (badge > 0) BadgeDot(Modifier.align(Alignment.TopEnd).offset(x = size * 0.06f, y = -size * 0.06f), size * 0.3f)
    }
}

@Composable
private fun BadgeDot(modifier: Modifier, size: Dp) {
    val palette = Ember.palette
    Box(
        modifier
            .size(size.coerceAtLeast(10.dp))
            .background(palette.accent, CircleShape)
            .border(2.dp, palette.glassBase, CircleShape),
    )
}

/** A grid cell: icon over a one-line label. Tap launches; long-press opens the app menu beside it. */
@Composable
fun AppTile(
    app: AppEntry,
    icon: ImageBitmap?,
    badge: Int,
    pinned: Boolean,
    favorite: Boolean,
    actions: AppActions,
    iconSize: Dp,
    modifier: Modifier = Modifier,
) {
    var menu by remember { mutableStateOf(false) }
    Column(
        modifier.fillMaxWidth().pressable({ actions.launch(app) }, { menu = true }),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AppIcon(icon, iconSize, badge)
        BasicText(
            app.label,
            style = Ember.type.tileLabel.copy(textAlign = TextAlign.Center),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (menu) AppMenu(app, pinned, favorite, actions, onDismiss = { menu = false })
    }
}
