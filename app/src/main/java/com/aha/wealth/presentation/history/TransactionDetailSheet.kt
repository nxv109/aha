package com.aha.wealth.presentation.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.transaction.TransactionRow
import com.aha.wealth.domain.transaction.TransactionStatus

/** H-S1's sheet for one transaction: its lines, then "Sửa" and "Huỷ giao dịch" while it is active. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailSheet(
    row: TransactionRow,
    onEdit: (id: String) -> Unit,
    onCancel: (id: String) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = AhaRadius.bottomSheet, topEnd = AhaRadius.bottomSheet),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        TransactionDetailContent(row, onEdit, onCancel)
    }
}

/** [onCancel] runs only once the user confirmed in the dialog. */
@Composable
internal fun TransactionDetailContent(
    row: TransactionRow,
    onEdit: (id: String) -> Unit,
    onCancel: (id: String) -> Unit,
) {
    var confirming by rememberSaveable { mutableStateOf(false) }
    val id = row.transaction.id
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AhaSpace.screenPadding)
                .padding(bottom = AhaSpace.lg),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.md),
    ) {
        Text(
            transactionTitle(row),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        Column {
            transactionDetailLines(row).forEach { (label, value) ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DetailLine(label, value)
            }
        }
        if (row.transaction.status == TransactionStatus.CANCELED) {
            CanceledBanner()
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
                OutlinedButton(onClick = { onEdit(id) }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.transaction_edit))
                }
                Button(
                    onClick = { confirming = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.transaction_cancel))
                }
            }
        }
    }
    if (confirming) {
        CancelDialog(
            onConfirm = {
                confirming = false
                onCancel(id)
            },
            onDismiss = { confirming = false },
        )
    }
}

@Composable
private fun DetailLine(
    label: String,
    value: String,
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = AhaSpace.md),
        horizontalArrangement = Arrangement.spacedBy(AhaSpace.lg),
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun CanceledBanner() {
    Text(
        stringResource(R.string.transaction_canceled_banner),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier =
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(AhaRadius.md))
                .padding(AhaSpace.md),
    )
}

@Composable
private fun CancelDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.transaction_cancel_title)) },
        text = { Text(stringResource(R.string.transaction_cancel_body)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.transaction_cancel), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.transaction_cancel_keep)) } },
    )
}
