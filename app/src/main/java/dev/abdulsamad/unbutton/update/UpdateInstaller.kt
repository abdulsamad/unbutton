package dev.abdulsamad.unbutton.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import java.io.IOException
import java.io.InputStream
import kotlin.concurrent.thread

/**
 * Downloads an update straight into Android's installer, which asks the user to confirm. There
 * is no APK file to clean up: Android deletes its copy after installing, failing or cancelling.
 * Android also refuses an APK that is not signed with the same key as this app.
 */
object UpdateInstaller {
    enum class State { IDLE, DOWNLOADING, CONFIRMING, FAILED }

    @Volatile
    var state = State.IDLE
        internal set

    /** The last install handed to Android, or null if there was none since the app started. */
    @Volatile
    private var committedId: Int? = null

    fun start(context: Context, version: AppVersion) = run(context) { app ->
        GitHubReleases.download(version) { apk, size -> install(app, apk, size) }
    }

    /** Frees the space of a download that was cut off, for example when the phone turned off. */
    fun clearLeftovers(context: Context) {
        if (state == State.DOWNLOADING || state == State.CONFIRMING) return
        abandonAll(context)
    }

    internal fun run(context: Context, work: (Context) -> Unit) {
        if (state == State.DOWNLOADING) return
        state = State.DOWNLOADING
        val app = context.applicationContext
        thread {
            try {
                work(app)
            } catch (_: IOException) {
                state = State.FAILED
            } catch (_: SecurityException) {
                state = State.FAILED
            }
        }
    }

    internal fun install(context: Context, apk: InputStream, size: Long) {
        abandonAll(context)
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        params.setAppPackageName(context.packageName)
        params.setSize(size)
        val id = installer.createSession(params)
        var committed = false
        try {
            installer.openSession(id).use { session ->
                session.openWrite("unbutton.apk", 0, size).use { out ->
                    apk.copyTo(out)
                    session.fsync(out)
                }
                // Before commit, because the answer can arrive right after it.
                committedId = id
                state = State.CONFIRMING
                session.commit(resultSender(context, id))
                committed = true
            }
        } finally {
            if (!committed) installer.abandonSession(id)
        }
    }

    /**
     * True if a newer update replaced install [id], which still reports that it was cancelled.
     * An unknown install is not old: Android may have restarted the app to deliver its result.
     */
    internal fun isReplaced(id: Int): Boolean =
        state == State.DOWNLOADING || committedId.let { it != null && it != id }

    private fun abandonAll(context: Context) {
        val installer = context.packageManager.packageInstaller
        installer.mySessions.forEach {
            try {
                installer.abandonSession(it.sessionId)
            } catch (_: SecurityException) {
                // It ended in the meantime, so Android already removed it.
            }
        }
    }

    // Mutable, because Android adds the result to it. Only this app can receive it.
    private fun resultSender(context: Context, id: Int) = PendingIntent.getBroadcast(
        context,
        id,
        Intent(context, InstallResultReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0,
    ).intentSender
}

/** Opens Android's confirmation, then records how the install ended. Not exported. */
class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (UpdateInstaller.isReplaced(intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1))) return
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION") // The typed version needs Android 13.
                val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return
                context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }

            PackageInstaller.STATUS_SUCCESS, PackageInstaller.STATUS_FAILURE_ABORTED ->
                UpdateInstaller.state = UpdateInstaller.State.IDLE

            else -> UpdateInstaller.state = UpdateInstaller.State.FAILED
        }
    }
}
