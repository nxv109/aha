package com.aha.wealth.presentation.asset.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.navigation.AssetRoutes
import com.aha.wealth.domain.asset.AddValuationUseCase
import com.aha.wealth.domain.asset.AssetDetail
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.DeleteValuationUseCase
import com.aha.wealth.domain.asset.ObserveAssetDetailUseCase
import com.aha.wealth.domain.asset.UpdateValuationUseCase
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationInput
import com.aha.wealth.domain.asset.ValuationResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/** S8 and S9: the sheet that adds, edits or deletes one valuation of the asset S7 shows. */
@HiltViewModel
class ValuationSheetViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeAssetDetail: ObserveAssetDetailUseCase,
    private val addValuation: AddValuationUseCase,
    private val updateValuation: UpdateValuationUseCase,
    private val deleteValuation: DeleteValuationUseCase,
    private val clock: Clock,
    private val zoneId: ZoneId,
) : ViewModel() {
    private val assetId: String = checkNotNull(savedStateHandle[AssetRoutes.ARG_ID])

    private val detail: StateFlow<AssetDetail?> =
        observeAssetDetail(assetId).stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _sheet = MutableStateFlow<ValuationSheetState?>(null)
    val sheet: StateFlow<ValuationSheetState?> = _sheet.asStateFlow()

    private val _message = MutableStateFlow<ValuationMessage?>(null)
    val message: StateFlow<ValuationMessage?> = _message.asStateFlow()

    /** V1: only a tracked asset gets a new valuation; the sheet starts from the current numbers and today. */
    fun openAdd() {
        val detail = detail.value ?: return
        if (detail.asset.status != AssetStatus.TRACKED) return
        val draft = detail.current.toInput(today())
        _sheet.value =
            ValuationSheetState(
                mode = ValuationSheetMode.Add,
                method = detail.asset.valuationMethod,
                categoryId = detail.asset.categoryId,
                unit = detail.asset.unit,
                draft = draft,
                initial = draft,
                compared = detail.current.value,
                today = today(),
                replacedValue = detail.valuationOn(draft.date)?.value,
            )
    }

    /** V3/V4: any valuation can be edited, also on a stopped asset; deleting needs another valuation left. */
    fun openEdit(valuationId: String) {
        val detail = detail.value ?: return
        val valuation = detail.valuations.firstOrNull { it.id == valuationId } ?: return
        val draft = valuation.toInput(valuation.valuationDate)
        _sheet.value =
            ValuationSheetState(
                mode = ValuationSheetMode.Edit(valuationId),
                method = detail.asset.valuationMethod,
                categoryId = detail.asset.categoryId,
                unit = detail.asset.unit,
                draft = draft,
                initial = draft,
                compared = valuation.value,
                today = today(),
                canDelete = detail.valuations.size >= 2,
            )
    }

    fun requestDelete() = _sheet.update { if (it != null && it.canDelete) it.copy(confirmDelete = true) else it }

    fun dismissDelete() = _sheet.update { it?.copy(confirmDelete = false) }

    fun confirmDelete() {
        val mode = _sheet.value?.mode as? ValuationSheetMode.Edit ?: return
        viewModelScope.launch {
            val result = deleteValuation(mode.valuationId)
            _sheet.value = null
            if (result is ValuationResult.Deleted) {
                _message.value =
                    ValuationMessage.Deleted(result.valuation.valuationDate)
            }
        }
    }

    fun onQuantityChange(text: String) = edit { copy(quantity = text.decimal()) }

    fun onUnitPriceChange(text: String) = edit { copy(unitPrice = text.amountDigits()) }

    fun onAmountChange(text: String) = edit { copy(amount = text.amountDigits()) }

    fun onDateChange(date: LocalDate) = edit { copy(date = date) }

    fun save() {
        val state = _sheet.value ?: return
        val mode = state.mode
        viewModelScope.launch {
            val result =
                when (mode) {
                    ValuationSheetMode.Add -> addValuation(assetId, state.draft)
                    is ValuationSheetMode.Edit -> updateValuation(mode.valuationId, state.draft)
                }
            when (result) {
                is ValuationResult.Saved -> {
                    _sheet.value = null
                    val saved = result.valuation
                    _message.value =
                        when (mode) {
                            ValuationSheetMode.Add -> ValuationMessage.Saved(saved.value, saved.valuationDate)
                            is ValuationSheetMode.Edit -> ValuationMessage.Edited(saved.valuationDate)
                        }
                }

                is ValuationResult.Invalid -> {
                    _sheet.update { it?.copy(errors = result.errors, attempted = true) }
                }

                else -> {
                    // V7: the asset changed underneath; S7 shows what is stored now.
                    _sheet.value = null
                }
            }
        }
    }

    fun requestClose() {
        val state = _sheet.value ?: return
        _sheet.value = if (state.isDirty) state.copy(showDiscard = true) else null
    }

    fun confirmDiscard() {
        _sheet.value = null
    }

    fun dismissDiscard() {
        _sheet.update { it?.copy(showDiscard = false) }
    }

    fun onMessageShown() {
        _message.value = null
    }

    private fun edit(change: ValuationInput.() -> ValuationInput) {
        _sheet.update { state ->
            state?.let {
                val draft = it.draft.change()
                it.withDraft(draft, detail.value?.valuationOn(draft.date))
            }
        }
    }

    private fun today(): LocalDate = Instant.ofEpochMilli(clock.nowMillis()).atZone(zoneId).toLocalDate()

    private fun AssetDetail.valuationOn(date: LocalDate): Valuation? =
        valuations.firstOrNull { it.valuationDate == date }
}
