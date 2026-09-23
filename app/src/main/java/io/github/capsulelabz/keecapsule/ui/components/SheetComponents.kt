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
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.dp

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

/**
 * Measures every child but places only [selectedIndex], reporting the height of the
 * tallest one. Swapping children therefore never resizes the container.
 *
 * Unplaced children are not drawn and receive no touch input.
 */
@Composable
internal fun EqualHeightSwitcher(
    selectedIndex: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints) }
        val width = placeables.maxOfOrNull { it.width } ?: constraints.minWidth
        val height = placeables.maxOfOrNull { it.height } ?: constraints.minHeight

        layout(width, height) {
            placeables.getOrNull(selectedIndex)?.placeRelative(0, 0)
        }
    }
}
