package dev.yimura.ember.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import dev.yimura.ember.apps.AppEntry
import dev.yimura.ember.ui.drawer.AppActions
import dev.yimura.ember.ui.drawer.AppMenu
import dev.yimura.ember.ui.drawer.IconTile
import dev.yimura.ember.ui.theme.Ember
import dev.yimura.ember.ui.theme.PillShape
import dev.yimura.ember.ui.theme.Tokens
import dev.yimura.ember.ui.theme.glass

/**
 * The floating pill at the bottom: the search button, then the pinned apps.
 * It is the same fully rounded glass island as the desktop bar.
 */
@Composable
fun Dock(
    pinned: List<AppEntry>,
    icon: (AppEntry) -> ImageBitmap?,
    actions: AppActions,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuFor by remember { mutableStateOf<AppEntry?>(null) }
    Row(
        modifier = modifier
            .glass(Ember.palette, PillShape, alpha = Tokens.GLASS_ALPHA_BAR)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SearchButton(onSearch)
        pinned.forEach { app ->
            DockIcon(icon(app), onClick = { actions.launch(app) }, onLongClick = { menuFor = app })
        }
    }
    menuFor?.let { AppMenu(it, pinned = true, actions = actions, onDismiss = { menuFor = null }) }
}

@Composable
private fun SearchButton(onClick: () -> Unit) {
    val palette = Ember.palette
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(palette.accentFill)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        BasicText("/", style = Ember.type.title.copy(color = palette.accent))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockIcon(icon: ImageBitmap?, onClick: () -> Unit, onLongClick: () -> Unit) {
    IconTile(
        size = 48.dp,
        icon = icon,
        modifier = Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick),
    )
}
