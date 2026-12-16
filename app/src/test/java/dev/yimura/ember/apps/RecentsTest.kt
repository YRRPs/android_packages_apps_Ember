package dev.yimura.ember.apps

import org.junit.Assert.assertEquals
import org.junit.Test

class RecentsTest {
    @Test
    fun `a launch goes to the front`() = assertEquals(listOf("c", "a", "b"), Recents.record(listOf("a", "b"), "c"))

    @Test
    fun `launching an app again moves it to the front without a duplicate`() =
        assertEquals(listOf("b", "a", "c"), Recents.record(listOf("a", "b", "c"), "b"))

    @Test
    fun `the list is capped at the limit and drops the oldest`() {
        val full = (1..Recents.LIMIT).map { "k$it" }
        val next = Recents.record(full, "new")
        assertEquals(Recents.LIMIT, next.size)
        assertEquals("new", next.first())
        assertEquals(false, "k${Recents.LIMIT}" in next)
    }

    @Test
    fun `prune keeps only installed apps in order`() =
        assertEquals(listOf("a", "c"), Recents.prune(listOf("a", "gone", "c"), setOf("a", "c")))
}
