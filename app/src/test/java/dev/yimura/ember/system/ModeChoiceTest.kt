package dev.yimura.ember.system

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ModeChoiceTest {
    // The OnePlus Open's outer display: one resolution at 60, 90 and 120 Hz.
    private val outer = listOf(
        DisplayModeInfo(id = 4, width = 1116, height = 2484, refreshRate = 120f),
        DisplayModeInfo(id = 5, width = 1116, height = 2484, refreshRate = 60f),
        DisplayModeInfo(id = 6, width = 1116, height = 2484, refreshRate = 90f),
    )

    @Test
    fun `a display running at 60 Hz is moved to the 120 Hz mode`() =
        assertEquals(4, ModeChoice.fastest(outer, outer[1]))

    @Test
    fun `a display already at its fastest mode needs no change`() = assertNull(ModeChoice.fastest(outer, outer[0]))

    @Test
    fun `a faster mode at another resolution is never chosen`() {
        val modes = outer + DisplayModeInfo(id = 9, width = 2268, height = 2440, refreshRate = 144f)
        assertEquals(4, ModeChoice.fastest(modes, outer[1]))
    }

    @Test
    fun `a display with one mode has nothing faster`() =
        assertNull(ModeChoice.fastest(listOf(outer[1]), outer[1]))

    @Test
    fun `no modes at the current size gives no answer`() =
        assertNull(ModeChoice.fastest(emptyList(), outer[1]))
}
