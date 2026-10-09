package io.github.capsulelabz.keecapsule.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.capsulelabz.keecapsule.R
import io.github.capsulelabz.keecapsule.ui.components.DialogActions
import io.github.capsulelabz.keecapsule.ui.theme.KeeCapsuleTheme

/**
 * The content of the unlock dialog: the master password field with its label above and the
 * Cancel and Unlock buttons below. While [isUnlocking] everything is disabled and a progress
 * line shows under the field.
 *
 * @param onUnlock Called with the typed password as UTF-8 bytes, never empty. The field is wiped
 *  before this is called; wiping the bytes is the receiver's job.
 */
@Composable
internal fun UnlockDialogContent(
    isUnlocking: Boolean,
    onUnlock: (passwordBytes: ByteArray) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val password = rememberSecurePasswordState()
    val submit = {
        if (password.hasText && !isUnlocking) onUnlock(password.takeBytes())
    }

    // Open the keyboard straight away: typing the password is the only thing to do here.
    LaunchedEffect(Unit) { password.focus() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp)
    ) {
        Text(
            text = stringResource(R.string.master_password),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )

        SecurePasswordField(
            state = password,
            placeholder = stringResource(R.string.password),
            enabled = !isUnlocking,
            onImeAction = submit
        )

        DialogActions(
            confirmLabel = stringResource(R.string.unlock),
            confirmEnabled = password.hasText,
            isBusy = isUnlocking,
            onConfirm = submit,
            onCancel = onCancel
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF3F6F9, widthDp = 360, name = "Empty, then unlocking")
@Composable
private fun UnlockDialogContentPreview() {
    KeeCapsuleTheme {
        Column {
            UnlockDialogContent(isUnlocking = false, onUnlock = {}, onCancel = {})
            Spacer(Modifier.height(8.dp))
            UnlockDialogContent(isUnlocking = true, onUnlock = {}, onCancel = {})
        }
    }
}
