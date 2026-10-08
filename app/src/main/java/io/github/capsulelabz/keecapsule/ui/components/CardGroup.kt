package io.github.capsulelabz.keecapsule.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.capsulelabz.keecapsule.ui.theme.KeeCapsuleTheme

/**
 * Rows grouped on one rounded card, tinted unless another [containerColor] is given, with a
 * hairline between each pair. Rows are passed
 * as a list so the dividers go only between them, never above the first or below the last.
 *
 * The card clips its rows, so a clickable row's ripple keeps the rounded corners.
 */
@Composable
internal fun CardGroup(
    rows: List<@Composable () -> Unit>,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerColor, shape)
    ) {
        rows.forEachIndexed { index, row ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            row()
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun CardGroupPreview() {
    KeeCapsuleTheme {
        CardGroup(
            rows = listOf("Username", "Password", "Website").map { label ->
                @Composable {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)
                    )
                }
            },
            modifier = Modifier.padding(16.dp)
        )
    }
}
