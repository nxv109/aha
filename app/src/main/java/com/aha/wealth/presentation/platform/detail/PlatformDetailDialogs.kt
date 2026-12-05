package com.aha.wealth.presentation.platform.detail

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aha.wealth.R

@Composable
internal fun PlatformDetailDialogHost(
    dialog: PlatformDetailDialog?,
    platformName: String,
    actions: PlatformDetailActions,
) {
    when (dialog) {
        null -> {
            Unit
        }

        PlatformDetailDialog.ConfirmArchive -> {
            ConfirmDialog(
                title = stringResource(R.string.platform_archive_confirm_title, platformName),
                text = stringResource(R.string.platform_archive_confirm_text),
                confirmLabel = stringResource(R.string.platform_archive),
                onConfirm = actions.onConfirmArchive,
                onDismiss = actions.onDismissDialog,
            )
        }

        PlatformDetailDialog.ConfirmDelete -> {
            ConfirmDialog(
                title = stringResource(R.string.platform_delete_confirm_title, platformName),
                text = null,
                confirmLabel = stringResource(R.string.platform_delete),
                onConfirm = actions.onConfirmDelete,
                onDismiss = actions.onDismissDialog,
            )
        }

        is PlatformDetailDialog.ArchiveBlocked -> {
            AlertDialog(
                onDismissRequest = actions.onDismissDialog,
                text = { Text(stringResource(R.string.platform_archive_blocked, dialog.activeAssetCount)) },
                confirmButton = {
                    TextButton(onClick = actions.onDismissDialog) { Text(stringResource(R.string.action_understood)) }
                },
            )
        }
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    text: String?,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = text?.let { { Text(it) } },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
