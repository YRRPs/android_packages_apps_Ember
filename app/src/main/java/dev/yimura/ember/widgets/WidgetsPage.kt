package dev.yimura.ember.widgets

import android.appwidget.AppWidgetHostView
import android.os.Bundle
import android.util.SizeF
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import dev.yimura.ember.ui.home.HomeCard
import dev.yimura.ember.ui.theme.Ember
import dev.yimura.ember.ui.theme.Tokens
import dev.yimura.ember.ui.theme.pressable

private val MinWidgetHeight = 96.dp
private val MaxWidgetHeight = 420.dp

/** The second home page: the user's Android widgets, stacked, with add and edit controls. */
@Composable
fun WidgetsPage(controller: WidgetController, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val ids by controller.ids.collectAsState()
    var editing by remember { mutableStateOf(false) }
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HomeCard("widgets") {
            if (ids.isEmpty()) BasicText("No widgets yet. Tap add to pick one.", style = Ember.type.caption)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PageChip("add", lit = false, onClick = onAdd)
                if (ids.isNotEmpty()) PageChip(if (editing) "done" else "edit", lit = editing) { editing = !editing }
            }
        }
        ids.forEach { id -> WidgetCell(controller, id, editing) }
    }
}

@Composable
private fun WidgetCell(controller: WidgetController, id: Int, editing: Boolean) {
    val info = controller.infoFor(id)
    if (info == null) {
        // The provider's app is gone; drop the stale id once, not on every recomposition.
        LaunchedEffect(id) { controller.remove(id) }
        return
    }
    val density = LocalDensity.current
    val height = with(density) { info.minHeight.toDp() }.coerceIn(MinWidgetHeight, MaxWidgetHeight)
    BoxWithConstraints(Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(Tokens.radiusCard))) {
        val width = maxWidth
        AndroidView(
            factory = { controller.createView(id) ?: View(it) },
            update = { view -> (view as? AppWidgetHostView)?.hintSize(width, height) },
            modifier = Modifier.fillMaxWidth().height(height),
        )
        if (editing) RemoveButton(Modifier.align(Alignment.TopEnd).padding(8.dp)) { controller.remove(id) }
    }
}

/** Tells the widget how much room it has, so it picks the right layout. */
private fun AppWidgetHostView.hintSize(width: Dp, height: Dp) {
    updateAppWidgetSize(Bundle(), listOf(SizeF(width.value, height.value)))
}

@Composable
private fun RemoveButton(modifier: Modifier, onClick: () -> Unit) {
    val palette = Ember.palette
    Box(
        modifier.size(30.dp).clip(RoundedCornerShape(percent = 50)).background(palette.glassBase.copy(alpha = 0.85f)).pressable(onClick),
        contentAlignment = Alignment.Center,
    ) {
        BasicText("×", style = Ember.type.label.copy(color = palette.accent))
    }
}

@Composable
internal fun PageChip(label: String, lit: Boolean, onClick: () -> Unit) {
    val palette = Ember.palette
    BasicText(
        label,
        style = Ember.type.caption.copy(color = if (lit) palette.accent else palette.text2),
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(if (lit) palette.accentFill else palette.surface07)
            .pressable(onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    )
}
