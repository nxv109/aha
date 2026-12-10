package com.aha.wealth.presentation.transaction

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.navigation.TransactionRoutes
import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.AssetCategoryRepository
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.transaction.RecordTransactionUseCase
import com.aha.wealth.domain.transaction.TransactionInput
import com.aha.wealth.domain.transaction.TransactionRepository
import com.aha.wealth.domain.transaction.TransactionResult
import com.aha.wealth.domain.transaction.TransactionStatus
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.domain.transaction.UpdateTransactionUseCase
import com.aha.wealth.domain.transaction.costBasisWithout
import com.aha.wealth.presentation.asset.detail.amountDigits
import com.aha.wealth.presentation.asset.detail.decimal
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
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
    private val assets: AssetRepository,
    private val categories: AssetCategoryRepository,
    private val transactions: TransactionRepository,
    private val record: RecordTransactionUseCase,
    private val update: UpdateTransactionUseCase,
    clock: Clock,
    zoneId: ZoneId,
) : ViewModel() {
    private val today: LocalDate = Instant.ofEpochMilli(clock.nowMillis()).atZone(zoneId).toLocalDate()

    private val _state =
        MutableStateFlow(RecordTransactionState(TransactionInput(null, today), TransactionInput(null, today), today))
    val state: StateFlow<RecordTransactionState> = _state.asStateFlow()

    init {
        val editingId = savedStateHandle.get<String>(TransactionRoutes.ARG_ID)
        if (editingId != null) {
            _state.update { it.copy(loading = true, assetLocked = true, editingId = editingId) }
            viewModelScope.launch { loadEdit(editingId) }
        }
        savedStateHandle.get<String>(TransactionRoutes.ARG_ASSET_ID)?.takeIf { editingId == null }?.let { assetId ->
            _state.update { it.copy(loading = true, assetLocked = true) }
            viewModelScope.launch {
                val chosen = load(assetId)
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

    /** From S0: another asset drops a type it does not take and a target that is now itself. */
    fun onAssetPicked(assetId: String) {
        viewModelScope.launch {
            val chosen = load(assetId) ?: return@launch
            _state.update { state ->
                val picked = state.copy(asset = chosen, costBase = chosen.asset.costBasis)
                val type = state.draft.type?.takeIf { it in picked.types }
                val target = state.target?.takeIf { it.id != assetId }
                picked.copy(target = target).withDraft(state.draft.copy(type = type, counterAssetId = target?.id))
            }
        }
    }

    fun onTargetPicked(assetId: String) {
        viewModelScope.launch {
            val target = assets.get(assetId) ?: return@launch
            val chosen = TransactionTarget(target.id, target.name, investing(target))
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
            val result = if (editingId == null) record(chosen.asset.id, state.draft) else update(editingId, state.draft)
            when (result) {
                is TransactionResult.Saved -> {
                    val saved =
                        TransactionSaved(result.transaction, chosen.asset, edited = state.isEdit, result.followUp)
                    _state.update { it.copy(saving = false, saved = saved) }
                }

                is TransactionResult.Invalid -> {
                    _state.update { it.copy(saving = false, errors = result.errors, attempted = true) }
                }

                else -> {
                    // The asset is gone, or the transaction was canceled meanwhile (T8).
                    _state.update { it.copy(saving = false, exitRequested = true) }
                }
            }
        }
    }

    fun requestClose() =
        _state.update { if (it.isDirty) it.copy(showDiscard = true) else it.copy(exitRequested = true) }

    fun confirmDiscard() = _state.update { it.copy(showDiscard = false, exitRequested = true) }

    fun dismissDiscard() = _state.update { it.copy(showDiscard = false) }

    private fun edit(change: TransactionInput.() -> TransactionInput) =
        _state.update { it.withDraft(it.draft.change()) }

    /** T8: every field but the asset; errors follow the typing from the first change. */
    private suspend fun loadEdit(id: String) {
        val tx = transactions.get(id)?.takeIf { it.status == TransactionStatus.ACTIVE }
        val chosen = tx?.let { load(it.assetId) }
        if (tx == null || chosen == null) {
            _state.update { it.copy(loading = false, exitRequested = true) }
            return
        }
        val trade = tx.type == TransactionType.BUY || tx.type == TransactionType.SELL
        val draft =
            TransactionInput(
                type = tx.type,
                date = tx.date,
                quantity =
                    tx.quantity
                        ?.stripTrailingZeros()
                        ?.toPlainString()
                        ?.replace('.', ',')
                        .orEmpty(),
                unitPrice = tx.unitPrice?.toPlainString().orEmpty(),
                fee = tx.fee?.toPlainString().orEmpty(),
                amount = if (trade) "" else tx.amount.toPlainString(),
                counterAssetId = tx.counterAssetId,
                externalMoney = tx.externalMoney,
                note = tx.note.orEmpty(),
            )
        val target = tx.counterAssetId?.let { assets.get(it) }
        _state.update {
            it.copy(
                draft = draft,
                initial = draft,
                asset = chosen,
                initialAssetId = chosen.asset.id,
                target = target?.let { t -> TransactionTarget(t.id, t.name, investing(t)) },
                costBase = tx.costBasisWithout(chosen.asset.costBasis),
                attempted = true,
                loading = false,
            )
        }
    }

    private suspend fun load(assetId: String): TransactionAsset? {
        val row = assets.observeById(assetId).first() ?: return null
        return TransactionAsset(row.asset, row.current, investing(row.asset))
    }

    private suspend fun investing(asset: Asset): Boolean = categories.get(asset.categoryId)?.countsAsInvestment ?: true
}
