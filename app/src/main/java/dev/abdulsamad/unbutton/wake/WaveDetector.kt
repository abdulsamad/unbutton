package dev.abdulsamad.unbutton.wake

/** How one cover of the sensor ended. Only [WAVE] wakes the phone. */
enum class Cover { WAVE, TOO_SLOW, TOO_SOON }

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

    /** Returns how a cover ended when this reading ends one, otherwise null. */
    fun onProximityChanged(near: Boolean, nowMs: Long): Cover? {
        val previous = lastNear
        lastNear = near
        // The first reading is the current state, not a change.
        if (previous == null || previous == near) return null

        if (near) {
            coveredAt = nowMs
            return null
        }
        val start = coveredAt ?: return null
        coveredAt = null
        return when {
            start - screenOffAt < settleMs -> Cover.TOO_SOON
            nowMs - start > windowMs -> Cover.TOO_SLOW
            else -> Cover.WAVE
        }
    }

    companion object {
        const val QUICK_MS = 1_500L

        /** For people who move slowly. Easier to trigger by accident, so it is off by default. */
        const val SLOW_MS = 3_000L
    }
}
