package com.aha.wealth.presentation.asset.list

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import com.aha.wealth.domain.asset.AssetOverview
import com.aha.wealth.domain.asset.filter.AssetFilter
import com.aha.wealth.domain.asset.filter.AssetQuery
import com.aha.wealth.domain.asset.filter.AssetSearchResult
import com.aha.wealth.domain.asset.filter.AssetSort
import com.aha.wealth.domain.asset.filter.FilterOptions
import com.aha.wealth.domain.asset.filter.FilterSampleData
import com.aha.wealth.domain.asset.filter.StatusFilter
import com.aha.wealth.testing.AmountsVisible
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

/** S4 of F-015: the search field, the group chips, the "Lọc" button, the count line and the no-result state. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class AssetListSearchScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun stateOf(
        query: AssetQuery = AssetQuery(),
        searchText: String = query.text,
    ): AssetListUiState {
        val items = FilterSampleData.all
        val overview = AssetOverview(4, BigDecimal(490_000_000), emptyList(), listOf(FilterSampleData.goldRing))
        return AssetListUiState(
            AssetSearchResult(
                query,
                overview,
                AssetFilter.apply(items, FilterSampleData.categories, FilterSampleData.allocations, query),
                FilterOptions.of(items, emptyList()),
            ),
            searchText,
            query,
        )
    }

    private fun show(state: AssetListUiState) {
        composeRule.setContent {
            AmountsVisible {
                AssetListScreen(
                    state = state,
                    onAddAsset = {},
                    onOpenAsset = {},
                    onSearchChange = { calls += "search:$it" },
                    onCategory = { calls += "category:$it" },
                    onOpenFilters = { calls += "filters" },
                    onClearAll = { calls += "clear" },
                )
            }
        }
    }

    @Test
    fun theSearchFieldHintsWhatItSearchesAndSendsWhatIsTyped() {
        show(stateOf())

        composeRule.onNodeWithText("Tên, nền tảng, ghi chú").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Xoá tìm kiếm").assertDoesNotExist()
        composeRule.onNode(hasSetTextAction() and hasContentDescription("Tìm tài sản")).performTextInput("tiet")

        assertEquals(listOf("search:tiet"), calls)
    }

    @Test
    fun aSearchShowsTheMatchesTheirCountAndAWayToClearIt() {
        show(stateOf(AssetQuery("tiet kiem")))

        composeRule.onNodeWithText("Sổ tiết kiệm 12 tháng").assertIsDisplayed()
        composeRule.onNodeWithText("Sổ tiết kiệm online").assertIsDisplayed()
        composeRule.onNodeWithText("FPT").assertDoesNotExist()
        composeRule.onNodeWithText("2 tài sản").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Xoá tìm kiếm").performClick()

        assertEquals(listOf("search:"), calls)
    }

    @Test
    fun groupChipsChooseAGroupWithoutCountingAsAFilter() {
        show(stateOf(AssetQuery(categoryId = "stock")))

        listOf("Tất cả", "Tiền gửi", "Cổ phiếu", "ETF").forEach {
            composeRule.onNode(hasClickAction() and hasText(it)).assertExists()
        }
        composeRule.onNodeWithText("FPT").assertIsDisplayed()
        composeRule.onNodeWithText("Sổ tiết kiệm online").assertDoesNotExist()
        composeRule.onNodeWithText("Lọc").assertIsDisplayed()

        composeRule.onNode(hasClickAction() and hasText("Tất cả")).performClick()
        composeRule.onNode(hasClickAction() and hasText("ETF")).performClick()

        assertEquals(listOf("category:null", "category:etf"), calls)
    }

    @Test
    fun theFilterButtonCountsTheSheetChoicesAndOpensIt() {
        show(stateOf(AssetQuery(platformId = "tcbs")))

        composeRule.onNodeWithText("Lọc · 1").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Lọc và sắp xếp, đang bật 1").performClick()

        assertEquals(listOf("filters"), calls)
    }

    @Test
    fun noMatchSaysSoAndOffersToClearEverything() {
        show(stateOf(AssetQuery("xyz")))

        composeRule.onNodeWithText("Không có tài sản phù hợp").assertIsDisplayed()
        composeRule.onNodeWithText("Thử từ khoá khác hoặc bỏ bớt bộ lọc.").assertIsDisplayed()
        composeRule.onNodeWithText("Xoá tìm kiếm và bộ lọc").performClick()

        assertEquals(listOf("clear"), calls)
    }

    @Test
    fun stoppedAssetsAloneAreCountedWithoutATotal() {
        show(stateOf(AssetQuery(status = StatusFilter.STOPPED)))

        composeRule.onNodeWithText("1 tài sản đã ngừng theo dõi").assertIsDisplayed()
        composeRule.onNodeWithText("Vàng nhẫn").assertIsDisplayed()
        // The group header and the row: no total on the count line.
        assertEquals(
            2,
            composeRule
                .onAllNodesWithText("80.000.000", substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes()
                .size,
        )
        composeRule.onNodeWithText("490.000.000", substring = true, useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNode(hasClickAction() and hasText("Tiền gửi")).assertDoesNotExist()
    }

    @Test
    fun allShowsTheStoppedAssetsAfterTheGroupsWithoutATapToOpenThem() {
        show(stateOf(AssetQuery(status = StatusFilter.ALL)))

        composeRule.onNodeWithText("5 tài sản").assertIsDisplayed()
        composeRule.onNodeWithText("Đã ngừng theo dõi (1)").assertExists()
        composeRule.onNodeWithText("Vàng nhẫn").assertExists()
    }

    @Test
    fun theEmptyListHasNoSearchAndNoFilter() {
        val empty = AssetOverview(0, BigDecimal.ZERO, emptyList(), emptyList())
        show(
            AssetListUiState(
                AssetSearchResult(
                    AssetQuery(),
                    empty,
                    AssetFilter.apply(emptyList(), emptyMap(), emptyList(), AssetQuery()),
                    FilterOptions.of(emptyList(), emptyList()),
                ),
            ),
        )

        composeRule.onNodeWithText("Chưa có tài sản nào").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Tìm tài sản").assertDoesNotExist()
        composeRule.onNodeWithText("Lọc").assertDoesNotExist()
    }

    @Test
    fun theFilterButtonIsAsTallAsTheSearchField() {
        show(stateOf(AssetQuery(sort = AssetSort.NAME)))

        val field = composeRule.onNode(hasSetTextAction()).getUnclippedBoundsInRoot()
        val button =
            composeRule
                .onNodeWithContentDescription(
                    "Lọc và sắp xếp",
                    substring = true,
                ).getUnclippedBoundsInRoot()

        assertEquals(field.bottom - field.top, button.bottom - button.top)
    }

    @Test
    fun searchOnTheKeyboardLetsGoOfTheField() {
        show(stateOf())
        val field = composeRule.onNode(hasSetTextAction())
        field.performClick().assertIsFocused()

        field.performImeAction()

        field.assertIsNotFocused()
    }

    @Test
    fun openingTheFiltersLetsGoOfTheField() {
        show(stateOf())
        val field = composeRule.onNode(hasSetTextAction())
        field.performClick().assertIsFocused()

        composeRule.onNodeWithContentDescription("Lọc và sắp xếp", substring = true).performClick()

        field.assertIsNotFocused()
        assertEquals(listOf("filters"), calls)
    }
}
