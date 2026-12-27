package dev.abdulsamad.unbutton

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.abdulsamad.unbutton.action.DeviceActions
import dev.abdulsamad.unbutton.screens.GuideActivity
import dev.abdulsamad.unbutton.screens.MainScreen
import dev.abdulsamad.unbutton.screens.SetupActivity
import dev.abdulsamad.unbutton.screens.SystemAccess
import dev.abdulsamad.unbutton.screens.TestWakeActivity
import dev.abdulsamad.unbutton.screens.UnbuttonTheme
import dev.abdulsamad.unbutton.screens.UpdateStatus
import dev.abdulsamad.unbutton.screens.drawBehindSystemBars
import dev.abdulsamad.unbutton.service.UnbuttonAccessibilityService
import dev.abdulsamad.unbutton.settings.SettingsStore
import dev.abdulsamad.unbutton.update.UpdateChecks
import dev.abdulsamad.unbutton.update.UpdateInstaller
import dev.abdulsamad.unbutton.wake.WakeLog
import dev.abdulsamad.unbutton.wake.WakeSensorService

/** Status and settings. Opens setup first. */
class MainActivity : ComponentActivity() {
    private val access = SystemAccess(this)
    private val updates = UpdateStatus(this)
    private var log by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = SettingsStore(this)
        if (!settings.setupDone) {
            startActivity(Intent(this, SetupActivity::class.java))
            finish()
            return
        }
        UpdateChecks.sync(this)
        UpdateInstaller.clearLeftovers(this)
        drawBehindSystemBars()
        setContent {
            UnbuttonTheme {
                MainScreen(
                    access = access,
                    updates = updates,
                    settings = settings,
                    waveSupported = WakeSensorService.isSupported(this),
                    log = log,
                    onOverlayChange = { UnbuttonAccessibilityService.connected?.refreshOverlay() },
                    onWaveChange = { WakeSensorService.sync(this) },
                    onUpdateChecksChange = { UpdateChecks.sync(this) },
                    onOpenGuide = { startActivity(Intent(this, GuideActivity::class.java)) },
                    onTestWake = { startActivity(Intent(this, TestWakeActivity::class.java)) },
                    onLock = { DeviceActions.lock() },
                    onClearLog = {
                        WakeLog.clear(this)
                        log = ""
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        log = if (WakeLog.isEnabled(this)) WakeLog.read(this) else null
    }
}
