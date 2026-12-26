package dev.abdulsamad.unbutton.volume

enum class VolumeStream { MEDIA, RING, NOTIFICATION, ALARM, CALL }

/** Picks the stream the default slider controls. No Android types, so it is unit testable. */
object StreamSelector {
    /** The most urgent sound wins. Media is the default when nothing is playing. */
    fun relevantStream(inCall: Boolean, ringing: Boolean, alarmPlaying: Boolean): VolumeStream = when {
        inCall -> VolumeStream.CALL
        ringing -> VolumeStream.RING
        alarmPlaying -> VolumeStream.ALARM
        else -> VolumeStream.MEDIA
    }
}
