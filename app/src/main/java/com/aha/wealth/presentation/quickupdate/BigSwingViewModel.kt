package com.aha.wealth.presentation.quickupdate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.domain.quickupdate.BigSwing
import com.aha.wealth.domain.quickupdate.RecordSwingAsCashFlowUseCase
import com.aha.wealth.domain.transaction.CancelTransactionUseCase
import com.aha.wealth.domain.transaction.TransactionResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/** What the owner answered for one big swing; no entry means it is still asked. */
sealed interface SwingStatus {
    data class Recorded(
        val transactionId: String,
    ) : SwingStatus

    data object Dismissed : SwingStatus
}

/** S9's "Giá trị thay đổi lớn" (F-022): each swing recorded as cash flow, undone, or dismissed, by asset id. */
@HiltViewModel
class BigSwingViewModel @Inject constructor(
    private val recordSwing: RecordSwingAsCashFlowUseCase,
    private val cancelTransaction: CancelTransactionUseCase,
) : ViewModel() {
    private val _statuses = MutableStateFlow<Map<String, SwingStatus>>(emptyMap())
    val statuses: StateFlow<Map<String, SwingStatus>> = _statuses.asStateFlow()

    fun record(
        quickUpdateDate: LocalDate,
        swing: BigSwing,
    ) {
        if (swing.assetId in _statuses.value) return
        viewModelScope.launch {
            val result = recordSwing(quickUpdateDate, swing)
            if (result is TransactionResult.Saved) {
                _statuses.update { it + (swing.assetId to SwingStatus.Recorded(result.transaction.id)) }
            }
        }
    }

    /** "Hoàn tác": cancels the recorded transaction (T9, without asking) and asks again. */
    fun undo(assetId: String) {
        val recorded = _statuses.value[assetId] as? SwingStatus.Recorded ?: return
        viewModelScope.launch {
            cancelTransaction(recorded.transactionId)
            _statuses.update { it - assetId }
        }
    }

    fun dismiss(assetId: String) = _statuses.update { it + (assetId to SwingStatus.Dismissed) }
}
