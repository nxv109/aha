package com.aha.wealth.presentation.transaction

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.navigation.TransactionRoutes
import com.aha.wealth.domain.asset.AssetCategoryRepository
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.transaction.RecordTransactionUseCase
import com.aha.wealth.domain.transaction.TransactionInput
import com.aha.wealth.domain.transaction.TransactionRepository
import com.aha.wealth.domain.transaction.TransactionResult
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.domain.transaction.UpdateTransactionUseCase
import com.aha.wealth.presentation.asset.detail.amountDigits
import com.aha.wealth.presentation.asset.detail.decimal
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/** TX-S1: records a transaction for the asset S7 passes, or for one picked here. */
@HiltViewModel
class RecordTransactionViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    assets: AssetRepository,
    categories: AssetCategoryRepository,
    transactions: TransactionRepository,
    private val record: RecordTransactionUseCase,
    private val update: UpdateTransactionUseCase,
    clock: Clock,
    zoneId: ZoneId,
) : ViewModel() {
    private val read = TransactionAssets(assets, categories, transactions)
    private val today: LocalDate = Instant.ofEpochMilli(clock.nowMillis()).atZone(zoneId).toLocalDate()

    private val _state =
        MutableStateFlow(RecordTransactionState(TransactionInput(null, today), TransactionInput(null, today), today))
    val state: StateFlow<RecordTransactionState> = _state.asStateFlow()

    init {
        val editingId = savedStateHandle.get<String>(TransactionRoutes.ARG_ID)
        if (editingId != null) {
            _state.update { it.copy(loading = true, assetLocked = true, editingId = editingId) }
            viewModelScope.launch {
                val loaded = read.edit(editingId, _state.value)
                _state.update { loaded ?: it.copy(loading = false, exitRequested = true) }
            }
        }
        val assetId = savedStateHandle.get<String>(TransactionRoutes.ARG_ASSET_ID)
        if (editingId == null && assetId == null) _state.update { it.copy(step = RecordStep.CHOOSE) }
        assetId?.takeIf { editingId == null }?.let { id ->
            _state.update { it.copy(loading = true, assetLocked = true) }
            viewModelScope.launch {
                val chosen = read.chosen(id)
                _state.update {
                    it.copy(
                        asset = chosen,
                        initialAssetId = chosen?.asset?.id,
                        costBase = chosen?.asset?.costBasis,
                        loading = false,
                    )
                }
            }
        }
    }

    /** TX-S0: the picked asset opens TX-S1; another asset drops a type it does not take and a target that is now itself. */
    fun onAssetPicked(assetId: String) {
        viewModelScope.launch {
            val chosen = read.chosen(assetId) ?: return@launch
            _state.update { state ->
                val picked = state.copy(asset = chosen, costBase = chosen.asset.costBasis, step = RecordStep.DETAILS)
                val type = state.draft.type?.takeIf { it in picked.types }
                val target = state.target?.takeIf { it.id != assetId }
                picked.copy(target = target).withDraft(state.draft.copy(type = type, counterAssetId = target?.id))
            }
        }
    }

    fun onTargetPicked(assetId: String) {
        viewModelScope.launch {
            val chosen = read.target(assetId) ?: return@launch
            _state.update { it.copy(target = chosen).withDraft(it.draft.copy(counterAssetId = chosen.id)) }
        }
    }

    fun onTypeChange(type: TransactionType) = edit { copy(type = type) }

    fun onDateChange(date: LocalDate) = edit { copy(date = date) }

    fun onQuantityChange(text: String) = edit { copy(quantity = text.decimal()) }

    fun onUnitPriceChange(text: String) = edit { copy(unitPrice = text.amountDigits()) }

    fun onFeeChange(text: String) = edit { copy(fee = text.amountDigits()) }

    fun onAmountChange(text: String) = edit { copy(amount = text.amountDigits()) }

    fun onExternalMoneyChange(on: Boolean) = edit { copy(externalMoney = on) }

    fun onNoteChange(text: String) = edit { copy(note = text) }

    fun save() {
        val state = _state.value
        if (state.saving) return
        val chosen = state.asset
        if (chosen == null) {
            _state.update { it.copy(errors = it.validate(), attempted = true) }
            return
        }
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            val editingId = state.editingId
            val result =
                if (editingId == null) {
                    record(chosen.asset.id, state.draft, state.applyFollowUp)
                } else {
                    update(editingId, state.draft)
                }
            when (result) {
                is TransactionResult.Saved -> {
                    val saved =
                        TransactionSaved(
                            result.transaction,
                            chosen.asset,
                            edited = state.isEdit,
                            result.valuation,
                        )
                    _state.update { it.copy(saving = false, saved = saved) }
                }

                is TransactionResult.Invalid -> {
                    _state.update {
                        it.copy(saving = false, errors = result.errors, attempted = true, step = RecordStep.DETAILS)
                    }
                }

                else -> {
                    // The asset is gone, or the transaction was canceled meanwhile (T8).
                    _state.update { it.copy(saving = false, exitRequested = true) }
                }
            }
        }
    }

    /** "Xem trước tác động": TX-S1's checks, then TX-S2 with T7's suggestion switched off. */
    fun preview() {
        val state = _state.value
        val chosen = state.asset
        val errors = state.validate()
        if (chosen == null || errors.isNotEmpty()) {
            _state.update { it.copy(errors = errors, attempted = true) }
            return
        }
        viewModelScope.launch {
            val followUp = record.followUpFor(chosen.asset.id, state.draft)
            _state.update { it.copy(step = RecordStep.PREVIEW, followUp = followUp, applyFollowUp = false) }
        }
    }

    fun onApplyFollowUpChange(on: Boolean) = _state.update { it.copy(applyFollowUp = on) }

    /** "Đổi" on TX-S1: back to TX-S0, keeping what was typed. */
    fun changeAsset() = _state.update { it.copy(step = RecordStep.CHOOSE) }

    /** Back keeps what was typed: TX-S2 → TX-S1 → TX-S0 (when the asset was picked there); else it leaves the flow. */
    fun back() {
        val state = _state.value
        when {
            state.step == RecordStep.PREVIEW -> _state.update { it.copy(step = RecordStep.DETAILS) }
            state.step == RecordStep.DETAILS && !state.assetLocked -> changeAsset()
            else -> requestClose()
        }
    }

    fun requestClose() =
        _state.update { if (it.isDirty) it.copy(showDiscard = true) else it.copy(exitRequested = true) }

    fun confirmDiscard() = _state.update { it.copy(showDiscard = false, exitRequested = true) }

    fun dismissDiscard() = _state.update { it.copy(showDiscard = false) }

    private fun edit(change: TransactionInput.() -> TransactionInput) =
        _state.update { it.withDraft(it.draft.change()) }
}
