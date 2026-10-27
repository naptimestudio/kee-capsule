package io.github.capsuleentropy.keecapsule.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme

/**
 * The card every dialog is drawn on: rounded, in its own secure window, with [title] above
 * [content]. The card scrolls when [content] is taller than the screen. [onDismiss] is called for
 * Back and for a tap outside the card; with [dismissible] false both are ignored, e.g. while work
 * is in progress.
 */
@Composable
internal fun DialogCard(
    title: String,
    onDismiss: () -> Unit,
    dismissible: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = dismissible,
            dismissOnClickOutside = dismissible,
            // Dialogs have their own window, so the screenshot block is set on this one too.
            securePolicy = SecureFlagPolicy.SecureOn,
            // Full width with a side margin, rather than the platform's narrow card.
            usePlatformDefaultWidth = false,
        ),
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
                .background(KeeCapsuleTheme.colors.sheetBackground, RoundedCornerShape(24.dp))
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = KeeCapsuleTheme.colors.textSecondary,
            )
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
                color = KeeCapsuleTheme.colors.textPrimary,
            )
            DialogActions(
                confirmLabel = "Delete",
                confirmEnabled = true,
                isBusy = false,
                onConfirm = {},
                onCancel = {},
            )
        }
    }
}
