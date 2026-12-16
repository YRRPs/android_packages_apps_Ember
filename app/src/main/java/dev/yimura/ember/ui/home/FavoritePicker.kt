package dev.yimura.ember.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yimura.ember.apps.AppEntry
import dev.yimura.ember.apps.Pins
import dev.yimura.ember.ui.drawer.AppActions
import dev.yimura.ember.ui.drawer.AppIcon
import dev.yimura.ember.ui.drawer.GridData
import dev.yimura.ember.ui.theme.Ember
import dev.yimura.ember.ui.theme.Tokens
import dev.yimura.ember.ui.theme.glass
import dev.yimura.ember.ui.theme.pressable
import dev.yimura.ember.widgets.PageChip

private const val PICKER_COLUMNS = 4

/** A sheet of every app where a tap adds or removes a favorite; chosen apps carry the accent ring. */
@Composable
fun FavoritePicker(data: GridData, actions: AppActions, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(Tokens.radiusWindow)
    val apps = remember(data.apps) { data.apps.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label }) }
    Column(
        modifier.glass(Ember.palette, shape, alpha = Tokens.GLASS_ALPHA_SHEET, elevation = 24.dp).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BasicText("FAVORITES  ${data.favorites.size}/${Pins.FAVORITES_SIZE}", style = Ember.type.section, modifier = Modifier.weight(1f))
            PageChip("done", lit = true, onClick = onClose)
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(PICKER_COLUMNS),
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(apps, key = { it.key }) { app -> PickerCell(app, app.key in data.favorites, data, actions) }
        }
    }
}

@Composable
private fun PickerCell(app: AppEntry, chosen: Boolean, data: GridData, actions: AppActions) {
    val palette = Ember.palette
    val ring = RoundedCornerShape(Tokens.radiusRow)
    Column(
        Modifier
            .fillMaxWidth()
            .background(if (chosen) palette.accentFill else Color.Transparent, ring)
            .border(1.dp, if (chosen) palette.accentBorder else Color.Transparent, ring)
            .pressable({ actions.toggleFavorite(app) })
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AppIcon(data.icon(app), 52.dp, badge = 0)
        BasicText(
            app.label,
            style = Ember.type.tileLabel.copy(textAlign = TextAlign.Center),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
