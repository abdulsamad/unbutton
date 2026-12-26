package dev.abdulsamad.unbutton.action

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import dev.abdulsamad.unbutton.service.UnbuttonAccessibilityService

/**
 * Single entry point for device actions, shared by the overlay, tile, shortcut
 * and app screens. Each returns false when the system rejects it. All except the
 * flashlight also need the accessibility service to be on.
 */
object DeviceActions {
    fun lock(): Boolean = perform(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)

    /** Opens the system power menu. The app cannot restart or power off directly. */
    fun openPowerMenu(): Boolean = perform(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)

    fun takeScreenshot(): Boolean = perform(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)

    fun setFlashlight(context: Context, on: Boolean): Boolean {
        val id = flashCameraId(context) ?: return false
        return try {
            context.getSystemService(CameraManager::class.java).setTorchMode(id, on)
            true
        } catch (e: CameraAccessException) {
            false // Another app is using the camera.
        }
    }

    /** The camera whose flash works as the flashlight, or null if there is none. */
    fun flashCameraId(context: Context): String? {
        val cameras = context.getSystemService(CameraManager::class.java)
        return try {
            cameras.cameraIdList.firstOrNull {
                cameras.getCameraCharacteristics(it)[CameraCharacteristics.FLASH_INFO_AVAILABLE] == true
            }
        } catch (e: CameraAccessException) {
            null
        }
    }

    private fun perform(action: Int): Boolean =
        UnbuttonAccessibilityService.connected?.performGlobalAction(action) ?: false
}
