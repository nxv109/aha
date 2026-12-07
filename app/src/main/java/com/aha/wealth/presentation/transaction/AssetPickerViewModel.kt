package com.aha.wealth.presentation.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.domain.asset.AssetListItem
import com.aha.wealth.domain.asset.ObserveAssetsUseCase
import com.aha.wealth.domain.asset.ValuationMethod
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** The tracked assets TX-S1's sheets offer, largest value first. */
@HiltViewModel
class AssetPickerViewModel @Inject constructor(
    observeAssets: ObserveAssetsUseCase,
) : ViewModel() {
    val tracked: StateFlow<List<AssetListItem>> =
        observeAssets().map { it.tracked }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

/** T2: a transfer goes to another tracked asset valued by its total. */
fun transferTargets(
    tracked: List<AssetListItem>,
    sourceId: String?,
): List<AssetListItem> =
    tracked.filter {
        it.asset.valuationMethod == ValuationMethod.TOTAL_VALUE &&
            it.asset.id != sourceId
    }
