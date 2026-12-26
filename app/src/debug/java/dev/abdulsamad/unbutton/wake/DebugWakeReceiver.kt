package dev.abdulsamad.unbutton.wake

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Opens the wake screen the way a detected wave does, to test it without a hand:
 * `adb shell am broadcast -n dev.abdulsamad.unbutton/.wake.DebugWakeReceiver`
 */
class DebugWakeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        WakeLog.add(context, "Debug wake requested")
        context.startActivity(
            Intent(context, WakeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
