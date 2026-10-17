package io.github.capsulelabz.keecapsule.data.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoLockTest {
    @Test
    fun `not due when the app was never backgrounded`() {
        assertFalse(AutoLock.isDue(backgroundedAt = null, now = 1_000_000L))
    }

    @Test
    fun `not due just before the delay`() {
        assertFalse(AutoLock.isDue(backgroundedAt = 10_000L, now = 10_000L + AutoLock.DELAY_MS - 1))
    }

    @Test
    fun `due exactly at the delay`() {
        assertTrue(AutoLock.isDue(backgroundedAt = 10_000L, now = 10_000L + AutoLock.DELAY_MS))
    }

    @Test
    fun `due long after the delay`() {
        assertTrue(AutoLock.isDue(backgroundedAt = 10_000L, now = 10_000L + AutoLock.DELAY_MS * 60))
    }

    @Test
    fun `due when the clock reads earlier than the background time`() {
        assertTrue(AutoLock.isDue(backgroundedAt = 50_000L, now = 1_000L))
    }

    @Test
    fun `a custom delay is respected`() {
        assertFalse(AutoLock.isDue(backgroundedAt = 0L, now = 4_999L, delayMs = 5_000L))
        assertTrue(AutoLock.isDue(backgroundedAt = 0L, now = 5_000L, delayMs = 5_000L))
    }
}
