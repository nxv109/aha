package com.aha.wealth.presentation.history.report

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.report.CostValueGroup
import com.aha.wealth.domain.report.CostValueReport
import com.aha.wealth.presentation.asset.categoryColor
import com.aha.wealth.presentation.asset.label

/** H-S2's "Giá vốn và giá trị hiện tại" (P4): a line per group, opened to its assets on tap, then "Tổng"; an asset opens S7. */
@Composable
internal fun CostValueCard(
    report: CostValueReport,
    onOpenAsset: (assetId: String) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(AhaRadius.card),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(AhaSpace.cardPadding), verticalArrangement = Arrangement.spacedBy(AhaSpace.xs)) {
            Text(
                stringResource(R.string.report_cost_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            val total = report.total
            if (total == null) {
                Hint(stringResource(R.string.report_cost_empty))
                return@Column
            }
            Hint(stringResource(R.string.report_cost_note))
            Hint(stringResource(R.string.report_cost_count, report.withCost, report.tracked))
            var open by rememberSaveable { mutableStateOf(emptyList<String>()) }
            report.groups.forEach { group ->
                val id = group.category.id
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Group(group, open = id in open, onOpenAsset) { open = if (id in open) open - id else open + id }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            CostValueRow(stringResource(R.string.report_cost_total), total, bold = true)
        }
    }
}

@Composable
private fun Group(
    group: CostValueGroup,
    open: Boolean,
    onOpenAsset: (assetId: String) -> Unit,
    onToggle: () -> Unit,
) {
    CostValueRow(
        group.category.label(),
        group.line,
        modifier = Modifier.clickable(onClick = onToggle),
        dot = categoryColor(group.category.id),
    )
    if (open) {
        group.assets.forEach { asset ->
            CostValueRow(
                asset.name,
                asset.line,
                modifier = Modifier.clickable { onOpenAsset(asset.assetId) },
                indent = true,
            )
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
