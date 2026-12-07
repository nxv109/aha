package com.aha.wealth.presentation.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.rememberMoneyFormatter
import com.aha.wealth.domain.transaction.TransactionMonth
import java.time.format.DateTimeFormatter

private val monthYear = DateTimeFormatter.ofPattern("MM/yyyy")

/** A month of H-S1: "Tháng MM/yyyy" with its T5 deposits and withdrawals, then its rows. */
@Composable
internal fun TransactionMonthCard(
    month: TransactionMonth,
    onOpen: (transactionId: String) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(AhaRadius.card),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = AhaSpace.cardPadding)) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = AhaSize.touchTarget),
                horizontalArrangement = Arrangement.spacedBy(AhaSpace.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.transaction_history_month, month.month.format(monthYear)),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                flowText(month)?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            month.rows.forEach { row ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                TransactionListItem(row, Modifier.clickable { onOpen(row.transaction.id) })
            }
        }
    }
}

/** "Nạp +x · Rút −y", leaving out a side that is zero; null when both are. */
@Composable
private fun flowText(month: TransactionMonth): String? {
    val money = rememberMoneyFormatter()
    val parts =
        listOfNotNull(
            month.deposits.takeIf { it.signum() > 0 }?.let {
                stringResource(
                    R.string.transaction_history_month_in,
                    money(it),
                )
            },
            month.withdrawals.takeIf { it.signum() > 0 }?.let {
                stringResource(
                    R.string.transaction_history_month_out,
                    money(it),
                )
            },
        )
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}
