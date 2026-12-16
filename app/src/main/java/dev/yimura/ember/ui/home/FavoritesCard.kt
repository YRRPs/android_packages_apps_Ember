package dev.yimura.ember.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.yimura.ember.apps.AppEntry
import dev.yimura.ember.ui.drawer.AppActions
import dev.yimura.ember.ui.drawer.AppTile
import dev.yimura.ember.ui.drawer.GridData
import dev.yimura.ember.ui.theme.Ember
import dev.yimura.ember.widgets.PageChip

private val CellWidth = 76.dp
private const val MIN_COLUMNS = 3
private const val MAX_COLUMNS = 6

/**
 * The favorites: the apps you reach for most, as a grid of icons in a glass card.
 * It sits first on the home page; add and remove from here or from any app's menu.
 */
@Composable
fun FavoritesCard(
    favorites: List<AppEntry>,
    data: GridData,
    actions: AppActions,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HomeCard("favorites", modifier) {
        if (favorites.isEmpty()) {
            BasicText("Add the apps you use most. They stay here, one tap away.", style = Ember.type.caption)
        } else {
            FavoritesGrid(favorites, data, actions)
        }
        PageChip(if (favorites.isEmpty()) "add" else "edit", lit = false, onClick = onEdit)
    }
}

@Composable
private fun FavoritesGrid(favorites: List<AppEntry>, data: GridData, actions: AppActions) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = (maxWidth / CellWidth).toInt().coerceIn(MIN_COLUMNS, MAX_COLUMNS)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            favorites.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { app -> FavoriteCell(app, data, actions, Modifier.weight(1f)) }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun FavoriteCell(app: AppEntry, data: GridData, actions: AppActions, modifier: Modifier) {
    AppTile(
        app = app,
        icon = data.icon(app),
        badge = data.badges[app.packageName] ?: 0,
        pinned = app.key in data.pins,
        favorite = true,
        actions = actions,
        iconSize = 52.dp,
        modifier = modifier,
    )
}
