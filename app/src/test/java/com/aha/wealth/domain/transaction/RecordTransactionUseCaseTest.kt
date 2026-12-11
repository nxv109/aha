package com.aha.wealth.domain.transaction

import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.sequentialIds
import com.aha.wealth.domain.asset.testNow
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.asset.testZone
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class RecordTransactionUseCaseTest {
    private val assets = InMemoryAssetRepository(sampleAssets, sampleValuations)
    private val transactions = InMemoryTransactionRepository(assets)
    private val record =
        RecordTransactionUseCase(
            assets,
            InMemoryAssetCategoryRepository(),
            transactions,
            sequentialIds(),
            fixedAssetClock,
            testZone,
        )

    private val buyFpt =
        TransactionInput(
            type = TransactionType.BUY,
            date = testToday,
            quantity = "100",
            unitPrice = "90.000",
            fee = "13.500",
        )

    @Test
    fun buyingMovesTheCostBasisAndSuggestsTheNewQuantityWithoutTouchingValuations() =
        runTest {
            val result = record("fpt", buyFpt) as TransactionResult.Saved

            val tx = result.transaction
            assertEquals("id-1", tx.id)
            assertEquals(BigDecimal("9013500"), tx.amount)
            assertEquals(BigDecimal("9013500"), tx.costDelta)
            assertEquals(TransactionStatus.ACTIVE, tx.status)
            assertEquals(testNow, tx.createdAt)
            assertEquals(listOf(tx), transactions.transactions)
            assertEquals(BigDecimal("89013500"), assets.get("fpt")!!.costBasis)
            assertEquals(
                FollowUpValuation.Quantity(BigDecimal("1100"), BigDecimal("90000"), testToday),
                result.followUp,
            )
            assertEquals(sampleValuations, assets.valuations)
        }

    @Test
    fun aStoppedAssetGetsNoNewTransaction() =
        runTest {
            assets.update(sampleFpt.copy(status = AssetStatus.STOPPED, stoppedAt = 2L))

            assertEquals(TransactionResult.Invalid(setOf(TransactionError.TypeNotAllowed)), record("fpt", buyFpt))
            assertTrue(transactions.transactions.isEmpty())
        }

    @Test
    fun aTransferNeedsAnotherTrackedAssetValuedByTotal() =
        runTest {
            assets.update(sampleFund.copy(status = AssetStatus.STOPPED, stoppedAt = 2L))
            val blocked = TransactionResult.Invalid(setOf(TransactionError.TypeNotAllowed))

            assertEquals(blocked, record("vcb-cash", transfer(to = "fund-b")))
            assertEquals(blocked, record("vcb-cash", transfer(to = "fpt")))
            assertEquals(blocked, record("vcb-cash", transfer(to = "vcb-cash")))
            assertEquals(blocked, record("vcb-cash", transfer(to = "gone")))
            assertTrue(transactions.transactions.isEmpty())
        }

    @Test
    fun aTransferWithoutTargetOnlyAsksForOne() =
        runTest {
            assertEquals(
                TransactionResult.Invalid(setOf(TransactionError.CounterAssetMissing)),
                record("vcb-cash", transfer(to = "fund-b").copy(counterAssetId = null)),
            )
        }

    @Test
    fun sellingMoreThanHeldIsRecordedButSuggestsNoValuation() =
        runTest {
            val sell = TransactionInput(TransactionType.SELL, testToday, quantity = "2.000", unitPrice = "90.000")

            val result = record("fpt", sell) as TransactionResult.Saved

            assertEquals(BigDecimal("180000000"), result.transaction.amount)
            assertEquals(BigDecimal("-80000000"), result.transaction.costDelta)
            assertEquals(BigDecimal.ZERO, assets.get("fpt")!!.costBasis)
            assertNull(result.followUp)
        }

    @Test
    fun aTransferKeepsItsTargetAndAsksForNoValuation() =
        runTest {
            val result = record("vcb-cash", transfer(to = "fund-b")) as TransactionResult.Saved

            assertEquals("fund-b", result.transaction.counterAssetId)
            assertEquals(BigDecimal("10000000"), result.transaction.amount)
            assertNull(result.followUp)
        }

    @Test
    fun aTypeTheAssetDoesNotTakeIsBlocked() =
        runTest {
            val deposit = TransactionInput(TransactionType.DEPOSIT, testToday, amount = "10.000.000")
            val blocked = TransactionResult.Invalid(setOf(TransactionError.TypeNotAllowed))

            assertEquals(blocked, record("fpt", deposit))
            assertEquals(blocked, record("vcb-cash", deposit))
            assertTrue(record("fund-b", deposit) is TransactionResult.Saved)
        }

    @Test
    fun aTransactionOlderThanTheCurrentValuationOffersToReplaceIt() =
        runTest {
            val result = record("fpt", buyFpt.copy(date = LocalDate.of(2026, 11, 30))) as TransactionResult.Saved

            assertEquals(sampleValuations.first(), result.followUp?.replaces)
            assertEquals(BigDecimal("89013500"), assets.get("fpt")!!.costBasis)
        }

    @Test
    fun anAssetWithoutCostBasisKeepsNone() =
        runTest {
            assets.update(sampleFpt.copy(costBasis = null))

            val result = record("fpt", buyFpt) as TransactionResult.Saved

            assertNull(result.transaction.costDelta)
            assertNull(assets.get("fpt")!!.costBasis)
        }

    @Test
    fun aDepositSuggestsTheNewValue() =
        runTest {
            val deposit = record("fund-b", TransactionInput(TransactionType.DEPOSIT, testToday, amount = "10.000.000"))

            assertEquals(
                FollowUpValuation.Value(BigDecimal("60000000"), testToday),
                (deposit as TransactionResult.Saved).followUp,
            )
            assertEquals(BigDecimal("55000000"), assets.get("fund-b")!!.costBasis)
        }

    @Test
    fun aWithdrawalLowersTheCostByTheShareOfTheCurrentValue() =
        runTest {
            val withdraw =
                record("fund-b", TransactionInput(TransactionType.WITHDRAW, testToday, amount = "20.000.000"))

            assertEquals(BigDecimal("-18000000"), (withdraw as TransactionResult.Saved).transaction.costDelta)
            assertEquals(BigDecimal("27000000"), assets.get("fund-b")!!.costBasis)
            assertEquals(FollowUpValuation.Value(BigDecimal("30000000"), testToday), withdraw.followUp)
        }

    @Test
    fun onlyATradeKeepsItsTradeFieldsAndOnlyATransferItsTarget() =
        runTest {
            val input =
                TransactionInput(
                    type = TransactionType.INTEREST,
                    date = testToday,
                    quantity = "5",
                    unitPrice = "1.000",
                    fee = "100",
                    amount = "250.000",
                    counterAssetId = "fund-b",
                    externalMoney = true,
                    note = "  Lãi tháng 12  ",
                )

            val tx = (record("vcb-cash", input) as TransactionResult.Saved).transaction

            assertNull(tx.quantity)
            assertNull(tx.unitPrice)
            assertNull(tx.fee)
            assertNull(tx.counterAssetId)
            assertEquals(false, tx.externalMoney)
            assertEquals("Lãi tháng 12", tx.note)
            assertEquals(BigDecimal("250000"), tx.amount)
        }

    @Test
    fun invalidInputIsNotRecorded() =
        runTest {
            val result = record("fpt", TransactionInput(type = null, date = testToday.plusDays(1)))

            assertEquals(
                TransactionResult.Invalid(setOf(TransactionError.TypeMissing, TransactionError.DateInFuture)),
                result,
            )
            assertTrue(transactions.transactions.isEmpty())
        }

    @Test
    fun anUnknownAssetIsNotFound() =
        runTest {
            assertEquals(TransactionResult.NotFound, record("gone", buyFpt))
        }

    private fun transfer(to: String) =
        TransactionInput(TransactionType.TRANSFER, testToday, amount = "10.000.000", counterAssetId = to)

    @Test
    fun theSwitchOnAddsTheSuggestedValuationWithTheTransaction() =
        runTest {
            val result = record("fpt", buyFpt, applyFollowUp = true) as TransactionResult.Saved

            val added =
                Valuation(
                    id = "id-2",
                    assetId = "fpt",
                    valuationDate = testToday,
                    quantity = BigDecimal("1100"),
                    unitPrice = BigDecimal("90000"),
                    value = BigDecimal("99000000"),
                    currency = "VND",
                    source = ValuationSource.MANUAL,
                    createdAt = testNow,
                )
            assertEquals(added, result.valuation)
            assertEquals(sampleValuations + added, assets.valuations)
            assertEquals(BigDecimal("89013500"), assets.get("fpt")!!.costBasis)
        }

    @Test
    fun theSwitchOffAddsNoValuation() =
        runTest {
            val result = record("fpt", buyFpt, applyFollowUp = false) as TransactionResult.Saved

            assertNull(result.valuation)
            assertEquals(sampleValuations, assets.valuations)
            assertEquals(BigDecimal("89013500"), assets.get("fpt")!!.costBasis)
        }

    @Test
    fun aBackfilledBuyWithTheSwitchOnReplacesTheCurrentValuationAtItsPrice() =
        runTest {
            val result =
                record("fpt", buyFpt.copy(date = LocalDate.of(2026, 11, 30)), applyFollowUp = true)
                    as TransactionResult.Saved

            val fpt = assets.valuations.filter { it.assetId == "fpt" }.single()
            assertEquals(result.valuation, fpt)
            assertEquals(sampleValuationDate, fpt.valuationDate)
            assertEquals(BigDecimal("1100") to BigDecimal("85000"), fpt.quantity to fpt.unitPrice)
            assertEquals(BigDecimal("93500000"), fpt.value)
        }

    @Test
    fun aDepositWithTheSwitchOnAddsTheNewTotal() =
        runTest {
            val deposit = TransactionInput(type = TransactionType.DEPOSIT, date = testToday, amount = "10.000.000")

            val result = record("fund-b", deposit, applyFollowUp = true) as TransactionResult.Saved

            assertEquals(BigDecimal("60000000"), result.valuation?.value)
            assertEquals(null, result.valuation?.quantity)
        }

    @Test
    fun theSuggestionIsKnownBeforeSavingAndSavesNothing() =
        runTest {
            assertEquals(
                FollowUpValuation.Quantity(BigDecimal("1100"), BigDecimal("90000"), testToday),
                record.followUpFor("fpt", buyFpt),
            )
            assertNull(record.followUpFor("fpt", buyFpt.copy(type = TransactionType.FEE, amount = "10.000")))
            assertTrue(transactions.transactions.isEmpty())
            assertEquals(sampleValuations, assets.valuations)
        }
}
