package com.aha.wealth.core.designsystem

import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** F-009 H2 and H3: amounts are hidden until the setting is read, and are masked by one fixed text. */
@RunWith(RobolectricTestRunner::class)
class AmountVisibilityTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun amountsAreHiddenWhenNobodyProvidesTheSetting() {
        var visibility: AmountVisibility? = null
        composeRule.setContent { visibility = LocalAmountVisibility.current }

        assertEquals(AmountVisibility.HIDDEN, visibility)
    }

    @Test
    fun theMaskIsSixBulletsANoBreakSpaceAndTheDongSign() {
        assertEquals("•••••• ₫", MaskedAmount.TEXT)
    }
}
