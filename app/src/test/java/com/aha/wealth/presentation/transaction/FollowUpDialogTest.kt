package com.aha.wealth.presentation.transaction

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.transaction.FollowUpValuation
import com.aha.wealth.domain.transaction.sampleValuationDate
import com.aha.wealth.domain.transaction.sampleValuations
import com.aha.wealth.testing.AmountsVisible
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class FollowUpDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun show(offer: FollowUpOffer) =
        composeRule.setContent {
            AmountsVisible { FollowUpDialog(offer, onConfirm = { calls += "update" }, onDismiss = { calls += "no" }) }
        }

    @Test
    fun aBuyOffersTheNewQuantityWithItsSum() {
        show(
            FollowUpOffer(
                "fpt",
                AssetUnit.SHARE,
                FollowUpValuation.Quantity(BigDecimal("1100"), BigDecimal("90000"), testToday),
            ),
        )

        composeRule.onNodeWithText("Cập nhật số lượng thành 1.100 cổ phiếu?").assertIsDisplayed()
        composeRule
            .onNodeWithText("Aha sẽ thêm mốc định giá ngày 06/12/2026: 1.100 × 90.000 ₫ = 99.000.000 ₫.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Cập nhật").performClick()
        composeRule.onNodeWithText("Không").performClick()

        assertEquals(listOf("update", "no"), calls)
    }

    @Test
    fun aBackfilledBuyAsksWhetherTheValuationAlreadyHoldsIt() {
        val current = sampleValuations.first()
        show(
            FollowUpOffer(
                "fpt",
                AssetUnit.SHARE,
                FollowUpValuation.Quantity(BigDecimal("1100"), BigDecimal("85000"), sampleValuationDate, current),
            ),
        )

        composeRule.onNodeWithText("Giao dịch này đã nằm trong số lượng hiện tại chưa?").assertIsDisplayed()
        composeRule
            .onNodeWithText(
                "Mốc ngày 01/12/2026 đang ghi 1.000 cổ phiếu, mới hơn ngày giao dịch. " +
                    "Nếu chưa, Aha sẽ sửa mốc đó thành 1.100 × 85.000 ₫ = 93.500.000 ₫.",
            ).assertIsDisplayed()
        composeRule.onNodeWithText("Chưa, cộng thêm").performClick()
        composeRule.onNodeWithText("Đã có").performClick()

        assertEquals(listOf("update", "no"), calls)
    }

    @Test
    fun aBackfilledDepositAsksWhetherTheValuationAlreadyHoldsIt() {
        val current = sampleValuations[1]
        show(
            FollowUpOffer(
                "fund-b",
                null,
                FollowUpValuation.Value(BigDecimal("60000000"), sampleValuationDate, current),
            ),
        )

        composeRule.onNodeWithText("Giao dịch này đã nằm trong giá trị hiện tại chưa?").assertIsDisplayed()
        composeRule
            .onNodeWithText(
                "Mốc ngày 01/12/2026 đang ghi 50.000.000 ₫, mới hơn ngày giao dịch. " +
                    "Nếu chưa, Aha sẽ sửa mốc đó thành 60.000.000 ₫.",
            ).assertIsDisplayed()
        composeRule.onNodeWithText("Đã có").assertIsDisplayed()
        composeRule.onNodeWithText("Chưa, cộng thêm").assertIsDisplayed()
    }

    @Test
    fun aDepositOffersTheNewValue() {
        show(FollowUpOffer("fund-b", null, FollowUpValuation.Value(BigDecimal("60000000"), testToday)))

        composeRule.onNodeWithText("Cập nhật giá trị thành 60.000.000 ₫?").assertIsDisplayed()
        composeRule.onNodeWithText("Aha sẽ thêm mốc định giá ngày 06/12/2026.").assertIsDisplayed()
    }
}
