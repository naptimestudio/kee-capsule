package io.github.capsuleentropy.keecapsule.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.data.model.RecentVault
import io.github.capsuleentropy.keecapsule.ui.components.ActionIcon
import io.github.capsuleentropy.keecapsule.ui.components.CardGroup
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme

/**
 * The start screen: the logo and the known databases, centred as one block that scrolls when the
 * list grows past the screen. With no databases yet, it shows the buttons to open or create one
 * instead.
 */
@Composable
internal fun HomeScreen(
    vaults: List<RecentVault>,
    onUnlock: (RecentVault) -> Unit,
    onRemove: (RecentVault) -> Unit,
    onOpenFile: () -> Unit,
    onCreateFile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // The logo carries the app's name, so no title is shown beside it.
        Image(
            painter = painterResource(R.drawable.img_logo),
            contentDescription = stringResource(R.string.app_name),
            modifier = Modifier
                .size(128.dp)
                .clip(RoundedCornerShape(28.dp)),
        )
        Spacer(Modifier.height(32.dp))

        if (vaults.isNotEmpty()) {
            Text(
                text = stringResource(R.string.databases),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = KeeCapsuleTheme.colors.textSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, bottom = 8.dp),
            )
            CardGroup(
                rows = vaults.map { vault ->
                    @Composable { DatabaseRow(vault, onUnlock = { onUnlock(vault) }, onRemove = { onRemove(vault) }) }
                },
                // White, to stand out from the screen's light grey.
                containerColor = KeeCapsuleTheme.colors.cardBackground,
            )
        } else {
            // With databases listed, opening or creating another is left to the bottom bar's +.
            Button(
                onClick = onOpenFile,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Icon(painter = painterResource(R.drawable.ic_folder), contentDescription = null)
                Spacer(Modifier.width(12.dp))
                Text(text = stringResource(R.string.open_database), fontSize = 16.sp)
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onCreateFile,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Icon(painter = painterResource(R.drawable.ic_add), contentDescription = null)
                Spacer(Modifier.width(12.dp))
                Text(text = stringResource(R.string.create_database), fontSize = 16.sp)
            }
        }
    }
}

/** Tap unlocks; the trailing button, or a long press, asks to remove the database from the list. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DatabaseRow(vault: RecentVault, onUnlock: () -> Unit, onRemove: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onUnlock,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onRemove()
                },
            )
            .padding(start = 16.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_vault_shield),
            contentDescription = null,
            tint = KeeCapsuleTheme.colors.icon,
            modifier = Modifier.size(32.dp),
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = vault.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = KeeCapsuleTheme.colors.textPrimary,
            )
            Text(
                text = stringResource(R.string.tap_to_unlock),
                style = MaterialTheme.typography.bodySmall,
                color = KeeCapsuleTheme.colors.textSecondary,
            )
        }
        ActionIcon(
            iconRes = R.drawable.ic_delete,
            contentDescription = stringResource(R.string.remove_database),
            onClick = onRemove,
            tint = KeeCapsuleTheme.colors.icon,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF3F6F9, widthDp = 360, heightDp = 720, name = "With databases")
@Composable
private fun HomeScreenPreview() {
    KeeCapsuleTheme {
        HomeScreen(
            vaults = listOf(
                RecentVault("content://a", "Passwords.kdbx"),
                RecentVault("content://b", "Work.kdbx"),
            ),
            onUnlock = {},
            onRemove = {},
            onOpenFile = {},
            onCreateFile = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF3F6F9, widthDp = 360, heightDp = 720, name = "No databases")
@Composable
private fun HomeScreenEmptyPreview() {
    KeeCapsuleTheme {
        HomeScreen(
            vaults = emptyList(),
            onUnlock = {},
            onRemove = {},
            onOpenFile = {},
            onCreateFile = {},
        )
    }
}
