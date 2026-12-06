package com.aha.wealth.presentation.asset.category

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.domain.asset.AssetCategory
import com.aha.wealth.domain.asset.AssetCategoryRepository
import com.aha.wealth.domain.asset.AssetCategoryStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** S5: the groups a new asset may go into, the nine default ones first, then the owner's active groups (G8). */
@HiltViewModel
class CategoryPickerViewModel @Inject constructor(
    categories: AssetCategoryRepository,
) : ViewModel() {
    val categories: StateFlow<List<AssetCategory>> =
        categories
            .observeAll()
            .map { all -> all.filter { it.status == AssetCategoryStatus.ACTIVE } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
