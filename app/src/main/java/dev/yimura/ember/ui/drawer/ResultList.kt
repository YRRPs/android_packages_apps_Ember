package dev.yimura.ember.ui.drawer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.yimura.ember.apps.AppEntry
import dev.yimura.ember.search.SearchResult
import dev.yimura.ember.search.SettingEntry
import dev.yimura.ember.ui.theme.Ember

/** What a result row can trigger beyond launching an app. */
class DrawerEnv(
    val actions: AppActions,
    val openSetting: (SettingEntry) -> Unit,
    val openWeb: (String) -> Unit,
    val copy: (String) -> Unit,
)

/** The rows for a typed query, with the selected one highlighted. */
@Composable
fun ResultList(
    results: List<SearchResult>,
    selected: Int,
    data: GridData,
    env: DrawerEnv,
    onRun: (SearchResult) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = rememberLazyListState()
    LaunchedEffect(selected) { if (results.isNotEmpty()) state.animateScrollToItem(selected) }
    if (results.isEmpty()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            BasicText("No results", style = Ember.type.caption, modifier = Modifier.padding(top = 24.dp))
        }
        return
    }
    LazyColumn(modifier = modifier, state = state, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        itemsIndexed(results, key = { _, r -> r.key }) { index, result ->
            val isSelected = index == selected
            when (result) {
                is SearchResult.App -> AppResultRow(result.entry, isSelected, data, env) { onRun(result) }
                is SearchResult.Calculation -> ResultRow(
                    title = "= ${result.value}", subtitle = result.expression, selected = isSelected,
                    verb = "copy", onClick = { onRun(result) }, onLongClick = {}, glyph = "=",
                )
                is SearchResult.Setting -> ResultRow(
                    title = result.entry.label, subtitle = "Setting", selected = isSelected,
                    verb = "open", onClick = { onRun(result) }, onLongClick = {}, glyph = "⚙",
                )
                is SearchResult.Web -> ResultRow(
                    title = "Search the web", subtitle = result.query, selected = isSelected,
                    verb = "go", onClick = { onRun(result) }, onLongClick = {}, glyph = "↗",
                )
            }
        }
    }
}

/** An app row; long-press opens the same menu as a grid tile, anchored to the row. */
@Composable
private fun AppResultRow(app: AppEntry, selected: Boolean, data: GridData, env: DrawerEnv, onRun: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Box {
        ResultRow(
            title = app.label,
            subtitle = if (app.key in data.pins) "Application · pinned" else "Application",
            selected = selected,
            verb = "open",
            onClick = onRun,
            onLongClick = { menu = true },
            icon = data.icon(app),
            badge = data.badges[app.packageName] ?: 0,
        )
        if (menu) AppMenu(app, app.key in data.pins, app.key in data.favorites, env.actions, onDismiss = { menu = false })
    }
}
