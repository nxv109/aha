package com.aha.wealth.presentation.settings.backup

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.backup.BackupCounts
import com.aha.wealth.domain.backup.BackupOverview
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/** S-B1 of F-017 (prototype `SettingsBackup.dc.html`, copy as the spec rewrote it). */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class BackupScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()
    private val counts = BackupCounts(assets = 14, platforms = 4, valuations = 52, transactions = 0, goals = 0)

    private fun show(overview: BackupOverview?) {
        composeRule.setContent {
            AhaTheme {
                BackupScreen(
                    overview = overview,
                    onBack = { calls += "back" },
                    onExport = { calls += "export" },
                )
            }
        }
    }

    @Test
    fun neverBackedUpSaysSoAndShowsNoDate() {
        show(BackupOverview(lastBackupDate = null, daysAgo = null, counts = counts))

        composeRule.onNodeWithText("Sao lưu gần nhất").assertIsDisplayed()
        composeRule.onNodeWithText("Chưa sao lưu lần nào").assertIsDisplayed()
        composeRule.onNodeWithText("Hôm nay").assertDoesNotExist()
    }

    @Test
    fun aBackupTodayShowsTheDateAndHomNay() {
        show(BackupOverview(LocalDate.of(2026, 12, 8), daysAgo = 0, counts = counts))

        composeRule.onNodeWithText("08/12/2026").assertIsDisplayed()
        composeRule.onNodeWithText("Hôm nay").assertIsDisplayed()
        composeRule.onNodeWithText("Chưa sao lưu lần nào").assertDoesNotExist()
    }

    @Test
    fun anOlderBackupShowsTheNumberOfDays() {
        show(BackupOverview(LocalDate.of(2026, 11, 23), daysAgo = 15, counts = counts))

        composeRule.onNodeWithText("23/11/2026").assertIsDisplayed()
        composeRule.onNodeWithText("15 ngày trước").assertIsDisplayed()
    }

    @Test
    fun theWarningAndTheFooterUseTheSpecCopy() {
        show(BackupOverview(null, null, counts))

        composeRule
            .onNodeWithText(
                "File sao lưu chứa toàn bộ tài sản, mốc định giá và giao dịch của bạn. " +
                    "Cất file ở nơi chỉ bạn truy cập được, và nhớ mật khẩu: quên mật khẩu thì không mở được file.",
            ).assertIsDisplayed()
        composeRule
            .onNodeWithText(
                "File .aha được mã hoá bằng mật khẩu bạn đặt. " +
                    "Aha kiểm tra phiên bản và tính toàn vẹn trước khi khôi phục.",
            ).assertIsDisplayed()
    }

    @Test
    fun theExportRowSummarisesAssetsPlatformsAndValuations() {
        show(BackupOverview(null, null, counts))

        composeRule.onNodeWithText("Xuất file sao lưu").assertIsDisplayed()
        composeRule.onNodeWithText("14 tài sản · 4 nền tảng · 52 mốc định giá").assertIsDisplayed()
    }

    @Test
    fun transactionsAndGoalsAreAddedToTheSummaryWhenThereAreSome() {
        show(BackupOverview(null, null, counts.copy(transactions = 15, goals = 5)))

        composeRule
            .onNodeWithText("14 tài sản · 4 nền tảng · 52 mốc định giá · 15 giao dịch · 5 mục tiêu")
            .assertIsDisplayed()
    }

    @Test
    fun onlyTheTableThatHasRowsIsAdded() {
        show(BackupOverview(null, null, counts.copy(goals = 2)))

        composeRule.onNodeWithText("14 tài sản · 4 nền tảng · 52 mốc định giá · 2 mục tiêu").assertIsDisplayed()
    }

    @Test
    fun tappingExportAndBackCallBack() {
        show(BackupOverview(null, null, counts))

        composeRule.onNodeWithText("Xuất file sao lưu").performClick()
        composeRule.onNodeWithContentDescription("Quay lại").performClick()

        assertEquals(listOf("export", "back"), calls)
    }

    @Test
    fun theTitleIsInTheTopBar() {
        show(BackupOverview(null, null, counts))

        composeRule.onNodeWithText("Sao lưu và khôi phục").assertIsDisplayed()
    }

    @Test
    fun whileTheOverviewLoadsTheBarShowsAndNoDateIsClaimed() {
        show(null)

        composeRule.onNodeWithText("Sao lưu và khôi phục").assertIsDisplayed()
        composeRule.onNodeWithText("Chưa sao lưu lần nào").assertDoesNotExist()
    }
}
