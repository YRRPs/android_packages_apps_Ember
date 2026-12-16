package dev.yimura.ember.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The accents the settings screen offers; the first is the default. */
object Accents {
    val choices: List<Long> = listOf(0xFFDC143C, 0xFFE24947, 0xFF9964E5, 0xFF1692C0, 0xFF00A149)
}

/** How app icons are drawn: the app's own art in a shared tile, or its monochrome layer tinted. */
enum class IconStyle { Tile, Themed }

data class EmberSettings(
    val accent: Long = Accents.choices.first(),
    /** Blur the wallpaper behind panels. Off gives opaque panels, for devices where blur is off. */
    val blur: Boolean = true,
    /** Ask the display for its fastest refresh rate (120 Hz) while Ember is on screen. Off leaves it to the system. */
    val smooth: Boolean = true,
    val iconStyle: IconStyle = IconStyle.Tile,
    /** Drawer columns; [AUTO_COLUMNS] fits them to the width. */
    val columns: Int = AUTO_COLUMNS,
) {
    companion object {
        const val AUTO_COLUMNS = 0
        val COLUMN_CHOICES = listOf(AUTO_COLUMNS, 4, 5, 6)
    }
}

/** Resolves the drawer's column count. Pure, so the breakpoints are unit-tested. */
object Columns {
    private const val MIN_AUTO = 4
    private const val MAX_AUTO = 8
    private const val TARGET_CELL_DP = 88f

    fun resolve(setting: Int, widthDp: Float): Int {
        if (setting != EmberSettings.AUTO_COLUMNS) return setting
        return (widthDp / TARGET_CELL_DP).toInt().coerceIn(MIN_AUTO, MAX_AUTO)
    }
}

/** Persists [EmberSettings] in the launcher's own preferences. */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<EmberSettings> = _settings

    fun update(change: (EmberSettings) -> EmberSettings) {
        val next = change(_settings.value)
        prefs.edit()
            .putLong(ACCENT, next.accent)
            .putBoolean(BLUR, next.blur)
            .putBoolean(SMOOTH, next.smooth)
            .putString(ICON_STYLE, next.iconStyle.name)
            .putInt(COLUMNS, next.columns)
            .apply()
        _settings.value = next
    }

    private fun read(): EmberSettings {
        val defaults = EmberSettings()
        return EmberSettings(
            accent = prefs.getLong(ACCENT, defaults.accent),
            blur = prefs.getBoolean(BLUR, defaults.blur),
            smooth = prefs.getBoolean(SMOOTH, defaults.smooth),
            iconStyle = IconStyle.entries.firstOrNull { it.name == prefs.getString(ICON_STYLE, null) } ?: defaults.iconStyle,
            columns = prefs.getInt(COLUMNS, defaults.columns),
        )
    }

    private companion object {
        const val FILE = "settings"
        const val ACCENT = "accent"
        const val BLUR = "blur"
        const val SMOOTH = "smooth"
        const val ICON_STYLE = "iconStyle"
        const val COLUMNS = "columns"
    }
}
