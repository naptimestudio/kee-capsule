package io.github.capsuleentropy.keecapsule.data.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoLockTest {
    private companion object {
        const val DELAY = 60_000L
    }

    @Test
    fun `not due when the app was never backgrounded`() {
        assertFalse(AutoLock.isDue(backgroundedAt = null, now = 1_000_000L, delayMs = DELAY))
    }

    @Test
    fun `not due just before the delay`() {
        assertFalse(AutoLock.isDue(backgroundedAt = 10_000L, now = 10_000L + DELAY - 1, delayMs = DELAY))
    }

    @Test
    fun `due exactly at the delay`() {
        assertTrue(AutoLock.isDue(backgroundedAt = 10_000L, now = 10_000L + DELAY, delayMs = DELAY))
    }

    @Test
    fun `due long after the delay`() {
        assertTrue(AutoLock.isDue(backgroundedAt = 10_000L, now = 10_000L + DELAY * 60, delayMs = DELAY))
    }

    @Test
    fun `due when the clock reads earlier than the background time`() {
        assertTrue(AutoLock.isDue(backgroundedAt = 50_000L, now = 1_000L, delayMs = DELAY))
    }

    @Test
    fun `a custom delay is respected`() {
        assertFalse(AutoLock.isDue(backgroundedAt = 0L, now = 4_999L, delayMs = 5_000L))
        assertTrue(AutoLock.isDue(backgroundedAt = 0L, now = 5_000L, delayMs = 5_000L))
    }

    @Test
    fun `an immediate delay is due at once`() {
        assertTrue(AutoLock.isDue(backgroundedAt = 7_000L, now = 7_000L, delayMs = 0L))
    }

    @Test
    fun `a held lock waits at least the longest delay`() {
        assertEquals(LockDelay.MINUTES_5.millis, AutoLock.delayFor(0L, held = true))
    }

    @Test
    fun `without a hold the chosen delay stands`() {
        assertEquals(DELAY, AutoLock.delayFor(DELAY, held = false))
    }
}
