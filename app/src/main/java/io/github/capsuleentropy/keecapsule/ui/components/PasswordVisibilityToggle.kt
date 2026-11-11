package io.github.capsuleentropy.keecapsule.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme

/**
 * The eye button that shows or hides a password. [visible] is whether it is shown now. Blue
 * unless another [tint] is given. [showLabel] and [hideLabel] are the TalkBack labels, for values
 * that are not passwords.
 */
@Composable
internal fun PasswordVisibilityToggle(
    visible: Boolean,
    tint: Color = KeeCapsuleTheme.colors.brand,
    @StringRes showLabel: Int = R.string.show_password,
    @StringRes hideLabel: Int = R.string.hide_password,
    onToggle: () -> Unit,
) {
    ActionIcon(
        iconRes = if (visible) R.drawable.ic_visibility_off else R.drawable.ic_visibility,
        contentDescription = stringResource(if (visible) hideLabel else showLabel),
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
