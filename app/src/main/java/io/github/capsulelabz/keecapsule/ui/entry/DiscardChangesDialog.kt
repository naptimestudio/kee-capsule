package io.github.capsulelabz.keecapsule.ui.entry

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.capsulelabz.keecapsule.R
import io.github.capsulelabz.keecapsule.ui.components.DialogActions
import io.github.capsulelabz.keecapsule.ui.components.DialogCard
import io.github.capsulelabz.keecapsule.ui.theme.KeeCapsuleTheme

/** Asks before throwing away an edit. Dismissing it any other way keeps editing. */
@Composable
internal fun DiscardChangesDialog(onDiscard: () -> Unit, onKeepEditing: () -> Unit) {
    DialogCard(title = stringResource(R.string.discard_changes), onDismiss = onKeepEditing) {
        Text(
            text = stringResource(R.string.discard_changes_message),
            style = MaterialTheme.typography.bodyLarge,
            color = KeeCapsuleTheme.colors.textPrimary
        )

        DialogActions(
            confirmLabel = stringResource(R.string.discard),
            cancelLabel = stringResource(R.string.keep_editing),
            confirmEnabled = true,
            isBusy = false,
            onConfirm = onDiscard,
            onCancel = onKeepEditing
        )
    }
}
