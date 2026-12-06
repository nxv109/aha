package com.aha.wealth.presentation.quickupdate

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.MoneyFormatter
import com.aha.wealth.domain.quickupdate.QuickUpdateRow
import com.aha.wealth.presentation.asset.AssetFormat
import com.aha.wealth.presentation.asset.detail.SectionCard
import com.aha.wealth.presentation.asset.labelRes

@Composable
internal fun PlatformCard(card: QuickUpdateCardState) {
    SectionCard(title = card.name) {
        Column {
            card.rows.forEach { AssetUpdateRow(it) }
        }
    }
}

@Composable
private fun AssetUpdateRow(state: QuickUpdateRowState) {
    val row = state.row
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(bottom = AhaSpace.lg)
                .semantics(mergeDescendants = true) {},
    ) {
        // U3: a locked row is dimmed with the theme's secondary text color and takes no input.
        val colors = MaterialTheme.colorScheme
        Text(
            text = row.asset.name,
            style = MaterialTheme.typography.bodyLarge,
            color = if (state.locked) colors.onSurfaceVariant else colors.onSurface,
        )
        Text(
            text = lastValuation(row),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.locked) {
            Text(
                text = stringResource(R.string.quick_update_locked, AssetFormat.date(row.current.valuationDate)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** "Lần trước: {giá trị} · dd/MM/yyyy", with "· {số lượng} {đơn vị} × {giá}" for a quantity × price asset. */
@Composable
private fun lastValuation(row: QuickUpdateRow): String {
    val current = row.current
    val value = MoneyFormatter.formatVnd(current.value)
    val date = AssetFormat.date(current.valuationDate)
    val quantity = current.quantity
    val unitPrice = current.unitPrice
    val unit = row.asset.unit
    return if (quantity != null && unitPrice != null && unit != null) {
        stringResource(
            R.string.quick_update_last_quantity,
            value,
            date,
            AssetFormat.quantity(quantity),
            stringResource(unit.labelRes),
            MoneyFormatter.formatVnd(unitPrice),
        )
    } else {
        stringResource(R.string.quick_update_last, value, date)
    }
}
