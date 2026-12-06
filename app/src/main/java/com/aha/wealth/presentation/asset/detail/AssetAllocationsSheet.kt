package com.aha.wealth.presentation.asset.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.goal.allocation.AllocationRules
import com.aha.wealth.presentation.goal.allocation.AllocationSheet
import com.aha.wealth.presentation.goal.allocation.AllocationSheetColumn
import com.aha.wealth.presentation.goal.allocation.message

class AssetAllocationsActions(
    val onPercentChange: (goalId: String, text: String) -> Unit = { _, _ -> },
    val onSave: () -> Unit = {},
    val onCreateGoal: () -> Unit = {},
    val onClose: () -> Unit = {},
)

/** G-S6 in its sheet. */
@Composable
internal fun AssetAllocationsSheet(
    assetName: String,
    state: AssetAllocationsSheetState,
    actions: AssetAllocationsActions,
) {
    AllocationSheet(actions.onClose) { AssetAllocationsSheetContent(assetName, state, actions) }
}

/**
 * G-S6: "Phân bổ {tên tài sản}", a percent per goal and the total as typed. Over 100% the total turns into the error
 * and "Lưu" is off. Without goals, the way to create one.
 */
@Composable
internal fun AssetAllocationsSheetContent(
    assetName: String,
    state: AssetAllocationsSheetState,
    actions: AssetAllocationsActions,
) {
    AllocationSheetColumn(stringResource(R.string.asset_allocations_title, assetName)) {
        if (state.rows.isEmpty()) {
            Text(stringResource(R.string.asset_allocations_empty), style = MaterialTheme.typography.bodyLarge)
            Button(onClick = actions.onCreateGoal) { Text(stringResource(R.string.goal_create)) }
            return@AllocationSheetColumn
        }
        state.rows.forEach { GoalPercentRow(it, actions.onPercentChange) }
        val over = state.overLimit
        Text(
            text =
                if (over) {
                    stringResource(R.string.asset_allocations_over)
                } else {
                    stringResource(
                        R.string.asset_allocations_total,
                        state.total,
                        AllocationRules.MAX_PERCENT - state.total,
                    )
                },
            style = MaterialTheme.typography.bodyMedium,
            color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        state.error?.message()?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        Button(
            onClick = actions.onSave,
            enabled = !over,
            modifier = Modifier.fillMaxWidth().padding(top = AhaSpace.sm),
        ) {
            Text(stringResource(R.string.allocation_save))
        }
    }
}

/** The goal's label and its percent field; the field is read by the goal's name. */
@Composable
private fun GoalPercentRow(
    row: AssetAllocationRow,
    onPercentChange: (goalId: String, text: String) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AhaSpace.md)) {
        Text(goalLabel(row.goal), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        OutlinedTextField(
            value = row.percent,
            onValueChange = { onPercentChange(row.goal.id, it) },
            singleLine = true,
            suffix = { Text(stringResource(R.string.allocate_percent_suffix)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(AhaRadius.input),
            modifier = Modifier.weight(PERCENT_FIELD_WEIGHT).semantics { contentDescription = row.goal.name },
        )
    }
}

private const val PERCENT_FIELD_WEIGHT = 0.5f
