package io.github.capsulelabz.keecapsule.ui.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import io.github.capsulelabz.keecapsule.BuildConfig
import io.github.capsulelabz.keecapsule.R
import io.github.capsulelabz.keecapsule.data.util.AppPreferences
import io.github.capsulelabz.keecapsule.data.util.LockDelay
import io.github.capsulelabz.keecapsule.data.util.ThemeMode
import io.github.capsulelabz.keecapsule.ui.components.CardGroup
import io.github.capsulelabz.keecapsule.ui.theme.KeeCapsuleTheme

/**
 * App-wide settings. Reachable from the bottom bar both on Home and inside a vault, so it must
 * not depend on a vault being open.
 */
class SettingsFragment : Fragment() {

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                KeeCapsuleTheme {
                    val context = LocalContext.current
                    var themeMode by remember { mutableStateOf(AppPreferences.themeMode(context)) }
                    var lockDelay by remember { mutableStateOf(AppPreferences.lockDelay(context)) }
                    SettingsScreen(
                        themeMode = themeMode,
                        lockDelay = lockDelay,
                        onThemeModeChange = {
                            themeMode = it
                            AppPreferences.setThemeMode(context, it)
                            // Recreates the activity in the new theme; the vault stays open.
                            AppCompatDelegate.setDefaultNightMode(it.nightMode)
                        },
                        onLockDelayChange = {
                            lockDelay = it
                            AppPreferences.setLockDelay(context, it)
                        },
                    )
                }
            }
        }
}

@Composable
private fun SettingsScreen(
    themeMode: ThemeMode,
    lockDelay: LockDelay,
    onThemeModeChange: (ThemeMode) -> Unit,
    onLockDelayChange: (LockDelay) -> Unit,
    modifier: Modifier = Modifier,
    versionName: String = BuildConfig.VERSION_NAME,
) {
    var choosingTheme by rememberSaveable { mutableStateOf(false) }
    var choosingLockDelay by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(KeeCapsuleTheme.colors.primaryBackground)
            .statusBarsPadding(),
    ) {
        // Sized, styled and inset like the Vault screen's toolbar title.
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 4.dp),
        ) {
            Text(
                text = stringResource(R.string.settings),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = KeeCapsuleTheme.colors.textSecondary,
                modifier = Modifier.padding(start = 12.dp),
            )
        }

        // The bottom padding keeps the last card clear of the bottom bar, as in the vault list.
        Column(
            verticalArrangement = Arrangement.spacedBy(24.dp),
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 88.dp),
        ) {
            Section(stringResource(R.string.appearance)) {
                SettingRow(
                    label = stringResource(R.string.theme),
                    value = stringResource(themeMode.labelResId),
                    onClick = { choosingTheme = true },
                )
            }
            Section(stringResource(R.string.security)) {
                SettingRow(
                    label = stringResource(R.string.lock_after),
                    value = stringResource(lockDelay.labelResId),
                    onClick = { choosingLockDelay = true },
                )
            }
            Section(stringResource(R.string.about)) {
                SettingRow(label = stringResource(R.string.version), value = versionName)
            }
        }
    }

    if (choosingTheme) {
        ChoiceDialog(
            title = stringResource(R.string.theme),
            options = ThemeMode.entries,
            selected = themeMode,
            label = { stringResource(it.labelResId) },
            onSelect = {
                choosingTheme = false
                onThemeModeChange(it)
            },
            onDismiss = { choosingTheme = false },
        )
    }
    if (choosingLockDelay) {
        ChoiceDialog(
            title = stringResource(R.string.lock_after),
            options = LockDelay.entries,
            selected = lockDelay,
            label = { stringResource(it.labelResId) },
            onSelect = {
                choosingLockDelay = false
                onLockDelayChange(it)
            },
            onDismiss = { choosingLockDelay = false },
        )
    }
}

/** A section label above a card holding [row]. */
@Composable
private fun Section(title: String, row: @Composable () -> Unit) {
    Column {
        SectionLabel(title)
        CardGroup(rows = listOf(row), containerColor = KeeCapsuleTheme.colors.cardBackground)
    }
}

/** A label on the left and its current value on the right; the row is clickable when [onClick] is given. */
@Composable
private fun SettingRow(label: String, value: String, onClick: (() -> Unit)? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 18.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = KeeCapsuleTheme.colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = KeeCapsuleTheme.colors.textSecondary,
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = KeeCapsuleTheme.colors.textSecondary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, bottom = 8.dp),
    )
}

@Preview(showBackground = true, backgroundColor = 0xFFF3F6F9, widthDp = 380, heightDp = 560)
@Composable
private fun SettingsScreenPreview() {
    KeeCapsuleTheme {
        SettingsScreen(
            themeMode = ThemeMode.SYSTEM,
            lockDelay = LockDelay.MINUTE_1,
            onThemeModeChange = {},
            onLockDelayChange = {},
            versionName = "1.0",
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0F172A, widthDp = 380, heightDp = 560)
@Composable
private fun SettingsScreenDarkPreview() {
    KeeCapsuleTheme(darkTheme = true) {
        SettingsScreen(
            themeMode = ThemeMode.DARK,
            lockDelay = LockDelay.MINUTE_1,
            onThemeModeChange = {},
            onLockDelayChange = {},
            versionName = "1.0",
        )
    }
}
