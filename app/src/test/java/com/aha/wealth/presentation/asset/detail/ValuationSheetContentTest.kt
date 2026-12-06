package com.aha.wealth.presentation.asset.detail

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.asset.AssetError
import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.asset.ValuationInput
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.testToday
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

/** S8 states, drawn without the bottom sheet around them. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class ValuationSheetContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()

    private val actions =
        ValuationSheetActions(
            onQuantityChange = { calls += "quantity:$it" },
            onUnitPriceChange = { calls += "price:$it" },
            onAmountChange = { calls += "amount:$it" },
            onDateChange = { calls += "date:$it" },
            onSave = { calls += "save" },
            onRequestClose = { calls += "close" },
            onConfirmDiscard = { calls += "discard" },
            onDismissDiscard = { calls += "keep" },
        )

    private val stockInput = ValuationInput(quantity = "1000", unitPrice = "90000", amount = "", date = testToday)

    private fun stock(
        draft: ValuationInput = stockInput,
        compared: String = "85000000",
    ) = ValuationSheetState(
        mode = ValuationSheetMode.Add,
        method = ValuationMethod.QUANTITY_PRICE,
        categoryId = "stock",
        unit = AssetUnit.SHARE,
        draft = draft,
        initial = draft.copy(unitPrice = "85000"),
        compared = BigDecimal(compared),
        today = testToday,
    )

    private fun deposit(amount: String = "200000000") =
        ValuationSheetState(
            mode = ValuationSheetMode.Add,
            method = ValuationMethod.TOTAL_VALUE,
            categoryId = "deposit",
            unit = null,
            draft = ValuationInput(amount = amount, date = testToday),
            initial = ValuationInput(amount = "200000000", date = testToday),
            compared = BigDecimal("200000000"),
            today = testToday,
        )

    private fun show(state: ValuationSheetState) =
        composeRule.setContent {
            AhaTheme { ValuationSheetContent(state, actions) }
        }

    @Test
    fun aQuantityAssetShowsQuantityPriceAndTheNewValueWithItsChange() {
        show(stock())

        composeRule.onNodeWithText("Cập nhật giá").assertExists()
        composeRule.onNodeWithText("Số lượng").assertExists()
        composeRule.onNodeWithText("Giá 1 cổ phiếu").assertExists()
        composeRule.onNodeWithText("Nguồn định giá: nhập tay").assertExists()
        composeRule.onNodeWithText("1.000 × 90.000\u00A0₫ = 90.000.000\u00A0₫").assertExists()
        composeRule.onNodeWithText("+5.000.000\u00A0₫").assertExists()

        composeRule.onNodeWithText("Lưu giá mới").performClick()
        assertEquals(listOf("save"), calls)
    }

    @Test
    fun aDepositShowsOneAmountFieldNamedByItsGroup() {
        show(deposit())

        composeRule.onNodeWithText("Cập nhật giá trị").assertExists()
        composeRule.onNodeWithText("Số dư gốc").assertExists()
        composeRule.onNodeWithText("Không đổi").assertExists()
        composeRule.onNodeWithText("Lưu giá trị mới").assertExists()
        composeRule.onNodeWithText("Số lượng").assertDoesNotExist()
    }

    @Test
    fun aBigJumpIsWarnedAndAnOccupiedDayIsAnnounced() {
        show(stock(stockInput.copy(unitPrice = "850000")).copy(replacedValue = BigDecimal("70000000")))

        composeRule
            .onNodeWithText("Giá trị mới chênh +900% so với hiện tại. Kiểm tra lại số 0 trước khi lưu.")
            .assertExists()
        composeRule.onNodeWithText("Ngày này đã có mốc 70.000.000\u00A0₫, lưu sẽ thay mốc đó.").assertExists()
    }

    @Test
    fun missingNumbersAskForThemAndErrorsShowUnderTheirField() {
        show(
            stock(
                stockInput.copy(unitPrice = "0"),
            ).copy(errors = setOf(AssetError.PriceInvalid, AssetError.DateInFuture)),
        )

        composeRule.onNodeWithText("Nhập số lượng và giá để tính").assertExists()
        composeRule.onNodeWithText("Nhập giá để tính giá trị hiện tại.").assertExists()
        composeRule.onNodeWithText("Ngày định giá không được sau hôm nay").assertExists()
    }

    @Test
    fun anEmptyAmountAsksForItAndItsErrorAllowsZero() {
        show(deposit(amount = "").copy(errors = setOf(AssetError.ValuationAmountInvalid)))

        composeRule.onNodeWithText("Nhập số tiền").assertExists()
        composeRule.onNodeWithText("Số tiền phải là số nguyên từ 0 trở lên.").assertExists()
    }

    @Test
    fun closingWithChangesAsksBeforeDiscarding() {
        show(stock().copy(showDiscard = true))

        composeRule.onNodeWithText("Bỏ thay đổi?").assertExists()
        composeRule.onNodeWithText("Bỏ").performClick()
        assertEquals(listOf("discard"), calls)
    }
}
