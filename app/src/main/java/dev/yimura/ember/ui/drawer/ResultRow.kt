package dev.yimura.ember.ui.drawer

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yimura.ember.ui.theme.Ember
import dev.yimura.ember.ui.theme.Tokens

/** The rounded square an app icon or a result glyph sits in. */
@Composable
fun IconTile(size: Dp, icon: ImageBitmap?, modifier: Modifier = Modifier, glyph: String? = null) {
    val palette = Ember.palette
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(Tokens.radiusTile))
            .background(if (icon == null) palette.surface07 else Color.Transparent),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(size))
        if (icon == null && glyph != null) BasicText(glyph, style = Ember.type.title.copy(color = palette.text2))
    }
}

/**
 * One result: tile, name over a dim subtitle, and on the selected row the verb
 * that Enter performs. The selected row carries the accent fill and border.
 */
@Composable
fun ResultRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    verb: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageBitmap? = null,
    glyph: String? = null,
) {
    val palette = Ember.palette
    val shape = RoundedCornerShape(Tokens.radiusRow)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) palette.accentFill else Color.Transparent)
            .border(1.dp, if (selected) palette.accentBorder else Color.Transparent, shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconTile(size = 40.dp, icon = icon, glyph = glyph)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BasicText(
                title,
                style = Ember.type.label.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) palette.text else palette.text.copy(alpha = 0.85f),
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            BasicText(subtitle, style = Ember.type.caption, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        BasicText(
            if (selected) "↵ $verb" else verb,
            style = Ember.type.caption.copy(color = palette.text.copy(alpha = 0.30f)),
            modifier = Modifier.padding(end = 4.dp),
        )
    }
}
