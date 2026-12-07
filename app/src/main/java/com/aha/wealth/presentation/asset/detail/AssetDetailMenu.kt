package com.aha.wealth.presentation.asset.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.aha.wealth.R
import com.aha.wealth.domain.asset.AssetDetail
import com.aha.wealth.domain.asset.AssetStatus

@Composable
internal fun AssetDetailMenu(
    detail: AssetDetail,
    actions: AssetDetailActions,
) {
    var expanded by remember { mutableStateOf(false) }

    @Composable
    fun Item(
        label: Int,
        onClick: () -> Unit,
    ) = DropdownMenuItem(
        text = { Text(stringResource(label)) },
        onClick = {
            expanded = false
            onClick()
        },
    )

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.more_options))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Item(R.string.asset_edit) { actions.onEdit(detail.asset.id) }
            if (detail.asset.status == AssetStatus.TRACKED) {
                Item(updateValueLabel(detail.asset.valuationMethod), actions.onUpdateValue)
                Item(R.string.transaction_new_title, actions.onRecordTransaction)
            }
            when (detail.asset.status) {
                AssetStatus.TRACKED -> Item(R.string.asset_stop, actions.onStop)
                AssetStatus.STOPPED -> Item(R.string.asset_reopen_menu, actions.onReopen)
            }
            if (detail.canDelete) Item(R.string.asset_delete, actions.onDelete)
        }
    }
}
