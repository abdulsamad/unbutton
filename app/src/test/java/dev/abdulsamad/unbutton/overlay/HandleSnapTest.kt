package dev.abdulsamad.unbutton.overlay

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HandleSnapTest {
    @Test fun `slow release goes to the nearest edge`() {
        assertFalse(HandleSnap.snapsRight(300f, 0f, 720))
        assertTrue(HandleSnap.snapsRight(400f, 0f, 720))
    }

    @Test fun `a flick crosses the screen`() {
        assertTrue(HandleSnap.snapsRight(100f, 4000f, 720))
        assertFalse(HandleSnap.snapsRight(650f, -4000f, 720))
    }

    @Test fun `a weak flick does not cross`() = assertFalse(HandleSnap.snapsRight(100f, 500f, 720))
}
