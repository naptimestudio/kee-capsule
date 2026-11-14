package io.github.capsuleentropy.keecapsule.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.data.util.Totp
import io.github.capsuleentropy.keecapsule.data.util.TotpSettings
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme
import kotlinx.coroutines.delay

/** The ring turns red for the last seconds of a code. */
private const val WARNING_SECONDS = 5

/**
 * The current one-time code for [settings], in groups for reading, with a small ring counting the
 * seconds left. It moves on when the period ends, and only ticks while the screen is visible.
 */
@Composable
internal fun OneTimeCodeDisplay(settings: TotpSettings, modifier: Modifier = Modifier) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                now = System.currentTimeMillis()
                // Wakes at the start of each second, so the ring and the code change on time.
                delay(1000 - now % 1000)
            }
        }
    }

    val code = remember(settings, now / 1000 / settings.period) { Totp.generate(settings, now) }
    val secondsLeft = Totp.secondsLeft(settings, now)
    val ringColour = if (secondsLeft <= WARNING_SECONDS) KeeCapsuleTheme.colors.error else KeeCapsuleTheme.colors.brand
    val description = pluralStringResource(R.plurals.otp_seconds_left, secondsLeft, secondsLeft)

    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Text(
            text = Totp.group(code),
            style = MaterialTheme.typography.titleLarge,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = KeeCapsuleTheme.colors.textPrimary,
        )
        Spacer(Modifier.width(12.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .semantics { contentDescription = description },
        ) {
            CircularProgressIndicator(
                progress = { secondsLeft / settings.period.toFloat() },
                modifier = Modifier.size(28.dp),
                color = ringColour,
                trackColor = KeeCapsuleTheme.colors.divider,
                strokeWidth = 3.dp,
            )
            Text(
                text = secondsLeft.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = ringColour,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 320)
@Composable
private fun OneTimeCodeDisplayPreview() {
    KeeCapsuleTheme {
        // The RFC 6238 test key, with the default six digits and 30 seconds.
        OneTimeCodeDisplay(TotpSettings(secret = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ"))
    }
}
