package com.aha.wealth.presentation.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.core.designsystem.rememberMoneyFormatter
import com.aha.wealth.domain.transaction.CashFlow
import com.aha.wealth.domain.transaction.TransactionRow
import com.aha.wealth.domain.transaction.TransactionStatus
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.presentation.transaction.labelRes
import java.time.format.DateTimeFormatter

private val dayMonth = DateTimeFormatter.ofPattern("dd/MM")

/** One transaction as H-S1 and S7's card show it: the type's glyph, what and when, and the signed amount. */
@Composable
fun TransactionListItem(
    row: TransactionRow,
    modifier: Modifier = Modifier,
) {
    val tx = row.transaction
    val canceled = tx.status == TransactionStatus.CANCELED
    val title = transactionTitle(row)
    val subtitle = listOfNotNull(tx.date.format(dayMonth), tx.note).joinToString(" · ")
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val decoration = if (canceled) TextDecoration.LineThrough else null
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = AhaSize.touchTarget).padding(vertical = AhaSpace.sm),
        horizontalArrangement = Arrangement.spacedBy(AhaSpace.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Glyph(tx.type)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AhaSpace.xxs)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall.copy(textDecoration = decoration),
                color = if (canceled) muted else MaterialTheme.colorScheme.onSurface,
            )
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = muted)
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(AhaSpace.xxs)) {
            Text(
                signed(row.cashFlow, rememberMoneyFormatter()(tx.amount)),
                style =
                    MaterialTheme.typography.titleSmall.copy(
                        textDecoration = decoration,
                        fontFeatureSettings = "tnum",
                    ),
                color = if (canceled) muted else amountColor(row.cashFlow),
            )
            if (canceled) CanceledTag()
        }
    }
}

/** "{loại} · {tài sản}", or "Chuyển nội bộ · {nguồn} → {đích}" for a transfer. */
@Composable
internal fun transactionTitle(row: TransactionRow): String {
    val type = stringResource(row.transaction.type.labelRes)
    return row.targetName?.let { stringResource(R.string.transaction_row_transfer_title, type, row.assetName, it) }
        ?: stringResource(R.string.transaction_row_title, type, row.assetName)
}

private fun signed(
    flow: CashFlow,
    amount: String,
) = when (flow) {
    CashFlow.IN -> "+$amount"
    CashFlow.OUT -> "−$amount"
    CashFlow.NONE -> amount
}

@Composable
private fun amountColor(flow: CashFlow) =
    when (flow) {
        CashFlow.IN -> AhaTheme.extendedColors.gain
        CashFlow.OUT -> AhaTheme.extendedColors.loss
        CashFlow.NONE -> MaterialTheme.colorScheme.onSurface
    }

/** The type's letter or sign, read by nobody: the title already names the type. */
@Composable
private fun Glyph(type: TransactionType) {
    Box(
        modifier =
            Modifier
                .size(AhaSize.assetAvatar)
                .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(AhaRadius.md))
                .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(type.glyph, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

private val TransactionType.glyph: String
    get() =
        when (this) {
            TransactionType.BUY -> "M"
            TransactionType.SELL -> "B"
            TransactionType.DEPOSIT -> "+"
            TransactionType.WITHDRAW -> "−"
            TransactionType.TRANSFER -> "⇄"
            TransactionType.INTEREST, TransactionType.DIVIDEND -> "%"
            TransactionType.FEE -> "₫"
            TransactionType.OTHER -> "…"
        }

@Composable
private fun CanceledTag() {
    Text(
        stringResource(R.string.transaction_canceled),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier =
            Modifier
                .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(AhaRadius.xs))
                .padding(horizontal = AhaSpace.xs),
    )
}
