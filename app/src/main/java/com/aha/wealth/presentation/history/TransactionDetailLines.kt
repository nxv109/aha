package com.aha.wealth.presentation.history

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.rememberMoneyFormatter
import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.transaction.CashFlow
import com.aha.wealth.domain.transaction.TransactionRow
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.presentation.asset.AssetFormat
import com.aha.wealth.presentation.asset.labelRes
import com.aha.wealth.presentation.transaction.labelRes
import java.math.BigDecimal

/** The spec's lines of the detail sheet, label to value; trade lines for a buy or a sell, the note when there is one. */
@Composable
internal fun transactionDetailLines(row: TransactionRow): List<Pair<String, String>> {
    val tx = row.transaction
    val money = rememberMoneyFormatter()
    val trade = tx.type == TransactionType.BUY || tx.type == TransactionType.SELL
    return buildList {
        add(stringResource(R.string.transaction_detail_date) to AssetFormat.date(tx.date))
        add(
            stringResource(R.string.transaction_asset) to
                (row.targetName?.let { "${row.assetName} → $it" } ?: row.assetName),
        )
        add(stringResource(R.string.transaction_detail_platform) to row.platformName)
        add(stringResource(R.string.transaction_detail_type) to stringResource(tx.type.labelRes))
        if (trade) {
            tx.quantity?.let { add(stringResource(R.string.transaction_detail_quantity) to quantityText(it, row.unit)) }
            tx.unitPrice?.let { add(stringResource(R.string.transaction_detail_price) to money(it)) }
            tx.fee?.let { add(stringResource(R.string.transaction_detail_fee) to money(it)) }
        }
        add(stringResource(R.string.transaction_amount) to money(tx.amount))
        add(stringResource(R.string.transaction_detail_flow) to stringResource(row.cashFlow.labelRes))
        add(stringResource(R.string.transaction_detail_cost) to costText(tx.costDelta, money))
        tx.note?.let { add(stringResource(R.string.transaction_detail_note) to it) }
    }
}

@Composable
private fun quantityText(
    quantity: BigDecimal,
    unit: AssetUnit?,
): String =
    unit?.let {
        stringResource(
            R.string.asset_detail_quantity_value,
            AssetFormat.quantity(quantity),
            stringResource(it.labelRes),
        )
    }
        ?: AssetFormat.quantity(quantity)

/** "+{x}" / "−{x}" / "Không đổi". */
@Composable
private fun costText(
    delta: BigDecimal?,
    money: (BigDecimal) -> String,
): String =
    when (delta?.signum() ?: 0) {
        1 -> "+" + money(delta!!)
        -1 -> "−" + money(delta!!.abs())
        else -> stringResource(R.string.transaction_cost_unchanged)
    }

private val CashFlow.labelRes: Int
    get() =
        when (this) {
            CashFlow.IN -> R.string.transaction_flow_in
            CashFlow.OUT -> R.string.transaction_flow_out
            CashFlow.NONE -> R.string.transaction_flow_none
        }
