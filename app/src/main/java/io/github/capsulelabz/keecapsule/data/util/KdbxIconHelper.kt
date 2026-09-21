package io.github.capsulelabz.keecapsule.data.util

import app.keemobile.kotpass.database.KeePassDatabase
import app.keemobile.kotpass.models.Entry
import app.keemobile.kotpass.models.Group
import java.util.UUID

object KdbxIconHelper {
    fun getCustomIcons(database: KeePassDatabase): Map<UUID, ByteArray> {
        return database.content.meta.customIcons.mapValues { (_, icon) ->
            icon.data
        }
    }

    fun getEntryIconUuid(entry: Entry): UUID? = entry.customIconUuid

    fun getGroupIconUuid(group: Group): UUID? = group.customIconUuid
}
