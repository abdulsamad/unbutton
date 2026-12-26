package dev.abdulsamad.unbutton.overlay

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import dev.abdulsamad.unbutton.action.DeviceActions
import dev.abdulsamad.unbutton.settings.SettingsStore

/** Decides when the handle and the panel are visible. Only one of them shows at a time. */
class OverlayController(private val service: AccessibilityService) {
    private val windows = service.getSystemService(WindowManager::class.java)
    private val keyguard = service.getSystemService(KeyguardManager::class.java)
    private val settings = SettingsStore(service)
    private val handle = HandleWindow(service, windows, settings, onTap = ::openPanel)
    private val handler = Handler(Looper.getMainLooper())
    private var panel: PanelWindow? = null

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF) panel?.closeNow()
            refresh()
        }
    }

    fun start() {
        service.registerReceiver(
            screenReceiver,
            IntentFilter(Intent.ACTION_SCREEN_ON).apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_USER_PRESENT)
            },
        )
        refresh()
    }

    fun stop() {
        handler.removeCallbacksAndMessages(null)
        service.unregisterReceiver(screenReceiver)
        panel?.closeNow()
        handle.hide()
    }

    /** Applies changed settings, a rotation or a lock state change. */
    fun refresh() {
        val hidden = !settings.handleEnabled ||
            (settings.hideOnLockScreen && keyguard.isKeyguardLocked)
        if (hidden) panel?.closeNow()
        if (hidden || panel != null) {
            handle.hide()
        } else {
            handle.applySettings()
            handle.show()
        }
    }

    fun onConfigurationChanged() {
        panel?.closeNow()
        refresh()
    }

    private fun openPanel() {
        if (panel != null) return
        panel = PanelWindow(
            service, windows, handle.onRight, handle.centerY,
            onScreenshot = ::takeScreenshot,
            onClosed = {
                panel = null
                refresh()
            },
        ).also { it.open() }
        handle.hide()
    }

    /** Keeps the handle out of the picture. */
    private fun takeScreenshot() {
        panel?.closeNow()
        handle.hide()
        DeviceActions.takeScreenshot()
        handler.postDelayed(::refresh, SCREENSHOT_MS)
    }

    private companion object {
        const val SCREENSHOT_MS = 1_000L
    }
}
