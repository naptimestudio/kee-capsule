package io.github.capsuleentropy.keecapsule.data.model

data class KeePassGroup(
    val uuid: String,
    val name: String,
    val iconIndex: Int = 0,
    val customIcon: ByteArray? = null,
    val entries: List<KeePassEntry> = emptyList(),
    val subGroups: List<KeePassGroup> = emptyList(),
    // Real counts from the database. A shallow group (a list row) has empty [entries] and
    // [subGroups] because its contents are not loaded, so the row's subtitle must use these.
    val entryCount: Int = entries.size,
    val groupCount: Int = subGroups.size,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as KeePassGroup

        if (uuid != other.uuid) return false
        if (name != other.name) return false
        if (iconIndex != other.iconIndex) return false
        if (customIcon != null) {
            if (other.customIcon == null) return false
            if (!customIcon.contentEquals(other.customIcon)) return false
        } else if (other.customIcon != null) {
            return false
        }
        if (entries != other.entries) return false
        if (subGroups != other.subGroups) return false
        if (entryCount != other.entryCount) return false
        if (groupCount != other.groupCount) return false

        return true
    }

    override fun hashCode(): Int {
        var result = uuid.hashCode()
        result = 31 * result + name.hashCode()
        result = 31 * result + iconIndex
        result = 31 * result + (customIcon?.contentHashCode() ?: 0)
        result = 31 * result + entries.hashCode()
        result = 31 * result + subGroups.hashCode()
        result = 31 * result + entryCount
        result = 31 * result + groupCount
        return result
    }
}
