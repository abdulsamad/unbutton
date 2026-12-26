package dev.abdulsamad.unbutton.wake

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.SystemClock
import android.util.Log
import java.io.File
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/**
 * On-device record of wake events, so tests can run without adb connected.
 * Each line includes total deep sleep since boot, which shows whether the
 * phone really slept between two events. Debug builds only. Main thread only.
 */
object WakeLog {
    private const val TAG = "UnbuttonWake"
    private const val MAX_BYTES = 64 * 1024L

    fun isEnabled(context: Context): Boolean =
        context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

    fun add(context: Context, event: String) {
        if (!isEnabled(context)) return
        val sleptSeconds = (SystemClock.elapsedRealtime() - SystemClock.uptimeMillis()) / 1000
        val line = "${LocalTime.now().truncatedTo(ChronoUnit.MILLIS)}  $event  (slept ${sleptSeconds}s)"
        Log.i(TAG, line)
        val file = file(context)
        if (file.length() > MAX_BYTES) file.delete()
        file.appendText(line + "\n")
    }

    /** Newest first. */
    fun read(context: Context): String {
        val file = file(context)
        return if (file.exists()) file.readLines().asReversed().joinToString("\n") else ""
    }

    fun clear(context: Context) {
        file(context).delete()
    }

    private fun file(context: Context) =
        File(context.createDeviceProtectedStorageContext().filesDir, "wake-log.txt")
}
