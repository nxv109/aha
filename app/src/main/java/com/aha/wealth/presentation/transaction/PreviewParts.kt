package com.aha.wealth.presentation.transaction

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.rememberEnteredMoneyFormatter
import com.aha.wealth.domain.asset.DecimalInput
import com.aha.wealth.domain.transaction.CashFlow
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.presentation.asset.AssetFormat
import com.aha.wealth.presentation.asset.labelRes
import java.math.BigDecimal

/** "{q} {đơn vị} × {giá}", "Phí và thuế" and "Tổng" for a trade, else "Số tiền"; "Ghi chú" when there is one. */
@Composable
internal fun TransactionCard(
    state: RecordTransactionState,
    type: TransactionType,
) {
    val money = rememberEnteredMoneyFormatter()
    val draft = state.draft
    val total = state.amount ?: BigDecimal.ZERO
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(AhaRadius.card))
                .padding(AhaSpace.cardPadding),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.sm),
    ) {
        if (type == TransactionType.BUY || type == TransactionType.SELL) {
            val unit =
                state.asset
                    ?.asset
                    ?.unit
                    ?.let { stringResource(it.labelRes) }
                    .orEmpty()
            Text(
                text =
                    stringResource(
                        R.string.transaction_preview_trade,
                        AssetFormat.quantity(DecimalInput.parse(draft.quantity) ?: BigDecimal.ZERO),
                        unit,
                        money(DecimalInput.parse(draft.unitPrice) ?: BigDecimal.ZERO),
                    ),
                style = MaterialTheme.typography.titleSmall,
            )
            SummaryRow(
                stringResource(R.string.transaction_fee),
                money(DecimalInput.parse(draft.fee) ?: BigDecimal.ZERO),
            )
            SummaryRow(stringResource(R.string.transaction_preview_total), money(total))
        } else {
            SummaryRow(stringResource(R.string.transaction_amount), money(total))
        }
        draft.note.trim().takeIf { it.isNotEmpty() }?.let {
            SummaryRow(
                stringResource(R.string.transaction_detail_note),
                it,
            )
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(AhaSpace.md),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

/** T5's sentence, then T6's cost line as on TX-S1, in an `outline` box. */
@Composable
internal fun FlowBox(state: RecordTransactionState) {
    val flow =
        when (state.cashFlow) {
            CashFlow.IN -> {
                R.string.transaction_transfer_in
            }

            CashFlow.OUT -> {
                R.string.transaction_transfer_out
            }

            CashFlow.NONE -> {
                if (state.draft.type == TransactionType.TRANSFER) {
                    R.string.transaction_transfer_none
                } else {
                    R.string.transaction_preview_flow_none
                }
            }

            null -> {
                return
            }
        }
    OutlinedCard(
        shape = RoundedCornerShape(AhaRadius.card),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(MaterialTheme.colorScheme.outline)),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(AhaSpace.cardPadding),
            horizontalArrangement = Arrangement.spacedBy(AhaSpace.md),
        ) {
            Icon(
                painterResource(R.drawable.ic_info),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(AhaSize.icon),
            )
            Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.xs)) {
                Text(stringResource(flow), style = MaterialTheme.typography.bodyMedium)
                CostLine(state)
            }
        }
    }
}
