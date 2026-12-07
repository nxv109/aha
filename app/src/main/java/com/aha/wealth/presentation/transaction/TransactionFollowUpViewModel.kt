package com.aha.wealth.presentation.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.domain.asset.AddValuationUseCase
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.asset.ValuationInput
import com.aha.wealth.domain.asset.ValuationResult
import com.aha.wealth.domain.transaction.FollowUpValuation
import com.aha.wealth.domain.transaction.TransactionRepository
import com.aha.wealth.domain.transaction.TransactionType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import javax.inject.Inject

/** What the screen TX-S1 returns to says once. */
sealed interface FollowUpMessage {
    /** "Đã ghi {loại} · {tài sản}". */
    data class Recorded(
        val type: TransactionType,
        val assetName: String,
    ) : FollowUpMessage

    /** "Đã lưu giá trị {giá trị} ngày dd/MM/yyyy", as F-006 says it. */
    data class ValuationSaved(
        val value: BigDecimal,
        val date: LocalDate,
    ) : FollowUpMessage
}

/** T7's offer for the asset a new transaction was recorded on. */
data class FollowUpOffer(
    val assetId: String,
    val unit: AssetUnit?,
    val valuation: FollowUpValuation,
)

data class FollowUpState(
    val message: FollowUpMessage? = null,
    val offer: FollowUpOffer? = null,
)

/** After TX-S1 records a transaction: its snackbar, then T7's one-tap valuation. Nothing is added without the tap (D-1). */
@HiltViewModel
class TransactionFollowUpViewModel @Inject constructor(
    private val transactions: TransactionRepository,
    private val assets: AssetRepository,
    private val addValuation: AddValuationUseCase,
) : ViewModel() {
    private val _state = MutableStateFlow(FollowUpState())
    val state: StateFlow<FollowUpState> = _state.asStateFlow()

    fun onRecorded(transactionId: String) {
        viewModelScope.launch {
            val tx = transactions.get(transactionId) ?: return@launch
            val (asset, current) = assets.observeById(tx.assetId).first() ?: return@launch
            _state.value =
                FollowUpState(
                    message = FollowUpMessage.Recorded(tx.type, asset.name),
                    offer = FollowUpValuation.of(tx, current)?.let { FollowUpOffer(asset.id, asset.unit, it) },
                )
        }
    }

    /** "Cập nhật": adds the suggested valuation through F-006, on the transaction's day (V1, V2). */
    fun confirm() {
        val offer = _state.value.offer ?: return
        _state.update { it.copy(offer = null) }
        viewModelScope.launch {
            val result = addValuation(offer.assetId, offer.valuation.toInput())
            if (result is ValuationResult.Saved) {
                val saved = result.valuation
                _state.update { it.copy(message = FollowUpMessage.ValuationSaved(saved.value, saved.valuationDate)) }
            }
        }
    }

    fun dismiss() = _state.update { it.copy(offer = null) }

    fun onMessageShown() = _state.update { it.copy(message = null) }

    private fun FollowUpValuation.toInput(): ValuationInput =
        when (this) {
            is FollowUpValuation.Quantity -> {
                ValuationInput(
                    quantity = quantity.stripTrailingZeros().toPlainString().replace('.', ','),
                    unitPrice = unitPrice.toPlainString(),
                    amount = "",
                    date = date,
                )
            }

            is FollowUpValuation.Value -> {
                ValuationInput(quantity = "", unitPrice = "", amount = value.toPlainString(), date = date)
            }
        }
}
