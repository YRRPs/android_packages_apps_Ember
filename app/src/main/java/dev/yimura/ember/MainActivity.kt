package dev.yimura.ember

import android.Manifest
import android.app.SearchManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.WindowInsets
import android.view.WindowInsetsController
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.lifecycleScope
import dev.yimura.ember.apps.AppEntry
import dev.yimura.ember.apps.AppRepository
import dev.yimura.ember.apps.IconInk
import dev.yimura.ember.apps.PinnedStore
import dev.yimura.ember.apps.Pins
import dev.yimura.ember.apps.RecentsStore
import dev.yimura.ember.layout.rememberHinge
import dev.yimura.ember.search.SettingEntry
import dev.yimura.ember.settings.SettingsStore
import dev.yimura.ember.settings.StateBackup
import dev.yimura.ember.system.Agenda
import dev.yimura.ember.system.NotificationBadges
import dev.yimura.ember.system.RefreshRate
import dev.yimura.ember.system.Shade
import dev.yimura.ember.system.Toggle
import dev.yimura.ember.system.Toggles
import dev.yimura.ember.system.rememberMediaWatcher
import dev.yimura.ember.system.rememberSignals
import dev.yimura.ember.system.rememberToggles
import dev.yimura.ember.system.rememberBattery
import dev.yimura.ember.ui.drawer.AppActions
import dev.yimura.ember.ui.drawer.DrawerEnv
import dev.yimura.ember.ui.home.HomeModel
import dev.yimura.ember.ui.home.HomeScreen
import dev.yimura.ember.ui.home.StatusData
import dev.yimura.ember.ui.settings.SettingsModel
import dev.yimura.ember.ui.theme.EmberTheme
import dev.yimura.ember.widgets.AddStep
import dev.yimura.ember.widgets.WidgetController
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Color as ComposeColor

/**
 * The home activity. It owns the stores and system controllers and hands the UI a
 * [HomeModel]; nothing below this class calls the system.
 */
class MainActivity : ComponentActivity() {
    private lateinit var repository: AppRepository
    private lateinit var pinned: PinnedStore
    private lateinit var favorites: PinnedStore
    private lateinit var recents: RecentsStore
    private lateinit var settings: SettingsStore
    private lateinit var widgets: WidgetController

    private val notificationAccess = mutableStateOf(false)
    private val calendarGranted = mutableStateOf(false)

    /** Counts presses of the Home button while Ember is already home, so the UI can return to its resting state. */
    private val homePresses = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The wallpaper is the ground, so the bar icons stay light whatever the system theme says.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        repository = AppRepository(applicationContext, lifecycleScope)
        pinned = PinnedStore(applicationContext)
        favorites = PinnedStore(applicationContext, file = "favorites", limit = Pins.FAVORITES_SIZE)
        recents = RecentsStore(applicationContext)
        settings = SettingsStore(applicationContext)
        widgets = WidgetController(this)
        repository.start()
        setContent { Content() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) homePresses.intValue++
    }

    override fun onStart() {
        super.onStart()
        widgets.start()
    }

    override fun onResume() {
        super.onResume()
        hideSystemStatusBar()
        applyRefreshRate()
        notificationAccess.value = NotificationBadges.isGranted(this)
        calendarGranted.value = Agenda.isGranted(this)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemStatusBar()
    }

    /** A fold switches displays, and each display has its own modes, so choose again. */
    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        applyRefreshRate()
    }

    private fun applyRefreshRate() = RefreshRate.apply(this, settings.settings.value.smooth)

    /** Ember draws its own status pill, so the system bar steps aside; a swipe from the top edge still reveals it briefly. */
    private fun hideSystemStatusBar() {
        window.insetsController?.apply {
            systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsets.Type.statusBars())
        }
    }

    override fun onStop() {
        widgets.stop()
        super.onStop()
    }

    override fun onDestroy() {
        repository.stop()
        super.onDestroy()
    }

    @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION") // The widget host's configure call only reports through onActivityResult.
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == WidgetController.REQUEST_CONFIGURE) widgets.onConfigured(resultCode == RESULT_OK)
    }

    @Composable
    private fun Content() {
        val current by settings.settings.collectAsState()
        val blurSupported = windowManager.isCrossWindowBlurEnabled
        EmberTheme(accent = ComposeColor(current.accent), blurred = current.blur && blurSupported) {
            LaunchedEffect(current.iconStyle, current.accent) { restyleIcons(current) }
            LaunchedEffect(current.smooth) { applyRefreshRate() }
            HomeScreen(buildModel(blurSupported), rememberHinge(this))
        }
    }

    private fun restyleIcons(current: dev.yimura.ember.settings.EmberSettings) {
        val ink = IconInk(tileFill = 0xFF1A2029.toInt(), accent = current.accent.toInt())
        repository.restyle(current.iconStyle, ink)
    }

    @Composable
    private fun buildModel(blurSupported: Boolean): HomeModel {
        val apps by repository.apps.collectAsState()
        val pins by pinned.pins.collectAsState()
        val favoriteKeys by favorites.pins.collectAsState()
        val recent by recents.recents.collectAsState()
        val badges by NotificationBadges.counts.collectAsState()
        val current by settings.settings.collectAsState()
        LaunchedEffect(apps) {
            if (apps.isEmpty()) return@LaunchedEffect
            val installed = apps.mapTo(HashSet()) { it.key }
            pinned.prune(installed)
            favorites.prune(installed)
            recents.prune(installed)
        }
        val battery = rememberBattery()
        val toggles = rememberToggles()
        val status = StatusData(battery, rememberSignals(), statusMarks(toggles), notificationIcons(badges, apps))
        val bindLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            widgets.onBindResult(it.resultCode == RESULT_OK)
        }
        val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> uri?.let(::exportState) }
        val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(::importState) }
        val calendarLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { calendarGranted.value = it }
        return HomeModel(
            apps = apps,
            pins = pins,
            favorites = favoriteKeys,
            recents = recent,
            badges = badges,
            icon = repository::icon,
            env = drawerEnv(),
            toggles = toggles,
            media = rememberMediaWatcher(),
            battery = battery,
            status = status,
            widgets = widgets,
            widgetProviders = widgets::providers,
            addWidget = { provider -> addWidget(provider) { bindLauncher.launch(it) } },
            calendarGranted = calendarGranted.value,
            requestCalendar = { calendarLauncher.launch(Manifest.permission.READ_CALENDAR) },
            settings = SettingsModel(
                settings = current,
                change = settings::update,
                notificationAccess = notificationAccess.value,
                openNotificationAccess = { repository.openSystemSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) },
                calendarGranted = calendarGranted.value,
                requestCalendar = { calendarLauncher.launch(Manifest.permission.READ_CALENDAR) },
                blurSupported = blurSupported,
                exportState = { exportLauncher.launch("ember-backup.json") },
                importState = { importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
            ),
            blurEnabled = current.blur && blurSupported,
            onBlur = { window.setBackgroundBlurRadius(it.toInt()) },
            onWallpaper = repository::openWallpaperPicker,
            onSystemSettings = { repository.openSystemSettings() },
            onShade = { Shade.expand(this) },
            homePresses = homePresses.intValue,
        )
    }

    /** The toggles worth a mark in the status pill while they are on. */
    @Composable
    private fun statusMarks(toggles: Toggles): List<String> {
        val on by toggles.on.collectAsState()
        return listOf(Toggle.Dnd, Toggle.Airplane, Toggle.Bluetooth).filter { on[it] == true }.map { it.label }
    }

    /** Icons of the apps that have notifications, in app-list order, for the status pill. */
    private fun notificationIcons(badges: Map<String, Int>, apps: List<AppEntry>): List<ImageBitmap?> =
        apps.filter { (badges[it.packageName] ?: 0) > 0 }.distinctBy { it.packageName }.map { repository.icon(it) }

    private fun drawerEnv() = DrawerEnv(
        actions = AppActions(
            launch = { app -> repository.launch(app); recents.record(app.key) },
            togglePin = { pinned.toggle(it.key) },
            toggleFavorite = { favorites.toggle(it.key) },
            showInfo = repository::showAppInfo,
            uninstall = repository::uninstall,
            shortcuts = repository::shortcuts,
            launchShortcut = repository::launchShortcut,
        ),
        openSetting = { entry: SettingEntry -> repository.openSystemSettings(entry.action) },
        openWeb = ::searchWeb,
        copy = ::copy,
    )

    private fun addWidget(provider: AppWidgetProviderInfo, askToBind: (Intent) -> Unit) {
        val step = widgets.begin(provider)
        if (step is AddStep.AskToBind) askToBind(step.intent)
    }

    private fun exportState(uri: android.net.Uri) {
        val text = StateBackup.encode(StateBackup.snapshot(this))
        val written = runCatching { contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray()) } }.isSuccess
        toast(if (written) "Backup saved" else "Could not write the backup")
    }

    /** Reads a backup and restarts the activity, because every store reads its file once at start. */
    private fun importState(uri: android.net.Uri) {
        val text = runCatching { contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() } }.getOrNull()
        val state = text?.let(StateBackup::decode)
        if (state == null) {
            toast("That is not an Ember backup")
            return
        }
        StateBackup.restore(this, state)
        toast("Backup restored")
        recreate()
    }

    private fun toast(message: String) = android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show()

    private fun searchWeb(query: String) {
        val intent = Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, query).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    }

    private fun copy(text: String) {
        getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("result", text))
    }
}
