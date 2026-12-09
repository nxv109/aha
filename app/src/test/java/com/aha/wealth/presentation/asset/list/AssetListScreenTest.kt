package com.aha.wealth.presentation.asset.list

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.AssetGroup
import com.aha.wealth.domain.asset.AssetListItem
import com.aha.wealth.domain.asset.AssetOverview
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.customCategory
import com.aha.wealth.domain.asset.defaultCategory
import com.aha.wealth.domain.asset.filter.AssetFilter
import com.aha.wealth.domain.asset.filter.AssetQuery
import com.aha.wealth.domain.asset.filter.AssetSearchResult
import com.aha.wealth.domain.asset.filter.FilterOptions
import com.aha.wealth.domain.asset.filter.StatusFilter
import com.aha.wealth.testing.AmountsVisible
import com.aha.wealth.testing.assertNoAmountShown
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class AssetListScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var addClicks = 0
    private var importClicks = 0
    private val opened = mutableListOf<String>()

    private fun item(
        id: String,
        name: String,
        categoryId: String,
        value: String,
        platformName: String = "Vietcombank",
        quantity: String? = null,
        unit: AssetUnit? = null,
        stoppedAt: Long? = null,
    ) = AssetListItem(
        asset =
            Asset(
                id = id,
                name = name,
                categoryId = categoryId,
                platformId = "p",
                valuationMethod = if (quantity == null) ValuationMethod.TOTAL_VALUE else ValuationMethod.QUANTITY_PRICE,
                unit = unit,
                currency = "VND",
                costBasis = null,
                note = null,
                status = if (stoppedAt == null) AssetStatus.TRACKED else AssetStatus.STOPPED,
                stoppedAt = stoppedAt,
                createdAt = 1L,
                updatedAt = 1L,
            ),
        current =
            Valuation(
                "$id-v",
                id,
                LocalDate.of(2026, 12, 6),
                quantity?.let(::BigDecimal),
                null,
                BigDecimal(value),
                "VND",
                ValuationSource.MANUAL,
                1L,
            ),
        platformName = platformName,
    )

    /** S4 with the default query, the way the ViewModel builds it. */
    private fun stateOf(
        overview: AssetOverview,
        status: StatusFilter = StatusFilter.TRACKED,
    ): AssetListUiState {
        val items = overview.groups.flatMap { it.items } + overview.stopped
        val categories = overview.groups.associate { it.categoryId to it.category }
        val query = AssetQuery(status = status)
        return AssetListUiState(
            AssetSearchResult(
                query,
                overview,
                AssetFilter.apply(items, categories, emptyList(), query),
                FilterOptions.of(items, emptyList()),
            ),
            query = query,
        )
    }

    private fun show(state: AssetListUiState) {
        composeRule.setContent {
            AmountsVisible {
                AssetListScreen(
                    state = state,
                    onAddAsset = { addClicks++ },
                    onOpenAsset = { opened += it },
                    onSearchChange = {},
                    onCategory = {},
                    onOpenFilters = {},
                    onClearAll = {},
                    onImportCsv = { importClicks++ },
                )
            }
        }
    }

    private val savings = item("sav", "Sổ tiết kiệm 12 tháng", "deposit", "200000000")
    private val fpt = item("fpt", "FPT", "stock", "85000000", "TCBS", quantity = "1000", unit = AssetUnit.SHARE)
    private val gold = item("gold", "Vàng nhẫn", "gold", "17000000", "Nhà", quantity = "1.5", unit = AssetUnit.CHI)
    private val closedOn =
        Instant
            .parse(
                "2026-12-01T03:00:00Z",
            ).atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    private val closed = item("old", "Sổ cũ", "deposit", "50000000", stoppedAt = closedOn)

    private val overview =
        AssetOverview(
            trackedCount = 3,
            total = BigDecimal("302000000"),
            groups =
                listOf(
                    AssetGroup(
                        defaultCategory("deposit"),
                        listOf(savings),
                        BigDecimal("200000000"),
                        BigDecimal("66.2"),
                    ),
                    AssetGroup(defaultCategory("stock"), listOf(fpt), BigDecimal("85000000"), BigDecimal("28.1")),
                    AssetGroup(defaultCategory("gold"), listOf(gold), BigDecimal("17000000"), BigDecimal("5.6")),
                ),
            stopped = listOf(closed),
        )

    @Test
    fun withNoAssetsTheEmptyStateInvitesTheFirstOne() {
        show(stateOf(AssetOverview(0, BigDecimal.ZERO, emptyList(), emptyList())))

        composeRule.onNodeWithText("Chưa có tài sản nào").assertIsDisplayed()
        composeRule
            .onNodeWithText(
                "Thêm tài sản đầu tiên, như sổ tiết kiệm, vàng hay cổ phiếu, để thấy bức tranh tài chính của bạn.",
            ).assertIsDisplayed()
        composeRule.onNodeWithText("Thêm tài sản đầu tiên").performClick()
        assertEquals(1, addClicks)
        composeRule.onNodeWithText("Nhập từ file CSV").performClick()
        assertEquals(1, importClicks)
    }

    @Test
    fun aStaleAssetReadsItsAgeInItsRowAndTheOthersDoNot() {
        val stale = savings.copy(staleDays = 38)
        show(
            stateOf(
                overview.copy(
                    groups =
                        listOf(overview.groups[0].copy(items = listOf(stale))) + overview.groups.drop(1),
                ),
            ),
        )

        composeRule
            .onNode(hasClickAction() and hasText("Sổ tiết kiệm 12 tháng") and hasText("Số liệu cũ 38 ngày"))
            .assertExists()
        assertEquals(
            1,
            composeRule
                .onAllNodesWithText(
                    "Số liệu cũ",
                    substring = true,
                    useUnmergedTree = true,
                ).fetchSemanticsNodes()
                .size,
        )
    }

    @Test
    fun theSummaryCountsTrackedAssetsAndShowsTheirTotal() {
        show(stateOf(overview))

        composeRule.onNodeWithText("3 tài sản").assertIsDisplayed()
        composeRule.onNodeWithText("302.000.000 ₫").assertIsDisplayed()
    }

    @Test
    fun eachGroupHeaderShowsItsNameCountTotalAndShare() {
        show(stateOf(overview))

        composeRule.onNodeWithText("Tiền gửi · 1").assertIsDisplayed()
        composeRule.onNodeWithText("66,2%").assertIsDisplayed()
        composeRule.onNodeWithText("Cổ phiếu · 1").assertIsDisplayed()
        composeRule.onNodeWithText("28,1%").assertIsDisplayed()
        composeRule.onNodeWithText("Vàng · 1").assertIsDisplayed()
    }

    @Test
    fun rowsShowThePlatformAndQuantityAndOpenTheAssetWhenTapped() {
        show(stateOf(overview))

        composeRule.onNodeWithText("Vietcombank").assertIsDisplayed()
        composeRule.onNodeWithText("TCBS · 1.000 cổ phiếu").assertIsDisplayed()
        composeRule.onNodeWithText("Nhà · 1,5 chỉ").assertIsDisplayed()
        composeRule.onNodeWithText("FPT").performClick()
        assertEquals(listOf("fpt"), opened)
    }

    @Test
    fun hiddenAmountsLeaveThePlatformAndQuantity() {
        // F-009: nothing provides the setting, so amounts are hidden as before the setting is read.
        composeRule.setContent {
            AhaTheme {
                AssetListScreen(
                    state = stateOf(overview),
                    onAddAsset = {},
                    onSearchChange = {},
                    onCategory = {},
                    onOpenFilters = {},
                    onClearAll = {},
                    onOpenAsset = {},
                )
            }
        }

        composeRule.assertNoAmountShown()
        composeRule.onNodeWithText("TCBS · 1.000 cổ phiếu").assertIsDisplayed()
        composeRule.onNodeWithText("66,2%", substring = true).assertIsDisplayed()
    }

    @Test
    fun theDefaultStatusLeavesStoppedAssetsOut() {
        show(stateOf(overview))

        composeRule.onNodeWithText("Sổ cũ").assertDoesNotExist()
        composeRule.onNodeWithText("Đã ngừng theo dõi (1)").assertDoesNotExist()
    }

    @Test
    fun withAllStatusesTheStoppedAssetsShowWhenEachWasStopped() {
        show(stateOf(overview, StatusFilter.ALL))
        composeRule.onNodeWithText("Đã ngừng theo dõi (1)").performScrollTo()
        composeRule.onNodeWithText("Sổ cũ").performScrollTo()

        composeRule.onNodeWithText("Sổ cũ").assertIsDisplayed()
        composeRule.onNodeWithText("Đã ngừng 01/12/2026").assertIsDisplayed()
    }

    @Test
    fun aCustomGroupCardShowsTheNameTheOwnerGaveIt() {
        val bitcoin = item("btc", "Bitcoin", "c1", "50000000")
        val withCustom =
            overview.copy(
                groups =
                    overview.groups +
                        AssetGroup(
                            customCategory("c1", "Tiền điện tử"),
                            listOf(bitcoin),
                            BigDecimal("50000000"),
                            BigDecimal("14.2"),
                        ),
            )
        show(stateOf(withCustom))

        composeRule.onNodeWithText("Tiền điện tử · 1").performScrollTo().assertIsDisplayed()
    }
}
