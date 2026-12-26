package dev.abdulsamad.unbutton.volume

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Build

/**
 * Reads and changes stream volumes through AudioManager. Changes return false
 * when Do Not Disturb blocks them. On phones that link ring and notification,
 * Android moves both and [listen] reports it.
 */
class VolumeController(private val context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private var receiver: BroadcastReceiver? = null

    val isFixed: Boolean get() = audio.isVolumeFixed

    fun relevantStream(): VolumeStream = StreamSelector.relevantStream(
        inCall = audio.mode == AudioManager.MODE_IN_CALL || audio.mode == AudioManager.MODE_IN_COMMUNICATION,
        ringing = audio.mode == AudioManager.MODE_RINGTONE,
        alarmPlaying = audio.activePlaybackConfigurations.any {
            it.audioAttributes.usage == AudioAttributes.USAGE_ALARM
        },
    )

    fun min(stream: VolumeStream): Int = audio.getStreamMinVolume(stream.id)
    fun max(stream: VolumeStream): Int = audio.getStreamMaxVolume(stream.id)
    fun level(stream: VolumeStream): Int = audio.getStreamVolume(stream.id)
    fun isMuted(stream: VolumeStream): Boolean = audio.isStreamMute(stream.id)

    fun setLevel(stream: VolumeStream, level: Int): Boolean =
        attempt { audio.setStreamVolume(stream.id, level, 0) }

    fun step(stream: VolumeStream, up: Boolean): Boolean = attempt {
        audio.adjustStreamVolume(
            stream.id, if (up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER, 0,
        )
    }

    fun toggleMute(stream: VolumeStream): Boolean =
        attempt { audio.adjustStreamVolume(stream.id, AudioManager.ADJUST_TOGGLE_MUTE, 0) }

    /** Calls [onChange] whenever any app or button changes a volume. */
    fun listen(onChange: () -> Unit) {
        stopListening()
        val filter = IntentFilter(AudioManager.RINGER_MODE_CHANGED_ACTION).apply {
            // Sent by Android for years, but not part of the public API.
            addAction("android.media.VOLUME_CHANGED_ACTION")
            addAction("android.media.STREAM_MUTE_CHANGED_ACTION")
        }
        val newReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = onChange()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(newReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(newReceiver, filter)
        }
        receiver = newReceiver
    }

    fun stopListening() {
        receiver?.let(context::unregisterReceiver)
        receiver = null
    }

    private inline fun attempt(change: () -> Unit): Boolean = try {
        change()
        true
    } catch (e: SecurityException) {
        false // Would change Do Not Disturb, and we do not have access.
    }

    private val VolumeStream.id: Int
        get() = when (this) {
            VolumeStream.MEDIA -> AudioManager.STREAM_MUSIC
            VolumeStream.RING -> AudioManager.STREAM_RING
            VolumeStream.NOTIFICATION -> AudioManager.STREAM_NOTIFICATION
            VolumeStream.ALARM -> AudioManager.STREAM_ALARM
            VolumeStream.CALL -> AudioManager.STREAM_VOICE_CALL
        }
}
