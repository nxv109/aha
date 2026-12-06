package com.aha.wealth.presentation.asset.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** S7 with its view models: the valuation sheet (S8, S9) and the allocation card with G-S6 (F-011). */
@Composable
fun AssetDetailRoute(
    onBack: () -> Unit,
    onOpenPlatform: (platformId: String) -> Unit,
    onEdit: (assetId: String) -> Unit,
    onOpenGoal: (goalId: String) -> Unit = {},
    onCreateGoal: () -> Unit = {},
    viewModel: AssetDetailViewModel = hiltViewModel(),
    sheetViewModel: ValuationSheetViewModel = hiltViewModel(),
    allocationsViewModel: AssetAllocationsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dialog by viewModel.dialog.collectAsStateWithLifecycle()
    val sheet by sheetViewModel.sheet.collectAsStateWithLifecycle()
    val message by sheetViewModel.message.collectAsStateWithLifecycle()
    val allocations by allocationsViewModel.allocations.collectAsStateWithLifecycle()
    val allocationSheet by allocationsViewModel.sheet.collectAsStateWithLifecycle()
    val allocationsSaved by allocationsViewModel.saved.collectAsStateWithLifecycle()
    val detail = (state as? AssetDetailUiState.Loaded)?.detail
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
                onUpdateValue = sheetViewModel::openAdd,
                onOpenValuation = sheetViewModel::openEdit,
            ),
        message = message,
        onMessageShown = sheetViewModel::onMessageShown,
        sheet = sheet,
        sheetActions =
            ValuationSheetActions(
                onQuantityChange = sheetViewModel::onQuantityChange,
                onUnitPriceChange = sheetViewModel::onUnitPriceChange,
                onAmountChange = sheetViewModel::onAmountChange,
                onDateChange = sheetViewModel::onDateChange,
                onSave = sheetViewModel::save,
                onRequestClose = sheetViewModel::requestClose,
                onConfirmDiscard = sheetViewModel::confirmDiscard,
                onDismissDiscard = sheetViewModel::dismissDiscard,
                onDelete = sheetViewModel::requestDelete,
                onConfirmDelete = sheetViewModel::confirmDelete,
                onDismissDelete = sheetViewModel::dismissDelete,
            ),
        allocationCard = {
            val split = allocations
            if (detail != null && split != null) {
                val status = detail.asset.status
                AssetAllocationCard(
                    split,
                    status,
                    onEdit = { allocationsViewModel.open(status) },
                    onOpenGoal = onOpenGoal,
                )
            }
        },
        allocationsSaved = allocationsSaved,
        onAllocationsSavedShown = allocationsViewModel::onSavedShown,
    )
    val open = allocationSheet
    if (detail != null && open != null) {
        AssetAllocationsSheet(
            assetName = detail.asset.name,
            state = open,
            actions =
                AssetAllocationsActions(
                    onPercentChange = allocationsViewModel::onPercentChange,
                    onSave = allocationsViewModel::save,
                    onCreateGoal = {
                        allocationsViewModel.close()
                        onCreateGoal()
                    },
                    onClose = allocationsViewModel::close,
                ),
        )
    }
}
