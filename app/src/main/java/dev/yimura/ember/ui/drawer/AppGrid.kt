package dev.yimura.ember.ui.drawer

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope

import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.yimura.ember.apps.AlphaIndex
import dev.yimura.ember.apps.AppEntry
import dev.yimura.ember.ui.theme.Ember
import kotlinx.coroutines.launch

/** What the grid shows, gathered so call sites stay short. */
class GridData(
    val apps: List<AppEntry>,
    val recents: List<AppEntry>,
    val pins: Set<String>,
    val favorites: Set<String>,
    val badges: Map<String, Int>,
    val icon: (AppEntry) -> ImageBitmap?,
    val columns: Int,
)

private val Alphabet = ('A'..'Z').toList() + AlphaIndex.OTHER

/**
 * Recent apps on top, then every app A to Z. A letter strip on the right edge
 * jumps to a letter and follows a dragging finger.
 */
@Composable
fun AppGrid(data: GridData, actions: AppActions, modifier: Modifier = Modifier) {
    val state = rememberLazyGridState()
    val sorted = remember(data.apps) { data.apps.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label }) }
    val sections = remember(sorted) { AlphaIndex.sections(sorted.map { it.label }) }
    val recents = data.recents.take(data.columns)
    // Grid items before the first app: the two headers and the recents.
    val appsOffset = if (recents.isEmpty()) 1 else recents.size + 2
    val iconSize = 56.dp

    Box(modifier) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(data.columns),
            state = state,
            modifier = Modifier.fillMaxSize().padding(end = SCRUBBER_WIDTH),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (recents.isNotEmpty()) {
                header("RECENT")
                items(recents, key = { "recent:${it.key}" }) { GridTile(it, data, actions, iconSize) }
            }
            header("ALL APPS")
            items(sorted, key = { it.key }) { GridTile(it, data, actions, iconSize) }
        }
        Scrubber(
            sections = sections,
            onJump = { letter -> state.scrollToItem(appsOffset + AlphaIndex.targetFor(letter, sections, sorted.lastIndex)) },
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
}

private fun LazyGridScope.header(title: String) {
    item(span = { GridItemSpan(maxLineSpan) }, key = "header:$title") {
        BasicText(title, style = Ember.type.section, modifier = Modifier.padding(start = 8.dp, top = 6.dp, bottom = 2.dp))
    }
}

@Composable
private fun GridTile(app: AppEntry, data: GridData, actions: AppActions, iconSize: Dp) {
    AppTile(
        app = app,
        icon = data.icon(app),
        badge = data.badges[app.packageName] ?: 0,
        pinned = app.key in data.pins,
        favorite = app.key in data.favorites,
        actions = actions,
        iconSize = iconSize,
    )
}

/** The A–Z strip. A tap or a drag maps the finger's height to a letter. */
@Composable
private fun Scrubber(sections: List<Pair<Char, Int>>, onJump: suspend (Char) -> Unit, modifier: Modifier = Modifier) {
    val palette = Ember.palette
    val scope = rememberCoroutineScope()
    var size by remember { mutableStateOf(IntSize.Zero) }
    var active by remember { mutableStateOf<Char?>(null) }
    val present = remember(sections) { sections.map { it.first }.toSet() }

    fun jumpAt(y: Float) {
        val letter = Alphabet[((y / size.height) * Alphabet.size).toInt().coerceIn(0, Alphabet.lastIndex)]
        if (letter == active) return
        active = letter
        scope.launch { onJump(letter) }
    }

    Column(
        modifier
            .fillMaxHeight(SCRUBBER_HEIGHT)
            .width(SCRUBBER_WIDTH)
            .onSizeChanged { size = it }
            .pointerInput(Unit) { detectTapGestures(onPress = { jumpAt(it.y); tryAwaitRelease(); active = null }) }
            .pointerInput(Unit) {
                detectDragGestures(onDragEnd = { active = null }, onDragCancel = { active = null }) { change, _ ->
                    change.consume()
                    jumpAt(change.position.y)
                }
            },
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Alphabet.forEach { letter ->
            val hot = letter == active
            BasicText(
                letter.toString(),
                style = Ember.type.caption.copy(color = if (hot) palette.accent else if (letter in present) palette.text2 else palette.text.copy(alpha = 0.18f)),
            )
        }
    }
}

private const val SCRUBBER_HEIGHT = 0.7f
private val SCRUBBER_WIDTH = 22.dp
