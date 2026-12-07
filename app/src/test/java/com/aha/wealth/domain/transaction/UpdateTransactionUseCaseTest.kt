package com.aha.wealth.domain.transaction

import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.testNow
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.asset.testZone
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class UpdateTransactionUseCaseTest {
    private val boughtFpt =
        testTransaction(
            TransactionType.BUY,
            "9013500",
            quantity = "100",
            unitPrice = "90000",
            fee = "13500",
            costDelta = "9013500",
        )
    private val transferToFund =
        testTransaction(
            TransactionType.TRANSFER,
            "10000000",
            id = "tx-2",
            assetId = "vcb-cash",
            counterAssetId = "fund-b",
        )
    private val assets =
        InMemoryAssetRepository(
            listOf(sampleFpt.copy(costBasis = BigDecimal("89013500")), sampleFund, sampleCash),
            sampleValuations,
        )
    private val transactions = InMemoryTransactionRepository(assets, listOf(boughtFpt, transferToFund))
    private val update =
        UpdateTransactionUseCase(assets, InMemoryAssetCategoryRepository(), transactions, fixedAssetClock, testZone)

    private val buyWithoutFee =
        TransactionInput(TransactionType.BUY, testToday, quantity = "100", unitPrice = "90.000", fee = "")

    @Test
    fun removingTheFeeGivesTheOldDeltaBackAndRecomputesIt() =
        runTest {
            val result = update("tx-1", buyWithoutFee) as TransactionResult.Saved

            val tx = result.transaction
            assertEquals("tx-1", tx.id)
            assertEquals(BigDecimal("9000000"), tx.amount)
            assertEquals(BigDecimal("9000000"), tx.costDelta)
            assertEquals(1L, tx.createdAt)
            assertEquals(testNow, tx.updatedAt)
            assertEquals(tx, transactions.get("tx-1"))
            assertEquals(BigDecimal("89000000"), assets.get("fpt")!!.costBasis)
            assertNull(result.followUp)
            assertEquals(sampleValuations, assets.valuations)
        }

    @Test
    fun aStoppedAssetsTransactionIsStillEdited() =
        runTest {
            assets.update(assets.get("fpt")!!.copy(status = AssetStatus.STOPPED, stoppedAt = 2L))

            val result = update("tx-1", buyWithoutFee)

            assertEquals(BigDecimal("9000000"), (result as TransactionResult.Saved).transaction.amount)
        }

    @Test
    fun aTransferKeepsAStoppedTargetButMovesOnlyToAnotherTotalValueAsset() =
        runTest {
            assets.update(sampleFund.copy(status = AssetStatus.STOPPED, stoppedAt = 2L))
            val moreMoney =
                TransactionInput(TransactionType.TRANSFER, testToday, amount = "12.000.000", counterAssetId = "fund-b")

            val kept = update("tx-2", moreMoney) as TransactionResult.Saved

            assertEquals(BigDecimal("12000000"), kept.transaction.amount)
            assertEquals(
                TransactionResult.Invalid(setOf(TransactionError.TypeNotAllowed)),
                update("tx-2", moreMoney.copy(counterAssetId = "fpt")),
            )
        }

    @Test
    fun aCanceledTransactionIsNotEdited() =
        runTest {
            val canceled = boughtFpt.copy(status = TransactionStatus.CANCELED, canceledAt = 2L)
            transactions.update(canceled, BigDecimal("80000000"))

            assertEquals(TransactionResult.AlreadyCanceled, update("tx-1", buyWithoutFee))
            assertEquals(canceled, transactions.get("tx-1"))
            assertEquals(BigDecimal("80000000"), assets.get("fpt")!!.costBasis)
        }

    @Test
    fun anInvalidEditChangesNothing() =
        runTest {
            val deposit = TransactionInput(TransactionType.DEPOSIT, testToday, amount = "10.000.000")

            assertEquals(TransactionResult.Invalid(setOf(TransactionError.TypeNotAllowed)), update("tx-1", deposit))
            assertEquals(
                TransactionResult.Invalid(setOf(TransactionError.PriceInvalid)),
                update("tx-1", buyWithoutFee.copy(unitPrice = "0")),
            )
            assertEquals(boughtFpt, transactions.get("tx-1"))
            assertEquals(BigDecimal("89013500"), assets.get("fpt")!!.costBasis)
        }

    @Test
    fun anAssetWithoutCostBasisKeepsNone() =
        runTest {
            assets.update(assets.get("fpt")!!.copy(costBasis = null))

            val result = update("tx-1", buyWithoutFee) as TransactionResult.Saved

            assertNull(result.transaction.costDelta)
            assertNull(assets.get("fpt")!!.costBasis)
        }

    @Test
    fun anUnknownTransactionIsNotFound() =
        runTest {
            assertEquals(TransactionResult.NotFound, update("gone", buyWithoutFee))
        }
}
