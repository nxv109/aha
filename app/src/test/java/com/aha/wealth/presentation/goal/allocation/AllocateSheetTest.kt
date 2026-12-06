package com.aha.wealth.presentation.goal.allocation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.goal.AllocationChoice
import com.aha.wealth.domain.goal.AllocationChoices
import com.aha.wealth.domain.goal.allocation.AllocatedAsset
import com.aha.wealth.domain.goal.allocation.AllocationError
import com.aha.wealth.domain.goal.storedGoal
import com.aha.wealth.testing.AmountsVisible
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class AllocateSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()
    private val actions =
        AllocateActions(
            onSelect = { calls += "select:$it" },
            onSave = { calls += "save" },
        )

    /** "Mua xe" (200.000.000 ₫, nothing yet): A has 40% left, FPT all of it. */
    private val car = storedGoal(id = "car", name = "Mua xe", month = null)
    private val deposit =
        AllocationChoice(
            AllocatedAsset("deposit", "Sổ tiết kiệm A", "Vietcombank", AssetStatus.TRACKED, BigDecimal("200000000"), 0),
            free = 40,
        )
    private val fpt =
        AllocationChoice(
            AllocatedAsset("fpt", "FPT", "TCBS", AssetStatus.TRACKED, BigDecimal("85000000"), 0),
            free = 100,
        )
    private val choices = AllocationChoices(car, BigDecimal("200000000"), listOf(deposit, fpt))

    @Test
    fun eachAssetShowsItsPlatformFreeShareAndAmount() {
        composeRule.setContent {
            AmountsVisible { AllocateSheetContent(choices, AllocateSheetState(), actions) }
        }

        composeRule.onNodeWithText("Phân bổ vào Mua xe").assertIsDisplayed()
        composeRule.onNodeWithText("Chỉ phần còn trống của mỗi tài sản mới chọn được.").assertIsDisplayed()
        composeRule.onNodeWithText("Vietcombank · Còn trống 40% · ≈ 80.000.000 ₫").assertIsDisplayed()
        composeRule.onNodeWithText("TCBS · Còn trống 100% · ≈ 85.000.000 ₫").assertIsDisplayed()
        composeRule.onNodeWithText("FPT").performClick()
        composeRule.onNodeWithText("Phân bổ").performScrollTo().performClick()

        assertEquals(listOf("select:fpt", "save"), calls)
    }

    @Test
    fun whileHiddenTheRowsAreMaskedButNotWhatThePercentGives() {
        composeRule.setContent {
            AhaTheme { AllocateSheetContent(choices, AllocateSheetState("deposit", "30"), actions) }
        }

        composeRule.onNodeWithText("Sổ tiết kiệm A").assertIsSelected()
        composeRule.onNodeWithText("80.000.000", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("≈ 60.000.000 ₫").assertIsDisplayed()
    }

    @Test
    fun everyErrorHasItsSentence() {
        var state by mutableStateOf(AllocateSheetState(assetMissing = true))
        composeRule.setContent { AhaTheme { AllocateSheetContent(choices, state, actions) } }

        composeRule.onNodeWithText("Chọn một tài sản.").assertIsDisplayed()
        state = AllocateSheetState("deposit", "0", error = AllocationError.NotWhole)
        composeRule.onNodeWithText("Nhập số nguyên từ 1 đến 100.").assertIsDisplayed()
        state = AllocateSheetState("deposit", "50", error = AllocationError.Exceeds(40))
        composeRule.onNodeWithText("Tài sản này chỉ còn 40% chưa phân bổ.").assertIsDisplayed()
    }

    @Test
    fun withNothingLeftThereIsNothingToPick() {
        composeRule.setContent {
            AhaTheme { AllocateSheetContent(choices.copy(assets = emptyList()), AllocateSheetState(), actions) }
        }

        composeRule.onNodeWithText("Không còn tài sản nào có phần chưa phân bổ.").assertIsDisplayed()
        composeRule.onNodeWithText("Phân bổ").assertDoesNotExist()
    }
}
