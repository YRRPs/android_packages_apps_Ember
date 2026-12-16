package dev.yimura.ember.ui.drawer

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.getValue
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
import dev.yimura.ember.ui.theme.Motion
import dev.yimura.ember.ui.theme.Tokens
import dev.yimura.ember.ui.theme.pressable

/** A rounded tile that holds a result glyph where there is no app icon. */
@Composable
fun GlyphTile(size: Dp, glyph: String, modifier: Modifier = Modifier) {
    val palette = Ember.palette
    Box(
        modifier = modifier.size(size).clip(RoundedCornerShape(size * 0.28f)).background(palette.surface10),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(glyph, style = Ember.type.title.copy(color = palette.text2))
    }
}

/**
 * One result: tile, name over a dim subtitle, and on the selected row the key that
 * Enter presses. The selected row carries the accent fill and border, faded in
 * over 140 ms like the shell's bar colours.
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
    badge: Int = 0,
    glyph: String? = null,
) {
    val palette = Ember.palette
    val shape = RoundedCornerShape(Tokens.radiusRow)
    val fill by animateColorAsState(if (selected) palette.accentFill else Color.Transparent, tween(Motion.COLOR_MS), label = "rowFill")
    val border by animateColorAsState(if (selected) palette.accentBorder else Color.Transparent, tween(Motion.COLOR_MS), label = "rowBorder")
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(fill)
            .border(1.dp, border, shape)
            .pressable(onClick, onLongClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (glyph != null) GlyphTile(40.dp, glyph) else AppIcon(icon, 40.dp, badge)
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
        if (selected) KeyChip("↵ $verb") else BasicText(verb, style = Ember.type.caption.copy(color = palette.text.copy(alpha = 0.30f)))
    }
}
