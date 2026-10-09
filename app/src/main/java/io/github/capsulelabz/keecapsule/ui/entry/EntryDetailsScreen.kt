package io.github.capsulelabz.keecapsule.ui.entry

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.capsulelabz.keecapsule.R
import io.github.capsulelabz.keecapsule.data.model.KeePassEntry
import io.github.capsulelabz.keecapsule.ui.theme.AccentCyan
import io.github.capsulelabz.keecapsule.ui.theme.KeeCapsuleTheme

/** What the entry screen asks its host to do. */
interface EntryDetailsActions {
    fun onBack()
    fun onEdit()
    fun onDelete()
    fun onCancelEdit()
    fun onSave()
    fun onDraftChange(draft: EntryDraft)
    fun onCopy(label: String, value: String, sensitive: Boolean)
    fun onOpenUrl(url: String)
    fun onGeneratePassword()
}

/**
 * The entry screen. It shows the entry read-only ([EntryViewContent]), with copy buttons on
 * each field, until the pencil switches it to editing ([EntryEditContent]). A new entry
 * ([entry] null) is always in edit mode.
 */
@Composable
fun EntryDetailsScreen(
    entry: KeePassEntry?,
    isEditing: Boolean,
    draft: EntryDraft,
    canSave: Boolean,
    isSaving: Boolean,
    actions: EntryDetailsActions,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        if (isEditing) {
            EditTopBar(
                title = stringResource(if (entry == null) R.string.new_entry else R.string.edit_entry),
                saveEnabled = canSave && !isSaving,
                onCancel = actions::onCancelEdit,
                onSave = actions::onSave
            )
        } else {
            ViewTopBar(
                enabled = !isSaving,
                onBack = actions::onBack,
                onEdit = actions::onEdit,
                onDelete = actions::onDelete
            )
        }

        // Keeps its height either way, so the content does not jump when a save starts.
        Box(Modifier.height(4.dp).fillMaxWidth()) {
            if (isSaving) LinearProgressIndicator(Modifier.fillMaxWidth(), color = AccentCyan)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 24.dp)
        ) {
            if (isEditing) {
                EntryEditContent(
                    draft = draft,
                    isNew = entry == null,
                    onDraftChange = actions::onDraftChange,
                    onGeneratePassword = actions::onGeneratePassword
                )
            } else if (entry != null) {
                EntryViewContent(entry = entry, onCopy = actions::onCopy, onOpenUrl = actions::onOpenUrl)
            }
        }
    }
}

/** View mode: back on the left; edit and a menu holding Delete on the right. */
@Composable
private fun ViewTopBar(enabled: Boolean, onBack: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 4.dp)
    ) {
        IconButton(onClick = onBack, enabled = enabled, colors = greyIconButtonColors()) {
            Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.back))
        }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onEdit, enabled = enabled, colors = greyIconButtonColors()) {
            Icon(painterResource(R.drawable.ic_edit), contentDescription = stringResource(R.string.edit))
        }
        Box {
            IconButton(onClick = { menuOpen = true }, enabled = enabled, colors = greyIconButtonColors()) {
                Icon(painterResource(R.drawable.ic_more_vert), contentDescription = stringResource(R.string.more_options))
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) },
                    leadingIcon = {
                        Icon(
                            painterResource(R.drawable.ic_delete),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    }
                )
            }
        }
    }
}

/** Edit mode: cancel on the left, the title centred, Save on the right. */
@Composable
private fun EditTopBar(title: String, saveEnabled: Boolean, onCancel: () -> Unit, onSave: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 4.dp)
    ) {
        IconButton(
            onClick = onCancel,
            colors = blueIconButtonColors(),
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.cancel))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.Center)
        )
        TextButton(
            onClick = onSave,
            enabled = saveEnabled,
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Text(
                text = stringResource(R.string.save),
                fontWeight = FontWeight.Bold,
                color = if (saveEnabled) AccentCyan else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private val previewActions = object : EntryDetailsActions {
    override fun onBack() {}
    override fun onEdit() {}
    override fun onDelete() {}
    override fun onCancelEdit() {}
    override fun onSave() {}
    override fun onDraftChange(draft: EntryDraft) {}
    override fun onCopy(label: String, value: String, sensitive: Boolean) {}
    override fun onOpenUrl(url: String) {}
    override fun onGeneratePassword() {}
}

private val previewEntry = KeePassEntry(
    uuid = "preview",
    title = "Proton",
    username = "work.steve@gmail.com",
    password = "Cz&nW!HBqVw#",
    url = "https://adobe.com",
    notes = "Recovery codes are in the safe.\nTeam account, shared with design."
)

/** Blue icons for the top bar, keeping the faded look while disabled. */
@Composable
private fun blueIconButtonColors() =
    IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.primary)

/** Grey icons for the view top bar, like the Home screen's row icons. */
@Composable
private fun greyIconButtonColors() =
    IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)

@Preview(showBackground = true, widthDp = 380, heightDp = 720, name = "View")
@Composable
private fun EntryDetailsViewPreview() {
    KeeCapsuleTheme {
        EntryDetailsScreen(
            entry = previewEntry,
            isEditing = false,
            draft = EntryDraft(),
            canSave = false,
            isSaving = false,
            actions = previewActions
        )
    }
}

@Preview(showBackground = true, widthDp = 380, heightDp = 720, name = "Edit")
@Composable
private fun EntryDetailsEditPreview() {
    KeeCapsuleTheme {
        EntryDetailsScreen(
            entry = previewEntry,
            isEditing = true,
            draft = EntryDraft.from(previewEntry),
            canSave = false,
            isSaving = false,
            actions = previewActions
        )
    }
}
