package com.aha.wealth.domain.transaction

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
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

/** The spec's sample: FPT 1.000 shares worth 85.000.000 ₫ (cost 80.000.000 ₫), Quỹ mở B 50.000.000 ₫ (cost 45.000.000 ₫). */
class CostBasisEffectTest {
    private val fpt = CostSnapshot(BigDecimal("80000000"), BigDecimal("1000"), BigDecimal("85000000"))
    private val fund = CostSnapshot(BigDecimal("45000000"), null, BigDecimal("50000000"))

    private fun delta(
        type: TransactionType,
        amount: String,
        quantity: String? = null,
        asset: CostSnapshot = fpt,
    ) = CostBasisEffect.delta(type, BigDecimal(amount), quantity?.let(::BigDecimal), asset)

    @Test
    fun aBuyAddsWhatItCostWithTheFee() {
        assertEquals(BigDecimal("9013500"), delta(BUY, "9013500", "100"))
    }

    @Test
    fun aSaleTakesTheAverageCostOfWhatWasSold() {
        val afterTheBuy = CostSnapshot(BigDecimal("89013500"), BigDecimal("1100"), BigDecimal("99000000"))

        assertEquals(BigDecimal("-16184273"), delta(SELL, "18000000", "200", afterTheBuy))
        assertEquals(BigDecimal.ZERO, delta(SELL, "18000000", "200", fpt.copy(quantity = BigDecimal.ZERO)))
    }

    @Test
    fun aDepositAddsAndAWithdrawalTakesItsShareOfTheValue() {
        assertEquals(BigDecimal("10000000"), delta(DEPOSIT, "10000000", asset = fund))
        assertEquals(BigDecimal("-18000000"), delta(WITHDRAW, "20000000", asset = fund))
        assertEquals(BigDecimal("-20000000"), delta(WITHDRAW, "20000000", asset = fund.copy(value = BigDecimal.ZERO)))
    }

    @Test
    fun theCostBasisNeverGoesBelowZero() {
        assertEquals(BigDecimal("-45000000"), delta(WITHDRAW, "60000000", asset = fund))
        assertEquals(BigDecimal("-80000000"), delta(SELL, "1", "5000"))
    }

    @Test
    fun theDeltaIsRoundedHalfUpToTheDong() {
        val odd = CostSnapshot(BigDecimal("100"), BigDecimal("3"), BigDecimal("300"))

        assertEquals(BigDecimal("-33"), delta(SELL, "1", "1", odd))
        assertEquals(BigDecimal("-67"), delta(SELL, "1", "2", odd))
    }

    @Test
    fun otherTypesLeaveTheCostAsItIs() {
        listOf(TRANSFER, INTEREST, DIVIDEND, FEE, OTHER).forEach {
            assertEquals(BigDecimal.ZERO, delta(it, "1500000", asset = fund))
        }
    }

    @Test
    fun anAssetWithoutCostBasisHasNoDelta() {
        assertNull(delta(BUY, "9013500", "100", fpt.copy(costBasis = null)))
    }

    @Test
    fun givingADeltaBackStopsAtZero() {
        assertEquals(BigDecimal("80000000"), CostBasisEffect.revert(BigDecimal("89013500"), BigDecimal("9013500")))
        assertEquals(BigDecimal("45000000"), CostBasisEffect.revert(BigDecimal("27000000"), BigDecimal("-18000000")))
        assertEquals(BigDecimal.ZERO, CostBasisEffect.revert(BigDecimal("5000000"), BigDecimal("9013500")))
    }
}
