package com.aha.wealth.presentation.quickupdate

import com.aha.wealth.core.designsystem.MoneyFormatter
import com.aha.wealth.domain.quickupdate.RowChange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

/** F-005 U11: the words and the color of a row's change line. */
class QuickUpdateChangeTest {
    private val money: (BigDecimal) -> String = MoneyFormatter::formatVnd

    private fun change(
        amount: String,
        percent: String?,
        bigJump: Boolean = false,
    ) = RowChange(BigDecimal(amount), percent?.let(::BigDecimal), bigJump)

    @Test
    fun aRiseAndAFallCarryAnArrowASignedAmountAndASignedPercent() {
        assertEquals("▲ +1.000.000 ₫ · +0,5%", change("1000000", "0.5").text(money))
        assertEquals("▼ −1.000.000 ₫ · −0,5%", change("-1000000", "-0.5").text(money))
    }

    @Test
    fun withoutAPercentOnlyTheAmountIsShownAndNoChangeHasNoLine() {
        assertEquals("▲ +5.000.000 ₫", change("5000000", null).text(money))
        assertNull(change("0", "0.0").text(money))
    }

    @Test
    fun whileAmountsAreHiddenOnlyTheArrowAndThePercentStay() {
        // F-009 H5: no amount is given to format.
        assertEquals("▲ +0,5%", change("1000000", "0.5").text(null))
        assertEquals("▼ −0,5%", change("-1000000", "-0.5").text(null))
        assertEquals("▲", change("5000000", null).text(null))
        assertNull(change("0", "0.0").text(null))
    }

    @Test
    fun aBigJumpTakesTheWarningColorOverTheGainOrLossColor() {
        assertEquals(ChangeTone.GAIN, change("1", "0.1").tone())
        assertEquals(ChangeTone.LOSS, change("-1", "-0.1").tone())
        assertEquals(ChangeTone.WARNING, change("40020000", "20.0", bigJump = true).tone())
        assertEquals(ChangeTone.WARNING, change("-40020000", "-20.0", bigJump = true).tone())
        assertEquals(ChangeTone.NEUTRAL, change("0", "0.0").tone())
    }
}
