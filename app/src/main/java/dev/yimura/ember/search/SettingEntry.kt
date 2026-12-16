package dev.yimura.ember.search

import android.provider.Settings

/** A page of the system Settings app the search panel can jump to. */
data class SettingEntry(val label: String, val action: String, val keywords: String = "")

object SettingEntries {
    val all: List<SettingEntry> = listOf(
        SettingEntry("Wi-Fi", Settings.ACTION_WIFI_SETTINGS, "wifi internet network"),
        SettingEntry("Bluetooth", Settings.ACTION_BLUETOOTH_SETTINGS, "pair headphones"),
        SettingEntry("Display", Settings.ACTION_DISPLAY_SETTINGS, "brightness dark theme font size"),
        SettingEntry("Sound", Settings.ACTION_SOUND_SETTINGS, "volume ringtone vibration"),
        SettingEntry("Battery", Settings.ACTION_BATTERY_SAVER_SETTINGS, "power saver"),
        SettingEntry("Storage", Settings.ACTION_INTERNAL_STORAGE_SETTINGS, "space files"),
        SettingEntry("Apps", Settings.ACTION_APPLICATION_SETTINGS, "permissions defaults"),
        SettingEntry("Notifications", Settings.ACTION_APP_NOTIFICATION_SETTINGS, "alerts"),
        SettingEntry("Location", Settings.ACTION_LOCATION_SOURCE_SETTINGS, "gps"),
        SettingEntry("Accessibility", Settings.ACTION_ACCESSIBILITY_SETTINGS, "talkback"),
        SettingEntry("Date and time", Settings.ACTION_DATE_SETTINGS, "clock timezone"),
        SettingEntry("Language", Settings.ACTION_LOCALE_SETTINGS, "keyboard region"),
        SettingEntry("Security", Settings.ACTION_SECURITY_SETTINGS, "lock screen fingerprint"),
        SettingEntry("About phone", Settings.ACTION_DEVICE_INFO_SETTINGS, "version build"),
        SettingEntry("Developer options", Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS, "adb usb debugging"),
    )

    /** Settings pages whose label or keywords match [query], best match first; every page for a blank query. */
    fun matching(query: String): List<SettingEntry> {
        if (query.isBlank()) return all
        return all.mapNotNull { entry -> best(entry, query)?.let { entry to it } }
            .sortedByDescending { it.second }
            .map { it.first }
    }

    private fun best(entry: SettingEntry, query: String): Int? {
        val byLabel = Matcher.score(entry.label, query)
        // Keywords are a long string, so a scattered-letter match there would hit nearly anything.
        val byKeyword = Matcher.score(entry.keywords, query)?.takeIf { it >= Matcher.WORD_PREFIX }?.let { it - KEYWORD_PENALTY }
        return listOfNotNull(byLabel, byKeyword).maxOrNull()
    }

    private const val KEYWORD_PENALTY = 10
}
