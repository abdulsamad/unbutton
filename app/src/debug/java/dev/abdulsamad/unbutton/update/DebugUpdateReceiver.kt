package dev.abdulsamad.unbutton.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.io.File

/** Reinstalls this same build through the update path, to test it without a release. */
class DebugUpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = UpdateInstaller.run(context) { app ->
        val apk = File(app.applicationInfo.sourceDir)
        apk.inputStream().use { UpdateInstaller.install(app, it, apk.length()) }
    }
}
