package com.aha.wealth.presentation.transaction

import androidx.lifecycle.SavedStateHandle
import com.aha.wealth.core.navigation.TransactionRoutes
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.sequentialIds
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.transaction.CashFlow
import com.aha.wealth.domain.transaction.FollowUpValuation
import com.aha.wealth.domain.transaction.InMemoryTransactionRepository
import com.aha.wealth.domain.transaction.RecordTransactionUseCase
import com.aha.wealth.domain.transaction.TransactionError
import com.aha.wealth.domain.transaction.TransactionInput
import com.aha.wealth.domain.transaction.TransactionStatus
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.domain.transaction.UpdateTransactionUseCase
import com.aha.wealth.domain.transaction.sampleAssets
import com.aha.wealth.domain.transaction.sampleFpt
import com.aha.wealth.domain.transaction.sampleValuations
import com.aha.wealth.domain.transaction.testTransaction
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

class RecordTransactionViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val assets = InMemoryAssetRepository(sampleAssets, sampleValuations)
    private val categories = InMemoryAssetCategoryRepository()
    private val transactions = InMemoryTransactionRepository(assets)

    private fun viewModel(
        assetId: String? = "fpt",
        editing: String? = null,
    ) = RecordTransactionViewModel(
        SavedStateHandle(
            listOfNotNull(
                assetId?.let { TransactionRoutes.ARG_ASSET_ID to it },
                editing?.let { TransactionRoutes.ARG_ID to it },
            ).toMap(),
        ),
        assets,
        categories,
        transactions,
        RecordTransactionUseCase(assets, categories, transactions, sequentialIds(), fixedAssetClock, testZone),
        UpdateTransactionUseCase(assets, categories, transactions, fixedAssetClock, testZone),
        fixedAssetClock,
        testZone,
    )

    private suspend fun boughtFpt() {
        val bought =
            testTransaction(
                TransactionType.BUY,
                "9013500",
                quantity = "100",
                unitPrice = "90000",
                fee = "13500",
                costDelta = "9013500",
                note = "Mua thêm",
            )
        transactions.record(bought, BigDecimal("89013500"))
    }

    private fun RecordTransactionViewModel.buy100() {
        onTypeChange(TransactionType.BUY)
        onQuantityChange("100")
        onUnitPriceChange("90.000")
        onFeeChange("13.500")
    }

    @Test
    fun fromFptTheAssetIsLockedWithSixChipsAndABuyShowsItsCostChange() {
        val viewModel = viewModel()
        assertEquals(
            "FPT",
            viewModel.state.value.asset
                ?.asset
                ?.name,
        )
        assertEquals(true, viewModel.state.value.assetLocked)
        assertEquals(
            listOf(
                TransactionType.BUY,
                TransactionType.SELL,
                TransactionType.INTEREST,
                TransactionType.DIVIDEND,
                TransactionType.FEE,
                TransactionType.OTHER,
            ),
            viewModel.state.value.types,
        )

        viewModel.buy100()

        val state = viewModel.state.value
        assertEquals("90000", state.draft.unitPrice)
        assertEquals(BigDecimal("9013500"), state.amount)
        assertEquals(BigDecimal("80000000") to BigDecimal("89013500"), state.costChange)
        assertEquals(false, state.showsNoCostBasis)
    }

    @Test
    fun anAssetWithoutCostBasisSaysTheTransactionLeavesItUnset() =
        runTest {
            assets.update(sampleFpt.copy(costBasis = null))
            val viewModel = viewModel()

            viewModel.buy100()

            assertNull(viewModel.state.value.costChange)
            assertEquals(true, viewModel.state.value.showsNoCostBasis)
        }

    @Test
    fun sellingMoreThanHeldWarnsButStillSaves() {
        val viewModel = viewModel()
        viewModel.onTypeChange(TransactionType.SELL)
        viewModel.onQuantityChange("2000")
        viewModel.onUnitPriceChange("90000")

        assertEquals(BigDecimal("1000"), viewModel.state.value.oversold)
        viewModel.save()

        assertEquals(
            TransactionType.SELL,
            viewModel.state.value.saved
                ?.transaction
                ?.type,
        )
        assertEquals(1, transactions.transactions.size)
    }

    @Test
    fun savingEmptyShowsTheErrorsThenFollowsTheTyping() {
        val viewModel = viewModel()

        viewModel.save()
        assertEquals(setOf(TransactionError.TypeMissing), viewModel.state.value.errors)

        viewModel.onTypeChange(TransactionType.BUY)
        assertEquals(
            setOf(TransactionError.QuantityInvalid, TransactionError.PriceInvalid),
            viewModel.state.value.errors,
        )
        assertEquals(0, transactions.transactions.size)
    }

    @Test
    fun savingHandsBackTheTypeAndTheAssetWithoutAValuation() {
        val viewModel = viewModel()
        viewModel.buy100()
        viewModel.onNoteChange("Mua thêm")

        viewModel.save()

        val saved = viewModel.state.value.saved!!
        assertEquals(TransactionType.BUY to "fpt", saved.transaction.type to saved.asset.id)
        assertEquals(false, saved.edited)
        assertNull(saved.valuation)
        assertEquals("Mua thêm", transactions.transactions.single().note)
    }

    @Test
    fun thePreviewChecksLikeTheSaveAndOffersTheSuggestionSwitchedOff() {
        val viewModel = viewModel()
        viewModel.preview()
        assertEquals(RecordStep.DETAILS, viewModel.state.value.step)
        assertEquals(setOf(TransactionError.TypeMissing), viewModel.state.value.errors)

        viewModel.buy100()
        viewModel.preview()

        val state = viewModel.state.value
        assertEquals(RecordStep.PREVIEW, state.step)
        assertEquals(FollowUpValuation.Quantity(BigDecimal("1100"), BigDecimal("90000"), testToday), state.followUp)
        assertEquals(false, state.applyFollowUp)
        assertEquals(0, transactions.transactions.size)

        viewModel.back()
        assertEquals(RecordStep.DETAILS to "100", viewModel.state.value.step to viewModel.state.value.draft.quantity)
    }

    @Test
    fun recordingWithTheSwitchOnSavesTheSuggestedValuationWithIt() {
        val viewModel = viewModel()
        viewModel.buy100()
        viewModel.preview()
        viewModel.onApplyFollowUpChange(true)

        viewModel.save()

        val valuation =
            viewModel.state.value.saved
                ?.valuation
        assertEquals(BigDecimal("99000000") to testToday, valuation?.value to valuation?.valuationDate)
        assertEquals(BigDecimal("99000000"), assets.valuations.last().value)
    }

    @Test
    fun recordingWithTheSwitchOffSavesNoValuation() {
        val viewModel = viewModel()
        viewModel.buy100()
        viewModel.preview()

        viewModel.save()

        assertNull(
            viewModel.state.value.saved
                ?.valuation,
        )
        assertEquals(sampleValuations.size, assets.valuations.size)
    }

    @Test
    fun closingAfterTypingAsksFirst() {
        val clean = viewModel()
        clean.requestClose()
        assertEquals(true, clean.state.value.exitRequested)

        val typed = viewModel()
        typed.onTypeChange(TransactionType.BUY)
        typed.requestClose()
        assertEquals(true to false, typed.state.value.showDiscard to typed.state.value.exitRequested)
        typed.dismissDiscard()
        assertEquals(false, typed.state.value.showDiscard)
        typed.requestClose()
        typed.confirmDiscard()
        assertEquals(true, typed.state.value.exitRequested)
    }

    @Test
    fun fromS0TheAssetIsPickedAndAnUnsuitedTypeIsCleared() {
        val viewModel = viewModel(assetId = null)
        assertEquals(emptyList<TransactionType>(), viewModel.state.value.types)
        viewModel.save()
        assertEquals(setOf(TransactionError.AssetMissing), viewModel.state.value.errors)

        viewModel.onAssetPicked("fund-b")
        viewModel.onTypeChange(TransactionType.DEPOSIT)
        assertEquals(false, viewModel.state.value.assetLocked)
        assertEquals(TransactionType.DEPOSIT, viewModel.state.value.draft.type)

        viewModel.onAssetPicked("fpt")
        assertNull(viewModel.state.value.draft.type)
    }

    @Test
    fun fromS0TheFlowStartsByChoosingAndChangingTheAssetKeepsTheTyping() {
        val viewModel = viewModel(assetId = null)
        assertEquals(RecordStep.CHOOSE, viewModel.state.value.step)

        viewModel.onAssetPicked("fpt")
        assertEquals(RecordStep.DETAILS, viewModel.state.value.step)
        viewModel.onTypeChange(TransactionType.BUY)

        viewModel.changeAsset()
        assertEquals(RecordStep.CHOOSE, viewModel.state.value.step)
        viewModel.onAssetPicked("fpt")
        assertEquals(
            RecordStep.DETAILS to TransactionType.BUY,
            viewModel.state.value.step to viewModel.state.value.draft.type,
        )

        viewModel.back()
        assertEquals(RecordStep.CHOOSE, viewModel.state.value.step)
        viewModel.back()
        assertEquals(true to false, viewModel.state.value.showDiscard to viewModel.state.value.exitRequested)
    }

    @Test
    fun fromS7TheFlowStartsAtTheDetailsAndBackCloses() {
        val viewModel = viewModel()
        assertEquals(RecordStep.DETAILS, viewModel.state.value.step)

        viewModel.back()

        assertEquals(true, viewModel.state.value.exitRequested)
    }

    @Test
    fun aTransferSaysHowItCountsOnceItsTargetIsPicked() {
        val viewModel = viewModel(assetId = "vcb-cash")
        viewModel.onTypeChange(TransactionType.TRANSFER)
        assertNull(viewModel.state.value.transferFlow)

        viewModel.onTargetPicked("fund-b")

        assertEquals(
            "Quỹ mở B",
            viewModel.state.value.target
                ?.name,
        )
        assertEquals("fund-b", viewModel.state.value.draft.counterAssetId)
        assertEquals(CashFlow.IN, viewModel.state.value.transferFlow)
    }

    @Test
    fun numbersKeepOnlyWhatTheirFieldTakes() {
        val viewModel = viewModel()
        viewModel.onQuantityChange("1.5a")
        viewModel.onAmountChange("10.000.000 ₫")
        viewModel.onExternalMoneyChange(true)
        viewModel.onDateChange(testToday.minusDays(3))

        val draft = viewModel.state.value.draft
        assertEquals("1,5", draft.quantity)
        assertEquals("10000000", draft.amount)
        viewModel.onAmountChange("-50")
        assertEquals("-50", viewModel.state.value.draft.amount)
        assertEquals(true, draft.externalMoney)
        assertEquals(testToday.minusDays(3), draft.date)
    }

    @Test
    fun anEditStartsFromTheStoredTransactionWithTheAssetLocked() =
        runTest {
            boughtFpt()
            val viewModel = viewModel(assetId = null, editing = "tx-1")

            val state = viewModel.state.value
            assertEquals(true to true, state.isEdit to state.assetLocked)
            assertEquals(
                TransactionInput(
                    TransactionType.BUY,
                    testToday,
                    quantity = "100",
                    unitPrice = "90000",
                    fee = "13500",
                    note = "Mua thêm",
                ),
                state.draft,
            )
            assertEquals(BigDecimal("89013500") to BigDecimal("89013500"), state.costChange)
            assertEquals(false, state.isDirty)
        }

    @Test
    fun anEditSavesWithoutSuggestingAValuationAndChecksAsYouType() =
        runTest {
            boughtFpt()
            val viewModel = viewModel(assetId = null, editing = "tx-1")

            viewModel.onUnitPriceChange("")
            assertEquals(setOf(TransactionError.PriceInvalid), viewModel.state.value.errors)
            viewModel.onUnitPriceChange("90000")
            viewModel.onFeeChange("")
            viewModel.save()

            val saved = viewModel.state.value.saved!!
            assertEquals(true, saved.edited)
            assertNull(saved.valuation)
            assertEquals(BigDecimal("89000000"), assets.get("fpt")!!.costBasis)
        }

    @Test
    fun anEditedTransferShowsItsTarget() =
        runTest {
            val transfer =
                testTransaction(TransactionType.TRANSFER, "5000000", assetId = "vcb-cash", counterAssetId = "fund-b")
            transactions.record(transfer, null)

            val state = viewModel(assetId = null, editing = "tx-1").state.value

            assertEquals("5000000", state.draft.amount)
            assertEquals("Quỹ mở B", state.target?.name)
        }

    @Test
    fun aCanceledOrMissingTransactionClosesTheScreen() =
        runTest {
            transactions.record(testTransaction(TransactionType.FEE, "1000", status = TransactionStatus.CANCELED), null)

            assertEquals(true, viewModel(assetId = null, editing = "tx-1").state.value.exitRequested)
            assertEquals(true, viewModel(assetId = null, editing = "gone").state.value.exitRequested)
        }
}
