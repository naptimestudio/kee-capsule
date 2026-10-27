package io.github.capsuleentropy.keecapsule.data.util

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.edit
import io.github.capsuleentropy.keecapsule.data.repository.AppLockKeystore
import java.security.GeneralSecurityException
import java.util.Base64

object AppLockPreferences {
    private const val PREFS_NAME = "keecapsule_app_lock"
    private const val KEY_HASH = "pin_hash"
    private const val KEY_SALT = "pin_salt"
    private const val KEY_FAILURES = "failures"
    private const val KEY_LAST_FAILURE = "last_failure_at"
    private const val KEY_LAST_FAILURE_SINCE_BOOT = "last_failure_since_boot"
    private const val KEY_LAST_FAILURE_BOOT = "last_failure_boot"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean = prefs(context).contains(KEY_HASH)

    @Synchronized
    fun turnOff(context: Context) {
        prefs(context).edit { clearPin() }
        AppLockKeystore.deleteKey()
    }

    @Synchronized
    fun setPin(context: Context, pin: CharArray): Boolean {
        val salt = PinHasher.newSalt()
        val hash = try {
            PinHasher.hash(pin, salt, AppLockKeystore.newMac())
        } catch (_: GeneralSecurityException) {
            pin.fill('\u0000')
            return false
        }
        prefs(context).edit(commit = true) {
            putString(KEY_HASH, Base64.getEncoder().encodeToString(hash))
            putString(KEY_SALT, Base64.getEncoder().encodeToString(salt))
            clearFailures()
        }
        return true
    }

    fun verifyPin(context: Context, pin: CharArray): Boolean {
        val prefs = prefs(context)
        val hash = prefs.getString(KEY_HASH, null)
        val salt = prefs.getString(KEY_SALT, null)
        val mac = try {
            if (hash == null || salt == null) null else AppLockKeystore.mac()
        } catch (_: GeneralSecurityException) {
            null
        }
        if (mac == null) {
            pin.fill('\u0000')
            return false
        }
        return PinHasher.verify(
            pin = pin,
            salt = Base64.getDecoder().decode(salt),
            mac = mac,
            expected = Base64.getDecoder().decode(hash),
        )
    }

    fun remainingWaitMs(context: Context): Long {
        val prefs = prefs(context)
        val lastFailure = ClockReading(
            bootCount = prefs.getInt(KEY_LAST_FAILURE_BOOT, -1),
            sinceBootMs = prefs.getLong(KEY_LAST_FAILURE_SINCE_BOOT, 0L),
            wallMs = prefs.getLong(KEY_LAST_FAILURE, 0L),
        )
        return PinThrottle.remainingWaitMs(prefs.getInt(KEY_FAILURES, 0), lastFailure, now(context))
    }

    /** Committed at once, so killing the app does not give the attempt back. */
    @Synchronized
    fun recordFailure(context: Context) {
        val prefs = prefs(context)
        val now = now(context)
        prefs.edit(commit = true) {
            putInt(KEY_FAILURES, prefs.getInt(KEY_FAILURES, 0).coerceAtMost(Int.MAX_VALUE - 1) + 1)
            putLong(KEY_LAST_FAILURE, now.wallMs)
            putLong(KEY_LAST_FAILURE_SINCE_BOOT, now.sinceBootMs)
            putInt(KEY_LAST_FAILURE_BOOT, now.bootCount)
        }
    }

    private fun now(context: Context) = ClockReading(
        bootCount = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1),
        sinceBootMs = SystemClock.elapsedRealtime(),
        wallMs = System.currentTimeMillis(),
    )

    @Synchronized
    fun recordSuccess(context: Context) {
        prefs(context).edit(commit = true) { clearFailures() }
    }

    private fun android.content.SharedPreferences.Editor.clearPin() {
        remove(KEY_HASH)
        remove(KEY_SALT)
        clearFailures()
    }

    private fun android.content.SharedPreferences.Editor.clearFailures() {
        remove(KEY_FAILURES)
        remove(KEY_LAST_FAILURE)
        remove(KEY_LAST_FAILURE_SINCE_BOOT)
        remove(KEY_LAST_FAILURE_BOOT)
    }
}
