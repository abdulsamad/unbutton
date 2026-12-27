package dev.abdulsamad.unbutton.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.res.Configuration
import android.view.accessibility.AccessibilityEvent
import dev.abdulsamad.unbutton.overlay.OverlayController
import dev.abdulsamad.unbutton.power.BatteryAlerts
import dev.abdulsamad.unbutton.update.UpdateChecks
import dev.abdulsamad.unbutton.wake.WakeSensorService

/**
 * Owns the overlay and global actions. Direct-boot aware, so it may run before
 * the first unlock. It never reads screen content.
 */
class UnbuttonAccessibilityService : AccessibilityService() {
    private var overlay: OverlayController? = null
    private var batteryAlerts: BatteryAlerts? = null

    override fun onServiceConnected() {
        connected = this
        WakeSensorService.sync(this)
        overlay = OverlayController(this).also { it.start() }
        batteryAlerts = BatteryAlerts(this).also { it.start() }
        // Android forgets the check after a restart.
        UpdateChecks.sync(this)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        overlay?.stop()
        overlay = null
        batteryAlerts?.stop()
        batteryAlerts = null
        connected = null
        return super.onUnbind(intent)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        overlay?.onConfigurationChanged()
    }

    /** Call after changing a handle setting. */
    fun refreshOverlay() {
        overlay?.refresh()
    }

    // Required overrides. The service subscribes to no events.
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    companion object {
        /** The bound service, or null while accessibility access is off. Main thread only. */
        var connected: UnbuttonAccessibilityService? = null
            private set
    }
}
