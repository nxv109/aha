package com.aha.wealth.presentation.csvimport

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.csvimport.CsvReadResult
import com.aha.wealth.domain.csvimport.CsvRow
import com.aha.wealth.domain.csvimport.FileError
import com.aha.wealth.domain.csvimport.ImportColumn
import com.aha.wealth.domain.csvimport.ImportPreview
import com.aha.wealth.domain.csvimport.PreviewImportUseCase
import com.aha.wealth.domain.csvimport.TemplateRows
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.testing.AmountsVisible
import com.aha.wealth.testing.assertNoAmountShown
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** I-S1 and I-S2 of F-016 (no prototype: copy from the spec). */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class ImportCsvScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun preview(vararg extra: List<String>): ImportStep.Preview {
        val cells = TemplateRows.rows + extra
        val read = CsvReadResult.Table(cells.mapIndexed { i, row -> CsvRow(i + 1, row) })
        val use =
            PreviewImportUseCase(
                InMemoryAssetCategoryRepository(),
                InMemoryPlatformRepository(),
                InMemoryAssetRepository(),
                fixedAssetClock,
                testZone,
                Dispatchers.Unconfined,
            )
        return ImportStep.Preview("tai-san.csv", runBlocking { use(read) } as ImportPreview.Rows)
    }

    private fun show(
        state: ImportCsvUiState,
        theme: @Composable (@Composable () -> Unit) -> Unit = { AmountsVisible(it) },
    ) {
        composeRule.setContent {
            theme {
                ImportCsvScreen(
                    state = state,
                    onBack = { calls += "back" },
                    onSaveTemplate = { calls += "template" },
                    onPickFile = { calls += "pick" },
                    onImport = { calls += "import" },
                    onDismissFileError = { calls += "dismiss" },
                )
            }
        }
    }

    @Test
    fun theStepsLeadFromTheTemplateToPickingAFile() {
        show(ImportCsvUiState())

        composeRule.onNodeWithText("Nhập từ CSV").assertIsDisplayed()
        composeRule
            .onNodeWithText("Tải file mẫu, điền danh sách tài sản đang có (mỗi dòng một tài sản).")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Trong Excel, lưu thành CSV UTF-8.").assertIsDisplayed()
        composeRule.onNodeWithText("Chọn file để xem trước. Aha báo dòng lỗi trước khi lưu.").assertIsDisplayed()
        composeRule
            .onNodeWithText("Chỉ nhập giá trị hiện tại, không nhập lịch sử. Nền tảng chưa có sẽ được tạo mới.")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Tải file mẫu").performClick()
        composeRule.onNodeWithText("Chọn file CSV").performClick()

        assertEquals(listOf("template", "pick"), calls)
    }

    @Test
    fun aFileThatCannotBeUsedSaysWhyInADialog() {
        show(ImportCsvUiState(fileError = FileError.MissingColumns(listOf(ImportColumn.PLATFORM))))

        composeRule.onNodeWithText("Không đọc được file").assertIsDisplayed()
        composeRule.onNodeWithText("File thiếu cột: Nền tảng.").assertIsDisplayed()
        composeRule.onNodeWithText("Chọn file khác").performClick()
        composeRule.onNodeWithText("Đóng").performClick()

        assertEquals(listOf("pick", "dismiss"), calls)
    }

    @Test
    fun aFileTooLargeToReadSaysTheLimit() {
        show(ImportCsvUiState(fileError = FileError.TooLarge))

        composeRule.onNodeWithText("File quá lớn. Chọn file CSV dưới 2 MB.").assertIsDisplayed()
    }

    @Test
    fun rowsWithErrorsComeFirstAndNothingCanBeImported() {
        show(
            ImportCsvUiState(
                step =
                    preview(
                        listOf("Bitcoin", "Crypto", "Binance", "", "Tổng giá trị", "", "", "", "1000.5"),
                        listOf("Ví lạnh", "Tiền gửi", "Binance", "Sàn crypto", "Tổng giá trị", "", "", "", "2.000.000"),
                    ),
            ),
        )

        composeRule.onNodeWithText("5 dòng · 2 dòng lỗi · 4 nền tảng mới").assertIsDisplayed()
        composeRule
            .onNodeWithText("Sửa các dòng lỗi trong file rồi chọn lại. Aha chỉ nhập khi mọi dòng đều đúng.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Không có nhóm «Crypto».").assertIsDisplayed()
        composeRule.onNodeWithText("2.000.000\u00A0₫").assertIsDisplayed()
        composeRule.onNodeWithText("Số «1000.5» không đúng dạng (ví dụ 1.234.567 hoặc 1,5).").assertIsDisplayed()
        val errorRow =
            composeRule
                .onNodeWithText("Dòng 5")
                .fetchSemanticsNode()
                .boundsInRoot.top
        val goodRow =
            composeRule
                .onNodeWithText("Dòng 2")
                .fetchSemanticsNode()
                .boundsInRoot.top
        assertTrue(errorRow < goodRow)
        composeRule.onNodeWithText("Nhập 4 tài sản").assertDoesNotExist()
        composeRule.onNodeWithText("Nhập 3 tài sản").assertDoesNotExist()

        composeRule.onNodeWithText("Chọn lại file").performClick()

        assertEquals(listOf("pick"), calls)
    }

    @Test
    fun aCleanFileIsReadyToImportWithItsTotal() {
        show(ImportCsvUiState(step = preview()))

        composeRule.onNodeWithText("tai-san.csv").assertIsDisplayed()
        composeRule.onNodeWithText("3 dòng · 0 dòng lỗi · 3 nền tảng mới").assertIsDisplayed()
        composeRule.onNodeWithText("Sẵn sàng nhập 3 tài sản, tổng 300.000.000\u00A0₫.").assertIsDisplayed()
        composeRule.onNodeWithText("Tiền gửi · Vietcombank").assertIsDisplayed()
        composeRule.onAllNodesWithText("Mới")[0].assertIsDisplayed()
        composeRule.onNodeWithText("200.000.000\u00A0₫").assertIsDisplayed()
        composeRule.onNodeWithText("Chọn lại file").assertDoesNotExist()

        composeRule.onNodeWithText("Nhập 3 tài sản").performClick()

        assertEquals(listOf("import"), calls)
    }

    @Test
    fun hiddenAmountsStayHiddenInThePreview() {
        show(ImportCsvUiState(step = preview()), theme = { AhaTheme(content = it) })

        composeRule.onNodeWithText("Sẵn sàng nhập 3 tài sản", substring = true).assertIsDisplayed()
        composeRule.assertNoAmountShown()
    }
}
