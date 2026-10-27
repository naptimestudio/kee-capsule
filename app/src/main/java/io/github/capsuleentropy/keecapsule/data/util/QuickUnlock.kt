package io.github.capsuleentropy.keecapsule.data.util

import android.os.Build
import androidx.biometric.BiometricManager.Authenticators
import org.json.JSONObject
import java.util.Base64

/** Where one database stands with quick unlock. */
enum class QuickUnlockStatus {
    /** Not set up. */
    OFF,

    /** Wanted, but it turns on at the next password unlock. */
    PENDING,

    /** Set up: the next unlock asks for the fingerprint or screen lock. */
    ON,
}

/**
 * One database's quick unlock state. [asked] is whether the offer after the first password unlock
 * has been answered, so it is never made twice. [ciphertext] and [iv] (Base64) are the encrypted
 * master password and exist only while [status] is [QuickUnlockStatus.ON].
 */
data class QuickUnlockRecord(
    val status: QuickUnlockStatus = QuickUnlockStatus.OFF,
    val asked: Boolean = false,
    val ciphertext: String? = null,
    val iv: String? = null,
) {
    /**
     * The offer was answered "Not now", or setting up did not finish. It is not offered again; a
     * database that waits for its password keeps waiting.
     */
    fun declined(): QuickUnlockRecord = if (status == QuickUnlockStatus.OFF) copy(asked = true) else this

    /** The switch in Settings was turned on. A database that is already on or waiting stays as it is. */
    fun switchedOn(): QuickUnlockRecord =
        if (status == QuickUnlockStatus.OFF) QuickUnlockRecord(QuickUnlockStatus.PENDING, asked = true) else this

    /** The switch in Settings was turned off: everything stored is dropped. */
    fun switchedOff(): QuickUnlockRecord = QuickUnlockRecord(asked = true)

    /** The password was encrypted. */
    fun enrolled(ciphertext: ByteArray, iv: ByteArray): QuickUnlockRecord = QuickUnlockRecord(
        status = QuickUnlockStatus.ON,
        asked = true,
        ciphertext = Base64.getEncoder().encodeToString(ciphertext),
        iv = Base64.getEncoder().encodeToString(iv),
    )

    /** The key or the saved password stopped working: it turns on again at the next unlock. */
    fun invalidated(): QuickUnlockRecord = QuickUnlockRecord(QuickUnlockStatus.PENDING, asked = true)

    fun ciphertextBytes(): ByteArray? = ciphertext?.let { Base64.getDecoder().decode(it) }

    fun ivBytes(): ByteArray? = iv?.let { Base64.getDecoder().decode(it) }

    fun toJson(): String = JSONObject().apply {
        put("status", status.name)
        put("asked", asked)
        ciphertext?.let { put("ciphertext", it) }
        iv?.let { put("iv", it) }
    }.toString()

    companion object {
        /** The record in [json]; anything unreadable gives a fresh, off record. */
        fun fromJson(json: String?): QuickUnlockRecord = try {
            val obj = JSONObject(json.orEmpty())
            QuickUnlockRecord(
                status = QuickUnlockStatus.entries.firstOrNull { it.name == obj.optString("status") }
                    ?: QuickUnlockStatus.OFF,
                asked = obj.optBoolean("asked", false),
                ciphertext = obj.optString("ciphertext").takeIf { it.isNotEmpty() },
                iv = obj.optString("iv").takeIf { it.isNotEmpty() },
            )
        } catch (_: Exception) {
            QuickUnlockRecord()
        }
    }
}

/** Whether to ask about quick unlock after a password unlock: once per database, only where it works. */
fun shouldOfferQuickUnlock(record: QuickUnlockRecord, available: Boolean): Boolean =
    available && !record.asked && record.status == QuickUnlockStatus.OFF

/**
 * Whether to keep a copy of the password about to be typed: quick unlock waits for it, or will be
 * offered once the database opens.
 */
fun keepPasswordForQuickUnlock(record: QuickUnlockRecord, available: Boolean): Boolean =
    (available && record.status == QuickUnlockStatus.PENDING) || shouldOfferQuickUnlock(record, available)

/** Whether a key can be released by the phone's PIN, pattern or password (Android 11 and later). */
fun screenLockSupported(sdkInt: Int): Boolean = sdkInt >= Build.VERSION_CODES.R

/**
 * What may release a key: the phone's own lock, as it unlocks itself. That is strong biometrics
 * and the PIN, pattern or password on Android 11 and later; before that, Android allows strong
 * biometrics only.
 */
fun quickUnlockAuthenticators(sdkInt: Int): Int = if (screenLockSupported(sdkInt)) {
    Authenticators.BIOMETRIC_STRONG or Authenticators.DEVICE_CREDENTIAL
} else {
    Authenticators.BIOMETRIC_STRONG
}
