package com.aha.wealth.presentation.platform.list

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.domain.asset.customCategory
import com.aha.wealth.domain.asset.defaultCategory
import com.aha.wealth.domain.platform.Platform
import com.aha.wealth.domain.platform.PlatformHoldings
import com.aha.wealth.domain.platform.PlatformListItem
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import com.aha.wealth.testing.AmountsVisible
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class PlatformListScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var addClicks = 0
    private var toggleClicks = 0
    private val opened = mutableListOf<String>()

    private fun item(
        id: String,
        name: String,
        status: PlatformStatus = PlatformStatus.ACTIVE,
    ) = PlatformListItem(
        Platform(id, name, PlatformType.BANK, null, status, null, 1L, 1L),
        PlatformHoldings.NONE,
    )

    private fun show(state: PlatformListUiState) {
        composeRule.setContent {
            AmountsVisible {
                PlatformListScreen(
                    state = state,
                    onAddPlatform = { addClicks++ },
                    onToggleArchived = { toggleClicks++ },
                    onOpenPlatform = { opened += it },
                )
            }
        }
    }

    @Test
    fun emptyState_showsIntroAndAddButton() {
        show(PlatformListUiState(isLoading = false))

        composeRule.onNodeWithText("Chưa có nền tảng nào", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Thêm nền tảng").performClick()

        assertEquals(1, addClicks)
    }

    @Test
    fun platformRow_showsNameTotalAndAssetCountTogether() {
        show(PlatformListUiState(isLoading = false, active = listOf(item("v", "Vietcombank"))))

        composeRule
            .onNode(hasText("Vietcombank") and hasText("0 ₫") and hasText("0 tài sản"))
            .assertIsDisplayed()
        composeRule.onNodeWithText("Chưa có nền tảng nào", substring = true).assertDoesNotExist()
    }

    @Test
    fun aRowWithAssetsShowsTheirCountGroupsAndShare() {
        val vcb =
            item("v", "Vietcombank").copy(
                holdings = PlatformHoldings(BigDecimal("200000000"), 1, listOf(defaultCategory("deposit"))),
                sharePercent = BigDecimal("70.2"),
            )
        show(PlatformListUiState(isLoading = false, active = listOf(vcb)))

        composeRule
            .onNode(
                hasText("Vietcombank") and hasText("200.000.000\u00A0₫") and hasText("1 tài sản · Tiền gửi") and
                    hasText("70,2%"),
            ).assertIsDisplayed()
    }

    @Test
    fun atMostTwoGroupsAreNamedAndMoreAreElided() {
        val vcb =
            item("v", "Vietcombank").copy(
                holdings =
                    PlatformHoldings(
                        BigDecimal("9"),
                        4,
                        listOf(defaultCategory("deposit"), defaultCategory("gold"), defaultCategory("cash")),
                    ),
                sharePercent = BigDecimal("100.0"),
            )
        show(PlatformListUiState(isLoading = false, active = listOf(vcb)))

        composeRule.onNodeWithText("4 tài sản · Tiền gửi, Vàng…", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun withoutAShareNoPercentIsShown() {
        show(PlatformListUiState(isLoading = false, active = listOf(item("v", "Vietcombank"))))

        composeRule.onNodeWithText("%", substring = true, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun tappingARowOpensThatPlatform() {
        show(
            PlatformListUiState(
                isLoading = false,
                active = listOf(item("v", "Vietcombank"), item("m", "Ví MoMo")),
                archived = listOf(item("a", "Techcombank", PlatformStatus.ARCHIVED)),
                archivedExpanded = true,
            ),
        )

        composeRule.onNodeWithText("Ví MoMo").performClick()
        composeRule.onNodeWithText("Techcombank").performClick()

        assertEquals(listOf("m", "a"), opened)
    }

    @Test
    fun addButtonSitsBetweenActiveAndArchivedGroupsWithNoFloatingButton() {
        show(
            PlatformListUiState(
                isLoading = false,
                active = listOf(item("v", "Vietcombank")),
                archived = listOf(item("m", "MoMo", PlatformStatus.ARCHIVED)),
            ),
        )

        composeRule.onNodeWithContentDescription("Thêm nền tảng").assertDoesNotExist()
        val button = composeRule.onNodeWithText("Thêm nền tảng").assertIsDisplayed().getUnclippedBoundsInRoot()
        val lastActive = composeRule.onNodeWithText("Vietcombank").getUnclippedBoundsInRoot()
        val archivedHeader = composeRule.onNodeWithText("Đã lưu trữ (1)").getUnclippedBoundsInRoot()
        assertTrue("button must sit below the active rows", button.top >= lastActive.bottom)
        assertTrue("button must sit above the archived group", button.bottom <= archivedHeader.top)

        composeRule.onNodeWithText("Thêm nền tảng").performClick()
        assertEquals(1, addClicks)
    }

    @Test
    fun introSaysWhatAPlatformIsAndThatNoLoginIsStored() {
        show(PlatformListUiState(isLoading = false, active = listOf(item("v", "Vietcombank"))))

        composeRule
            .onNodeWithText("Nơi bạn đang giữ tài sản. Aha không lưu tên đăng nhập hay mật khẩu của các nền tảng này.")
            .assertIsDisplayed()
    }

    @Test
    fun emptyStateKeepsItsOwnTextWithoutTheIntro() {
        show(PlatformListUiState(isLoading = false))

        composeRule.onNodeWithText("Nơi bạn đang giữ tài sản", substring = true).assertDoesNotExist()
    }

    @Test
    fun archivedGroup_isHiddenWhenThereIsNoArchivedPlatform() {
        show(PlatformListUiState(isLoading = false, active = listOf(item("v", "Vietcombank"))))

        composeRule.onNodeWithText("Đã lưu trữ", substring = true).assertDoesNotExist()
    }

    @Test
    fun archivedGroup_isCollapsedByDefaultAndTogglesOnTap() {
        show(
            PlatformListUiState(
                isLoading = false,
                active = listOf(item("v", "Vietcombank")),
                archived = listOf(item("m", "MoMo", PlatformStatus.ARCHIVED)),
            ),
        )

        composeRule.onNodeWithText("MoMo").assertDoesNotExist()
        composeRule.onNodeWithText("Đã lưu trữ (1)").performClick()

        assertEquals(1, toggleClicks)
    }

    @Test
    fun archivedGroup_whenExpanded_listsArchivedPlatforms() {
        show(
            PlatformListUiState(
                isLoading = false,
                archived = listOf(item("m", "MoMo", PlatformStatus.ARCHIVED)),
                archivedExpanded = true,
            ),
        )

        composeRule.onNodeWithText("MoMo").assertIsDisplayed()
        composeRule.onNodeWithText("Chưa có nền tảng nào", substring = true).assertDoesNotExist()
    }

    @Test
    fun aCustomGroupIsNamedByTheNameTheOwnerGaveIt() {
        val vcb =
            item("v", "Vietcombank").copy(
                holdings = PlatformHoldings(BigDecimal("9"), 1, listOf(customCategory("c1", "Tiền điện tử"))),
                sharePercent = BigDecimal("100.0"),
            )
        show(PlatformListUiState(isLoading = false, active = listOf(vcb)))

        composeRule.onNodeWithText("1 tài sản · Tiền điện tử", useUnmergedTree = true).assertIsDisplayed()
    }
}
