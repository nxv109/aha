package com.aha.wealth.presentation.platform.detail

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.platform.Platform
import com.aha.wealth.domain.platform.PlatformHoldings
import com.aha.wealth.domain.platform.PlatformListItem
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class PlatformDetailScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun loaded(note: String?) =
        PlatformDetailUiState.Loaded(
            PlatformListItem(
                Platform("m", "Ví MoMo", PlatformType.E_WALLET, note, PlatformStatus.ACTIVE, null, 1L, 1L),
                PlatformHoldings.NONE,
            ),
        )

    private fun show(state: PlatformDetailUiState) {
        composeRule.setContent {
            AhaTheme {
                PlatformDetailScreen(
                    state = state,
                    onBack = { calls += "back" },
                    onEdit = { calls += "edit:$it" },
                )
            }
        }
    }

    @Test
    fun showsNameTypeNoteTotalAndNoAssets() {
        show(loaded(note = "Ví phụ"))

        composeRule.onNodeWithText("Ví MoMo").assertIsDisplayed()
        composeRule.onNodeWithText("Ví điện tử").assertIsDisplayed()
        composeRule.onNodeWithText("Ví phụ").assertIsDisplayed()
        composeRule.onNodeWithText("Tổng giá trị").assertIsDisplayed()
        composeRule.onNodeWithText("0 ₫").assertIsDisplayed()
        composeRule.onNodeWithText("Chưa có tài sản").assertIsDisplayed()
    }

    @Test
    fun withoutANoteNothingIsShownForIt() {
        show(loaded(note = null))

        composeRule.onNodeWithText("Ví phụ").assertDoesNotExist()
        composeRule.onNodeWithText("Ví điện tử").assertIsDisplayed()
    }

    @Test
    fun menuOffersEditForThisPlatform() {
        show(loaded(note = null))

        composeRule.onNodeWithContentDescription("Thêm lựa chọn").performClick()
        composeRule.onNodeWithText("Sửa").performClick()

        assertEquals(listOf("edit:m"), calls)
    }

    @Test
    fun backArrowLeaves() {
        show(loaded(note = null))

        composeRule.onNodeWithContentDescription("Quay lại").performClick()

        assertEquals(listOf("back"), calls)
    }

    @Test
    fun missingPlatformSaysSo() {
        show(PlatformDetailUiState.Missing)

        composeRule.onNodeWithText("Không tìm thấy nền tảng này").assertIsDisplayed()
    }
}
