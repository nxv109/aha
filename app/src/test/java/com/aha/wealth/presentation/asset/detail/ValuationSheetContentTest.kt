package com.aha.wealth.presentation.asset.detail

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.core.designsystem.MaskedAmount
import com.aha.wealth.domain.asset.AssetError
import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.asset.ValuationInput
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.testing.AmountsVisible
import com.aha.wealth.testing.amountKey
import com.aha.wealth.testing.pressAmountKeys
import com.aha.wealth.testing.pressBackIn
import com.aha.wealth.testing.textField
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

/** S8 and S9 states, drawn without the bottom sheet around them. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class ValuationSheetContentTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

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
            onDelete = { calls += "delete" },
            onConfirmDelete = { calls += "confirmDelete" },
            onDismissDelete = { calls += "keepValuation" },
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

    private fun edit(
        draft: ValuationInput = stockInput,
        canDelete: Boolean = true,
    ) = stock(draft).copy(
        mode = ValuationSheetMode.Edit("v1"),
        initial = stockInput.copy(unitPrice = "85000", date = testToday.minusDays(5)),
        canDelete = canDelete,
    )

    private fun show(state: ValuationSheetState) =
        composeRule.setContent {
            AmountsVisible { ValuationSheetContent(state, actions) }
        }

    @Test
    fun whileAmountsAreHiddenWhatIsTypedShowsButTheReplacedValuationIsHidden() {
        // F-009 H6: nothing provides the setting, so read-only amounts are hidden; the sheet's own numbers are not.
        composeRule.setContent {
            AhaTheme { ValuationSheetContent(stock().copy(replacedValue = BigDecimal("70000000")), actions) }
        }

        composeRule.onNode(hasSetTextAction() and hasText("90.000")).assertExists()
        composeRule.onNodeWithText("1.000 × 90.000\u00A0₫ = 90.000.000\u00A0₫").assertExists()
        composeRule.onNodeWithText("+5.000.000\u00A0₫").assertExists()
        composeRule
            .onNodeWithText("Ngày này đã có mốc ${MaskedAmount.TEXT}, lưu sẽ thay mốc đó.")
            .assertExists()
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

    @Test
    fun anEditShowsItsTitleItsChangeSinceBeforeAndDelete() {
        show(edit())

        composeRule.onNodeWithText("Sửa mốc định giá").assertExists()
        composeRule.onNodeWithText("Cập nhật giá").assertDoesNotExist()
        composeRule.onNodeWithText("+5.000.000\u00A0₫ so với trước khi sửa").assertExists()

        composeRule.onNodeWithText("Lưu").performClick()
        composeRule.onNodeWithText("Xoá mốc").performClick()
        assertEquals(listOf("save", "delete"), calls)
    }

    @Test
    fun theOnlyValuationOffersNoDeleteAndAnotherValuationsDayIsAnError() {
        show(
            edit(
                stockInput.copy(date = testToday.minusDays(9)),
                canDelete = false,
            ).copy(errors = setOf(AssetError.DateTaken)),
        )

        composeRule.onNodeWithText("Xoá mốc").assertDoesNotExist()
        composeRule.onNodeWithText("Ngày này đã có mốc định giá").assertExists()
    }

    @Test
    fun anEditWarnsAgainstTheValuationsOldValue() {
        show(edit(stockInput.copy(unitPrice = "850000")))

        composeRule
            .onNodeWithText("Giá trị mới chênh +900% so với giá trị cũ của mốc. Kiểm tra lại số 0 trước khi lưu.")
            .assertExists()
    }

    @Test
    fun deletingAsksWithTheValuationsDate() {
        show(edit(stockInput.copy(date = testToday)).copy(confirmDelete = true))

        composeRule.onNodeWithText("Xoá mốc ngày 01/12/2026?").assertExists()
        composeRule.onNodeWithText("Giá trị hiện tại sẽ tính lại từ các mốc còn lại.").assertExists()
        composeRule.onNodeWithText("Huỷ").performClick()
        composeRule.onNodeWithText("Xoá").performClick()
        assertEquals(listOf("keepValuation", "confirmDelete"), calls)
    }

    // F-004: a custom group id falls to the generic amount label, so the sheet needs no change.
    @Test
    fun aTotalValueAssetInACustomGroupAsksForTheCurrentValue() {
        show(deposit().copy(categoryId = "c1"))

        composeRule.onNode(hasSetTextAction() and hasText("Giá trị hiện tại")).assertExists()
    }

    @Test
    fun anAmountTypedOnTopOfTheOldOneIsSentAndSaved() {
        composeRule.setContent { AmountsVisible { ValuationSheetContent(deposit(), actions) } }

        composeRule.textField("200.000.000").performClick()
        composeRule.pressAmountKeys("cộng", "5", "000", "000")
        composeRule.onNodeWithText("Lưu giá trị mới").performScrollTo().performClick()

        assertTrue("amount:205000000" in calls)
        assertEquals("save", calls.last())
    }

    @Test
    fun aDivisionByZeroStopsTheSave() {
        composeRule.setContent { AmountsVisible { ValuationSheetContent(deposit(), actions) } }

        composeRule.textField("200.000.000").performClick()
        composeRule.pressAmountKeys("chia", "0")
        composeRule.onNodeWithText("Lưu giá trị mới").performScrollTo().performClick()

        assertFalse("save" in calls)
        composeRule.onNodeWithText("Không chia được cho 0.").assertExists()
    }

    @Test
    fun backInTheSheetFirstClosesOnlyTheKeypad() {
        composeRule.setContent { AmountsVisible { ValuationSheet(deposit(), actions) } }
        composeRule.textField("200.000.000").performClick()
        composeRule.amountKey("Xong").assertIsDisplayed()

        composeRule.pressBackIn(composeRule.textField("200.000.000"))

        composeRule.amountKey("Xong").assertDoesNotExist()
        assertFalse("close" in calls)
    }
}
