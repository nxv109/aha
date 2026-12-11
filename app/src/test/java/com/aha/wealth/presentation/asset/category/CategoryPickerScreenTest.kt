package com.aha.wealth.presentation.asset.category

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.asset.AssetCategory
import com.aha.wealth.domain.asset.DefaultAssetCategories
import com.aha.wealth.domain.asset.customCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class CategoryPickerScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val picked = mutableListOf<String>()
    private var closes = 0
    private var adds = 0
    private var manages = 0

    private fun show(categories: List<AssetCategory> = DefaultAssetCategories.all) =
        composeRule.setContent {
            AhaTheme {
                CategoryPickerScreen(
                    categories,
                    onPick = { picked += it },
                    onClose = { closes++ },
                    onAddCategory = { adds++ },
                    onManageCategories = { manages++ },
                )
            }
        }

    @Test
    fun showsTheNineGroupsWithTheirHints() {
        show()

        composeRule.onNodeWithText("Chọn loại tài sản").assertIsDisplayed()
        composeRule.onNodeWithText("Bạn đang thêm loại tài sản nào?").assertIsDisplayed()
        listOf(
            "Tiền mặt" to "Ví, tiền mặt cá nhân",
            "Tiền gửi" to "Tiết kiệm có kỳ hạn",
            "Vàng" to "Theo chỉ, lượng hoặc gram",
            "Cổ phiếu" to "Mã cổ phiếu và số lượng",
            "ETF" to "Chứng chỉ quỹ ETF",
            "Quỹ mở" to "Số chứng chỉ quỹ và NAV",
            "Trái phiếu" to "Số lượng và giá",
            "Bất động sản" to "Giá trị ước tính",
            "Tài sản khác" to "Giá trị do bạn cập nhật",
        ).forEach { (name, hint) ->
            composeRule.onNodeWithText(name, useUnmergedTree = true).performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText(hint, useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun tappingAGroupPicksItAndCloseLeaves() {
        show()

        composeRule.onNodeWithText("Tiền gửi", useUnmergedTree = true).performClick()
        composeRule.onNodeWithContentDescription("Đóng").performClick()

        assertEquals(listOf("deposit"), picked)
        assertEquals(1, closes)
    }

    @Test
    fun theOwnersGroupsFollowTheDefaultOnesAndArePickedById() {
        show(DefaultAssetCategories.all + customCategory("c1", "Bảo hiểm"))

        composeRule.onNodeWithText("Bảo hiểm", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Nhóm của bạn", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Bảo hiểm", useUnmergedTree = true).performClick()

        assertEquals(listOf("c1"), picked)
    }

    @Test
    fun theDashedNewGroupCardClosesTheGridAndOpensTheGroupForm() {
        show()

        composeRule.onNodeWithText("Nhóm mới", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        val lastCard = composeRule.onNodeWithText("Tài sản khác", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val newGroup = composeRule.onNodeWithText("Nhóm mới", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(newGroup.top > lastCard.bottom)
        composeRule.onNodeWithText("Nhóm mới", useUnmergedTree = true).performClick()

        assertEquals(1, adds)
        assertEquals(emptyList<String>(), picked)
    }

    @Test
    fun manageGroupsInTheTopBarOpensTheGroupList() {
        show()

        composeRule.onNodeWithText("Quản lý nhóm").performClick()

        assertEquals(1, manages)
    }

    @Test
    fun pickingAGroupIsTheFirstOfFourSteps() {
        show()

        composeRule.onNodeWithText("Bước 1/4").assertIsDisplayed()
        composeRule.onNodeWithText("Chọn một loại để tiếp tục").assertIsDisplayed()
    }
}
