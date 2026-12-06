package com.aha.wealth.presentation.goal.allocation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.goal.AllocationChoice

class EditAllocationActions(
    val onPercentChange: (String) -> Unit = {},
    val onSave: () -> Unit = {},
    val onRemove: () -> Unit = {},
    val onClose: () -> Unit = {},
)

/** G-S5 in its sheet. */
@Composable
fun EditAllocationSheet(
    choice: AllocationChoice,
    state: EditAllocationState,
    actions: EditAllocationActions,
) {
    AllocationSheet(actions.onClose) { EditAllocationSheetContent(choice, state, actions) }
}

/** G-S5: the asset's name, the goal's percent of it, "Lưu" and "Gỡ phân bổ" (no confirmation: easy to redo). */
@Composable
fun EditAllocationSheetContent(
    choice: AllocationChoice,
    state: EditAllocationState,
    actions: EditAllocationActions,
) {
    AllocationSheetColumn(choice.asset.name) {
        PercentField(
            value = state.percent,
            onValueChange = actions.onPercentChange,
            error = state.error?.message(),
            approx = choice.amountOf(state.percent),
            note =
                if (choice.asset.status == AssetStatus.STOPPED) {
                    stringResource(R.string.allocation_stopped_note)
                } else {
                    stringResource(R.string.allocation_free_more, choice.free - choice.asset.percent)
                },
        )
        Button(onClick = actions.onSave, modifier = Modifier.fillMaxWidth().padding(top = AhaSpace.sm)) {
            Text(stringResource(R.string.allocation_save))
        }
        TextButton(
            onClick = actions.onRemove,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.allocation_remove))
        }
    }
}
