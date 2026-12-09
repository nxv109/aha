package com.aha.wealth.presentation.settings.csvexport

import android.app.Activity
import android.content.Intent
import android.content.pm.ProviderInfo
import android.provider.DocumentsContract
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aha.wealth.MainActivity
import com.aha.wealth.data.backup.FolderProvider
import com.aha.wealth.data.csv.CsvReader
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.csvimport.CsvReadResult
import com.aha.wealth.domain.platform.PlatformRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.math.BigDecimal
import javax.inject.Inject

/** F-020 on the real Settings: export with amounts hidden still writes the real numbers (C10). */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class ExportCsvFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject lateinit var assets: AssetRepository

    @Inject lateinit var platforms: PlatformRepository

    private fun waitFor(matcher: SemanticsMatcher) =
        composeRule.waitUntil(
            timeoutMillis = 10_000,
        ) { composeRule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }

    @Before
    fun aSavingsBookAndAFolder() {
        hiltRule.inject()
        runBlocking {
            platforms.insert(testPlatform("vcb", "Vietcombank"))
            assets.create(
                storedAsset("s12", "Sổ tiết kiệm 12 tháng")
                    .copy(categoryId = "deposit", valuationMethod = ValuationMethod.TOTAL_VALUE, unit = null),
                Valuation(
                    "v",
                    "s12",
                    testToday,
                    null,
                    null,
                    BigDecimal("200000000"),
                    "VND",
                    ValuationSource.MANUAL,
                    1L,
                ),
            )
        }
        FolderProvider.directory =
            File(composeRule.activity.cacheDir, "export-folder").apply { deleteRecursively() }.also { it.mkdirs() }
        FolderProvider.failCreate = false
        FolderProvider.failOn = null
        val info =
            ProviderInfo().apply {
                authority = FolderProvider.AUTHORITY
                exported = true
                grantUriPermissions = true
                readPermission = android.Manifest.permission.MANAGE_DOCUMENTS
                writePermission = android.Manifest.permission.MANAGE_DOCUMENTS
            }
        Robolectric.buildContentProvider(FolderProvider::class.java).create(info)
    }

    @Test
    fun hiddenAmountsStillExportTheRealNumbers() {
        waitFor(hasContentDescription("Cài đặt"))
        composeRule.onNodeWithContentDescription("Cài đặt").performClick()
        waitFor(isToggleable() and hasText("Ẩn số tiền"))
        composeRule.onNode(isToggleable() and hasText("Ẩn số tiền")).performClick()

        composeRule.onNode(hasClickAction() and hasText("Xuất dữ liệu ra CSV")).performScrollTo().performClick()
        waitFor(hasText("Chọn thư mục"))
        composeRule.onNodeWithText("Chọn thư mục").performClick()
        composeRule.waitForIdle()
        val shadow = shadowOf(composeRule.activity)
        val tree = DocumentsContract.buildTreeDocumentUri(FolderProvider.AUTHORITY, FolderProvider.ROOT)
        shadow.receiveResult(shadow.nextStartedActivityForResult.intent, Activity.RESULT_OK, Intent().setData(tree))

        waitFor(hasText("Đã xuất 2 file CSV"))
        val assetFile =
            FolderProvider.directory
                .listFiles()
                .orEmpty()
                .single { it.name.startsWith("aha-tai-san-") }
        val rows = (assetFile.inputStream().use(CsvReader::read) as CsvReadResult.Table).rows
        assertEquals("200000000", rows[1].cells[7])
        assertEquals(
            2,
            FolderProvider.directory
                .list()
                .orEmpty()
                .size,
        )
    }
}
