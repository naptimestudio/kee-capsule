package io.github.capsulelabz.keecapsule.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import io.github.capsulelabz.keecapsule.ui.theme.KeeCapsuleTheme

/**
 * A dialog shown from inside a screen: the same rounded card as the Home dialogs, in its own
 * secure window, with [title] above [content]. [onDismiss] is called for Back and for a tap
 * outside the card.
 */
@Composable
internal fun DialogCard(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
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
            DialogTitle(title)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 320)
@Composable
private fun DialogCardPreview() {
    KeeCapsuleTheme {
        DialogCard(title = "Delete Entry", onDismiss = {}) {
            Text(
                text = "Delete 'Proton'? This cannot be undone.",
                style = MaterialTheme.typography.bodyLarge,
                color = KeeCapsuleTheme.colors.textPrimary
            )
            DialogActions(
                confirmLabel = "Delete",
                confirmEnabled = true,
                isBusy = false,
                onConfirm = {},
                onCancel = {}
            )
        }
    }
}
