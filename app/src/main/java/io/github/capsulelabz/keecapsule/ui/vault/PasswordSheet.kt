package io.github.capsulelabz.keecapsule.ui.vault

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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.capsulelabz.keecapsule.R
import io.github.capsulelabz.keecapsule.data.util.PasswordGenerator
import io.github.capsulelabz.keecapsule.data.util.PasswordGeneratorConfig
import io.github.capsulelabz.keecapsule.ui.components.DragHandle
import io.github.capsulelabz.keecapsule.ui.components.EqualHeightSwitcher
import io.github.capsulelabz.keecapsule.ui.theme.CapsuleCyanAccent
import io.github.capsulelabz.keecapsule.ui.theme.KeeCapsuleTheme

private const val DEFAULT_LENGTH = 20

enum class PasswordSheetMode { Edit, Generate }

/**
 * [PasswordGeneratorConfig] is a plain data class, so rememberSaveable needs to be told how
 * to write it into the saved-instance bundle and read it back after a rotation.
 */
private val PasswordGeneratorConfigSaver = listSaver<PasswordGeneratorConfig, Any>(
    save = {
        listOf(
            it.length,
            it.includeUppercase,
            it.includeLowercase,
            it.includeDigits,
            it.includeSymbols
        )
    },
    restore = {
        PasswordGeneratorConfig(
            length = it[0] as Int,
            includeUppercase = it[1] as Boolean,
            includeLowercase = it[2] as Boolean,
            includeDigits = it[3] as Boolean,
            includeSymbols = it[4] as Boolean
        )
    }
)

/**
 * Password editor / generator sheet.
 *
 * All UI is derived from the state declared at the top of this function — there is no
 * step that "updates" a view after the fact, which is what the View-based version spent
 * most of its code doing.
 */
@Composable
fun PasswordSheet(
    initialPassword: String,
    onUsePassword: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var mode by rememberSaveable { mutableStateOf(PasswordSheetMode.Edit) }
    var editedPassword by rememberSaveable { mutableStateOf(initialPassword) }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    var config by rememberSaveable(stateSaver = PasswordGeneratorConfigSaver) {
        mutableStateOf(PasswordGeneratorConfig(length = DEFAULT_LENGTH))
    }

    var generatedPassword by rememberSaveable { mutableStateOf("") }
    // Bumped by the refresh button to force a new password from unchanged settings.
    var regenerateNonce by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(config, regenerateNonce) {
        generatedPassword = PasswordGenerator.generate(config)
    }

    val activePassword = if (mode == PasswordSheetMode.Generate) generatedPassword else editedPassword

    Column(
        modifier = modifier
            .fillMaxWidth()
            // Matches the NestedScrollView the XML version used: on short screens the
            // generate options stay reachable.
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        DragHandle()

        SheetHeader(
            title = stringResource(
                if (mode == PasswordSheetMode.Generate) R.string.generate_password
                else R.string.edit_password
            ),
            onClose = onClose
        )

        Spacer(Modifier.height(8.dp))

        SegmentedModeToggle(
            selected = mode,
            onSelect = { mode = it }
        )

        Spacer(Modifier.height(20.dp))

        // Both sections are measured, only the selected one is placed, so the sheet always
        // reserves the height of the taller section and does not jump when switching tabs.
        EqualHeightSwitcher(
            selectedIndex = if (mode == PasswordSheetMode.Generate) 1 else 0,
            modifier = Modifier.fillMaxWidth()
        ) {
            EditPasswordSection(
                password = editedPassword,
                onPasswordChange = { editedPassword = it },
                passwordVisible = passwordVisible,
                onToggleVisibility = { passwordVisible = !passwordVisible }
            )

            GeneratePasswordSection(
                config = config,
                onConfigChange = { config = it },
                password = generatedPassword,
                onRegenerate = { regenerateNonce++ }
            )
        }

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = { onUsePassword(activePassword) },
            enabled = activePassword.isNotEmpty(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = CapsuleCyanAccent,
                contentColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(
                text = stringResource(R.string.use_password),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SheetHeader(title: String, onClose: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth()) {
        IconButton(
            onClick = onClose,
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = stringResource(R.string.close)
            )
        }

        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
private fun SegmentedModeToggle(
    selected: PasswordSheetMode,
    onSelect: (PasswordSheetMode) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(24.dp))
            .padding(4.dp)
    ) {
        SegmentButton(
            label = stringResource(R.string.edit_password),
            selected = selected == PasswordSheetMode.Edit,
            onClick = { onSelect(PasswordSheetMode.Edit) },
            modifier = Modifier.weight(1f)
        )
        SegmentButton(
            label = stringResource(R.string.generate_password),
            selected = selected == PasswordSheetMode.Generate,
            onClick = { onSelect(PasswordSheetMode.Generate) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SegmentButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .background(
                if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                shape
            )
            .then(
                if (selected) {
                    Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}

/**
 * Renders in the Android Studio design pane (split view, top-right) without an emulator.
 * The preview runs the real composable, so it reflects actual behaviour, not a mockup.
 */
@Preview(showBackground = true, backgroundColor = 0xFFF5F6F8, widthDp = 380)
@Composable
private fun PasswordSheetPreview() {
    KeeCapsuleTheme {
        PasswordSheet(
            initialPassword = "hunter2",
            onUsePassword = {},
            onClose = {}
        )
    }
}
