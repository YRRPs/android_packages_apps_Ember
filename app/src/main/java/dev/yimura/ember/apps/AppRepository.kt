package dev.yimura.ember.apps

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

    fun openWallpaperPicker() {
        val chooser = Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), null)
        context.startActivity(chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun openSystemSettings() {
        context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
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
        return AppEntry(key = key, label = info.label.toString(), packageName = info.applicationInfo.packageName)
    }

    private fun keyOf(info: LauncherActivityInfo): String {
        val serial = userManager.getSerialNumberForUser(info.user)
        return "${info.componentName.flattenToShortString()}#$serial"
    }

    private fun render(info: LauncherActivityInfo): ImageBitmap {
        val drawable = info.getBadgedIcon(0)
        val bitmap = Bitmap.createBitmap(ICON_PX, ICON_PX, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, ICON_PX, ICON_PX)
        drawable.draw(Canvas(bitmap))
        return bitmap.asImageBitmap()
    }

    private companion object {
        const val ICON_PX = 144
    }
}
