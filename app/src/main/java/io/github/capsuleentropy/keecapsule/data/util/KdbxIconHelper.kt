package io.github.capsuleentropy.keecapsule.data.util

import app.keemobile.kotpass.constants.PredefinedIcon
import app.keemobile.kotpass.database.KeePassDatabase
import app.keemobile.kotpass.database.getGroupBy
import app.keemobile.kotpass.database.modifiers.modifyContent
import app.keemobile.kotpass.database.modifiers.modifyGroup
import app.keemobile.kotpass.models.CustomIcon
import app.keemobile.kotpass.models.Entry
import app.keemobile.kotpass.models.Group
import java.time.Instant
import java.util.UUID

object KdbxIconHelper {
    fun getCustomIcons(database: KeePassDatabase): Map<UUID, ByteArray> =
        database.content.meta.customIcons.mapValues { (_, icon) ->
            icon.data
        }

    fun getEntryIconUuid(entry: Entry): UUID? = entry.customIconUuid

    fun getGroupIconUuid(group: Group): UUID? = group.customIconUuid

    /** Reuses an icon with the same bytes, so picking one image twice does not grow the file. */
    fun addCustomIcon(
        database: KeePassDatabase,
        bytes: ByteArray,
        now: Instant = Instant.now(),
    ): Pair<UUID, KeePassDatabase> {
        val icons = database.content.meta.customIcons
        icons.entries.firstOrNull { it.value.data.contentEquals(bytes) }?.let { return it.key to database }
        val id = UUID.randomUUID()
        val updated = database.modifyContent {
            copy(meta = meta.copy(customIcons = icons + (id to CustomIcon(bytes, null, now))))
        }
        return id to updated
    }

    // Other KeePass apps show the standard icon when there is no custom one, so the default resets it too.
    fun setEntryIcon(entry: Entry, iconUuid: UUID?): Entry = if (iconUuid == null) {
        entry.copy(customIconUuid = null, icon = PredefinedIcon.Key)
    } else {
        entry.copy(customIconUuid = iconUuid)
    }

    fun setGroupIcon(group: Group, iconUuid: UUID?): Group = if (iconUuid == null) {
        group.copy(customIconUuid = null, icon = PredefinedIcon.Folder)
    } else {
        group.copy(customIconUuid = iconUuid)
    }

    /** [uuid] is null for the default icon. */
    class Resolved(val uuid: UUID?, val database: KeePassDatabase)

    fun resolve(database: KeePassDatabase, choice: IconChoice): Resolved? = when (choice) {
        IconChoice.Unchanged -> null
        IconChoice.Default -> Resolved(null, database)
        is IconChoice.Existing -> Resolved(choice.uuid, database)
        is IconChoice.New -> addCustomIcon(database, choice.bytes).let { (id, updated) -> Resolved(id, updated) }
    }

    /** Returns [database] itself when the group already shows that icon, so nothing is saved. */
    fun changeGroupIcon(database: KeePassDatabase, groupUuid: UUID, choice: IconChoice): KeePassDatabase {
        val group = database.getGroupBy { uuid == groupUuid } ?: return database
        val icon = resolve(database, choice) ?: return database
        val changed = setGroupIcon(group, icon.uuid)
        if (changed.customIconUuid == group.customIconUuid && changed.icon == group.icon) return database
        return icon.database.modifyGroup(groupUuid) { setGroupIcon(this, icon.uuid) }
    }
}
