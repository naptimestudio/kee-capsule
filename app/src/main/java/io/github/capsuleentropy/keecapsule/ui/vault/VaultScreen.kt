package io.github.capsuleentropy.keecapsule.ui.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.data.model.KeePassEntry
import io.github.capsuleentropy.keecapsule.data.model.KeePassGroup
import io.github.capsuleentropy.keecapsule.data.model.SearchResultItem
import io.github.capsuleentropy.keecapsule.data.util.MoveTarget
import io.github.capsuleentropy.keecapsule.ui.components.ActionIcon
import io.github.capsuleentropy.keecapsule.ui.components.FlatTextField
import io.github.capsuleentropy.keecapsule.ui.components.LoadingBar
import io.github.capsuleentropy.keecapsule.ui.components.OverflowMenu
import io.github.capsuleentropy.keecapsule.ui.components.OverflowMenuItem
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme

/** What the vault screen asks its host to do. */
internal interface VaultActions {
    fun onBack()
    fun onLock()
    fun onRename(newName: String)
    fun onQueryChange(query: String)
    fun onOpenGroup(group: KeePassGroup)
    fun onOpenEntry(entry: KeePassEntry)
    fun onOpenSearchResult(result: SearchResultItem)
    fun onDeleteGroup(group: KeePassGroup)
    fun onDeleteEntry(entry: KeePassEntry)
    fun onCopyUsername(entry: KeePassEntry)
    fun onCopyPassword(entry: KeePassEntry)
    fun onCopyOneTimeCode(entry: KeePassEntry)
    fun onStartReorder()
    fun onMoveInDraft(isGroup: Boolean, from: Int, to: Int)
    fun onDoneReorder()
    fun onCancelReorder()
    fun moveTargets(movingGroupUuid: String?): List<MoveTarget>
    fun onMoveEntry(entry: KeePassEntry, targetUuid: String)
    fun onMoveGroup(group: KeePassGroup, targetUuid: String)
}

/** The row whose Move to… was chosen, while the dialog for it is open. */
private class MoveRequest(val uuid: String, val isGroup: Boolean)

// Keeps the open Move dialog through a rotation by the row's uuid alone, so no name from the
// database goes into the saved state. The row is found again in the open group.
private val MoveRequestSaver = listSaver<MoveRequest?, Any>(
    save = { request -> request?.let { listOf(it.uuid, it.isGroup) } ?: emptyList() },
    restore = { saved -> if (saved.isEmpty()) null else MoveRequest(saved[0] as String, saved[1] as Boolean) },
)

/**
 * The vault: the open group's subgroups and entries, or, while [query] is not empty, the results
 * of searching the whole vault. [clearFocusSignal] changes whenever the host ends a search, so the
 * search field lets go of the keyboard. With a [reorderDraft] the screen is in reorder mode: the
 * rows can only be dragged, and the draft's order is drawn instead of the group's.
 */
@Composable
internal fun VaultScreen(
    title: String,
    canGoBack: Boolean,
    group: KeePassGroup?,
    searchResults: List<SearchResultItem>?,
    query: String,
    clearFocusSignal: Int,
    isSaving: Boolean,
    reorderDraft: ReorderDraft?,
    actions: VaultActions,
    modifier: Modifier = Modifier,
) {
    var renaming by rememberSaveable { mutableStateOf(false) }
    var moveRequest by rememberSaveable(stateSaver = MoveRequestSaver) { mutableStateOf<MoveRequest?>(null) }
    val groupListStates = rememberSaveableStateHolder()
    val focusManager = LocalFocusManager.current
    LaunchedEffect(clearFocusSignal) { focusManager.clearFocus() }

    // Search results have no order of their own, so there is nothing to reorder in them. A group
    // with fewer than two subgroups and two entries has nothing to put in another order either.
    val canReorder = searchResults == null && query.isEmpty() && group != null &&
        (group.subGroups.size > 1 || group.entries.size > 1)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(KeeCapsuleTheme.colors.primaryBackground)
            .statusBarsPadding(),
    ) {
        if (reorderDraft != null) {
            ReorderTopBar(enabled = !isSaving, onCancel = actions::onCancelReorder, onDone = actions::onDoneReorder)
        } else {
            VaultTopBar(
                title = title,
                canGoBack = canGoBack,
                enabled = !isSaving,
                canRename = group != null,
                canReorder = canReorder,
                onBack = actions::onBack,
                onRename = { renaming = true },
                onReorder = actions::onStartReorder,
                onLock = actions::onLock,
            )
        }

        // Searches the whole vault, not just the open group. Hidden in reorder mode, where the
        // list is the open group and nothing else.
        if (reorderDraft != null) {
            Spacer(Modifier.height(8.dp))
        } else {
            FlatTextField(
                value = query,
                onValueChange = actions::onQueryChange,
                placeholder = stringResource(R.string.search_vault),
                containerColor = KeeCapsuleTheme.colors.cardBackground,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                // The results update as the user types; the search key just puts the keyboard away.
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                leadingContent = {
                    Icon(
                        painter = painterResource(R.drawable.ic_search),
                        contentDescription = null,
                        tint = KeeCapsuleTheme.colors.icon,
                    )
                },
                trailingContent = if (query.isNotEmpty()) {
                    {
                        ActionIcon(
                            iconRes = R.drawable.ic_close,
                            contentDescription = stringResource(R.string.clear_search),
                            onClick = { actions.onQueryChange("") },
                            tint = KeeCapsuleTheme.colors.icon,
                        )
                    }
                } else {
                    null
                },
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 16.dp),
            )
        }

        LoadingBar(visible = isSaving)

        Box(Modifier.fillMaxSize()) {
            val listGroupUuid = reorderDraft?.groupUuid ?: group?.uuid
            if (reorderDraft == null && searchResults != null) {
                SearchResults(
                    results = searchResults,
                    actions = actions,
                    onOpen = { result ->
                        groupListStates.removeState(result.groupUuid)
                        actions.onOpenSearchResult(result)
                    },
                )
            } else if (listGroupUuid != null) {
                // Each group keeps its own scroll position while it is on the way back: Back or the
                // end of a search returns to where the list was left. A group that is opened, even
                // one seen before, forgets its position first and so starts at its top. Reorder
                // mode shares the position, so it opens where the list was and leaves the list
                // where it ended.
                groupListStates.SaveableStateProvider(listGroupUuid) {
                    val listState = rememberLazyListState()
                    if (reorderDraft != null) {
                        ReorderList(
                            draft = reorderDraft,
                            listState = listState,
                            enabled = !isSaving,
                            onMove = actions::onMoveInDraft,
                        )
                    } else if (group != null) {
                        GroupList(
                            group = group,
                            listState = listState,
                            isSaving = isSaving,
                            actions = actions,
                            onOpenGroup = { child ->
                                groupListStates.removeState(child.uuid)
                                actions.onOpenGroup(child)
                            },
                            onMove = { moveRequest = it },
                        )
                    }
                }
            }
        }
    }

    moveRequest?.let { request ->
        // The row, found in the open group for its name and for the move. While it is not there,
        // as when the group has not been shown again yet after a rotation, there is no dialog.
        val movingGroup = group?.subGroups?.firstOrNull { request.isGroup && it.uuid == request.uuid }
        val movingEntry = group?.entries?.firstOrNull { !request.isGroup && it.uuid == request.uuid }
        val name = movingGroup?.name ?: movingEntry?.title ?: return@let
        val targets = remember(request) { actions.moveTargets(request.uuid.takeIf { request.isGroup }) }
        MoveDialog(
            itemName = name,
            targets = targets,
            onPick = { target ->
                moveRequest = null
                val uuid = target.uuid.toString()
                movingGroup?.let { actions.onMoveGroup(it, uuid) }
                movingEntry?.let { actions.onMoveEntry(it, uuid) }
            },
            onCancel = { moveRequest = null },
        )
    }

    if (renaming) {
        val isRoot = !canGoBack
        RenameDialog(
            title = stringResource(if (isRoot) R.string.rename_database else R.string.rename_group),
            currentName = title,
            onRename = {
                renaming = false
                actions.onRename(it)
            },
            onCancel = { renaming = false },
        )
    }
}

// Keeps the last row clear of the bottom bar.
internal val ListBottomPadding = 88.dp

/**
 * The open group's subgroups, then its entries, scrolled as [listState] says. The rows' ⋮ menus are
 * off while [isSaving]: a delete started then would begin from the vault as it was before that
 * save, and one of the two changes would be lost. [onMove] is told which row asked to move to
 * another group.
 */
@Composable
private fun GroupList(
    group: KeePassGroup,
    listState: LazyListState,
    isSaving: Boolean,
    actions: VaultActions,
    onOpenGroup: (KeePassGroup) -> Unit,
    onMove: (MoveRequest) -> Unit,
) {
    LazyColumn(state = listState, contentPadding = PaddingValues(bottom = ListBottomPadding)) {
        items(group.subGroups, key = { groupRowKey(it.uuid) }) { child ->
            val hasContents = child.entryCount > 0 || child.groupCount > 0
            VaultListRow(
                title = child.name,
                subtitle = groupSubtitle(child),
                customIcon = child.customIcon,
                isGroup = true,
                deleteTitle = stringResource(R.string.delete_group),
                deleteMessage = if (hasContents) {
                    val entries = pluralStringResource(R.plurals.entry_count, child.entryCount, child.entryCount)
                    val groups = pluralStringResource(R.plurals.group_count, child.groupCount, child.groupCount)
                    stringResource(R.string.confirm_delete_group_warning, child.name, entries, groups)
                } else {
                    stringResource(R.string.confirm_delete_group, child.name)
                },
                menuEnabled = !isSaving,
                onClick = { onOpenGroup(child) },
                onDelete = { actions.onDeleteGroup(child) },
                onMove = { onMove(MoveRequest(child.uuid, isGroup = true)) },
            )
        }
        items(group.entries, key = { entryRowKey(it.uuid) }) { entry ->
            VaultListRow(
                title = entry.title,
                subtitle = entrySubtitle(entry),
                customIcon = entry.customIcon,
                isGroup = false,
                deleteTitle = stringResource(R.string.delete_entry),
                deleteMessage = stringResource(R.string.confirm_delete_entry, entry.title),
                menuEnabled = !isSaving,
                onClick = { actions.onOpenEntry(entry) },
                onDelete = { actions.onDeleteEntry(entry) },
                onMove = { onMove(MoveRequest(entry.uuid, isGroup = false)) },
                onCopyUsername = copyUsernameAction(entry, actions),
                onCopyPassword = copyPasswordAction(entry, actions),
                onCopyOneTimeCode = copyOneTimeCodeAction(entry, actions),
            )
        }
    }
}

// A copy action is left out (null) when its field is empty. Checking the password for emptiness
// does not reveal it.
private fun copyUsernameAction(entry: KeePassEntry, actions: VaultActions): (() -> Unit)? =
    if (entry.username.isEmpty()) null else ({ actions.onCopyUsername(entry) })

private fun copyPasswordAction(entry: KeePassEntry, actions: VaultActions): (() -> Unit)? =
    if (entry.password.isEmpty()) null else ({ actions.onCopyPassword(entry) })

// Shown whenever the field is not empty. Whether it can be read is only found out on the tap, so
// no secret is revealed while the list is drawn.
private fun copyOneTimeCodeAction(entry: KeePassEntry, actions: VaultActions): (() -> Unit)? =
    if (entry.otp.isEmpty()) null else ({ actions.onCopyOneTimeCode(entry) })

@Composable
private fun BoxScope.SearchResults(
    results: List<SearchResultItem>,
    actions: VaultActions,
    onOpen: (SearchResultItem) -> Unit,
) {
    if (results.isEmpty()) {
        Text(
            text = stringResource(R.string.search_no_results),
            style = MaterialTheme.typography.bodyLarge,
            color = KeeCapsuleTheme.colors.textSecondary,
            modifier = Modifier.align(Alignment.Center),
        )
        return
    }
    LazyColumn(contentPadding = PaddingValues(bottom = ListBottomPadding)) {
        items(results, key = { result ->
            when (val item = result.item) {
                is KeePassGroup -> groupRowKey(item.uuid)
                is KeePassEntry -> entryRowKey(item.uuid)
                else -> result.path
            }
        }) { result ->
            when (val item = result.item) {
                is KeePassGroup -> SearchResultRow(
                    title = item.name,
                    path = result.path,
                    customIcon = item.customIcon,
                    isGroup = true,
                    onClick = { onOpen(result) },
                )

                is KeePassEntry -> SearchResultRow(
                    title = item.title,
                    path = result.path,
                    customIcon = item.customIcon,
                    isGroup = false,
                    onClick = { onOpen(result) },
                    onCopyUsername = copyUsernameAction(item, actions),
                    onCopyPassword = copyPasswordAction(item, actions),
                    onCopyOneTimeCode = copyOneTimeCodeAction(item, actions),
                )
            }
        }
    }
}

/**
 * Back (below the root only) and the title on the left; Rename, Lock and a ⋮ menu with Reorder on
 * the right. The menu is left out when there is nothing to reorder ([canReorder] false), and
 * greyed out while the vault saves.
 */
@Composable
private fun VaultTopBar(
    title: String,
    canGoBack: Boolean,
    enabled: Boolean,
    canRename: Boolean,
    canReorder: Boolean,
    onBack: () -> Unit,
    onRename: () -> Unit,
    onReorder: () -> Unit,
    onLock: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 4.dp),
    ) {
        if (canGoBack) {
            IconButton(onClick = onBack, enabled = enabled, colors = greyIconButtonColors()) {
                Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.back))
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = KeeCapsuleTheme.colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(start = if (canGoBack) 4.dp else 12.dp),
        )
        IconButton(onClick = onRename, enabled = enabled && canRename, colors = greyIconButtonColors()) {
            Icon(painterResource(R.drawable.ic_edit), contentDescription = stringResource(R.string.rename))
        }
        IconButton(onClick = onLock, colors = greyIconButtonColors()) {
            Icon(painterResource(R.drawable.ic_lock), contentDescription = stringResource(R.string.lock_vault))
        }
        OverflowMenu(
            items = if (canReorder) {
                listOf(OverflowMenuItem(R.string.reorder, R.drawable.ic_swap_vert, onClick = onReorder))
            } else {
                emptyList()
            },
            enabled = enabled,
        )
    }
}

/** Reorder mode's top bar: Cancel on the left, the title, Done on the right. */
@Composable
private fun ReorderTopBar(enabled: Boolean, onCancel: () -> Unit, onDone: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 4.dp),
    ) {
        TextButton(onClick = onCancel, enabled = enabled, modifier = Modifier.align(Alignment.CenterStart)) {
            Text(text = stringResource(R.string.cancel), color = KeeCapsuleTheme.colors.textSecondary)
        }
        Text(
            text = stringResource(R.string.reorder_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = KeeCapsuleTheme.colors.textSecondary,
            modifier = Modifier.align(Alignment.Center),
        )
        TextButton(onClick = onDone, enabled = enabled, modifier = Modifier.align(Alignment.CenterEnd)) {
            Text(
                text = stringResource(R.string.done),
                fontWeight = FontWeight.Bold,
                color = if (enabled) KeeCapsuleTheme.colors.brand else KeeCapsuleTheme.colors.textSecondary,
            )
        }
    }
}

/** Grey icons for the top bar, like the Home screen's row icons. */
@Composable
private fun greyIconButtonColors() = IconButtonDefaults.iconButtonColors(contentColor = KeeCapsuleTheme.colors.icon)

private val previewActions = object : VaultActions {
    override fun onBack() {}
    override fun onLock() {}
    override fun onRename(newName: String) {}
    override fun onQueryChange(query: String) {}
    override fun onOpenGroup(group: KeePassGroup) {}
    override fun onOpenEntry(entry: KeePassEntry) {}
    override fun onOpenSearchResult(result: SearchResultItem) {}
    override fun onDeleteGroup(group: KeePassGroup) {}
    override fun onDeleteEntry(entry: KeePassEntry) {}
    override fun onCopyUsername(entry: KeePassEntry) {}
    override fun onCopyPassword(entry: KeePassEntry) {}
    override fun onCopyOneTimeCode(entry: KeePassEntry) {}
    override fun onStartReorder() {}
    override fun onMoveInDraft(isGroup: Boolean, from: Int, to: Int) {}
    override fun onDoneReorder() {}
    override fun onCancelReorder() {}
    override fun moveTargets(movingGroupUuid: String?): List<MoveTarget> = emptyList()
    override fun onMoveEntry(entry: KeePassEntry, targetUuid: String) {}
    override fun onMoveGroup(group: KeePassGroup, targetUuid: String) {}
}

private val previewProton = KeePassEntry(uuid = "e1", title = "Proton", username = "work.steve@gmail.com")
private val previewGroup = KeePassGroup(
    uuid = "g1",
    name = "Vault",
    subGroups = listOf(KeePassGroup(uuid = "g2", name = "Personal", entryCount = 4, groupCount = 1)),
    entries = listOf(previewProton, KeePassEntry(uuid = "e2", title = "Bank", username = "")),
)

@Preview(showBackground = true, widthDp = 380, heightDp = 720, name = "Group")
@Composable
private fun VaultScreenGroupPreview() {
    KeeCapsuleTheme {
        VaultScreen(
            title = "Vault",
            canGoBack = false,
            group = previewGroup,
            searchResults = null,
            query = "",
            clearFocusSignal = 0,
            isSaving = false,
            reorderDraft = null,
            actions = previewActions,
        )
    }
}

@Preview(showBackground = true, widthDp = 380, heightDp = 720, name = "Reorder")
@Composable
private fun VaultScreenReorderPreview() {
    KeeCapsuleTheme {
        VaultScreen(
            title = "Vault",
            canGoBack = false,
            group = previewGroup,
            searchResults = null,
            query = "",
            clearFocusSignal = 0,
            isSaving = false,
            reorderDraft = ReorderDraft(previewGroup.uuid, previewGroup.subGroups, previewGroup.entries),
            actions = previewActions,
        )
    }
}

@Preview(showBackground = true, widthDp = 380, heightDp = 720, name = "Search")
@Composable
private fun VaultScreenSearchPreview() {
    KeeCapsuleTheme {
        VaultScreen(
            title = "Vault",
            canGoBack = false,
            group = previewGroup,
            searchResults = listOf(SearchResultItem(previewProton, "g2", "Personal › Email")),
            query = "pro",
            clearFocusSignal = 0,
            isSaving = false,
            reorderDraft = null,
            actions = previewActions,
        )
    }
}
