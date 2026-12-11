package com.aha.wealth.presentation.asset.form

import androidx.lifecycle.SavedStateHandle
import com.aha.wealth.core.navigation.AssetRoutes
import com.aha.wealth.domain.asset.AssetError
import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.asset.CreateAssetUseCase
import com.aha.wealth.domain.asset.DefaultAssetCategories
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.ObserveAssetsUseCase
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.customCategory
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.sequentialIds
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.goal.GoalStatus
import com.aha.wealth.domain.goal.InMemoryGoalRepository
import com.aha.wealth.domain.goal.ObserveGoalsUseCase
import com.aha.wealth.domain.goal.storedGoal
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.Dispatchers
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
        categories: InMemoryAssetCategoryRepository = InMemoryAssetCategoryRepository(),
        goals: InMemoryGoalRepository = InMemoryGoalRepository(),
    ) = AssetFormViewModel(
        SavedStateHandle(mapOf(AssetRoutes.ARG_CATEGORY to categoryId)),
        CreateAssetUseCase(
            assets,
            categories,
            platforms,
            goals,
            sequentialIds(),
            fixedAssetClock,
            testZone,
        ),
        assets,
        platforms,
        categories,
        ObserveGoalsUseCase(
            goals,
            ObserveAssetsUseCase(assets, platforms, categories, fixedAssetClock, testZone),
            fixedAssetClock,
            testZone,
            Dispatchers.Unconfined,
        ),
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
    fun theWorkedOutValueOfGoldCanBecomeTheCostBasis() {
        val viewModel = viewModel("gold")
        viewModel.onQuantityChange("5")
        viewModel.onUnitPriceChange("8500000")

        viewModel.useValueAsCostBasis()

        assertEquals("42500000", viewModel.uiState.value.draft.costBasis)
    }

    @Test
    fun onceTheCostBasisMatchesTheValueNothingIsOfferedUntilTheValueMovesAgain() {
        val viewModel = viewModel("gold")
        viewModel.onQuantityChange("5")
        viewModel.onUnitPriceChange("8500000")
        viewModel.useValueAsCostBasis()

        assertNull(viewModel.uiState.value.costBasisOffer)

        viewModel.onQuantityChange("6")

        assertEquals("42500000", viewModel.uiState.value.draft.costBasis)
        assertEquals(BigDecimal("51000000"), viewModel.uiState.value.costBasisOffer)
    }

    @Test
    fun cashHasNoCostBasisToOffer() {
        val viewModel = viewModel("cash")
        viewModel.onTotalValueChange("30000000")

        viewModel.useValueAsCostBasis()

        assertFalse(viewModel.uiState.value.asksForCostBasis)
        assertNull(viewModel.uiState.value.costBasisOffer)
        assertEquals("", viewModel.uiState.value.draft.costBasis)
    }

    @Test
    fun anEmptyOrZeroAmountOffersNoCostBasis() {
        val viewModel = viewModel("deposit")
        assertNull(viewModel.uiState.value.costBasisOffer)

        viewModel.onTotalValueChange("0")

        assertNull(viewModel.uiState.value.costBasisOffer)
    }

    @Test
    fun aPriceChangedAfterTheFillIsOfferedAgain() {
        val viewModel = viewModel("gold")
        viewModel.onQuantityChange("5")
        viewModel.onUnitPriceChange("8500000")
        viewModel.useValueAsCostBasis()

        viewModel.onUnitPriceChange("9000000")

        assertEquals("42500000", viewModel.uiState.value.draft.costBasis)
        assertEquals(BigDecimal("45000000"), viewModel.uiState.value.costBasisOffer)
    }

    @Test
    fun theTypedAmountOfADepositCanBecomeTheCostBasis() {
        val viewModel = viewModel("deposit")
        viewModel.onTotalValueChange("200000000")

        viewModel.useValueAsCostBasis()

        assertEquals("200000000", viewModel.uiState.value.draft.costBasis)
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

    @Test
    fun aStockStartsAsQuantityTimesPriceInShares() {
        val state = viewModel("stock").uiState.value

        assertEquals(ValuationMethod.QUANTITY_PRICE, state.draft.valuationMethod)
        assertEquals(AssetUnit.SHARE, state.draft.unit)
        assertTrue(state.canChangeMethod)
    }

    @Test
    fun aFundCanSwitchToQuantityTimesPriceButADepositCannot() {
        val fund = viewModel("fund")
        assertEquals(ValuationMethod.TOTAL_VALUE, fund.uiState.value.draft.valuationMethod)
        fund.onMethodChange(ValuationMethod.QUANTITY_PRICE)
        assertEquals(ValuationMethod.QUANTITY_PRICE, fund.uiState.value.draft.valuationMethod)
        assertEquals(AssetUnit.FUND_CERT, fund.uiState.value.draft.unit)

        val deposit = viewModel("deposit")
        assertFalse(deposit.uiState.value.canChangeMethod)
        deposit.onMethodChange(ValuationMethod.QUANTITY_PRICE)
        assertEquals(ValuationMethod.TOTAL_VALUE, deposit.uiState.value.draft.valuationMethod)
    }

    @Test
    fun goldOffersThreeUnitsAndStartsWithChi() {
        val gold = viewModel("gold")

        assertEquals(listOf(AssetUnit.CHI, AssetUnit.LUONG, AssetUnit.GRAM), gold.uiState.value.units)
        assertEquals(AssetUnit.CHI, gold.uiState.value.draft.unit)
        gold.onUnitChange(AssetUnit.GRAM)
        assertEquals(AssetUnit.GRAM, gold.uiState.value.draft.unit)
        gold.onUnitChange(AssetUnit.SHARE)
        assertEquals(AssetUnit.GRAM, gold.uiState.value.draft.unit)
    }

    @Test
    fun theQuantityKeepsDigitsAndOneDecimalCommaWhileThePriceKeepsDigits() {
        val stock = viewModel("stock")

        stock.onQuantityChange("1.5")
        assertEquals("1,5", stock.uiState.value.draft.quantity)
        stock.onQuantityChange("1,2,3x")
        assertEquals("1,23", stock.uiState.value.draft.quantity)
        stock.onUnitPriceChange("85.000")
        assertEquals("85000", stock.uiState.value.draft.unitPrice)
    }

    @Test
    fun theCurrentValueIsWorkedOutAsSoonAsBothNumbersAreThere() {
        val stock = viewModel("stock")
        assertNull(stock.uiState.value.currentValue)

        stock.onQuantityChange("1000")
        assertNull(stock.uiState.value.currentValue)
        stock.onUnitPriceChange("85000")
        assertEquals(BigDecimal("85000000"), stock.uiState.value.currentValue)

        stock.onQuantityChange("1,5")
        stock.onUnitPriceChange("3")
        assertEquals(BigDecimal("5"), stock.uiState.value.currentValue)
    }

    @Test
    fun aStockIsSavedWithItsQuantityAndPrice() =
        runTest {
            val assets = InMemoryAssetRepository()
            val stock = viewModel("stock", assets)

            stock.onNameChange("FPT")
            stock.onPlatformChange("vcb")
            stock.onQuantityChange("1000")
            stock.onUnitPriceChange("85000")
            stock.save()

            val saved = assets.observeAll().first().single()
            assertEquals(stock.uiState.value.savedAssetId, saved.asset.id)
            assertEquals(AssetUnit.SHARE, saved.asset.unit)
            assertEquals(BigDecimal("1000"), saved.current.quantity)
            assertEquals(BigDecimal("85000"), saved.current.unitPrice)
            assertEquals(BigDecimal("85000000"), saved.current.value)
        }

    @Test
    fun tooManyDecimalsAndAMissingPriceAreReported() {
        val stock = viewModel("stock")
        stock.onNameChange("FPT")
        stock.onPlatformChange("vcb")
        stock.onQuantityChange("1,1234567")

        stock.save()

        assertEquals(setOf(AssetError.QuantityTooPrecise, AssetError.PriceInvalid), stock.uiState.value.errors)
    }

    @Test
    fun aPlatformCreatedFromTheFormIsPickedAndWhatWasTypedStays() {
        val viewModel = viewModel()
        viewModel.onNameChange("Sổ tiết kiệm")
        viewModel.onTotalValueChange("5")
        viewModel.onPlatformChange("vcb")
        viewModel.save()

        viewModel.onPlatformCreated("tcb")

        val draft = viewModel.uiState.value.draft
        assertEquals("tcb", draft.platformId)
        assertEquals("Sổ tiết kiệm", draft.name)
        assertEquals("5", draft.totalValue)
    }

    @Test
    fun aCustomGroupStartsFromItsDefaultMethodWithTheUnitDonVi() {
        val categories =
            InMemoryAssetCategoryRepository(
                DefaultAssetCategories.all + customCategory("c1", "Tiền điện tử", ValuationMethod.QUANTITY_PRICE),
            )

        val state = viewModel("c1", categories = categories).uiState.value

        assertEquals("Tiền điện tử", state.category?.name)
        assertEquals(ValuationMethod.QUANTITY_PRICE, state.draft.valuationMethod)
        assertEquals(listOf(AssetUnit.UNIT), state.units)
        assertEquals(AssetUnit.UNIT, state.draft.unit)
        assertTrue(state.canChangeMethod)
    }

    private fun AssetFormViewModel.typeADeposit() {
        onNameChange("Sổ tiết kiệm 12 tháng")
        onPlatformChange("vcb")
        onTotalValueChange("200000000")
    }

    @Test
    fun continuingOpensTheReviewWithTheTotalBeforeAndSavesNothingYet() =
        runTest {
            val assets =
                InMemoryAssetRepository(listOf(storedAsset("a", "Quỹ", platformId = "vcb")), listOf(valuation("a")))
            val viewModel = viewModel("deposit", assets)
            viewModel.typeADeposit()

            viewModel.next()

            val state = viewModel.uiState.value
            assertEquals(AddAssetStep.REVIEW, state.step)
            assertEquals(BigDecimal("1"), state.totalBefore)
            assertEquals(BigDecimal("200000000"), state.addedValue)
            assertEquals(1, assets.observeAll().first().size)
        }

    @Test
    fun continuingWithErrorsStaysOnTheDetails() {
        val viewModel = viewModel("deposit")

        viewModel.next()

        assertEquals(AddAssetStep.DETAILS, viewModel.uiState.value.step)
        assertTrue(AssetError.NameEmpty in viewModel.uiState.value.errors)
    }

    @Test
    fun goingBackFromTheReviewKeepsWhatWasTyped() {
        val viewModel = viewModel("deposit")
        viewModel.typeADeposit()
        viewModel.next()

        viewModel.back()

        assertEquals(AddAssetStep.DETAILS, viewModel.uiState.value.step)
        assertEquals("Sổ tiết kiệm 12 tháng", viewModel.uiState.value.draft.name)
        assertEquals(false, viewModel.uiState.value.showDiscardDialog)
    }

    @Test
    fun aNameTakenWhenSavingTheReviewSendsTheFormBackToTheDetails() {
        val assets =
            InMemoryAssetRepository(
                listOf(storedAsset("a", "Sổ tiết kiệm 12 tháng", platformId = "vcb").copy(categoryId = "deposit")),
                listOf(valuation("a")),
            )
        val viewModel = viewModel("deposit", assets)
        viewModel.typeADeposit()
        viewModel.next()

        viewModel.save()

        assertEquals(AddAssetStep.DETAILS, viewModel.uiState.value.step)
        assertEquals(setOf(AssetError.NameTaken), viewModel.uiState.value.errors)
    }

    private val withGoals =
        InMemoryGoalRepository(listOf(storedGoal(), storedGoal("house", "Mua nhà", status = GoalStatus.PAUSED)))

    @Test
    fun anActiveGoalBringsTheGoalStepWithOnlyActiveGoals() {
        val viewModel = viewModel("deposit", goals = withGoals)
        viewModel.typeADeposit()

        viewModel.next()

        val state = viewModel.uiState.value
        assertEquals(AddAssetStep.GOALS, state.step)
        assertEquals(listOf("Quỹ khẩn cấp"), state.goals.choices.map { it.name })
    }

    @Test
    fun thePickedSharesAreSavedWithTheAsset() =
        runTest {
            val assets = InMemoryAssetRepository()
            val viewModel = viewModel("deposit", assets, goals = withGoals)
            viewModel.typeADeposit()
            viewModel.next()

            viewModel.toggleGoal("emergency")
            viewModel.next()
            assertEquals(AddAssetStep.GOALS, viewModel.uiState.value.step)
            assertEquals(setOf("emergency"), viewModel.uiState.value.goals.missing)
            viewModel.onGoalPercentChange("emergency", "60")
            viewModel.next()
            assertEquals(AddAssetStep.REVIEW, viewModel.uiState.value.step)
            viewModel.save()

            val id =
                assets
                    .observeAll()
                    .first()
                    .single()
                    .asset.id
            assertEquals(mapOf(id to mapOf("emergency" to 60)), assets.createdAllocations)
        }

    @Test
    fun skippingDropsThePicksAndBackFromTheReviewReturnsToTheGoals() {
        val viewModel = viewModel("deposit", goals = withGoals)
        viewModel.typeADeposit()
        viewModel.next()
        viewModel.toggleGoal("emergency")
        viewModel.onGoalPercentChange("emergency", "60")

        viewModel.skipGoals()
        assertEquals(AddAssetStep.REVIEW, viewModel.uiState.value.step)
        assertEquals(emptyMap<String, Int>(), viewModel.uiState.value.goals.percents)

        viewModel.back()
        assertEquals(AddAssetStep.GOALS, viewModel.uiState.value.step)
        viewModel.back()
        assertEquals(AddAssetStep.DETAILS, viewModel.uiState.value.step)
    }

    @Test
    fun backFromTheReviewKeepsThePickedGoals() {
        val viewModel = viewModel("deposit", goals = withGoals)
        viewModel.typeADeposit()
        viewModel.next()
        viewModel.toggleGoal("emergency")
        viewModel.onGoalPercentChange("emergency", "60")
        viewModel.next()
        assertEquals(AddAssetStep.REVIEW, viewModel.uiState.value.step)

        viewModel.back()

        assertEquals(AddAssetStep.GOALS, viewModel.uiState.value.step)
        assertEquals(mapOf("emergency" to 60), viewModel.uiState.value.goals.percents)
    }
}
