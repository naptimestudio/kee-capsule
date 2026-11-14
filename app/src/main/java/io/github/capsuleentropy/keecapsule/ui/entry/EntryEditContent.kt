package io.github.capsuleentropy.keecapsule.ui.entry

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.data.util.NameError
import io.github.capsuleentropy.keecapsule.data.util.OtpEdit
import io.github.capsuleentropy.keecapsule.ui.components.ActionIcon
import io.github.capsuleentropy.keecapsule.ui.components.CardGroup
import io.github.capsuleentropy.keecapsule.ui.components.FlatTextField
import io.github.capsuleentropy.keecapsule.ui.components.PasswordVisibilityToggle
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme

/**
 * Edit mode: every field as a labelled flat input, white on the screen's light grey like the
 * cards elsewhere. The password one opens the generator.
 */
@Composable
internal fun EntryEditContent(
    draft: EntryDraft,
    isNew: Boolean,
    fieldErrors: List<NameError?>,
    advancedExpanded: Boolean,
    onToggleAdvanced: () -> Unit,
    onDraftChange: (EntryDraft) -> Unit,
    onAddField: () -> Unit,
    onGeneratePassword: () -> Unit,
    onSetUpOtp: () -> Unit,
    onEditOtp: () -> Unit,
    onRemoveOtp: () -> Unit,
) {
    var passwordRevealed by rememberSaveable { mutableStateOf(false) }
    val titleFocus = remember { FocusRequester() }
    // White, to stand out from the screen's light grey.
    val fieldColour = KeeCapsuleTheme.colors.fieldBackground
    // Grey like the Home screen's row icons.
    val iconTint = KeeCapsuleTheme.colors.icon

    // A new entry starts with its title, so the keyboard opens there straight away.
    if (isNew) LaunchedEffect(Unit) { titleFocus.requestFocus() }

    LabeledField(stringResource(R.string.title)) {
        FlatTextField(
            value = draft.title,
            onValueChange = { onDraftChange(draft.copy(title = it)) },
            placeholder = stringResource(R.string.title),
            containerColor = fieldColour,
            textFieldModifier = Modifier.focusRequester(titleFocus),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next,
            ),
        )
    }

    LabeledField(stringResource(R.string.username)) {
        FlatTextField(
            value = draft.username,
            onValueChange = { onDraftChange(draft.copy(username = it)) },
            placeholder = stringResource(R.string.username),
            containerColor = fieldColour,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        )
    }

    LabeledField(stringResource(R.string.password)) {
        FlatTextField(
            value = draft.password,
            onValueChange = { onDraftChange(draft.copy(password = it)) },
            placeholder = stringResource(R.string.password),
            containerColor = fieldColour,
            visualTransformation = if (passwordRevealed) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
            trailingContent = {
                Row {
                    PasswordVisibilityToggle(passwordRevealed, tint = iconTint) { passwordRevealed = !passwordRevealed }
                    ActionIcon(
                        R.drawable.ic_edit,
                        stringResource(R.string.edit_password),
                        onGeneratePassword,
                        tint = iconTint,
                    )
                }
            },
        )
    }

    LabeledField(stringResource(R.string.one_time_code)) {
        OneTimeCodeEdit(
            otp = draft.otp,
            onSetUp = onSetUpOtp,
            onEdit = onEditOtp,
            onRemove = onRemoveOtp,
        )
    }

    LabeledField(stringResource(R.string.website)) {
        FlatTextField(
            value = draft.url,
            onValueChange = { onDraftChange(draft.copy(url = it)) },
            placeholder = "https://",
            containerColor = fieldColour,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
        )
    }

    LabeledField(stringResource(R.string.notes)) {
        FlatTextField(
            value = draft.notes,
            onValueChange = { onDraftChange(draft.copy(notes = it)) },
            placeholder = stringResource(R.string.notes),
            containerColor = fieldColour,
            singleLine = false,
            minLines = 4,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
    }

    AdvancedEditSection(
        draft = draft,
        errors = fieldErrors,
        expanded = advancedExpanded,
        onToggle = onToggleAdvanced,
        onDraftChange = onDraftChange,
        onAddField = onAddField,
    )
}

/**
 * Edit mode's one-time code, straight after Password: a Set up button when there is none,
 * otherwise the live code with Edit and Remove. An unreadable code can be removed or replaced.
 */
@Composable
private fun OneTimeCodeEdit(otp: OtpEdit, onSetUp: () -> Unit, onEdit: () -> Unit, onRemove: () -> Unit) {
    val iconTint = KeeCapsuleTheme.colors.icon
    // Parsed again only when the code changes, not on every keystroke in the other fields.
    val settings = remember(otp) { otp.settingsOrNull() }
    if (otp.isPresent()) {
        CardGroup(
            rows = listOf {
                // Labelled above the card, like the other fields.
                OneTimeCodeRow(settings, labelled = false) {
                    ActionIcon(R.drawable.ic_edit, stringResource(R.string.edit_one_time_code), onEdit, tint = iconTint)
                    ActionIcon(
                        R.drawable.ic_delete,
                        stringResource(R.string.remove_one_time_code),
                        onRemove,
                        tint = iconTint,
                    )
                }
            },
            containerColor = KeeCapsuleTheme.colors.fieldBackground,
        )
    } else {
        TextButton(onClick = onSetUp) {
            Icon(
                painter = painterResource(R.drawable.ic_add),
                contentDescription = null,
                tint = KeeCapsuleTheme.colors.brand,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.set_up_one_time_code),
                fontWeight = FontWeight.Bold,
                color = KeeCapsuleTheme.colors.brand,
            )
        }
    }
}

/** A small label above an input. Used only here, so it stays private to this file. */
@Composable
private fun LabeledField(label: String, field: @Composable () -> Unit) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = KeeCapsuleTheme.colors.textSecondary,
        modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 6.dp),
    )
    field()
}
