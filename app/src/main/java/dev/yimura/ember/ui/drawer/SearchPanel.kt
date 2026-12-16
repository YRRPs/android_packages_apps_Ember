package dev.yimura.ember.ui.drawer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.ImageBitmap
import dev.yimura.ember.apps.AppEntry
import dev.yimura.ember.search.Search
import dev.yimura.ember.search.SearchResult
import dev.yimura.ember.ui.theme.Ember
import dev.yimura.ember.ui.theme.Tokens

/**
 * The command window: one field, one list. Apps are matched as you type, and an
 * arithmetic expression becomes a calculator row on top. Arrow keys move the
 * selection and Enter runs it, so it works the same with a keyboard attached.
 */
@Composable
fun SearchPanel(
    apps: List<AppEntry>,
    pins: Set<String>,
    icon: (AppEntry) -> ImageBitmap?,
    actions: AppActions,
    onCopy: (String) -> Unit,
    onClose: () -> Unit,
    focusOnShow: Boolean,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableIntStateOf(0) }
    var menuFor by remember { mutableStateOf<AppEntry?>(null) }
    val results = remember(query, apps) { Search.run(query, apps) }
    val index = selected.coerceIn(0, (results.size - 1).coerceAtLeast(0))
    val run: (SearchResult) -> Unit = { result -> runResult(result, actions, onCopy, onClose) }

    Column(
        modifier = modifier.onPreviewKeyEvent { event ->
            handleKey(event.type, event.key, results.size, index, { selected = it }, { results.getOrNull(index)?.let(run) }, onClose)
        },
    ) {
        SearchField(query, { query = it; selected = 0 }, focusOnShow)
        ResultList(results, index, pins, icon, run, { menuFor = it }, Modifier.weight(1f))
    }
    menuFor?.let { app -> AppMenu(app, app.key in pins, actions, onDismiss = { menuFor = null }) }
}

private fun runResult(result: SearchResult, actions: AppActions, onCopy: (String) -> Unit, onClose: () -> Unit) {
    when (result) {
        is SearchResult.App -> actions.launch(result.entry)
        is SearchResult.Calculation -> onCopy(result.value)
    }
    onClose()
}

/** Returns true when the key was ours; the arrow, Enter and Escape handling lives here, off the composable. */
private fun handleKey(
    type: KeyEventType,
    key: Key,
    count: Int,
    index: Int,
    select: (Int) -> Unit,
    run: () -> Unit,
    close: () -> Unit,
): Boolean {
    if (type != KeyEventType.KeyDown) return false
    return when (key) {
        Key.DirectionDown -> true.also { select((index + 1).coerceAtMost(count - 1)) }
        Key.DirectionUp -> true.also { select((index - 1).coerceAtLeast(0)) }
        Key.Enter, Key.NumPadEnter -> true.also { run() }
        Key.Escape -> true.also { close() }
        else -> false
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit, focusOnShow: Boolean) {
    val palette = Ember.palette
    val focus = remember { FocusRequester() }
    LaunchedEffect(focusOnShow) { if (focusOnShow) focus.requestFocus() }
    val shape = RoundedCornerShape(Tokens.radiusRow)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(shape)
            .background(palette.surface07)
            .border(1.dp, palette.hairline, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BasicText("/", style = Ember.type.field.copy(color = palette.accent))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) BasicText("Search apps, or type 12*4", style = Ember.type.field.copy(color = palette.text3))
            BasicTextField(
                value = query,
                onValueChange = onChange,
                singleLine = true,
                textStyle = Ember.type.field,
                cursorBrush = SolidColor(palette.accent),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        }
    }
}

@Composable
private fun ResultList(
    results: List<SearchResult>,
    selected: Int,
    pins: Set<String>,
    icon: (AppEntry) -> ImageBitmap?,
    run: (SearchResult) -> Unit,
    onMenu: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = rememberLazyListState()
    LaunchedEffect(selected) { if (results.isNotEmpty()) state.animateScrollToItem(selected) }
    if (results.isEmpty()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            BasicText("No results", style = Ember.type.caption.copy(color = Ember.palette.text3), modifier = Modifier.padding(top = 24.dp))
        }
        return
    }
    LazyColumn(modifier = modifier, state = state, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        itemsIndexed(results, key = { _, r -> r.key }) { i, result ->
            when (result) {
                is SearchResult.App -> ResultRow(
                    title = result.entry.label,
                    subtitle = if (result.entry.key in pins) "Application · pinned" else "Application",
                    selected = i == selected,
                    verb = "open",
                    onClick = { run(result) },
                    onLongClick = { onMenu(result.entry) },
                    icon = icon(result.entry),
                )
                is SearchResult.Calculation -> ResultRow(
                    title = "= ${result.value}",
                    subtitle = result.expression,
                    selected = i == selected,
                    verb = "copy",
                    onClick = { run(result) },
                    onLongClick = {},
                    glyph = "=",
                )
            }
        }
    }
}
