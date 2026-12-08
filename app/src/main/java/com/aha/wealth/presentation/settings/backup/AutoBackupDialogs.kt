package com.aha.wealth.presentation.settings.backup

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.font.FontWeight
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.backup.AutoBackupPeriod

/** The label of a period: "Hằng tuần", "Hằng tháng", or "Tắt". */
@Composable
internal fun periodLabel(period: AutoBackupPeriod): String =
    stringResource(
        when (period) {
            AutoBackupPeriod.WEEKLY -> R.string.auto_period_weekly
            AutoBackupPeriod.MONTHLY -> R.string.auto_period_monthly
            AutoBackupPeriod.OFF -> R.string.auto_period_off
        },
    )

/** "Chu kỳ": a choice between "Hằng tuần" and "Hằng tháng"; picking one applies it and closes the dialog. */
@Composable
internal fun AutoBackupPeriodDialog(
    current: AutoBackupPeriod,
    onPick: (AutoBackupPeriod) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.auto_period_title)) },
        text = {
            Column(modifier = Modifier.selectableGroup()) {
                listOf(AutoBackupPeriod.WEEKLY, AutoBackupPeriod.MONTHLY).forEach { period ->
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .selectable(selected = period == current, role = Role.RadioButton) { onPick(period) }
                                .padding(vertical = AhaSpace.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = period == current, onClick = null)
                        Text(
                            text = periodLabel(period),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = AhaSpace.md),
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

/** "Tắt sao lưu tự động?": says the files already written stay. */
@Composable
internal fun AutoBackupDisableDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.auto_disable_title)) },
        text = { Text(stringResource(R.string.auto_disable_text)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    stringResource(R.string.auto_disable_confirm),
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
