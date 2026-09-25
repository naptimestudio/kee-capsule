package io.github.capsulelabz.keecapsule.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout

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
