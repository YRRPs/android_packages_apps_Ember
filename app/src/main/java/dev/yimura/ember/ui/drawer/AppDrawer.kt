package dev.yimura.ember.ui.drawer

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import dev.yimura.ember.search.Search
import dev.yimura.ember.search.SearchResult
import dev.yimura.ember.ui.theme.Ember
import dev.yimura.ember.ui.theme.Motion
import dev.yimura.ember.ui.theme.pressable

/**
 * The command window as a drawer: provider chips on top, then either the app grid
 * (nothing typed) or ranked results (something typed), and the search field at the
 * bottom. Arrow keys move the selection and Enter runs it, so it works with a keyboard.
 */
@Composable
fun AppDrawer(
    data: GridData,
    env: DrawerEnv,
    onClose: () -> Unit,
    focusOnShow: Boolean,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    var provider by remember { mutableStateOf(Search.Provider.All) }
    var selected by remember { mutableIntStateOf(0) }
    val results = remember(query, provider, data.apps) { Search.run(query, data.apps, provider) }
    val index = selected.coerceIn(0, (results.size - 1).coerceAtLeast(0))
    val showGrid = query.isBlank() && provider != Search.Provider.Settings
    val run: (SearchResult) -> Unit = { result -> runResult(result, env, onClose) }
    val keys = KeyActions(
        count = results.size,
        index = index,
        select = { selected = it },
        run = { results.getOrNull(index)?.let(run) },
        close = { if (query.isEmpty()) onClose() else query = "" },
    )

    Column(modifier.onPreviewKeyEvent { handleKey(it.type, it.key, keys) }, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ProviderChips(provider) { provider = it; selected = 0 }
        if (showGrid) {
            AppGrid(data, env.actions, Modifier.weight(1f))
        } else {
            ResultList(results, index, data, env, run, Modifier.weight(1f))
        }
        SearchField(query, { query = it; selected = 0 }, focusOnShow, onSubmit = { results.getOrNull(index)?.let(run) })
    }
}

private fun runResult(result: SearchResult, env: DrawerEnv, onClose: () -> Unit) {
    when (result) {
        is SearchResult.App -> env.actions.launch(result.entry)
        is SearchResult.Calculation -> env.copy(result.value)
        is SearchResult.Setting -> env.openSetting(result.entry)
        is SearchResult.Web -> env.openWeb(result.query)
    }
    onClose()
}

/** Everything the key handler may do, so [handleKey] stays a small pure mapping. */
private class KeyActions(
    val count: Int,
    val index: Int,
    val select: (Int) -> Unit,
    val run: () -> Unit,
    val close: () -> Unit,
)

/** Returns true when the key was ours: arrows move, Enter runs, Escape clears or closes. */
private fun handleKey(type: KeyEventType, key: Key, actions: KeyActions): Boolean {
    if (type != KeyEventType.KeyDown) return false
    return when (key) {
        Key.DirectionDown -> true.also { actions.select((actions.index + 1).coerceAtMost(actions.count - 1)) }
        Key.DirectionUp -> true.also { actions.select((actions.index - 1).coerceAtLeast(0)) }
        Key.Enter, Key.NumPadEnter -> true.also { actions.run() }
        Key.Escape -> true.also { actions.close() }
        else -> false
    }
}

@Composable
private fun ProviderChips(selected: Search.Provider, onSelect: (Search.Provider) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Search.Provider.entries.forEach { provider ->
            Chip(provider.label, provider == selected) { onSelect(provider) }
        }
    }
}

@Composable
private fun Chip(label: String, active: Boolean, onClick: () -> Unit) {
    val palette = Ember.palette
    val shape = RoundedCornerShape(percent = 50)
    val fill by animateColorAsState(if (active) palette.accentFill else palette.surface07, tween(Motion.COLOR_MS), label = "chipFill")
    val line by animateColorAsState(if (active) palette.accentBorder else palette.hairline, tween(Motion.COLOR_MS), label = "chipLine")
    BasicText(
        label,
        style = Ember.type.caption.copy(color = if (active) palette.accent else palette.text2),
        modifier = Modifier
            .clip(shape)
            .background(fill)
            .border(1.dp, line, shape)
            .pressable(onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    )
}
