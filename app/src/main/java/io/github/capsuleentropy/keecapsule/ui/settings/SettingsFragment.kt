package io.github.capsuleentropy.keecapsule.ui.settings

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import io.github.capsuleentropy.keecapsule.BuildConfig
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.data.util.AppLockPreferences
import io.github.capsuleentropy.keecapsule.data.util.AppPreferences
import io.github.capsuleentropy.keecapsule.data.util.LockDelay
import io.github.capsuleentropy.keecapsule.data.util.QuickUnlockPreferences
import io.github.capsuleentropy.keecapsule.data.util.QuickUnlockStatus
import io.github.capsuleentropy.keecapsule.data.util.RecentVaultPreferences
import io.github.capsuleentropy.keecapsule.data.util.ThemeMode
import io.github.capsuleentropy.keecapsule.data.util.screenLockSupported
import io.github.capsuleentropy.keecapsule.ui.applock.AppLockViewModel
import io.github.capsuleentropy.keecapsule.ui.applock.PinCheck
import io.github.capsuleentropy.keecapsule.ui.applock.PinDialogs
import io.github.capsuleentropy.keecapsule.ui.applock.PinStep
import io.github.capsuleentropy.keecapsule.ui.components.CardGroup
import io.github.capsuleentropy.keecapsule.ui.components.ConfirmDialog
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme
import io.github.capsuleentropy.keecapsule.ui.util.QuickUnlockAvailability

/**
 * App-wide settings. Reachable from the bottom bar both on Home and inside a vault, so it must
 * not depend on a vault being open.
 */
class SettingsFragment : Fragment() {
    private val appLockViewModel: AppLockViewModel by activityViewModels()

    private var appLockOn by mutableStateOf(false)
    private var pinStep by mutableStateOf<PinStep?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appLockOn = AppLockPreferences.isEnabled(requireContext())
    }

    /** The quick unlock rows, or null when the phone cannot do quick unlock. */
    private fun loadQuickUnlock(context: Context): QuickUnlockSettings? {
        if (!QuickUnlockAvailability.isAvailable(context)) return null
        return QuickUnlockSettings(
            enabled = QuickUnlockPreferences.isEnabled(context),
            items = RecentVaultPreferences.getRecentVaults(context).map {
                QuickUnlockItem(it.uriString, it.name, QuickUnlockPreferences.record(context, it.uriString).status)
            },
            screenLockSupported = screenLockSupported(Build.VERSION.SDK_INT),
        )
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                KeeCapsuleTheme {
                    val context = LocalContext.current
                    var themeMode by remember { mutableStateOf(AppPreferences.themeMode(context)) }
                    var lockDelay by remember { mutableStateOf(AppPreferences.lockDelay(context)) }
                    var quickUnlock by remember { mutableStateOf(loadQuickUnlock(context)) }
                    val locked by appLockViewModel.locked.collectAsState()
                    // Not even a dialog, which the lock screen would not cover.
                    if (locked) return@KeeCapsuleTheme
                    SettingsScreen(
                        themeMode = themeMode,
                        lockDelay = lockDelay,
                        appLockOn = appLockOn,
                        onCheckPin = { pin, onResult -> appLockViewModel.checkPin(pin, false, onResult) },
                        onSavePin = { pin, onDone ->
                            appLockViewModel.savePin(pin) { saved ->
                                if (saved) {
                                    appLockOn = AppLockPreferences.isEnabled(context)
                                } else {
                                    Toast.makeText(context, R.string.app_lock_pin_failed, Toast.LENGTH_LONG).show()
                                }
                                onDone()
                            }
                        },
                        pinStep = pinStep,
                        onPinStepChange = { pinStep = it },
                        onAppLockOff = {
                            AppLockPreferences.turnOff(context)
                            appLockOn = false
                        },
                        quickUnlock = quickUnlock,
                        onQuickUnlockEnabledChange = {
                            QuickUnlockPreferences.setEnabled(context, it)
                            quickUnlock = loadQuickUnlock(context)
                        },
                        onQuickUnlockChange = { uriString, on ->
                            if (on) {
                                QuickUnlockPreferences.switchOn(context, uriString)
                            } else {
                                QuickUnlockPreferences.switchOff(context, uriString)
                            }
                            quickUnlock = loadQuickUnlock(context)
                        },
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
    appLockOn: Boolean,
    onCheckPin: (pin: CharArray, onResult: (PinCheck) -> Unit) -> Unit,
    onSavePin: (pin: CharArray, onDone: () -> Unit) -> Unit,
    pinStep: PinStep?,
    onPinStepChange: (PinStep?) -> Unit,
    onAppLockOff: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onLockDelayChange: (LockDelay) -> Unit,
    quickUnlock: QuickUnlockSettings?,
    onQuickUnlockEnabledChange: (Boolean) -> Unit,
    onQuickUnlockChange: (uriString: String, on: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    versionName: String = BuildConfig.VERSION_NAME,
) {
    var choosingTheme by rememberSaveable { mutableStateOf(false) }
    var choosingLockDelay by rememberSaveable { mutableStateOf(false) }

    // Quick unlock turned on (true) or off (false), waiting for the user to confirm it.
    var confirmingQuickUnlock by rememberSaveable { mutableStateOf<Boolean?>(null) }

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
            val securityRows = buildList<@Composable () -> Unit> {
                add {
                    SettingRow(
                        label = stringResource(R.string.lock_after),
                        value = stringResource(lockDelay.labelResId),
                        onClick = { choosingLockDelay = true },
                    )
                }
                add {
                    AppLockSetting(
                        on = appLockOn,
                        onCheckedChange = { on ->
                            onPinStepChange(if (on) PinStep.NewPin else PinStep.CurrentPin(turningOff = true))
                        },
                        onChangePin = { onPinStepChange(PinStep.CurrentPin(turningOff = false)) },
                    )
                }
                // Nothing about quick unlock shows on a phone that cannot do it.
                if (quickUnlock != null) {
                    add {
                        QuickUnlockSetting(
                            settings = quickUnlock,
                            onEnabledChange = { confirmingQuickUnlock = it },
                            onDatabaseChange = onQuickUnlockChange,
                        )
                    }
                }
            }
            Section(stringResource(R.string.security), securityRows)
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
    PinDialogs(
        step = pinStep,
        checkPin = onCheckPin,
        savePin = onSavePin,
        onCurrentPinCorrect = { turningOff ->
            onPinStepChange(if (turningOff) null else PinStep.NewPin)
            if (turningOff) onAppLockOff()
        },
        onPinSaved = { onPinStepChange(null) },
        onDismiss = { onPinStepChange(null) },
    )
    if (quickUnlock != null) {
        confirmingQuickUnlock?.let { turningOn ->
            ConfirmDialog(
                title = stringResource(
                    if (turningOn) R.string.quick_unlock_turn_on_title else R.string.quick_unlock_turn_off_title,
                ),
                message = stringResource(
                    when {
                        !turningOn -> R.string.quick_unlock_turn_off_message
                        quickUnlock.screenLockSupported -> R.string.quick_unlock_turn_on_message
                        else -> R.string.quick_unlock_turn_on_message_biometric
                    },
                ),
                confirmLabel = stringResource(if (turningOn) R.string.turn_on else R.string.turn_off),
                onConfirm = {
                    confirmingQuickUnlock = null
                    onQuickUnlockEnabledChange(turningOn)
                },
                onCancel = { confirmingQuickUnlock = null },
            )
        }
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
private fun Section(title: String, row: @Composable () -> Unit) = Section(title, listOf(row))

/** A section label above a card holding [rows]. */
@Composable
private fun Section(title: String, rows: List<@Composable () -> Unit>) {
    Column {
        SectionLabel(title)
        CardGroup(rows = rows, containerColor = KeeCapsuleTheme.colors.cardBackground)
    }
}

/** What Settings shows for quick unlock: whether it is on, and the known databases. */
private data class QuickUnlockSettings(
    val enabled: Boolean,
    val items: List<QuickUnlockItem>,
    // Whether the phone's PIN or pattern can be used, which the description says.
    val screenLockSupported: Boolean,
)

private data class QuickUnlockItem(val uriString: String, val name: String, val status: QuickUnlockStatus)

// How far the rows under quick unlock are indented, so they read as part of it.
private val NestedIndent = 32.dp

/**
 * Quick unlock as one setting: its own switch and, while that is on, the known databases indented
 * under it. One row of the card, so no dividers split it up.
 */
@Composable
private fun QuickUnlockSetting(
    settings: QuickUnlockSettings,
    onEnabledChange: (Boolean) -> Unit,
    onDatabaseChange: (uriString: String, on: Boolean) -> Unit,
) {
    Column {
        SwitchSettingRow(
            label = stringResource(R.string.quick_unlock),
            description = if (settings.screenLockSupported) {
                stringResource(R.string.quick_unlock_description)
            } else {
                stringResource(R.string.quick_unlock_description_biometric)
            },
            checked = settings.enabled,
            onCheckedChange = onEnabledChange,
        )
        if (!settings.enabled) return@Column

        if (settings.items.isEmpty()) {
            Text(
                text = stringResource(R.string.quick_unlock_no_databases),
                style = MaterialTheme.typography.bodyMedium,
                color = KeeCapsuleTheme.colors.textSecondary,
                modifier = Modifier.padding(start = NestedIndent, end = 16.dp, top = 4.dp, bottom = 12.dp),
            )
        }
        settings.items.forEach { item ->
            SwitchSettingRow(
                label = item.name,
                description = if (item.status == QuickUnlockStatus.PENDING) {
                    stringResource(R.string.quick_unlock_pending)
                } else {
                    null
                },
                checked = item.status != QuickUnlockStatus.OFF,
                onCheckedChange = { onDatabaseChange(item.uriString, it) },
                startPadding = NestedIndent,
            )
        }
    }
}

/** A label, with an optional [description] under it, and a switch on the right. */
@Composable
private fun SwitchSettingRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    description: String? = null,
    startPadding: Dp = 16.dp,
) {
    // The whole row is the switch, so a tap anywhere toggles it and TalkBack reads the label with it.
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(start = startPadding, end = 16.dp, top = 10.dp, bottom = 10.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = KeeCapsuleTheme.colors.textPrimary,
            )
            if (description != null) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = KeeCapsuleTheme.colors.textSecondary,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = KeeCapsuleTheme.colors.onBrand,
                checkedTrackColor = KeeCapsuleTheme.colors.brand,
                checkedBorderColor = KeeCapsuleTheme.colors.brand,
                uncheckedTrackColor = KeeCapsuleTheme.colors.mutedBackground,
                uncheckedBorderColor = KeeCapsuleTheme.colors.mutedBackground,
            ),
        )
    }
}

@Composable
private fun AppLockSetting(on: Boolean, onCheckedChange: (Boolean) -> Unit, onChangePin: () -> Unit) {
    Column {
        SwitchSettingRow(
            label = stringResource(R.string.app_lock),
            description = stringResource(R.string.app_lock_description),
            checked = on,
            onCheckedChange = onCheckedChange,
        )
        if (on) {
            SettingRow(
                label = stringResource(R.string.app_lock_change_pin),
                value = "",
                onClick = onChangePin,
                startPadding = NestedIndent,
            )
        }
    }
}

/** A label on the left and its current value on the right; the row is clickable when [onClick] is given. */
@Composable
private fun SettingRow(label: String, value: String, onClick: (() -> Unit)? = null, startPadding: Dp = 16.dp) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(start = startPadding, end = 16.dp, top = 18.dp, bottom = 18.dp),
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

private val previewQuickUnlock = QuickUnlockSettings(
    enabled = true,
    items = listOf(
        QuickUnlockItem("content://work", "Work.kdbx", QuickUnlockStatus.ON),
        QuickUnlockItem("content://home", "Home.kdbx", QuickUnlockStatus.PENDING),
    ),
    screenLockSupported = true,
)

@Preview(showBackground = true, backgroundColor = 0xFFF3F6F9, widthDp = 380, heightDp = 560)
@Composable
private fun SettingsScreenPreview() {
    KeeCapsuleTheme {
        SettingsScreen(
            themeMode = ThemeMode.SYSTEM,
            lockDelay = LockDelay.MINUTE_1,
            appLockOn = false,
            onCheckPin = { _, _ -> },
            onSavePin = { _, _ -> },
            pinStep = null,
            onPinStepChange = {},
            onAppLockOff = {},
            onThemeModeChange = {},
            onLockDelayChange = {},
            quickUnlock = previewQuickUnlock,
            onQuickUnlockEnabledChange = {},
            onQuickUnlockChange = { _, _ -> },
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
            appLockOn = true,
            onCheckPin = { _, _ -> },
            onSavePin = { _, _ -> },
            pinStep = null,
            onPinStepChange = {},
            onAppLockOff = {},
            onThemeModeChange = {},
            onLockDelayChange = {},
            quickUnlock = previewQuickUnlock,
            onQuickUnlockEnabledChange = {},
            onQuickUnlockChange = { _, _ -> },
            versionName = "1.0",
        )
    }
}
