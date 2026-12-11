package com.aha.wealth.presentation.transaction

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.transaction.TransactionError
import com.aha.wealth.domain.transaction.TransactionInput
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.domain.transaction.sampleCash
import com.aha.wealth.domain.transaction.sampleFpt
import com.aha.wealth.domain.transaction.sampleValuations
import com.aha.wealth.testing.AmountsVisible
import com.aha.wealth.testing.amountKey
import com.aha.wealth.testing.pressAmountKeys
import com.aha.wealth.testing.textField
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class RecordTransactionScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val calls = mutableListOf<String>()

    private val actions =
        RecordTransactionActions(
            onTypeChange = { calls += "type:$it" },
            onExternalMoneyChange = { calls += "external:$it" },
            onSave = { calls += "save" },
            onPreview = { calls += "preview" },
            onBack = { calls += "back" },
            onConfirmDiscard = { calls += "discard" },
            onDismissDiscard = { calls += "keep" },
            onChangeAsset = { calls += "changeAsset" },
            onPickTarget = { calls += "pickTarget" },
        )

    private val fpt = TransactionAsset(sampleFpt, sampleValuations[0], investing = true)
    private val cash = TransactionAsset(sampleCash, sampleValuations[2], investing = false)

    private fun state(
        draft: TransactionInput = TransactionInput(null, testToday),
        asset: TransactionAsset? = fpt,
    ) = RecordTransactionState(
        draft = draft,
        initial = TransactionInput(null, testToday),
        today = testToday,
        asset = asset,
        initialAssetId = asset?.asset?.id,
        assetLocked = asset != null,
        costBase = asset?.asset?.costBasis,
    )

    private val buy =
        TransactionInput(TransactionType.BUY, testToday, quantity = "100", unitPrice = "90000", fee = "13500")

    private fun show(state: RecordTransactionState) =
        composeRule.setContent { AmountsVisible { RecordTransactionScreen(state, actions) } }

    private fun count(text: String) = composeRule.onAllNodesWithText(text).fetchSemanticsNodes().size

    @Test
    fun fromFptTheAssetIsLockedWithSixChips() {
        show(state())

        composeRule.onNodeWithText("Chi tiết giao dịch").assertIsDisplayed()
        composeRule.onNodeWithText("FPT").assertIsDisplayed()
        listOf("Mua", "Bán", "Nhận lãi", "Nhận cổ tức", "Phí", "Khác").forEach { assertEquals(it, 1, count(it)) }
        assertEquals(0, count("Nạp tiền"))
        composeRule.onNodeWithText("Bán").performClick()
        assertEquals(listOf("type:SELL"), calls)
    }

    @Test
    fun aBuyShowsItsSumAndHowTheCostBasisMoves() {
        show(state(buy))

        composeRule.onNodeWithText("Số lượng (cổ phiếu)").assertIsDisplayed()
        composeRule.onNodeWithText("Giá 1 cổ phiếu").assertIsDisplayed()
        composeRule.onNodeWithText("100 × 90.000 ₫ + phí 13.500 ₫ = 9.013.500 ₫").performScrollTo()
        composeRule.onNodeWithText("Giá vốn: 80.000.000 ₫ → 89.013.500 ₫").performScrollTo()
        composeRule.onNodeWithText("Tiền mới từ ngoài vào").performScrollTo().performClick()
        assertEquals(listOf("external:true"), calls)
    }

    @Test
    fun anAssetWithoutCostBasisSaysSo() {
        val noCost = fpt.copy(asset = sampleFpt.copy(costBasis = null))
        show(state(buy, noCost))

        composeRule.onNodeWithText("Tài sản chưa có giá vốn nên giao dịch này không đổi giá vốn.").performScrollTo()
    }

    @Test
    fun sellingMoreThanHeldWarnsUnderTheQuantity() {
        show(state(buy.copy(type = TransactionType.SELL, quantity = "2000", fee = "")))

        composeRule.onNodeWithText("Số lượng bán lớn hơn số đang có (1.000 cổ phiếu).").performScrollTo()
        composeRule.onNodeWithText("Rút tiền ra ngoài").performScrollTo()
    }

    @Test
    fun theErrorsUseTheSpecsWords() {
        val errors =
            setOf(
                TransactionError.QuantityInvalid,
                TransactionError.PriceInvalid,
                TransactionError.FeeInvalid,
                TransactionError.DateInFuture,
                TransactionError.NoteTooLong,
            )
        show(state(buy).copy(errors = errors, attempted = true))

        listOf(
            "Nhập số lượng lớn hơn 0.",
            "Nhập giá lớn hơn 0.",
            "Phí phải là số nguyên từ 0 trở lên.",
            "Ngày giao dịch không được sau hôm nay",
            "Ghi chú tối đa 500 ký tự.",
        ).forEach { composeRule.onNodeWithText(it).performScrollTo() }
    }

    @Test
    fun anAssetPickedOnTheFirstStepCanBeChangedAndThePreviewIsPinned() {
        show(state().copy(assetLocked = false))

        composeRule.onNodeWithText("Ghi giao dịch · Bước 2/3").assertExists()
        composeRule.onNodeWithText("Chi tiết giao dịch").assertExists()
        composeRule.onNodeWithText("1.000 cổ phiếu · 85.000.000 ₫").assertExists()
        composeRule.onNodeWithText("Đổi").performClick()
        composeRule.onNodeWithContentDescription("Quay lại").performClick()
        composeRule.onNodeWithText("Xem trước tác động").assertIsDisplayed().performClick()
        assertEquals(listOf("changeAsset", "back", "preview"), calls)
    }

    @Test
    fun fromS7TheAssetHasNoChangeAndTheStepCloses() {
        show(state(asset = cash))

        composeRule.onNodeWithText("Số dư 30.000.000 ₫").assertExists()
        composeRule.onNodeWithText("Đổi").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Đóng").performClick()
        assertEquals(listOf("back"), calls)
    }

    @Test
    fun aMissingTypeIsSaidUnderTheChips() {
        show(state().copy(errors = setOf(TransactionError.TypeMissing), attempted = true))

        composeRule.onNodeWithText("Chọn loại giao dịch.").assertIsDisplayed()
    }

    @Test
    fun aTransferPicksItsTargetAndSaysHowItCounts() {
        val transfer =
            TransactionInput(TransactionType.TRANSFER, testToday, amount = "5000000", counterAssetId = "fund-b")
        show(state(transfer, cash).copy(target = TransactionTarget("fund-b", "Quỹ mở B", investing = true)))

        composeRule.onNodeWithText("Chuyển đến").assertIsDisplayed()
        composeRule.onNodeWithText("Quỹ mở B").performClick()
        composeRule.onNodeWithText("Tính là nạp vào phần đầu tư.").performScrollTo()
        assertEquals(listOf("pickTarget"), calls)
    }

    @Test
    fun aFeeAsksForTheFeeAmountAndOtherTypesForTheAmount() {
        show(state(TransactionInput(TransactionType.FEE, testToday)))
        composeRule.onNodeWithText("Số tiền phí").assertIsDisplayed()
    }

    @Test
    fun theFooterSaysTransactionsAreALog() {
        show(state(TransactionInput(TransactionType.INTEREST, testToday)))

        composeRule.onNodeWithText("Số tiền").assertIsDisplayed()
        composeRule.onNodeWithText("Ghi chú (tuỳ chọn)").performScrollTo()
        composeRule.onNodeWithText("Giao dịch là nhật ký, không tự đổi giá trị hiện tại của tài sản.").performScrollTo()
    }

    @Test
    fun closingAfterTypingAsksToDiscard() {
        show(state(buy).copy(showDiscard = true))

        composeRule.onNodeWithText("Bỏ thay đổi?").assertIsDisplayed()
        composeRule.onNodeWithText("Bỏ").performClick()
        assertEquals(listOf("discard"), calls)
    }

    @Test
    fun anEditIsTitledSoWithTheAssetLocked() {
        show(state(buy).copy(editingId = "tx-1"))

        composeRule.onNodeWithText("Sửa giao dịch").assertIsDisplayed()
        composeRule.onNodeWithText("Bước", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Đổi").assertDoesNotExist()
        composeRule.onNodeWithText("Lưu giao dịch").performClick()
        assertEquals(listOf("save"), calls)
    }

    private fun showTyping(initial: RecordTransactionState): () -> RecordTransactionState {
        var current by mutableStateOf(initial)
        composeRule.setContent {
            AmountsVisible {
                RecordTransactionScreen(
                    current,
                    actions.copy(
                        onAmountChange = { current = current.copy(draft = current.draft.copy(amount = it)) },
                        onUnitPriceChange = { current = current.copy(draft = current.draft.copy(unitPrice = it)) },
                        onPreview = { calls += "preview:${current.draft.amount}" },
                    ),
                )
            }
        }
        return { current }
    }

    private fun pressBack() {
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    @Test
    fun anAmountTypedOnTheKeypadIsWorkedOutAndSaved() {
        showTyping(state(TransactionInput(TransactionType.OTHER, testToday)))

        composeRule.textField("Số tiền").performClick()
        composeRule.pressAmountKeys("5", "000", "000", "cộng", "2", "000", "000")
        composeRule.onNodeWithText("Xem trước tác động").performClick()

        assertEquals(listOf("preview:7000000"), calls)
        composeRule.textField("7.000.000").assertExists()
    }

    @Test
    fun aDivisionByZeroStopsTheSave() {
        showTyping(state(TransactionInput(TransactionType.OTHER, testToday)))

        composeRule.textField("Số tiền").performClick()
        composeRule.pressAmountKeys("1", "000", "chia", "0")
        composeRule.onNodeWithText("Xem trước tác động").performClick()

        assertEquals(emptyList<String>(), calls)
        composeRule.onNodeWithText("Không chia được cho 0.").assertExists()
    }

    @Test
    fun theBuySumFollowsAPriceTypedAsAnExpression() {
        val current = showTyping(state(TransactionInput(TransactionType.BUY, testToday, quantity = "100")))

        composeRule.textField("90.000").assertDoesNotExist()
        composeRule.onNode(hasSetTextAction() and hasText("Giá 1 cổ phiếu")).performClick()
        composeRule.pressAmountKeys("4", "5", "000", "nhân", "2")

        assertEquals("90000", current().draft.unitPrice)
        val sums = composeRule.onAllNodes(hasText("9.000.000", substring = true) and !hasSetTextAction())
        assertTrue(sums.fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun backWithTheKeypadOpenOnlyClosesTheKeypad() {
        showTyping(state(TransactionInput(TransactionType.OTHER, testToday)))
        composeRule.textField("Số tiền").performClick()
        composeRule.amountKey("Xong").assertIsDisplayed()

        pressBack()

        composeRule.amountKey("Xong").assertDoesNotExist()
        assertEquals(emptyList<String>(), calls)
    }
}
