package io.github.capsulelabz.keecapsule.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import io.github.capsulelabz.keecapsule.R
import io.github.capsulelabz.keecapsule.ui.theme.KeeCapsuleTheme

/**
 * A small icon button placed beside a value or inside a field, such as copy, open link or
 * show password, blue unless another [tint] is given. [contentDescription] is what TalkBack
 * reads, so it names the action.
 */
@Composable
internal fun ActionIcon(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = tint
        )
    }
}

@Preview(showBackground = true, name = "Copy, open link")
@Composable
private fun ActionIconPreview() {
    KeeCapsuleTheme {
        Row {
            ActionIcon(R.drawable.ic_content_copy, contentDescription = "Copy", onClick = {})
            ActionIcon(R.drawable.ic_open_in_new, contentDescription = "Open", onClick = {})
        }
    }
}
