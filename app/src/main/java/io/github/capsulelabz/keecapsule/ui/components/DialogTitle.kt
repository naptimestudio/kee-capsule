package io.github.capsulelabz.keecapsule.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.capsulelabz.keecapsule.ui.theme.KeeCapsuleTheme

/** The title at the top of every dialog: large, bold and grey. */
@Composable
internal fun DialogTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = KeeCapsuleTheme.colors.textSecondary,
        modifier = modifier
    )
}

@Preview(showBackground = true, backgroundColor = 0xFFF3F6F9, widthDp = 360)
@Composable
private fun DialogTitlePreview() {
    KeeCapsuleTheme {
        DialogTitle(text = "Master Password", modifier = Modifier.padding(24.dp))
    }
}
