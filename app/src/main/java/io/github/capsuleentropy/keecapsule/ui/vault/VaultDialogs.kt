package io.github.capsuleentropy.keecapsule.ui.vault

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.ui.components.DialogActions
import io.github.capsuleentropy.keecapsule.ui.components.DialogCard
import io.github.capsuleentropy.keecapsule.ui.components.FlatTextField
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme

/** Renames the open group, or the database at the root. Starts with [currentName] filled in. */
@Composable
internal fun RenameDialog(title: String, currentName: String, onRename: (String) -> Unit, onCancel: () -> Unit) {
    // The old name starts selected, so typing replaces it.
    var name by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(currentName, selection = TextRange(0, currentName.length)))
    }
    val focusRequester = remember { FocusRequester() }

    DialogCard(title = title, onDismiss = onCancel) {
        // Inside the dialog's content, so the field exists by the time focus is asked for.
        LaunchedEffect(Unit) { focusRequester.requestFocus() }

        FlatTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = title,
            containerColor = KeeCapsuleTheme.colors.fieldBackground,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onRename(name.text) }),
            textFieldModifier = Modifier.focusRequester(focusRequester),
        )
        DialogActions(
            confirmLabel = stringResource(R.string.rename),
            confirmEnabled = true,
            isBusy = false,
            onConfirm = { onRename(name.text) },
            onCancel = onCancel,
        )
    }
}
