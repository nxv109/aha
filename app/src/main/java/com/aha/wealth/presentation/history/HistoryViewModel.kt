package com.aha.wealth.presentation.history

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.transaction.CancelTransactionUseCase
import com.aha.wealth.domain.transaction.ObserveTransactionsUseCase
import com.aha.wealth.domain.transaction.TransactionHistory
import com.aha.wealth.domain.transaction.TransactionPeriod
import com.aha.wealth.domain.transaction.TransactionQuery
import com.aha.wealth.domain.transaction.TransactionResult
import com.aha.wealth.domain.transaction.TransactionType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface HistoryUiState {
    data object Loading : HistoryUiState

    /** [query] is what [history] answers, the typed search included once it settled. */
    data class Loaded(
        val history: TransactionHistory,
        val query: TransactionQuery,
        /** The name on the "Tài sản: {tên}" chip, while [TransactionQuery.assetId] is set. */
        val assetName: String? = null,
    ) : HistoryUiState
}

/** H-S1: the transactions of a period, searched and filtered. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val observeTransactions: ObserveTransactionsUseCase,
    private val cancelTransaction: CancelTransactionUseCase,
    private val assets: AssetRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    /** "Giao dịch" | "Báo cáo", kept across process death. */
    val section: StateFlow<HistorySection> = savedStateHandle.getStateFlow(SECTION_KEY, HistorySection.TRANSACTIONS)

    fun onSectionChange(section: HistorySection) {
        savedStateHandle[SECTION_KEY] = section
    }

    private val _search = MutableStateFlow("")

    /** The search as typed, shown at once; the list follows it [SEARCH_DELAY_MS] later. */
    val search: StateFlow<String> = _search.asStateFlow()

    private val query = MutableStateFlow(TransactionQuery())
    private var pendingSearch: Job? = null

    val uiState: StateFlow<HistoryUiState> =
        query
            .flatMapLatest { asked ->
                combine(observeTransactions(asked), assetName(asked.assetId)) { history, name ->
                    HistoryUiState.Loaded(history, asked, name)
                }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState.Loading)

    fun onSearchChange(text: String) {
        _search.value = text
        pendingSearch?.cancel()
        pendingSearch =
            viewModelScope.launch {
                delay(SEARCH_DELAY_MS)
                query.update { it.copy(text = text) }
            }
    }

    fun onPeriodChange(period: TransactionPeriod) = query.update { it.copy(period = period) }

    fun onTypeChange(type: TransactionType?) = query.update { it.copy(type = type) }

    fun onPlatformChange(platformId: String?) = query.update { it.copy(platformId = platformId) }

    /** The filter sheet's "Đặt lại": type and platform only; the search, period and asset chip stay. */
    fun resetFilters() = query.update { it.copy(type = null, platformId = null) }

    /** S7's "Xem tất cả": the asset's transactions over every period, with its chip. */
    fun showAsset(assetId: String) {
        pendingSearch?.cancel()
        _search.value = ""
        query.value = TransactionQuery(period = TransactionPeriod.ALL, assetId = assetId)
    }

    fun clearAsset() = query.update { it.copy(assetId = null) }

    private fun assetName(assetId: String?): Flow<String?> =
        assetId?.let { id -> assets.observeById(id).map { it?.asset?.name } } ?: flowOf(null)

    private val _canceled = MutableStateFlow(false)

    /** True once a cancel went through, until the snackbar "Đã huỷ giao dịch" was shown. */
    val canceled: StateFlow<Boolean> = _canceled.asStateFlow()

    fun cancel(id: String) {
        viewModelScope.launch { if (cancelTransaction(id) is TransactionResult.Saved) _canceled.value = true }
    }

    fun onCanceledShown() {
        _canceled.value = false
    }

    /** "Xoá tìm kiếm và bộ lọc": no search, no filter, no asset chip, back to "3 tháng". */
    fun clearAll() {
        pendingSearch?.cancel()
        _search.value = ""
        query.value = TransactionQuery()
    }

    private companion object {
        const val SEARCH_DELAY_MS = 300L
        const val SECTION_KEY = "historySection"
    }
}

/** The "Lọc · {N}" count: the filter sheet's choices in use. */
val TransactionQuery.filterCount: Int
    get() = listOfNotNull(type, platformId).size
