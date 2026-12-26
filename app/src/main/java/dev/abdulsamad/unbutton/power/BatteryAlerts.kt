package dev.abdulsamad.unbutton.power

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.BatteryManager
import dev.abdulsamad.unbutton.MainActivity
import dev.abdulsamad.unbutton.R
import dev.abdulsamad.unbutton.settings.SettingsStore

/** Watches the battery through system broadcasts, without polling, and posts the alerts. */
class BatteryAlerts(private val context: Context) {
    private val settings = SettingsStore(context)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val policy = BatteryAlertPolicy(settings.lastBatteryAlert)

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            if (level < 0 || scale <= 0) return
            val pluggedIn = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
            onBatteryChanged(level * 100 / scale, pluggedIn)
        }
    }

    fun start() {
        createChannels()
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }

    fun stop() = context.unregisterReceiver(receiver)

    private fun onBatteryChanged(percent: Int, pluggedIn: Boolean) {
        val before = policy.lastAlert
        val threshold = policy.onBatteryChanged(percent, pluggedIn)
        if (policy.lastAlert != before) settings.lastBatteryAlert = policy.lastAlert
        if (threshold != null) alert(percent, threshold)
        if (pluggedIn && before != BatteryAlertPolicy.NONE) notifications.cancel(NOTIFICATION_ID)
    }

    private fun alert(percent: Int, threshold: Int) {
        val critical = threshold == BatteryAlertPolicy.CRITICAL
        val loud = critical && settings.loudCriticalAlert
        val text = context.getString(
            when {
                settings.powerButtonBroken -> R.string.battery_text_broken_button
                critical -> R.string.battery_text_critical
                else -> R.string.battery_text
            },
        )
        val openApp = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        // Cancel first: changing channels on a visible notification may not make a sound.
        notifications.cancel(NOTIFICATION_ID)
        notifications.notify(
            NOTIFICATION_ID,
            Notification.Builder(context, if (loud) CHANNEL_LOUD else CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(context.getColor(R.color.primary))
                .setContentTitle(context.getString(R.string.battery_title, percent))
                .setContentText(text)
                .setStyle(Notification.BigTextStyle().bigText(text))
                .setCategory(if (loud) Notification.CATEGORY_ALARM else Notification.CATEGORY_STATUS)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setContentIntent(openApp)
                .build(),
        )
    }

    private fun createChannels() {
        notifications.createNotificationChannel(
            NotificationChannel(
                CHANNEL, context.getString(R.string.battery_channel), NotificationManager.IMPORTANCE_HIGH,
            ),
        )
        notifications.createNotificationChannel(
            NotificationChannel(
                CHANNEL_LOUD, context.getString(R.string.battery_channel_loud), NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                // Alarm sound at alarm volume, so it is heard when the ringer is silent.
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build(),
                )
                enableVibration(true)
            },
        )
    }

    private companion object {
        const val CHANNEL = "battery"
        const val CHANNEL_LOUD = "battery_critical"
        const val NOTIFICATION_ID = 2
    }
}
