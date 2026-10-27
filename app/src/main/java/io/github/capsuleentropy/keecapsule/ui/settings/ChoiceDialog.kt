package io.github.capsuleentropy.keecapsule.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.capsuleentropy.keecapsule.ui.components.DialogCard
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme

/**
 * A dialog with one radio row per option. Tapping an option chooses it and closes the dialog, so
 * there is no OK button; Back or a tap outside closes it without choosing.
 */
@Composable
internal fun <T> ChoiceDialog(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    DialogCard(title = title, onDismiss = onDismiss) {
        // One group, so TalkBack reads the options as a single choice ("2 of 4").
        Column(Modifier.selectableGroup()) {
            options.forEach { option ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(selected = option == selected, role = Role.RadioButton) { onSelect(option) }
                        .padding(vertical = 4.dp),
                ) {
                    // The row handles the tap, so the button itself is only a mark.
                    RadioButton(
                        selected = option == selected,
                        onClick = null,
                        colors = RadioButtonDefaults.colors(
                            selectedColor = KeeCapsuleTheme.colors.brand,
                            unselectedColor = KeeCapsuleTheme.colors.icon,
                        ),
                        modifier = Modifier.padding(12.dp),
                    )
                    Text(
                        text = label(option),
                        style = MaterialTheme.typography.bodyLarge,
                        color = KeeCapsuleTheme.colors.textPrimary,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 360)
@Composable
private fun ChoiceDialogPreview() {
    KeeCapsuleTheme {
        ChoiceDialog(
            title = "Lock after",
            options = listOf("Immediately", "30 seconds", "1 minute", "5 minutes"),
            selected = "1 minute",
            label = { it },
            onSelect = {},
            onDismiss = {},
        )
    }
}
