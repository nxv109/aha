package com.aha.wealth.presentation.asset.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.asset.AssetDetail
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.presentation.asset.AssetFormat
import com.aha.wealth.presentation.asset.labelRes

@Composable
internal fun AssetDetailDialogHost(
    dialog: AssetDetailDialog?,
    detail: AssetDetail,
    actions: AssetDetailActions,
) {
    val name = detail.asset.name
    when (dialog) {
        null -> {
            Unit
        }

        AssetDetailDialog.ConfirmStop -> {
            ConfirmDialog(
                title = stringResource(R.string.asset_stop_confirm_title, name),
                text = { StopText(detail) },
                confirmLabel = stringResource(R.string.asset_stop),
                onConfirm = actions.onConfirmStop,
                onDismiss = actions.onDismissDialog,
            )
        }

        AssetDetailDialog.ConfirmDelete -> {
            ConfirmDialog(
                title = stringResource(R.string.asset_delete_confirm_title, name),
                text = null,
                confirmLabel = stringResource(R.string.asset_delete),
                onConfirm = actions.onConfirmDelete,
                onDismiss = actions.onDismissDialog,
            )
        }

        is AssetDetailDialog.PlatformArchived -> {
            BlockedDialog(stringResource(R.string.asset_reopen_platform_archived, dialog.platformName), actions)
        }

        is AssetDetailDialog.CategoryArchived -> {
            BlockedDialog(stringResource(R.string.asset_reopen_category_archived, dialog.categoryName), actions)
        }

        AssetDetailDialog.NameTaken -> {
            BlockedDialog(stringResource(R.string.asset_reopen_name_taken), actions)
        }
    }
}

/** A5: a quantity asset also says what is still held, without blocking. */
@Composable
private fun StopText(detail: AssetDetail) {
    val quantity = detail.current.quantity
    val unit = detail.asset.unit
    Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
        Text(stringResource(R.string.asset_stop_confirm_text))
        if (detail.asset.valuationMethod == ValuationMethod.QUANTITY_PRICE && quantity != null && unit != null) {
            Text(
                stringResource(
                    R.string.asset_stop_confirm_holding,
                    AssetFormat.quantity(quantity),
                    stringResource(unit.labelRes),
                ),
            )
            // F-013: a sale recorded first keeps the cost basis and the cash flow right.
            if (quantity.signum() > 0) Text(stringResource(R.string.asset_stop_confirm_sell))
        }
    }
}

@Composable
private fun BlockedDialog(
    message: String,
    actions: AssetDetailActions,
) {
    AlertDialog(
        onDismissRequest = actions.onDismissDialog,
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = actions.onDismissDialog) { Text(stringResource(R.string.action_understood)) }
        },
    )
}

@Composable
internal fun ConfirmDialog(
    title: String,
    text: (@Composable () -> Unit)?,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = text,
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
