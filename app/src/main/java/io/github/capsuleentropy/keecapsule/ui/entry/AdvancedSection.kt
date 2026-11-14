package io.github.capsuleentropy.keecapsule.ui.entry

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.data.util.NameError
import io.github.capsuleentropy.keecapsule.ui.components.ActionIcon
import io.github.capsuleentropy.keecapsule.ui.components.CardGroup
import io.github.capsuleentropy.keecapsule.ui.components.FlatSwitch
import io.github.capsuleentropy.keecapsule.ui.components.PasswordVisibilityToggle
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme

/**
 * The collapsible Advanced section, shared by view and edit mode: a header row that expands and
 * collapses [content] when tapped anywhere. The header shows in the error colour when it is
 * collapsed over a field with an error ([hasError]), so a problem is not hidden.
 */
@Composable
internal fun AdvancedSection(
    expanded: Boolean,
    hasError: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, label = "advancedRotation")
    val expandedLabel = stringResource(R.string.expanded)
    val collapsedLabel = stringResource(R.string.collapsed)
    val colour = if (hasError && !expanded) KeeCapsuleTheme.colors.error else KeeCapsuleTheme.colors.textSecondary

    Column(Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onToggle)
                .semantics(mergeDescendants = true) {
                    stateDescription = if (expanded) expandedLabel else collapsedLabel
                    if (expanded) {
                        collapse {
                            onToggle()
                            true
                        }
                    } else {
                        expand {
                            onToggle()
                            true
                        }
                    }
                }
                .padding(start = 4.dp, top = 8.dp, bottom = 8.dp),
        ) {
            Text(
                text = stringResource(R.string.advanced),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = colour,
                modifier = Modifier.weight(1f),
            )
            Icon(
                painter = painterResource(R.drawable.ic_expand_more),
                contentDescription = null,
                tint = colour,
                modifier = Modifier
                    .size(24.dp)
                    .rotate(rotation),
            )
        }
        AnimatedVisibility(visible = expanded, enter = expandVertically(), exit = shrinkVertically()) {
            Column(Modifier.fillMaxWidth()) { content() }
        }
    }
}

/** Edit mode's Advanced section: every extra field as an editor, and Add field at the end. */
@Composable
internal fun AdvancedEditSection(
    draft: EntryDraft,
    errors: List<NameError?>,
    expanded: Boolean,
    onToggle: () -> Unit,
    onDraftChange: (EntryDraft) -> Unit,
    onAddField: () -> Unit,
) {
    // True from tapping Add field until the new field, always the last one, has taken the focus.
    var focusNewField by remember { mutableStateOf(false) }

    Spacer(Modifier.height(16.dp))
    AdvancedSection(expanded = expanded, hasError = errors.any { it != null }, onToggle = onToggle) {
        draft.customFields.forEachIndexed { index, field ->
            // Keyed by id, so a row's focus and reveal state stay with its field when one above is deleted.
            key(field.id) {
                CustomFieldEditor(
                    field = field,
                    error = errors.getOrNull(index),
                    justAdded = focusNewField && index == draft.customFields.lastIndex,
                    onFocused = { focusNewField = false },
                    onChange = { changed ->
                        onDraftChange(
                            draft.copy(
                                customFields = draft.customFields.map { if (it.id == changed.id) changed else it },
                            ),
                        )
                    },
                    onDelete = {
                        onDraftChange(draft.copy(customFields = draft.customFields.filter { it.id != field.id }))
                    },
                )
            }
        }
        TextButton(
            onClick = {
                onAddField()
                focusNewField = true
            },
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_add),
                contentDescription = null,
                tint = KeeCapsuleTheme.colors.brand,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.add_field),
                fontWeight = FontWeight.Bold,
                color = KeeCapsuleTheme.colors.brand,
            )
        }
    }
}

/**
 * One extra field on a card, like the Settings cards: its name with delete, its value, and a
 * Protected switch, split by hairlines. A field [justAdded] takes the focus, and its blank name is
 * not shown as an error until the user leaves it; [onFocused] says the focus has been taken.
 */
@Composable
private fun CustomFieldEditor(
    field: CustomFieldDraft,
    error: NameError?,
    justAdded: Boolean,
    onFocused: () -> Unit,
    onChange: (CustomFieldDraft) -> Unit,
    onDelete: () -> Unit,
) {
    val iconTint = KeeCapsuleTheme.colors.icon
    val colours = cardFieldColours()
    val nameFocus = remember { FocusRequester() }
    var revealed by rememberSaveable { mutableStateOf(false) }
    var nameFocused by remember { mutableStateOf(false) }
    var nameLeft by rememberSaveable { mutableStateOf(!justAdded) }
    val shownError = error.takeUnless { it == NameError.Blank && !nameLeft }

    if (justAdded) {
        LaunchedEffect(Unit) {
            nameFocus.requestFocus()
            onFocused()
        }
    }

    CardGroup(
        rows = listOf<@Composable () -> Unit>(
            {
                TextField(
                    value = field.name,
                    onValueChange = { onChange(field.copy(name = it)) },
                    label = { Text(stringResource(R.string.field_name)) },
                    trailingIcon = {
                        ActionIcon(
                            R.drawable.ic_delete,
                            stringResource(R.string.delete_field),
                            onDelete,
                            tint = iconTint,
                        )
                    },
                    supportingText = shownError?.let { { Text(stringResource(it.messageRes())) } },
                    isError = shownError != null,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next,
                    ),
                    singleLine = true,
                    colors = colours,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(nameFocus)
                        .onFocusChanged { state ->
                            if (nameFocused && !state.hasFocus) nameLeft = true
                            nameFocused = state.hasFocus
                        },
                )
            },
            {
                TextField(
                    value = field.value,
                    onValueChange = { onChange(field.copy(value = it)) },
                    label = { Text(stringResource(R.string.field_value)) },
                    trailingIcon = if (field.isProtected) {
                        {
                            PasswordVisibilityToggle(
                                visible = revealed,
                                tint = iconTint,
                                showLabel = R.string.show_value,
                                hideLabel = R.string.hide_value,
                            ) { revealed = !revealed }
                        }
                    } else {
                        null
                    },
                    visualTransformation = if (field.isProtected && !revealed) {
                        PasswordVisualTransformation()
                    } else {
                        VisualTransformation.None
                    },
                    // The password type keeps the keyboard from learning a protected value. An
                    // unprotected one is typed as it is, with no capital or autocorrect to change a code.
                    keyboardOptions = if (field.isProtected) {
                        KeyboardOptions(keyboardType = KeyboardType.Password)
                    } else {
                        KeyboardOptions(autoCorrectEnabled = false)
                    },
                    // Multi-line even when protected, for recovery codes.
                    singleLine = false,
                    colors = colours,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            {
                // The whole row is the switch, so a tap anywhere toggles it and TalkBack reads the label with it.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = field.isProtected,
                            role = Role.Switch,
                            onValueChange = { onChange(field.copy(isProtected = it)) },
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.field_protected),
                        style = MaterialTheme.typography.bodyLarge,
                        color = KeeCapsuleTheme.colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    FlatSwitch(checked = field.isProtected, onCheckedChange = null)
                }
            },
        ),
        modifier = Modifier.padding(top = 12.dp),
        // White, to stand out from the screen's light grey, like the fields above.
        containerColor = KeeCapsuleTheme.colors.fieldBackground,
    )
}

/**
 * Colours for a text field that is a row of a card: no fill or underline of its own, as the card
 * gives both. The label is grey like view mode's, and red over a name error.
 */
@Composable
private fun cardFieldColours(): TextFieldColors {
    val colors = KeeCapsuleTheme.colors
    return TextFieldDefaults.colors(
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        errorTextColor = colors.textPrimary,
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent,
        errorContainerColor = Color.Transparent,
        cursorColor = colors.cursor,
        errorCursorColor = colors.cursor,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        errorIndicatorColor = Color.Transparent,
        focusedLabelColor = colors.textSecondary,
        unfocusedLabelColor = colors.textSecondary,
        errorLabelColor = colors.error,
        errorSupportingTextColor = colors.error,
    )
}

private fun NameError.messageRes(): Int = when (this) {
    NameError.Blank -> R.string.field_name_blank
    NameError.Duplicate -> R.string.field_name_duplicate
    NameError.Standard -> R.string.field_name_standard
    NameError.OneTimeCode -> R.string.field_name_one_time_code
}

@Preview(showBackground = true, widthDp = 380, name = "Collapsed with an error, then expanded")
@Composable
private fun AdvancedSectionPreview() {
    KeeCapsuleTheme {
        Column(Modifier.padding(16.dp)) {
            AdvancedSection(expanded = false, hasError = true, onToggle = {}) {}
            AdvancedEditSection(
                draft = EntryDraft(
                    customFields = listOf(
                        CustomFieldDraft(1, "PIN", "1234", isProtected = true),
                        CustomFieldDraft(2, "Password", "x", isProtected = false),
                    ),
                ),
                errors = listOf(null, NameError.Standard),
                expanded = true,
                onToggle = {},
                onDraftChange = {},
                onAddField = {},
            )
        }
    }
}
