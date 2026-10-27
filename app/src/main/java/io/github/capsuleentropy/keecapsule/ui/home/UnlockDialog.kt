package io.github.capsuleentropy.keecapsule.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.ui.components.DialogActions
import io.github.capsuleentropy.keecapsule.ui.components.DialogCard
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme

/**
 * The unlock dialog: the master password field with the Cancel and Unlock buttons below. While
 * [isUnlocking] everything is disabled, a progress line shows under the field and the dialog
 * cannot be dismissed.
 *
 * @param onUnlock Called with the typed password as UTF-8 bytes, never empty. The field is wiped
 *  before this is called; wiping the bytes is the receiver's job.
 */
@Composable
internal fun UnlockDialog(isUnlocking: Boolean, onUnlock: (passwordBytes: ByteArray) -> Unit, onCancel: () -> Unit) {
    val password = rememberSecurePasswordState()
    val submit = {
        if (password.hasText && !isUnlocking) onUnlock(password.takeBytes())
    }

    DialogCard(
        title = stringResource(R.string.master_password),
        onDismiss = onCancel,
        dismissible = !isUnlocking,
    ) {
        // Inside the dialog's content, so the field exists by the time focus is asked for.
        // Opens the keyboard straight away: typing the password is the only thing to do here.
        LaunchedEffect(Unit) { password.focus() }

        SecurePasswordField(
            state = password,
            placeholder = stringResource(R.string.password),
            enabled = !isUnlocking,
            onImeAction = submit,
        )

        DialogActions(
            confirmLabel = stringResource(R.string.unlock),
            confirmEnabled = password.hasText,
            isBusy = isUnlocking,
            onConfirm = submit,
            onCancel = onCancel,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF3F6F9, widthDp = 360, heightDp = 320)
@Composable
private fun UnlockDialogPreview() {
    KeeCapsuleTheme {
        UnlockDialog(isUnlocking = false, onUnlock = {}, onCancel = {})
    }
}
