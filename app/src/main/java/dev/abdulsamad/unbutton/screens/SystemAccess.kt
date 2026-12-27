package dev.abdulsamad.unbutton.screens

import android.Manifest
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dev.abdulsamad.unbutton.service.UnbuttonAccessibilityService
import dev.abdulsamad.unbutton.settings.SettingsStore
import dev.abdulsamad.unbutton.wake.WakeSensorService
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * What Android currently allows, and the pages that change it. Stays up to date while the
 * activity is visible. Create it as an activity property, before the activity starts.
 */
class SystemAccess(private val activity: ComponentActivity) {
    var accessibilityOn by mutableStateOf(false)
        private set

    /** Android's own shortcut for Unbutton is on. Using it turns the accessibility service off. */
    var shortcutOn by mutableStateOf(false)
        private set
    var notificationsOn by mutableStateOf(false)
        private set
    var batteryUnrestricted by mutableStateOf(false)
        private set

    /** Wave to wake is on, but its service is not running. */
    var wakeBlocked by mutableStateOf(false)
        private set
    private var wakeMissing = false

    private val askNotifications =
        activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            // After repeated refusals Android stops showing the question, so open settings.
            if (!granted && !activity.shouldShowRequestPermissionRationale(NOTIFICATIONS)) {
                openNotificationSettings()
            }
        }

    init {
        // Services start and stop a moment after the user acts, and nothing reports it.
        activity.lifecycleScope.launch {
            activity.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    refresh()
                    delay(500)
                }
            }
        }
    }

    fun openAccessibility() = open(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))

    fun openAppInfo() = open(
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", activity.packageName, null),
        ),
    )

    fun allowNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            askNotifications.launch(NOTIFICATIONS)
        } else {
            openNotificationSettings()
        }
    }

    /** Android 12 moved this choice to the app info page. */
    fun openBattery() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            openAppInfo()
        } else {
            open(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    private fun openNotificationSettings() = open(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, activity.packageName),
    )

    private fun refresh() {
        accessibilityOn = UnbuttonAccessibilityService.connected != null
        shortcutOn = SHORTCUT_SETTINGS.any(::hasShortcut)
        notificationsOn = activity.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
        batteryUnrestricted = activity.getSystemService(PowerManager::class.java)
            .isIgnoringBatteryOptimizations(activity.packageName)
        // The service needs a moment to start, so only two misses in a row count.
        val missing = SettingsStore(activity).waveEnabled && !WakeSensorService.running
        wakeBlocked = missing && wakeMissing
        wakeMissing = missing
    }

    private fun hasShortcut(setting: String): Boolean {
        val targets = try {
            Settings.Secure.getString(activity.contentResolver, setting)
        } catch (_: SecurityException) {
            null // Android can hide a setting from apps. Then there is no warning.
        }
        val service = ComponentName(activity, UnbuttonAccessibilityService::class.java)
        return targets.orEmpty().split(':').any { ComponentName.unflattenFromString(it) == service }
    }

    private fun open(intent: Intent) {
        try {
            activity.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            activity.startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    private companion object {
        const val NOTIFICATIONS = Manifest.permission.POST_NOTIFICATIONS

        /** The on-screen button, holding both volume keys, and the gesture. Not public API. */
        val SHORTCUT_SETTINGS = listOf(
            "accessibility_button_targets",
            "accessibility_shortcut_target_service",
            "accessibility_gesture_targets",
        )
    }
}
