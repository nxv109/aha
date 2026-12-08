package com.aha.wealth.domain.report

import app.cash.turbine.test
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.transaction.InMemoryTransactionRepository
import com.aha.wealth.domain.transaction.ObserveTransactionsUseCase
import com.aha.wealth.domain.transaction.TransactionStatus
import com.aha.wealth.domain.transaction.sampleAssets
import com.aha.wealth.domain.transaction.sampleValuations
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.YearMonth

class ObserveCashFlowReportUseCaseTest {
    private val assets = InMemoryAssetRepository(sampleAssets, sampleValuations)
    private val transactions = InMemoryTransactionRepository(assets, ReportSampleTransactions.all)

    private fun TestScope.useCase(): ObserveCashFlowReportUseCase {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val observeTransactions =
            ObserveTransactionsUseCase(
                transactions,
                assets,
                InMemoryPlatformRepository(listOf(testPlatform("tcbs", "TCBS"), testPlatform())),
                InMemoryAssetCategoryRepository(),
                fixedAssetClock,
                testZone,
                dispatcher,
            )
        return ObserveCashFlowReportUseCase(observeTransactions, fixedAssetClock, testZone, dispatcher)
    }

    @Test
    fun theSampleCountsOnlyDepositsAndWithdrawalsOfT5() =
        runTest {
            val report = useCase()(ReportPeriod.SIX_MONTHS).first()

            assertEquals(BigDecimal("59013500"), report.deposits)
            assertEquals(BigDecimal("5000000"), report.withdrawals)
            assertEquals(BigDecimal("54013500"), report.net)
            assertEquals(YearMonth.of(2026, 10), report.dataSince)
            val byMonth = report.months.associateBy { it.month }
            assertEquals(BigDecimal.ZERO, byMonth.getValue(YearMonth.of(2026, 12)).deposits)
            assertEquals(BigDecimal("29013500"), byMonth.getValue(YearMonth.of(2026, 11)).deposits)
            assertEquals(BigDecimal("24013500"), byMonth.getValue(YearMonth.of(2026, 11)).net)
            assertEquals(BigDecimal("30000000"), byMonth.getValue(YearMonth.of(2026, 10)).deposits)
        }

    @Test
    fun twelveMonthsCoverTheWholeYear() =
        runTest {
            val report = useCase()(ReportPeriod.TWELVE_MONTHS).first()

            assertEquals(12, report.months.size)
            assertEquals(YearMonth.of(2026, 1), report.months.first().month)
            assertEquals(BigDecimal("59013500"), report.deposits)
        }

    @Test
    fun cancelingTheBuyTakesItOutOfTheReport() =
        runTest {
            useCase()(ReportPeriod.SIX_MONTHS).test {
                assertEquals(BigDecimal("59013500"), awaitItem().deposits)

                transactions.update(
                    ReportSampleTransactions.buy.copy(status = TransactionStatus.CANCELED, canceledAt = 2L),
                    assetCostBasis = BigDecimal("80000000"),
                )

                assertEquals(BigDecimal("50000000"), awaitItem().deposits)
            }
        }
}
