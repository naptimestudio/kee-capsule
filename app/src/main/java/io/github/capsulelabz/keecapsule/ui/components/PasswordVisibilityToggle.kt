package io.github.capsulelabz.keecapsule.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import io.github.capsulelabz.keecapsule.R
import io.github.capsulelabz.keecapsule.ui.theme.KeeCapsuleTheme

/**
 * The eye button that shows or hides a password. [visible] is whether it is shown now. Blue
 * unless another [tint] is given.
 */
@Composable
internal fun PasswordVisibilityToggle(
    visible: Boolean,
    tint: Color = MaterialTheme.colorScheme.primary,
    onToggle: () -> Unit
) {
    ActionIcon(
        iconRes = if (visible) R.drawable.ic_visibility_off else R.drawable.ic_visibility,
        contentDescription = stringResource(if (visible) R.string.hide_password else R.string.show_password),
        onClick = onToggle,
        tint = tint
    )
}

@Preview(showBackground = true, name = "Hidden, then shown")
@Composable
private fun PasswordVisibilityTogglePreview() {
    KeeCapsuleTheme {
        Row {
            PasswordVisibilityToggle(visible = false, onToggle = {})
            PasswordVisibilityToggle(visible = true, onToggle = {})
        }
    }
}
