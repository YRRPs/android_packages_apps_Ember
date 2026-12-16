package dev.yimura.ember.ui.drawer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import dev.yimura.ember.apps.AppEntry
import dev.yimura.ember.ui.theme.Ember
import dev.yimura.ember.ui.theme.Tokens
import dev.yimura.ember.ui.theme.glass

/** What the launcher can do to an app; the UI calls these and never touches the system itself. */
class AppActions(
    val launch: (AppEntry) -> Unit,
    val togglePin: (AppEntry) -> Unit,
    val showInfo: (AppEntry) -> Unit,
    val uninstall: (AppEntry) -> Unit,
)

/** The long-press menu for one app. Dismisses on any choice or an outside tap. */
@Composable
fun AppMenu(app: AppEntry, pinned: Boolean, actions: AppActions, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val palette = Ember.palette
    val shape = RoundedCornerShape(Tokens.radiusMenu)
    Popup(alignment = Alignment.Center, onDismissRequest = onDismiss) {
        Column(
            modifier = modifier
                .width(220.dp)
                .glass(palette, shape, alpha = 0.92f, elevation = 24.dp)
                .padding(6.dp),
        ) {
            MenuItem(if (pinned) "Unpin" else "Pin to dock") { actions.togglePin(app); onDismiss() }
            MenuItem("App info") { actions.showInfo(app); onDismiss() }
            MenuItem("Uninstall") { actions.uninstall(app); onDismiss() }
        }
    }
}

@Composable
internal fun MenuItem(label: String, onClick: () -> Unit) {
    BasicText(
        label,
        style = Ember.type.label,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
    )
}
