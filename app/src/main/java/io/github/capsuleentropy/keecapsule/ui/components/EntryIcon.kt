package io.github.capsuleentropy.keecapsule.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme
import io.github.capsuleentropy.keecapsule.ui.util.KeePassIconResolver

/**
 * An entry's icon: its custom icon from the database file when it has one, such as a logo saved
 * by KeePassXC, otherwise the key. Decorative, as the title is always shown beside it.
 */
@Composable
fun EntryIcon(customIcon: ByteArray?, size: Dp, modifier: Modifier = Modifier) {
    val bitmap = remember(customIcon) { KeePassIconResolver.getCustomBitmap(customIcon)?.asImageBitmap() }

    // Logos are often small and transparent, so they sit on a neutral disc, as the key does.
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(KeeCapsuleTheme.colors.mutedBackground),
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier.size(size * 0.6f),
            )
        } else {
            Icon(
                painter = painterResource(R.drawable.ic_password),
                contentDescription = null,
                tint = KeeCapsuleTheme.colors.icon,
                modifier = Modifier.size(size * 0.5f),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EntryIconPreview() {
    KeeCapsuleTheme {
        EntryIcon(customIcon = null, size = 56.dp)
    }
}
