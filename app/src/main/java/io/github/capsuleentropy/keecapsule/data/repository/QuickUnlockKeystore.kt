package io.github.capsuleentropy.keecapsule.data.repository

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.MessageDigest
import java.security.UnrecoverableKeyException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * One AES-GCM key per database in the Android Keystore. Every key needs the user to authenticate
 * for each use and is invalidated by a new biometric enrolment. The ciphers returned here must be
 * handed to a `BiometricPrompt` as a `CryptoObject`; they only work after a successful check.
 *
 * Failures are [java.security.GeneralSecurityException]s, among them
 * `KeyPermanentlyInvalidatedException`; callers treat any of them as "the key no longer works".
 */
object QuickUnlockKeystore {
    private const val PROVIDER = "AndroidKeyStore"
    private const val ALIAS_PREFIX = "quick_unlock_"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val TAG_BITS = 128

    private fun keyStore(): KeyStore = KeyStore.getInstance(PROVIDER).apply { load(null) }

    /** The alias is a hash, so the URI (which may name a file) never appears in the Keystore. */
    private fun alias(uriString: String): String = ALIAS_PREFIX +
        MessageDigest.getInstance("SHA-256")
            .digest(uriString.toByteArray())
            .joinToString("") { "%02x".format(it) }

    /**
     * A cipher for encrypting the password of [uriString], with a new key replacing any older one.
     * The key is released by the phone's own lock: strong biometrics and, on Android 11 and later,
     * the phone's PIN, pattern or password.
     */
    fun encryptCipher(uriString: String): Cipher {
        deleteKey(uriString)
        val builder = KeyGenParameterSpec.Builder(
            alias(uriString),
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(true)
        // Before Android 11 a key that needs authentication for every use can only be released by
        // a strong biometric; from 11 the phone's PIN, pattern or password can release it too.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setUserAuthenticationParameters(
                0,
                KeyProperties.AUTH_BIOMETRIC_STRONG or KeyProperties.AUTH_DEVICE_CREDENTIAL,
            )
        }
        val key = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER)
            .apply { init(builder.build()) }
            .generateKey()
        return Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key) }
    }

    /** A cipher for decrypting what [encryptCipher] produced, with the [iv] saved beside it. */
    fun decryptCipher(uriString: String, iv: ByteArray): Cipher {
        val key = keyStore().getKey(alias(uriString), null) as? SecretKey
            ?: throw UnrecoverableKeyException("No quick unlock key")
        return Cipher.getInstance(TRANSFORMATION)
            .apply { init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv)) }
    }

    /** Deletes the key of [uriString]. A Keystore that cannot be reached changes nothing and does not throw. */
    fun deleteKey(uriString: String) {
        try {
            val store = keyStore()
            val alias = alias(uriString)
            if (store.containsAlias(alias)) store.deleteEntry(alias)
        } catch (_: GeneralSecurityException) {
            // Nothing to delete that can be reached; the stored record goes regardless.
        }
    }

    fun deleteAll() {
        try {
            val store = keyStore()
            store.aliases().toList().filter { it.startsWith(ALIAS_PREFIX) }.forEach { store.deleteEntry(it) }
        } catch (_: GeneralSecurityException) {
            // As in deleteKey.
        }
    }
}
