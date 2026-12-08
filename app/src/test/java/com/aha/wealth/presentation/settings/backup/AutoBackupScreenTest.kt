package com.aha.wealth.presentation.settings.backup

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.backup.AutoBackupError
import com.aha.wealth.domain.backup.AutoBackupPeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDateTime

/** S-B4 of F-017 (F-023): the copy the spec gives, for each state of the screen. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class AutoBackupScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()
    private val actions =
        AutoBackupActions(
            onToggle = { calls += "toggle:$it" },
            onChooseFolder = { calls += "folder" },
            onChoosePeriod = { calls += "period" },
            onChangePassword = { calls += "password" },
            onBackUpNow = { calls += "now" },
            onPasswordChange = { calls += "pw:$it" },
            onConfirmationChange = { calls += "confirm:$it" },
            onToggleShowPasswords = { calls += "show" },
            onSavePassword = { calls += "save" },
            onDismissPassword = { calls += "dismissPassword" },
            onPeriod = { calls += "pick:$it" },
            onDismissPeriod = { calls += "dismissPeriod" },
            onConfirmDisable = { calls += "disable" },
            onDismissDisable = { calls += "keep" },
        )
    private val on =
        AutoBackupUiState(
            enabled = true,
            folderName = "Aha backups",
            period = AutoBackupPeriod.WEEKLY,
            lastRun = LocalDateTime.of(2026, 12, 8, 3, 7),
        )

    private fun show(state: AutoBackupUiState) {
        composeRule.setContent { AhaTheme { AutoBackupScreen(state, actions, onBack = { calls += "back" }) } }
    }

    @Test
    fun offShowsOnlyTheSwitchWithItsHint() {
        show(AutoBackupUiState())

        composeRule.onNodeWithText("Sao lưu tự động").assertIsDisplayed()
        composeRule.onNodeWithText("Bật sao lưu tự động").assertIsDisplayed()
        composeRule
            .onNodeWithText(
                "Aha tự ghi file sao lưu vào thư mục bạn chọn, giữ 5 bản mới nhất.",
            ).assertIsDisplayed()
        composeRule.onNodeWithText("Thư mục").assertDoesNotExist()
        composeRule.onNodeWithText("Chu kỳ").assertDoesNotExist()
        composeRule.onNodeWithText("Đổi mật khẩu").assertDoesNotExist()
        composeRule.onNodeWithText("Lần tự sao lưu gần nhất").assertDoesNotExist()
        composeRule.onNodeWithText("Sao lưu ngay").assertDoesNotExist()
    }

    @Test
    fun turningTheSwitchOnIsReported() {
        show(AutoBackupUiState())

        composeRule.onNodeWithText("Bật sao lưu tự động").performClick()

        assertEquals(listOf("toggle:true"), calls)
    }

    @Test
    fun onShowsTheFolderPeriodPasswordLastRunAndTheButton() {
        show(on)

        composeRule.onNodeWithText("Thư mục").assertIsDisplayed()
        composeRule.onNodeWithText("Aha backups").assertIsDisplayed()
        composeRule.onNodeWithText("Chu kỳ").assertIsDisplayed()
        composeRule.onNodeWithText("Hằng tuần").assertIsDisplayed()
        composeRule.onNodeWithText("Đổi mật khẩu").assertIsDisplayed()
        composeRule.onNodeWithText("Lần tự sao lưu gần nhất").assertIsDisplayed()
        composeRule.onNodeWithText("03:07 08/12/2026").assertIsDisplayed()
        composeRule.onNodeWithText("Sao lưu ngay").assertIsDisplayed()
    }

    @Test
    fun monthlyIsShownAsMonthly() {
        show(on.copy(period = AutoBackupPeriod.MONTHLY))

        composeRule.onNodeWithText("Hằng tháng").assertIsDisplayed()
    }

    @Test
    fun beforeTheFirstRunItSaysSo() {
        show(on.copy(lastRun = null))

        composeRule.onNodeWithText("Chưa chạy lần nào").assertIsDisplayed()
    }

    @Test
    fun theRowsAndTheButtonAreReported() {
        show(on)

        composeRule.onNodeWithText("Thư mục").performClick()
        composeRule.onNodeWithText("Chu kỳ").performClick()
        composeRule.onNodeWithText("Đổi mật khẩu").performClick()
        composeRule.onNodeWithText("Sao lưu ngay").performClick()
        composeRule.onNodeWithContentDescription("Quay lại").performClick()

        assertEquals(listOf("folder", "period", "password", "now", "back"), calls)
    }

    private fun assertOnlyThisSentence(
        error: AutoBackupError,
        sentence: String,
    ) {
        val all =
            listOf(
                "Aha không còn quyền ghi vào thư mục. Chọn lại thư mục.",
                "Không ghi được file vào thư mục. Kiểm tra dung lượng hoặc chọn thư mục khác.",
                "Không đọc được mật khẩu đã lưu. Đặt lại mật khẩu sao lưu tự động.",
            )
        show(on.copy(error = error))

        composeRule.onNodeWithText(sentence).assertIsDisplayed()
        all.filter { it != sentence }.forEach { composeRule.onNodeWithText(it).assertDoesNotExist() }
    }

    @Test
    fun aLostFolderPermissionSaysToPickTheFolderAgain() =
        assertOnlyThisSentence(
            AutoBackupError.NO_FOLDER_ACCESS,
            "Aha không còn quyền ghi vào thư mục. Chọn lại thư mục.",
        )

    @Test
    fun aFailedWriteSaysToCheckTheSpaceOrPickAnotherFolder() =
        assertOnlyThisSentence(
            AutoBackupError.WRITE_FAILED,
            "Không ghi được file vào thư mục. Kiểm tra dung lượng hoặc chọn thư mục khác.",
        )

    @Test
    fun aLostKeySaysToSetThePasswordAgain() =
        assertOnlyThisSentence(
            AutoBackupError.KEY_INVALID,
            "Không đọc được mật khẩu đã lưu. Đặt lại mật khẩu sao lưu tự động.",
        )

    @Test
    fun withoutAnErrorNoErrorSentenceShows() {
        show(on)

        composeRule.onNodeWithText("Aha không còn quyền ghi vào thư mục. Chọn lại thư mục.").assertDoesNotExist()
        composeRule
            .onNodeWithText(
                "Không đọc được mật khẩu đã lưu. Đặt lại mật khẩu sao lưu tự động.",
            ).assertDoesNotExist()
    }

    @Test
    fun aFolderTheSystemRefusedShowsTheNoAccessSentenceEvenWhileOff() {
        show(AutoBackupUiState(folderRefused = true))

        composeRule.onNodeWithText("Aha không còn quyền ghi vào thư mục. Chọn lại thư mục.").assertIsDisplayed()
    }

    @Test
    fun thePasswordSheetHasTwoBoxesTheKeystoreNoteAndSave() {
        show(AutoBackupUiState(password = AutoBackupPasswordState(forChange = false)))

        composeRule.onNodeWithText("Mật khẩu sao lưu tự động").assertIsDisplayed()
        composeRule.onNodeWithText("Mật khẩu file (ít nhất 8 ký tự)").assertIsDisplayed()
        composeRule.onNodeWithText("Nhập lại mật khẩu").assertIsDisplayed()
        composeRule
            .onNodeWithText(
                "Aha lưu mật khẩu này trên máy, khoá bằng Android Keystore, để tự sao lưu khi bạn không mở app. " +
                    "Quên mật khẩu thì không mở được các file tự sao lưu.",
            ).assertExists()
        composeRule.onNodeWithText("Lưu").assertExists()
    }

    @Test
    fun typingAndSavingInThePasswordSheetAreReported() {
        show(AutoBackupUiState(password = AutoBackupPasswordState(forChange = false)))

        composeRule.onNodeWithText("Mật khẩu file (ít nhất 8 ký tự)").performTextInput("a")
        composeRule.onNodeWithText("Nhập lại mật khẩu").performTextInput("b")
        composeRule.onNodeWithText("Lưu").performClick()

        assertTrue("pw:a" in calls)
        assertTrue("confirm:b" in calls)
        assertEquals("save", calls.last())
    }

    @Test
    fun thePasswordSheetSaysTooShortAndMismatch() {
        show(
            AutoBackupUiState(
                password = AutoBackupPasswordState(forChange = false, password = "ngan", triedOnce = true),
            ),
        )
        composeRule.onNodeWithText("Mật khẩu cần ít nhất 8 ký tự.").assertIsDisplayed()
    }

    @Test
    fun aMismatchIsSaidUnderTheSecondBox() {
        show(
            AutoBackupUiState(
                password =
                    AutoBackupPasswordState(
                        forChange = false,
                        password = "matkhau123",
                        confirmation = "matkhau456",
                        triedOnce = true,
                    ),
            ),
        )

        composeRule.onNodeWithText("Hai lần nhập không khớp.").assertIsDisplayed()
    }

    @Test
    fun whileSavingTheBoxesAreLockedAndThereIsNoSaveButton() {
        show(
            AutoBackupUiState(
                password = AutoBackupPasswordState(forChange = false, password = "matkhau123", isSaving = true),
            ),
        )

        composeRule.onNodeWithText("Lưu").assertDoesNotExist()
        composeRule.onNodeWithText("Mật khẩu file (ít nhất 8 ký tự)").assertIsNotEnabled()
    }

    @Test
    fun thePeriodDialogOffersWeeklyAndMonthly() {
        show(on.copy(askPeriod = true))

        composeRule.onNodeWithText("Chu kỳ sao lưu").assertIsDisplayed()
        composeRule.onNodeWithText("Hằng tháng").performClick()

        assertEquals(listOf("pick:MONTHLY"), calls)
    }

    @Test
    fun theDisableDialogSaysTheFilesStayAndAsksToConfirm() {
        show(on.copy(askDisable = true))

        composeRule.onNodeWithText("Tắt sao lưu tự động?").assertIsDisplayed()
        composeRule.onNodeWithText("Các file đã sao lưu vẫn giữ nguyên trong thư mục.").assertIsDisplayed()
        composeRule.onNodeWithText("Tắt").performClick()
        composeRule.onNodeWithText("Huỷ").performClick()

        assertEquals(listOf("disable", "keep"), calls)
    }
}
