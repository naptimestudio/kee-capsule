package io.github.capsulelabz.keecapsule.data.model

/**
 * One row in the vault search results.
 *
 * @property item The matching [KeePassGroup] or [KeePassEntry].
 * @property groupUuid The group to open when the row is tapped: the group itself for a group
 *  match, or the group containing the entry for an entry match.
 * @property path Where the match lives, e.g. "Personal › Email".
 */
data class SearchResultItem(
    val item: Any,
    val groupUuid: String,
    val path: String
)
