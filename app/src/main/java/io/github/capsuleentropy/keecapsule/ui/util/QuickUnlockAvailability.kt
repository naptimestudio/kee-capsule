package io.github.capsuleentropy.keecapsule.ui.util

import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import io.github.capsuleentropy.keecapsule.data.util.quickUnlockAuthenticators

/** Whether the phone can do quick unlock at all. */
object QuickUnlockAvailability {
    /**
     * Whether the phone's lock can release a key: strong biometrics are enrolled or, on Android 11
     * and later, a PIN, pattern or password is set. Settings shows quick unlock only when it is.
     */
    fun isAvailable(context: Context): Boolean = BiometricManager.from(context)
        .canAuthenticate(quickUnlockAuthenticators(Build.VERSION.SDK_INT)) == BiometricManager.BIOMETRIC_SUCCESS
}
