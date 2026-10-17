package io.github.capsulelabz.keecapsule.data.util

/** When the vault locks itself after the app has left the screen. */
object AutoLock {
    /** How long the app may stay in the background before the vault locks. */
    const val DELAY_MS = 60_000L

    /**
     * Whether the vault should be locked now. [backgroundedAt] and [now] are readings of the same
     * monotonic clock, in milliseconds; [backgroundedAt] is null while the app is on screen.
     * A [now] earlier than [backgroundedAt] cannot be trusted, so it counts as due.
     */
    fun isDue(backgroundedAt: Long?, now: Long, delayMs: Long = DELAY_MS): Boolean {
        if (backgroundedAt == null) return false
        return now < backgroundedAt || now - backgroundedAt >= delayMs
    }
}
