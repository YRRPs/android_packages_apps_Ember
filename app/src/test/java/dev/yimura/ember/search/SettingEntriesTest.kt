package dev.yimura.ember.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingEntriesTest {
    private fun labels(query: String) = SettingEntries.matching(query).map { it.label }

    @Test
    fun `a blank query lists every page`() = assertEquals(SettingEntries.all.size, SettingEntries.matching("  ").size)

    @Test
    fun `a label prefix finds its page first`() = assertEquals("Wi-Fi", labels("wi").first())

    @Test
    fun `a keyword finds a page whose label does not match`() = assertTrue("Wi-Fi" in labels("internet"))

    @Test
    fun `scattered letters do not match through the keyword text`() = assertTrue(labels("zzq").isEmpty())

    @Test
    fun `a label match outranks a keyword match`() {
        // "battery" is a label; "power saver" only a keyword of the same page.
        assertEquals("Battery", labels("battery").first())
    }
}
