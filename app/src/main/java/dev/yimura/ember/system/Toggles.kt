package dev.yimura.ember.system

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class Toggle(val label: String) {
    Wifi("wifi"),
    Bluetooth("bt"),
    Airplane("flight"),
    Dnd("mute"),
    Torch("torch"),
}

/**
 * The state of the quick toggles, and what tapping each does.
 *
 * Since Android 10 an app cannot switch Wi-Fi, Bluetooth or airplane mode on its
 * own, so those three open the system's own panel. Torch and Do Not Disturb are
 * switched directly; Do Not Disturb asks for policy access the first time.
 */
class Toggles(private val context: Context) {
    private val resolver = context.contentResolver
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val camera = context.getSystemService(CameraManager::class.java)
    private val handler = Handler(Looper.getMainLooper())

    private val _on = MutableStateFlow(readAll())
    val on: StateFlow<Map<Toggle, Boolean>> = _on

    private var torchOn = false
    private val torchId: String? = runCatching {
        camera.cameraIdList.firstOrNull { camera.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
    }.getOrNull()

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId != torchId) return
            torchOn = enabled
            refresh()
        }
    }

    private val observer = object : ContentObserver(handler) {
        override fun onChange(selfChange: Boolean) = refresh()
    }

    private val filterReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = refresh()
    }

    fun start() {
        for (name in listOf(Settings.Global.WIFI_ON, Settings.Global.BLUETOOTH_ON, Settings.Global.AIRPLANE_MODE_ON)) {
            resolver.registerContentObserver(Settings.Global.getUriFor(name), false, observer)
        }
        context.registerReceiver(filterReceiver, IntentFilter(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED))
        camera.registerTorchCallback(torchCallback, handler)
        refresh()
    }

    fun stop() {
        resolver.unregisterContentObserver(observer)
        context.unregisterReceiver(filterReceiver)
        camera.unregisterTorchCallback(torchCallback)
    }

    fun activate(toggle: Toggle) {
        when (toggle) {
            Toggle.Wifi -> open(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
            Toggle.Bluetooth -> open(Settings.ACTION_BLUETOOTH_SETTINGS)
            Toggle.Airplane -> open(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
            Toggle.Dnd -> toggleDnd()
            Toggle.Torch -> torchId?.let { camera.setTorchMode(it, !torchOn) }
        }
    }

    private fun toggleDnd() {
        if (!notifications.isNotificationPolicyAccessGranted) {
            open(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            return
        }
        val next = if (isDndOn()) NotificationManager.INTERRUPTION_FILTER_ALL else NotificationManager.INTERRUPTION_FILTER_PRIORITY
        notifications.setInterruptionFilter(next)
    }

    private fun refresh() {
        _on.value = readAll()
    }

    private fun readAll(): Map<Toggle, Boolean> = mapOf(
        Toggle.Wifi to global(Settings.Global.WIFI_ON),
        Toggle.Bluetooth to global(Settings.Global.BLUETOOTH_ON),
        Toggle.Airplane to global(Settings.Global.AIRPLANE_MODE_ON),
        Toggle.Dnd to isDndOn(),
        Toggle.Torch to torchOn,
    )

    private fun isDndOn() = notifications.currentInterruptionFilter > NotificationManager.INTERRUPTION_FILTER_ALL

    private fun global(name: String) = Settings.Global.getInt(resolver, name, 0) != 0

    private fun open(action: String) = context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

/** The toggles, registered while the composition is on screen. */
@Composable
fun rememberToggles(): Toggles {
    val context = LocalContext.current
    val toggles = remember(context) { Toggles(context) }
    DisposableEffect(toggles) {
        toggles.start()
        onDispose { toggles.stop() }
    }
    return toggles
}
