package dev.abdulsamad.unbutton.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatePolicyTest {
    private val day = 24 * 60 * 60 * 1000L
    private val now = 1_000 * day

    @Test fun `versions compare by number, not by text`() {
        assertTrue(AppVersion(0, 10, 0) > AppVersion(0, 9, 9))
        assertTrue(AppVersion(1, 0, 0) > AppVersion(0, 99, 99))
        assertTrue(AppVersion(0, 1, 1) > AppVersion(0, 1, 0))
        assertEquals(0, AppVersion(0, 1, 0).compareTo(AppVersion(0, 1, 0)))
    }

    @Test fun `reads only plain versions`() {
        assertEquals(AppVersion(1, 2, 30), AppVersion.parse("1.2.30"))
        listOf("", "1.2", "1.2.3.4", "v1.2.3", "1.2.3-beta", "1.2.300", "1.2.3/x").forEach { assertNull(it, AppVersion.parse(it)) }
    }

    @Test fun `checks once a week`() {
        assertFalse(UpdatePolicy.isDue(now, now))
        assertFalse(UpdatePolicy.isDue(now - 6 * day, now))
        assertTrue(UpdatePolicy.isDue(now - 7 * day, now))
    }

    @Test fun `checks again when the clock moved back`() = assertTrue(UpdatePolicy.isDue(now + 1, now))
}
