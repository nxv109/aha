package com.aha.wealth.presentation.history

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun HistoryRoute(
    onEditTransaction: (transactionId: String) -> Unit,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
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
        ),
        canceled = canceled,
    )
}
