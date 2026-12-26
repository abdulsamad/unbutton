package dev.abdulsamad.unbutton.volume

import org.junit.Assert.assertEquals
import org.junit.Test

class StreamSelectorTest {
    private fun pick(inCall: Boolean = false, ringing: Boolean = false, alarm: Boolean = false) =
        StreamSelector.relevantStream(inCall, ringing, alarm)

    @Test fun `media is the default`() = assertEquals(VolumeStream.MEDIA, pick())
    @Test fun `a ringing phone controls ring`() = assertEquals(VolumeStream.RING, pick(ringing = true))
    @Test fun `a sounding alarm controls alarm`() = assertEquals(VolumeStream.ALARM, pick(alarm = true))
    @Test fun `a call beats an alarm`() = assertEquals(VolumeStream.CALL, pick(inCall = true, alarm = true))
    @Test fun `ringing beats an alarm`() = assertEquals(VolumeStream.RING, pick(ringing = true, alarm = true))
}
