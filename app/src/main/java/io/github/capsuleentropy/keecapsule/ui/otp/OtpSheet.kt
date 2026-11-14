package io.github.capsuleentropy.keecapsule.ui.otp

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.data.util.Totp
import io.github.capsuleentropy.keecapsule.data.util.TotpAlgorithm
import io.github.capsuleentropy.keecapsule.data.util.TotpSettings
import io.github.capsuleentropy.keecapsule.ui.components.DragHandle
import io.github.capsuleentropy.keecapsule.ui.components.FlatTextField
import io.github.capsuleentropy.keecapsule.ui.components.OneTimeCodeDisplay
import io.github.capsuleentropy.keecapsule.ui.components.PasswordVisibilityToggle
import io.github.capsuleentropy.keecapsule.ui.components.SegmentedToggle
import io.github.capsuleentropy.keecapsule.ui.components.SheetHeader
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme

/** The digit counts the picker offers. A stored value outside these is added as a third choice. */
private val DIGIT_CHOICES = listOf(6, 8)

/**
 * The sheet for setting up or changing an entry's one-time code. The key and the options come from
 * [OtpSheetViewModel], so they are never written to saved instance state. [result] is null while
 * the key or the period is not valid, which disables Done.
 */
@Composable
fun OtpSheet(
    keyText: String,
    onKeyChange: (String) -> Unit,
    keyInvalid: Boolean,
    periodText: String,
    onPeriodChange: (String) -> Unit,
    digits: Int,
    onDigitsChange: (Int) -> Unit,
    algorithm: TotpAlgorithm,
    onAlgorithmChange: (TotpAlgorithm) -> Unit,
    optionsExpanded: Boolean,
    onToggleOptions: () -> Unit,
    result: TotpSettings?,
    onDone: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { keyFocus.requestFocus() }
    var keyField by remember { mutableStateOf(TextFieldValue(keyText, selection = TextRange(keyText.length))) }
    val shownKey = if (keyField.text == keyText) keyField else TextFieldValue(keyText, TextRange(keyText.length))
    var keyVisible by rememberSaveable { mutableStateOf(false) }
    val fieldColour = KeeCapsuleTheme.colors.fieldBackground

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
    ) {
        DragHandle()

        SheetHeader(title = stringResource(R.string.one_time_code), onClose = onClose)

        Spacer(Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.otp_setup_key),
            style = MaterialTheme.typography.labelLarge,
            color = KeeCapsuleTheme.colors.textSecondary,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
        )
        FlatTextField(
            value = shownKey,
            onValueChange = {
                keyField = it
                onKeyChange(it.text)
            },
            placeholder = stringResource(R.string.otp_setup_key),
            containerColor = fieldColour,
            textFieldModifier = Modifier.focusRequester(keyFocus),
            visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            trailingContent = {
                PasswordVisibilityToggle(keyVisible, tint = KeeCapsuleTheme.colors.icon) { keyVisible = !keyVisible }
            },
        )
        if (keyInvalid) {
            Text(
                text = stringResource(R.string.otp_setup_key_invalid),
                style = MaterialTheme.typography.bodySmall,
                color = KeeCapsuleTheme.colors.error,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp),
            )
        }

        Spacer(Modifier.height(12.dp))

        MoreOptions(
            expanded = optionsExpanded,
            onToggle = onToggleOptions,
            periodText = periodText,
            onPeriodChange = onPeriodChange,
            digits = digits,
            onDigitsChange = onDigitsChange,
            algorithm = algorithm,
            onAlgorithmChange = onAlgorithmChange,
        )

        // Sites ask for a code to confirm the setup, so it is shown as soon as the key is valid.
        if (result != null) {
            Spacer(Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.one_time_code),
                style = MaterialTheme.typography.labelLarge,
                color = KeeCapsuleTheme.colors.textSecondary,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
            )
            OneTimeCodeDisplay(result, Modifier.padding(start = 4.dp))
        }

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = onDone,
            enabled = result != null,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text(
                text = stringResource(R.string.done),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** The collapsed section: period, digits and algorithm. A pasted link fills these in. */
@Composable
private fun MoreOptions(
    expanded: Boolean,
    onToggle: () -> Unit,
    periodText: String,
    onPeriodChange: (String) -> Unit,
    digits: Int,
    onDigitsChange: (Int) -> Unit,
    algorithm: TotpAlgorithm,
    onAlgorithmChange: (TotpAlgorithm) -> Unit,
) {
    val fieldColour = KeeCapsuleTheme.colors.fieldBackground
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = 4.dp, vertical = 8.dp),
    ) {
        Text(
            text = stringResource(R.string.otp_more_options),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = KeeCapsuleTheme.colors.brand,
            modifier = Modifier.weight(1f),
        )
        Icon(
            painter = painterResource(R.drawable.ic_expand_more),
            contentDescription = null,
            tint = KeeCapsuleTheme.colors.brand,
            modifier = Modifier
                .size(24.dp)
                .rotate(if (expanded) 180f else 0f),
        )
    }
    AnimatedVisibility(visible = expanded) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val periodInvalid = periodText.toIntOrNull()?.let { it in 1..Totp.MAX_PERIOD } != true
            OptionLabel(stringResource(R.string.otp_period))
            FlatTextField(
                value = periodText,
                onValueChange = onPeriodChange,
                placeholder = stringResource(R.string.otp_period),
                containerColor = fieldColour,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            )
            if (periodInvalid) {
                Text(
                    text = stringResource(R.string.otp_period_invalid),
                    style = MaterialTheme.typography.bodySmall,
                    color = KeeCapsuleTheme.colors.error,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }

            OptionLabel(stringResource(R.string.otp_digits))
            // A link can carry another count, which is kept and shown as a choice of its own.
            val digitChoices = if (digits in DIGIT_CHOICES) DIGIT_CHOICES else DIGIT_CHOICES + digits
            SegmentedToggle(
                labels = digitChoices.map { it.toString() },
                selectedIndex = digitChoices.indexOf(digits),
                onSelect = { onDigitsChange(digitChoices[it]) },
            )

            OptionLabel(stringResource(R.string.otp_algorithm))
            val algorithms = TotpAlgorithm.entries
            SegmentedToggle(
                labels = algorithms.map { stringResource(it.labelRes()) },
                selectedIndex = algorithms.indexOf(algorithm),
                onSelect = { onAlgorithmChange(algorithms[it]) },
            )
        }
    }
}

@Composable
private fun OptionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = KeeCapsuleTheme.colors.textSecondary,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp),
    )
}

private fun TotpAlgorithm.labelRes(): Int = when (this) {
    TotpAlgorithm.SHA1 -> R.string.otp_algorithm_sha1
    TotpAlgorithm.SHA256 -> R.string.otp_algorithm_sha256
    TotpAlgorithm.SHA512 -> R.string.otp_algorithm_sha512
}

@Preview(showBackground = true, backgroundColor = 0xFFF3F6F9, widthDp = 380)
@Composable
private fun OtpSheetPreview() {
    val settings = TotpSettings(secret = "JBSWY3DPEHPK3PXP")
    KeeCapsuleTheme {
        OtpSheet(
            keyText = settings.secret,
            onKeyChange = {},
            keyInvalid = false,
            periodText = "30",
            onPeriodChange = {},
            digits = 6,
            onDigitsChange = {},
            algorithm = TotpAlgorithm.SHA1,
            onAlgorithmChange = {},
            optionsExpanded = true,
            onToggleOptions = {},
            result = settings,
            onDone = {},
            onClose = {},
        )
    }
}
