package com.aha.wealth.presentation.asset.detail

import androidx.lifecycle.SavedStateHandle
import com.aha.wealth.core.navigation.AssetRoutes
import com.aha.wealth.domain.asset.AddValuationUseCase
import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.AssetError
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.Currencies
import com.aha.wealth.domain.asset.DeleteValuationUseCase
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.ObserveAssetDetailUseCase
import com.aha.wealth.domain.asset.UpdateValuationUseCase
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationInput
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.sequentialIds
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.transaction.InMemoryTransactionRepository
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import java.math.RoundingMode

/** S8 and S9: the sheet that adds, edits and deletes a valuation. */
class ValuationSheetViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val platforms = InMemoryPlatformRepository(listOf(testPlatform()))
    private val fpt = storedAsset("fpt", "FPT")

    private fun stock(
        id: String,
        daysAgo: Long,
        quantity: String = "1000",
        price: String = "85000",
    ) = Valuation(
        id,
        "fpt",
        testToday.minusDays(daysAgo),
        BigDecimal(quantity),
        BigDecimal(price),
        BigDecimal(quantity).multiply(BigDecimal(price)).setScale(0, RoundingMode.HALF_UP),
        Currencies.VND,
        ValuationSource.MANUAL,
        1L,
    )

    private fun viewModel(assets: InMemoryAssetRepository) =
        ValuationSheetViewModel(
            SavedStateHandle(mapOf(AssetRoutes.ARG_ID to "fpt")),
            ObserveAssetDetailUseCase(
                assets,
                platforms,
                InMemoryAssetCategoryRepository(),
                InMemoryTransactionRepository(assets),
                fixedAssetClock,
                testZone,
            ),
            AddValuationUseCase(assets, sequentialIds(), fixedAssetClock, testZone),
            UpdateValuationUseCase(assets, fixedAssetClock, testZone),
            DeleteValuationUseCase(assets),
            fixedAssetClock,
            testZone,
        )

    private fun repository(
        asset: Asset = fpt,
        vararg valuations: Valuation = arrayOf(stock("v1", 5, quantity = "1500.5")),
    ) = InMemoryAssetRepository(listOf(asset), valuations.toList())

    @Test
    fun theSheetOpensWithTheCurrentNumbersAndToday() {
        val viewModel = viewModel(repository())

        viewModel.openAdd()

        val sheet = viewModel.sheet.value!!
        assertEquals(ValuationSheetMode.Add, sheet.mode)
        assertEquals(
            ValuationInput(quantity = "1500,5", unitPrice = "85000", amount = "127542500", date = testToday),
            sheet.draft,
        )
        assertEquals(BigDecimal("127542500"), sheet.newValue)
        assertEquals(BigDecimal.ZERO, sheet.change)
        assertEquals(false, sheet.isDirty)
        assertNull(sheet.replacedValue)
    }

    @Test
    fun typingShowsTheNewValueItsChangeAndABigJump() {
        val viewModel = viewModel(repository(fpt, stock("v1", 5)))
        viewModel.openAdd()

        viewModel.onUnitPriceChange("90.000")
        assertEquals(BigDecimal("90000000"), viewModel.sheet.value!!.newValue)
        assertEquals(BigDecimal("5000000"), viewModel.sheet.value!!.change)
        assertNull(viewModel.sheet.value!!.bigJump)
        assertTrue(viewModel.sheet.value!!.isDirty)

        viewModel.onUnitPriceChange("850000")
        assertEquals(900, viewModel.sheet.value!!.bigJump)

        viewModel.onQuantityChange("1.5")
        assertEquals(
            "1,5",
            viewModel.sheet.value!!
                .draft.quantity,
        )
    }

    @Test
    fun aDayThatAlreadyHasAValuationIsAnnounced() {
        val viewModel = viewModel(repository(fpt, stock("v1", 5), stock("v0", 9, price = "70000")))
        viewModel.openAdd()

        viewModel.onDateChange(testToday.minusDays(9))

        assertEquals(BigDecimal("70000000"), viewModel.sheet.value!!.replacedValue)
    }

    @Test
    fun errorsShowOnlyAfterTheFirstSaveAndThenFollowTheTyping() {
        val assets = repository(fpt, stock("v1", 5))
        val viewModel = viewModel(assets)
        viewModel.openAdd()

        viewModel.onUnitPriceChange("0")
        assertEquals(emptySet<AssetError>(), viewModel.sheet.value!!.errors)

        viewModel.save()
        assertEquals(setOf(AssetError.PriceInvalid), viewModel.sheet.value!!.errors)
        assertEquals(1, assets.valuations.size)

        viewModel.onUnitPriceChange("1")
        assertEquals(emptySet<AssetError>(), viewModel.sheet.value!!.errors)
    }

    @Test
    fun savingClosesTheSheetStoresTheValuationAndLeavesAMessage() {
        val assets = repository(fpt, stock("v1", 5))
        val viewModel = viewModel(assets)
        viewModel.openAdd()
        viewModel.onUnitPriceChange("90000")

        viewModel.save()

        assertNull(viewModel.sheet.value)
        assertEquals(ValuationMessage.Saved(BigDecimal("90000000"), testToday), viewModel.message.value)
        assertEquals(
            BigDecimal("90000000"),
            runBlocking {
                assets
                    .observeById("fpt")
                    .first()
                    ?.current
                    ?.value
            },
        )

        viewModel.onMessageShown()
        assertNull(viewModel.message.value)
    }

    @Test
    fun aTotalValueAssetOpensWithItsAmount() {
        val deposit = fpt.copy(categoryId = "deposit", valuationMethod = ValuationMethod.TOTAL_VALUE, unit = null)
        val first =
            Valuation("v1", "fpt", testToday, null, null, BigDecimal("200000000"), "VND", ValuationSource.MANUAL, 1L)
        val viewModel = viewModel(repository(deposit, first))

        viewModel.openAdd()
        viewModel.onAmountChange("206.000.000")

        assertEquals(
            "206000000",
            viewModel.sheet.value!!
                .draft.amount,
        )
        assertEquals(BigDecimal("6000000"), viewModel.sheet.value!!.change)
        assertEquals(BigDecimal("200000000"), viewModel.sheet.value!!.replacedValue)
    }

    @Test
    fun closingAfterTypingAsksFirstAndClosingUntouchedDoesNot() {
        val viewModel = viewModel(repository())
        viewModel.openAdd()
        viewModel.requestClose()
        assertNull(viewModel.sheet.value)

        viewModel.openAdd()
        viewModel.onUnitPriceChange("1")
        viewModel.requestClose()
        assertTrue(viewModel.sheet.value!!.showDiscard)

        viewModel.dismissDiscard()
        assertEquals(false, viewModel.sheet.value!!.showDiscard)

        viewModel.requestClose()
        viewModel.confirmDiscard()
        assertNull(viewModel.sheet.value)
    }

    @Test
    fun aStoppedAssetGetsNoSheet() {
        val viewModel = viewModel(repository(storedAsset("fpt", "FPT", status = AssetStatus.STOPPED)))

        viewModel.openAdd()

        assertNull(viewModel.sheet.value)
    }

    @Test
    fun editingOpensTheValuationWithItsOwnNumbersAndComparesWithItsOldValue() {
        val viewModel = viewModel(repository(fpt, stock("v1", 5), stock("v0", 9, price = "70000")))

        viewModel.openEdit("v0")

        val sheet = viewModel.sheet.value!!
        assertEquals(ValuationSheetMode.Edit("v0"), sheet.mode)
        assertEquals(
            ValuationInput(quantity = "1000", unitPrice = "70000", amount = "70000000", date = testToday.minusDays(9)),
            sheet.draft,
        )
        assertEquals(BigDecimal("70000000"), sheet.compared)
        assertTrue(sheet.canDelete)
        assertNull(sheet.replacedValue)

        viewModel.onUnitPriceChange("90000")
        assertEquals(BigDecimal("20000000"), viewModel.sheet.value!!.change)
        assertEquals(29, viewModel.sheet.value!!.bigJump)
    }

    @Test
    fun theOnlyValuationCannotBeDeleted() {
        val viewModel = viewModel(repository(fpt, stock("v1", 5)))
        viewModel.openEdit("v1")

        assertEquals(false, viewModel.sheet.value!!.canDelete)
        viewModel.requestDelete()
        assertEquals(false, viewModel.sheet.value!!.confirmDelete)
    }

    @Test
    fun movingToTheDayOfAnotherValuationIsAnErrorAtOnce() {
        val assets = repository(fpt, stock("v1", 5), stock("v0", 9, price = "70000"))
        val viewModel = viewModel(assets)
        viewModel.openEdit("v1")

        viewModel.onDateChange(testToday.minusDays(9))
        assertEquals(setOf(AssetError.DateTaken), viewModel.sheet.value!!.errors)
        assertNull(viewModel.sheet.value!!.replacedValue)

        viewModel.save()
        assertEquals(setOf(AssetError.DateTaken), viewModel.sheet.value!!.errors)
        assertEquals(testToday.minusDays(5), assets.valuations.single { it.id == "v1" }.valuationDate)

        viewModel.onDateChange(testToday.minusDays(3))
        assertEquals(emptySet<AssetError>(), viewModel.sheet.value!!.errors)
    }

    @Test
    fun savingAnEditKeepsTheValuationMarksItManualAndLeavesAMessage() {
        val assets = repository(fpt, stock("v1", 5).copy(source = ValuationSource.CSV_IMPORT))
        val viewModel = viewModel(assets)
        viewModel.openEdit("v1")
        viewModel.onUnitPriceChange("90000")

        viewModel.save()

        assertNull(viewModel.sheet.value)
        assertEquals(ValuationMessage.Edited(testToday.minusDays(5)), viewModel.message.value)
        val stored = assets.valuations.single()
        assertEquals("v1", stored.id)
        assertEquals(BigDecimal("90000"), stored.unitPrice)
        assertEquals(ValuationSource.MANUAL, stored.source)
    }

    @Test
    fun deletingAsksFirstThenRemovesTheValuationAndLeavesAMessage() {
        val assets = repository(fpt, stock("v1", 5), stock("v0", 9, price = "70000"))
        val viewModel = viewModel(assets)
        viewModel.openEdit("v1")

        viewModel.requestDelete()
        assertTrue(viewModel.sheet.value!!.confirmDelete)
        viewModel.dismissDelete()
        assertEquals(false, viewModel.sheet.value!!.confirmDelete)
        assertEquals(2, assets.valuations.size)

        viewModel.requestDelete()
        viewModel.confirmDelete()

        assertNull(viewModel.sheet.value)
        assertEquals(ValuationMessage.Deleted(testToday.minusDays(5)), viewModel.message.value)
        assertEquals(listOf("v0"), assets.valuations.map { it.id })
    }

    @Test
    fun aStoppedAssetCanStillEditAndDeleteButAnUnknownValuationOpensNothing() {
        val stopped = storedAsset("fpt", "FPT", status = AssetStatus.STOPPED)
        val viewModel = viewModel(repository(stopped, stock("v1", 5), stock("v0", 9)))

        viewModel.openEdit("missing")
        assertNull(viewModel.sheet.value)

        viewModel.openEdit("v1")
        assertTrue(viewModel.sheet.value!!.canDelete)
    }
}
