package io.github.capsuleentropy.keecapsule.ui.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.data.model.KeePassEntry
import io.github.capsuleentropy.keecapsule.data.model.KeePassGroup
import io.github.capsuleentropy.keecapsule.ui.components.ConfirmDialog
import io.github.capsuleentropy.keecapsule.ui.components.EntryIcon
import io.github.capsuleentropy.keecapsule.ui.components.OverflowMenu
import io.github.capsuleentropy.keecapsule.ui.components.OverflowMenuItem
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme

// Every list of the vault keys its rows the same way, so the lists can share a scroll position and
// a row keeps its place from one list to the next.
private const val GROUP_KEY_PREFIX = "group-"
private const val ENTRY_KEY_PREFIX = "entry-"

/** The list key of the row for the subgroup with [uuid]. */
internal fun groupRowKey(uuid: String) = GROUP_KEY_PREFIX + uuid

/** The list key of the row for the entry with [uuid]. */
internal fun entryRowKey(uuid: String) = ENTRY_KEY_PREFIX + uuid

/** Whether [key] is the key of a subgroup's row rather than an entry's. */
internal fun isGroupRowKey(key: String) = key.startsWith(GROUP_KEY_PREFIX)

/** A subgroup row's subtitle: how many entries and groups are in it. */
@Composable
internal fun groupSubtitle(group: KeePassGroup): String {
    val entries = pluralStringResource(R.plurals.entry_count, group.entryCount, group.entryCount)
    val groups = pluralStringResource(R.plurals.group_count, group.groupCount, group.groupCount)
    return stringResource(R.string.group_subtitle, entries, groups)
}

/** An entry row's subtitle: its username, or that it has none. */
@Composable
internal fun entrySubtitle(entry: KeePassEntry): String =
    entry.username.ifEmpty { stringResource(R.string.no_username) }

/** A group's grey folder, or an entry's (or group's) own icon. */
@Composable
private fun NodeIcon(title: String, customIcon: ByteArray?, isGroup: Boolean) {
    if (isGroup && customIcon == null) {
        Icon(
            painter = painterResource(R.drawable.ic_folder),
            contentDescription = null,
            tint = KeeCapsuleTheme.colors.icon,
            modifier = Modifier
                .size(40.dp)
                .padding(4.dp),
        )
    } else {
        EntryIcon(title = title, customIcon = customIcon, size = 40.dp)
    }
}

/** The white card every row is drawn on: icon, title and subtitle, and an optional [trailing] slot. */
@Composable
private fun NodeCard(
    title: String,
    subtitle: String,
    customIcon: ByteArray?,
    isGroup: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(KeeCapsuleTheme.colors.cardBackground)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(12.dp),
    ) {
        NodeIcon(title = title, customIcon = customIcon, isGroup = isGroup)
        Column(
            Modifier
                .weight(1f)
                .padding(start = 16.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = KeeCapsuleTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = KeeCapsuleTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        trailing?.invoke()
    }
}

/**
 * The ⋮ menu of a row: each action whose callback is not null. With none there is no button.
 * Kept to 40dp, the height of the row's icon, so the button does not make the row taller.
 */
@Composable
private fun RowMenu(
    onCopyUsername: (() -> Unit)?,
    onCopyPassword: (() -> Unit)?,
    onCopyOneTimeCode: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    enabled: Boolean = true,
    onMove: (() -> Unit)? = null,
) {
    val items = buildList {
        onCopyUsername?.let { add(OverflowMenuItem(R.string.copy_username, R.drawable.ic_content_copy, onClick = it)) }
        onCopyPassword?.let { add(OverflowMenuItem(R.string.copy_password, R.drawable.ic_content_copy, onClick = it)) }
        onCopyOneTimeCode?.let {
            add(OverflowMenuItem(R.string.copy_one_time_code, R.drawable.ic_content_copy, onClick = it))
        }
        onMove?.let { add(OverflowMenuItem(R.string.move_to, R.drawable.ic_drive_file_move, onClick = it)) }
        onDelete?.let { add(OverflowMenuItem(R.string.delete, R.drawable.ic_delete, destructive = true, onClick = it)) }
    }
    OverflowMenu(items = items, modifier = Modifier.size(40.dp), enabled = enabled)
}

/**
 * A row of the open group. Its ⋮ menu holds Move to…, Delete, which asks for confirmation, and,
 * for an entry, the copy actions whose callback is not null. With [menuEnabled] false the ⋮
 * button is greyed out, as it is while the vault saves.
 */
@Composable
internal fun VaultListRow(
    title: String,
    subtitle: String,
    customIcon: ByteArray?,
    isGroup: Boolean,
    deleteTitle: String,
    deleteMessage: String,
    menuEnabled: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onMove: () -> Unit,
    onCopyUsername: (() -> Unit)? = null,
    onCopyPassword: (() -> Unit)? = null,
    onCopyOneTimeCode: (() -> Unit)? = null,
) {
    var confirmingDelete by remember { mutableStateOf(false) }

    NodeCard(
        title = title,
        subtitle = subtitle,
        customIcon = customIcon,
        isGroup = isGroup,
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        trailing = {
            RowMenu(
                onCopyUsername = onCopyUsername,
                onCopyPassword = onCopyPassword,
                onCopyOneTimeCode = onCopyOneTimeCode,
                onDelete = { confirmingDelete = true },
                enabled = menuEnabled,
                onMove = onMove,
            )
        },
    )

    if (confirmingDelete) {
        ConfirmDialog(
            title = deleteTitle,
            message = deleteMessage,
            confirmLabel = stringResource(R.string.delete),
            onConfirm = {
                confirmingDelete = false
                onDelete()
            },
            onCancel = { confirmingDelete = false },
        )
    }
}

/**
 * A search result: the same card, with where the match lives as the subtitle. An entry gets the
 * ⋮ menu with the copy actions whose callback is not null.
 */
@Composable
internal fun SearchResultRow(
    title: String,
    path: String,
    customIcon: ByteArray?,
    isGroup: Boolean,
    onClick: () -> Unit,
    onCopyUsername: (() -> Unit)? = null,
    onCopyPassword: (() -> Unit)? = null,
    onCopyOneTimeCode: (() -> Unit)? = null,
) {
    NodeCard(
        title = title,
        subtitle = path,
        customIcon = customIcon,
        isGroup = isGroup,
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        trailing = {
            RowMenu(
                onCopyUsername = onCopyUsername,
                onCopyPassword = onCopyPassword,
                onCopyOneTimeCode = onCopyOneTimeCode,
                onDelete = null,
            )
        },
    )
}

/**
 * A row in reorder mode: the same card, but it cannot be opened and has no ⋮ menu. Its drag handle
 * takes [handleModifier] for the drag itself. For TalkBack, which cannot drag, the handle also
 * offers Move up and Move down, each left out when [onMoveUp] or [onMoveDown] is null. [modifier]
 * is where the list puts the lift of a row that is being dragged.
 */
@Composable
internal fun ReorderRow(
    title: String,
    subtitle: String,
    customIcon: ByteArray?,
    isGroup: Boolean,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    modifier: Modifier = Modifier,
    handleModifier: Modifier = Modifier,
) {
    val handleDescription = stringResource(R.string.reorder_handle, title)
    val moveUp = stringResource(R.string.move_up)
    val moveDown = stringResource(R.string.move_down)

    NodeCard(
        title = title,
        subtitle = subtitle,
        customIcon = customIcon,
        isGroup = isGroup,
        onClick = null,
        // The margin comes first, so a lift in [modifier] is drawn around the card alone.
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp).then(modifier),
        trailing = {
            Icon(
                painter = painterResource(R.drawable.ic_drag_indicator),
                contentDescription = null,
                tint = KeeCapsuleTheme.colors.icon,
                modifier = Modifier
                    .size(40.dp)
                    .padding(8.dp)
                    .then(handleModifier)
                    .semantics {
                        contentDescription = handleDescription
                        customActions = listOfNotNull(
                            onMoveUp?.let { action ->
                                CustomAccessibilityAction(moveUp) {
                                    action()
                                    true
                                }
                            },
                            onMoveDown?.let { action ->
                                CustomAccessibilityAction(moveDown) {
                                    action()
                                    true
                                }
                            },
                        )
                    },
            )
        },
    )
}

@Preview(showBackground = true, backgroundColor = 0xFFF3F6F9, widthDp = 380, name = "Rows")
@Composable
private fun VaultRowPreview() {
    KeeCapsuleTheme {
        Column {
            VaultListRow(
                title = "Personal",
                subtitle = "4 entries, 2 groups",
                customIcon = null,
                isGroup = true,
                deleteTitle = "Delete Group",
                deleteMessage = "",
                menuEnabled = true,
                onClick = {},
                onDelete = {},
                onMove = {},
            )
            VaultListRow(
                title = "Proton",
                subtitle = "work.steve@gmail.com",
                customIcon = null,
                isGroup = false,
                deleteTitle = "Delete Entry",
                deleteMessage = "",
                menuEnabled = true,
                onClick = {},
                onDelete = {},
                onMove = {},
                onCopyUsername = {},
                onCopyPassword = {},
                onCopyOneTimeCode = {},
            )
            ReorderRow(
                title = "Proton",
                subtitle = "work.steve@gmail.com",
                customIcon = null,
                isGroup = false,
                onMoveUp = {},
                onMoveDown = null,
            )
            SearchResultRow(
                title = "Proton",
                path = "Personal › Email",
                customIcon = null,
                isGroup = false,
                onClick = {},
                onCopyUsername = {},
                onCopyPassword = {},
                onCopyOneTimeCode = {},
            )
        }
    }
}
