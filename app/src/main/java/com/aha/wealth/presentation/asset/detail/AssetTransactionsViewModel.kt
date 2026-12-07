package com.aha.wealth.presentation.asset.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.navigation.AssetRoutes
import com.aha.wealth.domain.transaction.CancelTransactionUseCase
import com.aha.wealth.domain.transaction.ObserveTransactionsUseCase
import com.aha.wealth.domain.transaction.TransactionResult
import com.aha.wealth.domain.transaction.TransactionRow
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** S7's "Giao dịch" card: the asset's latest transactions, as source or target, and canceling one from its sheet. */
@HiltViewModel
class AssetTransactionsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeTransactions: ObserveTransactionsUseCase,
    private val cancelTransaction: CancelTransactionUseCase,
) : ViewModel() {
    private val assetId: String = checkNotNull(savedStateHandle[AssetRoutes.ARG_ID])

    /** Null until the first load. */
    val rows: StateFlow<List<TransactionRow>?> =
        observeTransactions.latestForAsset(assetId).stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _canceled = MutableStateFlow(false)

    /** True once a cancel went through, until "Đã huỷ giao dịch" was shown. */
    val canceled: StateFlow<Boolean> = _canceled.asStateFlow()

    fun cancel(id: String) {
        viewModelScope.launch { if (cancelTransaction(id) is TransactionResult.Saved) _canceled.value = true }
    }

    fun onCanceledShown() {
        _canceled.value = false
    }
}
