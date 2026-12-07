package com.aha.wealth.presentation.quickupdate

import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.sequentialIds
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.quickupdate.BigSwing
import com.aha.wealth.domain.quickupdate.RecordSwingAsCashFlowUseCase
import com.aha.wealth.domain.transaction.CancelTransactionUseCase
import com.aha.wealth.domain.transaction.InMemoryTransactionRepository
import com.aha.wealth.domain.transaction.TransactionStatus
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.domain.transaction.sampleFund
import com.aha.wealth.domain.transaction.sampleValuation
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

class BigSwingViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val assets =
        InMemoryAssetRepository(
            listOf(sampleFund),
            listOf(
                sampleValuation("fund-b", "50000000"),
                sampleValuation("fund-b", "70000000", date = testToday).copy(id = "v-quick"),
            ),
        )
    private val transactions = InMemoryTransactionRepository(assets)

    private val swing =
        BigSwing(
            "fund-b",
            "Quỹ mở B",
            BigDecimal("50000000"),
            BigDecimal("70000000"),
            BigDecimal("20000000"),
            BigDecimal("40.0"),
        )

    private fun viewModel() =
        BigSwingViewModel(
            RecordSwingAsCashFlowUseCase(assets, transactions, sequentialIds(), fixedAssetClock),
            CancelTransactionUseCase(assets, transactions, fixedAssetClock),
        )

    @Test
    fun recordingADepositMarksTheRowAndUndoingCancelsIt() =
        runTest {
            val viewModel = viewModel()

            viewModel.record(testToday, swing)

            val recorded = viewModel.statuses.value["fund-b"] as SwingStatus.Recorded
            val tx = checkNotNull(transactions.get(recorded.transactionId))
            assertEquals(TransactionType.DEPOSIT, tx.type)

            viewModel.undo("fund-b")

            assertEquals(TransactionStatus.CANCELED, transactions.get(tx.id)?.status)
            assertEquals(null, viewModel.statuses.value["fund-b"])
        }

    @Test
    fun notThisOneHidesTheRowAndRecordsNothing() =
        runTest {
            val viewModel = viewModel()

            viewModel.dismiss("fund-b")

            assertEquals(SwingStatus.Dismissed, viewModel.statuses.value["fund-b"])
            assertEquals(false, transactions.hasAny("fund-b"))
        }
}
