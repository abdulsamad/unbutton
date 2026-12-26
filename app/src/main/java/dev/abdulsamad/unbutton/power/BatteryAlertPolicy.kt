package dev.abdulsamad.unbutton.power

/**
 * Decides when to alert: 20, 10 and 5 percent, once each per discharge cycle.
 * Plugging in starts a new cycle. No Android types, so it is unit testable.
 *
 * [lastAlert] is the threshold last alerted for in this cycle, or [NONE]. Save it
 * and pass it back in, so a restarted process does not repeat an alert.
 */
class BatteryAlertPolicy(lastAlert: Int = NONE) {
    var lastAlert = lastAlert
        private set

    /** Returns the threshold to alert for, or null. After a big drop, only the lowest counts. */
    fun onBatteryChanged(percent: Int, pluggedIn: Boolean): Int? {
        if (pluggedIn) {
            lastAlert = NONE
            return null
        }
        val reached = THRESHOLDS.lastOrNull { percent <= it } ?: return null
        if (reached >= lastAlert) return null
        lastAlert = reached
        return reached
    }

    companion object {
        const val NONE = 101
        const val CRITICAL = 5
        private val THRESHOLDS = listOf(20, 10, CRITICAL)
    }
}
