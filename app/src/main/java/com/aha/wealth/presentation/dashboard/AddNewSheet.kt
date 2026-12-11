package com.aha.wealth.presentation.dashboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTheme

/** S0's "Thêm mới": a new asset (S5) or a transaction of an asset already tracked (TX-S1, F-013). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddNewSheet(
    onAddAsset: () -> Unit,
    onRecordTransaction: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = AhaRadius.bottomSheet, topEnd = AhaRadius.bottomSheet),
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = AhaTheme.extendedColors.modalScrim,
    ) {
        AddNewContent(onAddAsset, onRecordTransaction)
    }
}

@Composable
internal fun AddNewContent(
    onAddAsset: () -> Unit,
    onRecordTransaction: () -> Unit,
) {
    Column(modifier = Modifier.padding(bottom = AhaSpace.lg)) {
        Text(
            text = stringResource(R.string.add_new),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = AhaSpace.screenPadding).semantics { heading() },
        )
        Choice(R.string.asset_add, R.string.add_new_asset_hint, onAddAsset)
        Choice(R.string.transaction_new_title, R.string.add_new_transaction_hint, onRecordTransaction)
    }
}

@Composable
private fun Choice(
    title: Int,
    hint: Int,
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(stringResource(title)) },
        supportingContent = { Text(stringResource(hint)) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick),
    )
}
