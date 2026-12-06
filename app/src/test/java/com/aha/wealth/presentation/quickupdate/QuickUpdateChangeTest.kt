package com.aha.wealth.presentation.quickupdate

import com.aha.wealth.domain.quickupdate.RowChange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

/** F-005 U11: the words and the color of a row's change line. */
class QuickUpdateChangeTest {
    private fun change(
        amount: String,
        percent: String?,
        bigJump: Boolean = false,
    ) = RowChange(BigDecimal(amount), percent?.let(::BigDecimal), bigJump)

    @Test
    fun aRiseAndAFallCarryAnArrowASignedAmountAndASignedPercent() {
        assertEquals("▲ +1.000.000\u00A0₫ · +0,5%", change("1000000", "0.5").text())
        assertEquals("▼ \u22121.000.000\u00A0₫ · \u22120,5%", change("-1000000", "-0.5").text())
    }

    @Test
    fun withoutAPercentOnlyTheAmountIsShownAndNoChangeHasNoLine() {
        assertEquals("▲ +5.000.000\u00A0₫", change("5000000", null).text())
        assertNull(change("0", "0.0").text())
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
