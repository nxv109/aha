package com.aha.wealth.domain.transaction

import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.transaction.TransactionType.BUY
import com.aha.wealth.domain.transaction.TransactionType.DEPOSIT
import com.aha.wealth.domain.transaction.TransactionType.DIVIDEND
import com.aha.wealth.domain.transaction.TransactionType.FEE
import com.aha.wealth.domain.transaction.TransactionType.INTEREST
import com.aha.wealth.domain.transaction.TransactionType.OTHER
import com.aha.wealth.domain.transaction.TransactionType.SELL
import com.aha.wealth.domain.transaction.TransactionType.TRANSFER
import com.aha.wealth.domain.transaction.TransactionType.WITHDRAW
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class TransactionRulesTest {
    private val fpt = storedAsset("fpt", "FPT")
    private val fund =
        storedAsset("fund", "Quỹ mở B").copy(
            categoryId = "fund",
            valuationMethod = ValuationMethod.TOTAL_VALUE,
            unit = null,
        )
    private val cash = fund.copy(id = "vcb-cash", name = "Vietcombank", categoryId = "cash")

    private fun buy(
        quantity: String = "100",
        price: String = "90.000",
        fee: String = "13.500",
    ) = TransactionInput(BUY, testToday, quantity = quantity, unitPrice = price, fee = fee)

    private fun sell(
        quantity: String = "200",
        price: String = "90.000",
        fee: String = "",
    ) = TransactionInput(SELL, testToday, quantity = quantity, unitPrice = price, fee = fee)

    private fun money(
        type: TransactionType,
        amount: String = "10.000.000",
    ) = TransactionInput(type, testToday, amount = amount)

    @Test
    fun anAssetByQuantityTakesTradesAndIncomeButNoCashMoves() {
        assertEquals(
            listOf(BUY, SELL, INTEREST, DIVIDEND, FEE, OTHER),
            TransactionRules.allowedTypes(fpt, countsAsInvestment = true),
        )
    }

    @Test
    fun anInvestedAssetByTotalTakesDepositsWithdrawalsAndTransfers() {
        assertEquals(
            listOf(DEPOSIT, WITHDRAW, TRANSFER, INTEREST, DIVIDEND, FEE, OTHER),
            TransactionRules.allowedTypes(fund, countsAsInvestment = true),
        )
    }

    @Test
    fun cashIsNoInvestmentSoItOnlyTransfers() {
        assertEquals(
            listOf(TRANSFER, INTEREST, DIVIDEND, FEE, OTHER),
            TransactionRules.allowedTypes(cash, countsAsInvestment = false),
        )
    }

    @Test
    fun aBuyAddsItsFeeAndASellTakesItOff() {
        assertEquals(BigDecimal("9013500"), TransactionRules.amount(buy()))
        assertEquals(BigDecimal("17986500"), TransactionRules.amount(sell(fee = "13.500")))
        assertEquals(BigDecimal("18000000"), TransactionRules.amount(sell()))
        assertEquals(BigDecimal("10000000"), TransactionRules.amount(money(DEPOSIT)))
        assertNull(TransactionRules.amount(buy(quantity = "")))
    }

    @Test
    fun aWellFormedTransactionHasNoError() {
        assertEquals(emptySet<TransactionError>(), TransactionRules.validate(buy(), testToday))
        assertEquals(emptySet<TransactionError>(), TransactionRules.validate(sell(fee = ""), testToday))
        assertEquals(
            emptySet<TransactionError>(),
            TransactionRules.validate(buy(quantity = "0,123456"), testToday),
        )
        assertEquals(
            emptySet<TransactionError>(),
            TransactionRules.validate(money(TRANSFER).copy(counterAssetId = "fund"), testToday),
        )
    }

    @Test
    fun theNumbersOfATradeAreCheckedAtTheirEdges() {
        assertEquals(
            setOf(TransactionError.QuantityTooPrecise),
            TransactionRules.validate(buy(quantity = "0,1234567"), testToday),
        )
        assertEquals(setOf(TransactionError.QuantityInvalid), TransactionRules.validate(buy(quantity = "0"), testToday))
        assertEquals(setOf(TransactionError.PriceInvalid), TransactionRules.validate(buy(price = "0"), testToday))
        assertEquals(setOf(TransactionError.PriceInvalid), TransactionRules.validate(buy(price = "1,5"), testToday))
        assertEquals(setOf(TransactionError.FeeInvalid), TransactionRules.validate(buy(fee = "-1"), testToday))
        assertEquals(setOf(TransactionError.FeeInvalid), TransactionRules.validate(buy(fee = "0,5"), testToday))
        assertEquals(
            setOf(TransactionError.FeeOverProceeds),
            TransactionRules.validate(sell(quantity = "1", price = "1.000", fee = "1.001"), testToday),
        )
    }

    @Test
    fun otherTypesNeedAWholeAmountAboveZeroAndATransferItsTarget() {
        assertEquals(setOf(TransactionError.AmountInvalid), TransactionRules.validate(money(FEE, "0"), testToday))
        assertEquals(
            setOf(TransactionError.AmountInvalid),
            TransactionRules.validate(money(INTEREST, "1,5"), testToday),
        )
        assertEquals(setOf(TransactionError.CounterAssetMissing), TransactionRules.validate(money(TRANSFER), testToday))
    }

    @Test
    fun theTypeDateAndNoteAreChecked() {
        assertEquals(
            setOf(TransactionError.TypeMissing),
            TransactionRules.validate(TransactionInput(null, testToday), testToday),
        )
        assertEquals(
            setOf(TransactionError.DateInFuture),
            TransactionRules.validate(money(OTHER).copy(date = testToday.plusDays(1)), testToday),
        )
        assertEquals(
            setOf(TransactionError.NoteTooLong),
            TransactionRules.validate(money(OTHER).copy(note = "a".repeat(501)), testToday),
        )
        assertEquals(
            emptySet<TransactionError>(),
            TransactionRules.validate(money(OTHER).copy(note = "a".repeat(500)), testToday),
        )
    }

    @Test
    fun sellingMoreThanTheValuationHoldsIsOnlyAWarning() {
        val tooMany = sell(quantity = "2.000")

        assertTrue(TransactionRules.sellsMoreThanHeld(tooMany, BigDecimal("1100")))
        assertEquals(emptySet<TransactionError>(), TransactionRules.validate(tooMany, testToday))
        assertFalse(TransactionRules.sellsMoreThanHeld(sell(quantity = "1.100"), BigDecimal("1100")))
        assertFalse(TransactionRules.sellsMoreThanHeld(buy(quantity = "2.000"), BigDecimal("1100")))
        assertFalse(TransactionRules.sellsMoreThanHeld(tooMany, null))
    }

    @Test
    fun aGoldAssetByQuantityAlsoTrades() {
        val gold = fpt.copy(categoryId = "gold", unit = AssetUnit.CHI)

        assertTrue(BUY in TransactionRules.allowedTypes(gold, countsAsInvestment = true))
    }
}
