package com.aha.wealth.domain.report

import com.aha.wealth.core.common.DefaultDispatcher
import com.aha.wealth.domain.asset.ObserveAssetsUseCase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** H-S2's cost and value card (P4), following values, cost bases and stopped or reopened assets (P5). */
class ObserveCostValueReportUseCase @Inject constructor(
    private val observeAssets: ObserveAssetsUseCase,
    @param:DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) {
    operator fun invoke(): Flow<CostValueReport> = observeAssets().map(CostValueReport::of).flowOn(dispatcher)
}
