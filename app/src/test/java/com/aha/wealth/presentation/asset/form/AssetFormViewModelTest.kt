package com.aha.wealth.presentation.asset.form

import androidx.lifecycle.SavedStateHandle
import com.aha.wealth.core.navigation.AssetRoutes
import com.aha.wealth.domain.asset.AssetError
import com.aha.wealth.domain.asset.CreateAssetUseCase
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.sequentialIds
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

class AssetFormViewModelTest {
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

    private fun valuation(assetId: String) =
        Valuation("v-$assetId", assetId, testToday, null, null, BigDecimal("1"), "VND", ValuationSource.MANUAL, 1L)

    private fun viewModel(
        categoryId: String = "deposit",
        assets: InMemoryAssetRepository = InMemoryAssetRepository(),
    ) = AssetFormViewModel(
        SavedStateHandle(mapOf(AssetRoutes.ARG_CATEGORY to categoryId)),
        CreateAssetUseCase(assets, platforms, sequentialIds(), fixedAssetClock, testZone),
        assets,
        platforms,
        fixedAssetClock,
        testZone,
    )

    @Test
    fun startsFromTheGroupDefaultsWithOnlyActivePlatformsAndToday() {
        val state = viewModel("deposit").uiState.value

        assertFalse(state.isLoading)
        assertEquals(ValuationMethod.TOTAL_VALUE, state.draft.valuationMethod)
        assertEquals(testToday, state.draft.valuationDate)
        assertEquals(listOf("tcb", "vcb"), state.platforms.map { it.id }.sorted())
        assertNull(state.draft.platformId)
        assertFalse(state.hasChanges)
    }

    @Test
    fun thePlatformDefaultsToTheOneOfTheLatestAssetInTheSameGroup() {
        val assets =
            InMemoryAssetRepository(
                listOf(
                    storedAsset("a", "Sổ A", platformId = "vcb").copy(categoryId = "deposit", createdAt = 1L),
                    storedAsset("b", "Sổ B", platformId = "tcb").copy(categoryId = "deposit", createdAt = 5L),
                    storedAsset("c", "FPT", platformId = "vcb").copy(createdAt = 9L),
                ),
                listOf(valuation("a"), valuation("b"), valuation("c")),
            )

        val state = viewModel("deposit", assets).uiState.value

        assertEquals("tcb", state.draft.platformId)
        assertFalse(state.hasChanges)
    }

    @Test
    fun aDefaultPlatformThatIsNoLongerActiveIsNotPicked() {
        val assets =
            InMemoryAssetRepository(
                listOf(storedAsset("a", "Sổ A", platformId = "old").copy(categoryId = "deposit")),
                listOf(valuation("a")),
            )

        assertNull(
            viewModel("deposit", assets)
                .uiState.value.draft.platformId,
        )
    }

    @Test
    fun errorsAppearOnlyAfterTheFirstSaveAndThenFollowEachEdit() {
        val viewModel = viewModel()

        viewModel.onNameChange("")
        assertEquals(emptySet<AssetError>(), viewModel.uiState.value.errors)

        viewModel.save()
        assertEquals(
            setOf(AssetError.NameEmpty, AssetError.PlatformMissing, AssetError.AmountInvalid),
            viewModel.uiState.value.errors,
        )

        viewModel.onNameChange("Sổ tiết kiệm 12 tháng")
        viewModel.onPlatformChange("vcb")
        assertEquals(setOf(AssetError.AmountInvalid), viewModel.uiState.value.errors)

        viewModel.onNoteChange("x".repeat(501))
        viewModel.onDateChange(testToday.plusDays(1))
        assertEquals(
            setOf(AssetError.AmountInvalid, AssetError.NoteTooLong, AssetError.DateInFuture),
            viewModel.uiState.value.errors,
        )
    }

    @Test
    fun amountsKeepOnlyDigits() {
        val viewModel = viewModel()

        viewModel.onTotalValueChange("200.000a000")
        viewModel.onCostBasisChange("1,5")

        assertEquals("200000000", viewModel.uiState.value.draft.totalValue)
        assertEquals("15", viewModel.uiState.value.draft.costBasis)
    }

    @Test
    fun aValidDepositIsSavedAndItsIdReported() =
        runTest {
            val assets = InMemoryAssetRepository()
            val viewModel = viewModel("deposit", assets)

            viewModel.onNameChange("Sổ tiết kiệm 12 tháng")
            viewModel.onPlatformChange("vcb")
            viewModel.onTotalValueChange("200000000")
            viewModel.save()

            val saved = assets.observeAll().first().single()
            assertEquals(saved.asset.id, viewModel.uiState.value.savedAssetId)
            assertEquals(BigDecimal("200000000"), saved.current.value)
            assertEquals("deposit", saved.asset.categoryId)
        }

    @Test
    fun aTakenNameIsReportedUntilTheNameChanges() {
        val assets =
            InMemoryAssetRepository(
                listOf(storedAsset("a", "Sổ tiết kiệm", platformId = "vcb").copy(categoryId = "deposit")),
                listOf(valuation("a")),
            )
        val viewModel = viewModel("deposit", assets)

        viewModel.onNameChange("sổ TIẾT kiệm")
        viewModel.onPlatformChange("vcb")
        viewModel.onTotalValueChange("1")
        viewModel.save()
        assertEquals(setOf(AssetError.NameTaken), viewModel.uiState.value.errors)

        viewModel.onNoteChange("ghi chú")
        assertEquals(setOf(AssetError.NameTaken), viewModel.uiState.value.errors)

        viewModel.onNameChange("Sổ tiết kiệm 2")
        assertEquals(emptySet<AssetError>(), viewModel.uiState.value.errors)
    }

    @Test
    fun leavingWithoutChangesExitsAtOnce() {
        val viewModel = viewModel()

        viewModel.requestExit()

        assertTrue(viewModel.uiState.value.exitRequested)
    }

    @Test
    fun leavingWithChangesAsksFirst() {
        val viewModel = viewModel()
        viewModel.onTotalValueChange("5")

        viewModel.requestExit()
        assertTrue(viewModel.uiState.value.showDiscardDialog)
        viewModel.dismissDiscard()
        assertFalse(viewModel.uiState.value.showDiscardDialog)
        assertFalse(viewModel.uiState.value.exitRequested)

        viewModel.requestExit()
        viewModel.confirmDiscard()
        assertTrue(viewModel.uiState.value.exitRequested)
    }

    @Test
    fun theOptionalSectionStartsFoldedAndToggles() {
        val viewModel = viewModel()

        assertFalse(viewModel.uiState.value.moreExpanded)
        viewModel.toggleMore()
        assertTrue(viewModel.uiState.value.moreExpanded)
    }

    @Test
    fun anUnknownGroupLeavesTheForm() {
        assertTrue(viewModel("crypto").uiState.value.exitRequested)
    }
}
