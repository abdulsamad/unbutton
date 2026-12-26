package dev.abdulsamad.unbutton.wake

/** What happened between the screen turning off and on again, for the "Test wake" screen. */
data class WakeResult(val outcome: Outcome, val wokeAfterMs: Long = 0) {
    enum class Outcome { WOKE, TOO_SLOW, TOO_SOON, NOT_SEEN, SCREEN_STAYED_OFF }
}

/** Collects one [WakeResult] per time the screen is off. No Android types, so it is unit testable. */
class WakeTest {
    private var lastCover: Cover? = null
    private var waveAt: Long? = null

    fun onScreenOff() {
        lastCover = null
        waveAt = null
    }

    fun onCover(cover: Cover, nowMs: Long) {
        lastCover = cover
        // The first wave is the one that should have woken the phone.
        if (cover == Cover.WAVE && waveAt == null) waveAt = nowMs
    }

    fun onScreenOn(nowMs: Long): WakeResult {
        waveAt?.let {
            val took = nowMs - it
            // Later than this, something other than the wave turned the screen on.
            return if (took <= WAKE_LIMIT_MS) {
                WakeResult(WakeResult.Outcome.WOKE, took)
            } else {
                WakeResult(WakeResult.Outcome.SCREEN_STAYED_OFF)
            }
        }
        return WakeResult(
            when (lastCover) {
                Cover.TOO_SLOW -> WakeResult.Outcome.TOO_SLOW
                Cover.TOO_SOON -> WakeResult.Outcome.TOO_SOON
                else -> WakeResult.Outcome.NOT_SEEN
            },
        )
    }

    private companion object {
        const val WAKE_LIMIT_MS = 3_000L
    }
}
