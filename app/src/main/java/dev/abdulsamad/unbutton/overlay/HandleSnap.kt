package dev.abdulsamad.unbutton.overlay

/** Where a released handle lands. No Android types, so it is unit testable. */
object HandleSnap {
    /** Snaps to the edge the handle was heading for, so a flick can cross the screen. */
    fun snapsRight(centerX: Float, velocityX: Float, screenWidth: Int): Boolean {
        val projected = centerX + velocityX / 1000 * DECELERATION / (1 - DECELERATION)
        return projected > screenWidth / 2f
    }

    private const val DECELERATION = 0.99f
}
