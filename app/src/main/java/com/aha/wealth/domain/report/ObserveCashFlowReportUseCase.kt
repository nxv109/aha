package com.aha.wealth.domain.report

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.DefaultDispatcher
import com.aha.wealth.domain.transaction.ObserveTransactionsUseCase
import com.aha.wealth.domain.transaction.TransactionPeriod
import com.aha.wealth.domain.transaction.TransactionQuery
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

/** H-S2's cash-flow card (P2, P3), following every transaction, asset and group change (P5). */
class ObserveCashFlowReportUseCase @Inject constructor(
    private val observeTransactions: ObserveTransactionsUseCase,
    private val clock: Clock,
    private val zoneId: ZoneId,
    @param:DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) {
    operator fun invoke(period: ReportPeriod): Flow<CashFlowReport> =
        observeTransactions(TransactionQuery(period = TransactionPeriod.ALL))
            .map { history ->
                // Read at each emission, so a new month moves the period on the next one.
                val today = Instant.ofEpochMilli(clock.nowMillis()).atZone(zoneId).toLocalDate()
                CashFlowReport.of(history, period, today)
            }.flowOn(dispatcher)
}
