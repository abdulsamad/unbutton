package dev.abdulsamad.unbutton.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dev.abdulsamad.unbutton.update.AppVersion
import dev.abdulsamad.unbutton.update.UpdateChecks
import dev.abdulsamad.unbutton.update.UpdateInstaller
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What the main screen shows about updates. Create it as an activity property, like [SystemAccess]. */
class UpdateStatus(private val activity: ComponentActivity) {
    enum class Check { NONE, RUNNING, NEWEST, FAILED }

    var available by mutableStateOf<AppVersion?>(null)
        private set
    var check by mutableStateOf(Check.NONE)
        private set
    var install by mutableStateOf(UpdateInstaller.State.IDLE)
        private set

    /** False until the user lets Unbutton install apps. */
    var canInstall by mutableStateOf(false)
        private set

    init {
        // The download outlives this activity, and Android does not report the permission.
        activity.lifecycleScope.launch {
            activity.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    refresh()
                    delay(500)
                }
            }
        }
    }

    fun checkNow() {
        if (check == Check.RUNNING) return
        check = Check.RUNNING
        activity.lifecycleScope.launch {
            check = try {
                withContext(Dispatchers.IO) { UpdateChecks.check(activity.applicationContext) }
                refresh()
                if (available == null) Check.NEWEST else Check.NONE
            } catch (_: IOException) {
                Check.FAILED
            }
        }
    }

    fun update() {
        val version = available ?: return
        if (canInstall) {
            UpdateInstaller.start(activity, version)
            install = UpdateInstaller.state
        } else {
            openInstallPermission()
        }
    }

    private fun refresh() {
        available = UpdateChecks.available(activity)
        install = UpdateInstaller.state
        canInstall = activity.packageManager.canRequestPackageInstalls()
    }

    private fun openInstallPermission() {
        val page = Uri.fromParts("package", activity.packageName, null)
        try {
            activity.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, page))
        } catch (_: ActivityNotFoundException) {
            activity.startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }
}
