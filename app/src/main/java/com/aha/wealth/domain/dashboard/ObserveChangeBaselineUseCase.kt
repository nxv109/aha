package com.aha.wealth.domain.dashboard

import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.AssetValueOn
import com.aha.wealth.domain.quickupdate.QuickUpdateRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/** What D7 compares the total with: the total on the day before the latest quick update. */
data class ChangeBaseline(
    val quickUpdateDate: LocalDate,
    val total: BigDecimal,
)

/**
 * D7 of F-007. The baseline day `b` is the day before the latest quick update; its total follows W3 and W4 of F-010:
 * each asset's latest valuation up to `b`, unless the asset was stopped on or before `b`. Null before the first
 * quick update, or when no asset counted on `b`.
 */
class ObserveChangeBaselineUseCase @Inject constructor(
    private val quickUpdates: QuickUpdateRepository,
    private val assets: AssetRepository,
    private val zone: ZoneId,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<ChangeBaseline?> =
        quickUpdates.observeLatest().flatMapLatest { latest ->
            if (latest == null) {
                flowOf(null)
            } else {
                val day = latest.valuationDate.minusDays(1)
                assets.observeValuesOn(day).map { values ->
                    val counted = values.filter { it.countsOn(day) }
                    if (counted.isEmpty()) null else ChangeBaseline(latest.valuationDate, counted.sumOf { it.value })
                }
            }
        }

    private fun AssetValueOn.countsOn(day: LocalDate): Boolean {
        val stoppedDay = stoppedAt?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
        return !(status == AssetStatus.STOPPED && stoppedDay != null && !stoppedDay.isAfter(day))
    }
}
