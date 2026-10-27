package io.github.capsuleentropy.keecapsule.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme

/**
 * The bottom of a dialog: a loading line, shown while [isBusy], above the cancelling and the
 * confirming button. Both buttons are disabled while busy. [cancelLabel] is "Cancel" unless
 * another is given.
 */
@Composable
internal fun DialogActions(
    confirmLabel: String,
    confirmEnabled: Boolean,
    isBusy: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    cancelLabel: String = stringResource(R.string.cancel),
) {
    LoadingBar(visible = isBusy, modifier = Modifier.padding(vertical = 10.dp))

    // The buttons share the width, so a longer label needs the room Material's padding takes.
    val buttonPadding = PaddingValues(horizontal = 8.dp)

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(
            onClick = onCancel,
            enabled = !isBusy,
            shape = RoundedCornerShape(12.dp),
            contentPadding = buttonPadding,
            modifier = Modifier
                .weight(1f)
                .height(52.dp),
        ) {
            Text(text = cancelLabel, fontSize = 16.sp)
        }
        Button(
            onClick = onConfirm,
            enabled = confirmEnabled && !isBusy,
            shape = RoundedCornerShape(12.dp),
            contentPadding = buttonPadding,
            modifier = Modifier
                .weight(1f)
                .height(52.dp),
        ) {
            Text(text = confirmLabel, fontSize = 16.sp)
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF3F6F9, widthDp = 360, name = "Ready, then busy")
@Composable
private fun DialogActionsPreview() {
    KeeCapsuleTheme {
        Column(Modifier.padding(16.dp)) {
            DialogActions(confirmLabel = "Unlock", confirmEnabled = true, isBusy = false, onConfirm = {}, onCancel = {})
            DialogActions(confirmLabel = "Unlock", confirmEnabled = true, isBusy = true, onConfirm = {}, onCancel = {})
        }
    }
}
