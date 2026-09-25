package io.github.capsulelabz.keecapsule.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.capsulelabz.keecapsule.ui.theme.KeeCapsuleTheme
import io.github.capsulelabz.keecapsule.ui.util.KeePassIconResolver
import io.github.capsulelabz.keecapsule.ui.util.LetterAvatar

/**
 * An entry's icon: its custom icon from the database file when it has one, such as a logo saved
 * by KeePassXC, otherwise a [LetterAvatar]. Decorative, as the title is always shown beside it.
 */
@Composable
fun EntryIcon(
    title: String,
    customIcon: ByteArray?,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(customIcon) { KeePassIconResolver.getCustomBitmap(customIcon)?.asImageBitmap() }

    if (bitmap != null) {
        // Logos are often small and transparent, so they sit on a neutral disc.
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier.size(size * 0.6f)
            )
        }
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(Color(LetterAvatar.colorFor(title)))
        ) {
            Text(
                text = LetterAvatar.letterFor(title),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.42f).sp
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EntryIconPreview() {
    KeeCapsuleTheme {
        EntryIcon(title = "Proton", customIcon = null, size = 56.dp)
    }
}
