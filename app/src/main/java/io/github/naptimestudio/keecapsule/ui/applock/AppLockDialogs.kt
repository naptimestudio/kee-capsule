package io.github.naptimestudio.keecapsule.ui.applock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.naptimestudio.keecapsule.R
import io.github.naptimestudio.keecapsule.ui.components.DialogActions
import io.github.naptimestudio.keecapsule.ui.components.DialogCard
import io.github.naptimestudio.keecapsule.ui.theme.KeeCapsuleTheme

internal sealed interface PinStep {
    class CurrentPin(val turningOff: Boolean) : PinStep

    data object NewPin : PinStep
}

@Composable
internal fun PinDialogs(
    step: PinStep?,
    shufflePinPad: Boolean,
    checkPin: (pin: CharArray, onResult: (PinCheck) -> Unit) -> Unit,
    savePin: (pin: CharArray, onDone: () -> Unit) -> Unit,
    onCurrentPinCorrect: (turningOff: Boolean) -> Unit,
    onPinSaved: () -> Unit,
    onDismiss: () -> Unit,
) {
    when (step) {
        is PinStep.CurrentPin -> CurrentPinDialog(
            shufflePinPad = shufflePinPad,
            checkPin = checkPin,
            onCorrect = { onCurrentPinCorrect(step.turningOff) },
            onCancel = onDismiss,
        )

        PinStep.NewPin -> ChoosePinDialog(
            shufflePinPad = shufflePinPad,
            savePin = savePin,
            onSaved = onPinSaved,
            onCancel = onDismiss,
        )

        null -> Unit
    }
}

@Composable
private fun CurrentPinDialog(
    shufflePinPad: Boolean,
    checkPin: (CharArray, (PinCheck) -> Unit) -> Unit,
    onCorrect: () -> Unit,
    onCancel: () -> Unit,
) {
    val entry = remember { PinEntryState() }
    var checking by remember { mutableStateOf(false) }
    var wrong by remember { mutableStateOf(false) }
    val wait = rememberPinWait()
    DisposableEffect(Unit) { onDispose { entry.clear() } }

    DialogCard(title = stringResource(R.string.app_lock_current_pin), onDismiss = onCancel, dismissible = !checking) {
        PinEntry(
            state = entry,
            shuffle = shufflePinPad,
            enabled = !checking && !wait.isWaiting,
            modifier = Modifier.fillMaxWidth(),
        )
        PinMessage(
            when {
                wait.isWaiting -> stringResource(R.string.app_lock_wait, wait.leftText)
                wrong -> stringResource(R.string.app_lock_wrong_pin)
                else -> ""
            },
        )
        DialogActions(
            confirmLabel = stringResource(R.string.next),
            confirmEnabled = entry.isComplete && !wait.isWaiting,
            isBusy = checking,
            onConfirm = {
                wrong = false
                checking = true
                checkPin(entry.take()) { result ->
                    checking = false
                    when (result) {
                        PinCheck.Correct -> onCorrect()

                        is PinCheck.Wrong -> {
                            entry.clear()
                            wrong = true
                            wait.start(result.waitMs)
                        }

                        is PinCheck.Waiting -> {
                            entry.clear()
                            wait.start(result.waitMs)
                        }
                    }
                }
            },
            onCancel = onCancel,
        )
    }
}

@Composable
private fun ChoosePinDialog(
    shufflePinPad: Boolean,
    savePin: (CharArray, () -> Unit) -> Unit,
    onSaved: () -> Unit,
    onCancel: () -> Unit,
) {
    val entry = remember { PinEntryState() }
    var first by remember { mutableStateOf<CharArray?>(null) }
    var mismatch by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        onDispose {
            entry.clear()
            first?.fill('\u0000')
        }
    }

    val confirming = first != null
    DialogCard(
        title = stringResource(if (confirming) R.string.app_lock_confirm_pin else R.string.app_lock_choose_pin),
        onDismiss = onCancel,
        dismissible = !saving,
    ) {
        PinEntry(state = entry, shuffle = shufflePinPad, enabled = !saving, modifier = Modifier.fillMaxWidth())
        PinMessage(
            when {
                mismatch -> stringResource(R.string.app_lock_pin_mismatch)
                !confirming -> stringResource(R.string.app_lock_pin_length)
                else -> ""
            },
        )
        DialogActions(
            confirmLabel = stringResource(if (confirming) R.string.save else R.string.next),
            confirmEnabled = entry.isComplete,
            isBusy = saving,
            onConfirm = {
                val typed = entry.take()
                val firstPin = first
                if (firstPin == null) {
                    entry.clear()
                    mismatch = false
                    first = typed
                } else if (firstPin.contentEquals(typed)) {
                    typed.fill('\u0000')
                    first = null
                    saving = true
                    savePin(firstPin, onSaved)
                } else {
                    entry.clear()
                    typed.fill('\u0000')
                    firstPin.fill('\u0000')
                    first = null
                    mismatch = true
                }
            },
            onCancel = onCancel,
        )
    }
}

@Composable
private fun PinMessage(text: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Spacer(Modifier.height(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = KeeCapsuleTheme.colors.error,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun ChoosePinDialogPreview() {
    KeeCapsuleTheme {
        ChoosePinDialog(shufflePinPad = false, savePin = { _, _ -> }, onSaved = {}, onCancel = {})
    }
}
