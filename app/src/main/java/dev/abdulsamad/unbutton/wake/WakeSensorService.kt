package dev.abdulsamad.unbutton.wake

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import dev.abdulsamad.unbutton.MainActivity
import dev.abdulsamad.unbutton.R
import dev.abdulsamad.unbutton.settings.SettingsStore

/**
 * Foreground service that runs only when a wake gesture is enabled. Registers
 * the proximity sensor on screen off and unregisters it on screen on.
 */
class WakeSensorService : Service(), SensorEventListener {
    private val detector = WaveDetector()
    private lateinit var sensors: SensorManager
    private var proximity: Sensor? = null

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> startListening()
                Intent.ACTION_SCREEN_ON -> {
                    sensors.unregisterListener(this@WakeSensorService)
                    WakeLog.add(context, "Screen on")
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        showForegroundNotification()
        sensors = getSystemService(SensorManager::class.java)
        proximity = wakeUpProximity(sensors)
        registerReceiver(
            screenReceiver,
            IntentFilter(Intent.ACTION_SCREEN_OFF).apply { addAction(Intent.ACTION_SCREEN_ON) },
        )
        running = true
        WakeLog.add(this, "Wake service started")
        if (!getSystemService(PowerManager::class.java).isInteractive) startListening()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        running = false
        sensors.unregisterListener(this)
        unregisterReceiver(screenReceiver)
        WakeLog.add(this, "Wake service stopped")
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onSensorChanged(event: SensorEvent) {
        val near = event.values[0] < event.sensor.maximumRange
        WakeLog.add(this, if (near) "Covered" else "Uncovered")
        if (detector.onProximityChanged(near, SystemClock.elapsedRealtime())) {
            WakeLog.add(this, "Wave detected")
            startActivity(
                Intent(this, WakeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun startListening() {
        // Read each time, so a changed setting applies the next time the screen turns off.
        val window = if (SettingsStore(this).slowWaves) WaveDetector.SLOW_MS else WaveDetector.QUICK_MS
        detector.onScreenOff(SystemClock.elapsedRealtime(), window)
        val registered = proximity?.let {
            sensors.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        } ?: false
        WakeLog.add(this, if (registered) "Screen off, listening" else "Screen off, sensor unavailable")
    }

    private fun showForegroundNotification() {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.wake_channel), NotificationManager.IMPORTANCE_LOW),
        )
        val openApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.wake_notification))
            .setContentIntent(openApp)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        private const val CHANNEL = "wake"
        private const val NOTIFICATION_ID = 1

        /** False while enabled means Android refused to start it or stopped it. Main thread only. */
        var running = false
            private set

        fun isSupported(context: Context): Boolean =
            wakeUpProximity(context.getSystemService(SensorManager::class.java)) != null

        /** Starts or stops the service to match the saved setting. */
        fun sync(context: Context) {
            val intent = Intent(context, WakeSensorService::class.java)
            if (!SettingsStore(context).waveEnabled) {
                context.stopService(intent)
                return
            }
            try {
                context.startForegroundService(intent)
            } catch (e: IllegalStateException) {
                // Android 12+ can refuse a start from the background.
                WakeLog.add(context, "Wake service start refused: ${e.javaClass.simpleName}")
            }
        }

        private fun wakeUpProximity(sensors: SensorManager): Sensor? =
            sensors.getDefaultSensor(Sensor.TYPE_PROXIMITY, true)
    }
}
