package io.github.capsulelabz.keecapsule.ui.home

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.capsulelabz.keecapsule.R
import io.github.capsulelabz.keecapsule.ui.components.DialogActions
import io.github.capsulelabz.keecapsule.ui.components.FlatTextField
import io.github.capsulelabz.keecapsule.ui.theme.KeeCapsuleTheme

private const val DEFAULT_MEMORY_MB = 32
private const val DEFAULT_ITERATIONS = 2
private const val DEFAULT_PARALLELISM = 2
private const val MIN_MEMORY_MB = 16

/**
 * The content of the create-database dialog: the name, the master password typed twice and the
 * key-derivation settings, with the Cancel and Create buttons below. While [isCreating]
 * everything is disabled and a progress line shows above the buttons.
 *
 * @param onCreate Called once the form is valid, with the password as UTF-8 bytes. Both password
 *  fields are wiped before this is called; wiping the bytes is the receiver's job.
 */
@Composable
internal fun CreateDatabaseDialogContent(
    isCreating: Boolean,
    onCreate: (name: String, passwordBytes: ByteArray, memoryInMb: Int, iterations: Int, parallelism: Int) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val defaultName = stringResource(R.string.default_database_name)
    var name by rememberSaveable { mutableStateOf(defaultName) }
    val password = rememberSecurePasswordState()
    val confirmPassword = rememberSecurePasswordState()
    var memory by rememberSaveable { mutableStateOf(DEFAULT_MEMORY_MB.toString()) }
    var iterations by rememberSaveable { mutableStateOf(DEFAULT_ITERATIONS.toString()) }
    var parallelism by rememberSaveable { mutableStateOf(DEFAULT_PARALLELISM.toString()) }
    // What stopped the last attempt, shown above the buttons.
    var errorRes by rememberSaveable { mutableStateOf<Int?>(null) }

    val submit = submit@{
        if (!password.matches(confirmPassword)) {
            errorRes = R.string.passwords_do_not_match
            return@submit
        }
        // An empty setting falls back to its default.
        val memoryInMb = memory.toIntOrNull() ?: DEFAULT_MEMORY_MB
        val iterationCount = iterations.toIntOrNull() ?: DEFAULT_ITERATIONS
        val threadCount = parallelism.toIntOrNull() ?: DEFAULT_PARALLELISM
        if (memoryInMb < MIN_MEMORY_MB || iterationCount < 1 || threadCount < 1) {
            errorRes = R.string.invalid_kdf_settings
            return@submit
        }
        errorRes = null
        val passwordBytes = password.takeBytes()
        confirmPassword.wipe()
        onCreate(name.trim(), passwordBytes, memoryInMb, iterationCount, threadCount)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Text(
            text = stringResource(R.string.create_database),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))

        FieldLabel(R.string.database_name)
        FlatTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = stringResource(R.string.database_name),
            containerColor = MaterialTheme.colorScheme.surface,
            enabled = !isCreating,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done
            )
        )
        Spacer(Modifier.height(16.dp))

        FieldLabel(R.string.master_password)
        SecurePasswordField(
            state = password,
            placeholder = stringResource(R.string.password),
            enabled = !isCreating,
            imeAction = ImeAction.Next,
            onImeAction = { confirmPassword.focus() }
        )
        Spacer(Modifier.height(16.dp))

        FieldLabel(R.string.confirm_password)
        SecurePasswordField(
            state = confirmPassword,
            placeholder = stringResource(R.string.password),
            enabled = !isCreating
        )
        Spacer(Modifier.height(24.dp))

        Text(
            text = stringResource(R.string.advanced_settings),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        NumberSetting(R.string.memory_mb, memory, onValueChange = { memory = it }, enabled = !isCreating)
        Spacer(Modifier.height(8.dp))
        NumberSetting(R.string.iterations, iterations, onValueChange = { iterations = it }, enabled = !isCreating)
        Spacer(Modifier.height(8.dp))
        NumberSetting(R.string.parallelism, parallelism, onValueChange = { parallelism = it }, enabled = !isCreating)
        Spacer(Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.kdf_warning),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        TextButton(
            onClick = {
                memory = DEFAULT_MEMORY_MB.toString()
                iterations = DEFAULT_ITERATIONS.toString()
                parallelism = DEFAULT_PARALLELISM.toString()
            },
            enabled = !isCreating,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
        ) {
            Text(text = stringResource(R.string.reset_defaults))
        }

        errorRes?.let {
            Text(
                text = stringResource(it),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        DialogActions(
            confirmLabel = stringResource(R.string.create),
            confirmEnabled = name.isNotBlank() && password.hasText && confirmPassword.hasText,
            isBusy = isCreating,
            onConfirm = submit,
            onCancel = onCancel
        )
    }
}

@Composable
private fun FieldLabel(@StringRes labelRes: Int) {
    Text(
        text = stringResource(labelRes),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

/** One key-derivation setting: its name on the left and a short digits-only field on the right. */
@Composable
private fun NumberSetting(
    @StringRes labelRes: Int,
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp, end = 12.dp)
        )
        FlatTextField(
            value = value,
            onValueChange = { typed -> if (typed.all(Char::isDigit)) onValueChange(typed) },
            placeholder = "",
            containerColor = MaterialTheme.colorScheme.surface,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            modifier = Modifier.width(96.dp)
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF3F6F9, widthDp = 360, heightDp = 760, name = "New database")
@Composable
private fun CreateDatabaseDialogContentPreview() {
    KeeCapsuleTheme {
        CreateDatabaseDialogContent(isCreating = false, onCreate = { _, _, _, _, _ -> }, onCancel = {})
    }
}
