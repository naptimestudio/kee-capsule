package io.github.capsulelabz.keecapsule.ui.util

import io.github.capsulelabz.keecapsule.R

/**
 * Maps KeePass standard icons to local Android resources.
 * Simplified to provide consistent defaults for groups and entries.
 */
object KeePassIconResolver {
    fun getIconResource(isGroup: Boolean): Int = if (isGroup) {
        R.drawable.ic_folder
    } else {
        R.drawable.ic_password
    }
}
