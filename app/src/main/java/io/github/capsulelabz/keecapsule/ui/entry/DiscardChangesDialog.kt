package io.github.capsulelabz.keecapsule.ui.entry

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import io.github.capsulelabz.keecapsule.R
import io.github.capsulelabz.keecapsule.ui.components.DialogActions
import io.github.capsulelabz.keecapsule.ui.theme.KeeCapsuleTheme

/**
 * Asks before throwing away an edit, on the same rounded card as the Home dialogs. Dismissing
 * it any other way keeps editing.
 */
@Composable
internal fun DiscardChangesDialog(onDiscard: () -> Unit, onKeepEditing: () -> Unit) {
    Dialog(
        onDismissRequest = onKeepEditing,
        properties = DialogProperties(
            // Dialogs have their own window, so the screenshot block is set on this one too.
            securePolicy = SecureFlagPolicy.SecureOn,
            // Full width with the Home dialogs' margin, rather than the platform's narrow card.
            usePlatformDefaultWidth = false
        )
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
                .background(KeeCapsuleTheme.colors.sheetBackground, RoundedCornerShape(24.dp))
                .padding(24.dp)
        ) {
            Text(
                text = stringResource(R.string.discard_changes),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = KeeCapsuleTheme.colors.textSecondary
            )
            Spacer(Modifier.height(8.dp))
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
}
