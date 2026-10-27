package io.github.capsuleentropy.keecapsule.data.model

import app.keemobile.kotpass.cryptography.EncryptedValue
import app.keemobile.kotpass.models.EntryValue

/**
 * An entry's password, kept as the database keeps it until it is needed as text: protected, unless
 * the file stores it unprotected. Saving through the app always protects it.
 *
 * [reveal] is the only call that turns it into text, so every place that does is easy to find.
 * [toString] hides the value, and equality compares kotpass's protected values, not text.
 */
class ProtectedPassword private constructor(private val value: EntryValue?) {

    /** Whether there is no password. Does not decrypt it. */
    fun isEmpty(): Boolean = value == null || value.isEmpty()

    /** The password as text. Callers should not keep it longer than they need it. */
    fun reveal(): String = value?.content ?: ""

    override fun equals(other: Any?): Boolean = other is ProtectedPassword && value == other.value

    override fun hashCode(): Int = value.hashCode()

    override fun toString(): String = "ProtectedPassword(***)"

    companion object {
        val EMPTY = ProtectedPassword(null)

        /** Wraps the password field of an entry as it is, without decrypting it. */
        fun of(value: EntryValue?): ProtectedPassword = if (value == null) EMPTY else ProtectedPassword(value)

        /** Protects [text], as it is when saved to the database. */
        fun fromText(text: String): ProtectedPassword =
            ProtectedPassword(EntryValue.Encrypted(EncryptedValue.fromString(text)))
    }

    /** The value to store in the database. */
    internal fun toEntryValue(): EntryValue = value ?: EntryValue.Encrypted(EncryptedValue.fromString(""))
}
