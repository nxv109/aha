package com.aha.wealth.presentation.transaction

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.aha.wealth.R
import com.aha.wealth.core.common.TextSearch
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.core.designsystem.MoneyText
import com.aha.wealth.domain.asset.AssetListItem

/** TX-S1's asset sheet (from S0) and its "Chuyển đến" sheet: a search over [items], tracked assets only. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetPickerSheet(
    title: String,
    items: List<AssetListItem>,
    onPick: (assetId: String) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = AhaRadius.bottomSheet, topEnd = AhaRadius.bottomSheet),
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = AhaTheme.extendedColors.modalScrim,
    ) {
        AssetPickerContent(title, items, onPick)
    }
}

/** Matches without case or diacritics on the asset's and its platform's names (F-015's search). */
@Composable
internal fun AssetPickerContent(
    title: String,
    items: List<AssetListItem>,
    onPick: (assetId: String) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = items.filter { TextSearch.matches(query, it.asset.name, it.platformName) }
    Column(
        modifier = Modifier.fillMaxWidth().imePadding().padding(bottom = AhaSpace.lg),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.sm),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = AhaSpace.screenPadding).semantics { heading() },
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(R.string.transaction_asset_picker_search)) },
            singleLine = true,
            shape = RoundedCornerShape(AhaRadius.input),
            modifier = Modifier.fillMaxWidth().padding(horizontal = AhaSpace.screenPadding),
        )
        if (shown.isEmpty()) {
            Text(
                text = stringResource(R.string.transaction_asset_picker_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = AhaSpace.screenPadding, vertical = AhaSpace.lg),
            )
        }
        LazyColumn {
            items(shown, key = { it.asset.id }) { item ->
                ListItem(
                    headlineContent = { Text(item.asset.name) },
                    supportingContent = { Text(item.platformName) },
                    trailingContent = { MoneyText(item.current.value, style = MaterialTheme.typography.bodyMedium) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { onPick(item.asset.id) },
                )
            }
        }
    }
}
