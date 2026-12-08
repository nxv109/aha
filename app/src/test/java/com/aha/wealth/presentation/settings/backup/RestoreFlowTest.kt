package com.aha.wealth.presentation.settings.backup

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.backup.BackupCounts
import com.aha.wealth.domain.backup.BackupError
import com.aha.wealth.domain.backup.BackupHeader
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneOffset

/** S-B3 of F-017 (prototype `SettingsRestore.dc.html`): every step the restore can be in. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class RestoreFlowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()
    private val actions =
        RestoreActions(
            onPasswordChange = { calls += "pw:$it" },
            onContinue = { calls += "continue" },
            onOverwrite = { calls += "overwrite" },
            onDecline = { calls += "decline" },
            onCloseError = { calls += "close" },
            onPickAnother = { calls += "another" },
            onDismissSheet = { calls += "dismiss" },
        )
    private val header =
        BackupHeader(schemaVersion = 8, createdAt = 1_765_000_000_000L)
    private val fileCounts = BackupCounts(assets = 14, platforms = 4, valuations = 52, transactions = 0, goals = 0)
    private val currentCounts = BackupCounts(assets = 2, platforms = 1, valuations = 3, transactions = 0, goals = 0)

    private fun show(state: RestoreUiState) {
        composeRule.setContent {
            AhaTheme { RestoreFlowContent(state, actions, ZoneOffset.UTC) }
        }
    }

    private fun password(
        wrong: Boolean = false,
        upgradesTo: Int? = null,
        text: String = "",
        busy: Boolean = false,
    ) = RestoreUiState(
        step = RestoreStep.AskPassword("aha-backup-2026-11-20.aha", header, upgradesTo, wrong),
        password = text,
        isBusy = busy,
    )

    private fun confirm(busy: Boolean = false) =
        RestoreUiState(
            step = RestoreStep.AskConfirm("aha-backup-2026-11-20.aha", fileCounts, currentCounts),
            isBusy = busy,
        )

    @Test
    fun idleShowsNothing() {
        show(RestoreUiState())

        composeRule.onNodeWithText("Không thể khôi phục").assertDoesNotExist()
        composeRule.onNodeWithText("Mật khẩu file").assertDoesNotExist()
        composeRule.onNodeWithText("Ghi đè toàn bộ dữ liệu?").assertDoesNotExist()
    }

    @Test
    fun theSheetNamesTheFileAndWhenItWasMade() {
        show(password())

        composeRule.onNodeWithText("aha-backup-2026-11-20.aha").assertIsDisplayed()
        composeRule.onNodeWithText("Tạo lúc 05:46 06/12/2025").assertIsDisplayed()
        composeRule.onNodeWithText("Mật khẩu file").assertIsDisplayed()
    }

    @Test
    fun continueIsOffUntilThereIsAPassword() {
        show(password())

        composeRule.onNodeWithText("Tiếp tục").assertIsNotEnabled()
    }

    @Test
    fun typingAPasswordIsReportedAndContinueGoesOn() {
        show(password(text = "matkhau"))

        composeRule.onNodeWithText("Tiếp tục").assertIsEnabled().performClick()

        assertEquals(listOf("continue"), calls)
    }

    @Test
    fun typingInTheFieldReportsTheText() {
        show(password())

        composeRule.onNodeWithText("Mật khẩu file").performTextInput("a")

        assertEquals(listOf("pw:a"), calls)
    }

    @Test
    fun anOlderFileSaysItWillBeUpgraded() {
        show(
            RestoreUiState(
                step = RestoreStep.AskPassword("old.aha", header.copy(schemaVersion = 6), upgradesTo = 8),
            ),
        )

        composeRule
            .onNodeWithText("Bản sao lưu dùng cấu trúc cũ (v6). Aha sẽ nâng cấp lên v8 khi khôi phục.")
            .assertIsDisplayed()
    }

    @Test
    fun aFileOfTheCurrentSchemaSaysNothingAboutUpgrading() {
        show(password())

        composeRule.onNodeWithText("Bản sao lưu dùng cấu trúc cũ", substring = true).assertDoesNotExist()
    }

    @Test
    fun aWrongPasswordIsSaidOnTheSheetItself() {
        show(password(wrong = true, text = "sai"))

        composeRule.onNodeWithText("Mật khẩu không đúng.").assertIsDisplayed()
        composeRule.onNodeWithText("Mật khẩu file").assertIsDisplayed()
    }

    @Test
    fun whileCheckingTheSheetShowsProgressAndNoButton() {
        show(password(text = "matkhau", busy = true))

        composeRule.onNodeWithText("Đang kiểm tra file…").assertExists()
        composeRule.onNodeWithText("Tiếp tục").assertDoesNotExist()
    }

    @Test
    fun theConfirmationComparesTheFileWithTheCurrentData() {
        show(confirm())

        composeRule.onNodeWithText("Ghi đè toàn bộ dữ liệu?").assertIsDisplayed()
        composeRule
            .onNodeWithText(
                "File có 14 tài sản, 4 nền tảng, 52 mốc định giá. " +
                    "Dữ liệu hiện tại (2 tài sản, 1 nền tảng, 3 mốc định giá) sẽ bị thay thế. " +
                    "Aha tự lưu một bản dữ liệu hiện tại trước khi ghi đè.",
            ).assertIsDisplayed()
    }

    @Test
    fun overwriteAndCancelAreReported() {
        show(confirm())

        composeRule.onNodeWithText("Ghi đè").performClick()
        composeRule.onNodeWithText("Huỷ").performClick()

        assertEquals(listOf("overwrite", "decline"), calls)
    }

    @Test
    fun whileRestoringTheDialogShowsProgressAndNoButtons() {
        show(confirm(busy = true))

        composeRule.onNodeWithText("Đang khôi phục…").assertIsDisplayed()
        composeRule.onNodeWithText("Ghi đè").assertDoesNotExist()
        composeRule.onNodeWithText("Huỷ").assertDoesNotExist()
    }

    private fun failed(error: BackupError) = show(RestoreUiState(step = RestoreStep.Failed(error)))

    @Test
    fun aFileThatIsNotAhaSaysSoAndThatNothingChanged() {
        failed(BackupError.NotAhaFile)

        composeRule.onNodeWithText("Không thể khôi phục").assertIsDisplayed()
        composeRule.onNodeWithText("Không phải file sao lưu của Aha").assertIsDisplayed()
        composeRule.onNodeWithText("Chỉ nhận file .aha do Aha xuất ra.").assertIsDisplayed()
        composeRule.onNodeWithText("Dữ liệu hiện tại không bị thay đổi.").assertIsDisplayed()
    }

    @Test
    fun aFileFromANewerAppSaysToUpdateAndThatNothingChanged() {
        failed(BackupError.NewerApp)

        composeRule.onNodeWithText("File được tạo bởi phiên bản Aha mới hơn").assertIsDisplayed()
        composeRule.onNodeWithText("Cập nhật Aha rồi thử lại.").assertIsDisplayed()
        composeRule.onNodeWithText("Dữ liệu hiện tại không bị thay đổi.").assertIsDisplayed()
    }

    @Test
    fun aCorruptFileSaysSoAndThatNothingChanged() {
        failed(BackupError.Corrupt)

        composeRule.onNodeWithText("File bị hỏng hoặc không đầy đủ").assertIsDisplayed()
        composeRule
            .onNodeWithText("Kiểm tra toàn vẹn thất bại. File có thể bị cắt khi tải hoặc chép.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Dữ liệu hiện tại không bị thay đổi.").assertIsDisplayed()
    }

    @Test
    fun anErrorOffersAnotherFileOrClosing() {
        failed(BackupError.Corrupt)

        composeRule.onNodeWithText("Chọn file khác").performClick()
        composeRule.onNodeWithText("Đóng").performClick()

        assertEquals(listOf("another", "close"), calls)
    }

    @Test
    fun whenTheSelfBackupFailsItSaysNothingWasRestoredAndNothingChanged() {
        show(RestoreUiState(step = RestoreStep.SaveFailed))

        composeRule.onNodeWithText("Không thể khôi phục").assertIsDisplayed()
        composeRule.onNodeWithText("Không lưu được bản dữ liệu hiện tại nên chưa khôi phục.").assertIsDisplayed()
        composeRule.onNodeWithText("Dữ liệu hiện tại không bị thay đổi.").assertIsDisplayed()
        composeRule.onNodeWithText("Đóng").performClick()

        assertEquals(listOf("close"), calls)
    }
}
