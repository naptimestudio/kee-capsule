package io.github.capsuleentropy.keecapsule.data.model

/**
 * An extra field of an entry, beyond title, username, password, website and notes. KeePassXC
 * calls these additional attributes.
 */
data class CustomField(val name: String, val value: ProtectedValue) {
    /** Leaves the value out. */
    override fun toString(): String = "CustomField(name=$name)"
}
