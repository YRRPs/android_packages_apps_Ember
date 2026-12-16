package dev.yimura.ember.settings

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONException
import org.json.JSONObject

/**
 * Saves Ember's own state (settings, favorites, dock pins) to one JSON file and reads it
 * back, so it survives an uninstall: Android deletes an app's private data when the app is
 * removed, and a file the user keeps is the only thing that outlives that.
 *
 * Recents and widgets are left out on purpose. Recents are disposable, and a widget's id is
 * issued by the system to one install, so a restored id would point at nothing.
 */
object StateBackup {
    /** The preference files that make up the saved state. */
    val FILES = listOf("settings", "favorites", "pins")

    private const val VERSION = 1
    private const val KEY_VERSION = "version"
    private const val KEY_FILES = "files"

    private const val TYPE = "type"
    private const val VALUE = "value"

    /** The state as JSON text, ready to write to a file. */
    fun encode(snapshot: Map<String, Map<String, Any?>>): String {
        val files = JSONObject()
        snapshot.forEach { (file, entries) -> files.put(file, encodeFile(entries)) }
        return JSONObject().put(KEY_VERSION, VERSION).put(KEY_FILES, files).toString(2)
    }

    /**
     * The state a backup holds, or null when [text] is not an Ember backup of a version this
     * build understands. Files and keys it does not know are ignored, so an older or newer
     * backup never writes a stray key.
     */
    fun decode(text: String): Map<String, Map<String, Any>>? {
        val root = parse(text) ?: return null
        if (root.optInt(KEY_VERSION, -1) != VERSION) return null
        val files = root.optJSONObject(KEY_FILES) ?: return null
        return FILES.mapNotNull { file -> files.optJSONObject(file)?.let { file to decodeFile(it) } }.toMap()
    }

    /** Reads every file in [FILES] from the app's preferences. */
    fun snapshot(context: Context): Map<String, Map<String, Any?>> =
        FILES.associateWith { context.getSharedPreferences(it, Context.MODE_PRIVATE).all }

    /** Replaces the preferences of every file in [state]. Commits synchronously: the app restarts right after. */
    fun restore(context: Context, state: Map<String, Map<String, Any>>) {
        state.forEach { (file, entries) ->
            val editor = context.getSharedPreferences(file, Context.MODE_PRIVATE).edit().clear()
            entries.forEach { (key, value) -> put(editor, key, value) }
            editor.commit()
        }
    }

    private fun encodeFile(entries: Map<String, Any?>): JSONObject {
        val file = JSONObject()
        entries.forEach { (key, value) -> typeOf(value)?.let { file.put(key, JSONObject().put(TYPE, it).put(VALUE, value)) } }
        return file
    }

    private fun decodeFile(file: JSONObject): Map<String, Any> {
        val result = HashMap<String, Any>()
        for (key in file.keys()) {
            val entry = file.optJSONObject(key) ?: continue
            decodeValue(entry.optString(TYPE), entry)?.let { result[key] = it }
        }
        return result
    }

    private fun decodeValue(type: String, entry: JSONObject): Any? = when (type) {
        "string" -> entry.optString(VALUE)
        "boolean" -> entry.optBoolean(VALUE)
        "int" -> entry.optInt(VALUE)
        "long" -> entry.optLong(VALUE)
        else -> null
    }

    private fun typeOf(value: Any?): String? = when (value) {
        is String -> "string"
        is Boolean -> "boolean"
        is Int -> "int"
        is Long -> "long"
        else -> null
    }

    private fun put(editor: SharedPreferences.Editor, key: String, value: Any) {
        when (value) {
            is String -> editor.putString(key, value)
            is Boolean -> editor.putBoolean(key, value)
            is Int -> editor.putInt(key, value)
            is Long -> editor.putLong(key, value)
        }
    }

    private fun parse(text: String): JSONObject? = try {
        JSONObject(text)
    } catch (_: JSONException) {
        null
    }
}
