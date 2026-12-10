package com.aha.wealth.presentation.asset.form

import androidx.lifecycle.SavedStateHandle
import com.aha.wealth.core.navigation.AssetRoutes
import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.AssetError
import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.UpdateAssetUseCase
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.asset.testNow
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

class AssetEditViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val platforms =
        InMemoryPlatformRepository(
            listOf(
                testPlatform("vcb", "Vietcombank"),
                testPlatform("tcb", "Techcombank"),
                testPlatform("old", "Ngân hàng cũ", PlatformStatus.ARCHIVED),
            ),
        )

    private val fpt = storedAsset("fpt", "FPT").copy(costBasis = BigDecimal("72000000"), note = "Mua đợt 1")

    private fun valuation(
        id: String,
        assetId: String = "fpt",
    ) = Valuation(
        id,
        assetId,
        testToday,
        BigDecimal("1000"),
        BigDecimal("85000"),
        BigDecimal("85000000"),
        "VND",
        ValuationSource.MANUAL,
        1L,
    )

    private fun repository(
        vararg assets: Asset,
        valuations: List<Valuation> = assets.map { valuation("v-${it.id}", it.id) },
    ) = InMemoryAssetRepository(assets.toList(), valuations)

    private fun viewModel(
        assets: InMemoryAssetRepository = repository(fpt),
        assetId: String = "fpt",
        categories: InMemoryAssetCategoryRepository = InMemoryAssetCategoryRepository(),
    ) = AssetEditViewModel(
        SavedStateHandle(mapOf(AssetRoutes.ARG_ID to assetId)),
        UpdateAssetUseCase(assets, categories, platforms, fixedAssetClock),
        assets,
        platforms,
        categories,
    )

    @Test
    fun startsFromTheAssetWithTheOptionalSectionOpen() {
        val state = viewModel().uiState.value

        assertFalse(state.isLoading)
        assertTrue(state.isEdit)
        assertEquals("stock", state.categoryId)
        assertEquals(
            AssetDraft(
                name = "FPT",
                platformId = "vcb",
                valuationMethod = ValuationMethod.QUANTITY_PRICE,
                unit = AssetUnit.SHARE,
                costBasis = "72000000",
                note = "Mua đợt 1",
                categoryId = "stock",
            ),
            state.draft,
        )
        assertTrue(state.moreExpanded)
        assertFalse(state.hasChanges)
        assertEquals(listOf("tcb", "vcb"), state.platforms.map { it.id }.sorted())
    }

    @Test
    fun theEditFormKeepsTheCostBasisInTheOptionalSectionWithNothingToOffer() {
        val state = viewModel().uiState.value

        assertFalse(state.asksForCostBasis)
        assertNull(state.costBasisOffer)
    }

    @Test
    fun anArchivedPlatformTheAssetIsOnStaysInTheList() {
        val state = viewModel(repository(fpt.copy(platformId = "old"))).uiState.value

        assertEquals(listOf("old", "tcb", "vcb"), state.platforms.map { it.id }.sorted())
        assertEquals("old", state.draft.platformId)
    }

    @Test
    fun withOneValuationTheGroupCanMoveAndTheUnitFollowsTheNewGroup() {
        val viewModel = viewModel()
        assertEquals(
            listOf("gold", "stock", "etf", "fund", "bond", "other"),
            viewModel.uiState.value.categories
                .map { it.id },
        )

        viewModel.onCategoryChange("gold")

        val state = viewModel.uiState.value
        assertEquals("gold", state.categoryId)
        assertEquals("gold", state.draft.categoryId)
        assertEquals(AssetUnit.CHI, state.draft.unit)
        assertEquals(listOf(AssetUnit.CHI, AssetUnit.LUONG, AssetUnit.GRAM), state.units)
        viewModel.onUnitChange(AssetUnit.GRAM)
        assertEquals(AssetUnit.GRAM, viewModel.uiState.value.draft.unit)
        assertTrue(viewModel.uiState.value.hasChanges)
    }

    @Test
    fun withTwoValuationsTheUnitIsLockedAndNoOtherGroupIsOffered() {
        val viewModel = viewModel(repository(fpt, valuations = listOf(valuation("a"), valuation("b"))))

        val state = viewModel.uiState.value
        assertEquals(listOf("stock"), state.categories.map { it.id })
        assertEquals(emptyList<AssetUnit>(), state.units)
        viewModel.onCategoryChange("gold")
        assertEquals("stock", viewModel.uiState.value.categoryId)
    }

    @Test
    fun savingKeepsTheValuationsAndReportsTheId() {
        val assets = repository(fpt)
        val viewModel = viewModel(assets)
        val before = assets.valuations

        viewModel.onNameChange("FPT Telecom")
        viewModel.onPlatformChange("tcb")
        viewModel.onCostBasisChange("80.000.000")
        viewModel.onNoteChange("")
        viewModel.save()

        assertEquals("fpt", viewModel.uiState.value.savedAssetId)
        assertEquals(
            fpt.copy(
                name = "FPT Telecom",
                platformId = "tcb",
                costBasis = BigDecimal("80000000"),
                note = null,
                updatedAt = testNow,
            ),
            assets.assets.single(),
        )
        assertEquals(before, assets.valuations)
    }

    @Test
    fun aTakenNameIsReportedUntilTheNameChangesAndOtherErrorsFollowEachEdit() {
        val viewModel = viewModel(repository(fpt, storedAsset("vnm", "VNM")))

        viewModel.onNameChange("vnm")
        viewModel.save()
        assertEquals(setOf(AssetError.NameTaken), viewModel.uiState.value.errors)

        viewModel.onNoteChange("a".repeat(501))
        assertEquals(setOf(AssetError.NameTaken, AssetError.NoteTooLong), viewModel.uiState.value.errors)

        viewModel.onNameChange("")
        assertEquals(setOf(AssetError.NameEmpty, AssetError.NoteTooLong), viewModel.uiState.value.errors)
    }

    @Test
    fun leavingWithChangesAsksFirst() {
        val viewModel = viewModel()

        viewModel.requestExit()
        assertTrue(viewModel.uiState.value.exitRequested)

        val changed = viewModel()
        changed.onNoteChange("khác")
        changed.requestExit()
        assertTrue(changed.uiState.value.showDiscardDialog)
        assertFalse(changed.uiState.value.exitRequested)
    }

    @Test
    fun anAssetThatIsGoneLeavesTheForm() {
        assertTrue(viewModel(assetId = "gone").uiState.value.exitRequested)
    }
}
