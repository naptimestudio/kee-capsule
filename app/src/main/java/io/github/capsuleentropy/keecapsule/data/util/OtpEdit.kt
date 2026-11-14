package io.github.capsuleentropy.keecapsule.data.util

import io.github.capsuleentropy.keecapsule.data.model.ProtectedValue

/**
 * What saving does with an entry's `otp` field. None of them prints the stored value or the key.
 */
sealed interface OtpEdit {
    /** Not touched: written back exactly as it was. */
    data class Unchanged(val value: ProtectedValue) : OtpEdit {
        override fun toString(): String = "OtpEdit.Unchanged"
    }

    /** Set up or changed: rebuilt from [settings], the saved title and the saved username. */
    data class Set(val settings: TotpSettings) : OtpEdit {
        override fun toString(): String = "OtpEdit.Set"
    }

    /** Removed: `otp` and KeePassXC's older fields are deleted. */
    data object Removed : OtpEdit

    /** The settings to show a code from, or null when there is no code or it cannot be read. */
    fun settingsOrNull(): TotpSettings? = when (this) {
        is Unchanged -> if (value.isEmpty()) null else Totp.parse(value.reveal())
        is Set -> settings
        Removed -> null
    }

    /** Whether the entry will have an `otp` field, readable or not. */
    fun isPresent(): Boolean = when (this) {
        is Unchanged -> !value.isEmpty()
        is Set -> true
        Removed -> false
    }
}
