package io.github.capsuleentropy.keecapsule.ui.password

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.data.util.PasswordGeneratorConfig
import io.github.capsuleentropy.keecapsule.data.util.PasswordStrengthCalculator
import io.github.capsuleentropy.keecapsule.data.util.PasswordStrengthLevel
import io.github.capsuleentropy.keecapsule.ui.components.FlatTextField
import io.github.capsuleentropy.keecapsule.ui.components.PasswordVisibilityToggle
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme

internal const val MIN_LENGTH = 6
internal const val MAX_LENGTH = 32

/**
 * Type or paste a password by hand.
 */
@Composable
internal fun EditPasswordSection(
    password: String,
    onPasswordChange: (String) -> Unit,
    passwordVisible: Boolean,
    onToggleVisibility: () -> Unit,
    focusRequester: FocusRequester,
) {
    // Starts with the cursor at the end. Not saveable: the password must never reach the saved state.
    var field by remember { mutableStateOf(TextFieldValue(password, selection = TextRange(password.length))) }

    Column {
        FlatTextField(
            value = field,
            onValueChange = {
                field = it
                onPasswordChange(it.text)
            },
            placeholder = stringResource(R.string.password),
            containerColor = KeeCapsuleTheme.colors.fieldBackground,
            // Password keyboards suppress suggestion strips, so what is typed here
            // does not end up in the IME's learned-word dictionary.
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = if (passwordVisible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            textFieldModifier = Modifier.focusRequester(focusRequester),
            trailingContent = { PasswordVisibilityToggle(passwordVisible, onToggle = onToggleVisibility) },
        )

        Spacer(Modifier.height(8.dp))
        StrengthSummary(password)
    }
}

/**
 * Generator settings. [config] is the same [PasswordGeneratorConfig] the generator itself
 * consumes, so the settings travel as one value rather than six parameter pairs.
 */
@Composable
internal fun GeneratePasswordSection(
    config: PasswordGeneratorConfig,
    onConfigChange: (PasswordGeneratorConfig) -> Unit,
    password: String,
    onRegenerate: () -> Unit,
    passwordVisible: Boolean,
    onToggleVisibility: () -> Unit,
) {
    val strength = PasswordStrengthCalculator.calculate(password)
    val strengthColor = strength.color()

    // Guard: never let the user switch off the last remaining character set.
    val enabledCount = listOf(
        config.includeUppercase,
        config.includeLowercase,
        config.includeDigits,
        config.includeSymbols,
    ).count { it }
    val canUncheck = enabledCount > 1

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                // One dot per character: the slider shows the length anyway.
                text = if (passwordVisible) password else "•".repeat(password.length),
                style = MaterialTheme.typography.bodyLarge,
                color = KeeCapsuleTheme.colors.textPrimary,
                modifier = Modifier.weight(1f).padding(vertical = 4.dp),
            )
            PasswordVisibilityToggle(passwordVisible, onToggle = onToggleVisibility)
            IconButton(onClick = onRegenerate) {
                Icon(
                    painter = painterResource(R.drawable.ic_refresh),
                    contentDescription = stringResource(R.string.reload_password),
                    tint = KeeCapsuleTheme.colors.brand,
                )
            }
        }

        HorizontalDivider(thickness = 2.dp, color = strengthColor)

        Spacer(Modifier.height(8.dp))
        StrengthSummary(password)

        Spacer(Modifier.height(20.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.password_length),
                style = MaterialTheme.typography.bodyLarge,
                color = KeeCapsuleTheme.colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = config.length.toString(),
                style = MaterialTheme.typography.bodyLarge,
                color = KeeCapsuleTheme.colors.textPrimary,
                fontWeight = FontWeight.Bold,
            )
        }

        LengthSlider(
            length = config.length,
            onLengthChange = { onConfigChange(config.copy(length = it)) },
        )

        Spacer(Modifier.height(4.dp))

        OptionSwitchRow(
            label = stringResource(R.string.uppercase_letters),
            checked = config.includeUppercase,
            onCheckedChange = { onConfigChange(config.copy(includeUppercase = it)) },
            canUncheck = canUncheck,
        )
        OptionSwitchRow(
            label = stringResource(R.string.lowercase_letters),
            checked = config.includeLowercase,
            onCheckedChange = { onConfigChange(config.copy(includeLowercase = it)) },
            canUncheck = canUncheck,
        )
        OptionSwitchRow(
            label = stringResource(R.string.numbers),
            checked = config.includeDigits,
            onCheckedChange = { onConfigChange(config.copy(includeDigits = it)) },
            canUncheck = canUncheck,
        )
        OptionSwitchRow(
            label = stringResource(R.string.symbols),
            checked = config.includeSymbols,
            onCheckedChange = { onConfigChange(config.copy(includeSymbols = it)) },
            canUncheck = canUncheck,
        )
        HorizontalDivider(color = KeeCapsuleTheme.colors.divider)
    }
}

/**
 * Slider with a hand-drawn track and thumb: the Material 3 default paints step ticks,
 * end stop-indicators and a gap around the thumb, none of which the design calls for.
 * No steps are declared, so no ticks are drawn; integer snapping happens in onValueChange.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LengthSlider(length: Int, onLengthChange: (Int) -> Unit) {
    val activeColor = KeeCapsuleTheme.colors.brand
    val inactiveColor = KeeCapsuleTheme.colors.divider
    val fraction = (length - MIN_LENGTH).toFloat() / (MAX_LENGTH - MIN_LENGTH).toFloat()

    Slider(
        value = length.toFloat(),
        onValueChange = { onLengthChange(it.toInt()) },
        valueRange = MIN_LENGTH.toFloat()..MAX_LENGTH.toFloat(),
        colors = SliderDefaults.colors(
            thumbColor = KeeCapsuleTheme.colors.brand,
            activeTrackColor = activeColor,
            inactiveTrackColor = inactiveColor,
        ),
        thumb = {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .shadow(2.dp, CircleShape)
                    .background(KeeCapsuleTheme.colors.brand, CircleShape),
            )
        },
        track = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(inactiveColor, CircleShape),
                )
                Box(
                    Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .background(activeColor, CircleShape),
                )
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun OptionSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, canUncheck: Boolean) {
    Column {
        HorizontalDivider(color = KeeCapsuleTheme.colors.divider)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = KeeCapsuleTheme.colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = checked,
                // Turning the last remaining option off is simply not offered.
                onCheckedChange = { wantsChecked ->
                    if (wantsChecked || canUncheck) onCheckedChange(wantsChecked)
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = KeeCapsuleTheme.colors.onBrand,
                    checkedTrackColor = KeeCapsuleTheme.colors.brand,
                    checkedBorderColor = KeeCapsuleTheme.colors.brand,
                    // Border matches the track so the off state reads as one soft shape.
                    uncheckedTrackColor = KeeCapsuleTheme.colors.mutedBackground,
                    uncheckedBorderColor = KeeCapsuleTheme.colors.mutedBackground,
                ),
            )
        }
    }
}

@Composable
private fun StrengthSummary(password: String) {
    val strength = PasswordStrengthCalculator.calculate(password)
    Text(
        text = stringResource(
            R.string.password_strength_summary,
            stringResource(strength.labelResId),
            stringResource(strength.descriptionResId),
        ),
        color = strength.color(),
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** This level's colour, from the theme so it follows dark mode. */
@Composable
private fun PasswordStrengthLevel.color(): Color = with(KeeCapsuleTheme.colors) {
    when (this@color) {
        PasswordStrengthLevel.VERY_WEAK -> strengthVeryWeak
        PasswordStrengthLevel.WEAK -> strengthWeak
        PasswordStrengthLevel.FAIR -> strengthFair
        PasswordStrengthLevel.STRONG -> strengthStrong
        PasswordStrengthLevel.VERY_STRONG -> strengthVeryStrong
    }
}
