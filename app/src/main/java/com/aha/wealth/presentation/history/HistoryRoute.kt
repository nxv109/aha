package com.aha.wealth.presentation.history

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** H-S1; [showAssetId] comes from S7's "Xem tất cả" and is handed back through [onAssetShown] once applied. */
@Composable
fun HistoryRoute(
    onEditTransaction: (transactionId: String) -> Unit,
    showAssetId: String? = null,
    onAssetShown: () -> Unit = {},
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    LaunchedEffect(showAssetId) {
        showAssetId?.let {
            viewModel.showAsset(it)
            onAssetShown()
        }
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val search by viewModel.search.collectAsStateWithLifecycle()
    val canceled by viewModel.canceled.collectAsStateWithLifecycle()
    HistoryScreen(
        state,
        search,
        HistoryActions(
            onSearchChange = viewModel::onSearchChange,
            onPeriodChange = viewModel::onPeriodChange,
            onClearAll = viewModel::clearAll,
            filter =
                TransactionFilterActions(
                    onTypeChange = viewModel::onTypeChange,
                    onPlatformChange = viewModel::onPlatformChange,
                    onReset = viewModel::resetFilters,
                ),
            onEdit = onEditTransaction,
            onCancel = viewModel::cancel,
            onCanceledShown = viewModel::onCanceledShown,
            onClearAsset = viewModel::clearAsset,
        ),
        canceled = canceled,
    )
}
