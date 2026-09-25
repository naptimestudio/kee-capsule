package io.github.capsulelabz.keecapsule.data.util

import app.keemobile.kotpass.models.Entry
import app.keemobile.kotpass.models.Group
import java.util.UUID

/**
 * A single search match: either a group or an entry, never both.
 *
 * @property parentUuid The group the match sits in. Opening the result navigates there first.
 * @property path The groups from the root down to [parentUuid], for "Personal › Email" labels.
 */
data class VaultSearchHit(
    val group: Group?,
    val entry: Entry?,
    val parentUuid: UUID,
    val path: List<Group>
)

/**
 * Whole-vault search over the kotpass group tree.
 *
 * Deliberately searches only names, titles, usernames and URLs. Password fields are never
 * searched: a match would confirm a guessed password to anyone watching. Notes are left out too,
 * as they often hold recovery codes and other secrets.
 */
object VaultSearch {

    /**
     * @param recycleBinUuid The Recycle Bin group to leave out, or null to search everything.
     * @return Matching groups first, then matching entries, each in tree order. Empty for a blank
     *  query. The root group itself is never returned.
     */
    fun search(root: Group, query: String, recycleBinUuid: UUID?): List<VaultSearchHit> {
        val needle = query.trim()
        if (needle.isEmpty()) return emptyList()

        val groupHits = mutableListOf<VaultSearchHit>()
        val entryHits = mutableListOf<VaultSearchHit>()

        fun visit(group: Group, path: List<Group>) {
            val pathToHere = path + group
            group.entries
                .filter { it.matches(needle) }
                .forEach { entryHits += VaultSearchHit(null, it, group.uuid, pathToHere) }

            group.groups
                .filter { it.uuid != recycleBinUuid }
                .forEach { child ->
                    if (child.name.contains(needle, ignoreCase = true)) {
                        groupHits += VaultSearchHit(child, null, group.uuid, pathToHere)
                    }
                    visit(child, pathToHere)
                }
        }

        visit(root, emptyList())
        return groupHits + entryHits
    }

    private fun Entry.matches(needle: String): Boolean =
        listOf(fields.title, fields.userName, fields.url)
            .any { it?.content?.contains(needle, ignoreCase = true) == true }
}
