package com.aha.wealth.domain.transaction

import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

class ObserveTransactionsUseCaseTest {
    private val tcbs = testPlatform("tcbs", "TCBS")
    private val vcb = testPlatform()
    private val assets = InMemoryAssetRepository(sampleAssets, sampleValuations)
    private val categories = InMemoryAssetCategoryRepository()

    private fun day(
        month: Int,
        day: Int,
        year: Int = 2026,
    ) = LocalDate.of(year, month, day)

    private val boughtFpt =
        testTransaction(TransactionType.BUY, "9013500", id = "buy", date = day(12, 3), externalMoney = true)
    private val deposit =
        testTransaction(
            TransactionType.DEPOSIT,
            "10000000",
            id = "deposit",
            assetId = "fund-b",
            date = day(12, 5),
            note = "Nạp thêm tháng 12",
            createdAt = 2L,
        )
    private val withdraw =
        testTransaction(
            TransactionType.WITHDRAW,
            "2000000",
            id = "withdraw",
            assetId = "fund-b",
            date = day(12, 5),
            createdAt = 5L,
        )
    private val canceled =
        testTransaction(
            TransactionType.DEPOSIT,
            "3000000",
            id = "canceled",
            assetId = "fund-b",
            date = day(12, 4),
            status = TransactionStatus.CANCELED,
        )
    private val transfer =
        testTransaction(
            TransactionType.TRANSFER,
            "5000000",
            id = "transfer",
            assetId = "vcb-cash",
            counterAssetId = "fund-b",
            date = day(11, 20),
        )
    private val interest =
        testTransaction(TransactionType.INTEREST, "100000", id = "interest", assetId = "vcb-cash", date = day(9, 15))
    private val soldInJanuary = testTransaction(TransactionType.SELL, "8500000", id = "sell", date = day(1, 10))
    private val lastYear = testTransaction(TransactionType.FEE, "20000", id = "fee", date = day(12, 20, year = 2025))

    private val transactions =
        InMemoryTransactionRepository(
            assets,
            listOf(boughtFpt, deposit, withdraw, canceled, transfer, interest, soldInJanuary, lastYear),
        )

    private fun TestScope.useCase(repository: TransactionRepository = transactions) =
        ObserveTransactionsUseCase(
            repository,
            assets,
            InMemoryPlatformRepository(listOf(tcbs, vcb)),
            categories,
            fixedAssetClock,
            testZone,
            StandardTestDispatcher(testScheduler),
        )

    private suspend fun TestScope.ids(query: TransactionQuery) =
        useCase()(query).first().months.flatMap { month -> month.rows.map { it.transaction.id } }

    @Test
    fun theSampleIsGroupedByMonthNewestFirstWithItsDepositsAndWithdrawals() =
        runTest {
            val history = useCase()(TransactionQuery()).first()

            assertEquals(listOf(YearMonth.of(2026, 12), YearMonth.of(2026, 11)), history.months.map { it.month })
            val december = history.months.first()
            assertEquals(listOf("withdraw", "deposit", "canceled", "buy"), december.rows.map { it.transaction.id })
            assertEquals(BigDecimal("19013500"), december.deposits)
            assertEquals(BigDecimal("2000000"), december.withdrawals)
            assertEquals(CashFlow.NONE, december.rows[2].cashFlow)
            val november = history.months.last()
            assertEquals(BigDecimal("5000000"), november.deposits)
            assertEquals(BigDecimal.ZERO, november.withdrawals)
            assertEquals(5, history.count)
            assertEquals(true, history.hasAny)
        }

    @Test
    fun eachPeriodCountsBackFromToday() =
        runTest {
            assertEquals(day(12, 1), TransactionPeriod.THIS_MONTH.start(testToday))
            assertEquals(day(10, 1), TransactionPeriod.THREE_MONTHS.start(testToday))
            assertEquals(day(1, 1), TransactionPeriod.THIS_YEAR.start(testToday))
            assertNull(TransactionPeriod.ALL.start(testToday))

            assertEquals(4, ids(TransactionQuery(TransactionPeriod.THIS_MONTH)).size)
            assertEquals(listOf("interest", "sell"), ids(TransactionQuery(TransactionPeriod.THIS_YEAR)).takeLast(2))
            assertEquals("fee", ids(TransactionQuery(TransactionPeriod.ALL)).last())
        }

    @Test
    fun theSearchIgnoresCaseAndDiacriticsOverAssetsAndNotes() =
        runTest {
            assertEquals(listOf("buy"), ids(TransactionQuery(text = "fpt")))
            assertEquals(
                listOf("withdraw", "deposit", "canceled", "transfer"),
                ids(TransactionQuery(text = "quy mo")),
            )
            assertEquals(listOf("deposit"), ids(TransactionQuery(text = "THANG 12")))
        }

    @Test
    fun theTypePlatformAndAssetFiltersNarrowTheList() =
        runTest {
            assertEquals(listOf("buy"), ids(TransactionQuery(type = TransactionType.BUY)))
            assertEquals(listOf("buy"), ids(TransactionQuery(platformId = "tcbs")))
            assertEquals(
                listOf("withdraw", "deposit", "canceled", "transfer"),
                ids(TransactionQuery(assetId = "fund-b")),
            )
        }

    @Test
    fun aTransferNamesBothAssetsAndCountsByTheirCurrentGroups() =
        runTest {
            val row =
                useCase()(TransactionQuery(type = TransactionType.TRANSFER))
                    .first()
                    .months
                    .single()
                    .rows
                    .single()
            assertEquals("Tài khoản Vietcombank" to "Quỹ mở B", row.assetName to row.targetName)
            assertEquals("Vietcombank", row.platformName)
            assertEquals(CashFlow.IN, row.cashFlow)

            categories.update(categories.get("fund")!!.copy(countsAsInvestment = false))

            val now = useCase()(TransactionQuery(type = TransactionType.TRANSFER)).first().months.single()
            assertEquals(CashFlow.NONE, now.rows.single().cashFlow)
            assertEquals(BigDecimal.ZERO, now.deposits)
        }

    @Test
    fun theFilterSheetListsThePlatformsOfThePeriod() =
        runTest {
            assertEquals(listOf(tcbs, vcb), useCase()(TransactionQuery()).first().platforms)
            assertEquals(
                listOf(tcbs, vcb),
                useCase()(TransactionQuery(platformId = "tcbs", text = "fpt")).first().platforms,
            )
            val onlyFpt = InMemoryTransactionRepository(assets, listOf(boughtFpt, interest))
            assertEquals(listOf(tcbs), useCase(onlyFpt)(TransactionQuery()).first().platforms)
        }

    @Test
    fun anEmptyAppIsToldFromAnEmptyFilter() =
        runTest {
            val none = useCase(InMemoryTransactionRepository(assets))(TransactionQuery()).first()
            assertEquals(emptyList<TransactionMonth>(), none.months)
            assertEquals(false, none.hasAny)

            val filtered = useCase()(TransactionQuery(text = "không có")).first()
            assertEquals(0, filtered.count)
            assertEquals(true, filtered.hasAny)
        }

    @Test
    fun theAssetCardShowsItsNewestTransactionsAsSourceOrTarget() =
        runTest {
            val rows = useCase().latestForAsset("fund-b", limit = 4).first()

            assertEquals(listOf("withdraw", "deposit", "canceled", "transfer"), rows.map { it.transaction.id })
            assertEquals(2, useCase().latestForAsset("fund-b", limit = 2).first().size)
        }
}
