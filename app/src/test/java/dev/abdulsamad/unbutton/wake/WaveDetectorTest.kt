package dev.abdulsamad.unbutton.wake

import org.junit.Assert.assertEquals
import org.junit.Test

class WaveDetectorTest {
    /** Screen goes off at 0, then each reading is (near, time in ms). */
    private fun wakes(vararg readings: Pair<Boolean, Long>): Int {
        val detector = WaveDetector(windowMs = 1_500, settleMs = 2_000)
        detector.onScreenOff(0)
        return readings.count { (near, at) -> detector.onProximityChanged(near, at) }
    }

    private fun near(at: Long) = true to at
    private fun far(at: Long) = false to at

    @Test fun `simple wave wakes`() = assertEquals(1, wakes(far(10), near(5000), far(5400)))

    @Test fun `wave lasting exactly the window wakes`() =
        assertEquals(1, wakes(far(10), near(5000), far(6500)))

    @Test fun `slower than the window is ignored`() =
        assertEquals(0, wakes(far(10), near(5000), far(6501)))

    @Test fun `wave during settle time is ignored`() =
        assertEquals(0, wakes(far(10), near(500), far(900)))

    @Test fun `wave starting during settle time is ignored`() =
        assertEquals(0, wakes(far(10), near(1900), far(2300)))

    @Test fun `wave starting as settle time ends wakes`() =
        assertEquals(1, wakes(far(10), near(2000), far(2400)))

    @Test fun `going into a pocket is ignored`() = assertEquals(0, wakes(far(10), near(5000)))

    @Test fun `coming out of a pocket is ignored`() = assertEquals(0, wakes(near(10), far(60000)))

    @Test fun `brief gap while covered is ignored`() =
        assertEquals(0, wakes(near(10), far(9000), near(9300)))

    @Test fun `repeated readings count once`() =
        assertEquals(1, wakes(far(10), near(5000), near(5200), far(5400)))

    @Test fun `first reading is state, not a change`() =
        assertEquals(0, wakes(near(5000), far(5200)))

    @Test fun `two waves wake twice`() =
        assertEquals(2, wakes(far(10), near(5000), far(5300), near(6000), far(6300)))

    @Test fun `wave after a slow cover wakes`() =
        assertEquals(1, wakes(far(10), near(5000), far(9000), near(10000), far(10300)))
}
