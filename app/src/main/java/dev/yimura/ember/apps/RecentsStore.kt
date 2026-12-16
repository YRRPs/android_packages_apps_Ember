package dev.yimura.ember.apps

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The apps launched through Ember, newest first. Android's own usage stats need a
 * special grant, so Ember keeps this short list itself instead.
 */
object Recents {
    const val LIMIT = 8

    fun record(recents: List<String>, key: String): List<String> =
        (listOf(key) + recents.filter { it != key }).take(LIMIT)

    fun prune(recents: List<String>, installed: Set<String>): List<String> = recents.filter { it in installed }
}

/** Persists [Recents] in the launcher's own preferences. */
class RecentsStore(context: Context) {
    private val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    private val _recents = MutableStateFlow(read())
    val recents: StateFlow<List<String>> = _recents

    fun record(key: String) = write(Recents.record(_recents.value, key))

    fun prune(installed: Set<String>) {
        val kept = Recents.prune(_recents.value, installed)
        if (kept != _recents.value) write(kept)
    }

    private fun write(recents: List<String>) {
        prefs.edit().putString(KEY, recents.joinToString(SEPARATOR)).apply()
        _recents.value = recents
    }

    private fun read(): List<String> =
        prefs.getString(KEY, "").orEmpty().split(SEPARATOR).filter { it.isNotEmpty() }

    private companion object {
        const val FILE = "recents"
        const val KEY = "keys"
        const val SEPARATOR = "|"
    }
}
