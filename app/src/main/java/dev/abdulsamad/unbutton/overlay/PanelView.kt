package dev.abdulsamad.unbutton.overlay

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.widget.ScrollView

/** Panel root. Scrolls when it does not fit, and reports touches inside and outside. */
internal class PanelView(context: Context, attrs: AttributeSet?) : ScrollView(context, attrs) {
    init {
        clipToOutline = true
    }

    var onTouchInside: (() -> Unit)? = null
    var onTouchOutside: (() -> Unit)? = null

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_OUTSIDE) {
            onTouchOutside?.invoke()
            return true
        }
        onTouchInside?.invoke()
        return super.dispatchTouchEvent(event)
    }
}
