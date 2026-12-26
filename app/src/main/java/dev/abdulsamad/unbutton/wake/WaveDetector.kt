package dev.abdulsamad.unbutton.wake

/**
 * Detects a wave: the sensor goes from uncovered to covered and back within
 * [windowMs]. Ending uncovered is required, so going into a pocket, staying in
 * one or being pulled out of one does not count. Covers that begin within
 * [settleMs] of the screen turning off are ignored.
 * No Android types, so it is unit testable.
 */
class WaveDetector(
    private val windowMs: Long = 1_500,
    private val settleMs: Long = 2_000,
) {
    private var screenOffAt = 0L
    private var lastNear: Boolean? = null
    private var coveredAt: Long? = null

    fun onScreenOff(nowMs: Long) {
        screenOffAt = nowMs
        lastNear = null
        coveredAt = null
    }

    /** Returns true when this reading completes a wave. */
    fun onProximityChanged(near: Boolean, nowMs: Long): Boolean {
        val previous = lastNear
        lastNear = near
        // The first reading is the current state, not a change.
        if (previous == null || previous == near) return false

        if (near) {
            coveredAt = nowMs.takeIf { it - screenOffAt >= settleMs }
            return false
        }
        val start = coveredAt ?: return false
        coveredAt = null
        return nowMs - start <= windowMs
    }
}
