package com.aha.wealth.presentation.asset.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.presentation.history.TransactionDetailSheet
import com.aha.wealth.presentation.transaction.FollowUpDialog
import com.aha.wealth.presentation.transaction.TransactionFollowUpViewModel

/**
 * S7 with its view models: the valuation sheet (S8, S9), the allocation card with G-S6 (F-011), and what follows a
 * transaction TX-S1 just recorded, [recordedTransactionId], with the "Giao dịch" card and its detail sheet (F-013).
 */
@Composable
fun AssetDetailRoute(
    onBack: () -> Unit,
    onOpenPlatform: (platformId: String) -> Unit,
    onEdit: (assetId: String) -> Unit,
    onOpenGoal: (goalId: String) -> Unit = {},
    onCreateGoal: () -> Unit = {},
    onRecordTransaction: (assetId: String) -> Unit = {},
    recordedTransactionId: String? = null,
    onRecordedHandled: () -> Unit = {},
    onEditTransaction: (transactionId: String) -> Unit = {},
    onSeeAllTransactions: (assetId: String) -> Unit = {},
    viewModel: AssetDetailViewModel = hiltViewModel(),
    sheetViewModel: ValuationSheetViewModel = hiltViewModel(),
    allocationsViewModel: AssetAllocationsViewModel = hiltViewModel(),
    followUpViewModel: TransactionFollowUpViewModel = hiltViewModel(),
    transactionsViewModel: AssetTransactionsViewModel = hiltViewModel(),
) {
    val followUp by followUpViewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(recordedTransactionId) {
        recordedTransactionId?.let {
            followUpViewModel.onRecorded(it)
            onRecordedHandled()
        }
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dialog by viewModel.dialog.collectAsStateWithLifecycle()
    val sheet by sheetViewModel.sheet.collectAsStateWithLifecycle()
    val message by sheetViewModel.message.collectAsStateWithLifecycle()
    val allocations by allocationsViewModel.allocations.collectAsStateWithLifecycle()
    val allocationSheet by allocationsViewModel.sheet.collectAsStateWithLifecycle()
    val allocationsSaved by allocationsViewModel.saved.collectAsStateWithLifecycle()
    val transactions by transactionsViewModel.rows.collectAsStateWithLifecycle()
    val transactionCanceled by transactionsViewModel.canceled.collectAsStateWithLifecycle()
    var openTransactionId by rememberSaveable { mutableStateOf<String?>(null) }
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
                onRecordTransaction = { detail?.let { onRecordTransaction(it.asset.id) } },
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
        followUpMessage = followUp.message,
        onFollowUpMessageShown = followUpViewModel::onMessageShown,
        transactionsCard = {
            val rows = transactions
            if (detail != null && rows != null) {
                AssetTransactionsCard(
                    rows,
                    onOpen = { openTransactionId = it },
                ) { onSeeAllTransactions(detail.asset.id) }
            }
        },
        transactionCanceled = transactionCanceled,
        onTransactionCanceledShown = transactionsViewModel::onCanceledShown,
    )
    transactions?.find { it.transaction.id == openTransactionId }?.let { row ->
        TransactionDetailSheet(
            row,
            onEdit = {
                openTransactionId = null
                onEditTransaction(it)
            },
            onCancel = {
                openTransactionId = null
                transactionsViewModel.cancel(it)
            },
            onDismiss = { openTransactionId = null },
        )
    }
    followUp.offer?.let { FollowUpDialog(it, followUpViewModel::confirm, followUpViewModel::dismiss) }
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
