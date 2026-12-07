package com.aha.wealth.presentation.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.domain.transaction.ObserveTransactionsUseCase
import com.aha.wealth.domain.transaction.TransactionHistory
import com.aha.wealth.domain.transaction.TransactionPeriod
import com.aha.wealth.domain.transaction.TransactionQuery
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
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
    ) : HistoryUiState
}

/** H-S1: the transactions of a period, searched and filtered. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val observeTransactions: ObserveTransactionsUseCase,
) : ViewModel() {
    private val _search = MutableStateFlow("")

    /** The search as typed, shown at once; the list follows it [SEARCH_DELAY_MS] later. */
    val search: StateFlow<String> = _search.asStateFlow()

    private val query = MutableStateFlow(TransactionQuery())
    private var pendingSearch: Job? = null

    val uiState: StateFlow<HistoryUiState> =
        query
            .flatMapLatest { asked -> observeTransactions(asked).map { HistoryUiState.Loaded(it, asked) } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState.Loading)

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

    /** "Xoá tìm kiếm và bộ lọc": no search, no filter, no asset chip, back to "3 tháng". */
    fun clearAll() {
        pendingSearch?.cancel()
        _search.value = ""
        query.value = TransactionQuery()
    }

    private companion object {
        const val SEARCH_DELAY_MS = 300L
    }
}
