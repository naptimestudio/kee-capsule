package io.github.capsulelabz.keecapsule.ui.bottombar

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.capsulelabz.keecapsule.R
import io.github.capsulelabz.keecapsule.ui.theme.CapsuleCyanAccent
import io.github.capsulelabz.keecapsule.ui.theme.KeeCapsuleTheme

private val BarHeight = 64.dp

enum class BottomBarTab { Main, Settings }

/**
 * The app's bottom bar: two tabs with a + between them. The left tab is Home when no vault is
 * open and Vault inside an unlocked vault; the right one is always Settings. The + is an action,
 * not a tab: it opens the create drawer above the bar, and turns into an × while it is open.
 */
@Composable
fun AppBottomBar(
    vaultOpen: Boolean,
    selected: BottomBarTab,
    addEnabled: Boolean,
    addOpen: Boolean,
    onMainClick: () -> Unit,
    onAddClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            // Background runs under the gesture handle; the icons sit above it.
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(BarHeight)
        ) {
            BarTab(
                iconRes = if (vaultOpen) R.drawable.ic_grid_view else R.drawable.ic_home,
                label = stringResource(if (vaultOpen) R.string.vault else R.string.home),
                selected = selected == BottomBarTab.Main,
                onClick = onMainClick,
                modifier = Modifier.weight(1f)
            )
            AddButton(enabled = addEnabled, open = addOpen, onClick = onAddClick)
            BarTab(
                iconRes = R.drawable.ic_settings,
                label = stringResource(R.string.settings),
                selected = selected == BottomBarTab.Settings,
                onClick = onSettingsClick,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * A round cyan +, flat inside the bar. Disabled while the vault is saving. While the drawer is
 * [open] it turns a quarter of the way round into an ×, which closes it.
 */
@Composable
private fun AddButton(enabled: Boolean, open: Boolean, onClick: () -> Unit) {
    val rotation by animateFloatAsState(if (open) 45f else 0f, label = "addRotation")
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (enabled) CapsuleCyanAccent else CapsuleCyanAccent.copy(alpha = 0.4f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_add),
            contentDescription = stringResource(if (open) R.string.close else R.string.add),
            tint = Color.White,
            modifier = Modifier
                .size(26.dp)
                .rotate(rotation)
        )
    }
}

@Composable
private fun BarTab(
    iconRes: Int,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxHeight()
            // Role.Tab plus the selected state lets TalkBack announce "Vault, tab, selected".
            .selectable(
                selected = selected,
                interactionSource = null,
                indication = ripple(bounded = false, radius = 28.dp),
                role = Role.Tab,
                onClick = onClick
            )
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = label,
            tint = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(26.dp)
        )
    }
}

@Preview(showBackground = true, name = "No vault open")
@Composable
private fun AppBottomBarHomePreview() {
    KeeCapsuleTheme {
        AppBottomBar(
            vaultOpen = false,
            selected = BottomBarTab.Main,
            addEnabled = true,
            addOpen = false,
            onMainClick = {},
            onAddClick = {},
            onSettingsClick = {}
        )
    }
}

@Preview(showBackground = true, name = "Vault open")
@Composable
private fun AppBottomBarVaultPreview() {
    KeeCapsuleTheme {
        AppBottomBar(
            vaultOpen = true,
            selected = BottomBarTab.Settings,
            addEnabled = true,
            addOpen = false,
            onMainClick = {},
            onAddClick = {},
            onSettingsClick = {}
        )
    }
}
