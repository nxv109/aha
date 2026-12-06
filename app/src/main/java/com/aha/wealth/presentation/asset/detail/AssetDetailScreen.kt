package com.aha.wealth.presentation.asset.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTopAppBar
import com.aha.wealth.domain.asset.AssetDetail
import com.aha.wealth.domain.asset.AssetStatus

class AssetDetailActions(
    val onBack: () -> Unit,
    val onOpenPlatform: (platformId: String) -> Unit,
    val onEdit: (assetId: String) -> Unit,
    val onStop: () -> Unit,
    val onConfirmStop: () -> Unit,
    val onReopen: () -> Unit,
    val onDelete: () -> Unit,
    val onConfirmDelete: () -> Unit,
    val onDismissDialog: () -> Unit,
)

@Composable
fun AssetDetailRoute(
    onBack: () -> Unit,
    onOpenPlatform: (platformId: String) -> Unit,
    onEdit: (assetId: String) -> Unit,
    viewModel: AssetDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dialog by viewModel.dialog.collectAsStateWithLifecycle()
    val missing = state == AssetDetailUiState.Missing
    LaunchedEffect(missing) { if (missing) onBack() }
    AssetDetailScreen(
        state = state,
        dialog = dialog,
        actions =
            AssetDetailActions(
                onBack = onBack,
                onOpenPlatform = onOpenPlatform,
                onEdit = onEdit,
                onStop = viewModel::requestStop,
                onConfirmStop = viewModel::confirmStop,
                onReopen = viewModel::reopen,
                onDelete = viewModel::requestDelete,
                onConfirmDelete = viewModel::confirmDelete,
                onDismissDialog = viewModel::dismissDialog,
            ),
    )
}

@Composable
fun AssetDetailScreen(
    state: AssetDetailUiState,
    actions: AssetDetailActions,
    modifier: Modifier = Modifier,
    dialog: AssetDetailDialog? = null,
) {
    Column(modifier = modifier.fillMaxSize()) {
        AhaTopAppBar(
            title = "",
            onBack = actions.onBack,
            actions = { if (state is AssetDetailUiState.Loaded) AssetDetailMenu(state.detail, actions) },
        )
        if (state is AssetDetailUiState.Loaded) {
            AssetDetailContent(state.detail, actions)
            AssetDetailDialogHost(dialog, state.detail, actions)
        }
    }
}

@Composable
private fun AssetDetailContent(
    detail: AssetDetail,
    actions: AssetDetailActions,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = AhaSpace.screenPadding, end = AhaSpace.screenPadding, bottom = AhaSpace.xxl),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.md),
    ) {
        if (detail.asset.status == AssetStatus.STOPPED) StoppedBanner(actions.onReopen)
        AssetHeader(detail)
        AssetStats(detail)
        ValuationHistory(detail)
        AssetInfo(detail, actions.onOpenPlatform)
    }
}
