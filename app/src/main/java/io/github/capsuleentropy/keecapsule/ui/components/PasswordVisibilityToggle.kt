package io.github.capsuleentropy.keecapsule.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme

/**
 * The eye button that shows or hides a password. [visible] is whether it is shown now. Blue
 * unless another [tint] is given.
 */
@Composable
internal fun PasswordVisibilityToggle(
    visible: Boolean,
    tint: Color = KeeCapsuleTheme.colors.brand,
    onToggle: () -> Unit,
) {
    ActionIcon(
        iconRes = if (visible) R.drawable.ic_visibility_off else R.drawable.ic_visibility,
        contentDescription = stringResource(if (visible) R.string.hide_password else R.string.show_password),
        onClick = onToggle,
        tint = tint,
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
