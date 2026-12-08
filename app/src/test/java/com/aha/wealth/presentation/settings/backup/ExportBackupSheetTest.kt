package com.aha.wealth.presentation.settings.backup

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.aha.wealth.core.designsystem.AhaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** S-B2 of F-017 (prototype `SettingsExport.dc.html`, minus the encryption switch the spec removed). */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class ExportBackupSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()
    private val base = ExportBackupUiState(fileName = "aha-backup-2026-12-08.aha")

    private fun show(state: ExportBackupUiState = base) {
        composeRule.setContent {
            AhaTheme {
                ExportBackupSheetContent(
                    state = state,
                    onPasswordChange = { calls += "pw:$it" },
                    onConfirmationChange = { calls += "confirm:$it" },
                    onToggleShow = { calls += "toggle" },
                    onChoose = { calls += "choose" },
                )
            }
        }
    }

    @Test
    fun showsTheTitleTheReadOnlyFileNameAndTheForgetWarning() {
        show()

        composeRule.onNodeWithText("Xuất file sao lưu").assertIsDisplayed()
        composeRule.onNodeWithText("Tên file").assertIsDisplayed()
        composeRule.onNodeWithText("aha-backup-2026-12-08.aha").assertIsDisplayed()
        composeRule.onNodeWithText("Quên mật khẩu thì không mở được file.").assertIsDisplayed()
        composeRule.onNodeWithText("Chọn nơi lưu").assertIsDisplayed()
    }

    @Test
    fun hasTwoPasswordFieldsWithTheirLabels() {
        show()

        composeRule.onNodeWithText("Mật khẩu file (ít nhất 8 ký tự)").assertIsDisplayed()
        composeRule.onNodeWithText("Nhập lại mật khẩu").assertIsDisplayed()
    }

    @Test
    fun typingReportsEachFieldAndTheTapReportsChoose() {
        show()

        composeRule.onNodeWithText("Mật khẩu file (ít nhất 8 ký tự)").performTextInput("abc")
        composeRule.onNodeWithText("Nhập lại mật khẩu").performTextInput("abd")
        composeRule.onNodeWithText("Chọn nơi lưu").performClick()

        // The host is stateless, so a box may also report being reset to its unchanged value.
        assertEquals("pw:abc", calls.first())
        assertTrue("confirm:abd" in calls)
        assertEquals("choose", calls.last())
    }

    @Test
    fun theTypedPasswordIsMaskedUntilShown() {
        show(base.copy(password = "bí-mật-123", confirmation = "bí-mật-123"))

        // The text a screen reader or the layout gets is bullets, one per character, in both boxes.
        composeRule.onAllNodesWithText("••••••••••").assertCountEquals(2)
    }

    @Test
    fun thePasswordsAreReadableWhileShownAndTheToggleSaysHide() {
        show(base.copy(password = "bí-mật-123", confirmation = "bí-mật-123", showPasswords = true))

        composeRule.onAllNodesWithText("bí-mật-123").assertCountEquals(2)
        composeRule.onNodeWithContentDescription("Ẩn mật khẩu").assertExists()
    }

    @Test
    fun theToggleSaysShowWhileMaskedAndReportsTheTap() {
        show()

        composeRule.onNodeWithContentDescription("Hiện mật khẩu").performClick()

        assertEquals(listOf("toggle"), calls)
    }

    @Test
    fun aShortPasswordShowsItsErrorUnderTheField() {
        show(base.copy(password = "123", confirmation = "123", triedOnce = true))

        composeRule.onNodeWithText("Mật khẩu cần ít nhất 8 ký tự.").assertIsDisplayed()
        composeRule.onNodeWithText("Hai lần nhập không khớp.").assertDoesNotExist()
    }

    @Test
    fun aMismatchShowsItsError() {
        show(base.copy(password = "12345678", confirmation = "12345679", triedOnce = true))

        composeRule.onNodeWithText("Hai lần nhập không khớp.").assertIsDisplayed()
        composeRule.onNodeWithText("Mật khẩu cần ít nhất 8 ký tự.").assertDoesNotExist()
    }

    @Test
    fun aWriteFailureShowsItsMessageAndKeepsTheButton() {
        show(base.copy(writeFailed = true))

        composeRule.onNodeWithText("Không lưu được file. Thử chọn nơi khác.").assertIsDisplayed()
        composeRule.onNodeWithText("Chọn nơi lưu").assertIsEnabled()
    }

    @Test
    fun whileWorkingTheButtonBecomesProgressAndNothingCanBeTapped() {
        show(base.copy(password = "12345678", confirmation = "12345678", isWorking = true))

        composeRule.onNodeWithText("Đang tạo file sao lưu…").assertIsDisplayed()
        composeRule.onNodeWithText("Chọn nơi lưu").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Hiện mật khẩu").assertIsNotEnabled()
    }
}
