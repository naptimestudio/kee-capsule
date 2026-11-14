package io.github.capsuleentropy.keecapsule.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme

/**
 * A pill-shaped row of equal choices, one of them selected. Each choice is a selectable tab, so
 * TalkBack says which one is selected.
 */
@Composable
internal fun SegmentedToggle(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(KeeCapsuleTheme.colors.mutedBackground, RoundedCornerShape(24.dp))
            .padding(4.dp)
            .selectableGroup(),
    ) {
        labels.forEachIndexed { index, label ->
            SegmentButton(
                label = label,
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SegmentButton(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .background(
                if (selected) KeeCapsuleTheme.colors.cardBackground else Color.Transparent,
                shape,
            )
            .then(
                if (selected) {
                    Modifier.border(1.dp, KeeCapsuleTheme.colors.divider, shape)
                } else {
                    Modifier
                },
            )
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) {
                KeeCapsuleTheme.colors.brand
            } else {
                KeeCapsuleTheme.colors.textSecondary
            },
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun SegmentedTogglePreview() {
    KeeCapsuleTheme {
        SegmentedToggle(labels = listOf("SHA-1", "SHA-256", "SHA-512"), selectedIndex = 1, onSelect = {})
    }
}
