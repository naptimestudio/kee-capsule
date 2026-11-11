package io.github.capsuleentropy.keecapsule.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme

/**
 * The app's switch: the brand colour when on, and a soft grey when off. Pass a null
 * [onCheckedChange] when a parent row handles the tap, so TalkBack reads one control, not two.
 */
@Composable
internal fun FlatSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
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

@Preview(showBackground = true, name = "On, then off")
@Composable
private fun FlatSwitchPreview() {
    KeeCapsuleTheme {
        Row {
            FlatSwitch(checked = true, onCheckedChange = {})
            FlatSwitch(checked = false, onCheckedChange = {})
        }
    }
}
