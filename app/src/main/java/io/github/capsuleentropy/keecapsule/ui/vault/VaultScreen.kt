package io.github.capsuleentropy.keecapsule.ui.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import io.github.capsuleentropy.keecapsule.ui.components.ActionIcon
import io.github.capsuleentropy.keecapsule.ui.components.FlatTextField
import io.github.capsuleentropy.keecapsule.ui.components.LoadingBar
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
}

/**
 * The vault: the open group's subgroups and entries, or, while [query] is not empty, the results
 * of searching the whole vault. [clearFocusSignal] changes whenever the host ends a search, so the
 * search field lets go of the keyboard.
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
    actions: VaultActions,
    modifier: Modifier = Modifier,
) {
    var renaming by rememberSaveable { mutableStateOf(false) }
    val groupListStates = rememberSaveableStateHolder()
    val focusManager = LocalFocusManager.current
    LaunchedEffect(clearFocusSignal) { focusManager.clearFocus() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(KeeCapsuleTheme.colors.primaryBackground)
            .statusBarsPadding(),
    ) {
        VaultTopBar(
            title = title,
            canGoBack = canGoBack,
            enabled = !isSaving,
            canRename = group != null,
            onBack = actions::onBack,
            onRename = { renaming = true },
            onLock = actions::onLock,
        )

        // Searches the whole vault, not just the open group.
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

        LoadingBar(visible = isSaving)

        Box(Modifier.fillMaxSize()) {
            if (searchResults != null) {
                SearchResults(
                    results = searchResults,
                    actions = actions,
                    onOpen = { result ->
                        groupListStates.removeState(result.groupUuid)
                        actions.onOpenSearchResult(result)
                    },
                )
            } else if (group != null) {
                // Each group keeps its own scroll position while it is on the way back: Back or the
                // end of a search returns to where the list was left. A group that is opened, even
                // one seen before, forgets its position first and so starts at its top.
                groupListStates.SaveableStateProvider(group.uuid) {
                    GroupList(
                        group = group,
                        isSaving = isSaving,
                        actions = actions,
                        onOpenGroup = { child ->
                            groupListStates.removeState(child.uuid)
                            actions.onOpenGroup(child)
                        },
                    )
                }
            }
        }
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
private val ListBottomPadding = 88.dp

/**
 * The open group's subgroups, then its entries. The rows' ⋮ menus are off while [isSaving]: a
 * delete started then would begin from the vault as it was before that save, and one of the two
 * changes would be lost.
 */
@Composable
private fun GroupList(
    group: KeePassGroup,
    isSaving: Boolean,
    actions: VaultActions,
    onOpenGroup: (KeePassGroup) -> Unit,
) {
    LazyColumn(contentPadding = PaddingValues(bottom = ListBottomPadding)) {
        items(group.subGroups, key = { "group-${it.uuid}" }) { child ->
            val hasContents = child.entryCount > 0 || child.groupCount > 0
            val entries = pluralStringResource(R.plurals.entry_count, child.entryCount, child.entryCount)
            val groups = pluralStringResource(R.plurals.group_count, child.groupCount, child.groupCount)
            VaultListRow(
                title = child.name,
                subtitle = stringResource(R.string.group_subtitle, entries, groups),
                customIcon = child.customIcon,
                isGroup = true,
                deleteTitle = stringResource(R.string.delete_group),
                deleteMessage = if (hasContents) {
                    stringResource(R.string.confirm_delete_group_warning, child.name, entries, groups)
                } else {
                    stringResource(R.string.confirm_delete_group, child.name)
                },
                menuEnabled = !isSaving,
                onClick = { onOpenGroup(child) },
                onDelete = { actions.onDeleteGroup(child) },
            )
        }
        items(group.entries, key = { "entry-${it.uuid}" }) { entry ->
            VaultListRow(
                title = entry.title,
                subtitle = entry.username.ifEmpty { stringResource(R.string.no_username) },
                customIcon = entry.customIcon,
                isGroup = false,
                deleteTitle = stringResource(R.string.delete_entry),
                deleteMessage = stringResource(R.string.confirm_delete_entry, entry.title),
                menuEnabled = !isSaving,
                onClick = { actions.onOpenEntry(entry) },
                onDelete = { actions.onDeleteEntry(entry) },
                onCopyUsername = copyUsernameAction(entry, actions),
                onCopyPassword = copyPasswordAction(entry, actions),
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
                is KeePassGroup -> "group-${item.uuid}"
                is KeePassEntry -> "entry-${item.uuid}"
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
                )
            }
        }
    }
}

/** Back (below the root only) and the title on the left; Rename and Lock on the right. */
@Composable
private fun VaultTopBar(
    title: String,
    canGoBack: Boolean,
    enabled: Boolean,
    canRename: Boolean,
    onBack: () -> Unit,
    onRename: () -> Unit,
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
            actions = previewActions,
        )
    }
}
