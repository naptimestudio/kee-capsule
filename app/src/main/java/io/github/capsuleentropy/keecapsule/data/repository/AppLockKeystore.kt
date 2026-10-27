package io.github.capsuleentropy.keecapsule.data.repository

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.UnrecoverableKeyException
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey

/**
 * The key the app PIN is hashed with. It never leaves the phone's secure hardware, so a copied
 * hash cannot be tested against PINs anywhere else.
 */
object AppLockKeystore {
    private const val PROVIDER = "AndroidKeyStore"
    private const val ALIAS = "app_lock_pin"
    private const val ALGORITHM = "HmacSHA256"

    private fun keyStore(): KeyStore = KeyStore.getInstance(PROVIDER).apply { load(null) }

    fun newMac(): Mac {
        val key = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, PROVIDER)
            .apply { init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_SIGN).build()) }
            .generateKey()
        return Mac.getInstance(ALGORITHM).apply { init(key) }
    }

    fun mac(): Mac {
        val key = keyStore().getKey(ALIAS, null) as? SecretKey
            ?: throw UnrecoverableKeyException("No app lock key")
        return Mac.getInstance(ALGORITHM).apply { init(key) }
    }

    fun deleteKey() {
        try {
            val store = keyStore()
            if (store.containsAlias(ALIAS)) store.deleteEntry(ALIAS)
        } catch (_: GeneralSecurityException) {
            // The hash is deleted regardless.
        }
    }
}
