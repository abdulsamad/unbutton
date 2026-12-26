package dev.abdulsamad.unbutton.wake

import dev.abdulsamad.unbutton.wake.WakeResult.Outcome
import org.junit.Assert.assertEquals
import org.junit.Test

class WakeTestTest {
    private fun result(vararg covers: Pair<Cover, Long>, screenOnAt: Long): WakeResult {
        val test = WakeTest()
        test.onScreenOff()
        covers.forEach { (cover, at) -> test.onCover(cover, at) }
        return test.onScreenOn(screenOnAt)
    }

    @Test fun `wave then screen on reports the time`() =
        assertEquals(WakeResult(Outcome.WOKE, 500), result(Cover.WAVE to 5000, screenOnAt = 5500))

    @Test fun `wave works after a failed try`() =
        assertEquals(WakeResult(Outcome.WOKE, 400), result(Cover.TOO_SOON to 2500, Cover.WAVE to 6000, screenOnAt = 6400))

    @Test fun `last failed try is explained`() {
        assertEquals(Outcome.TOO_SLOW, result(Cover.TOO_SOON to 2500, Cover.TOO_SLOW to 9000, screenOnAt = 20000).outcome)
        assertEquals(Outcome.TOO_SOON, result(Cover.TOO_SOON to 2500, screenOnAt = 20000).outcome)
    }

    @Test fun `no cover is not seen`() = assertEquals(Outcome.NOT_SEEN, result(screenOnAt = 20000).outcome)

    @Test fun `wave without the screen turning on is reported`() =
        assertEquals(Outcome.SCREEN_STAYED_OFF, result(Cover.WAVE to 5000, Cover.WAVE to 19000, screenOnAt = 20000).outcome)

    @Test fun `each screen off starts again`() {
        val test = WakeTest()
        test.onCover(Cover.WAVE, 1000)
        test.onScreenOff()
        assertEquals(Outcome.NOT_SEEN, test.onScreenOn(1500).outcome)
    }
}
