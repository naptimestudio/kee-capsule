package io.github.capsuleentropy.keecapsule.data.util

import app.keemobile.kotpass.database.KeePassDatabase
import app.keemobile.kotpass.database.modifiers.modifyContent
import app.keemobile.kotpass.database.modifiers.modifyEntries
import app.keemobile.kotpass.database.modifiers.removeGroup
import app.keemobile.kotpass.models.Entry
import java.util.UUID

/**
 * Stand-ins for kotpass 0.13.0 modifiers: its `modifyEntry` moves the entry to the end of its group,
 * and its `removeGroup` replaces the deletion records instead of adding to them.
 */
object VaultEdit {

    /** Applies [change] to the entry [uuid], leaving it in its place. */
    fun modifyEntry(database: KeePassDatabase, uuid: UUID, change: Entry.() -> Entry): KeePassDatabase =
        database.modifyEntries { if (this.uuid == uuid) change() else this }

    /** Removes the group [uuid] and its contents, keeping earlier deletion records: merging relies on them. */
    fun removeGroup(database: KeePassDatabase, uuid: UUID): KeePassDatabase {
        val earlier = database.content.deletedObjects
        return database.removeGroup(uuid).modifyContent { copy(deletedObjects = earlier + deletedObjects) }
    }
}
