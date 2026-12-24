package io.github.naptimestudio.keecapsule.ui.applock

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.naptimestudio.keecapsule.R
import io.github.naptimestudio.keecapsule.ui.components.LoadingBar
import io.github.naptimestudio.keecapsule.ui.theme.KeeCapsuleTheme

@Composable
internal fun AppLockScreen(
    initialWaitMs: Long,
    shufflePinPad: Boolean,
    onSubmitPin: (pin: CharArray, onResult: (PinCheck) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .background(KeeCapsuleTheme.colors.primaryBackground)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.img_logo),
            contentDescription = stringResource(R.string.app_name),
            modifier = Modifier
                .size(128.dp)
                .clip(RoundedCornerShape(28.dp)),
        )
        Spacer(Modifier.height(32.dp))
        PinLock(initialWaitMs = initialWaitMs, shufflePinPad = shufflePinPad, onSubmitPin = onSubmitPin)
    }
}

@Composable
private fun PinLock(initialWaitMs: Long, shufflePinPad: Boolean, onSubmitPin: (CharArray, (PinCheck) -> Unit) -> Unit) {
    // Not saveable: a PIN must never reach the saved state.
    val entry = remember { PinEntryState() }
    var checking by remember { mutableStateOf(false) }
    var wrong by remember { mutableStateOf(false) }

    val wait = rememberPinWait(initialWaitMs)
    DisposableEffect(Unit) { onDispose { entry.clear() } }

    Text(
        text = stringResource(R.string.app_lock_enter_pin),
        style = MaterialTheme.typography.titleMedium,
        color = KeeCapsuleTheme.colors.textSecondary,
    )
    Spacer(Modifier.height(16.dp))
    PinEntry(state = entry, shuffle = shufflePinPad, enabled = !checking && !wait.isWaiting)
    Spacer(Modifier.height(6.dp))
    LoadingBar(visible = checking, modifier = Modifier.width(160.dp))
    Spacer(Modifier.height(6.dp))
    Text(
        text = when {
            wait.isWaiting -> stringResource(R.string.app_lock_wait, wait.leftText)
            wrong -> stringResource(R.string.app_lock_wrong_pin)
            else -> ""
        },
        style = MaterialTheme.typography.bodyMedium,
        color = KeeCapsuleTheme.colors.error,
        textAlign = TextAlign.Center,
        modifier = Modifier.height(24.dp),
    )
    Spacer(Modifier.height(8.dp))
    Button(
        onClick = {
            wrong = false
            checking = true
            onSubmitPin(entry.take()) { result ->
                checking = false
                when (result) {
                    PinCheck.Correct -> Unit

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
        enabled = entry.isComplete && !checking && !wait.isWaiting,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.height(52.dp),
    ) {
        Text(text = stringResource(R.string.unlock), fontSize = 16.sp)
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 780)
@Composable
private fun AppLockScreenPreview() {
    KeeCapsuleTheme {
        AppLockScreen(initialWaitMs = 0, shufflePinPad = true, onSubmitPin = { _, _ -> })
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 780)
@Composable
private fun AppLockScreenDarkPreview() {
    KeeCapsuleTheme(darkTheme = true) {
        AppLockScreen(initialWaitMs = 0, shufflePinPad = false, onSubmitPin = { _, _ -> })
    }
}
