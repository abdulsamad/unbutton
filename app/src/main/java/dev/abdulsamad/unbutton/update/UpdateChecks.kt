package dev.abdulsamad.unbutton.update

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import dev.abdulsamad.unbutton.MainActivity
import dev.abdulsamad.unbutton.R
import dev.abdulsamad.unbutton.settings.SettingsStore
import java.io.IOException
import kotlin.concurrent.thread

/** Finds out about new versions, and remembers the newest one. */
object UpdateChecks {
    private const val JOB_ID = 1
    private const val DAY_MS = 24 * 60 * 60 * 1000L
    private const val CHANNEL = "updates"
    private const val NOTIFICATION_ID = 3

    fun installed(context: Context): String =
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()

    /** The newest version found so far, or null if it is already installed. */
    fun available(context: Context): AppVersion? {
        val found = AppVersion.parse(SettingsStore(context).latestVersion) ?: return null
        val installed = AppVersion.parse(installed(context)) ?: return null
        return found.takeIf { it > installed }
    }

    /** Asks GitHub now. Call it off the main thread. */
    @Throws(IOException::class)
    fun check(context: Context) {
        val latest = GitHubReleases.latest()
        val settings = SettingsStore(context)
        settings.latestVersion = latest?.toString().orEmpty()
        settings.lastUpdateCheck = System.currentTimeMillis()
    }

    /** Starts or stops the automatic check to match the setting. Does nothing before setup is done. */
    fun sync(context: Context) {
        val settings = SettingsStore(context)
        if (!settings.setupDone) return
        if (available(context) == null) {
            context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
        }
        val jobs = context.getSystemService(JobScheduler::class.java)
        if (!settings.updateChecks) {
            jobs.cancel(JOB_ID)
            return
        }
        // The first check waits a week, so there is time to turn it off.
        if (settings.lastUpdateCheck == 0L) settings.lastUpdateCheck = System.currentTimeMillis()
        // Runs daily but asks GitHub weekly, so a day without internet only delays it by a day.
        if (jobs.getPendingJob(JOB_ID) == null) {
            jobs.schedule(
                JobInfo.Builder(JOB_ID, ComponentName(context, UpdateJob::class.java)).setPeriodic(DAY_MS).build(),
            )
        }
    }

    fun notifyAvailable(context: Context, version: AppVersion) {
        val notifications = context.getSystemService(NotificationManager::class.java)
        notifications.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.update_channel), NotificationManager.IMPORTANCE_DEFAULT),
        )
        val openApp = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        notifications.notify(
            NOTIFICATION_ID,
            Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(context.getColor(R.color.primary))
                .setContentTitle(context.getString(R.string.update_available))
                .setContentText(context.getString(R.string.update_notification, version.toString()))
                .setContentIntent(openApp)
                .setAutoCancel(true)
                .build(),
        )
    }
}

/** The automatic check. Notifies once for each new version. */
class UpdateJob : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        UpdateInstaller.clearLeftovers(this)
        val settings = SettingsStore(this)
        if (!settings.updateChecks || !UpdatePolicy.isDue(settings.lastUpdateCheck, System.currentTimeMillis())) return false
        thread {
            val before = settings.latestVersion
            try {
                UpdateChecks.check(this)
                UpdateChecks.available(this)
                    ?.takeIf { it.toString() != before }
                    ?.let { UpdateChecks.notifyAvailable(this, it) }
            } catch (_: IOException) {
                // No connection. The next daily run tries again.
            }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean = false
}
