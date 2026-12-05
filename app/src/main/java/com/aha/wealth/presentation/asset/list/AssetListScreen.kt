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
import com.aha.wealth.domain.asset.AssetOverview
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
        onToggleStopped = viewModel::toggleStopped,
        onOpenAsset = onOpenAsset,
        modifier = modifier,
    )
}

@Composable
fun AssetListScreen(
    state: AssetListUiState,
    onAddAsset: () -> Unit,
    onToggleStopped: () -> Unit,
    onOpenAsset: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val overview = state.overview
    Box(modifier = modifier.fillMaxSize()) {
        when {
            overview == null -> Unit
            overview.isEmpty -> EmptyAssets(onAddAsset)
            else -> AssetList(overview, state.stoppedExpanded, onToggleStopped, onOpenAsset)
        }
    }
}

@Composable
private fun AssetList(
    overview: AssetOverview,
    stoppedExpanded: Boolean,
    onToggleStopped: () -> Unit,
    onOpenAsset: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = AhaSpace.md, bottom = AhaSize.fab + AhaSpace.xl),
    ) {
        item(key = SUMMARY_KEY) { Summary(overview) }
        overview.groups.forEach { group ->
            item(key = "header-${group.categoryId}") { AssetGroupHeader(group) }
            rows(group.items, onOpenAsset)
        }
        if (overview.stopped.isNotEmpty()) {
            item(key = STOPPED_HEADER_KEY) {
                Box(Modifier.padding(top = AhaSpace.lg)) {
                    StoppedHeader(overview.stopped.size, stoppedExpanded, onToggleStopped)
                }
            }
            if (stoppedExpanded) rows(overview.stopped, onOpenAsset)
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
private fun Summary(overview: AssetOverview) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.asset_list_count, overview.trackedCount),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        MoneyText(amount = overview.total, style = MaterialTheme.typography.titleMedium)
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
