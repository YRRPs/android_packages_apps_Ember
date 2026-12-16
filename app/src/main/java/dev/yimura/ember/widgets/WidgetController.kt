package dev.yimura.ember.widgets

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The next step an add needs from the UI. */
sealed interface AddStep {
    /** The widget is bound and, if it needs one, configured: nothing more to do. */
    data object Done : AddStep

    /** Android needs the user's consent to bind; launch [intent] and report the result to [WidgetController.onBindResult]. */
    data class AskToBind(val intent: Intent) : AddStep

    /** The widget has a configuration screen, which the controller already started. */
    data object Configuring : AddStep
}

/**
 * Hosts Android app widgets: allocates an id, binds the provider (asking the user
 * when Ember lacks the privileged bind permission), runs its configuration
 * activity, and remembers which ids are on the widgets page.
 *
 * As a ROM priv-app Ember holds BIND_APPWIDGET and never asks. As a plain install
 * the same code asks through Android's own consent dialog.
 */
class WidgetController(private val activity: Activity) {
    private val manager = AppWidgetManager.getInstance(activity)
    private val host = AppWidgetHost(activity, HOST_ID)
    private val prefs = activity.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    private val _ids = MutableStateFlow(read())
    val ids: StateFlow<List<Int>> = _ids

    /** The id of an add in progress, between allocating it and the widget being usable. */
    private var pendingId: Int? = null

    fun start() = host.startListening()

    fun stop() = host.stopListening()

    /** Every widget provider on the device, sorted by app then name. */
    fun providers(): List<AppWidgetProviderInfo> =
        manager.installedProviders.sortedWith(compareBy({ it.loadLabel(activity.packageManager) }))

    fun infoFor(id: Int): AppWidgetProviderInfo? = manager.getAppWidgetInfo(id)

    fun createView(id: Int) = infoFor(id)?.let { host.createView(activity, id, it) }

    fun begin(provider: AppWidgetProviderInfo): AddStep {
        val id = host.allocateAppWidgetId()
        pendingId = id
        if (manager.bindAppWidgetIdIfAllowed(id, provider.provider)) return afterBind(id, provider)
        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.provider)
        return AddStep.AskToBind(intent)
    }

    /** The result of the consent dialog; true when the add moved on and false when it was cancelled. */
    fun onBindResult(ok: Boolean): AddStep {
        val id = pendingId ?: return AddStep.Done
        val provider = manager.getAppWidgetInfo(id)
        if (!ok || provider == null) {
            cancel(id)
            return AddStep.Done
        }
        return afterBind(id, provider)
    }

    /** The result of a configuration activity. */
    fun onConfigured(ok: Boolean) {
        val id = pendingId ?: return
        if (ok) commit(id) else cancel(id)
    }

    fun remove(id: Int) {
        host.deleteAppWidgetId(id)
        write(_ids.value - id)
    }

    private fun afterBind(id: Int, provider: AppWidgetProviderInfo): AddStep {
        if (provider.configure == null) {
            commit(id)
            return AddStep.Done
        }
        runCatching { host.startAppWidgetConfigureActivityForResult(activity, id, 0, REQUEST_CONFIGURE, null) }
            .onFailure {
                Log.w(TAG, "configure activity for $id did not start", it)
                cancel(id)
                return AddStep.Done
            }
        return AddStep.Configuring
    }

    private fun commit(id: Int) {
        pendingId = null
        write(_ids.value + id)
    }

    private fun cancel(id: Int) {
        pendingId = null
        host.deleteAppWidgetId(id)
    }

    private fun write(ids: List<Int>) {
        prefs.edit().putString(KEY, ids.joinToString(",")).apply()
        _ids.value = ids
    }

    private fun read(): List<Int> = prefs.getString(KEY, "").orEmpty().split(",").mapNotNull { it.toIntOrNull() }

    companion object {
        const val REQUEST_CONFIGURE = 4107
        private const val HOST_ID = 1024
        private const val FILE = "widgets"
        private const val KEY = "ids"
        private const val TAG = "EmberWidgets"
    }
}
