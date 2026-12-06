package com.aha.wealth.presentation.asset.category

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.navigation.AssetRoutes
import com.aha.wealth.domain.asset.AssetCategory
import com.aha.wealth.domain.asset.AssetCategoryRepository
import com.aha.wealth.domain.asset.AssetGroup
import com.aha.wealth.domain.asset.ObserveAssetsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface CategoryAssetsUiState {
    data object Loading : CategoryAssetsUiState

    /** [group] is null once the group has no tracked asset left. */
    data class Loaded(
        val category: AssetCategory,
        val group: AssetGroup?,
    ) : CategoryAssetsUiState
}

/** S8 of F-007: one group of the asset overview, picked by the id in the route. */
@HiltViewModel
class CategoryAssetsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeAssets: ObserveAssetsUseCase,
    categories: AssetCategoryRepository,
) : ViewModel() {
    private val categoryId: String = checkNotNull(savedStateHandle[AssetRoutes.ARG_CATEGORY])

    val uiState: StateFlow<CategoryAssetsUiState> =
        combine(observeAssets(), categories.observeAll()) { overview, all ->
            val group = overview.groups.firstOrNull { it.categoryId == categoryId }
            val category =
                group?.category ?: all.firstOrNull { it.id == categoryId } ?: AssetCategory.unknown(categoryId)
            CategoryAssetsUiState.Loaded(category, group)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CategoryAssetsUiState.Loading)
}
