package dev.abdulsamad.unbutton

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.Switch
import android.widget.TextView
import dev.abdulsamad.unbutton.action.DeviceActions
import dev.abdulsamad.unbutton.service.UnbuttonAccessibilityService
import dev.abdulsamad.unbutton.settings.SettingsStore
import dev.abdulsamad.unbutton.ui.LevelSlider
import dev.abdulsamad.unbutton.wake.WakeLog
import dev.abdulsamad.unbutton.wake.WakeSensorService

/** Settings and test screen. Setup, status and help replace it later. */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<Button>(R.id.open_accessibility).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        findViewById<Button>(R.id.lock).setOnClickListener { DeviceActions.lock() }
        findViewById<Button>(R.id.clear_log).setOnClickListener {
            WakeLog.clear(this)
            refresh()
        }

        // Battery alerts and the wake notice both need this.
        if (savedInstanceState == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 0)
        }

        val settings = SettingsStore(this)
        bindSwitch(R.id.handle, settings.handleEnabled) { settings.handleEnabled = it }
        bindSwitch(R.id.hide_on_lock, settings.hideOnLockScreen) { settings.hideOnLockScreen = it }
        bindSlider(R.id.handle_size, settings.handleSize) { settings.handleSize = it }
        bindSlider(R.id.handle_opacity, settings.handleOpacity) { settings.handleOpacity = it }

        bindSwitch(R.id.power_button_broken, settings.powerButtonBroken) { settings.powerButtonBroken = it }
        bindSwitch(R.id.loud_alert, settings.loudCriticalAlert) { settings.loudCriticalAlert = it }

        val supported = WakeSensorService.isSupported(this)
        findViewById<View>(R.id.wave_unsupported).visibility = if (supported) View.GONE else View.VISIBLE
        findViewById<Switch>(R.id.wave).apply {
            isEnabled = supported
            isChecked = settings.waveEnabled
            setOnCheckedChangeListener { _, enabled ->
                settings.waveEnabled = enabled
                WakeSensorService.sync(this@MainActivity)
            }
        }
    }

    private fun bindSwitch(id: Int, value: Boolean, save: (Boolean) -> Unit) {
        findViewById<Switch>(id).apply {
            isChecked = value
            setOnCheckedChangeListener { _, checked ->
                save(checked)
                UnbuttonAccessibilityService.connected?.refreshOverlay()
            }
        }
    }

    private fun bindSlider(id: Int, value: Int, save: (Int) -> Unit) {
        findViewById<LevelSlider>(id).apply {
            progress = value
            onUserChange = {
                save(it)
                UnbuttonAccessibilityService.connected?.refreshOverlay()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        val ready = UnbuttonAccessibilityService.connected != null
        findViewById<TextView>(R.id.status).setText(if (ready) R.string.status_on else R.string.status_off)
        findViewById<View>(R.id.lock).isEnabled = ready
        findViewById<TextView>(R.id.log).text =
            WakeLog.read(this).ifEmpty { getString(R.string.log_empty) }
    }
}
