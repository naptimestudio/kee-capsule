package io.github.capsulelabz.keecapsule.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.capsulelabz.keecapsule.ui.theme.KeeCapsuleTheme

/**
 * The grey pill that marks a bottom sheet as draggable — the Compose equivalent of
 * BottomSheetDragHandleView. 32x4dp is the Material 3 spec size.
 */
@Composable
internal fun DragHandle(modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .height(32.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 32.dp, height = 4.dp)
                .background(
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    CircleShape
                )
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF5F6F8, widthDp = 360)
@Composable
private fun DragHandlePreview() {
    KeeCapsuleTheme {
        DragHandle()
    }
}
