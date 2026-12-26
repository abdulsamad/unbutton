package dev.abdulsamad.unbutton.overlay

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import dev.abdulsamad.unbutton.R
import dev.abdulsamad.unbutton.settings.SettingsStore
import dev.abdulsamad.unbutton.ui.Motion
import kotlin.math.hypot

/** The draggable handle. Follows the finger, then glides to an edge and remembers its place. */
internal class HandleWindow(
    context: Context,
    private val windows: WindowManager,
    private val settings: SettingsStore,
    private val onTap: () -> Unit,
) {
    private val density = context.resources.displayMetrics.density
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val view = HandleView(context)
    private val params = overlayParams(0, 0)
    private var snap: ValueAnimator? = null
    private var shown = false

    val onRight get() = settings.handleOnRight
    val centerY get() = params.y + params.height / 2

    init {
        view.contentDescription = context.getString(R.string.controls)
        view.setOnClickListener { onTap() }
        listenForTouch()
        applySettings()
    }

    fun show() {
        if (shown) return
        applySettings()
        windows.addView(view, params)
        shown = true
    }

    fun hide() {
        if (!shown) return
        shown = false
        snap?.cancel()
        windows.removeViewImmediate(view)
    }

    /** Re-reads size, opacity and position. Also call after a rotation. */
    fun applySettings() {
        snap?.cancel()
        val size = SIZES[settings.handleSize.coerceIn(SIZES.indices)]
        view.barWidth = size.barDp * density
        view.onRight = settings.handleOnRight
        view.alpha = settings.handleOpacity / 100f
        params.width = (size.touchDp * density).toInt()
        params.height = (size.heightDp * density).toInt()
        val area = windows.safeArea(density)
        params.x = if (settings.handleOnRight) area.right - params.width else area.left
        params.y = area.top + ((area.height() - params.height) * settings.handlePosition).toInt()
        update()
    }

    private fun update() {
        if (shown) windows.updateViewLayout(view, params)
    }

    @SuppressLint("ClickableViewAccessibility") // A tap calls performClick below.
    private fun listenForTouch() {
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var dragging = false
        var tracker: VelocityTracker? = null

        view.setOnTouchListener { v: View, event: MotionEvent ->
            // The window moves with the finger, so measure speed in screen coordinates.
            val screenEvent = MotionEvent.obtain(event).apply { setLocation(event.rawX, event.rawY) }
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    snap?.cancel()
                    downX = event.rawX
                    downY = event.rawY
                    startX = params.x
                    startY = params.y
                    dragging = false
                    tracker = VelocityTracker.obtain().apply { addMovement(screenEvent) }
                    v.alpha = 1f
                }
                MotionEvent.ACTION_MOVE -> {
                    tracker?.addMovement(screenEvent)
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY
                    if (!dragging && hypot(dx, dy) > touchSlop) dragging = true
                    if (dragging) {
                        val area = windows.safeArea(density)
                        params.x = (startX + dx.toInt()).coerceIn(area.left, area.right - params.width)
                        params.y = (startY + dy.toInt()).coerceIn(area.top, area.bottom - params.height)
                        update()
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.alpha = settings.handleOpacity / 100f
                    tracker?.computeCurrentVelocity(1000)
                    if (dragging) {
                        settle(tracker?.xVelocity ?: 0f)
                    } else if (event.actionMasked == MotionEvent.ACTION_UP) {
                        v.performClick()
                    }
                    tracker?.recycle()
                    tracker = null
                }
            }
            screenEvent.recycle()
            true
        }
    }

    private fun settle(velocityX: Float) {
        val area = windows.safeArea(density)
        val toRight = HandleSnap.snapsRight(
            params.x + params.width / 2f - area.left, velocityX, area.width(),
        )
        settings.handleOnRight = toRight
        settings.handlePosition = (params.y - area.top) / (area.height() - params.height).toFloat()
        view.onRight = toRight
        snap = ValueAnimator.ofInt(params.x, if (toRight) area.right - params.width else area.left).apply {
            duration = Motion.MOVE_MS
            interpolator = Motion.EASE_OUT
            addUpdateListener {
                params.x = it.animatedValue as Int
                update()
            }
            start()
        }
    }

    private class Size(val barDp: Int, val heightDp: Int, val touchDp: Int)

    private companion object {
        val SIZES = listOf(Size(5, 64, 24), Size(7, 88, 28), Size(10, 120, 36))
    }
}
