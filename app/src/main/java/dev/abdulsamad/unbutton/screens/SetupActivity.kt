package dev.abdulsamad.unbutton.screens

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import dev.abdulsamad.unbutton.MainActivity
import dev.abdulsamad.unbutton.service.UnbuttonAccessibilityService
import dev.abdulsamad.unbutton.settings.SettingsStore
import dev.abdulsamad.unbutton.wake.WakeSensorService

/** First-run setup. Choices are saved only at the end, so leaving early changes nothing. */
class SetupActivity : ComponentActivity() {
    private val access = SystemAccess(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        drawBehindSystemBars()
        setContent {
            UnbuttonTheme {
                SetupScreen(
                    accessibilityOn = access.accessibilityOn,
                    shortcutOn = access.shortcutOn,
                    notificationsOn = access.notificationsOn,
                    asksForNotifications = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                    hasRestrictedSettings = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                    waveSupported = WakeSensorService.isSupported(this),
                    onOpenAccessibility = access::openAccessibility,
                    onOpenAppInfo = access::openAppInfo,
                    onAskNotifications = access::allowNotifications,
                    onFinish = ::finishSetup,
                )
            }
        }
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
}
