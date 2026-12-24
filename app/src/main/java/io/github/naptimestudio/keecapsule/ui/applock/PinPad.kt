package io.github.naptimestudio.keecapsule.ui.applock

import android.os.SystemClock
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.naptimestudio.keecapsule.R
import io.github.naptimestudio.keecapsule.data.util.PIN_MAX_LENGTH
import io.github.naptimestudio.keecapsule.data.util.PIN_MIN_LENGTH
import io.github.naptimestudio.keecapsule.ui.theme.KeeCapsuleTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import java.security.SecureRandom
import kotlin.time.Duration.Companion.milliseconds

/**
 * The typed digits, in an array that can be wiped, never a String or saved state: create it with
 * `remember`, not `rememberSaveable`.
 */
@Stable
internal class PinEntryState {
    private val digits = CharArray(PIN_MAX_LENGTH)

    var length by mutableIntStateOf(0)
        private set

    val isComplete: Boolean get() = length >= PIN_MIN_LENGTH

    fun append(digit: Char) {
        if (length < PIN_MAX_LENGTH) digits[length++] = digit
    }

    fun deleteLast() {
        if (length > 0) digits[--length] = '\u0000'
    }

    /** A copy for the caller to wipe. The dots stay filled until [clear]. */
    fun take(): CharArray = digits.copyOf(length).also { digits.fill('\u0000') }

    fun clear() {
        digits.fill('\u0000')
        length = 0
    }
}

@Stable
internal class PinWaitState(initialMs: Long) {
    private var deadline by mutableLongStateOf(SystemClock.elapsedRealtime() + initialMs)
    private var now by mutableLongStateOf(SystemClock.elapsedRealtime())

    val leftMs: Long get() = deadline - now
    val isWaiting: Boolean get() = leftMs > 0
    val leftText: String get() = DateUtils.formatElapsedTime((leftMs + 999) / 1000)

    fun start(waitMs: Long) {
        now = SystemClock.elapsedRealtime()
        deadline = now + waitMs
    }

    suspend fun run() {
        snapshotFlow { deadline }.collectLatest {
            while (now < it) {
                delay(TICK_MS.milliseconds)
                now = SystemClock.elapsedRealtime()
            }
        }
    }

    private companion object {
        const val TICK_MS = 250L
    }
}

@Composable
internal fun rememberPinWait(initialMs: Long = 0L): PinWaitState {
    val wait = remember { PinWaitState(initialMs) }
    LaunchedEffect(wait) { wait.run() }
    return wait
}

@Composable
internal fun PinEntry(state: PinEntryState, shuffle: Boolean, enabled: Boolean, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        PinDots(length = state.length)
        Spacer(Modifier.height(24.dp))
        PinPad(
            shuffle = shuffle,
            enabled = enabled,
            onDigit = state::append,
            onDelete = state::deleteLast,
        )
    }
}

@Composable
private fun PinDots(length: Int) {
    val description = pluralStringResource(R.plurals.app_lock_pin_digits, length, length)
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        repeat(maxOf(length, PIN_MIN_LENGTH)) { index ->
            val filled = index < length
            val color = if (filled) KeeCapsuleTheme.colors.brand else KeeCapsuleTheme.colors.mutedBackground
            Box(
                Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

@Composable
private fun PinPad(shuffle: Boolean, enabled: Boolean, onDigit: (Char) -> Unit, onDelete: () -> Unit) {
    val digits = remember {
        val order = if (shuffle) ('0'..'9').shuffled(SecureRandom()) else "1234567890".toList()
        order.chunked(3)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        digits.take(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                row.forEach { digit -> PinKey(label = digit.toString(), enabled = enabled) { onDigit(digit) } }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Spacer(Modifier.size(KeySize))
            PinKey(label = digits[3][0].toString(), enabled = enabled) { onDigit(digits[3][0]) }
            PinKey(
                label = "⌫",
                description = stringResource(R.string.app_lock_delete_digit),
                enabled = enabled,
                onClick = onDelete,
            )
        }
    }
}

private val KeySize = 72.dp

@Composable
private fun PinKey(label: String, enabled: Boolean, description: String? = null, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(KeySize)
            .clip(CircleShape)
            .background(KeeCapsuleTheme.colors.cardBackground)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { if (description != null) contentDescription = description },
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.headlineSmall,
            color = if (enabled) KeeCapsuleTheme.colors.textPrimary else KeeCapsuleTheme.colors.textPlaceholder,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF3F6F9, widthDp = 320, heightDp = 480, name = "Two digits typed")
@Composable
private fun PinEntryPreview() {
    KeeCapsuleTheme {
        val state = remember {
            PinEntryState().apply {
                append('1')
                append('2')
            }
        }
        PinEntry(state = state, shuffle = false, enabled = true)
    }
}
