package com.aha.wealth.domain.transaction

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.DefaultDispatcher
import com.aha.wealth.domain.asset.AssetCategoryRepository
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.platform.PlatformRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import java.math.BigDecimal
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject

/** H-S1 and S7's card: transactions joined with their assets, platforms and groups (T5 by current groups). */
class ObserveTransactionsUseCase @Inject constructor(
    private val transactions: TransactionRepository,
    private val assets: AssetRepository,
    private val platforms: PlatformRepository,
    private val categories: AssetCategoryRepository,
    private val clock: Clock,
    private val zoneId: ZoneId,
    @param:DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) {
    operator fun invoke(query: TransactionQuery): Flow<TransactionHistory> =
        joined(transactions.observeAll()) { all, lookup ->
            // Read at each emission, so a new day moves the period on the next one.
            val today = Instant.ofEpochMilli(clock.nowMillis()).atZone(zoneId).toLocalDate()
            val from = query.period.start(today)
            val inPeriod = if (from == null) all else all.filter { !it.date.isBefore(from) }
            val rows = inPeriod.mapNotNull(lookup::row).filter { lookup.matches(it, query) }
            TransactionHistory(
                months =
                    rows.groupBy { YearMonth.from(it.transaction.date) }.map { (month, list) ->
                        monthOf(month, list)
                    },
                platforms = lookup.platformsOf(inPeriod),
                hasAny = all.isNotEmpty(),
            )
        }

    /** S7's card: the asset's newest transactions, as source or as target. */
    fun latestForAsset(
        assetId: String,
        limit: Int = 5,
    ): Flow<List<TransactionRow>> =
        joined(transactions.observeForAsset(assetId)) { list, lookup -> list.take(limit).mapNotNull(lookup::row) }

    private fun <T> joined(
        source: Flow<List<AssetTransaction>>,
        build: (List<AssetTransaction>, TransactionRowLookup) -> T,
    ): Flow<T> =
        combine(
            source,
            assets.observeAll(),
            platforms.observeAll(),
            categories.observeAll(),
        ) { list, rows, platformList, groups ->
            build(list, TransactionRowLookup(rows.map { it.asset }, platformList, groups))
        }.flowOn(dispatcher)

    private fun monthOf(
        month: YearMonth,
        rows: List<TransactionRow>,
    ) = TransactionMonth(
        month = month,
        deposits = rows.sumOf(CashFlow.IN),
        withdrawals = rows.sumOf(CashFlow.OUT),
        rows = rows,
    )

    private fun List<TransactionRow>.sumOf(flow: CashFlow): BigDecimal =
        filter { it.cashFlow == flow }.fold(BigDecimal.ZERO) { sum, row -> sum + row.transaction.amount }
}
