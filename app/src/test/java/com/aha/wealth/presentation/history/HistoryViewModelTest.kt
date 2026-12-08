package com.aha.wealth.presentation.history

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.transaction.CancelTransactionUseCase
import com.aha.wealth.domain.transaction.InMemoryTransactionRepository
import com.aha.wealth.domain.transaction.ObserveTransactionsUseCase
import com.aha.wealth.domain.transaction.TransactionPeriod
import com.aha.wealth.domain.transaction.TransactionQuery
import com.aha.wealth.domain.transaction.TransactionStatus
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.domain.transaction.sampleAssets
import com.aha.wealth.domain.transaction.sampleValuations
import com.aha.wealth.domain.transaction.testTransaction
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class HistoryViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val assets = InMemoryAssetRepository(sampleAssets, sampleValuations)
    private val transactions =
        InMemoryTransactionRepository(
            assets,
            listOf(
                testTransaction(TransactionType.BUY, "9013500", id = "buy", date = LocalDate.of(2026, 12, 3)),
                testTransaction(TransactionType.DEPOSIT, "10000000", id = "deposit", assetId = "fund-b"),
                testTransaction(
                    TransactionType.INTEREST,
                    "100000",
                    id = "old",
                    assetId = "vcb-cash",
                    date = LocalDate.of(2026, 9, 1),
                ),
            ),
        )

    private fun viewModel(savedState: SavedStateHandle = SavedStateHandle()) =
        HistoryViewModel(
            ObserveTransactionsUseCase(
                transactions,
                assets,
                InMemoryPlatformRepository(listOf(testPlatform("tcbs", "TCBS"), testPlatform())),
                InMemoryAssetCategoryRepository(),
                fixedAssetClock,
                testZone,
                mainDispatcherRule.dispatcher,
            ),
            CancelTransactionUseCase(assets, transactions, fixedAssetClock),
            assets,
            savedState,
        )

    private fun HistoryUiState.ids() =
        (this as HistoryUiState.Loaded).history.months.flatMap { m -> m.rows.map { it.transaction.id } }

    @Test
    fun itOpensOnTransactions() {
        assertEquals(HistorySection.TRANSACTIONS, viewModel().section.value)
    }

    @Test
    fun theChosenSectionOutlivesTheViewModel() {
        val savedState = SavedStateHandle()
        viewModel(savedState).onSectionChange(HistorySection.REPORTS)

        assertEquals(HistorySection.REPORTS, viewModel(savedState).section.value)
    }

    @Test
    fun itOpensOnThreeMonths() =
        runTest(mainDispatcherRule.dispatcher) {
            viewModel().uiState.test {
                assertEquals(HistoryUiState.Loading, awaitItem())
                val loaded = awaitItem()
                assertEquals(TransactionQuery(), (loaded as HistoryUiState.Loaded).query)
                assertEquals(listOf("deposit", "buy"), loaded.ids())
            }
        }

    @Test
    fun theSearchFollowsTheTypingAfterAPause() =
        runTest(mainDispatcherRule.dispatcher) {
            val viewModel = viewModel()
            viewModel.uiState.test {
                skipItems(2)
                viewModel.onSearchChange("quy mo")
                assertEquals("quy mo", viewModel.search.value)
                advanceTimeBy(299)
                expectNoEvents()
                advanceTimeBy(2)
                assertEquals(listOf("deposit"), awaitItem().ids())
            }
        }

    @Test
    fun aPeriodWidensTheListAndClearingGoesBackToThreeMonths() =
        runTest(mainDispatcherRule.dispatcher) {
            val viewModel = viewModel()
            viewModel.uiState.test {
                skipItems(2)
                viewModel.onPeriodChange(TransactionPeriod.ALL)
                assertEquals(listOf("deposit", "buy", "old"), awaitItem().ids())

                viewModel.onSearchChange("fpt")
                advanceTimeBy(301)
                assertEquals(listOf("buy"), awaitItem().ids())

                viewModel.clearAll()
                assertEquals("", viewModel.search.value)
                val cleared = awaitItem() as HistoryUiState.Loaded
                assertEquals(TransactionQuery(), cleared.query)
                assertEquals(listOf("deposit", "buy"), cleared.ids())
            }
        }

    @Test
    fun aTypeAndAPlatformNarrowTheListAndResetKeepsTheSearchAndPeriod() =
        runTest(mainDispatcherRule.dispatcher) {
            val viewModel = viewModel()
            viewModel.uiState.test {
                skipItems(2)
                viewModel.onPeriodChange(TransactionPeriod.ALL)
                skipItems(1)

                viewModel.onTypeChange(TransactionType.BUY)
                val bought = awaitItem() as HistoryUiState.Loaded
                assertEquals(listOf("buy"), bought.ids())
                assertEquals(1, bought.query.filterCount)

                viewModel.onPlatformChange("vcb")
                val none = awaitItem() as HistoryUiState.Loaded
                assertEquals(emptyList<String>(), none.ids())
                assertEquals(2, none.query.filterCount)

                viewModel.resetFilters()
                val reset = awaitItem() as HistoryUiState.Loaded
                assertEquals(TransactionQuery(period = TransactionPeriod.ALL), reset.query)
                assertEquals(0, reset.query.filterCount)
            }
        }

    @Test
    fun cancelingKeepsTheRowLabelledAndSaysSo() =
        runTest(mainDispatcherRule.dispatcher) {
            val viewModel = viewModel()
            viewModel.uiState.test {
                skipItems(2)
                viewModel.cancel("buy")
                val after = awaitItem() as HistoryUiState.Loaded
                val buy =
                    after.history.months
                        .flatMap { it.rows }
                        .single { it.transaction.id == "buy" }
                assertEquals(TransactionStatus.CANCELED, buy.transaction.status)
                assertEquals(true, viewModel.canceled.value)

                viewModel.onCanceledShown()
                assertEquals(false, viewModel.canceled.value)
            }
        }

    @Test
    fun seeingAllOfAnAssetShowsItsChipOverEveryPeriod() =
        runTest(mainDispatcherRule.dispatcher) {
            val viewModel = viewModel()
            viewModel.uiState.test {
                skipItems(2)
                viewModel.showAsset("fpt")
                advanceUntilIdle()
                val fpt = expectMostRecentItem() as HistoryUiState.Loaded
                assertEquals(TransactionQuery(period = TransactionPeriod.ALL, assetId = "fpt"), fpt.query)
                assertEquals("FPT", fpt.assetName)
                assertEquals(listOf("buy"), fpt.ids())

                viewModel.clearAsset()
                advanceUntilIdle()
                val all = expectMostRecentItem() as HistoryUiState.Loaded
                assertEquals(TransactionQuery(period = TransactionPeriod.ALL), all.query)
                assertEquals(null, all.assetName)
                assertEquals(listOf("deposit", "buy", "old"), all.ids())
            }
        }
}
