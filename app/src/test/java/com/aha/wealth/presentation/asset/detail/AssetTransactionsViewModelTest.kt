package com.aha.wealth.presentation.asset.detail

import androidx.lifecycle.SavedStateHandle
import com.aha.wealth.core.navigation.AssetRoutes
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.transaction.CancelTransactionUseCase
import com.aha.wealth.domain.transaction.InMemoryTransactionRepository
import com.aha.wealth.domain.transaction.ObserveTransactionsUseCase
import com.aha.wealth.domain.transaction.TransactionStatus
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.domain.transaction.sampleAssets
import com.aha.wealth.domain.transaction.sampleValuations
import com.aha.wealth.domain.transaction.testTransaction
import com.aha.wealth.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AssetTransactionsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val assets = InMemoryAssetRepository(sampleAssets, sampleValuations)

    /** Seven deposits into the fund, one a day, and a transfer into it from the cash account. */
    private val transactions =
        InMemoryTransactionRepository(
            assets,
            (1..7).map { day ->
                testTransaction(
                    TransactionType.DEPOSIT,
                    "1000000",
                    id = "d$day",
                    assetId = "fund-b",
                    date = testToday.minusDays(7L - day),
                )
            } +
                testTransaction(
                    TransactionType.TRANSFER,
                    "20000000",
                    id = "in",
                    assetId = "vcb-cash",
                    counterAssetId = "fund-b",
                    date = testToday.minusDays(3),
                    createdAt = 2L,
                ),
        )

    private fun viewModel() =
        AssetTransactionsViewModel(
            SavedStateHandle(mapOf(AssetRoutes.ARG_ID to "fund-b")),
            ObserveTransactionsUseCase(
                transactions,
                assets,
                InMemoryPlatformRepository(listOf(testPlatform())),
                InMemoryAssetCategoryRepository(),
                fixedAssetClock,
                testZone,
                mainDispatcherRule.dispatcher,
            ),
            CancelTransactionUseCase(assets, transactions, fixedAssetClock),
        )

    @Test
    fun theCardShowsTheFiveLatestTheAssetTakesPartIn() {
        val rows = checkNotNull(viewModel().rows.value)

        assertEquals(listOf("d7", "d6", "d5", "in", "d4"), rows.map { it.transaction.id })
    }

    @Test
    fun cancelingFromTheCardSaysSo() {
        val viewModel = viewModel()

        viewModel.cancel("d7")

        assertEquals(
            TransactionStatus.CANCELED,
            viewModel.rows.value!!
                .first()
                .transaction.status,
        )
        assertEquals(true, viewModel.canceled.value)
        viewModel.onCanceledShown()
        assertEquals(false, viewModel.canceled.value)
    }
}
