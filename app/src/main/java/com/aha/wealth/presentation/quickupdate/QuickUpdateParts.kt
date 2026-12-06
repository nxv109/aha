package com.aha.wealth.presentation.quickupdate

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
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
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.presentation.asset.AssetFormat
import com.aha.wealth.presentation.asset.form.ValuationDatePicker
import java.time.LocalDate

/** U9: "Lưu (n)" stays at the bottom and is off while nothing is edited or unchanged. */
@Composable
internal fun SaveBar(
    count: Int,
    onSave: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Button(
            onClick = onSave,
            enabled = count > 0,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AhaSpace.screenPadding, vertical = AhaSpace.md)
                    .height(AhaSize.buttonHeight),
        ) {
            Text(stringResource(R.string.quick_update_save, count))
        }
    }
}

@Composable
internal fun UpdateDateHeader(
    state: QuickUpdateUiState.Editing,
    onDateChange: (LocalDate) -> Unit,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    Column(modifier = Modifier.padding(vertical = AhaSpace.sm)) {
        Text(
            text = stringResource(R.string.quick_update_date, AssetFormat.date(state.date)),
            style = MaterialTheme.typography.titleMedium,
            modifier =
                Modifier.clickable(onClickLabel = stringResource(R.string.quick_update_pick_date)) {
                    picking = true
                },
        )
        Text(
            text = stringResource(R.string.quick_update_source),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.quick_update_progress, state.progress.done, state.progress.total),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(top = AhaSpace.sm),
        )
    }
    if (picking) {
        ValuationDatePicker(
            date = state.date,
            today = state.today,
            onPick = onDateChange,
            onDismiss = { picking = false },
        )
    }
}
