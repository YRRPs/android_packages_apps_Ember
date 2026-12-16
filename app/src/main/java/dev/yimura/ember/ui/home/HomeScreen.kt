package dev.yimura.ember.ui.home

import android.appwidget.AppWidgetProviderInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import androidx.compose.ui.window.Popup
import dev.yimura.ember.apps.AppEntry
import dev.yimura.ember.apps.Pins
import dev.yimura.ember.layout.FoldLayout
import dev.yimura.ember.layout.Hinge
import dev.yimura.ember.layout.HomeLayout
import dev.yimura.ember.settings.Columns
import dev.yimura.ember.system.BatteryState
import dev.yimura.ember.system.MediaWatcher
import dev.yimura.ember.system.Toggles
import dev.yimura.ember.ui.drawer.AppDrawer
import dev.yimura.ember.ui.drawer.DrawerEnv
import dev.yimura.ember.ui.drawer.DrawerState
import dev.yimura.ember.ui.drawer.DrawerSurface
import dev.yimura.ember.ui.drawer.GridData
import dev.yimura.ember.ui.drawer.MenuItem
import dev.yimura.ember.ui.drawer.drawerSwipe
import dev.yimura.ember.ui.drawer.rememberDrawerState
import dev.yimura.ember.ui.settings.SettingsModel
import dev.yimura.ember.ui.settings.SettingsScreen
import dev.yimura.ember.ui.theme.Ember
import dev.yimura.ember.ui.theme.Motion
import dev.yimura.ember.ui.theme.Tokens
import dev.yimura.ember.ui.theme.glass
import dev.yimura.ember.widgets.WidgetController
import dev.yimura.ember.widgets.WidgetPicker

/** Everything the home screen reads and every action it can take, so the UI holds no system calls. */
class HomeModel(
    val apps: List<AppEntry>,
    val pins: List<String>,
    val favorites: List<String>,
    val recents: List<String>,
    val badges: Map<String, Int>,
    val icon: (AppEntry) -> ImageBitmap?,
    val env: DrawerEnv,
    val toggles: Toggles,
    val media: MediaWatcher,
    val battery: State<BatteryState>,
    val status: StatusData,
    val widgets: WidgetController,
    val widgetProviders: () -> List<AppWidgetProviderInfo>,
    val addWidget: (AppWidgetProviderInfo) -> Unit,
    val calendarGranted: Boolean,
    val requestCalendar: () -> Unit,
    val settings: SettingsModel,
    val blurEnabled: Boolean,
    val onBlur: (Float) -> Unit,
    val onWallpaper: () -> Unit,
    val onSystemSettings: () -> Unit,
    val onShade: () -> Unit,
    /** Increments each time Home is pressed while Ember is on screen. */
    val homePresses: Int,
)

private enum class Overlay { None, Settings, WidgetPicker, Favorites }

private const val BLUR_RADIUS_PX = 70f
private const val BLUR_STEPS = 8
private const val RESIDENT_BLUR = 0.55f
private const val SWIPE_RANGE = 0.7f
private const val DRAWER_SCRIM = 0.45f

/** The home screen: picks its arrangement from the window width and the hinge. */
@Composable
fun HomeScreen(model: HomeModel, hinge: Hinge?, modifier: Modifier = Modifier) {
    val drawer = rememberDrawerState()
    val pager = rememberPagerState { HOME_PAGE_COUNT }
    var overlay by remember { mutableStateOf(Overlay.None) }
    val palette = Ember.palette
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.32f), Color.Transparent, Color.Black.copy(alpha = 0.38f))))
            .drawBehind { drawRect(palette.glassBase.copy(alpha = DRAWER_SCRIM * drawer.progress.value)) }
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
    ) {
        val layout = FoldLayout.choose(maxWidth.value, hinge)
        val columns = Columns.resolve(model.settings.settings.columns, panelWidth(layout, maxWidth.value))
        val data = remember(model.apps, model.recents, model.pins, model.favorites, model.badges, model.icon, columns) { gridData(model, columns) }
        val range = with(LocalDensity.current) { maxHeight.toPx() * SWIPE_RANGE }
        BlurEffect(model, layout, drawer, overlay != Overlay.None)
        ReturnHome(model.homePresses, drawer, pager) { overlay = Overlay.None }
        BackHandler(enabled = overlay != Overlay.None) { overlay = Overlay.None }
        val drawerOpen by remember { derivedStateOf { drawer.isOpen } }
        BackHandler(enabled = drawerOpen) { drawer.close() }
        val actions = HomeActions(drawer, { overlay = Overlay.Settings }, { overlay = Overlay.WidgetPicker }, { overlay = Overlay.Favorites })
        HomeSurface(model, Modifier.drawerSwipe(drawer, range, model.onShade), actions.openSettings) {
            Column(Modifier.fillMaxSize()) {
                StatusBar(model.status, statusBarHeight(), model.onShade, actions.openSettings)
                Box(Modifier.weight(1f)) {
                    when (layout) {
                        HomeLayout.Compact -> CompactHome(model, data, pager, drawer, actions)
                        is HomeLayout.TwoPane -> TwoPaneHome(model, data, pager, layout, actions)
                        is HomeLayout.Tabletop -> TabletopHome(model, data, pager, layout, actions)
                    }
                }
            }
            OverlayHost(model, data, overlay) { overlay = Overlay.None }
        }
    }
}

/**
 * The height the system status bar would have, so Ember's bar sits exactly there. The
 * system bar is hidden, so ask for its height ignoring visibility, and never go
 * below the camera cutout.
 */
@Composable
@OptIn(ExperimentalLayoutApi::class) // statusBarsIgnoringVisibility: the only way to read the hidden bar's height.
private fun statusBarHeight(): Dp {
    val density = LocalDensity.current
    val insets = WindowInsets.statusBarsIgnoringVisibility.union(WindowInsets.displayCutout)
    return maxOf(with(density) { insets.getTop(density).toDp() }, MIN_STATUS_BAR)
}

private val MIN_STATUS_BAR = 28.dp

/** Pressing Home on the home screen closes whatever is open and goes back to the first page. */
@Composable
private fun ReturnHome(presses: Int, drawer: DrawerState, pager: PagerState, closeOverlay: () -> Unit) {
    LaunchedEffect(presses) {
        if (presses == 0) return@LaunchedEffect
        closeOverlay()
        drawer.close()
        pager.animateScrollToPage(0)
    }
}

/** What the layouts can ask the screen to do. */
private class HomeActions(val drawer: DrawerState, val openSettings: () -> Unit, val openPicker: () -> Unit, val openFavorites: () -> Unit)

/** The width the app grid gets, which decides its column count. */
private fun panelWidth(layout: HomeLayout, windowDp: Float): Float = when (layout) {
    HomeLayout.Compact -> windowDp
    is HomeLayout.TwoPane -> windowDp - layout.splitDp - layout.gapDp
    is HomeLayout.Tabletop -> windowDp
}

internal fun gridData(model: HomeModel, columns: Int): GridData {
    val byKey = model.apps.associateBy { it.key }
    return GridData(
        apps = model.apps,
        recents = model.recents.mapNotNull { byKey[it] },
        pins = model.pins.toSet(),
        favorites = model.favorites.toSet(),
        badges = model.badges,
        icon = model.icon,
        columns = columns,
    )
}

private fun pinnedApps(model: HomeModel): List<AppEntry> {
    val byKey = model.apps.associateBy { it.key }
    return model.pins.take(Pins.DOCK_SIZE).mapNotNull { byKey[it] }
}

/**
 * Sets how much the window blurs the wallpaper: more as the drawer opens, a steady
 * amount when a panel is always on screen, and none on the bare home screen.
 *
 * Changing the blur radius costs the compositor a re-blur and a window transaction,
 * so it moves in [BLUR_STEPS] steps instead of every frame, and this function reads
 * the drawer's progress inside a derived state so the screen does not recompose on
 * every frame of a drag.
 */
@Composable
private fun BlurEffect(model: HomeModel, layout: HomeLayout, drawer: DrawerState, overlayOpen: Boolean) {
    val resident = layout != HomeLayout.Compact
    val overlay = animateFloatAsState(if (overlayOpen) 1f else 0f, Motion.settle(), label = "overlayBlur")
    val step by remember(model.blurEnabled, resident) {
        derivedStateOf {
            val level = maxOf(if (resident) RESIDENT_BLUR else 0f, drawer.progress.value, overlay.value)
            if (model.blurEnabled) (level * BLUR_STEPS).roundToInt() else 0
        }
    }
    LaunchedEffect(step) { model.onBlur(step * BLUR_RADIUS_PX / BLUR_STEPS) }
}

@Composable
private fun CompactHome(model: HomeModel, data: GridData, pager: PagerState, drawer: DrawerState, actions: HomeActions) {
    val fade = Modifier.graphicsLayer { alpha = 1f - drawer.progress.value }
    Column(Modifier.fillMaxSize()) {
        HomePages(model, pager, actions.openPicker, actions.openFavorites, Modifier.weight(1f).then(fade))
        PagePips(pager.currentPage, HOME_PAGE_COUNT, Modifier.align(Alignment.CenterHorizontally).padding(vertical = 10.dp).then(fade))
        Dock(pinnedApps(model), data, model.env.actions, { drawer.open(focus = true) }, Modifier.align(Alignment.CenterHorizontally).padding(bottom = 16.dp).then(fade))
    }
    DrawerSurface(drawer) {
        AppDrawer(data, model.env, onClose = { drawer.close() }, focusOnShow = drawer.focusOnShow)
    }
}

/** The inner screen: home on one side of the hinge, the app drawer always open on the other. */
@Composable
private fun TwoPaneHome(model: HomeModel, data: GridData, pager: PagerState, layout: HomeLayout.TwoPane, actions: HomeActions) {
    Row(Modifier.fillMaxSize()) {
        Column(Modifier.width(layout.splitDp.dp).fillMaxHeight()) {
            HomePages(model, pager, actions.openPicker, actions.openFavorites, Modifier.weight(1f))
            PagePips(pager.currentPage, HOME_PAGE_COUNT, Modifier.align(Alignment.CenterHorizontally).padding(vertical = 10.dp))
            Dock(pinnedApps(model), data, model.env.actions, null, Modifier.align(Alignment.CenterHorizontally).padding(bottom = 16.dp))
        }
        Box(Modifier.width(layout.gapDp.dp))
        ResidentPanel(model, data, Modifier.weight(1f).fillMaxHeight().padding(12.dp))
    }
}

/** Half-open: pages above the hinge, the drawer and dock below it. */
@Composable
private fun TabletopHome(model: HomeModel, data: GridData, pager: PagerState, layout: HomeLayout.Tabletop, actions: HomeActions) {
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.height(layout.hingeTopDp.dp)) {
            HomePages(model, pager, actions.openPicker, actions.openFavorites, Modifier.weight(1f))
            PagePips(pager.currentPage, HOME_PAGE_COUNT, Modifier.align(Alignment.CenterHorizontally).padding(vertical = 6.dp))
        }
        Column(Modifier.weight(1f).padding(12.dp)) {
            ResidentPanel(model, data, Modifier.weight(1f))
            Dock(pinnedApps(model), data, model.env.actions, null, Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp))
        }
    }
}

@Composable
private fun ResidentPanel(model: HomeModel, data: GridData, modifier: Modifier) {
    val shape = RoundedCornerShape(Tokens.radiusWindow)
    Box(modifier.glass(Ember.palette, shape, Ember.glassAlpha(Tokens.GLASS_ALPHA_PANEL), elevation = 24.dp).padding(14.dp)) {
        AppDrawer(data, model.env, onClose = {}, focusOnShow = false)
    }
}

@Composable
private fun OverlayHost(model: HomeModel, data: GridData, overlay: Overlay, onClose: () -> Unit) {
    val sheet = Modifier.fillMaxSize().padding(10.dp)
    when (overlay) {
        Overlay.None -> Unit
        Overlay.Settings -> SettingsScreen(model.settings, onClose, sheet)
        Overlay.Favorites -> FavoritePicker(data, model.env.actions, onClose, sheet)
        Overlay.WidgetPicker -> WidgetPicker(model.widgetProviders(), { model.addWidget(it); onClose() }, onClose, sheet)
    }
}

/** The empty wallpaper area: long-press for the wallpaper picker, and the drag that opens the drawer. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeSurface(model: HomeModel, modifier: Modifier, openSettings: () -> Unit, content: @Composable () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Box(
        Modifier
            .fillMaxSize()
            .then(modifier)
            .combinedClickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}, onLongClick = { menu = true }),
    ) {
        content()
        if (menu) HomeMenu(model, openSettings) { menu = false }
    }
}

@Composable
private fun HomeMenu(model: HomeModel, openSettings: () -> Unit, onDismiss: () -> Unit) {
    val shape = RoundedCornerShape(Tokens.radiusMenu)
    Popup(alignment = Alignment.Center, onDismissRequest = onDismiss) {
        Column(Modifier.width(220.dp).glass(Ember.palette, shape, Ember.glassAlpha(0.86f), elevation = 24.dp).padding(6.dp)) {
            MenuItem("Ember settings") { openSettings(); onDismiss() }
            MenuItem("Wallpaper") { model.onWallpaper(); onDismiss() }
            MenuItem("System settings") { model.onSystemSettings(); onDismiss() }
        }
    }
}
