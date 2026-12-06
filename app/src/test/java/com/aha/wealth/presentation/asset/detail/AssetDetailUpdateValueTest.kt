package com.aha.wealth.presentation.asset.detail

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.AssetDetail
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.defaultCategory
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.testing.AmountsVisible
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

/** S7 entry points of F-006: the main button, the menu item, the history rows and the snackbar. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class AssetDetailUpdateValueTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()

    private val actions =
        AssetDetailActions(
            onBack = {},
            onOpenPlatform = {},
            onEdit = {},
            onStop = {},
            onConfirmStop = {},
            onReopen = {},
            onDelete = {},
            onConfirmDelete = {},
            onDismissDialog = {},
            onUpdateValue = { calls += "update" },
            onOpenValuation = { calls += "open:$it" },
        )

    private fun loaded(asset: Asset): AssetDetailUiState {
        val byQuantity = asset.valuationMethod == ValuationMethod.QUANTITY_PRICE
        val current =
            Valuation(
                "v1",
                asset.id,
                testToday,
                if (byQuantity) BigDecimal("1000") else null,
                if (byQuantity) BigDecimal("85000") else null,
                BigDecimal("85000000"),
                "VND",
                ValuationSource.MANUAL,
                1L,
            )
        return AssetDetailUiState.Loaded(
            AssetDetail(asset, current, "TCBS", listOf(current), null, defaultCategory(asset.categoryId)),
        )
    }

    private fun show(
        asset: Asset,
        message: ValuationMessage? = null,
        onMessageShown: () -> Unit = {},
    ) = composeRule.setContent {
        AmountsVisible {
            AssetDetailScreen(loaded(asset), actions, message = message, onMessageShown = onMessageShown)
        }
    }

    @Test
    fun aTrackedQuantityAssetOffersToUpdateItsPriceFromTheButtonAndTheMenu() {
        show(storedAsset("fpt", "FPT"))

        composeRule.onNode(hasText("Cập nhật giá") and hasClickAction()).performClick()
        composeRule.onNodeWithContentDescription("Thêm lựa chọn").performClick()
        assertEquals(
            2,
            composeRule.onAllNodesWithText("Cập nhật giá", useUnmergedTree = true).fetchSemanticsNodes().size,
        )

        assertEquals(listOf("update"), calls)
    }

    @Test
    fun aTotalValueAssetOffersToUpdateItsValue() {
        show(
            storedAsset(
                "sav",
                "Sổ",
            ).copy(categoryId = "deposit", valuationMethod = ValuationMethod.TOTAL_VALUE, unit = null),
        )

        composeRule.onNodeWithText("Cập nhật giá trị").assertExists()
    }

    @Test
    fun aStoppedAssetOffersNoUpdate() {
        show(storedAsset("fpt", "FPT", status = AssetStatus.STOPPED))

        composeRule.onNodeWithText("Cập nhật giá").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Thêm lựa chọn").performClick()
        composeRule.onNodeWithText("Cập nhật giá").assertDoesNotExist()
    }

    @Test
    fun aSavedValuationIsAnnouncedInASnackbar() {
        show(storedAsset("fpt", "FPT"), ValuationMessage.Saved(BigDecimal("90000000"), testToday))

        composeRule.waitUntil(5_000) {
            composeRule
                .onAllNodes(hasText("Đã lưu giá trị 90.000.000\u00A0₫ ngày 06/12/2026"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    @Test
    fun aHistoryRowOpensThatValuationAlsoOnAStoppedAsset() {
        show(storedAsset("fpt", "FPT", status = AssetStatus.STOPPED))

        composeRule.onNode(hasText("06/12/2026") and hasClickAction()).performClick()

        assertEquals(listOf("open:v1"), calls)
    }

    @Test
    fun anEditedAndADeletedValuationAreAnnounced() {
        var message: ValuationMessage? by mutableStateOf(ValuationMessage.Edited(testToday))
        composeRule.setContent {
            AmountsVisible {
                AssetDetailScreen(loaded(storedAsset("fpt", "FPT")), actions, message = message, onMessageShown = {})
            }
        }
        waitForText("Đã lưu mốc ngày 06/12/2026")

        message = ValuationMessage.Deleted(testToday.minusDays(5))
        waitForText("Đã xoá mốc ngày 01/12/2026")
    }

    private fun waitForText(text: String) =
        composeRule.waitUntil(5_000) { composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }
}
