package dev.yimura.ember.system

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** Signal bars from 0 (none) to [MAX]; null means that radio is not connected. */
data class Signals(val wifi: Int?, val cellular: Int?)

/** Turns a signal strength in dBm into 0–4 bars. Pure, so the thresholds are unit-tested. */
object SignalLevel {
    const val MAX = 4
    private const val UNKNOWN = Int.MIN_VALUE

    enum class Radio(val thresholds: List<Int>) {
        // Strongest threshold first: at or above the first gives four bars.
        Wifi(listOf(-55, -65, -75, -85)),
        Cellular(listOf(-85, -95, -105, -115)),
    }

    /** With no reading the radio is connected but its strength is unknown, so show it as full rather than empty. */
    fun fromDbm(dbm: Int, radio: Radio): Int {
        if (dbm == UNKNOWN) return MAX
        return radio.thresholds.indexOfFirst { dbm >= it }.let { if (it == -1) 0 else MAX - it }
    }
}

/** Wi-Fi and cellular signal, live while the composition is on screen. */
@Composable
fun rememberSignals(): State<Signals> {
    val context = LocalContext.current
    val state = remember { mutableStateOf(Signals(wifi = null, cellular = null)) }
    DisposableEffect(context) {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        val wifi = RadioWatcher(NetworkCapabilities.TRANSPORT_WIFI, SignalLevel.Radio.Wifi) { level -> state.value = state.value.copy(wifi = level) }
        val cellular = RadioWatcher(NetworkCapabilities.TRANSPORT_CELLULAR, SignalLevel.Radio.Cellular) { level -> state.value = state.value.copy(cellular = level) }
        wifi.register(manager)
        cellular.register(manager)
        onDispose {
            wifi.unregister(manager)
            cellular.unregister(manager)
        }
    }
    return state
}

/** Follows one transport and reports its bars, or null when it disconnects. */
private class RadioWatcher(
    private val transport: Int,
    private val radio: SignalLevel.Radio,
    private val report: (Int?) -> Unit,
) : ConnectivityManager.NetworkCallback() {
    fun register(manager: ConnectivityManager) {
        val request = NetworkRequest.Builder().addTransportType(transport).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build()
        manager.registerNetworkCallback(request, this)
    }

    fun unregister(manager: ConnectivityManager) = manager.unregisterNetworkCallback(this)

    override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
        report(SignalLevel.fromDbm(capabilities.signalStrength, radio))
    }

    override fun onLost(network: Network) = report(null)
}
