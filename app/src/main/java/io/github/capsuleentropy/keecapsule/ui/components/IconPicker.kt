package io.github.capsuleentropy.keecapsule.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme
import java.util.UUID

private val IconSize = 48.dp
private val IconSpacing = 12.dp

// Three and a half rows, so a cut-off row shows there are more.
private val GridMaxHeight = IconSize * 3.5f + IconSpacing * 3

/** Calls [onDismiss] before the chosen action. */
@Composable
internal fun IconPickerDialog(
    icons: Map<UUID, ByteArray>,
    onChooseExisting: (UUID) -> Unit,
    onChooseGallery: () -> Unit,
    onUseDefault: () -> Unit,
    onDismiss: () -> Unit,
) {
    DialogCard(title = stringResource(R.string.choose_icon), onDismiss = onDismiss) {
        if (icons.isNotEmpty()) {
            Text(
                text = stringResource(R.string.icons_in_database),
                style = MaterialTheme.typography.labelLarge,
                color = KeeCapsuleTheme.colors.textSecondary,
                modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
            )
            val choices = remember(icons) { icons.entries.toList() }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = IconSize),
                horizontalArrangement = Arrangement.spacedBy(IconSpacing),
                verticalArrangement = Arrangement.spacedBy(IconSpacing),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = GridMaxHeight),
            ) {
                itemsIndexed(choices) { index, (uuid, bytes) ->
                    val description = stringResource(R.string.icon_position, index + 1, choices.size)
                    // Without the box, the cell's width would stretch the icon into an oval.
                    Box(contentAlignment = Alignment.Center) {
                        EntryIcon(
                            customIcon = bytes,
                            size = IconSize,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(role = Role.Button) {
                                    onDismiss()
                                    onChooseExisting(uuid)
                                }
                                .semantics { contentDescription = description },
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        PickerOption(R.drawable.ic_open_in_new, R.string.icon_from_gallery) {
            onDismiss()
            onChooseGallery()
        }
        PickerOption(R.drawable.ic_refresh, R.string.icon_use_default) {
            onDismiss()
            onUseDefault()
        }
    }
}

@Composable
private fun PickerOption(iconRes: Int, labelRes: Int, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = KeeCapsuleTheme.colors.icon,
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.bodyLarge,
            color = KeeCapsuleTheme.colors.textPrimary,
            modifier = Modifier.padding(start = 16.dp),
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 400, name = "No icons yet")
@Composable
private fun IconPickerEmptyPreview() {
    KeeCapsuleTheme {
        IconPickerDialog(
            icons = emptyMap(),
            onChooseExisting = {},
            onChooseGallery = {},
            onUseDefault = {},
            onDismiss = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 400, name = "With icons")
@Composable
private fun IconPickerWithIconsPreview() {
    KeeCapsuleTheme {
        IconPickerDialog(
            icons = mapOf(UUID.randomUUID() to ByteArray(0), UUID.randomUUID() to ByteArray(0)),
            onChooseExisting = {},
            onChooseGallery = {},
            onUseDefault = {},
            onDismiss = {},
        )
    }
}
