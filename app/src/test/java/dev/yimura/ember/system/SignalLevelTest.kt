package dev.yimura.ember.system

import org.junit.Assert.assertEquals
import org.junit.Test

class SignalLevelTest {
    private val wifi = SignalLevel.Radio.Wifi
    private val cellular = SignalLevel.Radio.Cellular

    @Test
    fun `a strong wifi signal is four bars`() = assertEquals(4, SignalLevel.fromDbm(-50, wifi))

    @Test
    fun `wifi thresholds step down one bar at a time`() {
        assertEquals(3, SignalLevel.fromDbm(-60, wifi))
        assertEquals(2, SignalLevel.fromDbm(-70, wifi))
        assertEquals(1, SignalLevel.fromDbm(-80, wifi))
    }

    @Test
    fun `a signal below the last threshold is no bars`() = assertEquals(0, SignalLevel.fromDbm(-95, wifi))

    @Test
    fun `the threshold itself counts for the higher level`() = assertEquals(4, SignalLevel.fromDbm(-55, wifi))

    @Test
    fun `cellular uses its own thresholds`() {
        assertEquals(4, SignalLevel.fromDbm(-80, cellular))
        assertEquals(2, SignalLevel.fromDbm(-100, cellular))
        assertEquals(0, SignalLevel.fromDbm(-120, cellular))
    }

    @Test
    fun `an unknown reading is shown as full rather than empty`() = assertEquals(4, SignalLevel.fromDbm(Int.MIN_VALUE, wifi))
}
