package dev.yimura.ember.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StateBackupTest {
    private val snapshot: Map<String, Map<String, Any?>> = mapOf(
        "settings" to mapOf("accent" to 4288242917L, "blur" to true, "columns" to 5, "iconStyle" to "Themed"),
        "favorites" to mapOf("keys" to "a/.A#0|b/.B#0"),
        "pins" to mapOf("keys" to ""),
    )

    @Test
    fun `a backup decodes to exactly what was encoded`() {
        val decoded = StateBackup.decode(StateBackup.encode(snapshot))
        assertEquals(snapshot, decoded)
    }

    @Test
    fun `value types survive the round trip`() {
        val settings = StateBackup.decode(StateBackup.encode(snapshot))!!.getValue("settings")
        assertEquals(4288242917L, settings["accent"])
        assertEquals(true, settings["blur"])
        assertEquals(5, settings["columns"])
    }

    @Test
    fun `text that is not json is not a backup`() = assertNull(StateBackup.decode("hello"))

    @Test
    fun `json from another app is not a backup`() = assertNull(StateBackup.decode("""{"name":"other"}"""))

    @Test
    fun `a backup of another version is refused`() = assertNull(StateBackup.decode("""{"version":2,"files":{}}"""))

    @Test
    fun `files that Ember does not save are ignored`() {
        val text = StateBackup.encode(snapshot + ("evil" to mapOf("x" to "y")))
        assertEquals(StateBackup.FILES.toSet(), StateBackup.decode(text)!!.keys)
    }

    @Test
    fun `an unknown value type is dropped, not guessed`() {
        val text = """{"version":1,"files":{"settings":{"a":{"type":"float","value":1.5},"b":{"type":"int","value":3}}}}"""
        assertEquals(mapOf("settings" to mapOf<String, Any>("b" to 3)), StateBackup.decode(text))
    }

    @Test
    fun `recents and widgets are not part of the saved state`() {
        assertEquals(false, "recents" in StateBackup.FILES)
        assertEquals(false, "widgets" in StateBackup.FILES)
    }
}
