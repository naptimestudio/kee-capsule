package io.github.capsuleentropy.keecapsule.data.util

import app.keemobile.kotpass.constants.BasicField
import app.keemobile.kotpass.cryptography.EncryptedValue
import app.keemobile.kotpass.models.EntryFields
import app.keemobile.kotpass.models.EntryValue
import io.github.capsuleentropy.keecapsule.data.model.CustomField
import io.github.capsuleentropy.keecapsule.data.model.ProtectedValue

/** Why a custom field's name cannot be saved. */
enum class NameError { Blank, Duplicate, Standard, OneTimeCode }

/** Reading, writing and checking an entry's extra fields. Pure logic, so it can be unit tested. */
object CustomFields {

    /** The names of the standard fields, which an extra field must not take. */
    val STANDARD_NAMES: Set<String> = setOf(
        BasicField.Title(),
        BasicField.UserName(),
        BasicField.Password(),
        BasicField.Url(),
        BasicField.Notes(),
    )

    /** KeePassXC's one-time code field. It has its own row, so it is not an extra field. */
    const val OTP_FIELD = "otp"

    /** KeePassXC's older one-time code fields, which it reads before [OTP_FIELD]. */
    val LEGACY_OTP_FIELDS: Set<String> = setOf("TOTP Seed", "TOTP Settings")

    /** The non-standard fields except [OTP_FIELD], in the order the file stores them, without decrypting them. */
    fun read(fields: EntryFields): List<CustomField> = fields.entries
        .filter { it.key !in STANDARD_NAMES && it.key != OTP_FIELD }
        .map { CustomField(it.key, ProtectedValue.of(it.value)) }

    /**
     * The fields to store: the standard ones, then [custom] in order. They are built from scratch,
     * so a field that was deleted or renamed is gone. A standard field other than the password
     * keeps the protection it had in [existing]; the password is always protected. [otp] decides
     * the one-time code, which [custom] does not hold. It has no default, so a caller cannot lose
     * the code by forgetting it.
     */
    fun write(
        existing: EntryFields?,
        title: String,
        username: String,
        password: ProtectedValue,
        url: String,
        notes: String,
        custom: List<CustomField>,
        otp: OtpEdit,
    ): EntryFields {
        fun standard(name: String, text: String): EntryValue = if (existing?.get(name) is EntryValue.Encrypted) {
            EntryValue.Encrypted(EncryptedValue.fromString(text))
        } else {
            EntryValue.Plain(text)
        }

        val pairs = buildList<Pair<String, EntryValue>> {
            add(BasicField.Title() to standard(BasicField.Title(), title))
            add(BasicField.UserName() to standard(BasicField.UserName(), username))
            add(BasicField.Password() to password.toEntryValue())
            add(BasicField.Url() to standard(BasicField.Url(), url))
            add(BasicField.Notes() to standard(BasicField.Notes(), notes))
            otpValue(otp, title, username)?.let { add(OTP_FIELD to it.toEntryValue()) }
            custom.forEach {
                // KeePassXC's older fields go when the code is set up, changed or removed.
                if (otp is OtpEdit.Unchanged || it.name !in LEGACY_OTP_FIELDS) add(it.name to it.value.toEntryValue())
            }
        }
        return EntryFields.of(*pairs.toTypedArray())
    }

    /**
     * The value to store in [OTP_FIELD], or null for none. An untouched one is kept as it was, even
     * if the title changed; a new one is always protected.
     */
    fun otpValue(otp: OtpEdit, title: String, username: String): ProtectedValue? = when (otp) {
        is OtpEdit.Unchanged -> otp.value.takeUnless { it.isEmpty() }
        is OtpEdit.Set -> ProtectedValue.fromText(Totp.buildLink(otp.settings, title, username))
        OtpEdit.Removed -> null
    }

    /**
     * One entry per name: null if it is fine, otherwise why not. Names are compared exactly, as in
     * the file, so case matters, but not the spaces around them, which are trimmed when saved.
     * Every name that is shared is marked, not only the later ones.
     */
    fun nameErrors(names: List<String>): List<NameError?> {
        val trimmed = names.map { it.trim() }
        val counts = trimmed.groupingBy { it }.eachCount()
        return trimmed.map { name ->
            when {
                name.isBlank() -> NameError.Blank
                name in STANDARD_NAMES -> NameError.Standard
                name == OTP_FIELD -> NameError.OneTimeCode
                counts.getValue(name) > 1 -> NameError.Duplicate
                else -> null
            }
        }
    }
}
