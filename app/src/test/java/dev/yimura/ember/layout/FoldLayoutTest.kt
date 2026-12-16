package dev.yimura.ember.layout

import org.junit.Assert.assertEquals
import org.junit.Test

class FoldLayoutTest {
    private fun hinge(
        orientation: Hinge.Orientation,
        separating: Boolean = true,
        halfOpened: Boolean = false,
        start: Float = 400f,
        end: Float = 410f,
    ) = Hinge(orientation, separating, halfOpened, start, end)

    @Test
    fun `the cover screen is compact`() = assertEquals(HomeLayout.Compact, FoldLayout.choose(412f, null))

    @Test
    fun `a flat inner screen splits by fraction`() {
        val layout = FoldLayout.choose(840f, null) as HomeLayout.TwoPane
        assertEquals(840f * FoldLayout.HOME_PANE_FRACTION, layout.splitDp, 0.001f)
        assertEquals(0f, layout.gapDp, 0f)
    }

    @Test
    fun `a flat hinge that does not separate is ignored`() {
        val layout = FoldLayout.choose(840f, hinge(Hinge.Orientation.Vertical, separating = false))
        assertEquals(HomeLayout.TwoPane(840f * FoldLayout.HOME_PANE_FRACTION, 0f), layout)
    }

    @Test
    fun `a separating vertical hinge sets the split and the gap`() {
        val layout = FoldLayout.choose(840f, hinge(Hinge.Orientation.Vertical, start = 420f, end = 430f))
        assertEquals(HomeLayout.TwoPane(420f, 10f), layout)
    }

    @Test
    fun `a half-opened horizontal hinge is tabletop`() {
        val layout = FoldLayout.choose(840f, hinge(Hinge.Orientation.Horizontal, halfOpened = true, start = 500f, end = 506f))
        assertEquals(HomeLayout.Tabletop(500f, 506f), layout)
    }

    @Test
    fun `a flat horizontal hinge is not tabletop`() {
        val layout = FoldLayout.choose(840f, hinge(Hinge.Orientation.Horizontal, halfOpened = false))
        assertEquals(HomeLayout.TwoPane(840f * FoldLayout.HOME_PANE_FRACTION, 0f), layout)
    }

    @Test
    fun `a narrow window stays compact even with a vertical hinge`() {
        assertEquals(HomeLayout.Compact, FoldLayout.choose(500f, hinge(Hinge.Orientation.Vertical)))
    }
}
