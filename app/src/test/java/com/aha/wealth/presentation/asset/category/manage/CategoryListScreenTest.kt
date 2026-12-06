package com.aha.wealth.presentation.asset.category.manage

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.asset.AssetCategoryStatus
import com.aha.wealth.domain.asset.CategoryListItem
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.customCategory
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class CategoryListScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()

    private val crypto = CategoryListItem(customCategory("c1", "Tiền điện tử", ValuationMethod.QUANTITY_PRICE), 1)
    private val insurance = CategoryListItem(customCategory("c2", "Bảo hiểm", sortOrder = 101), 0)
    private val car = CategoryListItem(customCategory("c3", "Xe", status = AssetCategoryStatus.ARCHIVED), 0)

    private fun show(state: CategoryListUiState) =
        composeRule.setContent {
            AhaTheme {
                CategoryListScreen(
                    state = state,
                    onBack = { calls += "back" },
                    onAddCategory = { calls += "add" },
                    onOpenCategory = { calls += "open:$it" },
                    onToggleArchived = { calls += "toggle" },
                )
            }
        }

    @Test
    fun noOwnGroupInvitesToCreateOne() {
        show(CategoryListUiState(isLoading = false))

        composeRule.onNodeWithText("Nhóm tài sản").assertIsDisplayed()
        composeRule.onNodeWithText("Chưa có nhóm nào của bạn").assertIsDisplayed()
        composeRule
            .onNodeWithText(
                "Tạo nhóm cho những tài sản không thuộc 9 nhóm có sẵn, như tiền điện tử hay bảo hiểm có tích luỹ.",
            ).assertIsDisplayed()
        composeRule.onNodeWithText("Tạo nhóm").performClick()
        composeRule.onNodeWithContentDescription("Quay lại").performClick()

        assertEquals(listOf("add", "back"), calls)
    }

    @Test
    fun eachGroupShowsItsTrackedCountAndMethodAndOpensOnTap() {
        show(CategoryListUiState(isLoading = false, active = listOf(crypto, insurance)))

        composeRule
            .onNodeWithText("9 nhóm mặc định luôn có sẵn và không đổi được. Nhóm bạn tạo nằm ở đây.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("1 tài sản · Số lượng × giá", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("0 tài sản · Tổng giá trị", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Tiền điện tử", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Nhóm mới").performClick()

        assertEquals(listOf("open:c1", "add"), calls)
    }

    @Test
    fun archivedGroupsWaitFoldedUnderTheirCount() {
        show(CategoryListUiState(isLoading = false, active = listOf(crypto), archived = listOf(car)))

        composeRule.onNodeWithText("Đã lưu trữ (1)").performClick()
        composeRule.onNodeWithText("Xe", useUnmergedTree = true).assertDoesNotExist()

        assertEquals(listOf("toggle"), calls)
    }

    @Test
    fun anOpenArchivedSectionShowsItsGroups() {
        show(
            CategoryListUiState(
                isLoading = false,
                active = listOf(crypto),
                archived = listOf(car),
                archivedExpanded = true,
            ),
        )

        composeRule.onNodeWithText("Xe", useUnmergedTree = true).performClick()

        assertEquals(listOf("open:c3"), calls)
    }

    @Test
    fun withoutArchivedGroupsThereIsNoArchivedSection() {
        show(CategoryListUiState(isLoading = false, active = listOf(crypto)))

        composeRule.onNodeWithText("Đã lưu trữ", substring = true).assertDoesNotExist()
    }
}
