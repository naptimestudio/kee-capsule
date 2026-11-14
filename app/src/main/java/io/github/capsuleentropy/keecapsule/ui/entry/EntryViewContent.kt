package io.github.capsuleentropy.keecapsule.ui.entry

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.data.model.KeePassEntry
import io.github.capsuleentropy.keecapsule.data.util.OtpEdit
import io.github.capsuleentropy.keecapsule.data.util.Totp
import io.github.capsuleentropy.keecapsule.ui.components.ActionIcon
import io.github.capsuleentropy.keecapsule.ui.components.CardGroup
import io.github.capsuleentropy.keecapsule.ui.components.EntryIcon
import io.github.capsuleentropy.keecapsule.ui.components.PasswordVisibilityToggle
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme

/** Shown in place of a hidden password. Always the same length, so it gives nothing away. */
private const val MASKED_PASSWORD = "••••••••••••"

/** View mode: the entry's icon, title and username, then its fields on one card. */
@Composable
internal fun EntryViewContent(
    entry: KeePassEntry,
    advancedExpanded: Boolean,
    onToggleAdvanced: () -> Unit,
    onCopy: (label: String, value: String, sensitive: Boolean) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        EntryIcon(title = entry.title, customIcon = entry.customIcon, size = 56.dp)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = KeeCapsuleTheme.colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (entry.username.isNotEmpty()) {
                Text(
                    text = entry.username,
                    style = MaterialTheme.typography.bodyMedium,
                    color = KeeCapsuleTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    Spacer(Modifier.height(24.dp))

    val usernameLabel = stringResource(R.string.username)
    val passwordLabel = stringResource(R.string.password)
    val otpLabel = stringResource(R.string.one_time_code)
    val websiteLabel = stringResource(R.string.website)
    val notesLabel = stringResource(R.string.notes)
    // Grey like the Home screen's row icons.
    val iconTint = KeeCapsuleTheme.colors.icon
    // Hidden again for each entry opened.
    var passwordRevealed by rememberSaveable(entry.uuid) { mutableStateOf(false) }

    // Empty fields are left out rather than shown blank.
    val fields = buildList<@Composable () -> Unit> {
        if (entry.username.isNotEmpty()) {
            add {
                DetailField(label = usernameLabel, value = entry.username) {
                    ActionIcon(R.drawable.ic_content_copy, stringResource(R.string.copy_username), {
                        onCopy(usernameLabel, entry.username, false)
                    }, tint = iconTint)
                }
            }
        }
        if (!entry.password.isEmpty()) {
            add {
                // Text only while revealed; hiding it drops the remembered copy.
                val shown = if (passwordRevealed) {
                    remember(entry.password) {
                        entry.password.reveal()
                    }
                } else {
                    MASKED_PASSWORD
                }
                DetailField(
                    label = passwordLabel,
                    value = shown,
                    monospace = passwordRevealed,
                    selectable = false,
                ) {
                    PasswordVisibilityToggle(passwordRevealed, tint = iconTint) { passwordRevealed = !passwordRevealed }
                    ActionIcon(R.drawable.ic_content_copy, stringResource(R.string.copy_password), {
                        onCopy(passwordLabel, entry.password.reveal(), true)
                    }, tint = iconTint)
                }
            }
        }
        if (!entry.otp.isEmpty()) {
            add {
                // Parsed again only when the stored value changes.
                val settings = remember(entry.otp) { OtpEdit.Unchanged(entry.otp).settingsOrNull() }
                OneTimeCodeRow(settings) {
                    if (settings != null) {
                        ActionIcon(R.drawable.ic_content_copy, stringResource(R.string.copy_one_time_code), {
                            onCopy(otpLabel, Totp.generate(settings, System.currentTimeMillis()), true)
                        }, tint = iconTint)
                    }
                }
            }
        }
        if (entry.url.isNotEmpty()) {
            add {
                DetailField(label = websiteLabel, value = entry.url) {
                    ActionIcon(R.drawable.ic_open_in_new, stringResource(R.string.open_website), {
                        onOpenUrl(entry.url)
                    }, tint = iconTint)
                    ActionIcon(R.drawable.ic_content_copy, stringResource(R.string.copy_website), {
                        onCopy(websiteLabel, entry.url, false)
                    }, tint = iconTint)
                }
            }
        }
        if (entry.notes.isNotEmpty()) {
            add {
                DetailField(label = notesLabel, value = entry.notes) {
                    ActionIcon(R.drawable.ic_content_copy, stringResource(R.string.copy_notes), {
                        onCopy(notesLabel, entry.notes, true)
                    }, tint = iconTint)
                }
            }
        }
    }

    if (fields.isNotEmpty()) {
        Text(
            text = stringResource(R.string.details),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = KeeCapsuleTheme.colors.textSecondary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, bottom = 8.dp),
        )
        CardGroup(
            rows = fields,
            // White, to stand out from the screen's light grey.
            containerColor = KeeCapsuleTheme.colors.cardBackground,
        )
    }

    if (entry.customFields.isNotEmpty()) {
        Spacer(Modifier.height(16.dp))
        AdvancedSection(expanded = advancedExpanded, hasError = false, onToggle = onToggleAdvanced) {
            CustomFieldRows(entry = entry, onCopy = onCopy)
        }
    }
}

/** The extra fields on one card, in the file's order. Protected ones look like the password. */
@Composable
private fun CustomFieldRows(entry: KeePassEntry, onCopy: (label: String, value: String, sensitive: Boolean) -> Unit) {
    val iconTint = KeeCapsuleTheme.colors.icon
    // Which protected values are shown, by position. Hidden again for each entry opened, and when
    // the fields change, so a position never points at a different field.
    var revealed by rememberSaveable(entry.uuid, entry.customFields) { mutableStateOf(setOf<Int>()) }

    CardGroup(
        rows = entry.customFields.mapIndexed { index, field ->
            @Composable {
                val isProtected = field.value.isProtected
                // An empty value has nothing to hide or copy, so it shows blank, without buttons.
                val hasValue = !field.value.isEmpty()
                val shown = index in revealed
                DetailField(
                    label = field.name,
                    // Text only while revealed, like the password.
                    value = if (isProtected && hasValue && !shown) MASKED_PASSWORD else field.value.reveal(),
                    monospace = isProtected && shown,
                    selectable = !isProtected,
                ) {
                    if (isProtected && hasValue) {
                        PasswordVisibilityToggle(
                            visible = shown,
                            tint = iconTint,
                            showLabel = R.string.show_value,
                            hideLabel = R.string.hide_value,
                        ) { revealed = if (shown) revealed - index else revealed + index }
                    }
                    if (hasValue) {
                        ActionIcon(R.drawable.ic_content_copy, stringResource(R.string.copy_field, field.name), {
                            onCopy(field.name, field.value.reveal(), isProtected)
                        }, tint = iconTint)
                    }
                }
            }
        },
        // White, to stand out from the screen's light grey.
        containerColor = KeeCapsuleTheme.colors.cardBackground,
    )
}

/**
 * One read-only field: a small [label] above its [value], with [actions] such as copy on the
 * right. The label sits above rather than beside the value, so a long value simply wraps.
 */
@Composable
private fun DetailField(
    label: String,
    value: String,
    monospace: Boolean = false,
    selectable: Boolean = true,
    actions: @Composable RowScope.() -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = KeeCapsuleTheme.colors.textSecondary,
            )
            Spacer(Modifier.height(2.dp))
            val valueText = @Composable {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyLarge,
                    color = KeeCapsuleTheme.colors.textPrimary,
                    fontFamily = if (monospace) FontFamily.Monospace else null,
                )
            }
            if (selectable) SelectionContainer { valueText() } else valueText()
        }
        actions()
    }
}
