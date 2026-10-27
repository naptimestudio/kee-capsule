package io.github.capsuleentropy.keecapsule.ui.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.ui.components.ConfirmDialog
import io.github.capsuleentropy.keecapsule.ui.components.EntryIcon
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class SwipeState { Closed, Open }

/** The room a swiped-open row leaves for the delete button: 64dp for it and 8dp of spacing. */
private val SwipeDistance = 72.dp
private val DeleteButtonWidth = 64.dp

/** A group's grey folder, or an entry's (or group's) own icon. */
@Composable
private fun NodeIcon(title: String, customIcon: ByteArray?, isGroup: Boolean) {
    if (isGroup && customIcon == null) {
        Icon(
            painter = painterResource(R.drawable.ic_folder),
            contentDescription = null,
            tint = KeeCapsuleTheme.colors.icon,
            modifier = Modifier
                .size(40.dp)
                .padding(4.dp),
        )
    } else {
        EntryIcon(title = title, customIcon = customIcon, size = 40.dp)
    }
}

/** The white card every row is drawn on: icon, title and subtitle. */
@Composable
private fun NodeCard(
    title: String,
    subtitle: String,
    customIcon: ByteArray?,
    isGroup: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(KeeCapsuleTheme.colors.cardBackground)
            .clickable(onClick = onClick)
            .padding(12.dp),
    ) {
        NodeIcon(title = title, customIcon = customIcon, isGroup = isGroup)
        Column(Modifier.padding(start = 16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = KeeCapsuleTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = KeeCapsuleTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * A row of the open group. Swiping it left reveals a delete button; tapping a row that is
 * swiped open only closes it. The button asks for confirmation, and the row closes again when
 * the dialog ends, however it ends.
 */
@Composable
internal fun SwipeToDeleteRow(
    title: String,
    subtitle: String,
    customIcon: ByteArray?,
    isGroup: Boolean,
    deleteTitle: String,
    deleteMessage: String,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val openDistance = with(LocalDensity.current) { SwipeDistance.toPx() }
    val state = remember(openDistance) {
        AnchoredDraggableState(
            initialValue = SwipeState.Closed,
            anchors = DraggableAnchors {
                SwipeState.Closed at 0f
                SwipeState.Open at -openDistance
            },
        )
    }
    val scope = rememberCoroutineScope()
    var confirmingDelete by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        // The delete button sits underneath and is uncovered as the card slides left. It takes
        // its height from the card: a list row has no height of its own to fill.
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .matchParentSize()
                .wrapContentWidth(Alignment.End)
                .width(DeleteButtonWidth)
                .clip(RoundedCornerShape(12.dp))
                .background(KeeCapsuleTheme.colors.error)
                .clickable { confirmingDelete = true },
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_delete),
                contentDescription = stringResource(R.string.delete),
                tint = KeeCapsuleTheme.colors.onBrand,
                modifier = Modifier.size(28.dp),
            )
        }

        NodeCard(
            title = title,
            subtitle = subtitle,
            customIcon = customIcon,
            isGroup = isGroup,
            onClick = {
                if (state.currentValue == SwipeState.Open) {
                    scope.launch { state.animateTo(SwipeState.Closed) }
                } else {
                    onClick()
                }
            },
            modifier = Modifier
                .offset { IntOffset(state.requireOffset().roundToInt(), 0) }
                .anchoredDraggable(state, Orientation.Horizontal),
        )
    }

    if (confirmingDelete) {
        ConfirmDialog(
            title = deleteTitle,
            message = deleteMessage,
            confirmLabel = stringResource(R.string.delete),
            onConfirm = {
                confirmingDelete = false
                scope.launch { state.animateTo(SwipeState.Closed) }
                onDelete()
            },
            onCancel = {
                confirmingDelete = false
                scope.launch { state.animateTo(SwipeState.Closed) }
            },
        )
    }
}

/** A search result: the same card, with where the match lives as the subtitle, and no swipe. */
@Composable
internal fun SearchResultRow(
    title: String,
    path: String,
    customIcon: ByteArray?,
    isGroup: Boolean,
    onClick: () -> Unit,
) {
    NodeCard(
        title = title,
        subtitle = path,
        customIcon = customIcon,
        isGroup = isGroup,
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

@Preview(showBackground = true, backgroundColor = 0xFFF3F6F9, widthDp = 380, name = "Rows")
@Composable
private fun VaultRowPreview() {
    KeeCapsuleTheme {
        Column {
            SwipeToDeleteRow(
                title = "Personal",
                subtitle = "4 entries, 2 groups",
                customIcon = null,
                isGroup = true,
                deleteTitle = "Delete Group",
                deleteMessage = "",
                onClick = {},
                onDelete = {},
            )
            SearchResultRow(
                title = "Proton",
                path = "Personal › Email",
                customIcon = null,
                isGroup = false,
                onClick = {},
            )
        }
    }
}
