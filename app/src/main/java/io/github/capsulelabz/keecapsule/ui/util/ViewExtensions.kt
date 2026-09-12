package io.github.capsulelabz.keecapsule.ui.util

import android.view.View

/**
 * Helper extension to toggle visibility of a progress indicator
 * and automatically enable/disable interaction on associated views.
 */
fun View.setLoadingState(isLoading: Boolean, vararg viewsToDisable: View) {
    this.visibility = if (isLoading) View.VISIBLE else View.GONE
    viewsToDisable.forEach { it.isEnabled = !isLoading }
}
