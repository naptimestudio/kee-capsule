package io.github.capsuleentropy.keecapsule.data.util

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac

const val PIN_MIN_LENGTH = 6
const val PIN_MAX_LENGTH = 10

fun isValidPin(pin: CharArray): Boolean = pin.size in PIN_MIN_LENGTH..PIN_MAX_LENGTH && pin.all { it in '0'..'9' }

object PinHasher {
    private const val SALT_BYTES = 16

    fun newSalt(): ByteArray = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }

    /** Wipes [pin], whatever happens. */
    fun hash(pin: CharArray, salt: ByteArray, mac: Mac): ByteArray {
        // Digits only, so one byte each.
        val bytes = ByteArray(pin.size) { pin[it].code.toByte() }
        try {
            mac.update(salt)
            return mac.doFinal(bytes)
        } finally {
            bytes.fill(0)
            pin.fill('\u0000')
        }
    }

    fun verify(pin: CharArray, salt: ByteArray, mac: Mac, expected: ByteArray): Boolean =
        MessageDigest.isEqual(hash(pin, salt, mac), expected)
}

data class ClockReading(val bootCount: Int, val sinceBootMs: Long, val wallMs: Long)

object PinThrottle {
    const val FREE_ATTEMPTS = 5
    const val FIRST_WAIT_MS = 30_000L
    const val MAX_WAIT_MS = 24L * 60 * 60 * 1000

    fun remainingWaitMs(failures: Int, lastFailureAt: Long, now: Long): Long {
        if (failures < FREE_ATTEMPTS) return 0L
        val doublings = (failures - FREE_ATTEMPTS).coerceAtMost(MAX_DOUBLINGS)
        val wait = (FIRST_WAIT_MS shl doublings).coerceAtMost(MAX_WAIT_MS)
        // A clock that went back cannot be trusted: the whole wait starts again.
        if (now < lastFailureAt) return wait
        return (wait - (now - lastFailureAt)).coerceAtLeast(0L)
    }

    /**
     * Within one boot, the time since boot, which changing the date cannot move. After a restart,
     * which needs the phone's own lock, the date is the only clock that carried over.
     */
    fun remainingWaitMs(failures: Int, lastFailure: ClockReading, now: ClockReading): Long {
        val sameBoot = lastFailure.bootCount >= 0 && lastFailure.bootCount == now.bootCount
        return if (sameBoot) {
            remainingWaitMs(failures, lastFailure.sinceBootMs, now.sinceBootMs)
        } else {
            remainingWaitMs(failures, lastFailure.wallMs, now.wallMs)
        }
    }

    // The wait is at its cap long before this; stopping here avoids overflow.
    private const val MAX_DOUBLINGS = 20
}
