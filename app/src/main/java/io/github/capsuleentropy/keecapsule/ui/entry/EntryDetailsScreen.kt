package io.github.capsuleentropy.keecapsule.ui.entry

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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.data.model.CustomField
import io.github.capsuleentropy.keecapsule.data.model.KeePassEntry
import io.github.capsuleentropy.keecapsule.data.model.ProtectedValue
import io.github.capsuleentropy.keecapsule.data.util.IconChoice
import io.github.capsuleentropy.keecapsule.data.util.NameError
import io.github.capsuleentropy.keecapsule.data.util.bytesOrNull
import io.github.capsuleentropy.keecapsule.ui.components.LoadingBar
import io.github.capsuleentropy.keecapsule.ui.components.OverflowMenu
import io.github.capsuleentropy.keecapsule.ui.components.OverflowMenuItem
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme
import java.util.UUID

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
    fun onSetUpOtp()
    fun onEditOtp()
    fun onRemoveOtp()
    fun onToggleAdvanced()
    fun onAddField()
    fun availableIcons(): Map<UUID, ByteArray>
    fun onChooseIcon(choice: IconChoice)
    fun onPickIconFromGallery()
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
    modifier: Modifier = Modifier,
    advancedExpanded: Boolean = false,
    fieldErrors: List<NameError?> = emptyList(),
) {
    // The icons stored in the database only change on save, so reading them once per edit is enough.
    val availableIcons = remember(isEditing) { if (isEditing) actions.availableIcons() else emptyMap() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(KeeCapsuleTheme.colors.primaryBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        if (isEditing) {
            EditTopBar(
                title = stringResource(if (entry == null) R.string.new_entry else R.string.edit_entry),
                saveEnabled = canSave && !isSaving,
                onCancel = actions::onCancelEdit,
                onSave = actions::onSave,
            )
        } else {
            ViewTopBar(
                onBack = actions::onBack,
                onEdit = actions::onEdit,
                onDelete = actions::onDelete,
            )
        }

        LoadingBar(visible = isSaving)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 24.dp),
        ) {
            if (isEditing) {
                EntryEditContent(
                    draft = draft,
                    isNew = entry == null,
                    fieldErrors = fieldErrors,
                    advancedExpanded = advancedExpanded,
                    onToggleAdvanced = actions::onToggleAdvanced,
                    onDraftChange = actions::onDraftChange,
                    onAddField = actions::onAddField,
                    onGeneratePassword = actions::onGeneratePassword,
                    onSetUpOtp = actions::onSetUpOtp,
                    onEditOtp = actions::onEditOtp,
                    onRemoveOtp = actions::onRemoveOtp,
                    iconBytes = draft.icon.bytesOrNull(entry?.customIcon, availableIcons),
                    availableIcons = availableIcons,
                    onChooseIcon = actions::onChooseIcon,
                    onPickIconFromGallery = actions::onPickIconFromGallery,
                )
            } else if (entry != null) {
                EntryViewContent(
                    entry = entry,
                    advancedExpanded = advancedExpanded,
                    onToggleAdvanced = actions::onToggleAdvanced,
                    onCopy = actions::onCopy,
                    onOpenUrl = actions::onOpenUrl,
                )
            }
        }
    }
}

@Composable
private fun ViewTopBar(onBack: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 4.dp),
    ) {
        IconButton(onClick = onBack, colors = greyIconButtonColors()) {
            Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.back))
        }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onEdit, colors = greyIconButtonColors()) {
            Icon(painterResource(R.drawable.ic_edit), contentDescription = stringResource(R.string.edit))
        }
        OverflowMenu(
            items = listOf(
                OverflowMenuItem(R.string.delete, R.drawable.ic_delete, destructive = true, onClick = onDelete),
            ),
        )
    }
}

@Composable
private fun EditTopBar(title: String, saveEnabled: Boolean, onCancel: () -> Unit, onSave: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 4.dp),
    ) {
        IconButton(
            onClick = onCancel,
            colors = greyIconButtonColors(),
            modifier = Modifier.align(Alignment.CenterStart),
        ) {
            Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.cancel))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = KeeCapsuleTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.Center),
        )
        TextButton(
            onClick = onSave,
            enabled = saveEnabled,
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            Text(
                text = stringResource(R.string.save),
                fontWeight = FontWeight.Bold,
                color = if (saveEnabled) KeeCapsuleTheme.colors.brand else KeeCapsuleTheme.colors.textSecondary,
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
    override fun onSetUpOtp() {}
    override fun onEditOtp() {}
    override fun onRemoveOtp() {}
    override fun onToggleAdvanced() {}
    override fun onAddField() {}
    override fun availableIcons(): Map<UUID, ByteArray> = emptyMap()
    override fun onChooseIcon(choice: IconChoice) {}
    override fun onPickIconFromGallery() {}
}

private val previewEntry = KeePassEntry(
    uuid = "preview",
    title = "Proton",
    username = "work.steve@gmail.com",
    password = ProtectedValue.fromText("Cz&nW!HBqVw#"),
    url = "https://adobe.com",
    notes = "Recovery codes are in the safe.\nTeam account, shared with design.",
    otp = ProtectedValue.fromText(
        "otpauth://totp/Proton:work.steve%40gmail.com?secret=JBSWY3DPEHPK3PXP&period=30&digits=6&issuer=Proton",
    ),
    customFields = listOf(
        CustomField("Security answer", ProtectedValue.fromText("Blue heron")),
        CustomField("Account number", ProtectedValue.fromText("00123456", protected = false)),
    ),
)

@Composable
private fun greyIconButtonColors() = IconButtonDefaults.iconButtonColors(contentColor = KeeCapsuleTheme.colors.icon)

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
            actions = previewActions,
            advancedExpanded = true,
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
            actions = previewActions,
            advancedExpanded = true,
            fieldErrors = listOf(null, null),
        )
    }
}
