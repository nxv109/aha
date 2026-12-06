package com.aha.wealth.presentation.goal.allocation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.goal.AllocationChoice
import com.aha.wealth.domain.goal.allocation.AllocatedAsset
import com.aha.wealth.domain.goal.allocation.AllocationError
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class EditAllocationSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()
    private val actions =
        EditAllocationActions(
            onSave = { calls += "save" },
            onRemove = { calls += "remove" },
        )

    /** "Quỹ khẩn cấp" holds 60% of A; no other goal holds any. */
    private val deposit =
        AllocationChoice(
            AllocatedAsset(
                "deposit",
                "Sổ tiết kiệm A",
                "Vietcombank",
                AssetStatus.TRACKED,
                BigDecimal("200000000"),
                60,
            ),
            free = 100,
        )

    @Test
    fun aTrackedAssetShowsWhatThePercentGivesAndWhatIsLeft() {
        // What the field gives is not masked while amounts are hidden.
        composeRule.setContent {
            AhaTheme { EditAllocationSheetContent(deposit, EditAllocationState("deposit", "60"), actions) }
        }

        composeRule.onNodeWithText("Sổ tiết kiệm A").assertIsDisplayed()
        composeRule.onNodeWithText("Phần trăm phân bổ").assertIsDisplayed()
        composeRule.onNodeWithText("≈ 120.000.000 ₫").assertIsDisplayed()
        composeRule.onNodeWithText("Còn trống thêm 40%").assertIsDisplayed()
        composeRule.onNodeWithText("Lưu").performClick()
        composeRule.onNodeWithText("Gỡ phân bổ").performClick()

        assertEquals(listOf("save", "remove"), calls)
    }

    @Test
    fun aStoppedAssetSaysItOnlyShrinks() {
        val stopped = deposit.copy(asset = deposit.asset.copy(status = AssetStatus.STOPPED))
        var state by mutableStateOf(EditAllocationState("deposit", "60"))
        composeRule.setContent { AhaTheme { EditAllocationSheetContent(stopped, state, actions) } }

        composeRule.onNodeWithText("Tài sản đã ngừng theo dõi, chỉ giảm hoặc gỡ được.").assertIsDisplayed()
        composeRule.onNodeWithText("Còn trống thêm", substring = true).assertDoesNotExist()
        state = EditAllocationState("deposit", "70", AllocationError.StoppedCannotGrow)
        composeRule.onNodeWithText("Tài sản đã ngừng theo dõi, chỉ giảm hoặc gỡ được.").assertIsDisplayed()
    }

    @Test
    fun theOtherErrorsHaveTheirSentences() {
        var state by mutableStateOf(EditAllocationState("deposit", "", AllocationError.NotWhole))
        composeRule.setContent { AhaTheme { EditAllocationSheetContent(deposit, state, actions) } }

        composeRule.onNodeWithText("Nhập số nguyên từ 1 đến 100.").assertIsDisplayed()
        state = EditAllocationState("deposit", "120", AllocationError.Exceeds(100))
        composeRule.onNodeWithText("Tài sản này chỉ còn 100% chưa phân bổ.").assertIsDisplayed()
    }
}
