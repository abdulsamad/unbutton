package dev.abdulsamad.unbutton.screens

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dev.abdulsamad.unbutton.action.DeviceActions
import dev.abdulsamad.unbutton.settings.SettingsStore
import dev.abdulsamad.unbutton.wake.WakeResult
import dev.abdulsamad.unbutton.wake.WakeSensorService
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Locks the phone, lets the user wave, then says what happened. */
class TestWakeActivity : ComponentActivity() {
    private var result by mutableStateOf<WakeResult?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) WakeSensorService.cancelTest()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    result = WakeSensorService.testResult
                    delay(250)
                }
            }
        }
        drawBehindSystemBars()
        setContent {
            UnbuttonTheme {
                TestWakeScreen(result, slowWaves = SettingsStore(this).slowWaves, onStart = ::startTest)
            }
        }
    }

    private fun startTest() {
        WakeSensorService.startTest()
        if (!DeviceActions.lock()) WakeSensorService.cancelTest()
    }

    override fun onDestroy() {
        if (isFinishing) WakeSensorService.cancelTest()
        super.onDestroy()
    }
}
