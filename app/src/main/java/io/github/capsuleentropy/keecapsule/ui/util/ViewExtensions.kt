package io.github.capsuleentropy.keecapsule.ui.util

import android.view.Window
import android.view.WindowManager

/**
 * Blocks screenshots, screen recording and the app-switcher thumbnail for this window.
 *
 * FLAG_SECURE applies per window, so every dialog or bottom sheet showing vault data must set it
 * itself; the activity's flag does not cover it.
 */
fun Window.applySecureFlag() {
    setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
}
