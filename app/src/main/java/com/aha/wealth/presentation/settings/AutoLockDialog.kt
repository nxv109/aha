package com.aha.wealth.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.lock.AutoLock

@Composable
internal fun AutoLock.label(): String =
    stringResource(
        when (this) {
            AutoLock.IMMEDIATE -> R.string.settings_auto_lock_immediate
            AutoLock.ONE_MINUTE -> R.string.settings_auto_lock_one_minute
            AutoLock.FIVE_MINUTES -> R.string.settings_auto_lock_five_minutes
        },
    )

/** L5: pick one of three. Choosing saves and closes; the new time counts from the next time the app is left. */
@Composable
internal fun AutoLockDialog(
    current: AutoLock,
    onPick: (AutoLock) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_auto_lock)) },
        text = {
            Column(Modifier.selectableGroup()) {
                AutoLock.entries.forEach { option ->
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = AhaSize.touchTarget)
                                .selectable(selected = option == current, role = Role.RadioButton) { onPick(option) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AhaSpace.md),
                    ) {
                        RadioButton(selected = option == current, onClick = null)
                        Text(text = option.label(), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
