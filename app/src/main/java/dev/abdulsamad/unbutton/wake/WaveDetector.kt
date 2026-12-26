package dev.abdulsamad.unbutton.wake

/**
 * Detects a wave: the sensor goes from uncovered to covered and back within
 * the window given to [onScreenOff]. Ending uncovered is required, so going into a pocket, staying in
 * one or being pulled out of one does not count. Covers that begin within
 * [settleMs] of the screen turning off are ignored.
 * No Android types, so it is unit testable.
 */
class WaveDetector(private val settleMs: Long = 2_000) {
    private var windowMs = QUICK_MS
    private var screenOffAt = 0L
    private var lastNear: Boolean? = null
    private var coveredAt: Long? = null

    fun onScreenOff(nowMs: Long, windowMs: Long) {
        this.windowMs = windowMs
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

    companion object {
        const val QUICK_MS = 1_500L

        /** For people who move slowly. Easier to trigger by accident, so it is off by default. */
        const val SLOW_MS = 3_000L
    }
}
