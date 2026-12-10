package com.aha.wealth.domain.transaction

import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.transaction.TransactionType.BUY
import com.aha.wealth.domain.transaction.TransactionType.DEPOSIT
import com.aha.wealth.domain.transaction.TransactionType.INTEREST
import com.aha.wealth.domain.transaction.TransactionType.SELL
import com.aha.wealth.domain.transaction.TransactionType.TRANSFER
import com.aha.wealth.domain.transaction.TransactionType.WITHDRAW
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class FollowUpValuationTest {
    private val firstOfDecember = LocalDate.of(2026, 12, 1)
    private val fifth = LocalDate.of(2026, 12, 5)
    private val fptNow =
        Valuation(
            "fpt-v",
            "fpt",
            firstOfDecember,
            BigDecimal("1000"),
            BigDecimal("85000"),
            BigDecimal("85000000"),
            "VND",
            ValuationSource.MANUAL,
            1L,
        )
    private val fundNow =
        fptNow.copy(
            id = "fund-v",
            assetId = "fund",
            quantity = null,
            unitPrice = null,
            value = BigDecimal("50000000"),
        )

    private fun trade(
        type: TransactionType,
        quantity: String,
        date: LocalDate = fifth,
    ) = testTransaction(type, "9013500", date = date, quantity = quantity, unitPrice = "90000", fee = "13500")

    @Test
    fun aBuySuggestsTheNewQuantityAtItsPrice() {
        val followUp = FollowUpValuation.of(trade(BUY, "100"), fptNow) as FollowUpValuation.Quantity

        assertEquals(FollowUpValuation.Quantity(BigDecimal("1100"), BigDecimal("90000"), fifth), followUp)
        assertEquals(0, BigDecimal("99000000").compareTo(followUp.value))
    }

    @Test
    fun aSaleSuggestsWhatIsLeftOnlyWhileSomethingIs() {
        assertEquals(
            FollowUpValuation.Quantity(BigDecimal("800"), BigDecimal("90000"), fifth),
            FollowUpValuation.of(trade(SELL, "200"), fptNow),
        )
        assertNull(FollowUpValuation.of(trade(SELL, "1000"), fptNow))
        assertNull(FollowUpValuation.of(trade(SELL, "2000"), fptNow))
    }

    @Test
    fun aDepositOrWithdrawalSuggestsTheNewValue() {
        assertEquals(
            FollowUpValuation.Value(BigDecimal("60000000"), fifth),
            FollowUpValuation.of(testTransaction(DEPOSIT, "10000000", assetId = "fund", date = fifth), fundNow),
        )
        assertEquals(
            FollowUpValuation.Value(BigDecimal.ZERO, fifth),
            FollowUpValuation.of(testTransaction(WITHDRAW, "50000000", assetId = "fund", date = fifth), fundNow),
        )
        assertNull(FollowUpValuation.of(testTransaction(WITHDRAW, "50000001", assetId = "fund", date = fifth), fundNow))
    }

    @Test
    fun aBackfilledTradeOffersToReplaceTheValuationAtItsDateAndPrice() {
        val november = LocalDate.of(2026, 11, 30)

        assertEquals(
            FollowUpValuation.Quantity(BigDecimal("1100"), BigDecimal("85000"), firstOfDecember, replaces = fptNow),
            FollowUpValuation.of(trade(BUY, "100", date = november), fptNow),
        )
        assertEquals(
            FollowUpValuation.Quantity(BigDecimal("800"), BigDecimal("85000"), firstOfDecember, replaces = fptNow),
            FollowUpValuation.of(trade(SELL, "200", date = november), fptNow),
        )
        assertNull(FollowUpValuation.of(trade(SELL, "1000", date = november), fptNow))
    }

    @Test
    fun aBackfilledDepositOrWithdrawalOffersToReplaceTheValuationAtItsDate() {
        val november = LocalDate.of(2026, 11, 30)

        assertEquals(
            FollowUpValuation.Value(BigDecimal("60000000"), firstOfDecember, replaces = fundNow),
            FollowUpValuation.of(testTransaction(DEPOSIT, "10000000", assetId = "fund", date = november), fundNow),
        )
        assertEquals(
            FollowUpValuation.Value(BigDecimal("40000000"), firstOfDecember, replaces = fundNow),
            FollowUpValuation.of(testTransaction(WITHDRAW, "10000000", assetId = "fund", date = november), fundNow),
        )
        assertNull(
            FollowUpValuation.of(testTransaction(WITHDRAW, "50000001", assetId = "fund", date = november), fundNow),
        )
    }

    @Test
    fun aValuationOnOrAfterTheTransactionDayIsNotReplaced() {
        assertEquals(
            FollowUpValuation.Quantity(BigDecimal("1100"), BigDecimal("90000"), firstOfDecember),
            FollowUpValuation.of(trade(BUY, "100", date = firstOfDecember), fptNow),
        )
    }

    @Test
    fun otherTypesAskNothing() {
        assertNull(FollowUpValuation.of(testTransaction(INTEREST, "1500000", date = fifth), fundNow))
        assertNull(FollowUpValuation.of(testTransaction(TRANSFER, "1", date = fifth, counterAssetId = "x"), fundNow))
    }
}
