package com.aha.wealth.presentation.asset.list

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.domain.asset.AssetOverview
import com.aha.wealth.domain.asset.filter.AssetQuery
import com.aha.wealth.domain.asset.filter.AssetSearchResult
import com.aha.wealth.domain.asset.filter.AssetSort
import com.aha.wealth.domain.asset.filter.FilterAssetsUseCase
import com.aha.wealth.domain.asset.filter.GoalFilter
import com.aha.wealth.domain.asset.filter.StatusFilter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class AssetListUiState(
    val result: AssetSearchResult? = null,
    /** What the search field shows, at once. */
    val searchText: String = "",
    /** The query the list is filtered by; its text follows [searchText] 300 ms later (F3). */
    val query: AssetQuery = AssetQuery(),
) {
    val overview: AssetOverview? get() = result?.overview

    /** F10: the number on "Lọc · N". */
    val filterCount: Int get() = query.activeFilterCount
}

/** S4 with F-015: the search, the filters and the order live in the saved state (F11), not across app starts. */
@OptIn(FlowPreview::class)
@HiltViewModel
class AssetListViewModel @Inject constructor(
    private val savedState: SavedStateHandle,
    filterAssets: FilterAssetsUseCase,
) : ViewModel() {
    private val searchText = savedState.getStateFlow(KEY_TEXT, "")

    /** Clearing the search applies at once; typing waits for a pause. */
    private val searchedText = searchText.debounce { if (it.isBlank()) 0L else SEARCH_DELAY_MS }

    private val choices =
        combine(
            savedState.getStateFlow<String?>(KEY_CATEGORY, null),
            savedState.getStateFlow<String?>(KEY_PLATFORM, null),
            savedState.getStateFlow(KEY_GOAL, GOAL_ALL),
            savedState.getStateFlow(KEY_STATUS, StatusFilter.TRACKED.name),
            savedState.getStateFlow(KEY_SORT, AssetSort.VALUE.name),
        ) { category, platform, goal, status, sort ->
            AssetQuery(
                categoryId = category,
                platformId = platform,
                goal = goalOf(goal),
                status = StatusFilter.valueOf(status),
                sort = AssetSort.valueOf(sort),
            )
        }

    private val query = combine(searchedText, choices) { text, chosen -> chosen.copy(text = text) }

    val uiState: StateFlow<AssetListUiState> =
        combine(
            filterAssets(query).onEach(::letGoOfAnEmptyGroup),
            searchText,
        ) { result, text -> AssetListUiState(result, text, result.query) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AssetListUiState())

    fun onSearchChange(text: String) {
        savedState[KEY_TEXT] = text
    }

    fun onCategory(id: String?) {
        savedState[KEY_CATEGORY] = id
    }

    fun onPlatform(id: String?) {
        savedState[KEY_PLATFORM] = id
    }

    fun onGoal(goal: GoalFilter) {
        savedState[KEY_GOAL] =
            when (goal) {
                GoalFilter.All -> GOAL_ALL
                GoalFilter.Unallocated -> GOAL_UNALLOCATED
                is GoalFilter.Goal -> GOAL_PREFIX + goal.id
            }
    }

    fun onStatus(status: StatusFilter) {
        savedState[KEY_STATUS] = status.name
    }

    fun onSort(sort: AssetSort) {
        savedState[KEY_SORT] = sort.name
    }

    /** "Đặt lại" in the sheet: the search and the group chip stay. */
    fun resetSheet() {
        onPlatform(null)
        onGoal(GoalFilter.All)
        onStatus(StatusFilter.TRACKED)
        onSort(AssetSort.VALUE)
    }

    /** "Xoá tìm kiếm và bộ lọc". */
    fun clearAll() {
        resetSheet()
        onCategory(null)
        onSearchChange("")
    }

    /** F8: a status with no asset in the chosen group puts the chips back on "Tất cả". */
    private fun letGoOfAnEmptyGroup(result: AssetSearchResult) {
        if (result.query.categoryId != null && result.filtered.categoryId == null) onCategory(null)
    }

    private fun goalOf(saved: String): GoalFilter =
        when {
            saved == GOAL_UNALLOCATED -> GoalFilter.Unallocated
            saved.startsWith(GOAL_PREFIX) -> GoalFilter.Goal(saved.removePrefix(GOAL_PREFIX))
            else -> GoalFilter.All
        }

    private companion object {
        const val SEARCH_DELAY_MS = 300L
        const val KEY_TEXT = "asset_search"
        const val KEY_CATEGORY = "asset_filter_category"
        const val KEY_PLATFORM = "asset_filter_platform"
        const val KEY_GOAL = "asset_filter_goal"
        const val KEY_STATUS = "asset_filter_status"
        const val KEY_SORT = "asset_sort"
        const val GOAL_ALL = "all"
        const val GOAL_UNALLOCATED = "unallocated"
        const val GOAL_PREFIX = "goal:"
    }
}
