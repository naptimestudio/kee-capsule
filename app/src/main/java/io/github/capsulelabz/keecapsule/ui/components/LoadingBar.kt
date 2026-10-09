package io.github.capsulelabz.keecapsule.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.capsulelabz.keecapsule.ui.theme.KeeCapsuleTheme

/**
 * The app's loading line: brand blue on a white track, drawn while [visible]. Its room is
 * always kept, so what sits around it does not jump when the work starts.
 */
@Composable
internal fun LoadingBar(visible: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
    ) {
        if (visible) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                // Material's default track is a lilac that reads as pink.
                trackColor = MaterialTheme.colorScheme.surface
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF3F6F9, widthDp = 360, name = "Loading")
@Composable
private fun LoadingBarPreview() {
    KeeCapsuleTheme {
        Column(Modifier.padding(16.dp)) {
            LoadingBar(visible = true)
        }
    }
}
