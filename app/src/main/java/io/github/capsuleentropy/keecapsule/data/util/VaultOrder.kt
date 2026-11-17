package io.github.capsuleentropy.keecapsule.data.util

import app.keemobile.kotpass.models.Group
import java.util.UUID

/**
 * Putting a group's subgroups and entries in a new order. The order is the one the two lists have
 * in the file, so it travels with the database.
 */
object VaultOrder {

    /** [list] with the item at [from] moved to position [to]. Out-of-range positions change nothing. */
    fun <T> move(list: List<T>, from: Int, to: Int): List<T> {
        if (from !in list.indices || to !in list.indices || from == to) return list
        return list.toMutableList().apply { add(to, removeAt(from)) }
    }

    /**
     * [group] with its subgroups and entries in the order of [groupUuids] and [entryUuids]. A child
     * missing from an order stays after the listed ones, in its old order; a UUID that is not a
     * child is ignored. Nothing else changes, the times included.
     */
    fun applyOrder(group: Group, groupUuids: List<UUID>, entryUuids: List<UUID>): Group = group.copy(
        groups = group.groups.sortedByOrder(groupUuids) { it.uuid },
        entries = group.entries.sortedByOrder(entryUuids) { it.uuid },
    )

    // The sort is stable, so the children that are not listed keep their old order.
    private fun <T> List<T>.sortedByOrder(order: List<UUID>, uuidOf: (T) -> UUID): List<T> {
        val positions = order.withIndex().associate { (index, uuid) -> uuid to index }
        return sortedBy { positions[uuidOf(it)] ?: Int.MAX_VALUE }
    }
}
