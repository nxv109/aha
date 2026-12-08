package com.aha.wealth.presentation.settings.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.backup.BackupError

/** "Không thể khôi phục" for a file that cannot be restored: what is wrong, and that nothing was changed. */
@Composable
internal fun RestoreErrorDialog(
    error: BackupError,
    onPickAnother: () -> Unit,
    onClose: () -> Unit,
) {
    val (title, text) = errorTexts(error)
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.restore_error_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
                Text(
                    stringResource(title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                Text(stringResource(text))
                Text(
                    stringResource(R.string.restore_error_unchanged),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = { TextButton(onClick = onPickAnother) { Text(stringResource(R.string.restore_pick_another)) } },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.navigate_close)) } },
    )
}

/** The self-backup could not be made (B5), so the restore stopped before touching anything. */
@Composable
internal fun RestoreSaveFailedDialog(onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.restore_error_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
                Text(stringResource(R.string.restore_error_save_failed))
                Text(
                    stringResource(R.string.restore_error_unchanged),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.navigate_close)) } },
    )
}

/** B4: asks before everything is replaced, with the numbers of the file and of this device. While it works it shows progress. */
@Composable
internal fun RestoreConfirmDialog(
    step: RestoreStep.AskConfirm,
    isBusy: Boolean,
    onOverwrite: () -> Unit,
    onDecline: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!isBusy) onDecline() },
        title = { Text(stringResource(R.string.restore_confirm_title)) },
        text = {
            if (isBusy) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AhaSpace.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(AhaSize.icon), strokeWidth = AhaSize.chartStroke)
                    Text(stringResource(R.string.restore_working))
                }
            } else {
                val file = step.fileCounts
                val now = step.currentCounts
                Text(
                    stringResource(
                        R.string.restore_confirm_text,
                        file.assets,
                        file.platforms,
                        file.valuations,
                        now.assets,
                        now.platforms,
                        now.valuations,
                    ),
                )
            }
        },
        confirmButton = {
            if (!isBusy) {
                TextButton(onClick = onOverwrite) {
                    Text(
                        stringResource(R.string.restore_overwrite),
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        },
        dismissButton = {
            if (!isBusy) TextButton(onClick = onDecline) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

private fun errorTexts(error: BackupError): Pair<Int, Int> =
    when (error) {
        BackupError.NewerApp -> {
            R.string.restore_error_newer_title to R.string.restore_error_newer_text
        }

        BackupError.Corrupt -> {
            R.string.restore_error_corrupt_title to R.string.restore_error_corrupt_text
        }

        // WrongPassword never reaches a dialog: it stays on the password sheet.
        BackupError.NotAhaFile, BackupError.WrongPassword -> {
            R.string.restore_error_not_aha_title to R.string.restore_error_not_aha_text
        }
    }
