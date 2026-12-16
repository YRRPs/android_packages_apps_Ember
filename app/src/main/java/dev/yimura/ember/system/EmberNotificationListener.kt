package dev.yimura.ember.system

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Notification counts by package, fed by [EmberNotificationListener]. Empty until the
 * user grants notification access, which also unlocks the media card.
 */
object NotificationBadges {
    private val _counts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val counts: StateFlow<Map<String, Int>> = _counts

    internal fun publish(active: List<StatusBarNotification>) {
        _counts.value = countByPackage(active.map { Triple(it.packageName, it.isOngoing, it.notification.isGroupSummary()) })
    }

    internal fun clear() {
        _counts.value = emptyMap()
    }

    /** Whether the user enabled Ember in Settings > Notification access. */
    fun isGranted(context: Context): Boolean {
        val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
        return enabled.split(':').any { ComponentName.unflattenFromString(it)?.packageName == context.packageName }
    }
}

private fun android.app.Notification.isGroupSummary(): Boolean = flags and android.app.Notification.FLAG_GROUP_SUMMARY != 0

/**
 * Counts what a dot should say: ongoing notifications (a player, a running
 * download) and group summaries (they repeat their children) never count.
 * Takes plain triples of package, ongoing, summary so a JVM test can run it.
 */
fun countByPackage(notifications: List<Triple<String, Boolean, Boolean>>): Map<String, Int> =
    notifications.filter { (_, ongoing, summary) -> !ongoing && !summary }
        .groupingBy { it.first }
        .eachCount()

/** Runs while the user keeps notification access on; it needs no other work than relaying the list. */
class EmberNotificationListener : NotificationListenerService() {
    override fun onListenerConnected() = refresh()
    override fun onNotificationPosted(sbn: StatusBarNotification) = refresh()
    override fun onNotificationRemoved(sbn: StatusBarNotification) = refresh()
    override fun onListenerDisconnected() = NotificationBadges.clear()

    private fun refresh() {
        NotificationBadges.publish(activeNotifications?.toList().orEmpty())
    }
}
