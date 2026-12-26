package dev.abdulsamad.unbutton.ui

import android.animation.ValueAnimator
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.util.AttributeSet
import android.widget.ImageButton
import dev.abdulsamad.unbutton.R

/**
 * Round Material 3 icon button. The shape tightens and the button shrinks
 * slightly the moment it is touched. Set [isSelected] for the "on" color.
 */
class MorphButton(context: Context, attrs: AttributeSet?) : ImageButton(context, attrs) {
    private val shape = GradientDrawable()
    private val pressedCorner = 12 * resources.displayMetrics.density
    private var press = 0f
    private var animator: ValueAnimator? = null

    init {
        background = RippleDrawable(
            ColorStateList.valueOf(context.getColor(R.color.outline_variant)), shape, null,
        )
        stateListAnimator = null
        scaleType = ScaleType.CENTER
        updateColors()
    }

    override fun setSelected(selected: Boolean) {
        super.setSelected(selected)
        updateColors()
    }

    override fun setPressed(pressed: Boolean) {
        val changed = pressed != isPressed
        super.setPressed(pressed)
        if (changed) animatePress(if (pressed) 1f else 0f)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        applyPress()
    }

    /** Starts from the current value, so a quick tap reverses smoothly. */
    private fun animatePress(target: Float) {
        animator?.cancel()
        animator = ValueAnimator.ofFloat(press, target).apply {
            duration = Motion.PRESS_MS
            interpolator = Motion.EASE_OUT
            addUpdateListener {
                press = it.animatedValue as Float
                applyPress()
            }
            start()
        }
    }

    private fun applyPress() {
        val round = height / 2f
        shape.cornerRadius = round + (pressedCorner - round) * press
        scaleX = 1 + (Motion.PRESSED_SCALE - 1) * press
        scaleY = scaleX
    }

    private fun updateColors() {
        shape.setColor(context.getColor(if (isSelected) R.color.primary else R.color.secondary_container))
        imageTintList = ColorStateList.valueOf(
            context.getColor(if (isSelected) R.color.on_primary else R.color.on_secondary_container),
        )
    }
}
