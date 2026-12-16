package dev.yimura.ember.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yimura.ember.system.BatteryState
import dev.yimura.ember.system.SignalLevel
import dev.yimura.ember.system.Signals
import dev.yimura.ember.ui.theme.Ember
import dev.yimura.ember.ui.theme.Motion
import dev.yimura.ember.ui.theme.Tokens
import dev.yimura.ember.ui.theme.pressable
import java.time.format.DateTimeFormatter

private val ClockFormat = DateTimeFormatter.ofPattern("HH:mm")
private const val MAX_NOTIFICATION_ICONS = 4

/** What the status pill shows besides the clock. */
class StatusData(
    val battery: State<BatteryState>,
    val signals: State<Signals>,
    /** Short labels of the toggles that are on and worth a mark: mute, flight, bt. */
    val marks: List<String>,
    /** Icons of apps with notifications; more than [MAX_NOTIFICATION_ICONS] show a count. */
    val notificationIcons: List<ImageBitmap?>,
)

/**
 * The home screen's own status bar, after the shell's "full" bar: welded to the top
 * edge, full width, in the place the system bar would sit. The clock is on the left,
 * notification icons next to it, and the radios and battery on the right. Tap pulls
 * the shade; long-press opens Ember's settings.
 */
@Composable
fun StatusBar(data: StatusData, height: Dp, onTap: () -> Unit, onLongPress: () -> Unit, modifier: Modifier = Modifier) {
    val palette = Ember.palette
    val now by rememberMinute()
    Row(
        modifier
            .fillMaxWidth()
            .height(height)
            .shadow(4.dp, ambientColor = palette.shadow, spotColor = palette.shadow)
            .background(palette.glassBase.copy(alpha = Ember.glassAlpha(Tokens.GLASS_ALPHA_BAR)))
            .drawBehind { drawLine(palette.hairlineStrong, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) }
            .pressable(onTap, onLongPress)
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BasicText(now.format(ClockFormat), style = Ember.type.label.copy(color = palette.text))
        NotificationIcons(data.notificationIcons)
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            Radios(data)
        }
    }
}

@Composable
private fun NotificationIcons(icons: List<ImageBitmap?>) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        icons.take(MAX_NOTIFICATION_ICONS).forEach { icon ->
            if (icon != null) Image(icon, null, Modifier.size(16.dp))
        }
        val extra = icons.size - MAX_NOTIFICATION_ICONS
        if (extra > 0) BasicText("+$extra", style = Ember.type.caption)
    }
}

@Composable
private fun Radios(data: StatusData) {
    val palette = Ember.palette
    Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
        data.marks.forEach { BasicText(it, style = Ember.type.caption.copy(color = palette.accent)) }
        data.signals.value.cellular?.let { SignalBars(it, palette.text) }
        data.signals.value.wifi?.let { WifiGlyph(it, palette.text) }
        BatteryGlyph(data.battery.value, palette.text, palette.accent)
    }
}

/** Four rising bars, the first [level] drawn solid. */
@Composable
private fun SignalBars(level: Int, ink: Color) {
    Canvas(Modifier.size(width = 14.dp, height = 11.dp)) {
        val barWidth = size.width / (SignalLevel.MAX * 2 - 1)
        repeat(SignalLevel.MAX) { index ->
            val barHeight = size.height * (index + 1) / SignalLevel.MAX
            drawRoundRect(
                color = if (index < level) ink else ink.copy(alpha = 0.28f),
                topLeft = Offset(index * barWidth * 2, size.height - barHeight),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2),
            )
        }
    }
}

/** A dot with up to three arcs above it; [level] of 4 lights all three. */
@Composable
private fun WifiGlyph(level: Int, ink: Color) {
    Canvas(Modifier.size(width = 15.dp, height = 11.dp)) {
        val lit = (level - 1).coerceIn(0, 3)
        drawCircle(ink, radius = 1.6.dp.toPx(), center = Offset(size.width / 2, size.height - 1.6.dp.toPx()))
        repeat(3) { arc -> drawWifiArc(arc, if (arc < lit) ink else ink.copy(alpha = 0.28f)) }
    }
}

private fun DrawScope.drawWifiArc(index: Int, color: Color) {
    val radius = (index + 1) * size.height / 3.4f
    val center = Offset(size.width / 2, size.height - 1.6.dp.toPx())
    drawArc(
        color = color,
        startAngle = -135f,
        sweepAngle = 90f,
        useCenter = false,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = Size(radius * 2, radius * 2),
        style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
    )
}

/** A battery outline filled to the charge, with the percentage beside it. */
@Composable
private fun BatteryGlyph(state: BatteryState, ink: Color, accent: Color) {
    if (state.percent < 0) return
    val low = state.percent <= LOW_BATTERY && !state.charging
    val fill by animateColorAsState(if (low) accent else ink, tween(Motion.COLOR_MS), label = "batteryFill")
    val width by animateDpAsState(BODY_WIDTH * state.percent / 100, Motion.settle(), label = "batteryLevel")
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(width = BODY_WIDTH + 3.dp, height = 11.dp)) {
            val body = BODY_WIDTH.toPx()
            val outline = ink.copy(alpha = 0.4f)
            drawRoundRect(outline, size = Size(body, size.height), cornerRadius = CornerRadius(3.dp.toPx()), style = Stroke(1.dp.toPx()))
            drawRoundRect(fill, topLeft = Offset(1.5.dp.toPx(), 1.5.dp.toPx()), size = Size((width.toPx() - 3.dp.toPx()).coerceAtLeast(0f), size.height - 3.dp.toPx()), cornerRadius = CornerRadius(1.5.dp.toPx()))
            drawRoundRect(outline, topLeft = Offset(body + 0.5.dp.toPx(), size.height / 3), size = Size(1.5.dp.toPx(), size.height / 3), cornerRadius = CornerRadius(1.dp.toPx()))
        }
        BasicText(if (state.charging) "⚡${state.percent}" else "${state.percent}", style = Ember.type.caption.copy(color = ink))
    }
}

private val BODY_WIDTH = 22.dp
private const val LOW_BATTERY = 15

/** Page pips: a dot per page, with the current one stretched into an accent pill. */
@Composable
fun PagePips(page: Int, count: Int, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { Pip(active = it == page) }
    }
}

@Composable
private fun Pip(active: Boolean) {
    val palette = Ember.palette
    val width by animateDpAsState(if (active) 18.dp else 6.dp, Motion.settle(), label = "pipWidth")
    val color by animateColorAsState(if (active) palette.accent else palette.text.copy(alpha = 0.28f), tween(Motion.COLOR_MS), label = "pipColor")
    Row(Modifier.size(width, 6.dp).clip(RoundedCornerShape(Tokens.radiusPip)).background(color)) {}
}
