package io.github.capsuleentropy.keecapsule.data.util

/** When the vault locks itself after the app has left the screen. */
object AutoLock {
    /**
     * Whether the vault should be locked now. [backgroundedAt] and [now] are readings of the same
     * monotonic clock, in milliseconds; [backgroundedAt] is null while the app is on screen.
     * A [now] earlier than [backgroundedAt] cannot be trusted, so it counts as due.
     * [delayMs] is how long the app may stay away, from the user's "Lock after" choice ([LockDelay]).
     */
    fun isDue(backgroundedAt: Long?, now: Long, delayMs: Long): Boolean {
        if (backgroundedAt == null) return false
        return now < backgroundedAt || now - backgroundedAt >= delayMs
    }

    /** While one of the app's own pickers is open ([held]), coming back from it must not lock. */
    fun delayFor(delayMs: Long, held: Boolean): Long = if (held) maxOf(delayMs, heldDelayMs) else delayMs

    private val heldDelayMs = LockDelay.entries.maxOf { it.millis }
}
