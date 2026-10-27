package io.github.capsuleentropy.keecapsule.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme

/**
 * Asks a yes-or-no question. Dismissing it any other way counts as Cancel. [cancelLabel] is
 * "Cancel" unless another is given.
 */
@Composable
internal fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    cancelLabel: String = stringResource(R.string.cancel),
) {
    DialogCard(title = title, onDismiss = onCancel) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = KeeCapsuleTheme.colors.textPrimary,
        )
        DialogActions(
            confirmLabel = confirmLabel,
            confirmEnabled = true,
            isBusy = false,
            onConfirm = onConfirm,
            onCancel = onCancel,
            cancelLabel = cancelLabel,
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 320)
@Composable
private fun ConfirmDialogPreview() {
    KeeCapsuleTheme {
        ConfirmDialog(
            title = "Delete Entry",
            message = "Delete 'Proton'? This cannot be undone.",
            confirmLabel = "Delete",
            onConfirm = {},
            onCancel = {},
        )
    }
}
