package com.aha.wealth.presentation.asset.form

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.asset.AssetCategory
import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.customCategory
import com.aha.wealth.domain.asset.defaultCategory
import com.aha.wealth.domain.asset.testPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class AssetEditScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()

    private val actions =
        AssetFormActions(
            onNameChange = { calls += "name:$it" },
            onCategoryChange = { calls += "category:$it" },
            onPlatformChange = { calls += "platform:$it" },
            onAddPlatform = { calls += "addPlatform" },
            onMethodChange = { calls += "method:$it" },
            onUnitChange = { calls += "unit:$it" },
            onQuantityChange = { calls += "quantity:$it" },
            onUnitPriceChange = { calls += "price:$it" },
            onTotalValueChange = { calls += "amount:$it" },
            onDateChange = { calls += "date:$it" },
            onCostBasisChange = { calls += "cost:$it" },
            onNoteChange = { calls += "note:$it" },
            onToggleMore = { calls += "more" },
            onSave = { calls += "save" },
            onBack = { calls += "back" },
            onConfirmDiscard = { calls += "discard" },
            onDismissDiscard = { calls += "keep" },
        )

    private fun show(
        categoryId: String = "stock",
        categories: List<String> = listOf("gold", "stock", "etf", "fund", "bond", "other"),
        extra: List<AssetCategory> = emptyList(),
        units: List<AssetUnit> = listOf(AssetUnit.SHARE),
        unit: AssetUnit? = AssetUnit.SHARE,
        method: ValuationMethod = ValuationMethod.QUANTITY_PRICE,
    ) {
        val draft =
            AssetDraft(
                name = "FPT",
                platformId = "vcb",
                valuationMethod = method,
                unit = unit,
                costBasis = "72000000",
                note = "Mua đợt 1",
                categoryId = categoryId,
            )
        val categoryList = categories.map(::defaultCategory) + extra
        val state =
            AssetFormUiState(
                category = categoryList.firstOrNull { it.id == categoryId } ?: defaultCategory(categoryId),
                draft = draft,
                initialDraft = draft,
                platforms = listOf(testPlatform("vcb", "Vietcombank"), testPlatform("tcb", "Techcombank")),
                moreExpanded = true,
                isLoading = false,
                units = units,
                isEdit = true,
                categories = categoryList,
            )
        composeRule.setContent { AhaTheme { AssetFormScreen(state = state, actions = actions) } }
    }

    private fun text(value: String) = composeRule.onNodeWithText(value, useUnmergedTree = true)

    private fun count(value: String) = composeRule.onAllNodesWithText(value).fetchSemanticsNodes().size

    @Test
    fun theEditFormShowsTheDetailsButNoValueFields() {
        show()

        text("Sửa tài sản").assertIsDisplayed()
        text("Cách định giá").assertIsDisplayed()
        text("Số lượng × giá").assertIsDisplayed()
        text("Đơn vị").assertIsDisplayed()
        text("cổ phiếu").assertIsDisplayed()
        text("Giá vốn (tổng số tiền đã bỏ ra)").performScrollTo().assertIsDisplayed()
        text("Mua đợt 1").performScrollTo().assertIsDisplayed()
        listOf("Số lượng", "Giá trị hiện tại", "Ngày định giá", "Tổng giá trị", "Thêm tài sản").forEach {
            assertEquals(it, 0, count(it))
        }
    }

    @Test
    fun editingCashKeepsItsCostBasisInTheOptionalSectionWithNoOffer() {
        show(
            categoryId = "cash",
            categories = listOf("cash"),
            units = emptyList(),
            unit = null,
            method = ValuationMethod.TOTAL_VALUE,
        )

        val more = text("Thông tin thêm (tuỳ chọn)").fetchSemanticsNode().positionInRoot.y
        val cost = text("Giá vốn (tổng số tiền đã bỏ ra)").fetchSemanticsNode().positionInRoot.y
        assertTrue("the cost basis sits in the optional section", more < cost)
        assertEquals(1, count("Giá vốn (tổng số tiền đã bỏ ra)"))
        assertEquals(0, count("Bạn mua với đúng giá hiện tại?"))
    }

    @Test
    fun theGroupIsChosenFromTheAllowedList() {
        show()

        text("Loại: Cổ phiếu").performClick()
        text("Vàng").performClick()

        assertEquals(listOf("category:gold"), calls)
        assertEquals(0, count("Tiền gửi"))
    }

    @Test
    fun aGroupWithSeveralUnitsOffersThemAsChoices() {
        show(categoryId = "gold", units = listOf(AssetUnit.CHI, AssetUnit.LUONG, AssetUnit.GRAM), unit = AssetUnit.CHI)

        text("lượng").performClick()

        assertEquals(listOf("unit:LUONG"), calls)
    }

    @Test
    fun aLockedUnitAndASingleGroupShowNoChoice() {
        show(categories = listOf("stock"), units = emptyList())

        assertEquals(0, count("Đơn vị"))
        text("Loại: Cổ phiếu").performClick()
        assertEquals(0, count("Vàng"))
        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun aTotalValueAssetShowsItsMethodAsText() {
        show(
            categoryId = "deposit",
            categories = listOf("cash", "deposit"),
            units = emptyList(),
            unit = null,
            method = ValuationMethod.TOTAL_VALUE,
        )

        text("Tổng giá trị").assertIsDisplayed()
        assertEquals(0, count("Số dư gốc"))
    }

    @Test
    fun aCustomGroupIsOfferedByItsNameAndShownByItWhenChosen() {
        show(
            categoryId = "c1",
            categories = listOf("cash", "deposit"),
            extra = listOf(customCategory("c1", "Bảo hiểm")),
            units = emptyList(),
            unit = null,
            method = ValuationMethod.TOTAL_VALUE,
        )

        text("Loại: Bảo hiểm").performClick()
        text("Tiền mặt").assertIsDisplayed()
        text("Bảo hiểm").assertIsDisplayed()
    }
}
