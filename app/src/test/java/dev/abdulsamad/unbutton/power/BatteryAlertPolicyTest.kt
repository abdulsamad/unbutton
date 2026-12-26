package dev.abdulsamad.unbutton.power

import org.junit.Assert.assertEquals
import org.junit.Test

class BatteryAlertPolicyTest {
    private val policy = BatteryAlertPolicy()

    private fun drain(vararg levels: Int) = levels.map { policy.onBatteryChanged(it, pluggedIn = false) }

    @Test fun `alerts once at each threshold`() = assertEquals(
        listOf(null, 20, null, 10, null, 5, null),
        drain(21, 20, 19, 10, 9, 5, 4),
    )

    @Test fun `repeated readings do not repeat an alert`() =
        assertEquals(listOf(20, null, null), drain(20, 20, 20))

    @Test fun `a jump past several thresholds alerts only for the lowest`() =
        assertEquals(listOf(null, 5, null), drain(30, 4, 3))

    @Test fun `a level that bounces up does not repeat an alert`() =
        assertEquals(listOf(10, null, null), drain(10, 11, 10))

    @Test fun `never alerts while plugged in`() =
        assertEquals(null, policy.onBatteryChanged(5, pluggedIn = true))

    @Test fun `plugging in starts a new cycle`() {
        drain(20, 10)
        policy.onBatteryChanged(30, pluggedIn = true)
        assertEquals(listOf(null, 20, 10), drain(30, 20, 10))
    }

    @Test fun `a restarted process does not repeat an alert`() {
        drain(20, 10)
        val restarted = BatteryAlertPolicy(policy.lastAlert)
        assertEquals(null, restarted.onBatteryChanged(9, pluggedIn = false))
        assertEquals(5, restarted.onBatteryChanged(5, pluggedIn = false))
    }
}
