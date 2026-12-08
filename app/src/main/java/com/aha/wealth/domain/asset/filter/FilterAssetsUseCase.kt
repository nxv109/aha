package com.aha.wealth.domain.asset.filter

import com.aha.wealth.core.common.DefaultDispatcher
import com.aha.wealth.domain.asset.AssetCategoryRepository
import com.aha.wealth.domain.asset.AssetOverview
import com.aha.wealth.domain.asset.ObserveAssetsUseCase
import com.aha.wealth.domain.goal.GoalRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject

/** S4 for one [query]: [overview] says whether there is any asset at all (the empty S4 of F-002). */
data class AssetSearchResult(
    val query: AssetQuery,
    val overview: AssetOverview,
    val filtered: FilteredAssets,
    val options: FilterOptions,
)

/** F12 of F-015: the list follows the query and the data, filtered away from the main thread. */
class FilterAssetsUseCase @Inject constructor(
    private val observeAssets: ObserveAssetsUseCase,
    private val categories: AssetCategoryRepository,
    private val goals: GoalRepository,
    @DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) {
    operator fun invoke(query: Flow<AssetQuery>): Flow<AssetSearchResult> =
        combine(
            observeAssets(),
            categories.observeAll(),
            goals.observeAllocations(),
            goals.observeGoals(),
            query,
        ) { overview, categoryList, allocations, goalList, current ->
            val items = overview.groups.flatMap { it.items } + overview.stopped
            AssetSearchResult(
                query = current,
                overview = overview,
                filtered = AssetFilter.apply(items, categoryList.associateBy { it.id }, allocations, current),
                options = FilterOptions.of(items, goalList),
            )
        }.flowOn(dispatcher)
}
