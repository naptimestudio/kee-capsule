package io.github.capsuleentropy.keecapsule.data.util

import app.keemobile.kotpass.models.Group
import app.keemobile.kotpass.models.TimeData
import java.time.Instant
import java.util.UUID

/** A group an item can be moved to. [depth] is 0 for the root, 1 for its subgroups, and so on. */
data class MoveTarget(val uuid: UUID, val name: String, val depth: Int)

/**
 * Moving an entry or a group to another group. The moved item goes to the end of its new group
 * and records the move as KeePass and KeePassXC do: its location time becomes the time of the move
 * and it remembers the group it came from. Merging two copies of a database relies on the location
 * time to tell which copy has the item in its latest place. Nothing else about the item changes,
 * and what is inside a moved group keeps its own times.
 */
object VaultMove {

    /**
     * The groups an item can be moved to, in tree order, the root first and named [rootName].
     * [currentParent] is left out, as moving there changes nothing. With [movingGroup] given, that
     * group and everything inside it is left out too: a group cannot go into itself.
     */
    fun targets(root: Group, rootName: String, currentParent: UUID, movingGroup: UUID? = null): List<MoveTarget> {
        val result = mutableListOf<MoveTarget>()
        fun visit(group: Group, depth: Int) {
            if (group.uuid == movingGroup) return
            if (group.uuid != currentParent) {
                result += MoveTarget(group.uuid, if (depth == 0) rootName else group.name, depth)
            }
            group.groups.forEach { visit(it, depth + 1) }
        }
        visit(root, 0)
        return result
    }

    /**
     * [root] with the entry moved into [targetUuid] at [now], or null if either is not in the
     * tree.
     */
    fun moveEntry(root: Group, entryUuid: UUID, targetUuid: UUID, now: Instant = Instant.now()): Group? {
        val parent = findParentOfEntry(root, entryUuid) ?: return null
        if (findGroup(root, targetUuid) == null) return null
        val entry = parent.entries.first { it.uuid == entryUuid }
        val moved = entry.copy(times = entry.times.movedAt(now), previousParentGroup = parent.uuid)
        return root
            .transform { it.copy(entries = it.entries.filter { child -> child.uuid != entryUuid }) }
            .transform { if (it.uuid == targetUuid) it.copy(entries = it.entries + moved) else it }
    }

    /**
     * [root] with the group moved into [targetUuid] at [now]. Null if either is not in the tree,
     * if the group is the root, or if the target is the group itself or inside it.
     */
    fun moveGroup(root: Group, groupUuid: UUID, targetUuid: UUID, now: Instant = Instant.now()): Group? {
        if (groupUuid == root.uuid) return null
        val parent = findParentOfGroup(root, groupUuid) ?: return null
        val moving = parent.groups.first { it.uuid == groupUuid }
        if (findGroup(moving, targetUuid) != null) return null
        if (findGroup(root, targetUuid) == null) return null
        val moved = moving.copy(times = moving.times.movedAt(now), previousParentGroup = parent.uuid)
        return root
            .transform { it.copy(groups = it.groups.filter { child -> child.uuid != groupUuid }) }
            .transform { if (it.uuid == targetUuid) it.copy(groups = it.groups + moved) else it }
    }

    // An item with no times at all gets them all set to the time of the move, as kotpass does.
    private fun TimeData?.movedAt(now: Instant): TimeData = this?.copy(locationChanged = now) ?: TimeData.create(now)

    private fun findGroup(group: Group, uuid: UUID): Group? =
        if (group.uuid == uuid) group else group.groups.firstNotNullOfOrNull { findGroup(it, uuid) }

    private fun findParentOfEntry(group: Group, uuid: UUID): Group? = when {
        group.entries.any { it.uuid == uuid } -> group
        else -> group.groups.firstNotNullOfOrNull { findParentOfEntry(it, uuid) }
    }

    private fun findParentOfGroup(group: Group, uuid: UUID): Group? = when {
        group.groups.any { it.uuid == uuid } -> group
        else -> group.groups.firstNotNullOfOrNull { findParentOfGroup(it, uuid) }
    }

    // Applies [change] to every group of the tree, the deepest first.
    private fun Group.transform(change: (Group) -> Group): Group =
        change(copy(groups = groups.map { it.transform(change) }))
}
