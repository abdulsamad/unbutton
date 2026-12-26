package dev.abdulsamad.unbutton.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.SeekBar
import dev.abdulsamad.unbutton.R

/**
 * Material 3 slider: thick track, bar-shaped handle and a gap between them.
 * Extends SeekBar for touch, keyboard and TalkBack support; only drawing is ours.
 */
class LevelSlider(context: Context, attrs: AttributeSet?) : SeekBar(context, attrs) {
    /** Called only when the user moves the slider. */
    var onUserChange: ((Int) -> Unit)? = null

    private val density = resources.displayMetrics.density
    private val active = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.getColor(R.color.primary) }
    private val inactive = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.getColor(R.color.secondary_container) }
    private val path = Path()

    init {
        thumb = null
        progressDrawable = null
        background = null
        val inset = (4 * density).toInt()
        setPadding(inset, 0, inset, 0)
        setOnSeekBarChangeListener(object : OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, value: Int, fromUser: Boolean) {
                if (!fromUser) return
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onUserChange?.invoke(value)
            }
            override fun onStartTrackingTouch(bar: SeekBar) = invalidate()
            override fun onStopTrackingTouch(bar: SeekBar) = invalidate()
        })
    }

    override fun onDraw(canvas: Canvas) {
        // Taller sliders get a thicker track, as in the Material 3 size steps.
        val track = (if (height > 50 * density) 40 else 16) * density
        val outer = if (track > 20 * density) 12 * density else track / 2
        val gap = 6 * density
        val handleWidth = (if (isPressed) 2 else 4) * density
        val range = (max - min).coerceAtLeast(1)
        val span = width - paddingLeft - paddingRight
        val x = paddingLeft + span * (progress - min) / range.toFloat()
        val top = (height - track) / 2f
        val alpha = if (isEnabled) 255 else 97
        active.alpha = alpha
        inactive.alpha = alpha

        canvas.save()
        if (layoutDirection == View.LAYOUT_DIRECTION_RTL) canvas.scale(-1f, 1f, width / 2f, 0f)
        segment(canvas, 0f, x - gap, top, track, outer, 2 * density, active)
        segment(canvas, x + gap, width.toFloat(), top, track, 2 * density, outer, inactive)
        val handleHeight = minOf(height.toFloat(), track + 28 * density)
        canvas.drawRoundRect(
            x - handleWidth / 2, (height - handleHeight) / 2, x + handleWidth / 2, (height + handleHeight) / 2,
            handleWidth / 2, handleWidth / 2, active,
        )
        canvas.restore()
    }

    private fun segment(
        canvas: Canvas, left: Float, right: Float, top: Float, track: Float,
        startCorner: Float, endCorner: Float, paint: Paint,
    ) {
        if (right - left < 2 * density) return
        val s = minOf(startCorner, right - left)
        val e = minOf(endCorner, right - left)
        path.rewind()
        path.addRoundRect(
            left, top, right, top + track, floatArrayOf(s, s, e, e, e, e, s, s), Path.Direction.CW,
        )
        canvas.drawPath(path, paint)
    }
}
