package dev.abdulsamad.unbutton.overlay

import android.annotation.SuppressLint
import android.graphics.PixelFormat
import android.graphics.Point
import android.graphics.Rect
import android.os.Build
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import android.view.WindowManager.LayoutParams

/** The part of the screen clear of system bars and display cutouts. */
internal fun WindowManager.safeArea(density: Float): Rect {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val metrics = maximumWindowMetrics
        val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
            WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout(),
        )
        val bounds = metrics.bounds
        return Rect(insets.left, insets.top, bounds.width() - insets.right, bounds.height() - insets.bottom)
    }
    // Android 9 and 10 cannot report insets here, so keep a bar's height clear.
    val size = Point()
    @Suppress("DEPRECATION")
    defaultDisplay.getRealSize(size)
    val bar = (48 * density).toInt()
    val side = if (size.x > size.y) bar else 0
    return Rect(side, bar, size.x - side, size.y - bar)
}

/** Window parameters shared by the handle and the panel. Positions are full-screen pixels. */
@SuppressLint("RtlHardcoded") // Positions are absolute, so left means left.
internal fun overlayParams(width: Int, height: Int, extraFlags: Int = 0) = LayoutParams(
    width,
    height,
    LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
    LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_NOT_TOUCH_MODAL or
        LayoutParams.FLAG_LAYOUT_IN_SCREEN or LayoutParams.FLAG_LAYOUT_NO_LIMITS or extraFlags,
    PixelFormat.TRANSLUCENT,
).apply {
    gravity = Gravity.TOP or Gravity.LEFT
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        layoutInDisplayCutoutMode = LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        fitInsetsTypes = 0
    } else {
        layoutInDisplayCutoutMode = LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
    }
}
