package com.aha.wealth.presentation.asset.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.MoneyText
import com.aha.wealth.domain.asset.AssetListItem
import com.aha.wealth.domain.asset.filter.FilteredAssets
import com.aha.wealth.presentation.platform.list.GroupedRow

@Composable
fun AssetListRoute(
    onAddAsset: () -> Unit,
    onOpenAsset: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AssetListViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AssetListScreen(
        state = state,
        onAddAsset = onAddAsset,
        onOpenAsset = onOpenAsset,
        modifier = modifier,
    )
}

@Composable
fun AssetListScreen(
    state: AssetListUiState,
    onAddAsset: () -> Unit,
    onOpenAsset: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val result = state.result
    Box(modifier = modifier.fillMaxSize()) {
        when {
            result == null -> Unit
            result.overview.isEmpty -> EmptyAssets(onAddAsset)
            else -> AssetList(result.filtered, result.overview.stopped, onOpenAsset)
        }
    }
}

@Composable
private fun AssetList(
    filtered: FilteredAssets,
    stopped: List<AssetListItem>,
    onOpenAsset: (String) -> Unit,
) {
    var stoppedExpanded by rememberSaveable { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = AhaSpace.md, bottom = AhaSize.fab + AhaSpace.xl),
    ) {
        item(key = SUMMARY_KEY) { Summary(filtered) }
        filtered.groups.forEach { group ->
            item(key = "header-${group.categoryId}") { AssetGroupHeader(group) }
            rows(group.items, onOpenAsset)
        }
        if (stopped.isNotEmpty()) {
            item(key = STOPPED_HEADER_KEY) {
                Box(Modifier.padding(top = AhaSpace.lg)) {
                    StoppedHeader(stopped.size, stoppedExpanded) { stoppedExpanded = !stoppedExpanded }
                }
            }
            if (stoppedExpanded) rows(stopped, onOpenAsset)
        }
    }
}

private fun LazyListScope.rows(
    items: List<AssetListItem>,
    onOpenAsset: (String) -> Unit,
) {
    itemsIndexed(items, key = { _, item -> item.asset.id }) { index, item ->
        GroupedRow(index, items.size) { AssetRow(item, onClick = { onOpenAsset(item.asset.id) }) }
    }
}

@Composable
private fun Summary(filtered: FilteredAssets) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.asset_list_count, filtered.count),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        filtered.total?.let { MoneyText(amount = it, style = MaterialTheme.typography.titleMedium) }
    }
}

@Composable
private fun EmptyAssets(onAddAsset: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = AhaSpace.xl),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.lg, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.asset_list_empty_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.asset_list_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onAddAsset) { Text(stringResource(R.string.asset_add_first)) }
    }
}

private const val SUMMARY_KEY = "summary"
private const val STOPPED_HEADER_KEY = "stopped-header"
