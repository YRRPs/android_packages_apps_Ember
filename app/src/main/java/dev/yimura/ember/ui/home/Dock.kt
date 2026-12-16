package dev.yimura.ember.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yimura.ember.apps.AppEntry
import dev.yimura.ember.ui.drawer.AppActions
import dev.yimura.ember.ui.drawer.AppIcon
import dev.yimura.ember.ui.drawer.AppMenu
import dev.yimura.ember.ui.drawer.GridData
import dev.yimura.ember.ui.theme.Ember
import dev.yimura.ember.ui.theme.PillShape
import dev.yimura.ember.ui.theme.Tokens
import dev.yimura.ember.ui.theme.glass
import dev.yimura.ember.ui.theme.pressable

private val DockPadding = 12.dp
private val SlotGap = 12.dp
private val MaxSlot = 52.dp

/**
 * The floating pill at the bottom: the search button, then the pinned apps. It is
 * the same fully rounded glass island as the desktop bar, and its icons shrink to
 * fit a narrow pane.
 */
@Composable
fun Dock(
    pinned: List<AppEntry>,
    data: GridData,
    actions: AppActions,
    onSearch: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.padding(horizontal = 8.dp)) {
        val size = slotSize(maxWidth, slots = pinned.size + (if (onSearch != null) 1 else 0))
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .glass(Ember.palette, PillShape, alpha = Ember.glassAlpha(Tokens.GLASS_ALPHA_BAR))
                .padding(horizontal = DockPadding, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(SlotGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onSearch != null) SearchButton(size, onSearch)
            pinned.forEach { app -> DockSlot(app, size, data, actions) }
        }
    }
}

/** One pinned app; its menu opens beside this icon. */
@Composable
private fun DockSlot(app: AppEntry, size: Dp, data: GridData, actions: AppActions) {
    var menu by remember { mutableStateOf(false) }
    Box {
        AppIcon(
            icon = data.icon(app),
            size = size,
            badge = data.badges[app.packageName] ?: 0,
            modifier = Modifier.pressable({ actions.launch(app) }, { menu = true }),
        )
        if (menu) AppMenu(app, pinned = true, favorite = app.key in data.favorites, actions = actions, onDismiss = { menu = false })
    }
}

/** The icon size that fits [slots] across [available], never above the roomy default. */
private fun slotSize(available: Dp, slots: Int): Dp {
    val chrome = DockPadding * 2 + SlotGap * (slots - 1)
    return ((available - chrome) / slots).coerceIn(0.dp, MaxSlot)
}

@Composable
private fun SearchButton(size: Dp, onClick: () -> Unit) {
    val palette = Ember.palette
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(palette.accentFill)
            .pressable(onClick),
        contentAlignment = Alignment.Center,
    ) {
        BasicText("/", style = Ember.type.title.copy(color = palette.accent))
    }
}
