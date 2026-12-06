package com.aha.wealth.presentation.asset.category.form

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.asset.CategoryError
import com.aha.wealth.domain.asset.ValuationMethod
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class CategoryFormScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val calls = mutableListOf<String>()

    private fun show(state: CategoryFormUiState = CategoryFormUiState()) {
        composeRule.setContent {
            AhaTheme {
                CategoryFormScreen(
                    state = state,
                    onNameChange = { calls += "name:$it" },
                    onMethodChange = { calls += "method:$it" },
                    onSave = { calls += "save" },
                    onBack = { calls += "back" },
                    onConfirmDiscard = { calls += "discard" },
                    onDismissDiscard = { calls += "keep" },
                )
            }
        }
    }

    private fun nameField() = composeRule.onNode(hasSetTextAction() and hasText("Tên nhóm"))

    @Test
    fun aNewGroupShowsItsFieldsHintAndCounter() {
        show()

        composeRule.onNodeWithText("Nhóm mới").assertIsDisplayed()
        composeRule.onNodeWithText("0/30").assertIsDisplayed()
        composeRule.onNodeWithText("Cách định giá mặc định").assertIsDisplayed()
        composeRule.onNodeWithText("Tổng giá trị").assertIsSelected()
        composeRule.onNodeWithText("Áp dụng khi thêm tài sản mới vào nhóm.").assertIsDisplayed()
        composeRule.onNodeWithText("Lưu").assertIsDisplayed()

        nameField().performClick()
        composeRule.onNodeWithText("Ví dụ: Tiền điện tử").assertIsDisplayed()
    }

    @Test
    fun typingChoosingAndSavingReachTheCallbacks() {
        show()

        nameField().performTextInput("Tiền điện tử")
        composeRule.onNodeWithText("Số lượng × giá").performClick()
        composeRule.onNodeWithText("Lưu").performClick()
        composeRule.onNodeWithContentDescription("Đóng").performClick()

        assertEquals(listOf("name:Tiền điện tử", "method:${ValuationMethod.QUANTITY_PRICE}", "save", "back"), calls)
    }

    @Test
    fun theCounterFollowsTheName() {
        show(CategoryFormUiState(name = "Tiền điện tử"))

        composeRule.onNodeWithText("12/30").assertIsDisplayed()
    }

    @Test
    fun eachNameErrorShowsItsMessage() {
        var state by mutableStateOf(CategoryFormUiState())
        composeRule.setContent {
            AhaTheme {
                CategoryFormScreen(state, {}, {}, {}, {}, {}, {})
            }
        }

        listOf(
            CategoryError.NameEmpty to "Nhập tên nhóm",
            CategoryError.NameTooLong to "Tên tối đa 30 ký tự",
            CategoryError.NameTaken to "Đã có nhóm tên này",
            CategoryError.NameArchived("c1", "Bảo hiểm") to "Nhóm «Bảo hiểm» đang được lưu trữ",
        ).forEach { (error, message) ->
            composeRule.runOnIdle { state = CategoryFormUiState(name = "x", nameError = error) }
            composeRule.onNodeWithText(message).assertIsDisplayed()
        }
    }

    @Test
    fun leavingWithChangesAsksToDiscard() {
        show(CategoryFormUiState(name = "x", showDiscardDialog = true))

        composeRule.onNodeWithText("Bỏ thay đổi?").assertIsDisplayed()
        composeRule.onNodeWithText("Tiếp tục sửa").performClick()
        composeRule.onNodeWithText("Bỏ").performClick()

        assertEquals(listOf("keep", "discard"), calls)
    }

    @Test
    fun editingShowsItsOwnTitle() {
        show(CategoryFormUiState(name = "Tiền điện tử", isEditing = true))

        composeRule.onNodeWithText("Sửa nhóm").assertIsDisplayed()
        composeRule.onNodeWithText("Nhóm mới").assertDoesNotExist()
    }
}
