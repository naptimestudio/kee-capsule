package io.github.capsuleentropy.keecapsule.ui.entry

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.data.util.TotpSettings
import io.github.capsuleentropy.keecapsule.ui.components.OneTimeCodeDisplay
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme

/**
 * The One-time code row, in view and edit mode: the live code with its countdown, or a note that
 * it cannot be shown when [settings] is null. [actions] go on the right. [labelled] puts the label
 * inside the row, as in view mode's card; edit mode labels the field above it instead, and the row
 * is then as tall as the Password field.
 */
@Composable
internal fun OneTimeCodeRow(
    settings: TotpSettings?,
    labelled: Boolean = true,
    actions: @Composable RowScope.() -> Unit,
) {
    val verticalPadding = if (labelled) 12.dp else 6.dp
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 4.dp, top = verticalPadding, bottom = verticalPadding),
    ) {
        Column(Modifier.weight(1f)) {
            if (labelled) {
                Text(
                    text = stringResource(R.string.one_time_code),
                    style = MaterialTheme.typography.labelMedium,
                    color = KeeCapsuleTheme.colors.textSecondary,
                )
                Spacer(Modifier.height(2.dp))
            }
            if (settings != null) {
                OneTimeCodeDisplay(settings)
            } else {
                Text(
                    text = stringResource(R.string.one_time_code_unreadable),
                    style = MaterialTheme.typography.bodyLarge,
                    color = KeeCapsuleTheme.colors.textSecondary,
                )
            }
        }
        actions()
    }
}
