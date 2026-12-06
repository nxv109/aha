package com.aha.wealth.presentation.quickupdate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.rememberMoneyFormatter
import com.aha.wealth.domain.quickupdate.QuickUpdateSummary
import com.aha.wealth.domain.quickupdate.RowChange
import com.aha.wealth.presentation.asset.AssetFormat

/** S9: what the quick update wrote and how the total of tracked assets moved (U12). */
@Composable
internal fun SavedSummary(
    summary: QuickUpdateSummary,
    onDone: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(AhaSpace.screenPadding),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.lg),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.xs)) {
            Text(
                text = stringResource(R.string.quick_update_saved_title, summary.savedCount),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text =
                    stringResource(
                        R.string.quick_update_saved_counts,
                        summary.editedCount,
                        summary.unchangedCount,
                        AssetFormat.date(summary.date),
                    ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TotalCard(summary)
        Button(onClick = onDone, modifier = Modifier.fillMaxWidth().height(AhaSize.buttonHeight)) {
            Text(stringResource(R.string.quick_update_done))
        }
    }
}

@Composable
private fun TotalCard(summary: QuickUpdateSummary) {
    val change = RowChange(summary.change, summary.changePercent, isBigJump = false)
    val money = rememberMoneyFormatter()
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(AhaRadius.card),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(AhaSpace.cardPadding).semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(AhaSpace.xs),
        ) {
            Text(
                text = stringResource(R.string.quick_update_saved_total),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text =
                    stringResource(
                        R.string.quick_update_saved_totals,
                        money(summary.totalBefore),
                        money(summary.totalAfter),
                    ),
                style = MaterialTheme.typography.titleMedium,
            )
            ChangeLine(change, entered = false)
        }
    }
}
