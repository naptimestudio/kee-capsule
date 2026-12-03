package io.github.capsuleentropy.keecapsule.data.util

import java.util.UUID

/** What the user picked for an entry's or group's icon. */
sealed interface IconChoice {
    data object Unchanged : IconChoice

    data object Default : IconChoice

    /** An icon already stored in the database. */
    data class Existing(val uuid: UUID) : IconChoice

    /** A new image, already scaled and encoded as PNG. */
    class New(val bytes: ByteArray) : IconChoice {
        override fun equals(other: Any?): Boolean = other is New && bytes.contentEquals(other.bytes)

        override fun hashCode(): Int = bytes.contentHashCode()

        /** Leaves the image out. */
        override fun toString(): String = "New(${bytes.size} bytes)"
    }
}

fun IconChoice.bytesOrNull(current: ByteArray?, icons: Map<UUID, ByteArray>): ByteArray? = when (this) {
    IconChoice.Unchanged -> current
    IconChoice.Default -> null
    is IconChoice.Existing -> icons[uuid]
    is IconChoice.New -> bytes
}

/** [isDefault]: the item has no custom icon and the standard default one. */
fun IconChoice.unlessSameAs(current: ByteArray?, isDefault: Boolean, icons: Map<UUID, ByteArray>): IconChoice {
    val same = when (this) {
        IconChoice.Unchanged -> true
        IconChoice.Default -> isDefault
        is IconChoice.Existing -> current != null && icons[uuid].contentEquals(current)
        is IconChoice.New -> current != null && bytes.contentEquals(current)
    }
    return if (same) IconChoice.Unchanged else this
}
