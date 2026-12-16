package dev.yimura.ember.system

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log

/**
 * Pulls the notification shade down. The call is hidden API, reachable with the
 * EXPAND_STATUS_BAR permission; if a future Android hides it the swipe does
 * nothing and the log says why.
 */
object Shade {
    private const val TAG = "EmberShade"

    @SuppressLint("WrongConstant", "PrivateApi")
    fun expand(context: Context) {
        runCatching {
            val service = context.getSystemService("statusbar")
            service.javaClass.getMethod("expandNotificationsPanel").invoke(service)
        }.onFailure { Log.w(TAG, "expandNotificationsPanel is not available", it) }
    }
}
