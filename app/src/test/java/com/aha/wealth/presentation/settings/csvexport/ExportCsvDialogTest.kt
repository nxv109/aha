package com.aha.wealth.presentation.settings.csvexport

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.core.designsystem.AhaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** E-S1 of F-020 (no prototype: copy from the spec). */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class ExportCsvDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun show(state: ExportCsvUiState) {
        composeRule.setContent {
            AhaTheme {
                ExportCsvDialogs(state, onCancel = { calls += "cancel" }, onChooseFolder = { calls += "choose" })
            }
        }
    }

    @Test
    fun theDialogWarnsTheFilesAreNotEncryptedAndCanBeCancelled() {
        show(ExportCsvUiState(confirmFiles = 2))

        composeRule.onNodeWithText("Xuất dữ liệu ra CSV?").assertIsDisplayed()
        composeRule
            .onNodeWithText(
                "Aha ghi 2 file (tài sản, mốc định giá) vào thư mục bạn chọn. " +
                    "File CSV không mã hoá: ai có file đều đọc được số liệu.",
            ).assertIsDisplayed()
        composeRule.onNodeWithText("Huỷ").performClick()

        assertEquals(listOf("cancel"), calls)
    }

    @Test
    fun withTransactionsTheDialogNamesThreeFilesAndOpensTheFolderPicker() {
        show(ExportCsvUiState(confirmFiles = 3))

        composeRule
            .onNodeWithText("Aha ghi 3 file (tài sản, mốc định giá, giao dịch)", substring = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText("Chọn thư mục").performClick()

        assertEquals(listOf("choose"), calls)
    }

    @Test
    fun whileExportingItSaysSo() {
        show(ExportCsvUiState(isExporting = true))

        composeRule.onNodeWithText("Đang xuất…").assertIsDisplayed()
        composeRule.onNodeWithText("Xuất dữ liệu ra CSV?").assertDoesNotExist()
    }
}
