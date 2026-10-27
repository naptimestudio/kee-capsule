package io.github.capsuleentropy.keecapsule.ui.home

import android.os.Build
import androidx.biometric.BiometricPrompt
import io.github.capsuleentropy.keecapsule.data.util.quickUnlockAuthenticators
import io.github.capsuleentropy.keecapsule.data.util.screenLockSupported

/**
 * What the system prompt shows for quick unlock: [title], and [subtitle] under it when given. The
 * prompt is a system window, so the app cannot set FLAG_SECURE on it.
 *
 * From Android 11 the system offers the phone's PIN or pattern as the way out; before that, a
 * button labelled [usePasswordLabel] leads to the password.
 */
internal fun quickUnlockPromptInfo(
    title: String,
    usePasswordLabel: String,
    subtitle: String? = null,
): BiometricPrompt.PromptInfo = BiometricPrompt.PromptInfo.Builder()
    .setTitle(title)
    .setSubtitle(subtitle)
    .setAllowedAuthenticators(quickUnlockAuthenticators(Build.VERSION.SDK_INT))
    .apply { if (!screenLockSupported(Build.VERSION.SDK_INT)) setNegativeButtonText(usePasswordLabel) }
    .build()
