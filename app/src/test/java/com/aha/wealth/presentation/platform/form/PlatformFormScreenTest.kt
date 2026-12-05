package com.aha.wealth.presentation.platform.form

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.platform.PlatformError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class PlatformFormScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val calls = mutableListOf<String>()

    private fun show(state: PlatformFormUiState) {
        composeRule.setContent {
            AhaTheme {
                PlatformFormScreen(
                    state = state,
                    onNameChange = { calls += "name:$it" },
                    onTypeChange = { calls += "type:$it" },
                    onNoteChange = { calls += "note:$it" },
                    onSave = { calls += "save" },
                    onBack = { calls += "back" },
                    onConfirmDiscard = { calls += "discard" },
                    onDismissDiscard = { calls += "keep" },
                    onRestoreArchived = { calls += "restore" },
                )
            }
        }
    }

    private fun field(label: String) = composeRule.onNode(hasSetTextAction() and hasText(label))

    private fun assertDirectlyBelow(
        message: String,
        fieldLabel: String,
        nextFieldLabel: String,
    ) {
        val messageBounds = composeRule.onNodeWithText(message).assertIsDisplayed().getUnclippedBoundsInRoot()
        val fieldBounds = field(fieldLabel).getUnclippedBoundsInRoot()
        val nextBounds = composeRule.onNodeWithText(nextFieldLabel).getUnclippedBoundsInRoot()
        assertTrue("$message must sit below $fieldLabel", messageBounds.top >= fieldBounds.bottom)
        assertTrue("$message must sit above $nextFieldLabel", messageBounds.bottom <= nextBounds.top)
    }

    @Test
    fun takenNameErrorSitsUnderTheNameField() {
        show(PlatformFormUiState(name = "  vietcombank  ", nameError = PlatformError.NameTaken))

        assertDirectlyBelow("Đã có nền tảng tên này", fieldLabel = "Tên", nextFieldLabel = "Loại")
    }

    @Test
    fun emptyNameAsksForAName() {
        show(PlatformFormUiState(nameError = PlatformError.NameEmpty))
        composeRule.onNodeWithText("Nhập tên nền tảng").assertIsDisplayed()
    }

    @Test
    fun tooLongNameSaysTheLimit() {
        show(PlatformFormUiState(name = "a".repeat(51), nameError = PlatformError.NameTooLong))

        composeRule.onNodeWithText("Tên tối đa 50 ký tự").assertIsDisplayed()
        composeRule.onNodeWithText("51/50").assertIsDisplayed()
    }

    @Test
    fun archivedNameErrorNamesThePlatform() {
        show(PlatformFormUiState(name = "momo", nameError = PlatformError.NameTakenByArchived("m", "MoMo")))

        composeRule.onNodeWithText("Nền tảng «MoMo» đang được lưu trữ").assertIsDisplayed()
    }

    @Test
    fun archivedNameErrorOffersToRestoreThatPlatform() {
        show(PlatformFormUiState(name = "momo", nameError = PlatformError.NameTakenByArchived("m", "MoMo")))

        composeRule.onNodeWithText("Khôi phục").performClick()

        assertEquals(listOf("restore"), calls)
    }

    @Test
    fun otherNameErrorsOfferNoRestore() {
        show(PlatformFormUiState(name = "vietcombank", nameError = PlatformError.NameTaken))

        composeRule.onNodeWithText("Khôi phục").assertDoesNotExist()
    }

    @Test
    fun noteErrorSitsUnderTheNoteField() {
        show(PlatformFormUiState(name = "Vietcombank", note = "a".repeat(501), noteError = PlatformError.NoteTooLong))

        assertDirectlyBelow("Ghi chú tối đa 500 ký tự", fieldLabel = "Ghi chú", nextFieldLabel = "Lưu")
        composeRule.onNodeWithText("501/500").assertIsDisplayed()
    }

    @Test
    fun titleSaysAddOrEdit() {
        show(PlatformFormUiState(isEditing = true, name = "Ví MoMo"))

        composeRule.onNodeWithText("Sửa nền tảng").assertIsDisplayed()
        composeRule.onNodeWithText("Thêm nền tảng").assertDoesNotExist()
    }

    @Test
    fun countersShowCharactersUsed() {
        show(PlatformFormUiState(name = "Vietcombank"))

        composeRule.onNodeWithText("11/50").assertIsDisplayed()
        composeRule.onNodeWithText("0/500").assertIsDisplayed()
        composeRule.onNodeWithText("Ngân hàng").assertIsDisplayed()
    }

    private fun showEditable() {
        composeRule.setContent {
            var state by remember { mutableStateOf(PlatformFormUiState()) }
            AhaTheme {
                PlatformFormScreen(
                    state = state,
                    onNameChange = {
                        calls += "name:$it"
                        state = state.copy(name = it)
                    },
                    onTypeChange = {
                        calls += "type:$it"
                        state = state.copy(type = it)
                    },
                    onNoteChange = { state = state.copy(note = it) },
                    onSave = { calls += "save" },
                    onBack = {},
                    onConfirmDiscard = {},
                    onDismissDiscard = {},
                    onRestoreArchived = {},
                )
            }
        }
    }

    @Test
    fun typingANameAndSavingReachTheViewModel() {
        showEditable()

        field("Tên").performTextInput("Vietcombank")
        composeRule.onNodeWithText("Lưu").performClick()

        assertEquals(listOf("name:Vietcombank", "save"), calls)
        composeRule.onNodeWithText("11/50").assertIsDisplayed()
    }

    @Test
    fun pickingATypeFromTheListChangesIt() {
        showEditable()

        composeRule.onNodeWithText("Ngân hàng").performClick()
        composeRule.onNodeWithText("Tiền mặt/Két").performClick()

        assertEquals(listOf("type:CASH"), calls)
        composeRule.onNodeWithText("Tiền mặt/Két").assertIsDisplayed()
    }

    @Test
    fun systemBackGoesThroughTheViewModel() {
        show(PlatformFormUiState(name = "x"))

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        assertEquals(listOf("back"), calls)
    }

    @Test
    fun discardDialogOffersDiscardAndKeepEditing() {
        show(PlatformFormUiState(name = "x", showDiscardDialog = true))

        composeRule.onNodeWithText("Bỏ thay đổi?").assertIsDisplayed()
        composeRule.onNodeWithText("Tiếp tục sửa").performClick()
        composeRule.onNodeWithText("Bỏ").performClick()

        assertEquals(listOf("keep", "discard"), calls)
    }
}
