package dev.yimura.ember.search

import dev.yimura.ember.apps.AppEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchTest {
    private fun app(label: String) = AppEntry(key = "$label#0", label = label, packageName = "pkg.$label")

    private val apps = listOf(app("Firefox"), app("Files"), app("Signal Desktop"), app("Camera"), app("Browser Tools"))

    private fun labels(query: String) = Search.run(query, apps).filterIsInstance<SearchResult.App>().map { it.entry.label }

    @Test
    fun `an empty query lists every app alphabetically`() =
        assertEquals(listOf("Browser Tools", "Camera", "Files", "Firefox", "Signal Desktop"), labels(""))

    @Test
    fun `prefix matches rank above substring matches`() = assertEquals(listOf("Files", "Firefox"), labels("fi"))

    @Test
    fun `a word prefix finds a later word`() = assertEquals(listOf("Signal Desktop"), labels("desk"))

    @Test
    fun `scattered letters in order still match`() = assertEquals(listOf("Firefox"), labels("ffx"))

    @Test
    fun `an exact name beats a prefix`() {
        val withShort = apps + app("Fi")
        val first = Search.run("fi", withShort).first() as SearchResult.App
        assertEquals("Fi", first.entry.label)
    }

    @Test
    fun `matching ignores case`() = assertEquals(listOf("Camera"), labels("CAM"))

    @Test
    fun `no match leaves only the web row`() = assertEquals(listOf(SearchResult.Web("zzz")), Search.run("zzz", apps))

    @Test
    fun `typed text adds matching settings after the apps and the web row last`() {
        val rows = Search.run("wi", apps)
        assertTrue(rows.any { it is SearchResult.Setting })
        assertEquals(SearchResult.Web("wi"), rows.last())
    }

    @Test
    fun `an empty query shows no settings and no web row`() {
        val rows = Search.run("", apps)
        assertTrue(rows.none { it is SearchResult.Setting || it is SearchResult.Web })
    }

    @Test
    fun `the apps chip shows only apps`() {
        val rows = Search.run("fi", apps, Search.Provider.Apps)
        assertTrue(rows.all { it is SearchResult.App })
    }

    @Test
    fun `the settings chip lists every settings page for an empty query`() {
        val rows = Search.run("", apps, Search.Provider.Settings)
        assertEquals(dev.yimura.ember.search.SettingEntries.all.size, rows.size)
        assertTrue(rows.all { it is SearchResult.Setting })
    }

    @Test
    fun `an expression adds a calculator row above the apps`() {
        val first = Search.run("2+2", apps).first()
        assertEquals(SearchResult.Calculation("2+2", "4"), first)
    }

    @Test
    fun `matcher returns null for a miss and zero for an empty query`() {
        assertNull(Matcher.score("Camera", "xyz"))
        assertEquals(0, Matcher.score("Camera", "  "))
    }
}
