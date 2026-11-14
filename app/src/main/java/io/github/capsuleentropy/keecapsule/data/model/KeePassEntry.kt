package io.github.capsuleentropy.keecapsule.data.model

/**
 * Represents a single credential "Capsule" within the vault.
 */
data class KeePassEntry(
    val uuid: String,
    val title: String,
    val username: String,
    val password: ProtectedValue = ProtectedValue.EMPTY,
    val url: String = "",
    val notes: String = "",
    val lastModified: Long = 0L,
    val iconIndex: Int = 0,
    val customIcon: ByteArray? = null,
    val customFields: List<CustomField> = emptyList(),
    /** KeePassXC's one-time code field as stored: an `otpauth://` link, or whatever another app wrote. */
    val otp: ProtectedValue = ProtectedValue.EMPTY,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as KeePassEntry

        if (uuid != other.uuid) return false
        if (title != other.title) return false
        if (username != other.username) return false
        if (password != other.password) return false
        if (url != other.url) return false
        if (notes != other.notes) return false
        if (lastModified != other.lastModified) return false
        if (iconIndex != other.iconIndex) return false
        if (customFields != other.customFields) return false
        if (otp != other.otp) return false
        if (customIcon != null) {
            if (other.customIcon == null) return false
            if (!customIcon.contentEquals(other.customIcon)) return false
        } else if (other.customIcon != null) {
            return false
        }

        return true
    }

    /** Leaves the password, notes, custom fields, one-time code and custom icon out. */
    override fun toString(): String =
        "KeePassEntry(uuid=$uuid, title=$title, username=$username, url=$url, lastModified=$lastModified)"

    override fun hashCode(): Int {
        var result = uuid.hashCode()
        result = 31 * result + title.hashCode()
        result = 31 * result + username.hashCode()
        result = 31 * result + password.hashCode()
        result = 31 * result + url.hashCode()
        result = 31 * result + notes.hashCode()
        result = 31 * result + lastModified.hashCode()
        result = 31 * result + iconIndex
        result = 31 * result + customFields.hashCode()
        result = 31 * result + otp.hashCode()
        result = 31 * result + (customIcon?.contentHashCode() ?: 0)
        return result
    }
}
