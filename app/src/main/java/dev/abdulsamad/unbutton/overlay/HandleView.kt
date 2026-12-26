package dev.abdulsamad.unbutton.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import dev.abdulsamad.unbutton.R

/** The slim bar on the screen edge. White with a dark outline, so it shows on any background. */
@SuppressLint("ViewConstructor")
internal class HandleView(context: Context) : View(context) {
    var onRight = true
        set(value) { field = value; invalidate() }
    var barWidth = 0f
        set(value) { field = value; invalidate() }

    private val density = resources.displayMetrics.density
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.getColor(R.color.on_surface) }
    private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.surface)
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * density
    }

    override fun onDraw(canvas: Canvas) {
        val margin = 3 * density
        val left = if (onRight) width - margin - barWidth else margin
        val radius = barWidth / 2
        canvas.drawRoundRect(left, margin, left + barWidth, height - margin, radius, radius, fill)
        canvas.drawRoundRect(left, margin, left + barWidth, height - margin, radius, radius, outline)
    }
}
