package com.aha.wealth.presentation.transaction

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.asset.AssetListItem
import com.aha.wealth.domain.transaction.sampleCash
import com.aha.wealth.domain.transaction.sampleFpt
import com.aha.wealth.domain.transaction.sampleFund
import com.aha.wealth.domain.transaction.sampleValuations
import com.aha.wealth.testing.AmountsVisible
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class ChooseAssetStepTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val tracked =
        listOf(
            AssetListItem(sampleFpt, sampleValuations[0], "TCBS"),
            AssetListItem(sampleFund, sampleValuations[1], "Vietcombank"),
            AssetListItem(sampleCash, sampleValuations[2], "Vietcombank"),
        )

    private val calls = mutableListOf<String>()

    @Composable
    private fun Step() = ChooseAssetStep(tracked, onPick = { calls += it }, onClose = { calls += "close" })

    private fun show() = composeRule.setContent { AmountsVisible { Step() } }

    @Test
    fun everyTrackedAssetShowsWhatItHoldsAndPickingOneHandsItBack() {
        show()

        composeRule.onNodeWithText("Ghi giao dịch · Bước 1/3").assertExists()
        composeRule.onNodeWithText("Chọn tài sản").assertExists()
        composeRule.onNodeWithText("Chọn tài sản có giao dịch").assertExists()
        composeRule.onNode(hasText("FPT") and hasText("1.000 cổ phiếu") and hasText("85.000.000 ₫")).assertExists()
        composeRule.onNode(hasText("Tài khoản Vietcombank") and hasText("Số dư")).assertExists()

        composeRule.onNodeWithText("Quỹ mở B").performClick()
        composeRule.onNodeWithContentDescription("Đóng").performClick()
        assertEquals(listOf("fund-b", "close"), calls)
    }

    @Test
    fun theSearchIgnoresDiacriticsAndSaysWhenNothingMatches() {
        show()

        composeRule.onNodeWithText("Tìm theo tên hoặc nền tảng").performTextInput("quy mo")
        composeRule.onNodeWithText("Quỹ mở B").assertExists()
        composeRule.onNodeWithText("FPT").assertDoesNotExist()

        composeRule.onNodeWithContentDescription("Tìm tài sản").performTextInput("zzz")
        composeRule.onNodeWithText("Không tìm thấy tài sản phù hợp.").assertExists()
    }

    @Test
    fun hiddenAmountsAreMaskedButNotTheQuantities() {
        composeRule.setContent { AhaTheme { Step() } }

        composeRule.onNode(hasText("FPT") and hasText("1.000 cổ phiếu") and hasText("•••••• ₫")).assertExists()
        composeRule.onNodeWithText("85.000.000", substring = true).assertDoesNotExist()
    }
}
