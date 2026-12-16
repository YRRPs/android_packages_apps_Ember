package dev.yimura.ember.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class ColumnsTest {
    @Test
    fun `an explicit choice wins whatever the width`() {
        assertEquals(5, Columns.resolve(5, 360f))
        assertEquals(6, Columns.resolve(6, 1000f))
    }

    @Test
    fun `auto fits the cover screen to four columns`() = assertEquals(4, Columns.resolve(EmberSettings.AUTO_COLUMNS, 411f))

    @Test
    fun `auto never drops below four`() = assertEquals(4, Columns.resolve(EmberSettings.AUTO_COLUMNS, 200f))

    @Test
    fun `auto grows with a wide pane`() = assertEquals(6, Columns.resolve(EmberSettings.AUTO_COLUMNS, 540f))

    @Test
    fun `auto stops at eight`() = assertEquals(8, Columns.resolve(EmberSettings.AUTO_COLUMNS, 2000f))
}
