package dev.abdulsamad.unbutton.overlay

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.Rect
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import android.view.View.MeasureSpec
import android.view.WindowManager
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.FrameLayout
import dev.abdulsamad.unbutton.R
import dev.abdulsamad.unbutton.action.DeviceActions
import dev.abdulsamad.unbutton.settings.SettingsStore
import dev.abdulsamad.unbutton.ui.Motion
import dev.abdulsamad.unbutton.ui.MorphButton
import dev.abdulsamad.unbutton.volume.VolumeController

/** The controls panel. One instance per opening. Grows out of the handle and closes back into it. */
internal class PanelWindow(
    service: AccessibilityService,
    private val windows: WindowManager,
    private val onRight: Boolean,
    private val anchorY: Int,
    private val onScreenshot: () -> Unit,
    private val onClosed: () -> Unit,
) {
    private val context: Context = ContextThemeWrapper(service, R.style.Theme_Unbutton)
    private val handler = Handler(Looper.getMainLooper())
    private val view = LayoutInflater.from(context)
        .inflate(R.layout.overlay_panel, FrameLayout(context), false) as PanelView
    private val volume = VolumeController(context)
    private val volumeSection = VolumeSection(view, volume, onResize = ::place, onLeave = ::close)
    private val params = overlayParams(0, 0, WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH)
    private val accessibility = context.getSystemService(AccessibilityManager::class.java)
    private val cameras = context.getSystemService(CameraManager::class.java)

    /** Looked up once per opening, because asking about every camera can be slow. */
    private val flashCamera = DeviceActions.flashCameraId(context)
    private val closeWhenIdle = Runnable { close() }
    private var open = false

    private val torch = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == flashCamera) flashlight.isSelected = enabled
        }
    }
    private val powerWarning get() = view.findViewById<View>(R.id.power_warning)
    private val flashlight get() = view.findViewById<MorphButton>(R.id.flashlight)

    fun open() {
        open = true
        bindActions()
        place()
        windows.addView(view, params)
        volume.listen(volumeSection::refresh)
        cameras.registerTorchCallback(torch, handler)
        restartIdleTimer()

        view.pivotX = if (onRight) params.width.toFloat() else 0f
        view.pivotY = (anchorY - params.y).toFloat()
        view.scaleX = Motion.ENTER_SCALE
        view.scaleY = Motion.ENTER_SCALE
        view.alpha = 0f
        view.animate().scaleX(1f).scaleY(1f).alpha(1f)
            .setDuration(Motion.ENTER_MS).setInterpolator(Motion.EASE_OUT)
    }

    fun close() {
        if (!release()) return
        view.animate().scaleX(Motion.ENTER_SCALE).scaleY(Motion.ENTER_SCALE).alpha(0f)
            .setDuration(Motion.EXIT_MS).setInterpolator(Motion.EASE_OUT)
            .withEndAction { windows.removeViewImmediate(view) }
        onClosed()
    }

    /** Closes without animation, for actions that take over the screen. */
    fun closeNow() {
        if (!release()) return
        view.animate().cancel()
        windows.removeViewImmediate(view)
        onClosed()
    }

    private fun release(): Boolean {
        if (!open) return false
        open = false
        handler.removeCallbacks(closeWhenIdle)
        cameras.unregisterTorchCallback(torch)
        volume.stopListening()
        return true
    }

    private fun bindActions() {
        view.onTouchInside = ::restartIdleTimer
        view.onTouchOutside = ::close
        view.accessibilityPaneTitle = context.getString(R.string.controls)
        view.accessibilityDelegate = object : View.AccessibilityDelegate() {
            override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfo) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                info.isDismissable = true
                info.addAction(
                    AccessibilityNodeInfo.AccessibilityAction(
                        AccessibilityNodeInfo.ACTION_DISMISS, context.getString(R.string.close_controls),
                    ),
                )
            }

            override fun performAccessibilityAction(host: View, action: Int, args: Bundle?): Boolean {
                if (action == AccessibilityNodeInfo.ACTION_DISMISS) {
                    close()
                    return true
                }
                return super.performAccessibilityAction(host, action, args)
            }
        }
        onClick(R.id.lock) { closeNow(); DeviceActions.lock() }
        onClick(R.id.power) {
            if (SettingsStore(context).powerButtonBroken) togglePowerWarning() else openPowerMenu()
        }
        onClick(R.id.power_continue) { openPowerMenu() }
        onClick(R.id.screenshot) { onScreenshot() }
        onClick(R.id.flashlight) { DeviceActions.setFlashlight(context, !flashlight.isSelected) }
        flashlight.isEnabled = flashCamera != null
    }

    private fun openPowerMenu() {
        closeNow()
        DeviceActions.openPowerMenu()
    }

    /** Powering off could strand a phone with a broken power button, so explain that first. */
    private fun togglePowerWarning() {
        powerWarning.visibility = if (powerWarning.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        place()
        restartIdleTimer()
    }

    private fun onClick(id: Int, action: () -> Unit) =
        view.findViewById<View>(id).setOnClickListener { action() }

    /** Sizes the panel to its content and keeps it beside the handle, inside the safe area. */
    private fun place() {
        val resources = context.resources
        val margin = resources.getDimensionPixelSize(R.dimen.panel_margin)
        val area = Rect(windows.safeArea(resources.displayMetrics.density)).apply { inset(margin, margin) }
        params.width = minOf(resources.getDimensionPixelSize(R.dimen.panel_width), area.width())
        view.measure(
            MeasureSpec.makeMeasureSpec(params.width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
        )
        params.height = minOf(view.measuredHeight, area.height())
        params.x = if (onRight) area.right - params.width else area.left
        params.y = (anchorY - params.height / 2).coerceIn(area.top, area.bottom - params.height)
        if (view.isAttachedToWindow) windows.updateViewLayout(view, params)
    }

    /** Waits longer when the user asked Android for more time, and stays open for TalkBack. */
    private fun restartIdleTimer() {
        handler.removeCallbacks(closeWhenIdle)
        if (!open || accessibility.isTouchExplorationEnabled) return
        val idle = if (powerWarning.visibility == View.VISIBLE) IDLE_READING_MS else IDLE_MS
        val delay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            accessibility.getRecommendedTimeoutMillis(idle, AccessibilityManager.FLAG_CONTENT_CONTROLS)
        } else {
            idle
        }
        handler.postDelayed(closeWhenIdle, delay.toLong())
    }

    private companion object {
        const val IDLE_MS = 4_000
        const val IDLE_READING_MS = 12_000
    }
}
