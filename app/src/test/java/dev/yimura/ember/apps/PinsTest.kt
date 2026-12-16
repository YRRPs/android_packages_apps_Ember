package dev.yimura.ember.apps

import org.junit.Assert.assertEquals
import org.junit.Test

class PinsTest {
    @Test
    fun `toggling an absent key appends it`() = assertEquals(listOf("a", "b"), Pins.toggle(listOf("a"), "b"))

    @Test
    fun `toggling a present key removes it and keeps order`() =
        assertEquals(listOf("a", "c"), Pins.toggle(listOf("a", "b", "c"), "b"))

    @Test
    fun `a full dock refuses another pin`() {
        val full = (1..Pins.DOCK_SIZE).map { "k$it" }
        assertEquals(full, Pins.toggle(full, "extra"))
    }

    @Test
    fun `a full dock still lets a pin be removed`() {
        val full = (1..Pins.DOCK_SIZE).map { "k$it" }
        assertEquals(full - "k1", Pins.toggle(full, "k1"))
    }

    @Test
    fun `prune drops uninstalled apps and keeps order`() =
        assertEquals(listOf("a", "c"), Pins.prune(listOf("a", "gone", "c"), setOf("a", "c", "d")))
}
