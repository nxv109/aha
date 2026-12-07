package com.aha.wealth.presentation.asset.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.transaction.TransactionRow
import com.aha.wealth.presentation.history.TransactionListItem

/** S7's "Giao dịch": the latest [rows] as H-S1 shows them; shown without any so the place is known. */
@Composable
internal fun AssetTransactionsCard(
    rows: List<TransactionRow>,
    onOpen: (transactionId: String) -> Unit,
    onSeeAll: () -> Unit,
) {
    SectionCard(
        title = stringResource(R.string.asset_transactions_title),
        action =
            if (rows.isEmpty()) {
                null
            } else {
                { TextButton(onClick = onSeeAll) { Text(stringResource(R.string.asset_transactions_see_all)) } }
            },
    ) {
        if (rows.isEmpty()) {
            Text(
                stringResource(R.string.asset_transactions_none),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = AhaSpace.lg),
            )
            return@SectionCard
        }
        rows.forEach { row ->
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            TransactionListItem(row, Modifier.clickable { onOpen(row.transaction.id) })
        }
    }
}
