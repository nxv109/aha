package com.aha.wealth.presentation.goal.allocation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.goal.AllocationChoice
import com.aha.wealth.domain.goal.AllocationChoices
import com.aha.wealth.presentation.goal.MoneySentence

class AllocateActions(
    val onSelect: (String) -> Unit = {},
    val onPercentChange: (String) -> Unit = {},
    val onSave: () -> Unit = {},
    val onClose: () -> Unit = {},
)

/** G-S4 in its sheet. */
@Composable
fun AllocateSheet(
    choices: AllocationChoices,
    state: AllocateSheetState,
    actions: AllocateActions,
) {
    AllocationSheet(actions.onClose) { AllocateSheetContent(choices, state, actions) }
}

/** G-S4: "Phân bổ vào {tên mục tiêu}", one asset picked from those with room left, and its percent. */
@Composable
fun AllocateSheetContent(
    choices: AllocationChoices,
    state: AllocateSheetState,
    actions: AllocateActions,
) {
    AllocationSheetColumn(stringResource(R.string.allocate_title, choices.goal.name)) {
        Text(
            stringResource(R.string.allocate_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val candidates = choices.candidates
        if (candidates.isEmpty()) {
            Text(stringResource(R.string.allocate_empty), style = MaterialTheme.typography.bodyLarge)
            return@AllocationSheetColumn
        }
        Column(Modifier.selectableGroup()) {
            candidates.forEach { CandidateRow(it, it.asset.assetId == state.selectedId, actions.onSelect) }
        }
        if (state.assetMissing) {
            Text(
                stringResource(R.string.allocate_error_asset),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        val selected = state.selectedId?.let(choices::of)
        PercentField(
            value = state.percent,
            onValueChange = actions.onPercentChange,
            error = state.error?.message(),
            approx = selected?.amountOf(state.percent),
        )
        Button(onClick = actions.onSave, modifier = Modifier.fillMaxWidth().padding(top = AhaSpace.sm)) {
            Text(stringResource(R.string.allocate_action))
        }
    }
}

/** "{tên}" over "{nền tảng} · Còn trống {p}% · ≈ {x}"; the amount is masked while amounts are hidden. */
@Composable
private fun CandidateRow(
    choice: AllocationChoice,
    selected: Boolean,
    onSelect: (String) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = AhaSize.touchTarget)
                .selectable(selected = selected, role = Role.RadioButton) { onSelect(choice.asset.assetId) }
                .padding(vertical = AhaSpace.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AhaSpace.md),
    ) {
        RadioButton(selected = selected, onClick = null)
        Column(Modifier.weight(1f)) {
            Text(choice.asset.name, style = MaterialTheme.typography.bodyLarge)
            MoneySentence(
                R.string.allocate_row,
                choice.asset.platformName,
                choice.free,
                choice.freeAmount,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
