package com.aha.wealth.core.designsystem

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import com.aha.wealth.testing.AmountsVisible
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class ShareListItemTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var clicks = 0

    private fun show(fontScale: Float) {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                AmountsVisible {
                    ShareListItem(
                        headline = "Vietcombank",
                        summary = "1 tài sản · Tiền gửi",
                        amount = BigDecimal("200000000"),
                        share = "63,5%",
                        onClick = { clicks++ },
                        showChevron = true,
                    )
                }
            }
        }
    }

    private fun bounds(text: String) =
        composeRule.onNodeWithText(text, useUnmergedTree = true).getUnclippedBoundsInRoot()

    @Test
    fun atTheUsualFontTheAmountAndShareSitAtTheEndBesideTheName() {
        show(fontScale = 1f)

        assertTrue(bounds("200.000.000 ₫").left >= bounds("Vietcombank").right)
        assertTrue(bounds("63,5%").left >= bounds("1 tài sản · Tiền gửi").right)
        composeRule.onNodeWithText("Vietcombank").performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun atALargeFontTheAmountAndShareMoveUnderTheSummarySoTheNameKeepsItsWidth() {
        show(fontScale = 2f)

        val summary = bounds("1 tài sản · Tiền gửi")
        val amount = bounds("200.000.000 ₫")
        assertTrue(amount.top >= summary.bottom)
        assertEquals(summary.left, amount.left)
        assertTrue(bounds("63,5%").top >= amount.bottom)
    }

    @Test
    fun aRowWithoutAnActionCannotBeTapped() {
        composeRule.setContent {
            AmountsVisible {
                ShareListItem(
                    headline = "Chưa phân bổ",
                    summary = "Chưa gắn với mục tiêu nào",
                    amount = BigDecimal("165000000"),
                    share = "49,3%",
                    onClick = null,
                )
            }
        }

        composeRule.onNodeWithText("Chưa phân bổ").assertHasNoClickAction()
    }
}
