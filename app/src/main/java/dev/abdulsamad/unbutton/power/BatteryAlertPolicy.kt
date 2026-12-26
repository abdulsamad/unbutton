package dev.abdulsamad.unbutton.power

/**
 * Decides when to alert: 20, 10 and 5 percent, once each per discharge cycle.
 * Charging starts a new cycle. No Android types, so it is unit testable.
 */
class BatteryAlertPolicy {
    /** Returns the threshold to alert for, or null. */
    fun onBatteryChanged(percent: Int, charging: Boolean): Int? = TODO("Power stage")
}
