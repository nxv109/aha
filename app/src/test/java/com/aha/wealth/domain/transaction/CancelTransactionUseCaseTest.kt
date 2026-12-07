package com.aha.wealth.domain.transaction

import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.testNow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class CancelTransactionUseCaseTest {
    private val boughtFpt =
        testTransaction(
            TransactionType.BUY,
            "9013500",
            quantity = "100",
            unitPrice = "90000",
            fee = "13500",
            costDelta = "9013500",
        )
    private val assets =
        InMemoryAssetRepository(
            listOf(sampleFpt.copy(costBasis = BigDecimal("89013500")), sampleFund, sampleCash),
            sampleValuations,
        )
    private val transactions = InMemoryTransactionRepository(assets, listOf(boughtFpt))
    private val cancel = CancelTransactionUseCase(assets, transactions, fixedAssetClock)

    @Test
    fun cancelingABuyGivesItsCostBackAndKeepsTheValue() =
        runTest {
            val result = cancel("tx-1") as TransactionResult.Saved

            val tx = result.transaction
            assertEquals(TransactionStatus.CANCELED, tx.status)
            assertEquals(testNow, tx.canceledAt)
            assertEquals(testNow, tx.updatedAt)
            assertEquals(tx, transactions.get("tx-1"))
            assertEquals(BigDecimal("80000000"), assets.get("fpt")!!.costBasis)
            assertEquals(sampleValuations, assets.valuations)
        }

    @Test
    fun cancelingTwiceChangesNothing() =
        runTest {
            val first = (cancel("tx-1") as TransactionResult.Saved).transaction

            assertEquals(TransactionResult.AlreadyCanceled, cancel("tx-1"))
            assertEquals(first, transactions.get("tx-1"))
            assertEquals(BigDecimal("80000000"), assets.get("fpt")!!.costBasis)
        }

    @Test
    fun aCostBasisEditedBelowTheDeltaStopsAtZero() =
        runTest {
            assets.update(assets.get("fpt")!!.copy(costBasis = BigDecimal("5000000")))

            cancel("tx-1")

            assertEquals(BigDecimal.ZERO, assets.get("fpt")!!.costBasis)
        }

    @Test
    fun withoutACostDeltaTheCostBasisStaysAsItIs() =
        runTest {
            transactions.update(boughtFpt.copy(costDelta = null), BigDecimal("89013500"))
            cancel("tx-1")
            assertEquals(BigDecimal("89013500"), assets.get("fpt")!!.costBasis)

            assets.update(assets.get("fpt")!!.copy(costBasis = null))
            transactions.update(boughtFpt, null)
            cancel("tx-1")
            assertNull(assets.get("fpt")!!.costBasis)
        }

    @Test
    fun anUnknownTransactionIsNotFound() =
        runTest {
            assertEquals(TransactionResult.NotFound, cancel("gone"))
        }
}
