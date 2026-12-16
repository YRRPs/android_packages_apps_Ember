package dev.yimura.ember.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import dev.yimura.ember.apps.AppEntry
import dev.yimura.ember.apps.Pins
import dev.yimura.ember.layout.FoldLayout
import dev.yimura.ember.layout.Hinge
import dev.yimura.ember.layout.HomeLayout
import dev.yimura.ember.ui.drawer.AppActions
import dev.yimura.ember.ui.drawer.MenuItem
import dev.yimura.ember.ui.drawer.SearchPanel
import dev.yimura.ember.ui.theme.Ember
import dev.yimura.ember.ui.theme.Tokens
import dev.yimura.ember.ui.theme.glass

/** Everything the home screen reads and every action it can take, so the UI holds no system calls. */
class HomeModel(
    val apps: List<AppEntry>,
    val pins: List<String>,
    val icon: (AppEntry) -> ImageBitmap?,
    val actions: AppActions,
    val onCopy: (String) -> Unit,
    val onWallpaper: () -> Unit,
    val onSettings: () -> Unit,
)

private const val OVERLAY_ALPHA = 0.96f

private val SwipeUpThreshold = (-40).dp

/** The home screen: picks its arrangement from the window width and the hinge. */
@Composable
fun HomeScreen(model: HomeModel, hinge: Hinge?, modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical)),
    ) {
        when (val layout = FoldLayout.choose(maxWidth.value, hinge)) {
            HomeLayout.Compact -> CompactHome(model)
            is HomeLayout.TwoPane -> TwoPaneHome(model, layout)
            is HomeLayout.Tabletop -> TabletopHome(model, layout)
        }
    }
}

@Composable
private fun pinnedApps(model: HomeModel): List<AppEntry> {
    val byKey = model.apps.associateBy { it.key }
    return model.pins.take(Pins.DOCK_SIZE).mapNotNull { byKey[it] }
}

/** The cover screen: clock on top, dock at the bottom, the search panel slides over on demand. */
@Composable
private fun CompactHome(model: HomeModel) {
    var open by remember { mutableStateOf(false) }
    var focus by remember { mutableStateOf(false) }
    BackHandler(enabled = open) { open = false }
    HomeSurface(model, onSwipeUp = { open = true; focus = false }) {
        Column(Modifier.fillMaxSize().padding(bottom = 16.dp)) {
            ClockCard(Modifier.padding(top = 48.dp))
            Box(Modifier.weight(1f))
            Dock(pinnedApps(model), model.icon, model.actions, { open = true; focus = true }, Modifier.align(Alignment.CenterHorizontally))
        }
        if (open) {
            // Over the home content, so nearly opaque: the clock must not show through the rows.
            PanelCard(model, focus, { open = false }, Modifier.fillMaxSize().padding(12.dp), alpha = OVERLAY_ALPHA)
        }
    }
}

/** The inner screen: home on one side of the hinge, the search panel always open on the other. */
@Composable
private fun TwoPaneHome(model: HomeModel, layout: HomeLayout.TwoPane) {
    HomeSurface(model, onSwipeUp = {}) {
        Row(Modifier.fillMaxSize()) {
            Column(Modifier.width(layout.splitDp.dp).fillMaxHeight().padding(bottom = 20.dp)) {
                ClockCard(Modifier.padding(top = 56.dp))
                Box(Modifier.weight(1f))
                Dock(pinnedApps(model), model.icon, model.actions, {}, Modifier.align(Alignment.CenterHorizontally))
            }
            Box(Modifier.width(layout.gapDp.dp))
            PanelCard(model, focusOnShow = false, onClose = {}, Modifier.weight(1f).fillMaxHeight().padding(16.dp))
        }
    }
}

/** Half-open: the clock stays above the hinge, the search panel and dock sit below it. */
@Composable
private fun TabletopHome(model: HomeModel, layout: HomeLayout.Tabletop) {
    HomeSurface(model, onSwipeUp = {}) {
        Box(Modifier.fillMaxSize()) {
            ClockCard(Modifier.align(Alignment.BottomStart).padding(bottom = 24.dp).height(layout.hingeTopDp.dp))
            Column(Modifier.align(Alignment.BottomCenter).fillMaxHeight().offset(y = layout.hingeBottomDp.dp).padding(12.dp)) {
                PanelCard(model, focusOnShow = false, onClose = {}, Modifier.weight(1f))
                Dock(pinnedApps(model), model.icon, model.actions, {}, Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp))
            }
        }
    }
}

@Composable
private fun PanelCard(
    model: HomeModel,
    focusOnShow: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    alpha: Float = Tokens.GLASS_ALPHA_PANEL,
) {
    val shape = RoundedCornerShape(Tokens.radiusWindow)
    Box(modifier.glass(Ember.palette, shape, alpha = alpha, elevation = 24.dp).padding(12.dp)) {
        SearchPanel(
            apps = model.apps,
            pins = model.pins.toSet(),
            icon = model.icon,
            actions = model.actions,
            onCopy = model.onCopy,
            onClose = onClose,
            focusOnShow = focusOnShow,
        )
    }
}

/** The empty wallpaper area: swipe up to open search, long-press for the wallpaper and settings. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeSurface(model: HomeModel, onSwipeUp: () -> Unit, content: @Composable () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val threshold = with(androidx.compose.ui.platform.LocalDensity.current) { SwipeUpThreshold.toPx() }
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                var total = 0f
                detectVerticalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = { if (total < threshold) onSwipeUp() },
                ) { _, delta -> total += delta }
            }
            .combinedClickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}, onLongClick = { menu = true }),
    ) {
        content()
        if (menu) HomeMenu(model, onDismiss = { menu = false })
    }
}

@Composable
private fun HomeMenu(model: HomeModel, onDismiss: () -> Unit) {
    val shape = RoundedCornerShape(Tokens.radiusMenu)
    Popup(alignment = Alignment.Center, onDismissRequest = onDismiss) {
        Column(Modifier.width(220.dp).glass(Ember.palette, shape, alpha = 0.92f, elevation = 24.dp).padding(6.dp)) {
            MenuItem("Wallpaper") { model.onWallpaper(); onDismiss() }
            MenuItem("System settings") { model.onSettings(); onDismiss() }
        }
    }
}
