package dev.abdulsamad.unbutton.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dev.abdulsamad.unbutton.MainActivity
import dev.abdulsamad.unbutton.service.UnbuttonAccessibilityService
import dev.abdulsamad.unbutton.settings.SettingsStore
import dev.abdulsamad.unbutton.wake.WakeSensorService
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** First-run setup. Choices are saved only at the end, so leaving early changes nothing. */
class SetupActivity : ComponentActivity() {
    private var accessibilityOn by mutableStateOf(false)
    private var notificationsOn by mutableStateOf(false)

    private val askNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            notificationsOn = granted
            // After repeated refusals Android stops showing the question, so open settings.
            if (!granted && !shouldShowRequestPermissionRationale(NOTIFICATIONS)) {
                open(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
                )
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        refresh()

        // The service connects a moment after the user returns from settings.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    refresh()
                    delay(500)
                }
            }
        }

        setContent {
            UnbuttonTheme {
                SetupScreen(
                    accessibilityOn = accessibilityOn,
                    notificationsOn = notificationsOn,
                    asksForNotifications = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                    hasRestrictedSettings = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                    waveSupported = WakeSensorService.isSupported(this),
                    onOpenAccessibility = { open(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                    onOpenAppInfo = {
                        open(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", packageName, null),
                            ),
                        )
                    },
                    onAskNotifications = { askNotifications.launch(NOTIFICATIONS) },
                    onFinish = ::finishSetup,
                )
            }
        }
    }

    private fun refresh() {
        accessibilityOn = UnbuttonAccessibilityService.connected != null
        notificationsOn = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            checkSelfPermission(NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }

    private fun finishSetup(powerBroken: Boolean) {
        val settings = SettingsStore(this)
        settings.handleEnabled = true
        settings.powerButtonBroken = powerBroken
        if (powerBroken && WakeSensorService.isSupported(this)) settings.waveEnabled = true
        settings.setupDone = true
        UnbuttonAccessibilityService.connected?.refreshOverlay()
        WakeSensorService.sync(this)
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun open(intent: Intent) {
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    private companion object {
        const val NOTIFICATIONS = Manifest.permission.POST_NOTIFICATIONS
    }
}
