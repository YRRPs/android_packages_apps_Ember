package dev.yimura.ember.apps

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.net.Uri
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import dev.yimura.ember.settings.IconStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A launcher shortcut an app publishes, for the long-press menu. */
class AppShortcut(val id: String, val label: String, val icon: ImageBitmap?, internal val info: ShortcutInfo)

/**
 * The list of launchable apps across every profile of the current user, kept
 * current while the launcher runs.
 *
 * This is the only class that touches [LauncherApps]: the rest of the app sees
 * [AppEntry] values and asks this class to launch them.
 */
class AppRepository(private val context: Context, private val scope: CoroutineScope) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)

    private val infoByKey = HashMap<String, LauncherActivityInfo>()
    private val iconByKey = HashMap<String, ImageBitmap>()

    private var style = IconStyle.Tile
    private var ink = IconInk(tileFill = 0xFF1A2029.toInt(), accent = 0xFFDC143C.toInt())
    private var iconVersion = 0

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = refresh()
        override fun onPackageAdded(packageName: String, user: UserHandle) = refresh()
        override fun onPackageChanged(packageName: String, user: UserHandle) = refresh()
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = refresh()
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = refresh()
    }

    fun start() {
        launcherApps.registerCallback(callback)
        refresh()
    }

    fun stop() = launcherApps.unregisterCallback(callback)

    /** Redraws every icon after the style or the accent changed. */
    fun restyle(newStyle: IconStyle, newInk: IconInk) {
        if (newStyle == style && newInk == ink) return
        style = newStyle
        ink = newInk
        synchronized(iconByKey) { iconByKey.clear() }
        iconVersion++
        refresh()
    }

    fun icon(entry: AppEntry): ImageBitmap? = synchronized(iconByKey) { iconByKey[entry.key] }

    fun launch(entry: AppEntry) {
        val info = infoFor(entry) ?: return
        launcherApps.startMainActivity(info.componentName, info.user, null, null)
    }

    fun showAppInfo(entry: AppEntry) {
        val info = infoFor(entry) ?: return
        launcherApps.startAppDetailsActivity(info.componentName, info.user, null, null)
    }

    fun uninstall(entry: AppEntry) {
        val intent = Intent(Intent.ACTION_DELETE, Uri.fromParts("package", entry.packageName, null))
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** The shortcuts an app publishes. Empty when Ember is not the default home app: Android hands them only to it. */
    suspend fun shortcuts(entry: AppEntry): List<AppShortcut> = withContext(Dispatchers.IO) {
        val info = infoFor(entry) ?: return@withContext emptyList()
        if (!launcherApps.hasShortcutHostPermission()) return@withContext emptyList()
        val query = LauncherApps.ShortcutQuery()
            .setPackage(entry.packageName)
            .setQueryFlags(SHORTCUT_FLAGS)
        val found = runCatching { launcherApps.getShortcuts(query, info.user) }.getOrNull().orEmpty()
        found.filter { it.isEnabled }.take(MAX_SHORTCUTS).map { toShortcut(it) }
    }

    fun launchShortcut(shortcut: AppShortcut) {
        runCatching { launcherApps.startShortcut(shortcut.info, null, null) }
            .onFailure { Log.w(TAG, "shortcut ${shortcut.id} did not start", it) }
    }

    fun openWallpaperPicker() {
        val chooser = Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), null)
        context.startActivity(chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun openSystemSettings(action: String = Settings.ACTION_SETTINGS) {
        context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun toShortcut(info: ShortcutInfo): AppShortcut {
        val drawable = launcherApps.getShortcutIconDrawable(info, context.resources.displayMetrics.densityDpi)
        val icon = drawable?.let { IconRenderer.render(it, SHORTCUT_ICON_PX, IconStyle.Tile, ink).asImageBitmap() }
        return AppShortcut(info.id, (info.shortLabel ?: info.longLabel ?: info.id).toString(), icon, info)
    }

    private fun infoFor(entry: AppEntry): LauncherActivityInfo? = synchronized(infoByKey) { infoByKey[entry.key] }

    private fun refresh() {
        scope.launch {
            _apps.value = withContext(Dispatchers.IO) { load() }
        }
    }

    private fun load(): List<AppEntry> {
        val self = context.packageName
        val infos = userManager.userProfiles
            .flatMap { launcherApps.getActivityList(null, it) }
            .filter { it.applicationInfo.packageName != self }
        synchronized(infoByKey) {
            infoByKey.clear()
            infos.forEach { infoByKey[keyOf(it)] = it }
        }
        return infos.map { toEntry(it) }
    }

    private fun toEntry(info: LauncherActivityInfo): AppEntry {
        val key = keyOf(info)
        synchronized(iconByKey) {
            if (key !in iconByKey) iconByKey[key] = render(info)
        }
        return AppEntry(
            key = key,
            label = info.label.toString(),
            packageName = info.applicationInfo.packageName,
            iconVersion = iconVersion,
        )
    }

    private fun keyOf(info: LauncherActivityInfo): String {
        val serial = userManager.getSerialNumberForUser(info.user)
        return "${info.componentName.flattenToShortString()}#$serial"
    }

    private fun render(info: LauncherActivityInfo): ImageBitmap =
        IconRenderer.render(info.getBadgedIcon(0), ICON_PX, style, ink).asImageBitmap()

    private companion object {
        const val TAG = "Ember"
        const val ICON_PX = 192
        const val SHORTCUT_ICON_PX = 96
        const val MAX_SHORTCUTS = 4
        const val SHORTCUT_FLAGS = LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
            LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
            LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
    }
}
