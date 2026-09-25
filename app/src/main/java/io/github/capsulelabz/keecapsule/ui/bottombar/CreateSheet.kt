package io.github.capsulelabz.keecapsule.ui.bottombar

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.capsulelabz.keecapsule.R
import io.github.capsulelabz.keecapsule.ui.components.CardGroup
import io.github.capsulelabz.keecapsule.ui.components.DragHandle
import io.github.capsulelabz.keecapsule.ui.components.FlatTextField
import io.github.capsulelabz.keecapsule.ui.components.SheetHeader
import io.github.capsulelabz.keecapsule.ui.theme.CapsuleCyanAccent
import io.github.capsulelabz.keecapsule.ui.theme.KeeCapsuleTheme

/** What the user chose in the create sheet. */
enum class CreateAction { NewEntry, NewGroup, NewDatabase, OpenDatabase }

private data class CreateOption(
    @param:DrawableRes val iconRes: Int,
    @param:StringRes val labelRes: Int,
    val onClick: () -> Unit
)

/**
 * The content of the drawer behind the bottom bar's + (see [CreateDrawer]). Inside a vault it
 * offers a new entry or group, created in the open group ([location]); with no vault open it
 * offers a new or existing database.
 *
 * @param onAction Called with the chosen action; for [CreateAction.NewGroup] also the name.
 */
@Composable
fun CreateSheet(
    vaultOpen: Boolean,
    location: String,
    onAction: (action: CreateAction, groupName: String?) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    // "New group" asks for the name inside the sheet rather than in a separate dialog.
    var namingGroup by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        DragHandle()

        SheetHeader(
            title = stringResource(if (namingGroup) R.string.new_group else R.string.create),
            onClose = onClose
        )

        if (vaultOpen && location.isNotEmpty()) {
            Text(
                text = stringResource(R.string.create_location, location),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(20.dp))

        if (namingGroup) {
            GroupNameStep(onCreate = { name -> onAction(CreateAction.NewGroup, name) })
        } else {
            OptionsCard(
                options = if (vaultOpen) {
                    listOf(
                        CreateOption(R.drawable.ic_password, R.string.new_entry) {
                            onAction(CreateAction.NewEntry, null)
                        },
                        CreateOption(R.drawable.ic_folder, R.string.new_group) { namingGroup = true }
                    )
                } else {
                    listOf(
                        CreateOption(R.drawable.ic_vault_file, R.string.create_database) {
                            onAction(CreateAction.NewDatabase, null)
                        },
                        CreateOption(R.drawable.ic_folder, R.string.open_database) {
                            onAction(CreateAction.OpenDatabase, null)
                        }
                    )
                }
            )
        }
    }
}

/** The choices as rows on one tinted card, separated by hairlines. */
@Composable
private fun OptionsCard(options: List<CreateOption>) {
    CardGroup(options.map { option -> @Composable { OptionRow(option) } })
}

@Composable
private fun OptionRow(option: CreateOption) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = option.onClick)
            .padding(horizontal = 16.dp, vertical = 18.dp)
    ) {
        Icon(
            painter = painterResource(option.iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = stringResource(option.labelRes),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GroupNameStep(onCreate: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val submit = { if (name.isNotBlank()) onCreate(name.trim()) }

    // Open the keyboard straight away: typing the name is the only thing to do here.
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    FlatTextField(
        value = name,
        onValueChange = { name = it },
        placeholder = stringResource(R.string.group_name),
        textFieldModifier = Modifier.focusRequester(focusRequester),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { submit() })
    )

    Spacer(Modifier.height(24.dp))

    Button(
        onClick = submit,
        enabled = name.isNotBlank(),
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
            text = stringResource(R.string.create),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF5F6F8, widthDp = 380, name = "Vault open")
@Composable
private fun CreateSheetVaultPreview() {
    KeeCapsuleTheme {
        CreateSheet(vaultOpen = true, location = "Personal › Email", onAction = { _, _ -> }, onClose = {})
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF5F6F8, widthDp = 380, name = "No vault open")
@Composable
private fun CreateSheetHomePreview() {
    KeeCapsuleTheme {
        CreateSheet(vaultOpen = false, location = "", onAction = { _, _ -> }, onClose = {})
    }
}
