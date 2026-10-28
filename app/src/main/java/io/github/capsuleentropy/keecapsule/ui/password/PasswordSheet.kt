package io.github.capsuleentropy.keecapsule.ui.password

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.data.util.PasswordGeneratorConfig
import io.github.capsuleentropy.keecapsule.ui.components.DragHandle
import io.github.capsuleentropy.keecapsule.ui.components.EqualHeightSwitcher
import io.github.capsuleentropy.keecapsule.ui.components.SheetHeader
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme

enum class PasswordSheetMode { Edit, Generate }

/**
 * Password editor / generator sheet.
 *
 * The passwords and generator settings come from [PasswordSheetViewModel] so they are never
 * written to saved instance state; only the mode and visibility are saved here.
 */
@Composable
fun PasswordSheet(
    editedPassword: String,
    onEditedPasswordChange: (String) -> Unit,
    generatedPassword: String,
    config: PasswordGeneratorConfig,
    onConfigChange: (PasswordGeneratorConfig) -> Unit,
    onRegenerate: () -> Unit,
    onUsePassword: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var mode by rememberSaveable { mutableStateOf(PasswordSheetMode.Edit) }
    val passwordFocus = remember { FocusRequester() }
    LaunchedEffect(mode) {
        if (mode == PasswordSheetMode.Edit) passwordFocus.requestFocus()
    }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var generatedPasswordVisible by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val activePassword = if (mode == PasswordSheetMode.Generate) generatedPassword else editedPassword

    Column(
        modifier = modifier
            .fillMaxWidth()
            // Matches the NestedScrollView the XML version used: on short screens the
            // generate options stay reachable.
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
    ) {
        DragHandle()

        SheetHeader(
            title = stringResource(
                if (mode == PasswordSheetMode.Generate) {
                    R.string.generate_password
                } else {
                    R.string.edit_password
                },
            ),
            onClose = onClose,
        )

        Spacer(Modifier.height(8.dp))

        SegmentedModeToggle(
            selected = mode,
            onSelect = {
                // The hidden section stays composed, so its text field would keep the focus and the keyboard.
                focusManager.clearFocus()
                mode = it
            },
        )

        Spacer(Modifier.height(20.dp))

        // Both sections are measured, only the selected one is placed, so the sheet always
        // reserves the height of the taller section and does not jump when switching tabs.
        EqualHeightSwitcher(
            selectedIndex = if (mode == PasswordSheetMode.Generate) 1 else 0,
            modifier = Modifier.fillMaxWidth(),
        ) {
            EditPasswordSection(
                password = editedPassword,
                onPasswordChange = onEditedPasswordChange,
                passwordVisible = passwordVisible,
                onToggleVisibility = { passwordVisible = !passwordVisible },
                focusRequester = passwordFocus,
            )

            GeneratePasswordSection(
                config = config,
                onConfigChange = onConfigChange,
                password = generatedPassword,
                onRegenerate = onRegenerate,
                passwordVisible = generatedPasswordVisible,
                onToggleVisibility = { generatedPasswordVisible = !generatedPasswordVisible },
            )
        }

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = { onUsePassword(activePassword) },
            enabled = activePassword.isNotEmpty(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text(
                text = stringResource(R.string.use_password),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun SegmentedModeToggle(selected: PasswordSheetMode, onSelect: (PasswordSheetMode) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(KeeCapsuleTheme.colors.mutedBackground, RoundedCornerShape(24.dp))
            .padding(4.dp),
    ) {
        SegmentButton(
            label = stringResource(R.string.edit_password),
            selected = selected == PasswordSheetMode.Edit,
            onClick = { onSelect(PasswordSheetMode.Edit) },
            modifier = Modifier.weight(1f),
        )
        SegmentButton(
            label = stringResource(R.string.generate_password),
            selected = selected == PasswordSheetMode.Generate,
            onClick = { onSelect(PasswordSheetMode.Generate) },
            modifier = Modifier.weight(1f),
        )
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
            .clickable(onClick = onClick),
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

/**
 * Renders in the Android Studio design pane (split view, top-right) without an emulator.
 * The preview runs the real composable, so it reflects actual behaviour, not a mockup.
 */
@Preview(showBackground = true, backgroundColor = 0xFFF3F6F9, widthDp = 380)
@Composable
private fun PasswordSheetPreview() {
    KeeCapsuleTheme {
        PasswordSheet(
            editedPassword = "hunter2",
            onEditedPasswordChange = {},
            generatedPassword = "k3#Lq9vZ",
            config = PasswordGeneratorConfig(length = 8),
            onConfigChange = {},
            onRegenerate = {},
            onUsePassword = {},
            onClose = {},
        )
    }
}
