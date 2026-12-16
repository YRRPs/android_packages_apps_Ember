package dev.yimura.ember

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import android.graphics.Color
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.lifecycleScope
import dev.yimura.ember.apps.AppRepository
import dev.yimura.ember.apps.PinnedStore
import dev.yimura.ember.layout.rememberHinge
import dev.yimura.ember.ui.drawer.AppActions
import dev.yimura.ember.ui.home.HomeModel
import dev.yimura.ember.ui.home.HomeScreen
import dev.yimura.ember.ui.theme.EmberTheme

/**
 * The home activity. It owns the app list and the pins, and hands the UI a
 * [HomeModel]; nothing below this class calls the system.
 */
class MainActivity : ComponentActivity() {
    private lateinit var repository: AppRepository
    private lateinit var pinned: PinnedStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The wallpaper is the ground, so the bar icons stay light whatever the system theme says.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        repository = AppRepository(applicationContext, lifecycleScope)
        pinned = PinnedStore(applicationContext)
        repository.start()
        setContent { EmberTheme { Content() } }
    }

    override fun onDestroy() {
        repository.stop()
        super.onDestroy()
    }

    @androidx.compose.runtime.Composable
    private fun Content() {
        val apps by repository.apps.collectAsState()
        val pins by pinned.pins.collectAsState()
        LaunchedEffect(apps) {
            if (apps.isNotEmpty()) pinned.prune(apps.mapTo(HashSet()) { it.key })
        }
        val model = HomeModel(
            apps = apps,
            pins = pins,
            icon = repository::icon,
            actions = AppActions(
                launch = repository::launch,
                togglePin = { pinned.toggle(it.key) },
                showInfo = repository::showAppInfo,
                uninstall = repository::uninstall,
            ),
            onCopy = ::copy,
            onWallpaper = repository::openWallpaperPicker,
            onSettings = repository::openSystemSettings,
        )
        HomeScreen(model, rememberHinge(this))
    }

    private fun copy(text: String) {
        getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("result", text))
    }
}
