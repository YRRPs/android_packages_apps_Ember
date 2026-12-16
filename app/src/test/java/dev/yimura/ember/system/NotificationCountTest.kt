package dev.yimura.ember.system

import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationCountTest {
    @Test
    fun `counts regular notifications per package`() {
        val counts = countByPackage(listOf(Triple("chat", false, false), Triple("chat", false, false), Triple("mail", false, false)))
        assertEquals(mapOf("chat" to 2, "mail" to 1), counts)
    }

    @Test
    fun `ongoing notifications do not count`() =
        assertEquals(emptyMap<String, Int>(), countByPackage(listOf(Triple("music", true, false))))

    @Test
    fun `a group summary does not repeat its children`() {
        val counts = countByPackage(listOf(Triple("chat", false, true), Triple("chat", false, false)))
        assertEquals(mapOf("chat" to 1), counts)
    }
}
