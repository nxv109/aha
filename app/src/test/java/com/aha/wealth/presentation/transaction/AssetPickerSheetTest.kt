package com.aha.wealth.presentation.transaction

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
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
class AssetPickerSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val tracked =
        listOf(
            AssetListItem(sampleFpt, sampleValuations[0], "TCBS"),
            AssetListItem(sampleFund, sampleValuations[1], "Vietcombank"),
            AssetListItem(sampleCash, sampleValuations[2], "Vietcombank"),
        )

    private val picked = mutableListOf<String>()

    private fun show(items: List<AssetListItem> = tracked) =
        composeRule.setContent { AmountsVisible { AssetPickerContent("Chọn tài sản", items) { picked += it } } }

    @Test
    fun everyTrackedAssetShowsWithItsPlatformAndValue() {
        show()

        composeRule.onNodeWithText("FPT").assertIsDisplayed()
        composeRule.onNodeWithText("TCBS").assertIsDisplayed()
        composeRule.onNodeWithText("85.000.000 ₫").assertIsDisplayed()
        composeRule.onNodeWithText("Quỹ mở B").performClick()
        assertEquals(listOf("fund-b"), picked)
    }

    @Test
    fun theSearchIgnoresCaseAndDiacritics() {
        show()

        composeRule.onNodeWithText("Tìm theo tên hoặc nền tảng").performTextInput("quy mo")

        composeRule.onNodeWithText("Quỹ mở B").assertIsDisplayed()
        composeRule.onNodeWithText("FPT").assertDoesNotExist()
        composeRule.onNodeWithText("Tài khoản Vietcombank").assertDoesNotExist()
    }

    @Test
    fun theSearchAlsoMatchesThePlatform() {
        show()

        composeRule.onNodeWithText("Tìm theo tên hoặc nền tảng").performTextInput("tcbs")

        composeRule.onNodeWithText("FPT").assertIsDisplayed()
        composeRule.onNodeWithText("Quỹ mở B").assertDoesNotExist()
    }

    @Test
    fun nothingFoundSaysSo() {
        show()

        composeRule.onNodeWithText("Tìm theo tên hoặc nền tảng").performTextInput("vàng")

        composeRule.onNodeWithText("Không tìm thấy tài sản phù hợp.").assertIsDisplayed()
    }

    @Test
    fun aTransferFromVietcombankGoesOnlyToAnotherTotalValueAsset() {
        assertEquals(listOf("fund-b"), transferTargets(tracked, "vcb-cash").map { it.asset.id })
    }
}
