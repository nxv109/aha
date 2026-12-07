package com.aha.wealth.presentation.history.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.domain.report.CashFlowReport
import com.aha.wealth.domain.report.ObserveCashFlowReportUseCase
import com.aha.wealth.domain.report.ReportPeriod
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** H-S2; a null report is still loading. */
data class ReportsUiState(
    val cashFlow: CashFlowReport? = null,
)

/** H-S2: the cash flow of the chosen period. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ReportsViewModel @Inject constructor(
    private val observeCashFlow: ObserveCashFlowReportUseCase,
) : ViewModel() {
    private val period = MutableStateFlow(ReportPeriod.SIX_MONTHS)

    val uiState: StateFlow<ReportsUiState> =
        period
            .flatMapLatest { observeCashFlow(it) }
            .map { ReportsUiState(cashFlow = it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportsUiState())

    fun onPeriodChange(period: ReportPeriod) {
        this.period.value = period
    }
}
