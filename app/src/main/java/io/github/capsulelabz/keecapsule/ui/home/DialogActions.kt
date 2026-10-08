package io.github.capsulelabz.keecapsule.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.capsulelabz.keecapsule.R
import io.github.capsulelabz.keecapsule.ui.theme.KeeCapsuleTheme

/**
 * The bottom of a Home dialog: a progress line, shown while [isBusy], above Cancel and the
 * confirming button. Both buttons are disabled while busy.
 */
@Composable
internal fun DialogActions(
    confirmLabel: String,
    confirmEnabled: Boolean,
    isBusy: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    // The line's room is always kept, so the buttons don't jump when the work starts.
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
            .height(4.dp)
    ) {
        if (isBusy) LinearProgressIndicator(Modifier.fillMaxWidth())
    }

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(
            onClick = onCancel,
            enabled = !isBusy,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
        ) {
            Text(text = stringResource(R.string.cancel), fontSize = 16.sp)
        }
        Button(
            onClick = onConfirm,
            enabled = confirmEnabled && !isBusy,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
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
