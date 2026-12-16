package dev.yimura.ember.ui.drawer

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import dev.yimura.ember.apps.AppEntry
import dev.yimura.ember.apps.AppShortcut
import dev.yimura.ember.ui.theme.Ember
import dev.yimura.ember.ui.theme.Tokens
import dev.yimura.ember.ui.theme.glass
import dev.yimura.ember.ui.theme.pressable

/** What the launcher can do to an app; the UI calls these and never touches the system itself. */
class AppActions(
    val launch: (AppEntry) -> Unit,
    val togglePin: (AppEntry) -> Unit,
    val toggleFavorite: (AppEntry) -> Unit,
    val showInfo: (AppEntry) -> Unit,
    val uninstall: (AppEntry) -> Unit,
    val shortcuts: suspend (AppEntry) -> List<AppShortcut>,
    val launchShortcut: (AppShortcut) -> Unit,
)

private val MenuWidth = 236.dp

/**
 * The long-press menu: the app's own shortcuts first, then pin, info and
 * uninstall. It opens beside the icon it belongs to, below it when there is
 * room and above it when not.
 */
@Composable
fun AppMenu(app: AppEntry, pinned: Boolean, favorite: Boolean, actions: AppActions, onDismiss: () -> Unit) {
    val palette = Ember.palette
    val shape = RoundedCornerShape(Tokens.radiusMenu)
    val shortcuts by produceState(emptyList<AppShortcut>(), app.key) { value = actions.shortcuts(app) }
    Popup(
        popupPositionProvider = remember { BesideAnchor(MENU_GAP_PX) },
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Column(
            Modifier
                .width(MenuWidth)
                .glass(palette, shape, alpha = Ember.glassAlpha(0.86f), elevation = 24.dp)
                .padding(6.dp),
        ) {
            shortcuts.forEach { shortcut ->
                ShortcutItem(shortcut) { actions.launchShortcut(shortcut); onDismiss() }
            }
            if (shortcuts.isNotEmpty()) Divider()
            MenuItem(if (favorite) "Remove from favorites" else "Add to favorites") { actions.toggleFavorite(app); onDismiss() }
            MenuItem(if (pinned) "Unpin from dock" else "Pin to dock") { actions.togglePin(app); onDismiss() }
            MenuItem("App info") { actions.showInfo(app); onDismiss() }
            MenuItem("Uninstall") { actions.uninstall(app); onDismiss() }
        }
    }
}

private const val MENU_GAP_PX = 24

/** Places a popup under its anchor, or above it when the screen ends first, clamped to the window's width. */
private class BesideAnchor(private val gap: Int) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val x = (anchorBounds.center.x - popupContentSize.width / 2).coerceIn(gap, (windowSize.width - popupContentSize.width - gap).coerceAtLeast(gap))
        val below = anchorBounds.bottom + gap
        val fitsBelow = below + popupContentSize.height <= windowSize.height - gap
        val y = if (fitsBelow) below else (anchorBounds.top - popupContentSize.height - gap).coerceAtLeast(gap)
        return IntOffset(x, y)
    }
}

@Composable
private fun ShortcutItem(shortcut: AppShortcut, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(Tokens.radiusChip)).pressable(onClick).padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val icon = shortcut.icon
        if (icon != null) Image(icon, null, Modifier.size(20.dp).clip(RoundedCornerShape(6.dp))) else Box(Modifier.size(20.dp))
        BasicText(shortcut.label, style = Ember.type.label, maxLines = 1)
    }
}

@Composable
private fun Divider() {
    Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(1.dp).background(Ember.palette.hairline))
}

@Composable
internal fun MenuItem(label: String, onClick: () -> Unit) {
    BasicText(
        label,
        style = Ember.type.label,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Tokens.radiusChip))
            .pressable(onClick)
            .padding(horizontal = 10.dp, vertical = 11.dp),
    )
}
