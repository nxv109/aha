package com.aha.wealth.presentation.settings.stale

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.stale.DefaultStaleThresholds
import com.aha.wealth.domain.stale.StaleThreshold
import com.aha.wealth.presentation.asset.label

/** S5: the group's name, the six values with its default marked, "Huỷ" and "Lưu". */
@Composable
internal fun ThresholdPickerDialog(
    threshold: StaleThreshold,
    onSave: (categoryId: String, days: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by rememberSaveable(threshold.category.id) { mutableIntStateOf(threshold.days) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(threshold.category.label()) },
        text = {
            Column(Modifier.selectableGroup()) {
                DefaultStaleThresholds.ALLOWED.forEach { days ->
                    val label = stringResource(R.string.stale_threshold_days, days)
                    ThresholdOption(
                        text =
                            if (days == threshold.defaultDays) {
                                stringResource(R.string.stale_threshold_default, label)
                            } else {
                                label
                            },
                        selected = days == selected,
                        onClick = { selected = days },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(threshold.category.id, selected) }) {
                Text(stringResource(R.string.stale_threshold_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun ThresholdOption(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = AhaSize.touchTarget)
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AhaSpace.md),
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(text = text, style = MaterialTheme.typography.bodyLarge)
    }
}

/** S6 asks before every group, archived ones included, goes back to its default. */
@Composable
internal fun ResetThresholdsDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.stale_thresholds_reset_title)) },
        text = { Text(stringResource(R.string.stale_thresholds_reset_body)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.stale_thresholds_reset_confirm)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
