package io.github.capsulelabz.keecapsule.ui.util

import android.view.View
import android.view.Window
import android.view.WindowManager

/**
 * Helper extension to toggle visibility of a progress indicator
 * and automatically enable/disable interaction on associated views.
 */
fun View.setLoadingState(isLoading: Boolean, vararg viewsToDisable: View) {
    this.visibility = if (isLoading) View.VISIBLE else View.GONE
    viewsToDisable.forEach { it.isEnabled = !isLoading }
}

/**
 * Blocks screenshots, screen recording and the app-switcher thumbnail for this window.
 *
 * FLAG_SECURE applies per window, not per app: a dialog or bottom sheet creates its own
 * window, so setting this on the activity alone would leave dialog content capturable.
 * Every window showing vault data has to set it for itself.
 */
fun Window.applySecureFlag() {
    setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
}
