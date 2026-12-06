package com.aha.wealth.presentation.asset.detail

import androidx.lifecycle.SavedStateHandle
import com.aha.wealth.core.navigation.AssetRoutes
import com.aha.wealth.domain.asset.AddValuationUseCase
import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.AssetError
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.Currencies
import com.aha.wealth.domain.asset.DeleteValuationUseCase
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

/** S8: the add-a-valuation sheet. */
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
            ObserveAssetDetailUseCase(assets, platforms),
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
}
