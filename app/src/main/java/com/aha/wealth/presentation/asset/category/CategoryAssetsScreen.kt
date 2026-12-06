package com.aha.wealth.presentation.asset.category

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTopAppBar
import com.aha.wealth.core.designsystem.AmountLarge
import com.aha.wealth.core.designsystem.MoneyText
import com.aha.wealth.domain.asset.AssetGroup
import com.aha.wealth.presentation.asset.AssetFormat
import com.aha.wealth.presentation.asset.label
import com.aha.wealth.presentation.asset.list.AssetRow
import com.aha.wealth.presentation.platform.list.GroupedRow
import java.math.BigDecimal

@Composable
fun CategoryAssetsRoute(
    onBack: () -> Unit,
    onOpenAsset: (String) -> Unit,
    viewModel: CategoryAssetsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CategoryAssetsScreen(state = state, onBack = onBack, onOpenAsset = onOpenAsset)
}

/** S8 of F-007: a group's total and share, then its tracked assets largest first; no stopped ones, no add button. */
@Composable
fun CategoryAssetsScreen(
    state: CategoryAssetsUiState,
    onBack: () -> Unit,
    onOpenAsset: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        when (state) {
            CategoryAssetsUiState.Loading -> {
                AhaTopAppBar(title = "", onBack = onBack)
            }

            is CategoryAssetsUiState.Loaded -> {
                AhaTopAppBar(title = state.category.label(), onBack = onBack)
                GroupAssets(state.group, onOpenAsset)
            }
        }
    }
}

@Composable
private fun GroupAssets(
    group: AssetGroup?,
    onOpenAsset: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = AhaSpace.screenPadding, vertical = AhaSpace.sm),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.xxs),
    ) {
        item(key = HEADER_KEY) { Header(group) }
        if (group == null) {
            item(key = NONE_KEY) {
                Text(
                    text = stringResource(R.string.category_assets_none),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = AhaSpace.lg),
                )
            }
        } else {
            itemsIndexed(group.items, key = { _, item -> item.asset.id }) { index, item ->
                GroupedRow(index, group.items.size) { AssetRow(item, onClick = { onOpenAsset(item.asset.id) }) }
            }
        }
    }
}

@Composable
private fun Header(group: AssetGroup?) {
    Column(
        modifier = Modifier.padding(bottom = AhaSpace.lg).semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(AhaSpace.xs),
    ) {
        MoneyText(amount = group?.total ?: BigDecimal.ZERO, style = AmountLarge)
        val percent = group?.sharePercent
        if (group != null && percent != null) {
            Text(
                text = stringResource(R.string.category_assets_summary, group.items.size, AssetFormat.percent(percent)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private const val HEADER_KEY = "header"
private const val NONE_KEY = "none"
