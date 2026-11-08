package io.github.capsuleentropy.keecapsule.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.window.SecureFlagPolicy
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme

/** One action in an [OverflowMenu]. A [destructive] one, such as Delete, is drawn in red. */
internal data class OverflowMenuItem(
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val iconRes: Int,
    val destructive: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * A grey ⋮ button that opens a menu of [items]. The menu closes before the chosen item's action
 * runs. With no items there is no button at all, so a caller can simply leave out the actions
 * that do not apply.
 *
 * The menu is a window of its own, which the activity's FLAG_SECURE does not cover, so it is
 * marked secure here. Use this rather than a bare `DropdownMenu`.
 */
@Composable
internal fun OverflowMenu(items: List<OverflowMenuItem>, modifier: Modifier = Modifier, enabled: Boolean = true) {
    if (items.isEmpty()) return
    var open by remember { mutableStateOf(false) }

    OverflowMenuContent(
        items = items,
        open = open,
        onOpenChange = { open = it },
        enabled = enabled,
        modifier = modifier,
    )
}

/** [OverflowMenu] with its open state passed in, so the preview can show it open. */
@Composable
private fun OverflowMenuContent(
    items: List<OverflowMenuItem>,
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = KeeCapsuleTheme.colors

    Box(modifier) {
        IconButton(
            onClick = { onOpenChange(true) },
            enabled = enabled,
            colors = IconButtonDefaults.iconButtonColors(contentColor = colors.icon),
        ) {
            Icon(painterResource(R.drawable.ic_more_vert), contentDescription = stringResource(R.string.more_options))
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { onOpenChange(false) },
            properties = PopupProperties(focusable = true, securePolicy = SecureFlagPolicy.SecureOn),
        ) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(item.labelRes),
                            color = if (item.destructive) colors.error else colors.textPrimary,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(item.iconRes),
                            contentDescription = null,
                            tint = if (item.destructive) colors.error else colors.icon,
                        )
                    },
                    onClick = {
                        onOpenChange(false)
                        item.onClick()
                    },
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 220, heightDp = 180, name = "Open")
@Composable
private fun OverflowMenuPreview() {
    KeeCapsuleTheme {
        OverflowMenuContent(
            items = listOf(
                OverflowMenuItem(R.string.copy_password, R.drawable.ic_content_copy) {},
                OverflowMenuItem(R.string.delete, R.drawable.ic_delete, destructive = true) {},
            ),
            open = true,
            onOpenChange = {},
            enabled = true,
        )
    }
}
