package com.aha.wealth.domain.quickupdate

import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.sequentialIds
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.transaction.CancelTransactionUseCase
import com.aha.wealth.domain.transaction.InMemoryTransactionRepository
import com.aha.wealth.domain.transaction.TransactionResult
import com.aha.wealth.domain.transaction.TransactionStatus
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.domain.transaction.sampleFund
import com.aha.wealth.domain.transaction.sampleValuation
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

/** F-022 (T10): a big swing of a quick update recorded as a deposit or a withdrawal, and undone. */
class RecordSwingAsCashFlowUseCaseTest {
    /** The fund's 50.000.000 ₫ valuation, then the quick update's on [testToday]. */
    private fun assets(after: String) =
        InMemoryAssetRepository(
            listOf(sampleFund),
            listOf(
                sampleValuation("fund-b", "50000000"),
                sampleValuation("fund-b", after, date = testToday).copy(id = "v-quick"),
            ),
        )

    private fun swing(after: String) =
        BigSwing(
            assetId = "fund-b",
            assetName = "Quỹ mở B",
            before = BigDecimal("50000000"),
            after = BigDecimal(after),
            change = BigDecimal(after) - BigDecimal("50000000"),
            percent = BigDecimal("40.0"),
        )

    @Test
    fun aRiseIsADepositOnTheUpdateDayThatRaisesTheCostAndLeavesTheValuations() =
        runTest {
            val assets = assets("70000000")
            val transactions = InMemoryTransactionRepository(assets)
            val record = RecordSwingAsCashFlowUseCase(assets, transactions, sequentialIds(), fixedAssetClock)

            val saved = record(testToday, swing("70000000")) as TransactionResult.Saved

            val tx = saved.transaction
            assertEquals(TransactionType.DEPOSIT to testToday, tx.type to tx.date)
            assertEquals(BigDecimal("20000000"), tx.amount)
            assertEquals("Từ cập nhật nhanh", tx.note)
            assertEquals(null, saved.followUp)
            assertEquals(BigDecimal("65000000"), assets.get("fund-b")?.costBasis)
            assertEquals(2, assets.valuations.size)
        }

    @Test
    fun aDropIsAWithdrawalThatTakesTheCostShareOfTheValueBeforeTheUpdate() =
        runTest {
            val assets = assets("30000000")
            val transactions = InMemoryTransactionRepository(assets)
            val record = RecordSwingAsCashFlowUseCase(assets, transactions, sequentialIds(), fixedAssetClock)

            val tx = (record(testToday, swing("30000000")) as TransactionResult.Saved).transaction

            assertEquals(TransactionType.WITHDRAW, tx.type)
            assertEquals(BigDecimal("20000000"), tx.amount)
            assertEquals(BigDecimal("27000000"), assets.get("fund-b")?.costBasis)
        }

    @Test
    fun undoingCancelsTheTransactionAndGivesTheCostBack() =
        runTest {
            val assets = assets("70000000")
            val transactions = InMemoryTransactionRepository(assets)
            val record = RecordSwingAsCashFlowUseCase(assets, transactions, sequentialIds(), fixedAssetClock)
            val tx = (record(testToday, swing("70000000")) as TransactionResult.Saved).transaction

            CancelTransactionUseCase(assets, transactions, fixedAssetClock)(tx.id)

            assertEquals(TransactionStatus.CANCELED, transactions.get(tx.id)?.status)
            assertEquals(BigDecimal("45000000"), assets.get("fund-b")?.costBasis)
        }
}
