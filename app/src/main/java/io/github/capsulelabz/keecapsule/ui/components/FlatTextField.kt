package io.github.capsulelabz.keecapsule.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.capsulelabz.keecapsule.ui.theme.AccentCyan
import io.github.capsulelabz.keecapsule.ui.theme.KeeCapsuleTheme

/**
 * The app's flat text field: text on a tinted rounded card, with no outline or floating label.
 * BasicTextField is used because Material's TextField always reserves vertical room for a
 * floating label and an indicator line, neither of which this design has.
 *
 * @param containerColor The card's fill; white suits a field on a tinted sheet or dialog.
 * @param enabled False while the field must not be edited, such as during a save.
 * @param textFieldModifier Applied to the text field itself rather than the card, e.g. for a
 *  FocusRequester.
 * @param singleLine False for text that may run over several lines, such as notes.
 * @param trailingContent Optional content at the end of the card, such as a visibility toggle.
 */
@Composable
internal fun FlatTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    enabled: Boolean = true,
    textFieldModifier: Modifier = Modifier,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = true,
    minLines: Int = 1,
    trailingContent: (@Composable () -> Unit)? = null
) {
    Row(
        verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
        modifier = modifier
            .fillMaxWidth()
            .background(containerColor, RoundedCornerShape(12.dp))
            .padding(start = 16.dp, end = if (trailingContent != null) 4.dp else 16.dp)
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = singleLine,
            minLines = minLines,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onSurface
            ),
            cursorBrush = SolidColor(AccentCyan),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            // Placeholder and field must share one container: decorationBox emits its
            // content into a single slot, so two siblings would have no defined layout.
            decorationBox = { innerTextField ->
                Box(contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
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
                .then(textFieldModifier)
        )

        trailingContent?.invoke()
    }
}

@Preview(showBackground = true, widthDp = 360, name = "Empty, filled with a toggle, multi-line")
@Composable
private fun FlatTextFieldPreview() {
    KeeCapsuleTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FlatTextField(value = "", onValueChange = {}, placeholder = "Username")
            FlatTextField(
                value = "Cz&nW!HBqVw#",
                onValueChange = {},
                placeholder = "Password",
                visualTransformation = PasswordVisualTransformation(),
                trailingContent = { PasswordVisibilityToggle(visible = false, onToggle = {}) }
            )
            FlatTextField(
                value = "Recovery codes are in the safe.\nTeam account, shared with design.",
                onValueChange = {},
                placeholder = "Notes",
                singleLine = false,
                minLines = 4
            )
        }
    }
}
