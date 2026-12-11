package com.aha.wealth.presentation.transaction

import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.transaction.FollowUpValuation
import com.aha.wealth.domain.transaction.TransactionInput
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.domain.transaction.sampleCash
import com.aha.wealth.domain.transaction.sampleFpt
import com.aha.wealth.domain.transaction.sampleFund
import com.aha.wealth.domain.transaction.sampleValuations
import com.aha.wealth.domain.transaction.testTransaction
import com.aha.wealth.testing.AmountsVisible
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class PreviewStepTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()

    private val fpt = TransactionAsset(sampleFpt, sampleValuations[0], investing = true)
    private val fund = TransactionAsset(sampleFund, sampleValuations[1], investing = true)
    private val cash = TransactionAsset(sampleCash, sampleValuations[2], investing = false)

    private val buy =
        TransactionInput(
            TransactionType.BUY,
            testToday,
            quantity = "100",
            unitPrice = "90000",
            fee = "13500",
            note = "Mua thêm",
        )

    private fun state(
        draft: TransactionInput = buy,
        asset: TransactionAsset = fpt,
        followUp: FollowUpValuation? = null,
    ) = RecordTransactionState(
        draft = draft,
        initial = TransactionInput(null, testToday),
        today = testToday,
        step = RecordStep.PREVIEW,
        asset = asset,
        costBase = asset.asset.costBasis,
        followUp = followUp,
    )

    private fun show(state: RecordTransactionState) =
        composeRule.setContent {
            AmountsVisible {
                PreviewStep(
                    state,
                    onBack = { calls += "back" },
                    onApplyFollowUpChange = { calls += "switch:$it" },
                    onRecord = { calls += "record" },
                )
            }
        }

    @Test
    fun aBuyIsSummedUpWithHowItCountsAndTheSuggestionOff() {
        show(state(followUp = FollowUpValuation.Quantity(BigDecimal("1100"), BigDecimal("90000"), testToday)))

        composeRule.onNodeWithText("Ghi giao dịch · Bước 3/3").assertExists()
        composeRule.onNodeWithText("06/12/2026").assertExists()
        composeRule.onNodeWithText("Mua · FPT").assertExists()
        composeRule.onNodeWithText("100 cổ phiếu × 90.000 ₫").assertExists()
        composeRule.onNode(hasText("Phí và thuế") and hasText("13.500 ₫")).assertExists()
        composeRule.onNode(hasText("Tổng") and hasText("9.013.500 ₫")).assertExists()
        composeRule.onNode(hasText("Ghi chú") and hasText("Mua thêm")).assertExists()
        composeRule.onNodeWithText("Không tính là nạp/rút.").assertExists()
        composeRule.onNodeWithText("Giá vốn: 80.000.000 ₫ → 89.013.500 ₫").assertExists()
        composeRule
            .onNodeWithText("Aha sẽ thêm mốc định giá ngày 06/12/2026: 1.100 × 90.000 ₫ = 99.000.000 ₫.")
            .assertExists()
        val suggestion = composeRule.onNode(hasText("Cập nhật số lượng thành 1.100 cổ phiếu") and isToggleable())
        suggestion.assertIsOff()

        suggestion.performClick()
        composeRule.onNodeWithText("Ghi giao dịch").performClick()
        composeRule.onNodeWithContentDescription("Quay lại").performClick()
        assertEquals(listOf("switch:true", "record", "back"), calls)
    }

    @Test
    fun aDepositOffersTheNewValueAndCountsAsMoneyIn() {
        val deposit = TransactionInput(TransactionType.DEPOSIT, testToday, amount = "10000000")
        show(state(deposit, fund, FollowUpValuation.Value(BigDecimal("60000000"), testToday)))

        composeRule.onNodeWithText("Cập nhật giá trị thành 60.000.000 ₫").assertExists()
        composeRule.onNode(hasText("Số tiền") and hasText("10.000.000 ₫")).assertExists()
        composeRule.onNodeWithText("Tính là nạp vào phần đầu tư.").assertExists()
    }

    @Test
    fun aTransferNamesBothEnds() {
        val transfer =
            TransactionInput(TransactionType.TRANSFER, testToday, amount = "20000000", counterAssetId = "fund-b")
        show(state(transfer, cash).copy(target = TransactionTarget("fund-b", "Quỹ mở B", investing = true)))

        composeRule.onNodeWithText("Chuyển nội bộ · Tài khoản Vietcombank → Quỹ mở B").assertExists()
        composeRule.onNodeWithText("Tính là nạp vào phần đầu tư.").assertExists()
    }

    @Test
    fun aBackfilledTradeOrDepositAddsToTheCurrentValuation() {
        val current = sampleValuations[0]
        val backfill =
            FollowUpValuation.Quantity(
                BigDecimal("1100"),
                BigDecimal("85000"),
                current.valuationDate,
                replaces = current,
            )
        show(state(buy.copy(date = LocalDate.of(2026, 11, 30)), followUp = backfill))

        composeRule.onNodeWithText("Cộng vào số lượng hiện tại").assertExists()
        composeRule
            .onNodeWithText(
                "Mốc ngày 01/12/2026 đang ghi 1.000 cổ phiếu, mới hơn ngày giao dịch. Bật nếu mốc đó chưa gồm " +
                    "giao dịch này: Aha sẽ sửa mốc thành 1.100 × 85.000 ₫ = 93.500.000 ₫.",
            ).assertExists()
    }

    @Test
    fun aBackfilledDepositAddsToTheCurrentValue() {
        val current = sampleValuations[1]
        val deposit = TransactionInput(TransactionType.DEPOSIT, LocalDate.of(2026, 11, 30), amount = "10000000")
        val backfill = FollowUpValuation.Value(BigDecimal("60000000"), current.valuationDate, replaces = current)
        show(state(deposit, fund, backfill))

        composeRule.onNodeWithText("Cộng vào giá trị hiện tại").assertExists()
        composeRule
            .onNodeWithText(
                "Mốc ngày 01/12/2026 đang ghi 50.000.000 ₫, mới hơn ngày giao dịch. Bật nếu mốc đó chưa gồm " +
                    "giao dịch này: Aha sẽ sửa mốc thành 60.000.000 ₫.",
            ).assertExists()
    }

    @Test
    fun aFeeHasNoSwitch() {
        show(state(TransactionInput(TransactionType.FEE, testToday, amount = "50000")))

        composeRule.onNode(isToggleable()).assertDoesNotExist()
        composeRule.onNodeWithText("Không tính là nạp/rút.").assertExists()
    }

    @Test
    fun theRecordedScreenSaysWhatWasSavedAndWhereToGo() {
        val saved =
            TransactionSaved(
                testTransaction(TransactionType.BUY, "9013500", quantity = "100", unitPrice = "90000"),
                sampleFpt,
                edited = false,
                valuation = sampleValuations[0].copy(value = BigDecimal("99000000"), valuationDate = testToday),
            )
        composeRule.setContent {
            AmountsVisible {
                RecordedStep(saved, fromAsset = true, onDone = { calls += "done" }, onAnother = { calls += "another" })
            }
        }

        composeRule.onNodeWithText("Đã ghi giao dịch").assertExists()
        composeRule.onNodeWithText("Mua · FPT").assertExists()
        composeRule.onNodeWithText("Đã lưu giá trị 99.000.000 ₫ ngày 06/12/2026").assertExists()
        composeRule.onNodeWithText("Có thể sửa hoặc huỷ giao dịch này trong Lịch sử.").assertExists()
        composeRule.onNodeWithText("Về chi tiết tài sản").performClick()
        composeRule.onNodeWithText("Ghi giao dịch khác").performClick()
        assertEquals(listOf("done", "another"), calls)
    }

    @Test
    fun fromTheOverviewTheRecordedScreenGoesBackThereAndHidesTheValue() {
        val saved =
            TransactionSaved(
                testTransaction(TransactionType.DEPOSIT, "10000000"),
                sampleFund,
                edited = false,
                valuation = sampleValuations[1].copy(value = BigDecimal("60000000"), valuationDate = testToday),
            )
        composeRule.setContent { AhaTheme { RecordedStep(saved, fromAsset = false, onDone = {}, onAnother = {}) } }

        composeRule.onNodeWithText("Về Tổng quan").assertExists()
        composeRule.onNodeWithText("Đã lưu giá trị •••••• ₫ ngày 06/12/2026").assertExists()
    }
}
