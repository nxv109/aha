package com.aha.wealth.presentation.settings.stale

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.asset.DefaultAssetCategories
import com.aha.wealth.domain.stale.DefaultStaleThresholds
import com.aha.wealth.domain.stale.StaleThreshold
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class StaleThresholdsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val thresholds =
        DefaultAssetCategories.all.map { StaleThreshold(it, it.staleAfterDays, DefaultStaleThresholds.of(it.id)) }
    private val bond = thresholds.first { it.category.id == "bond" }

    private val calls = mutableListOf<String>()

    private val actions =
        StaleThresholdsActions(
            onBack = { calls += "back" },
            onOpen = { calls += "open:$it" },
            onSave = { id, days -> calls += "save:$id:$days" },
            onRequestReset = { calls += "requestReset" },
            onConfirmReset = { calls += "confirmReset" },
            onDismissDialog = { calls += "dismiss" },
            onMessageShown = { calls += "shown" },
        )

    private fun show(
        dialog: StaleThresholdsDialog? = null,
        resetDone: Boolean = false,
    ) {
        composeRule.setContent {
            AhaTheme {
                StaleThresholdsScreen(
                    state = StaleThresholdsUiState(isLoading = false, thresholds = thresholds),
                    dialog = dialog,
                    resetDone = resetDone,
                    actions = actions,
                )
            }
        }
    }

    private fun option(label: String) = composeRule.onNode(hasText(label) and hasAnyAncestor(isDialog()))

    @Test
    fun everyGroupShowsItsThresholdUnderTheIntro() {
        show()

        composeRule.onNodeWithText("Ngưỡng số liệu cũ").assertIsDisplayed()
        composeRule
            .onNodeWithText("Tài sản chưa có mốc định giá mới quá số ngày này sẽ được đánh dấu số liệu cũ.")
            .assertIsDisplayed()
        assertEquals(
            9,
            composeRule.onAllNodes(hasClickAction() and hasText(" ngày", substring = true)).fetchSemanticsNodes().size,
        )
        composeRule.onNode(hasClickAction() and hasText("Tiền gửi") and hasText("35 ngày")).assertExists()
        composeRule
            .onNode(
                hasClickAction() and hasText("Trái phiếu") and hasText("365 ngày"),
            ).performScrollTo()
            .performClick()
        composeRule.onNodeWithText("Đặt lại mặc định").performScrollTo().performClick()

        assertEquals(listOf("open:bond", "requestReset"), calls)
    }

    @Test
    fun thePickerMarksTheDefaultAndTheCurrentValueAndSavesTheChoice() {
        show(StaleThresholdsDialog.Pick(bond))

        option("Trái phiếu").assertIsDisplayed()
        option("365 ngày (mặc định)").assertIsSelected()
        listOf("14 ngày", "35 ngày", "60 ngày", "90 ngày", "180 ngày").forEach { option(it).assertIsNotSelected() }

        option("35 ngày").performClick()
        option("35 ngày").assertIsSelected()
        composeRule.onNodeWithText("Lưu").performClick()

        assertEquals(listOf("save:bond:35"), calls)
    }

    @Test
    fun cancellingThePickerSavesNothing() {
        show(StaleThresholdsDialog.Pick(bond))

        option("90 ngày").performClick()
        composeRule.onNodeWithText("Huỷ").performClick()

        assertEquals(listOf("dismiss"), calls)
    }

    @Test
    fun resetAsksWithItsTitleBodyAndTwoButtons() {
        show(StaleThresholdsDialog.ConfirmReset)

        composeRule.onNodeWithText("Đặt lại tất cả ngưỡng?").assertIsDisplayed()
        composeRule
            .onNodeWithText("Mọi nhóm về 35 ngày, riêng Bất động sản và Trái phiếu về 365 ngày.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Huỷ").assertIsDisplayed()
        composeRule.onNodeWithText("Đặt lại").performClick()

        assertEquals(listOf("confirmReset"), calls)
    }

    @Test
    fun aDoneResetShowsItsSnackbar() {
        show(resetDone = true)

        composeRule.onNodeWithText("Đã đặt lại ngưỡng mặc định").assertIsDisplayed()
    }
}
