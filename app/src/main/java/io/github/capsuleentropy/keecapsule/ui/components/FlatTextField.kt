package io.github.capsuleentropy.keecapsule.ui.components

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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme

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
 * @param leadingContent Optional content at the start of the card, such as a search icon.
 * @param trailingContent Optional content at the end of the card, such as a visibility toggle.
 */
@Composable
internal fun FlatTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    containerColor: Color = KeeCapsuleTheme.colors.mutedBackground,
    enabled: Boolean = true,
    textFieldModifier: Modifier = Modifier,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = true,
    minLines: Int = 1,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    FlatTextFieldCard(
        isEmpty = value.isEmpty(),
        placeholder = placeholder,
        modifier = modifier,
        containerColor = containerColor,
        textFieldModifier = textFieldModifier,
        singleLine = singleLine,
        leadingContent = leadingContent,
        trailingContent = trailingContent,
    ) { fieldModifier, textStyle, cursorBrush, decorationBox ->
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = singleLine,
            minLines = minLines,
            textStyle = textStyle,
            cursorBrush = cursorBrush,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            decorationBox = decorationBox,
            modifier = fieldModifier,
        )
    }
}

/**
 * [FlatTextField] for a caller that sets the cursor or the selection as well as the text, such
 * as a rename field that opens with the old name selected.
 */
@Composable
internal fun FlatTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    containerColor: Color = KeeCapsuleTheme.colors.mutedBackground,
    enabled: Boolean = true,
    textFieldModifier: Modifier = Modifier,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = true,
    minLines: Int = 1,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    FlatTextFieldCard(
        isEmpty = value.text.isEmpty(),
        placeholder = placeholder,
        modifier = modifier,
        containerColor = containerColor,
        textFieldModifier = textFieldModifier,
        singleLine = singleLine,
        leadingContent = leadingContent,
        trailingContent = trailingContent,
    ) { fieldModifier, textStyle, cursorBrush, decorationBox ->
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = singleLine,
            minLines = minLines,
            textStyle = textStyle,
            cursorBrush = cursorBrush,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            decorationBox = decorationBox,
            modifier = fieldModifier,
        )
    }
}

/**
 * The card, the placeholder and the look both [FlatTextField]s share. [textField] draws the
 * field itself with the modifier, style, cursor and decoration it is handed.
 */
@Composable
private fun FlatTextFieldCard(
    isEmpty: Boolean,
    placeholder: String,
    modifier: Modifier,
    containerColor: Color,
    textFieldModifier: Modifier,
    singleLine: Boolean,
    leadingContent: (@Composable () -> Unit)?,
    trailingContent: (@Composable () -> Unit)?,
    textField: @Composable (
        modifier: Modifier,
        textStyle: TextStyle,
        cursorBrush: Brush,
        decorationBox: @Composable (innerTextField: @Composable () -> Unit) -> Unit,
    ) -> Unit,
) {
    Row(
        verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
        modifier = modifier
            .fillMaxWidth()
            .background(containerColor, RoundedCornerShape(12.dp))
            .padding(start = 16.dp, end = if (trailingContent != null) 4.dp else 16.dp),
    ) {
        leadingContent?.invoke()

        textField(
            Modifier
                .weight(1f)
                .padding(
                    start = if (leadingContent != null) 12.dp else 0.dp,
                    top = 18.dp,
                    bottom = 18.dp,
                )
                .then(textFieldModifier),
            MaterialTheme.typography.bodyLarge.copy(
                color = KeeCapsuleTheme.colors.textPrimary,
            ),
            SolidColor(KeeCapsuleTheme.colors.cursor),
        ) { innerTextField ->
            // Placeholder and field must share one container: decorationBox emits its
            // content into a single slot, so two siblings would have no defined layout.
            Box(contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart) {
                if (isEmpty) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = KeeCapsuleTheme.colors.textPlaceholder,
                    )
                }
                innerTextField()
            }
        }

        trailingContent?.invoke()
    }
}

@Preview(showBackground = true, widthDp = 360, name = "Empty, toggle, icon, selected, multi-line")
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
                trailingContent = { PasswordVisibilityToggle(visible = false, onToggle = {}) },
            )
            FlatTextField(
                value = "",
                onValueChange = {},
                placeholder = "Search",
                leadingContent = {
                    Icon(
                        painterResource(R.drawable.ic_search),
                        contentDescription = null,
                        tint = KeeCapsuleTheme.colors.icon,
                    )
                },
            )
            FlatTextField(
                value = TextFieldValue("Personal", selection = TextRange(0, 8)),
                onValueChange = {},
                placeholder = "Group name",
            )
            FlatTextField(
                value = "Recovery codes are in the safe.\nTeam account, shared with design.",
                onValueChange = {},
                placeholder = "Notes",
                singleLine = false,
                minLines = 4,
            )
        }
    }
}
