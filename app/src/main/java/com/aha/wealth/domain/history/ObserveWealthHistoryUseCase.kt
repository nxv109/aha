package com.aha.wealth.domain.history

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.DefaultDispatcher
import com.aha.wealth.domain.asset.AssetRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

/** W9 of F-010: the monthly points, worked out off the UI thread and again whenever a valuation or asset changes. */
class ObserveWealthHistoryUseCase @Inject constructor(
    private val assets: AssetRepository,
    private val clock: Clock,
    private val zone: ZoneId,
    @param:DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) {
    operator fun invoke(): Flow<List<MonthlyPoint>> =
        assets
            .observeValuationTimeline()
            .map { timelines ->
                // Read at each emission, so a new month shows on the next one, as F-008 reads its today.
                val today = Instant.ofEpochMilli(clock.nowMillis()).atZone(zone).toLocalDate()
                WealthHistory.monthly(timelines, today, zone)
            }.flowOn(dispatcher)
}
