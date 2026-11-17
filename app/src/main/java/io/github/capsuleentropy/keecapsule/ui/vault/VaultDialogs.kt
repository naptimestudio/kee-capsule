package io.github.capsuleentropy.keecapsule.ui.vault

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.data.util.MoveTarget
import io.github.capsuleentropy.keecapsule.ui.components.DialogActions
import io.github.capsuleentropy.keecapsule.ui.components.DialogCard
import io.github.capsuleentropy.keecapsule.ui.components.FlatTextField
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme

// Deeper groups are indented no further, so their names keep room.
private const val MAX_INDENT_DEPTH = 6

// The tallest the list of groups grows, about seven rows and a half, the half showing there is
// more. Past that it scrolls, so the title and Cancel stay in sight.
private val MaxTargetListHeight = 360.dp

/**
 * Asks which group [itemName] should move to. [targets] are listed in tree order, each indented by
 * its depth, and a long list scrolls between the title and Cancel. With none, the dialog says
 * there is nowhere to go.
 */
@Composable
internal fun MoveDialog(
    itemName: String,
    targets: List<MoveTarget>,
    onPick: (MoveTarget) -> Unit,
    onCancel: () -> Unit,
) {
    DialogCard(title = stringResource(R.string.move_to_title, itemName), onDismiss = onCancel) {
        if (targets.isEmpty()) {
            Text(
                text = stringResource(R.string.move_no_target),
                style = MaterialTheme.typography.bodyLarge,
                color = KeeCapsuleTheme.colors.textSecondary,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        }
        LazyColumn(Modifier.heightIn(max = MaxTargetListHeight)) {
            items(targets, key = { it.uuid }) { target ->
                val indent = (12 * minOf(target.depth, MAX_INDENT_DEPTH)).dp
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onPick(target) }
                        .padding(start = indent, top = 12.dp, bottom = 12.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_folder),
                        contentDescription = null,
                        tint = KeeCapsuleTheme.colors.icon,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                    Text(
                        text = target.name,
                        style = MaterialTheme.typography.bodyLarge,
                        color = KeeCapsuleTheme.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        TextButton(onClick = onCancel, modifier = Modifier.align(Alignment.End)) {
            Text(text = stringResource(R.string.cancel))
        }
    }
}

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
