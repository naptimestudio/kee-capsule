package io.github.capsuleentropy.keecapsule.data.util

import org.junit.Assert.assertEquals
import org.junit.Test

class PinThrottleTest {
    private companion object {
        const val LAST = 1_000_000L
    }

    private fun wait(failures: Int, now: Long = LAST) = PinThrottle.remainingWaitMs(failures, LAST, now)

    @Test
    fun `no failures mean no wait`() {
        assertEquals(0L, wait(failures = 0))
    }

    @Test
    fun `four failures mean no wait`() {
        assertEquals(0L, wait(failures = 4))
    }

    @Test
    fun `the fifth failure waits 30 seconds`() {
        assertEquals(30_000L, wait(failures = 5))
    }

    @Test
    fun `each further failure doubles the wait`() {
        assertEquals(60_000L, wait(failures = 6))
        assertEquals(120_000L, wait(failures = 7))
        assertEquals(240_000L, wait(failures = 8))
    }

    @Test
    fun `the wait counts down with time`() {
        assertEquals(20_000L, wait(failures = 5, now = LAST + 10_000L))
    }

    @Test
    fun `the wait ends once its time has passed`() {
        assertEquals(0L, wait(failures = 5, now = LAST + 30_000L))
        assertEquals(0L, wait(failures = 5, now = LAST + 90_000L))
    }

    @Test
    fun `a clock set back restarts the wait`() {
        assertEquals(30_000L, wait(failures = 5, now = LAST - 500_000L))
    }

    @Test
    fun `the wait stops growing at the cap`() {
        assertEquals(PinThrottle.MAX_WAIT_MS, wait(failures = 40))
        assertEquals(PinThrottle.MAX_WAIT_MS, wait(failures = Int.MAX_VALUE))
    }

    // A failure at boot 7, 1 000 s after the phone started, on 1 January 2026.
    private val failure = ClockReading(bootCount = 7, sinceBootMs = 1_000_000L, wallMs = 1_767_225_600_000L)

    @Test
    fun `moving the date forward does not end the wait before the phone restarts`() {
        val dateMovedOn = failure.copy(
            sinceBootMs = failure.sinceBootMs + 1_000L,
            wallMs = failure.wallMs + 86_400_000L,
        )
        assertEquals(29_000L, PinThrottle.remainingWaitMs(5, failure, dateMovedOn))
    }

    @Test
    fun `before the phone restarts the wait counts down with the time since it started`() {
        val later = failure.copy(sinceBootMs = failure.sinceBootMs + 10_000L)
        assertEquals(20_000L, PinThrottle.remainingWaitMs(5, failure, later))
    }

    @Test
    fun `after the phone restarts the wait counts down with the date`() {
        val restarted = ClockReading(bootCount = 8, sinceBootMs = 5_000L, wallMs = failure.wallMs + 10_000L)
        assertEquals(20_000L, PinThrottle.remainingWaitMs(5, failure, restarted))
    }

    @Test
    fun `an unknown boot count counts down with the date`() {
        val unknown = failure.copy(bootCount = -1)
        val later = unknown.copy(sinceBootMs = unknown.sinceBootMs + 25_000L, wallMs = unknown.wallMs + 10_000L)
        assertEquals(20_000L, PinThrottle.remainingWaitMs(5, unknown, later))
    }
}
