package com.aha.wealth.presentation.csvimport

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aha.wealth.MainActivity
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

/**
 * F-016 on the real app: the three ways into I-S1, and an import of the template on an empty app back to S4 with its
 * snackbar, then S0's total.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class ImportCsvFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule(order = 2)
    val folder = TemporaryFolder()

    private fun tab(label: String): SemanticsNodeInteraction =
        composeRule.onNode(
            hasText(label) and isSelectable() and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab),
        )

    private fun waitFor(matcher: SemanticsMatcher) =
        composeRule.waitUntil(
            timeoutMillis = 10_000,
        ) { composeRule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }

    private fun waitFor(text: String) = waitFor(hasText(text))

    private fun backToTheList() {
        composeRule.onNodeWithContentDescription("Quay lại").performClick()
        waitFor("Nền tảng")
    }

    /** The system picker the app started is answered with [uri]. */
    private fun answerPicker(uri: Uri) {
        composeRule.waitForIdle()
        val shadow = shadowOf(composeRule.activity)
        val request = shadow.nextStartedActivityForResult
        shadow.receiveResult(request.intent, Activity.RESULT_OK, Intent().setData(uri))
    }

    @Test
    fun theEmptyListTheAssetsMenuAndSettingsAllOpenTheImport() {
        tab("Tài sản").performClick()
        waitFor("Nhập từ file CSV")
        composeRule.onNodeWithText("Nhập từ file CSV").performClick()
        waitFor("Chọn file CSV")
        backToTheList()

        composeRule.onNodeWithContentDescription("Thêm lựa chọn").performClick()
        composeRule.onNodeWithText("Nhập từ CSV").performClick()
        waitFor("Chọn file CSV")
        backToTheList()

        tab("Tổng quan").performClick()
        waitFor(hasContentDescription("Cài đặt"))
        composeRule.onNodeWithContentDescription("Cài đặt").performClick()
        composeRule.onNode(hasClickAction() and hasText("Nhập tài sản từ CSV")).performScrollTo().performClick()
        waitFor("Chọn file CSV")
    }

    @Test
    fun theTemplateImportedBackLandsOnTheAssetListWithItsSnackbarOnce() {
        val file = Uri.fromFile(File(folder.root, "aha-mau-tai-san.csv"))
        tab("Tài sản").performClick()
        waitFor("Nhập từ file CSV")
        composeRule.onNodeWithText("Nhập từ file CSV").performClick()
        waitFor("Tải file mẫu")

        composeRule.onNodeWithText("Tải file mẫu").performClick()
        answerPicker(file)
        waitFor("Đã lưu file mẫu")
        composeRule.onNodeWithText("Chọn file CSV").performClick()
        answerPicker(file)
        waitFor("3 dòng · 0 dòng lỗi · 3 nền tảng mới")
        composeRule.onNodeWithText("aha-mau-tai-san.csv").assertIsDisplayed()
        composeRule.onNodeWithText("Nhập 3 tài sản").performClick()

        waitFor("Đã nhập 3 tài sản")
        composeRule.onNodeWithText("Sổ tiết kiệm 12 tháng").assertIsDisplayed()
        tab("Tài sản").assertIsDisplayed()

        tab("Tổng quan").performClick()
        waitFor(hasText("300.000.000\u00A0₫", substring = true))
        tab("Tài sản").performClick()
        waitFor("Sổ tiết kiệm 12 tháng")
        composeRule.onNodeWithText("Đã nhập 3 tài sản").assertDoesNotExist()
    }
}
