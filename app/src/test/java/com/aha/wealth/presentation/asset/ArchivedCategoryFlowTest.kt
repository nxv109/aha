package com.aha.wealth.presentation.asset

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.aha.wealth.MainActivity
import com.aha.wealth.domain.asset.AssetCategoryRepository
import com.aha.wealth.domain.asset.AssetCategoryStatus
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.customCategory
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.platform.PlatformRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal
import javax.inject.Inject

/** F-004 G8, G9: an archived group keeps its assets but takes no new one. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class ArchivedCategoryFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject lateinit var categories: AssetCategoryRepository

    @Inject lateinit var assets: AssetRepository

    @Inject lateinit var platforms: PlatformRepository

    private val tabRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    private val crypto =
        customCategory(
            "c1",
            "Crypto",
            ValuationMethod.QUANTITY_PRICE,
        ).copy(createdAt = 1L, updatedAt = 1L)

    @Before
    fun inject() {
        hiltRule.inject()
        runBlocking { platforms.insert(testPlatform("vcb", "Vietcombank")) }
    }

    private fun archiveCrypto() =
        runBlocking { categories.update(crypto.copy(status = AssetCategoryStatus.ARCHIVED, archivedAt = 2L)) }

    private fun addStoppedBitcoin() =
        runBlocking {
            assets.create(
                storedAsset(
                    "btc",
                    "Bitcoin",
                    status = AssetStatus.STOPPED,
                ).copy(categoryId = "c1", unit = AssetUnit.UNIT),
                Valuation(
                    "v",
                    "btc",
                    testToday,
                    BigDecimal("2"),
                    BigDecimal("1000000"),
                    BigDecimal("2000000"),
                    "VND",
                    ValuationSource.MANUAL,
                    1L,
                ),
            )
        }

    private fun waitFor(
        matcher: SemanticsMatcher,
        unmerged: Boolean = true,
    ) = composeRule.waitUntil(timeoutMillis = 5_000) {
        composeRule.onAllNodes(matcher, useUnmergedTree = unmerged).fetchSemanticsNodes().isNotEmpty()
    }

    private fun field(label: String) = composeRule.onNode(hasSetTextAction() and hasText(label))

    private fun openStoppedBitcoin() {
        runBlocking { categories.insert(crypto) }
        addStoppedBitcoin()
        archiveCrypto()
        composeRule.onNode(hasText("Tài sản") and isSelectable() and tabRole).performClick()
        showStoppedAssets(1)
        composeRule.onNodeWithText("Bitcoin").performClick()
        waitFor(hasText("Lịch sử định giá"))
    }

    /** F-015: stopped assets are reached through "Lọc" and the "Đã ngừng theo dõi" status. */
    private fun showStoppedAssets(count: Int) {
        composeRule.onNodeWithContentDescription("Lọc và sắp xếp", substring = true).performClick()
        waitFor(hasText("Đã ngừng theo dõi") and hasClickAction(), unmerged = false)
        composeRule.onNode(hasText("Đã ngừng theo dõi") and hasClickAction()).performClick()
        // The button's count goes through the ViewModel; wait in the merged tree performClick searches.
        waitFor(hasText("Xem $count tài sản"), unmerged = false)
        composeRule.onNodeWithText("Xem $count tài sản").performClick()
        waitFor(hasText("$count tài sản đã ngừng theo dõi"))
    }

    @Test
    fun reopeningAnAssetOfAnArchivedGroupAsksToRestoreTheGroupFirst() {
        openStoppedBitcoin()

        composeRule.onNodeWithText("Mở lại").performClick()

        waitFor(hasText("Nhóm «Crypto» đang được lưu trữ. Hãy khôi phục nhóm trước."))
        composeRule.onNodeWithText("Đã hiểu").performClick()
        assertEquals(AssetStatus.STOPPED, runBlocking { assets.get("btc") }?.status)
    }

    @Test
    fun anAssetOfAnArchivedGroupKeepsItsGroupWhenRenamed() {
        openStoppedBitcoin()

        composeRule.onNodeWithContentDescription("Thêm lựa chọn").performClick()
        composeRule.onNodeWithText("Sửa").performClick()
        waitFor(hasText("Sửa tài sản"))
        composeRule.onNodeWithText("Crypto", substring = true, useUnmergedTree = true).assertExists()
        field("Tên tài sản").performTextClearance()
        field("Tên tài sản").performTextInput("BTC")
        composeRule.onNodeWithText("Lưu").performClick()

        waitFor(hasText("Lịch sử định giá"))
        val saved = runBlocking { assets.get("btc") }
        assertEquals("BTC" to "c1", saved?.name to saved?.categoryId)
    }

    @Test
    fun aGroupArchivedWhileTheAssetFormIsOpenTakesNoAsset() {
        runBlocking { categories.insert(crypto) }
        composeRule.onNode(hasText("Tài sản") and isSelectable() and tabRole).performClick()
        waitFor(hasText("Thêm tài sản đầu tiên"))
        composeRule.onNode(hasText("Thêm tài sản đầu tiên"), useUnmergedTree = true).performClick()
        waitFor(hasText("Chọn loại tài sản"))
        composeRule.onNodeWithText("Crypto", useUnmergedTree = true).performScrollTo().performClick()
        waitFor(hasText("Loại: Crypto"))
        archiveCrypto()

        field("Tên tài sản").performTextInput("Bitcoin")
        composeRule.onNodeWithText("Vietcombank", useUnmergedTree = true).performClick()
        field("Số lượng").performTextInput("2")
        field("Giá hiện tại 1 đơn vị").performTextInput("1000000")
        composeRule.onNodeWithText("Tiếp tục").performClick()
        waitFor(hasText("Xem lại và lưu"))
        composeRule.onNodeWithText("Lưu tài sản").performClick()

        waitFor(hasText("Nhóm này đang được lưu trữ. Hãy khôi phục nhóm hoặc chọn nhóm khác."))
        assertEquals(emptyList<Any>(), runBlocking { assets.observeAll().first() })
    }
}
