package com.aha.wealth.presentation.transaction

import androidx.activity.compose.BackHandler
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaDoneLayout
import com.aha.wealth.core.designsystem.rememberMoneyFormatter
import com.aha.wealth.presentation.asset.AssetFormat

/**
 * TX-S3 "Đã ghi giao dịch" (F-013 rev 3): what was recorded and, when T7's switch was on, the valuation saved with
 * it. [fromAsset]: the flow was opened from S7, so the way out goes back to the asset.
 */
@Composable
internal fun RecordedStep(
    saved: TransactionSaved,
    fromAsset: Boolean,
    onDone: () -> Unit,
    onAnother: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onDone)
    val money = rememberMoneyFormatter()
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    AhaDoneLayout(
        title = stringResource(R.string.transaction_done_title),
        subtitle = {
            Text(
                text =
                    stringResource(
                        R.string.transaction_preview_headline,
                        stringResource(saved.transaction.type.labelRes),
                        saved.asset.name,
                    ),
                style = MaterialTheme.typography.bodyLarge,
                color = muted,
                textAlign = TextAlign.Center,
            )
        },
        primaryLabel =
            stringResource(if (fromAsset) R.string.transaction_done_asset else R.string.transaction_done_overview),
        onPrimary = onDone,
        secondaryLabel = stringResource(R.string.transaction_done_another),
        onSecondary = onAnother,
        modifier = modifier,
    ) {
        saved.valuation?.let {
            Text(
                text = stringResource(R.string.valuation_saved, money(it.value), AssetFormat.date(it.valuationDate)),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Text(stringResource(R.string.transaction_done_note), style = MaterialTheme.typography.bodySmall, color = muted)
    }
}
