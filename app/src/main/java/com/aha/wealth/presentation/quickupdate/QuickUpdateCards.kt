package com.aha.wealth.presentation.quickupdate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.rememberMoneyFormatter
import com.aha.wealth.domain.quickupdate.QuickUpdateRow
import com.aha.wealth.domain.quickupdate.RowEntry
import com.aha.wealth.presentation.asset.AssetFormat
import com.aha.wealth.presentation.asset.detail.SectionCard
import com.aha.wealth.presentation.asset.labelRes
import com.aha.wealth.presentation.stale.StaleBadge

@Composable
internal fun PlatformCard(
    card: QuickUpdateCardState,
    focus: FieldFocus,
    actions: QuickUpdateActions,
) {
    SectionCard(
        title = card.name,
        trailing = stringResource(R.string.quick_update_card_progress, card.progress.done, card.progress.total),
    ) {
        Column {
            card.rows.forEach { AssetUpdateRow(it, focus, actions) }
        }
    }
}

@Composable
private fun AssetUpdateRow(
    state: QuickUpdateRowState,
    focus: FieldFocus,
    actions: QuickUpdateActions,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(bottom = AhaSpace.lg),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.xs),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RowHeader(state, Modifier.weight(1f))
            if (!state.locked) {
                FilterChip(
                    selected = state.entry == RowEntry.Unchanged,
                    onClick = { actions.onToggleUnchanged(state.row.asset.id) },
                    label = { Text(stringResource(R.string.quick_update_unchanged)) },
                )
            }
        }
        when {
            state.locked -> {
                Unit
            }

            state.entry == RowEntry.Unchanged -> {
                Text(
                    text =
                        stringResource(
                            R.string.quick_update_unchanged_row,
                            rememberMoneyFormatter()(state.row.current.value),
                        ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            else -> {
                RowNumberFields(state, focus, actions)
                RowResult(state)
            }
        }
    }
}

/** The asset's name, "Lần trước: …", the stale mark (F-008) and, for a locked row, why it is locked (U3). */
@Composable
private fun RowHeader(
    state: QuickUpdateRowState,
    modifier: Modifier,
) {
    val row = state.row
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier.semantics(mergeDescendants = true) {}) {
        // U3: a locked row is dimmed with the theme's secondary text color and takes no input.
        Text(
            text = row.asset.name,
            style = MaterialTheme.typography.bodyLarge,
            color = if (state.locked) colors.onSurfaceVariant else colors.onSurface,
        )
        Text(
            text = lastValuation(row),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
        row.staleDays?.let { StaleBadge(it) }
        if (state.locked) {
            Text(
                text = stringResource(R.string.quick_update_locked, AssetFormat.date(row.current.valuationDate)),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

/** "Lần trước: {giá trị} · dd/MM/yyyy", with "· {số lượng} {đơn vị} × {giá}" for a quantity × price asset. */
@Composable
private fun lastValuation(row: QuickUpdateRow): String {
    val current = row.current
    val money = rememberMoneyFormatter()
    val value = money(current.value)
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
            money(unitPrice),
        )
    } else {
        stringResource(R.string.quick_update_last, value, date)
    }
}
