package dev.abdulsamad.unbutton.ui

import android.view.animation.PathInterpolator

/**
 * Shared motion values. Easing is Material 3 "emphasized decelerate": fast start,
 * soft landing. Exits are shorter than entrances. Android scales every duration
 * to zero when the user removes animations, so no separate check is needed.
 */
object Motion {
    val EASE_OUT = PathInterpolator(0.05f, 0.7f, 0.1f, 1f)
    const val PRESS_MS = 120L
    const val EXIT_MS = 120L
    const val ENTER_MS = 200L
    const val MOVE_MS = 300L
    const val PRESSED_SCALE = 0.97f
    const val ENTER_SCALE = 0.95f
}
