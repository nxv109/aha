package com.aha.wealth.presentation.asset.category.manage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.domain.asset.CategoryListItem
import com.aha.wealth.domain.asset.ObserveCategoriesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

data class CategoryListUiState(
    val isLoading: Boolean = true,
    val active: List<CategoryListItem> = emptyList(),
    val archived: List<CategoryListItem> = emptyList(),
    val archivedExpanded: Boolean = false,
) {
    val isEmpty: Boolean get() = !isLoading && active.isEmpty() && archived.isEmpty()
}

/** S8: the owner's groups. */
@HiltViewModel
class CategoryListViewModel @Inject constructor(
    observeCategories: ObserveCategoriesUseCase,
) : ViewModel() {
    private val archivedExpanded = MutableStateFlow(false)

    val uiState: StateFlow<CategoryListUiState> =
        combine(observeCategories(), archivedExpanded) { groups, expanded ->
            CategoryListUiState(
                isLoading = false,
                active = groups.active,
                archived = groups.archived,
                archivedExpanded = expanded,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CategoryListUiState())

    fun toggleArchived() = archivedExpanded.update { !it }
}
