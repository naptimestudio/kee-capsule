package io.github.capsulelabz.keecapsule.ui.vault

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.capsulelabz.keecapsule.R
import io.github.capsulelabz.keecapsule.data.util.PasswordGeneratorConfig
import io.github.capsulelabz.keecapsule.data.util.PasswordStrengthCalculator
import io.github.capsulelabz.keecapsule.ui.theme.CapsuleCyanAccent
import io.github.capsulelabz.keecapsule.ui.theme.SwitchOffTrack
import io.github.capsulelabz.keecapsule.ui.theme.SwitchOn

internal const val MIN_LENGTH = 6
internal const val MAX_LENGTH = 32

/**
 * Type or paste a password by hand.
 *
 * A flat field on a tinted card rather than an outlined box, matching the entry form.
 * BasicTextField is used because Material's TextField always reserves vertical room for a
 * floating label and an indicator line, neither of which this design has.
 */
@Composable
internal fun EditPasswordSection(
    password: String,
    onPasswordChange: (String) -> Unit,
    passwordVisible: Boolean,
    onToggleVisibility: () -> Unit
) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    MaterialTheme.colorScheme.surfaceVariant,
                    RoundedCornerShape(12.dp)
                )
                .padding(start = 16.dp, end = 4.dp)
        ) {
            BasicTextField(
                value = password,
                onValueChange = onPasswordChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(CapsuleCyanAccent),
                // Password keyboards suppress suggestion strips, so what is typed here
                // does not end up in the IME's learned-word dictionary.
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = if (passwordVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                // Placeholder and field must share one container: decorationBox emits its
                // content into a single slot, so two siblings would have no defined layout.
                decorationBox = { innerTextField ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (password.isEmpty()) {
                            Text(
                                text = stringResource(R.string.password),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        innerTextField()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 18.dp)
            )

            IconButton(onClick = onToggleVisibility) {
                Icon(
                    painter = painterResource(
                        if (passwordVisible) {
                            R.drawable.ic_visibility_off
                        } else {
                            R.drawable.ic_visibility
                        }
                    ),
                    contentDescription = stringResource(
                        if (passwordVisible) R.string.hide else R.string.show
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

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
    onRegenerate: () -> Unit
) {
    val strength = PasswordStrengthCalculator.calculate(password)
    val strengthColor = colorResource(strength.colorResId)

    // Guard: never let the user switch off the last remaining character set.
    val enabledCount = listOf(
        config.includeUppercase,
        config.includeLowercase,
        config.includeDigits,
        config.includeSymbols
    ).count { it }
    val canUncheck = enabledCount > 1

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = password,
                fontSize = 17.sp,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 4.dp)
            )
            IconButton(onClick = onRegenerate) {
                Icon(
                    painter = painterResource(R.drawable.ic_refresh),
                    contentDescription = stringResource(R.string.reload_password),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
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
                modifier = Modifier.weight(1f)
            )
            Text(
                text = config.length.toString(),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold
            )
        }

        LengthSlider(
            length = config.length,
            onLengthChange = { onConfigChange(config.copy(length = it)) }
        )

        Spacer(Modifier.height(4.dp))

        OptionSwitchRow(
            label = stringResource(R.string.uppercase_letters),
            checked = config.includeUppercase,
            onCheckedChange = { onConfigChange(config.copy(includeUppercase = it)) },
            canUncheck = canUncheck
        )
        OptionSwitchRow(
            label = stringResource(R.string.lowercase_letters),
            checked = config.includeLowercase,
            onCheckedChange = { onConfigChange(config.copy(includeLowercase = it)) },
            canUncheck = canUncheck
        )
        OptionSwitchRow(
            label = stringResource(R.string.numbers),
            checked = config.includeDigits,
            onCheckedChange = { onConfigChange(config.copy(includeDigits = it)) },
            canUncheck = canUncheck
        )
        OptionSwitchRow(
            label = stringResource(R.string.symbols),
            checked = config.includeSymbols,
            onCheckedChange = { onConfigChange(config.copy(includeSymbols = it)) },
            canUncheck = canUncheck
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
    val inactiveColor = MaterialTheme.colorScheme.outlineVariant
    val fraction = (length - MIN_LENGTH).toFloat() / (MAX_LENGTH - MIN_LENGTH).toFloat()

    Slider(
        value = length.toFloat(),
        onValueChange = { onLengthChange(it.toInt()) },
        valueRange = MIN_LENGTH.toFloat()..MAX_LENGTH.toFloat(),
        colors = SliderDefaults.colors(
            thumbColor = Color.White,
            activeTrackColor = CapsuleCyanAccent,
            inactiveTrackColor = inactiveColor
        ),
        thumb = {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .shadow(2.dp, CircleShape)
                    .background(Color.White, CircleShape)
                    .border(1.dp, inactiveColor, CircleShape)
            )
        },
        track = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(inactiveColor, CircleShape)
                )
                Box(
                    Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .background(CapsuleCyanAccent, CircleShape)
                )
            }
        },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun OptionSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    canUncheck: Boolean
) {
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = checked,
                // Turning the last remaining option off is simply not offered.
                onCheckedChange = { wantsChecked ->
                    if (wantsChecked || canUncheck) onCheckedChange(wantsChecked)
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = SwitchOn,
                    checkedBorderColor = SwitchOn,
                    // Border matches the track so the off state reads as one soft shape.
                    uncheckedTrackColor = SwitchOffTrack,
                    uncheckedBorderColor = SwitchOffTrack
                )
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
            stringResource(strength.descriptionResId)
        ),
        color = colorResource(strength.colorResId),
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.fillMaxWidth()
    )
}
