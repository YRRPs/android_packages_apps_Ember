package dev.yimura.ember.apps

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The ordered list of app keys the user pinned to the dock and home. */
object Pins {
    /** The dock holds this many, so a pin beyond it is refused. */
    const val DOCK_SIZE = 5

    fun toggle(pins: List<String>, key: String): List<String> {
        if (key in pins) return pins - key
        if (pins.size >= DOCK_SIZE) return pins
        return pins + key
    }

    /** Drops keys whose app is gone, keeping order, so an uninstall never leaves a blank slot. */
    fun prune(pins: List<String>, installed: Set<String>): List<String> = pins.filter { it in installed }
}

/** Persists [Pins] in the launcher's own preferences. */
class PinnedStore(context: Context) {
    private val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    private val _pins = MutableStateFlow(read())
    val pins: StateFlow<List<String>> = _pins

    fun toggle(key: String) = write(Pins.toggle(_pins.value, key))

    fun prune(installed: Set<String>) {
        val kept = Pins.prune(_pins.value, installed)
        if (kept != _pins.value) write(kept)
    }

    private fun write(pins: List<String>) {
        prefs.edit().putString(KEY, pins.joinToString(SEPARATOR)).apply()
        _pins.value = pins
    }

    private fun read(): List<String> =
        prefs.getString(KEY, "").orEmpty().split(SEPARATOR).filter { it.isNotEmpty() }

    private companion object {
        const val FILE = "pins"
        const val KEY = "keys"

        // Not a character a component name or a profile serial can contain.
        const val SEPARATOR = "|"
    }
}
