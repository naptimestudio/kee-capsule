package io.github.capsuleentropy.keecapsule.data.model

import app.keemobile.kotpass.cryptography.EncryptedValue
import app.keemobile.kotpass.models.EntryValue

/**
 * A field value, kept as the database keeps it until it is needed as text: the password and the
 * extra fields. It is protected or plain as the file stores it; saving through the app protects
 * the password and whichever extra fields the user marked as protected.
 *
 * [reveal] is the only call that turns it into text, so every place that does is easy to find.
 * [toString] hides the value, and equality compares kotpass's values, not text.
 */
class ProtectedValue private constructor(private val value: EntryValue?) {

    /** Whether there is no value. Does not decrypt it. */
    fun isEmpty(): Boolean = value == null || value.isEmpty()

    /** Whether the file stores the value protected. Does not decrypt it. */
    val isProtected: Boolean get() = value is EntryValue.Encrypted

    /** The value as text. Callers should not keep it longer than they need it. */
    fun reveal(): String = value?.content ?: ""

    override fun equals(other: Any?): Boolean = other is ProtectedValue && value == other.value

    override fun hashCode(): Int = value.hashCode()

    override fun toString(): String = "ProtectedValue(***)"

    companion object {
        val EMPTY = ProtectedValue(null)

        /** Wraps a field of an entry as it is, without decrypting it. */
        fun of(value: EntryValue?): ProtectedValue = if (value == null) EMPTY else ProtectedValue(value)

        /** Wraps [text], protected as it is when saved to the database, or plain if [protected] is false. */
        fun fromText(text: String, protected: Boolean = true): ProtectedValue = ProtectedValue(
            if (protected) EntryValue.Encrypted(EncryptedValue.fromString(text)) else EntryValue.Plain(text),
        )
    }

    /** The value to store in the database. Empty ones are stored protected, like a new password. */
    internal fun toEntryValue(): EntryValue = value ?: EntryValue.Encrypted(EncryptedValue.fromString(""))
}
