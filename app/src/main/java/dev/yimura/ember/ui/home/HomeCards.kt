package dev.yimura.ember.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yimura.ember.system.BatteryState
import dev.yimura.ember.system.MediaWatcher
import dev.yimura.ember.system.Toggle
import dev.yimura.ember.system.Toggles
import dev.yimura.ember.ui.drawer.GlyphTile
import dev.yimura.ember.ui.theme.Ember
import dev.yimura.ember.ui.theme.Motion
import dev.yimura.ember.ui.theme.Tokens
import dev.yimura.ember.ui.theme.glass
import dev.yimura.ember.ui.theme.pressable

/** The frosted card every home surface sits in: a small caps title over its content. */
@Composable
fun HomeCard(title: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(Tokens.radiusCard)
    Column(
        modifier.fillMaxWidth().glass(Ember.palette, shape, alpha = Ember.glassAlpha(Tokens.GLASS_ALPHA_CARD), elevation = 8.dp).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BasicText(title.uppercase(), style = Ember.type.section)
        content()
    }
}

/** Battery level as a big figure over a bar with the accent glow the shell gives its sliders. */
@Composable
fun BatteryCard(battery: State<BatteryState>, modifier: Modifier = Modifier) {
    val palette = Ember.palette
    val state = battery.value
    val fraction by animateFloatAsState(state.percent.coerceAtLeast(0) / 100f, Motion.settle(), label = "battery")
    HomeCard(if (state.charging) "battery · charging" else "battery", modifier) {
        BasicText(if (state.percent < 0) "–" else "${state.percent}%", style = Ember.type.value)
        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(palette.surface10)) {
            Box(Modifier.fillMaxWidth(fraction).height(6.dp).clip(RoundedCornerShape(3.dp)).background(palette.accent))
        }
    }
}

/** The five quick toggles as a row of pills; lit ones carry the accent fill. */
@Composable
fun TogglesCard(toggles: Toggles, modifier: Modifier = Modifier) {
    val on by toggles.on.collectAsState()
    HomeCard("quick", modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Toggle.entries.forEach { toggle ->
                TogglePill(toggle.label, on[toggle] == true, Modifier.weight(1f)) { toggles.activate(toggle) }
            }
        }
    }
}

@Composable
private fun TogglePill(label: String, lit: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val palette = Ember.palette
    val shape = RoundedCornerShape(Tokens.radiusChip)
    val fill by animateColorAsState(if (lit) palette.accentFill else palette.surface07, tween(Motion.COLOR_MS), label = "pillFill")
    val line by animateColorAsState(if (lit) palette.accentBorder else palette.hairline, tween(Motion.COLOR_MS), label = "pillLine")
    Box(
        modifier.clip(shape).background(fill).border(1.dp, line, shape).pressable(onClick).padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(label, style = Ember.type.caption.copy(color = if (lit) palette.accent else palette.text2), maxLines = 1)
    }
}

/** Now playing, with transport controls. Shows nothing while no session is active. */
@Composable
fun MediaCard(watcher: MediaWatcher, modifier: Modifier = Modifier) {
    val now by watcher.now.collectAsState()
    val info = now ?: return
    HomeCard(info.appLabel, modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val art = info.art
            if (art != null) {
                Image(art.asImageBitmap(), null, Modifier.size(52.dp).clip(RoundedCornerShape(Tokens.radiusTile)))
            } else {
                GlyphTile(52.dp, "♪")
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BasicText(info.title, style = Ember.type.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                BasicText(info.artist, style = Ember.type.caption, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Transport("‹", watcher::previous)
            Transport(if (info.playing) "❚❚" else "▶", watcher::togglePlay, emphasised = true)
            Transport("›", watcher::next)
        }
    }
}

@Composable
private fun Transport(glyph: String, onClick: () -> Unit, emphasised: Boolean = false) {
    val palette = Ember.palette
    Box(
        Modifier.size(38.dp).clip(RoundedCornerShape(percent = 50)).background(if (emphasised) palette.accentFill else palette.surface07).pressable(onClick),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(glyph, style = Ember.type.label.copy(color = if (emphasised) palette.accent else palette.text))
    }
}
