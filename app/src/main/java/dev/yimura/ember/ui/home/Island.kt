package dev.yimura.ember.ui.home

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.yimura.ember.system.BatteryState
import dev.yimura.ember.ui.theme.Ember
import dev.yimura.ember.ui.theme.Motion
import dev.yimura.ember.ui.theme.PillShape
import dev.yimura.ember.ui.theme.Tokens
import dev.yimura.ember.ui.theme.glass
import dev.yimura.ember.ui.theme.pressable

/**
 * The floating pill under the status bar, after the shell's bar: page pips on the
 * left (its workspace pips), the battery in the middle, and a settings button.
 */
@Composable
fun Island(page: Int, pageCount: Int, battery: State<BatteryState>, onSettings: () -> Unit, modifier: Modifier = Modifier) {
    val palette = Ember.palette
    Row(
        modifier
            .height(36.dp)
            .glass(palette, PillShape, alpha = Ember.glassAlpha(Tokens.GLASS_ALPHA_BAR), elevation = 6.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(pageCount) { Pip(active = it == page) }
        }
        val level = battery.value.percent
        if (level >= 0) {
            BasicText(if (battery.value.charging) "⚡ $level%" else "$level%", style = Ember.type.caption.copy(color = palette.text2))
        }
        BasicText("⚙", style = Ember.type.label.copy(color = palette.text2), modifier = Modifier.pressable(onSettings))
    }
}

/** One page pip: a dot, or a stretched accent pill when it is the current page. */
@Composable
private fun Pip(active: Boolean) {
    val palette = Ember.palette
    val width by animateDpAsState(if (active) 18.dp else 6.dp, Motion.settle(), label = "pipWidth")
    val color by animateColorAsState(if (active) palette.accent else palette.text.copy(alpha = 0.28f), tween(Motion.COLOR_MS), label = "pipColor")
    Row(Modifier.size(width, 6.dp).background(color, RoundedCornerShape(Tokens.radiusPip))) {}
}
